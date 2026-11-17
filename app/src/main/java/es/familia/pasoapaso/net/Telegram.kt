package es.familia.pasoapaso.net

import es.familia.pasoapaso.data.AppState
import es.familia.pasoapaso.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Avisos al grupo familiar de Telegram mediante un bot. Sin servidor: la app habla directamente con Telegram. */
object Telegram {

    data class Group(val id: String, val title: String)
    data class Incoming(val updateId: Long, val from: String, val text: String, val date: Long)

    fun configured(s: AppState = Repo.state): Boolean = s.tgToken.isNotBlank() && s.tgChatId.isNotBlank()

    private fun call(token: String, method: String, params: Map<String, String>): JSONObject? {
        return try {
            val url = URL("https://api.telegram.org/bot${token.trim()}/$method")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            val body = params.entries.joinToString("&") {
                URLEncoder.encode(it.key, "UTF-8") + "=" + URLEncoder.encode(it.value, "UTF-8")
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val txt = stream?.bufferedReader()?.use { it.readText() } ?: ""
            conn.disconnect()
            if (txt.isBlank()) null else JSONObject(txt)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun send(text: String): Boolean = withContext(Dispatchers.IO) {
        val s = Repo.state
        if (!configured(s)) return@withContext false
        val r = call(s.tgToken, "sendMessage", mapOf("chat_id" to s.tgChatId, "text" to text))
        r?.optBoolean("ok") == true
    }

    private val bg = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Envía un aviso a la familia sin esperar (desde botones de la interfaz). */
    fun sendAsync(text: String) {
        if (!configured() || !Repo.state.familyAlerts) return
        bg.launch { send(text) }
    }

    suspend fun sendTest(token: String, chatId: String, text: String): Boolean = withContext(Dispatchers.IO) {
        call(token, "sendMessage", mapOf("chat_id" to chatId, "text" to text))?.optBoolean("ok") == true
    }

    /** Busca los grupos a los que se ha añadido el bot. Devuelve los grupos o un mensaje de error. */
    suspend fun findGroups(token: String): Pair<List<Group>, String?> = withContext(Dispatchers.IO) {
        val me = call(token, "getMe", emptyMap())
            ?: return@withContext emptyList<Group>() to "No hay conexión a internet."
        if (!me.optBoolean("ok")) return@withContext emptyList<Group>() to "El token del bot no es válido."
        val r = call(token, "getUpdates", mapOf("timeout" to "0"))
            ?: return@withContext emptyList<Group>() to "No hay conexión a internet."
        if (!r.optBoolean("ok")) return@withContext emptyList<Group>() to (r.optString("description").ifBlank { "Error de Telegram." })
        val res = r.optJSONArray("result")
        val found = LinkedHashMap<String, Group>()
        if (res != null) {
            for (i in 0 until res.length()) {
                val u = res.optJSONObject(i) ?: continue
                for (field in listOf("message", "my_chat_member", "edited_message")) {
                    val m = u.optJSONObject(field) ?: continue
                    val chat = m.optJSONObject("chat") ?: continue
                    val type = chat.optString("type")
                    if (type == "group" || type == "supergroup") {
                        val id = chat.opt("id")?.toString() ?: continue
                        found[id] = Group(id, chat.optString("title", "Grupo"))
                    }
                }
            }
        }
        if (found.isEmpty()) {
            emptyList<Group>() to "No encuentro ningún grupo. Añade el bot al grupo familiar y escribe /start en el grupo; luego vuelve a pulsar."
        } else {
            found.values.toList() to null
        }
    }

    /** Nombre de usuario del bot (sin @), o null si no se puede consultar. */
    suspend fun botUsername(token: String): String? = withContext(Dispatchers.IO) {
        val r = call(token, "getMe", emptyMap()) ?: return@withContext null
        r.optJSONObject("result")?.optString("username")?.ifBlank { null }
    }

    /** Registra el menú «/» del bot con el nombre de la persona, para distinguir bots en el grupo. */
    suspend fun setCommands(token: String, name: String): Boolean = withContext(Dispatchers.IO) {
        val cmds = org.json.JSONArray()
            .put(JSONObject().put("command", "estado").put("description", "Cómo va $name hoy"))
            .put(JSONObject().put("command", "animo").put("description", "Mandar ánimos a $name (/animo y tu mensaje)"))
            .put(JSONObject().put("command", "ayuda").put("description", "Cómo funciona el bot de $name"))
        call(token, "setMyCommands", mapOf("commands" to cmds.toString()))?.optBoolean("ok") == true
    }

    /** Siguiente offset tras los mensajes ya pendientes (para no tratar mensajes antiguos como ánimos). */
    suspend fun latestOffset(token: String): Long = withContext(Dispatchers.IO) {
        val r = call(token, "getUpdates", mapOf("timeout" to "0")) ?: return@withContext 0L
        val res = r.optJSONArray("result") ?: return@withContext 0L
        var maxId = -1L
        for (i in 0 until res.length()) {
            val uid = res.optJSONObject(i)?.optLong("update_id") ?: continue
            if (uid > maxId) maxId = uid
        }
        if (maxId >= 0) maxId + 1 else 0L
    }

    /** Lee los mensajes nuevos del grupo familiar (respuestas al bot o comandos /animo y /estado). */
    suspend fun poll(): List<Incoming> = withContext(Dispatchers.IO) {
        val s = Repo.state
        if (!configured(s)) return@withContext emptyList<Incoming>()
        val params = mutableMapOf("timeout" to "0")
        if (s.tgOffset > 0) params["offset"] = s.tgOffset.toString()
        val r = call(s.tgToken, "getUpdates", params) ?: return@withContext emptyList<Incoming>()
        if (!r.optBoolean("ok")) return@withContext emptyList<Incoming>()
        val res = r.optJSONArray("result") ?: return@withContext emptyList<Incoming>()
        val out = ArrayList<Incoming>()
        var maxId = s.tgOffset - 1
        for (i in 0 until res.length()) {
            val u = res.optJSONObject(i) ?: continue
            val uid = u.optLong("update_id")
            if (uid > maxId) maxId = uid
            val m = u.optJSONObject("message") ?: continue
            val chatId = m.optJSONObject("chat")?.opt("id")?.toString() ?: continue
            if (chatId != s.tgChatId) continue
            val from = m.optJSONObject("from")
            if (from?.optBoolean("is_bot") == true) continue
            val text = m.optString("text", "").trim()
            if (text.isEmpty()) continue
            val name = from?.optString("first_name")?.ifBlank { null } ?: "Familia"
            out.add(Incoming(uid, name, text, m.optLong("date")))
        }
        if (maxId + 1 > s.tgOffset) {
            val next = maxId + 1
            Repo.update { tgOffset = next }
        }
        out
    }
}

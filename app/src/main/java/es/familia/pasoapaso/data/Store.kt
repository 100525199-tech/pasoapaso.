package es.familia.pasoapaso.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class Reward(val id: String, val emoji: String, val name: String, val cost: Int)
data class Weight(val date: String, val kg: Double)
data class Purchase(val date: String, val type: String, val name: String, val emoji: String, val cost: Int)
data class Cheer(val date: String, val ts: Long, val from: String, val text: String)

class AppState {
    var setupDone = false
    var name = "Mamá"
    var female = true
    var startDate: LocalDate = LocalDate.now()
    var startSteps = 3000
    var maxSteps = 9000
    var pace = "normal"
    /** Día de la comida libre: 1 = lunes … 7 = domingo */
    var cheatDay = 7
    var cheatName = "comida libre"
    var stepLen = 0.65
    var startWeight: Double? = null
    var targetWeight: Double? = null
    var rewards: MutableList<Reward> = mutableListOf(
        Reward("r1", "🎬", "Elegir la peli o la serie del finde", 1500),
        Reward("r2", "🧺", "Un día libre de tareas de casa", 3000),
        Reward("r5", "🥾", "Excursión en familia por una ruta bonita", 4500),
        Reward("r3", "💆‍♀️", "Masaje o tarde de spa", 6000),
        Reward("r4", "👟", "Zapatillas o ropa deportiva nueva", 12000)
    )

    val days = mutableMapOf<String, Int>()
    val manual = mutableSetOf<String>()
    val shields = mutableSetOf<String>()
    val weights = mutableListOf<Weight>()
    val purchases = mutableListOf<Purchase>()
    val chests = mutableSetOf<String>()
    val revealed = mutableSetOf<String>()
    val flags = mutableSetOf<String>()
    val cheers = mutableListOf<Cheer>()

    // Telegram (familia)
    var tgToken = ""
    var tgChatId = ""
    var tgChatTitle = ""
    var tgBotUser = ""
    var tgOffset = 0L
    var familyAlerts = true

    var lastSync = 0L

    fun toJson(): JSONObject = JSONObject().apply {
        put("setupDone", setupDone)
        put("name", name)
        put("female", female)
        put("startDate", startDate.toString())
        put("startSteps", startSteps)
        put("maxSteps", maxSteps)
        put("pace", pace)
        put("cheatDay", cheatDay)
        put("cheatName", cheatName)
        put("stepLen", stepLen)
        put("startWeight", startWeight ?: JSONObject.NULL)
        put("targetWeight", targetWeight ?: JSONObject.NULL)
        put("rewards", JSONArray().apply {
            rewards.forEach { put(JSONObject().put("id", it.id).put("e", it.emoji).put("name", it.name).put("cost", it.cost)) }
        })
        put("days", JSONObject().apply { days.forEach { (k, v) -> put(k, v) } })
        put("manual", JSONArray(manual.toList()))
        put("shields", JSONArray(shields.toList()))
        put("chests", JSONArray(chests.toList()))
        put("revealed", JSONArray(revealed.toList()))
        put("flags", JSONArray(flags.toList()))
        put("weights", JSONArray().apply {
            weights.forEach { put(JSONObject().put("d", it.date).put("kg", it.kg)) }
        })
        put("purchases", JSONArray().apply {
            purchases.forEach {
                put(JSONObject().put("d", it.date).put("type", it.type).put("name", it.name).put("e", it.emoji).put("cost", it.cost))
            }
        })
        put("cheers", JSONArray().apply {
            cheers.forEach { put(JSONObject().put("d", it.date).put("ts", it.ts).put("from", it.from).put("text", it.text)) }
        })
        put("tgToken", tgToken)
        put("tgChatId", tgChatId)
        put("tgChatTitle", tgChatTitle)
        put("tgBotUser", tgBotUser)
        put("tgOffset", tgOffset)
        put("familyAlerts", familyAlerts)
        put("lastSync", lastSync)
    }

    companion object {
        fun fromJson(o: JSONObject): AppState {
            val s = AppState()
            fun strSet(key: String, target: MutableSet<String>) {
                val a = o.optJSONArray(key) ?: return
                for (i in 0 until a.length()) target.add(a.optString(i))
            }
            s.setupDone = o.optBoolean("setupDone", false)
            s.name = o.optString("name", s.name)
            s.female = o.optBoolean("female", true)
            s.startDate = try { LocalDate.parse(o.optString("startDate")) } catch (e: Exception) { LocalDate.now() }
            s.startSteps = o.optInt("startSteps", s.startSteps)
            s.maxSteps = o.optInt("maxSteps", s.maxSteps)
            s.pace = o.optString("pace", s.pace)
            s.cheatDay = o.optInt("cheatDay", s.cheatDay)
            s.cheatName = o.optString("cheatName", s.cheatName)
            s.stepLen = o.optDouble("stepLen", s.stepLen)
            s.startWeight = if (o.isNull("startWeight")) null else o.optDouble("startWeight")
            s.targetWeight = if (o.isNull("targetWeight")) null else o.optDouble("targetWeight")
            o.optJSONArray("rewards")?.let { a ->
                // Precios antiguos de los premios por defecto -> precios nuevos (escudo a 1.200)
                // Los premios de comida se cambian por premios que refuerzan el hábito (la comida libre ya es el premio de comida).
                val upgrade = mapOf("r1" to (800 to 1500), "r3" to (3000 to 6000), "r4" to (5000 to 12000))
                val list = mutableListOf<Reward>()
                for (i in 0 until a.length()) {
                    val r = a.getJSONObject(i)
                    val id = r.optString("id")
                    var cost = r.optInt("cost", 1000)
                    var name = r.optString("name")
                    var emoji = r.optString("e", "🎁")
                    upgrade[id]?.let { (old, new) -> if (cost == old) cost = new }
                    if (id == "r2" && name == "Desayuno fuera") {
                        name = "Un día libre de tareas de casa"; emoji = "🧺"; cost = 3000
                    }
                    list.add(Reward(id, emoji, name, cost))
                }
                if (list.any { it.id == "r2" } && list.none { it.id == "r5" }) {
                    val at = list.indexOfFirst { it.id == "r2" } + 1
                    list.add(at, Reward("r5", "🥾", "Excursión en familia por una ruta bonita", 4500))
                }
                s.rewards = list
            }
            o.optJSONObject("days")?.let { d ->
                val it = d.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    s.days[k] = d.optInt(k)
                }
            }
            strSet("manual", s.manual)
            strSet("shields", s.shields)
            strSet("chests", s.chests)
            strSet("revealed", s.revealed)
            strSet("flags", s.flags)
            o.optJSONArray("weights")?.let { a ->
                for (i in 0 until a.length()) {
                    val w = a.getJSONObject(i)
                    s.weights.add(Weight(w.optString("d"), w.optDouble("kg")))
                }
            }
            o.optJSONArray("purchases")?.let { a ->
                for (i in 0 until a.length()) {
                    val p = a.getJSONObject(i)
                    s.purchases.add(Purchase(p.optString("d"), p.optString("type"), p.optString("name"), p.optString("e", "🎁"), p.optInt("cost")))
                }
            }
            o.optJSONArray("cheers")?.let { a ->
                for (i in 0 until a.length()) {
                    val c = a.getJSONObject(i)
                    s.cheers.add(Cheer(c.optString("d"), c.optLong("ts"), c.optString("from"), c.optString("text")))
                }
            }
            s.tgToken = o.optString("tgToken", "")
            s.tgChatId = o.optString("tgChatId", "")
            s.tgChatTitle = o.optString("tgChatTitle", "")
            s.tgBotUser = o.optString("tgBotUser", "")
            s.tgOffset = o.optLong("tgOffset", 0L)
            s.familyAlerts = o.optBoolean("familyAlerts", true)
            s.lastSync = o.optLong("lastSync", 0L)
            return s
        }
    }
}

/** Almacén único de la app: un JSON en SharedPreferences, compartido por la pantalla y el trabajo en segundo plano. */
object Repo {
    private var prefs: SharedPreferences? = null
    private val lock = Any()

    @Volatile
    var state: AppState = AppState()
        private set

    /** Cambia cada vez que el estado cambia, para que la interfaz se redibuje. */
    val tick = MutableStateFlow(0)

    fun init(ctx: Context) {
        synchronized(lock) {
            if (prefs != null) return
            val p = ctx.applicationContext.getSharedPreferences("pasoapaso", Context.MODE_PRIVATE)
            prefs = p
            state = try {
                p.getString("state", null)?.let { AppState.fromJson(JSONObject(it)) } ?: AppState()
            } catch (e: Exception) {
                AppState()
            }
        }
        tick.value = tick.value + 1
    }

    fun update(block: AppState.() -> Unit) {
        synchronized(lock) {
            state.block()
            prefs?.edit()?.putString("state", state.toJson().toString())?.apply()
        }
        tick.value = tick.value + 1
    }

    fun reset() {
        synchronized(lock) {
            state = AppState()
            prefs?.edit()?.putString("state", state.toJson().toString())?.apply()
        }
        tick.value = tick.value + 1
    }
}

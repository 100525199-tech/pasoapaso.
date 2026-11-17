package es.familia.pasoapaso.work

import android.content.Context
import es.familia.pasoapaso.data.Cheer
import es.familia.pasoapaso.data.Repo
import es.familia.pasoapaso.logic.Content
import es.familia.pasoapaso.logic.Content.fmt
import es.familia.pasoapaso.logic.Engine
import es.familia.pasoapaso.logic.St
import es.familia.pasoapaso.net.Telegram
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.LocalTime

/**
 * Decide qué avisos tocan (a la madre en el móvil y a la familia por Telegram) según el estado del juego.
 * Cada aviso lleva una "marca" para enviarse una sola vez.
 */
object Events {
    private val mutex = Mutex()

    private suspend fun once(flag: String, block: suspend () -> Unit) {
        if (Repo.state.flags.contains(flag)) return
        Repo.update { flags.add(flag) }
        block()
    }

    suspend fun run(ctx: Context) {
        mutex.withLock { runLocked(ctx) }
    }

    private suspend fun runLocked(ctx: Context) {
        val s = Repo.state
        if (!s.setupDone) return
        val r = Engine.compute(s)
        val t = r.todayDay ?: return
        val now = LocalTime.now()
        val today = r.today
        val name = s.name
        val fg = AppVisibility.visible
        val tg = Telegram.configured(s) && s.familyAlerts
        val left = maxOf(0, t.goal - t.steps)
        val mins = maxOf(1, Math.round(left / 100.0).toInt())

        // 1. Reto desbloqueado por la mañana
        if (now.hour >= 8 && t.status == St.PENDING && !s.revealed.contains(today.toString())) {
            once("unlock:$today") {
                if (!fg) Notifier.show(
                    ctx, 101, Notifier.CH_RETO,
                    "🔓 Reto del día ${t.idx} desbloqueado",
                    "Hoy toca: ${fmt(t.goal)} pasos. ¡Ábrelo y a por él!"
                )
            }
        }

        // 2. Recordatorio de tarde
        if (now.hour >= 17 && t.status == St.PENDING) {
            once("mid:$today") {
                Notifier.show(
                    ctx, 102, Notifier.CH_RETO,
                    "👟 Llevas ${fmt(t.steps)} de ${fmt(t.goal)} pasos",
                    "Te faltan ${fmt(left)} (unos $mins minutos andando). ¡Un paseíto y listo!"
                )
            }
        }

        // 3. Última llamada (y aviso a la familia para que la animen)
        if (now.isAfter(LocalTime.of(20, 30)) && t.status == St.PENDING) {
            once("late:$today") {
                Notifier.show(
                    ctx, 103, Notifier.CH_RETO,
                    "⏰ ¡Última llamada!",
                    "Te faltan ${fmt(left)} pasos para no perder la racha ni la ${s.cheatName} 🍕"
                )
                if (tg) Telegram.send(
                    "⏰ $name lleva ${fmt(t.steps)} de ${fmt(t.goal)} pasos hoy y le faltan ${fmt(left)}.\n" +
                        "¡Mandadle ánimos! Responded a este mensaje y le llegará al móvil 💌"
                )
            }
        }

        // 4. Reto cumplido
        if (t.status == St.DONE) {
            once("done:$today") {
                if (!fg) Notifier.show(
                    ctx, 104, Notifier.CH_RETO,
                    "🎉 ¡Reto cumplido!",
                    "${fmt(t.steps)} pasos. +${t.pts} puntos. Abre la app: ¡tienes un cofre sorpresa! 🎁"
                )
                if (tg) Telegram.send(
                    "🎉 $name ha cumplido el reto del día ${t.idx}: ${fmt(t.steps)} pasos (reto: ${fmt(t.goal)}).\n" +
                        "🔥 Racha: ${r.curStreak} ${if (r.curStreak == 1) "día" else "días"} · ${r.levelInfo.emoji} ${r.levelInfo.name}\n" +
                        "¡Mandadle la enhorabuena respondiendo a este mensaje! 👏"
                )
            }
        }

        // 5. Resultado de ayer (para la familia)
        val y = r.map[today.minusDays(1)]
        if (y != null && tg) {
            if (y.status == St.MISS) once("miss:${y.date}") {
                Telegram.send(
                    "😕 Ayer $name no llegó al reto (${fmt(y.steps)} de ${fmt(y.goal)} pasos).\n" +
                        "Hoy es un nuevo día: ¡un mensaje de ánimo le vendrá genial!"
                )
            }
            if (y.status == St.HALF) once("half:${y.date}") {
                Telegram.send(
                    "🙂 Ayer $name hizo medio reto (${fmt(y.steps)} de ${fmt(y.goal)} pasos): salva la racha, " +
                        "pero no cuenta para la ${s.cheatName}."
                )
            }
        }

        // 6. Comida libre perdida
        if (r.cheat.status == "lost") {
            once("lost:${r.cheat.day}") {
                val f = r.cheat.failed.first()
                val dow = Content.DOW[r.cheat.day.dayOfWeek.value]
                Notifier.show(
                    ctx, 105, Notifier.CH_RETO,
                    "😢 ${Content.cap(s.cheatName)} del $dow perdida",
                    if (r.shieldStock > 0) "Tienes un escudo 🛡️: úsalo en la app para salvar el día."
                    else "Esta semana toca comer sano. ¡La próxima la recuperas!"
                )
                if (tg) Telegram.send(
                    "🍕❌ $name ha perdido la ${s.cheatName} del $dow (no llegó al reto el ${Content.niceDate(f)}).\n" +
                        "¡Ánimo, que la semana que viene la recupera!"
                )
            }
        }

        // 7. Comida libre ganada (el mismo día)
        if (r.cheat.status == "won") {
            once("won:${r.cheat.day}") {
                Notifier.show(
                    ctx, 106, Notifier.CH_RETO,
                    "🍕 ¡Hoy toca ${s.cheatName}!",
                    "Te la has ganado cumpliendo toda la semana. ¡Disfrútala sin culpa!"
                )
                if (tg) Telegram.send(
                    "🏆🍕 $name ha cumplido toda la semana y se ha ganado la ${s.cheatName} de hoy. ¡Enhorabuena!"
                )
            }
        }

        // 8. Subida de nivel
        if (r.level > 0) {
            once("lvl:${r.level}") {
                val l = r.levelInfo
                if (!fg) Notifier.show(ctx, 107, Notifier.CH_RETO, "⬆️ ¡Subes de nivel!", "Ahora eres ${l.emoji} ${l.name}.")
                if (tg) Telegram.send("⬆️ $name sube de nivel: ahora es ${l.emoji} ${l.name}.")
            }
        }

        // 9. Logros nuevos (en un solo mensaje)
        val fresh = r.ach.filter { it.second && !Repo.state.flags.contains("ach:${it.first.id}") }.map { it.first }
        if (fresh.isNotEmpty()) {
            Repo.update { fresh.forEach { flags.add("ach:${it.id}") } }
            if (!fg) Notifier.show(
                ctx, 108, Notifier.CH_RETO, "🏅 ¡Nuevo logro!",
                fresh.joinToString(" · ") { "${it.icon} ${it.title}" } + " (+50 puntos cada uno)"
            )
            if (tg) Telegram.send(
                "🏅 $name ha desbloqueado: " + fresh.joinToString(", ") { "${it.icon} ${it.title}" }
            )
        }

        // 10. Mensajes de la familia
        if (Telegram.configured(s)) handleIncoming(ctx)
    }

    private suspend fun handleIncoming(ctx: Context) {
        val msgs = Telegram.poll()
        if (msgs.isEmpty()) return
        val s = Repo.state
        var notifId = 200
        var added = 0
        for (m in msgs) {
            val text = m.text
            if (text.startsWith("/")) {
                val cmd = text.substringBefore(' ').substringBefore('@').lowercase()
                val rest = if (text.contains(' ')) text.substringAfter(' ').trim() else ""
                when (cmd) {
                    "/estado" -> {
                        Telegram.send(statusText())
                        continue
                    }
                    "/ayuda", "/start", "/help" -> {
                        Telegram.send(helpText())
                        continue
                    }
                    "/animo", "/ánimo" -> {
                        if (rest.isEmpty()) continue
                        addCheer(ctx, m.from, rest, notifId++)
                        added++
                    }
                    else -> continue
                }
            } else {
                addCheer(ctx, m.from, text, notifId++)
                added++
            }
        }
        if (added > 0) {
            // Confirmación breve para que la familia sepa que ha llegado
            Telegram.send("💌 Entregado a ${s.name}.")
        }
    }

    private fun addCheer(ctx: Context, from: String, text: String, id: Int) {
        val clean = text.take(500)
        Repo.update {
            cheers.add(Cheer(LocalDate.now().toString(), System.currentTimeMillis(), from, clean))
            while (cheers.size > 60) cheers.removeAt(0)
        }
        Notifier.show(ctx, id, Notifier.CH_FAM, "💌 Mensaje de $from", clean)
    }

    fun helpText(): String {
        val s = Repo.state
        val bot = if (s.tgBotUser.isNotBlank()) "@${s.tgBotUser}" else "este bot"
        return "👋 Soy $bot, el bot de los pasos de ${s.name}.\n\n" +
            "💌 Para mandarle ánimos a ${s.name}: responde a cualquiera de mis mensajes, o escribe /animo seguido del mensaje.\n" +
            "📊 Para ver cómo va: /estado\n\n" +
            "Si en el grupo hay varios bots (uno por persona), toca «/» y elige el comando que lleva el nombre de ${s.name}, " +
            "o responde a un mensaje de $bot."
    }

    fun statusText(): String {
        val s = Repo.state
        val r = Engine.compute(s)
        val t = r.todayDay ?: return "${s.name} aún no ha empezado el reto."
        val pct = if (t.goal > 0) minOf(100, t.steps * 100 / t.goal) else 0
        val cheat = when (r.cheat.status) {
            "won" -> "¡ganada, es hoy!"
            "lost" -> "perdida esta semana"
            else -> "en juego (${r.cheat.items.count { it.second == St.DONE || it.second == St.SHIELD }} de ${r.cheat.items.size} días)"
        }
        return "📊 ${s.name} hoy (día ${t.idx}): ${fmt(t.steps)} de ${fmt(t.goal)} pasos ($pct %)" +
            (if (t.status == St.DONE) " ✅" else "") + "\n" +
            "🔥 Racha: ${r.curStreak} · ⭐ ${fmt(r.balance)} puntos · ${r.levelInfo.emoji} ${r.levelInfo.name}\n" +
            "🍕 ${Content.cap(s.cheatName)}: $cheat\n" +
            "🐚 Camino de Santiago: ${Content.fmt1(r.km)} km" +
            (if (r.lost > 0) "\n⚖️ ${Content.fmt1(r.lost)} kg menos" else "")
    }
}

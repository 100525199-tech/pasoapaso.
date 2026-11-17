package es.familia.pasoapaso.logic

import es.familia.pasoapaso.data.AppState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

enum class St { DONE, HALF, SHIELD, PENDING, MISS, FUTURE }

data class Day(
    val date: LocalDate, val goal: Int, val steps: Int, val status: St,
    val pts: Int, val bonus: Int, val streak: Int, val idx: Int, val eased: Boolean
)

data class Chest(val points: Int, val shield: Boolean, val emoji: String, val label: String)

data class CheatWeek(
    val day: LocalDate,
    val items: List<Pair<LocalDate, St>>,
    val failed: List<LocalDate>,
    /** "playing", "won" o "lost" */
    val status: String,
    val daysLeft: Int
)

data class Calc(
    val today: LocalDate,
    val days: List<Day>,
    val map: Map<LocalDate, Day>,
    val todayDay: Day?,
    val curStreak: Int,
    val best: Int,
    val earned: Int,
    val spent: Int,
    val balance: Int,
    val total: Long,
    val km: Double,
    val completed: Int,
    val startW: Double?,
    val lastW: Double?,
    val lost: Double,
    val nextGoal: Int,
    val lastEased: Boolean,
    val cheat: CheatWeek,
    val cheatsWon: Int,
    val cheatsLost: Int,
    val ach: List<Pair<Ach, Boolean>>,
    val achCount: Int,
    val level: Int,
    val shieldStock: Int,
    val unopenedChests: List<LocalDate>,
    val levelInfo: Level,
    val nextLevel: Level?
}

object Engine {

    /** Cofre sorpresa de un día cumplido: el premio depende de la fecha, así siempre sale igual. */
    fun chestFor(d: LocalDate): Chest {
        val r = Random(d.toEpochDay() * 7919L + 13L).nextInt(100)
        return when {
            r < 10 -> Chest(50, true, "🛡️", "¡Un escudo gratis y 50 puntos!")
            r < 40 -> Chest(50, false, "🪙", "50 puntos")
            r < 70 -> Chest(100, false, "💰", "100 puntos")
            r < 90 -> Chest(150, false, "💎", "150 puntos")
            else -> Chest(300, false, "👑", "¡Premio gordo! 300 puntos")
        }
    }

    fun windowFor(s: AppState, cheatDate: LocalDate): List<LocalDate> =
        (7 downTo 1).map { cheatDate.minusDays(it.toLong()) }.filter { !it.isBefore(s.startDate) }

    fun nextCheatDay(s: AppState, from: LocalDate): LocalDate {
        val diff = Math.floorMod(s.cheatDay - from.dayOfWeek.value, 7)
        return from.plusDays(diff.toLong())
    }

    fun compute(s: AppState, today: LocalDate = LocalDate.now()): Calc {
        val k = Content.PACES.firstOrNull { it.id == s.pace }?.k ?: 2
        fun goalFor(c: Int): Int = minOf(s.maxSteps, s.startSteps + (c / k) * 100)

        val days = ArrayList<Day>()
        val map = HashMap<LocalDate, Day>()
        var c = 0
        var streak = 0
        var best = 0
        var earned = 0
        var miss = 0
        var completed = 0
        var total = 0L
        var day10k = false
        var superDay = false
        var chestShields = 0

        var d = s.startDate
        while (!d.isAfter(today)) {
            val key = d.toString()
            val goal = goalFor(c)
            val steps = maxOf(0, s.days[key] ?: 0)
            total += steps
            val isToday = d == today
            var pts = 0
            var bonus = 0
            var eased = false
            val status: St
            if (steps >= goal) {
                streak++; miss = 0; c++; completed++
                bonus = minOf((streak - 1) * 10, 100) + (if (steps >= goal * 1.25) 50 else 0)
                pts = 100 + bonus
                status = St.DONE
                if (steps >= goal * 1.5) superDay = true
                if (s.chests.contains(key)) {
                    val ch = chestFor(d)
                    earned += ch.points
                    if (ch.shield) chestShields++
                }
            } else if (s.shields.contains(key)) {
                streak++; miss = 0
                status = St.SHIELD
            } else if (isToday) {
                status = St.PENDING
            } else if (steps * 2 >= goal) {
                // Medio reto: salva la racha, pero no da puntos ni cuenta para la comida libre
                miss = 0
                status = St.HALF
            } else {
                streak = 0; miss++
                status = St.MISS
                if (miss % 2 == 0 && c > 0) {
                    c = maxOf(0, c - 2 * k)
                    eased = true
                }
            }
            if (steps >= 10000) day10k = true
            if (streak > best) best = streak
            earned += pts
            val day = Day(d, goal, steps, status, pts, bonus, streak, days.size + 1, eased)
            days.add(day)
            map[d] = day
            d = d.plusDays(1)
        }

        val todayDay = map[today]
        val yesterday = map[today.minusDays(1)]
        val curStreak = when {
            todayDay != null && (todayDay.status == St.DONE || todayDay.status == St.SHIELD) -> todayDay.streak
            yesterday != null && yesterday.status != St.MISS -> yesterday.streak
            else -> 0
        }
        val lastEased = days.size >= 2 && days[days.size - 2].eased && todayDay?.status == St.PENDING
        val nextGoal = goalFor(c)

        // Peso
        val weights = s.weights.sortedBy { it.date }
        val weeks = weights.mapNotNull {
            try {
                LocalDate.parse(it.date).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            } catch (e: Exception) {
                null
            }
        }.toSet()
        val weighPts = weeks.size * 20
        val startW = s.startWeight ?: weights.firstOrNull()?.kg
        val lastW = weights.lastOrNull()?.kg ?: startW
        val lost = if (startW != null && lastW != null) maxOf(0.0, startW - lastW) else 0.0

        val km = total * s.stepLen / 1000.0

        // Comida libre de esta semana
        val cDay = nextCheatDay(s, today)
        val items = windowFor(s, cDay).map { x ->
            x to (if (x.isAfter(today)) St.FUTURE else map[x]?.status ?: St.FUTURE)
        }
        val failed = items.filter { it.second == St.MISS || it.second == St.HALF }.map { it.first }
        val cheatStatus = when {
            failed.isNotEmpty() -> "lost"
            today == cDay -> "won"
            else -> "playing"
        }
        val cheat = CheatWeek(cDay, items, failed, cheatStatus, (cDay.toEpochDay() - today.toEpochDay()).toInt())

        // Historial de comidas libres
        var won = 0
        var lostC = 0
        var p = nextCheatDay(s, s.startDate)
        while (!p.isAfter(today)) {
            val win = windowFor(s, p)
            if (win.isNotEmpty()) {
                val bad = win.any { val st = map[it]?.status; st == St.MISS || st == St.HALF }
                if (bad) lostC++ else won++
            }
            p = p.plusDays(7)
        }

        val stats = Stats(completed, best, total, km, lost, weights.size, day10k, superDay, won)
        val ach = Content.ACH.map { it to it.test(stats) }
        val achCount = ach.count { it.second }
        earned += weighPts + achCount * 50

        val spent = s.purchases.sumOf { it.cost }
        val shieldsBought = s.purchases.count { it.type == "shield" }
        val stock = maxOf(0, shieldsBought + chestShields - s.shields.size)

        var lvl = 0
        Content.LEVELS.forEachIndexed { i, l -> if (earned >= l.min) lvl = i }

        val unopened = days.filter { it.status == St.DONE && !s.chests.contains(it.date.toString()) }.map { it.date }

        return Calc(
            today = today, days = days, map = map, todayDay = todayDay, curStreak = curStreak, best = best,
            earned = earned, spent = spent, balance = earned - spent, total = total, km = km, completed = completed,
            startW = startW, lastW = lastW, lost = lost, nextGoal = nextGoal, lastEased = lastEased,
            cheat = cheat, cheatsWon = won, cheatsLost = lostC, ach = ach, achCount = achCount,
            level = lvl, shieldStock = stock, unopenedChests = unopened,
            levelInfo = Content.level(lvl, s.female),
            nextLevel = if (lvl + 1 < Content.LEVELS.size) Content.level(lvl + 1, s.female) else null
        )
    }
}

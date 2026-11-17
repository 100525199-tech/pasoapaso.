package es.familia.pasoapaso.logic

import java.time.LocalDate
import java.util.Locale

data class Level(val min: Int, val name: String, val emoji: String, val nameM: String = name)
data class Stop(val km: Int, val name: String, val note: String)
data class Pace(val id: String, val k: Int, val label: String, val desc: String)
data class Stats(
    val completed: Int, val best: Int, val total: Long, val km: Double, val lost: Double,
    val weighins: Int, val day10k: Boolean, val superDay: Boolean, val cheatsWon: Int
)
data class Ach(val id: String, val icon: String, val title: String, val desc: String, val test: (Stats) -> Boolean)

object Content {
    /** Precio del escudo: lo que se gana en unos 4-5 días cumpliendo el reto (100 + racha + cofre ≈ 230-310 al día). */
    const val SHIELD_COST = 1200

    val LEVELS = listOf(
        Level(0, "Principiante", "🌱"), Level(500, "Paseante", "🚶‍♀️"), Level(1500, "Caminante", "👟"),
        Level(3000, "Andarina", "🌼", "Andarín"), Level(5000, "Senderista", "🥾"), Level(8000, "Exploradora", "🧭", "Explorador"),
        Level(12000, "Montañera", "⛰️", "Montañero"), Level(17000, "Peregrina", "🐚", "Peregrino"), Level(23000, "Incansable", "⚡"),
        Level(30000, "Leyenda", "👑")
    )

    val CAMINO = listOf(
        Stop(0, "Saint-Jean-Pied-de-Port", "🇫🇷 Aquí empieza el Camino Francés"),
        Stop(25, "Roncesvalles", "⛪ Primera parada tras cruzar los Pirineos"),
        Stop(68, "Pamplona", "🐂 La ciudad de San Fermín"),
        Stop(92, "Puente la Reina", "🌉 Su famoso puente románico"),
        Stop(114, "Estella", "🏰 La \"Toledo del norte\""),
        Stop(160, "Logroño", "🍷 Tapas en la calle Laurel"),
        Stop(189, "Nájera", "⛰️ Entre cuevas y monasterios"),
        Stop(210, "Santo Domingo de la Calzada", "🐓 La gallina que cantó después de asada"),
        Stop(280, "Burgos", "⛪ Su catedral gótica"),
        Stop(345, "Frómista", "🌾 Tierra de Campos"),
        Stop(364, "Carrión de los Condes", "🏘️ Mitad del camino a la vista"),
        Stop(404, "Sahagún", "🧱 Iglesias de ladrillo mudéjar"),
        Stop(460, "León", "🏛️ La Pulchra Leonina y sus vidrieras"),
        Stop(510, "Astorga", "🍫 Capital del chocolate"),
        Stop(566, "Ponferrada", "🏰 El castillo templario"),
        Stop(620, "O Cebreiro", "🌫️ La puerta de Galicia"),
        Stop(663, "Sarria", "🥾 Desde aquí, los últimos 100 km"),
        Stop(685, "Portomarín", "🌊 Junto al embalse del Miño"),
        Stop(710, "Palas de Rei", "🌳 Bosques gallegos"),
        Stop(740, "Arzúa", "🧀 El queso de Arzúa-Ulloa"),
        Stop(780, "Santiago de Compostela", "✨ ¡La catedral! Camino completado"),
        Stop(870, "Fisterra", "🌅 El \"fin del mundo\" junto al mar")
    )

    val TIPS = listOf(
        "Unos zapatos cómodos con buena suela marcan la diferencia.",
        "Caminar 10–15 minutos después de comer ayuda a la digestión.",
        "Llama a alguien mientras caminas: hablando, el tiempo vuela.",
        "Lleva una botella de agua, sobre todo si hace calor.",
        "Divide los pasos: un paseo por la mañana y otro por la tarde cuenta igual.",
        "Sube por las escaleras en vez del ascensor cuando puedas.",
        "Bájate una parada antes del autobús o aparca un poco más lejos.",
        "Pon tu música o un pódcast favorito solo para cuando camines.",
        "Camina con la espalda recta, los hombros relajados y braceando suave.",
        "Si un día cuesta, sal solo 5 minutos: casi siempre acabas haciendo más.",
        "Hablar por teléfono andando por casa también suma pasos.",
        "Un paseo al sol por la mañana ayuda a dormir mejor por la noche.",
        "Cambia de ruta de vez en cuando: un barrio nuevo hace el paseo más entretenido.",
        "Estira un poco las piernas al terminar: gemelos y muslos te lo agradecerán."
    )
    val CHEERS_DONE = listOf(
        "¡Reto cumplido! Así se hace 💪", "¡Eres una máquina! 🔥", "¡Otro día ganado! 🌟",
        "¡Qué orgullo! Sigue así 🥳", "¡Lo has vuelto a hacer! 👏", "¡Imparable! 🚀"
    )
    val CHEERS_TODAY = listOf(
        "Cada paso cuenta. ¡Hoy también puedes!", "Un paseo hoy, una sonrisa mañana.",
        "No hace falta correr: solo seguir andando.", "Tu yo de dentro de un mes te lo agradecerá.",
        "Hoy es un buen día para sumar pasos.", "Poco a poco se llega lejos. ¡Literalmente!"
    )

    val PACES = listOf(
        Pace("suave", 3, "Suave", "+100 pasos cada 3 retos cumplidos"),
        Pace("normal", 2, "Normal", "+100 pasos cada 2 retos cumplidos"),
        Pace("animada", 1, "Animada", "+100 pasos cada reto cumplido")
    )

    val ACH = listOf(
        Ach("d1", "🎉", "¡Primer reto!", "Cumple tu primer día") { it.completed >= 1 },
        Ach("s3", "🔥", "Racha de 3", "3 días seguidos") { it.best >= 3 },
        Ach("s7", "🔥", "Semana perfecta", "7 días seguidos") { it.best >= 7 },
        Ach("s14", "🌋", "Racha de 14", "14 días seguidos") { it.best >= 14 },
        Ach("s30", "☄️", "Un mes entero", "30 días seguidos") { it.best >= 30 },
        Ach("c10", "🗓️", "10 retos", "10 días cumplidos") { it.completed >= 10 },
        Ach("c50", "📅", "50 retos", "50 días cumplidos") { it.completed >= 50 },
        Ach("c100", "💯", "100 retos", "100 días cumplidos") { it.completed >= 100 },
        Ach("t50", "👣", "50.000 pasos", "En total") { it.total >= 50_000 },
        Ach("t100", "👟", "100.000 pasos", "En total") { it.total >= 100_000 },
        Ach("t250", "🥾", "250.000 pasos", "En total") { it.total >= 250_000 },
        Ach("t500", "🏃‍♀️", "Medio millón", "500.000 pasos") { it.total >= 500_000 },
        Ach("t1m", "🏆", "¡Un millón!", "1.000.000 de pasos") { it.total >= 1_000_000 },
        Ach("x10", "⚡", "Día de 10.000", "10.000 pasos en un día") { it.day10k },
        Ach("sup", "🚀", "Superación", "150 % del reto en un día") { it.superDay },
        Ach("w0", "⚖️", "Primer pesaje", "Apunta tu peso") { it.weighins >= 1 },
        Ach("w1", "🎈", "-1 kg", "Primer kilo menos") { it.lost >= 1.0 },
        Ach("w3", "🪶", "-3 kg", "Tres kilos menos") { it.lost >= 3.0 },
        Ach("w5", "🦋", "-5 kg", "Cinco kilos menos") { it.lost >= 5.0 },
        Ach("w10", "🌟", "-10 kg", "¡Diez kilos menos!") { it.lost >= 10.0 },
        Ach("cm1", "🍕", "Bien merecida", "Gana tu primera comida libre") { it.cheatsWon >= 1 },
        Ach("cm4", "🍰", "Un mes ganando", "4 comidas libres ganadas") { it.cheatsWon >= 4 },
        Ach("k68", "🐂", "Pamplona", "Llega a Pamplona (68 km)") { it.km >= 68 },
        Ach("k280", "⛪", "Burgos", "Llega a Burgos (280 km)") { it.km >= 280 },
        Ach("k460", "🏛️", "León", "Llega a León (460 km)") { it.km >= 460 },
        Ach("k780", "🐚", "¡Santiago!", "Completa el Camino (780 km)") { it.km >= 780 }
    )

    /** Índice = DayOfWeek.value (1 = lunes … 7 = domingo) */
    val DOW = arrayOf("", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")
    val DOW_S = arrayOf("", "L", "M", "X", "J", "V", "S", "D")
    val MONTHS = arrayOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
    )

    private val ES = Locale.forLanguageTag("es-ES")

    fun pick(list: List<String>, seed: String): String {
        var h = 0
        for (c in seed) h = h * 31 + c.code
        return list[Math.floorMod(h, list.size)]
    }

    fun fmt(n: Long): String {
        val s = kotlin.math.abs(n).toString()
        val sb = StringBuilder()
        for (i in s.indices) {
            if (i > 0 && (s.length - i) % 3 == 0) sb.append('.')
            sb.append(s[i])
        }
        return (if (n < 0) "-" else "") + sb.toString()
    }

    fun fmt(n: Int): String = fmt(n.toLong())

    fun fmt1(d: Double): String {
        val r = Math.round(d * 10) / 10.0
        return if (r == Math.floor(r)) r.toLong().toString() else String.format(ES, "%.1f", r)
    }

    /** Nivel con el nombre en femenino o masculino. */
    fun level(i: Int, female: Boolean): Level {
        val l = LEVELS[i]
        return if (female) l else l.copy(name = l.nameM)
    }

    fun cap(s: String): String = s.replaceFirstChar { it.uppercase() }

    fun niceDate(d: LocalDate): String = "${DOW[d.dayOfWeek.value]} ${d.dayOfMonth} de ${MONTHS[d.monthValue - 1]}"

    fun shortDate(d: LocalDate): String = "${d.dayOfMonth} ${MONTHS[d.monthValue - 1].take(3)}"
}

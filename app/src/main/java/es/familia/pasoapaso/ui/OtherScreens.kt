package es.familia.pasoapaso.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.familia.pasoapaso.data.Purchase
import es.familia.pasoapaso.data.Repo
import es.familia.pasoapaso.data.Weight
import es.familia.pasoapaso.logic.Calc
import es.familia.pasoapaso.logic.Content
import es.familia.pasoapaso.logic.Content.fmt
import es.familia.pasoapaso.logic.Content.fmt1
import es.familia.pasoapaso.logic.St
import java.time.LocalDate

/* ---------------- CAMINO ---------------- */

@Composable
fun CaminoScreen(r: Calc, onSettings: () -> Unit) {
    val s = Repo.state
    val total = Content.CAMINO.last().km.toDouble()
    val lap = Math.floor(r.km / total).toInt()
    val kmIn = r.km - lap * total
    var idx = 0
    Content.CAMINO.forEachIndexed { i, st -> if (kmIn >= st.km) idx = i }
    val cur = Content.CAMINO[idx]
    val next = Content.CAMINO.getOrNull(idx + 1)

    LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        item { Header(r, onSettings) }
        item {
            H1("Tu Camino de Santiago 🐚", Modifier.padding(top = 8.dp))
            Body("Cada paso que das te acerca a Santiago de verdad (${fmt1(s.stepLen)} m por paso).", color = Muted)
        }
        item {
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Body("Recorrido", color = Muted, size = 14)
                        Text("${fmt1(r.km)} km", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Ink)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Body("Pasos totales", color = Muted, size = 14)
                        Text(fmt(r.total), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Ink)
                    }
                }
                if (lap > 0) Pill("🏅 $lap Camino${if (lap > 1) "s" else ""} completado${if (lap > 1) "s" else ""}", GoldBg, Gold, Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(12.dp))
                Body("Estás en: ${cur.name}", bold = true)
                if (next != null) {
                    val stepsToNext = Math.ceil((next.km - kmIn) * 1000 / s.stepLen).toLong()
                    Body("Próxima parada: ${next.name} · faltan ${fmt1(next.km - kmIn)} km (≈ ${fmt(stepsToNext)} pasos)", Modifier.padding(vertical = 6.dp), size = 15)
                    ProgressBar(((kmIn - cur.km) / (next.km - cur.km)).toFloat())
                }
                Spacer(Modifier.height(10.dp))
                Body("Hasta Santiago: ${minOf(100, (kmIn / 780 * 100).toInt())} %", color = Muted, size = 14)
                Spacer(Modifier.height(4.dp))
                ProgressBar((kmIn / 780).toFloat(), Ok)
            }
        }
        item {
            CardBox {
                Content.CAMINO.forEachIndexed { i, st ->
                    val past = i < idx
                    val here = i == idx
                    Row(Modifier.padding(vertical = 6.dp).alpha(if (i > idx) 0.55f else 1f)) {
                        Box(
                            Modifier
                                .padding(top = 3.dp)
                                .size(if (here) 22.dp else 18.dp)
                                .clip(CircleShape)
                                .background(if (here) Pri else if (past) Ok else Color.White)
                                .border(3.dp, if (here) PriSoft else if (past) Ok else Line, CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Body(st.name, bold = true)
                                if (here) Pill("Estás aquí", PriSoft, Pri, Modifier.padding(start = 6.dp))
                            }
                            Body("km ${st.km} · ${st.note}", color = Muted, size = 14)
                        }
                    }
                }
                Body("Distancias aproximadas del Camino Francés.", color = Muted, size = 12)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/* ---------------- PROGRESO ---------------- */

@Composable
fun ProgresoScreen(r: Calc, onSettings: () -> Unit) {
    val s = Repo.state
    var wIn by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        item { Header(r, onSettings) }
        item { H1("Tu progreso 📈", Modifier.padding(top = 8.dp, bottom = 6.dp)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("${r.completed}", "retos cumplidos", Modifier.weight(1f))
                Stat("🔥 ${r.best}", "mejor racha", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat(fmt(r.total), "pasos totales", Modifier.weight(1f))
                Stat("🍕 ${r.cheatsWon}", "comidas libres ganadas", Modifier.weight(1f))
            }
        }

        // Nivel
        item {
            val l = r.levelInfo
            val n = r.nextLevel
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(l.emoji, fontSize = 46.sp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Body("Nivel ${r.level + 1}", color = Muted, size = 14)
                        H3(l.name)
                    }
                }
                if (n != null) {
                    Spacer(Modifier.height(10.dp))
                    ProgressBar((r.earned - l.min).toFloat() / (n.min - l.min))
                    Body("${fmt(n.min - r.earned)} puntos para ser ${n.name} ${n.emoji}", Modifier.padding(top = 6.dp), color = Muted, size = 14)
                } else Body("¡Nivel máximo! 👑")
            }
        }

        // Calendario
        item {
            CardBox {
                H3("Últimas semanas")
                Spacer(Modifier.height(10.dp))
                Calendar(r)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Legend(Ok, "Cumplido"); Legend(Color(0xFFE8A39D), "Medio"); Legend(Color(0xFFF3C9C5), "Fallado"); Legend(Blue, "Escudo")
                }
            }
        }

        // Gráfico 14 días
        val last = r.days.takeLast(14)
        if (last.size >= 2) item {
            CardBox {
                H3("Pasos vs. reto (14 días)")
                Spacer(Modifier.height(10.dp))
                StepsChart(last.map { Triple(it.steps, it.goal, it.status) })
                Body("Barras: tus pasos · Línea: el reto de cada día (va subiendo 📈)", color = Muted, size = 13)
            }
        }

        // Peso
        item {
            CardBox {
                H3("⚖️ Peso")
                if (r.startW != null) {
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        Column(Modifier.weight(1f)) { Body("Inicio", color = Muted, size = 14); Body("${fmt1(r.startW)} kg", bold = true) }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Body("Ahora", color = Muted, size = 14)
                            Text("${fmt1(r.lastW ?: r.startW)} kg", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ink)
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Body("Objetivo", color = Muted, size = 14)
                            Body(s.targetWeight?.let { "${fmt1(it)} kg" } ?: "—", bold = true)
                        }
                    }
                    val target = s.targetWeight
                    if (target != null && r.startW > target) {
                        val toLose = r.startW - target
                        Spacer(Modifier.height(10.dp))
                        ProgressBar((r.lost / toLose).toFloat(), Ok)
                        Body(
                            if (r.lost >= toLose) "🎉 ¡Objetivo conseguido!"
                            else if (r.lost > 0) "¡Llevas ${fmt1(r.lost)} kg menos! Faltan ${fmt1(toLose - r.lost)} kg."
                            else "¡A por el primer kilo!",
                            Modifier.fillMaxWidth().padding(top = 6.dp), align = TextAlign.Center
                        )
                    }
                }
                val ws = s.weights.sortedBy { it.date }
                if (ws.size >= 2) {
                    Spacer(Modifier.height(10.dp))
                    WeightChart(ws, s.targetWeight)
                }
                Spacer(Modifier.height(10.dp))
                Body("Apunta tu peso (mejor una vez por semana, en ayunas). +20 puntos por semana.", color = Muted, size = 14)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NumField(wIn, { wIn = it.replace(',', '.').filter { c -> c.isDigit() || c == '.' }.take(5) }, "kg", true, Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    BigButton("Guardar", modifier = Modifier.width(120.dp)) {
                        val v = wIn.toDoubleOrNull()
                        if (v != null && v in 30.0..250.0) {
                            val today = LocalDate.now().toString()
                            val kg = Math.round(v * 10) / 10.0
                            Repo.update {
                                weights.removeAll { it.date == today }
                                weights.add(Weight(today, kg))
                                if (startWeight == null) startWeight = kg
                            }
                            wIn = ""
                            UiBus.celebrate("⚖️", "Peso guardado", "${fmt1(kg)} kg. ¡Sigue así!")
                        }
                    }
                }
                ws.takeLast(6).reversed().forEach { w ->
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        val d = try { Content.shortDate(LocalDate.parse(w.date)) } catch (e: Exception) { w.date }
                        Body(d, Modifier.weight(1f))
                        Body("${fmt1(w.kg)} kg", Modifier.weight(1f), bold = true)
                        TextButton(onClick = {
                            UiBus.confirm = ConfirmData("🗑️", "¿Borrar este peso?", "$d · ${fmt1(w.kg)} kg", "Borrar", true) {
                                Repo.update { weights.removeAll { it.date == w.date } }
                            }
                        }) { Text("borrar", color = Pri) }
                    }
                }
            }
        }

        // Logros
        item {
            H3("🏅 Logros (${r.achCount} de ${r.ach.size})", Modifier.padding(top = 14.dp, bottom = 6.dp))
        }
        r.ach.chunked(3).forEach { row ->
            item {
                Row(Modifier.padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (a, got) ->
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (got) Color.White else Chip)
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(a.icon, fontSize = 32.sp, modifier = Modifier.alpha(if (got) 1f else 0.3f))
                            Text(a.title, fontSize = 13.sp, fontWeight = FontWeight.Black, color = Ink, textAlign = TextAlign.Center)
                            Text(a.desc, fontSize = 11.sp, color = Muted, textAlign = TextAlign.Center)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun Stat(v: String, l: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Color.White).padding(14.dp)) {
        Text(v, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ink)
        Text(l, fontSize = 14.sp, color = Muted, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Legend(c: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(c))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 12.sp, color = Muted, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Calendar(r: Calc) {
    val s = Repo.state
    val today = r.today
    val wd = today.dayOfWeek.value - 1 // 0 = lunes
    var start = today.minusDays((wd + 28).toLong())
    val startMonday = s.startDate.minusDays((s.startDate.dayOfWeek.value - 1).toLong())
    if (startMonday.isAfter(start)) start = startMonday
    val endSunday = today.plusDays((6 - wd).toLong())
    Row {
        Content.DOW_S.drop(1).forEach {
            Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp, color = Muted, fontWeight = FontWeight.ExtraBold)
        }
    }
    var d = start
    while (!d.isAfter(endSunday)) {
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0 until 7) {
                val day = r.map[d]
                val before = d.isBefore(s.startDate)
                val future = d.isAfter(today)
                val (bg, fg) = when {
                    before -> Color.Transparent to Color.Transparent
                    future -> Chip to Color(0xFFB9AAA0)
                    day == null -> Chip to Muted
                    day.status == St.DONE -> Ok to Color.White
                    day.status == St.SHIELD -> Blue to Color.White
                    day.status == St.HALF -> Color(0xFFE8A39D) to Color.White
                    day.status == St.MISS -> Color(0xFFF3C9C5) to Bad
                    else -> Color.White to Pri
                }
                Box(
                    Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .then(if (day?.status == St.PENDING) Modifier.border(2.dp, Pri2, RoundedCornerShape(10.dp)) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    if (!before) Text("${d.dayOfMonth}", color = fg, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
                d = d.plusDays(1)
            }
        }
    }
}

@Composable
private fun StepsChart(data: List<Triple<Int, Int, St>>) {
    val max = (data.maxOf { maxOf(it.first, it.second) }.coerceAtLeast(1000) * 1.1f)
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val bw = size.width / data.size
        val h = size.height
        data.forEachIndexed { i, (steps, goal, st) ->
            val bh = (steps / max * h).coerceAtLeast(3f)
            val col = when (st) {
                St.DONE -> Ok; St.SHIELD -> Blue; St.PENDING -> Pri2; St.HALF -> Color(0xFFE8A39D); else -> Color(0xFFF3C9C5)
            }
            drawRoundRect(
                color = col,
                topLeft = Offset(i * bw + bw * 0.18f, h - bh),
                size = Size(bw * 0.64f, bh),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
            )
        }
        for (i in 0 until data.size - 1) {
            val y1 = h - data[i].second / max * h
            val y2 = h - data[i + 1].second / max * h
            drawLine(
                color = Ink, start = Offset(i * bw + bw / 2, y1), end = Offset((i + 1) * bw + bw / 2, y2),
                strokeWidth = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )
        }
    }
}

@Composable
private fun WeightChart(ws: List<Weight>, target: Double?) {
    val vals = ws.map { it.kg } + listOfNotNull(target)
    var lo = vals.min()
    var hi = vals.max()
    if (hi - lo < 2) { lo -= 1; hi += 1 }
    val pad = (hi - lo) * 0.12
    lo -= pad; hi += pad
    val d0 = LocalDate.parse(ws.first().date).toEpochDay()
    val d1 = LocalDate.parse(ws.last().date).toEpochDay()
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val w = size.width
        val h = size.height
        fun x(d: String): Float {
            val e = LocalDate.parse(d).toEpochDay()
            return (if (d1 == d0) 0.5f else ((e - d0).toFloat() / (d1 - d0))) * (w - 30f) + 15f
        }
        fun y(v: Double): Float = (h - (v - lo) / (hi - lo) * h).toFloat()
        if (target != null) {
            drawLine(Ok, Offset(0f, y(target)), Offset(w, y(target)), strokeWidth = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
        }
        for (i in 0 until ws.size - 1) {
            drawLine(Pri, Offset(x(ws[i].date), y(ws[i].kg)), Offset(x(ws[i + 1].date), y(ws[i + 1].kg)), strokeWidth = 7f)
        }
        ws.forEach {
            drawCircle(Color.White, 9f, Offset(x(it.date), y(it.kg)))
            drawCircle(Pri, 9f, Offset(x(it.date), y(it.kg)), style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
        }
    }
}

/* ---------------- PREMIOS ---------------- */

@Composable
fun PremiosScreen(r: Calc, onSettings: () -> Unit) {
    val s = Repo.state
    LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        item { Header(r, onSettings) }
        item { H1("Premios 🎁", Modifier.padding(top = 8.dp)) }
        item {
            CardBox(GoldBg) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Body("Tus puntos para gastar", color = Gold, size = 15)
                    Text("⭐ ${fmt(r.balance)}", fontSize = 42.sp, fontWeight = FontWeight.Black, color = Ink)
                    Body("Ganados: ${fmt(r.earned)} · Gastados: ${fmt(r.spent)}", color = Gold, size = 14)
                }
            }
        }
        item {
            CardBox {
                H3("Cómo se ganan puntos")
                Body(
                    "✅ Cumplir el reto del día: 100\n" +
                        "🔥 Racha: +10 por cada día seguido (hasta +100)\n" +
                        "🚀 Pasarte un 25 % del reto: +50\n" +
                        "🎁 Cofre sorpresa al cumplir: de 50 a 300\n" +
                        "⚖️ Pesarte (una vez por semana): +20\n" +
                        "🏅 Cada logro desbloqueado: +50",
                    Modifier.padding(top = 6.dp), size = 15
                )
            }
        }
        item {
            CardBox {
                H3("Tienda")
                ShopRow("🛡️", "Escudo", "Salva un día fallado: no pierdes la racha ni la ${s.cheatName}. Tienes ${r.shieldStock}.", Content.SHIELD_COST, r.balance) {
                    UiBus.confirm = ConfirmData("🛡️", "Comprar un escudo", "Cuesta ${fmt(Content.SHIELD_COST)} puntos (unos 4-5 días de reto). Te quedarán ${fmt(r.balance - Content.SHIELD_COST)}.", "Comprar") {
                        Repo.update { purchases.add(Purchase(LocalDate.now().toString(), "shield", "Escudo", "🛡️", Content.SHIELD_COST)) }
                        UiBus.celebrate("🛡️", "¡Escudo comprado!", "Úsalo cuando falles un día para salvar la ${s.cheatName}.")
                    }
                }
                s.rewards.forEach { rw ->
                    ShopRow(
                        rw.emoji, rw.name,
                        if (r.balance >= rw.cost) "¡Ya te lo puedes canjear!" else "Te faltan ${fmt(rw.cost - r.balance)} puntos",
                        rw.cost, r.balance
                    ) {
                        UiBus.confirm = ConfirmData(rw.emoji, rw.name, "Cuesta ${fmt(rw.cost)} puntos. Te quedarán ${fmt(r.balance - rw.cost)}.", "Canjear") {
                            Repo.update { purchases.add(Purchase(LocalDate.now().toString(), "reward", rw.name, rw.emoji, rw.cost)) }
                            UiBus.celebrate("🥳", "¡Premio canjeado!", "Enséñale esta pantalla a tu familia: ${rw.name}", "Hecho")
                            es.familia.pasoapaso.net.Telegram.sendAsync("🎁 ${s.name} ha canjeado un premio: ${rw.emoji} ${rw.name}. ¡A cumplir!")
                        }
                    }
                }
                Body("Los premios los elige tu familia en ⚙️ Ajustes.", Modifier.padding(top = 8.dp), color = Muted, size = 13)
            }
        }
        if (s.purchases.isNotEmpty()) item {
            CardBox {
                H3("Canjeados")
                s.purchases.takeLast(15).reversed().forEach { p ->
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Body("${p.emoji} ${p.name}", Modifier.weight(1f), size = 15)
                        val d = try { Content.shortDate(LocalDate.parse(p.date)) } catch (e: Exception) { "" }
                        Body("$d · ${fmt(p.cost)}", color = Muted, size = 14)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun ShopRow(emoji: String, name: String, desc: String, cost: Int, balance: Int, onBuy: () -> Unit) {
    val can = balance >= cost
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 30.sp, modifier = Modifier.width(44.dp), textAlign = TextAlign.Center)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Body(name, bold = true)
            Body(desc, color = Muted, size = 14)
        }
        Spacer(Modifier.width(8.dp))
        BigButton(fmt(cost), if (can) Pri else Chip, if (can) Color.White else Muted, Modifier.width(96.dp), enabled = can, onClick = onBuy)
    }
}

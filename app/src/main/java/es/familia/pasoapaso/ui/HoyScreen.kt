package es.familia.pasoapaso.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import es.familia.pasoapaso.data.Repo
import es.familia.pasoapaso.health.HealthSync
import es.familia.pasoapaso.logic.Calc
import es.familia.pasoapaso.logic.Content
import es.familia.pasoapaso.logic.Content.fmt
import es.familia.pasoapaso.logic.Engine
import es.familia.pasoapaso.logic.St
import es.familia.pasoapaso.net.Telegram
import es.familia.pasoapaso.work.Events
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun Header(r: Calc, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill("${r.levelInfo.emoji} ${r.levelInfo.name}", GoldBg, Gold)
            Pill("🔥 ${r.curStreak}", Color(0xFFFFE6D6), Color(0xFFC2410C))
            Pill("⭐ ${fmt(r.balance)}")
        }
        Text(
            "⚙️", fontSize = 24.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .clickable { onSettings() }
                .padding(10.dp)
        )
    }
}

@Composable
fun HoyScreen(r: Calc, onSettings: () -> Unit) {
    val s = Repo.state
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val t = r.todayDay
    var hcOk by remember { mutableStateOf<Boolean?>(null) }
    var showEdit by remember { mutableStateOf<LocalDate?>(null) }
    var syncing by remember { mutableStateOf(false) }

    val hcLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        scope.launch {
            hcOk = HealthSync.hasPermission(ctx)
            HealthSync.sync(ctx)
            Events.run(ctx)
        }
    }
    LaunchedEffect(Unit) { hcOk = HealthSync.hasPermission(ctx) }

    LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        item { Header(r, onSettings) }
        if (t == null) {
            item { CardBox { Body("La aventura empieza el ${Content.niceDate(s.startDate)}.") } }
            return@LazyColumn
        }
        item {
            val h = LocalTime.now().hour
            val hi = if (h < 13) "Buenos días" else if (h < 21) "Buenas tardes" else "Buenas noches"
            H1("$hi, ${s.name} 👋", Modifier.padding(top = 8.dp))
            Body("${Content.cap(Content.niceDate(r.today))} · Día ${t.idx} de tu reto", color = Muted)
            Spacer(Modifier.height(6.dp))
        }

        if (r.cheat.status == "won") item {
            CardBox(GoldBg) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🍕🍰", fontSize = 50.sp)
                    H3("¡Hoy toca ${s.cheatName}!")
                    Body("Te la has ganado cumpliendo toda la semana. ¡Disfrútala sin culpa!", align = TextAlign.Center)
                }
            }
        }

        // Reto del día (bloqueado / desbloqueado)
        val isRevealed = s.revealed.contains(r.today.toString()) || t.steps > 0
        if (!isRevealed) item {
            LockCard(t.idx) {
                Repo.update { revealed.add(r.today.toString()) }
                UiBus.celebrate("🔓", "Reto del día ${t.idx}", "Hoy toca: ${fmt(t.goal)} pasos.\n\n${Content.pick(Content.CHEERS_TODAY, r.today.toString())}", "¡A por él!")
            }
        } else item {
            CardBox {
                if (r.lastEased) Pill("💙 Hemos bajado un poco el reto para que vuelvas con fuerza", BlueBg, Blue, Modifier.padding(bottom = 6.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Ring(t.steps, t.goal) }
                Body(
                    if (t.status == St.DONE) Content.pick(Content.CHEERS_DONE, r.today.toString()) else Content.pick(Content.CHEERS_TODAY, r.today.toString()),
                    Modifier.fillMaxWidth().padding(top = 6.dp), color = Muted, align = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                if (t.status == St.DONE) {
                    Body(
                        "Has ganado +${t.pts} puntos hoy" + (if (t.bonus > 0) " (incluye ${t.bonus} de bonus)" else "") + ".\n" +
                            (if (r.nextGoal > t.goal) "Mañana se desbloquea: ${fmt(r.nextGoal)} pasos 🔓" else "Mañana repites ${fmt(r.nextGoal)} pasos. ¡Pronto sube!"),
                        Modifier.fillMaxWidth(), align = TextAlign.Center
                    )
                } else {
                    val left = t.goal - t.steps
                    Body(
                        "Te faltan ${fmt(left)} pasos ≈ ${maxOf(1, Math.round(left / 100.0).toInt())} minutos andando",
                        Modifier.fillMaxWidth(), align = TextAlign.Center, bold = true
                    )
                    if (t.steps * 2 < t.goal) Body(
                        "Con ${fmt((t.goal + 1) / 2)} pasos salvas al menos la racha (medio reto).",
                        Modifier.fillMaxWidth().padding(top = 4.dp), color = Muted, size = 14, align = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(12.dp))
                when (hcOk) {
                    true -> {
                        val last = if (s.lastSync > 0) Instant.ofEpochMilli(s.lastSync).atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("HH:mm")) else "—"
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Body(
                                if (s.manual.contains(r.today.toString())) "✏️ Pasos apuntados a mano"
                                else "🔄 Pasos de Samsung Health · $last",
                                Modifier.weight(1f), color = Muted, size = 14
                            )
                            TextButton(onClick = {
                                syncing = true
                                scope.launch { HealthSync.sync(ctx); Events.run(ctx); syncing = false }
                            }) { Text(if (syncing) "…" else "Actualizar", fontWeight = FontWeight.ExtraBold, color = Pri) }
                        }
                        TextButton(onClick = { showEdit = r.today }) { Text("✏️ Corregir a mano", color = Muted) }
                    }
                    else -> {
                        if (HealthSync.available(ctx)) {
                            BigButton("🔗 Conectar con Samsung Health", Blue) { hcLauncher.launch(HealthSync.PERMISSIONS) }
                            Body(
                                "Así los pasos se apuntan solos. Antes, en Samsung Health → Ajustes → Health Connect, activa «Pasos».",
                                Modifier.padding(top = 6.dp), color = Muted, size = 14
                            )
                        } else if (HealthSync.needsUpdate(ctx)) {
                            BigButton("Instalar Health Connect", Blue) {
                                ctx.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${HealthSync.PROVIDER}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        BigButton("✏️ Apuntar pasos a mano", Chip, Ink) { showEdit = r.today }
                    }
                }
            }
        }

        // Cofre sorpresa
        if (r.unopenedChests.isNotEmpty()) item {
            ChestCard(r.unopenedChests.size) {
                val d = r.unopenedChests.last()
                val ch = Engine.chestFor(d)
                Repo.update { chests.add(d.toString()) }
                UiBus.celebrate(ch.emoji, "¡Cofre abierto!", ch.label, "¡Bien!")
            }
        }

        // Mensajes de la familia
        item { FamilyCard(r) }

        // Comida libre
        item { CheatCard(r) }

        // Ayer
        r.map[r.today.minusDays(1)]?.let { y ->
            item {
                CardBox {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val icon = when (y.status) { St.DONE -> "✅"; St.SHIELD -> "🛡️"; St.HALF -> "🌓"; else -> "❌" }
                        Body("Ayer: ${fmt(y.steps)} / ${fmt(y.goal)} $icon", Modifier.weight(1f), bold = true)
                        TextButton(onClick = { showEdit = y.date }) { Text("Corregir", color = Pri, fontWeight = FontWeight.ExtraBold) }
                    }
                }
            }
        }

        item {
            CardBox(BlueBg) {
                Row {
                    Text("💡", fontSize = 28.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        H3("Consejo del día")
                        Body(Content.pick(Content.TIPS, r.today.toString() + "tip"))
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    showEdit?.let { d -> StepsDialog(d, r) { showEdit = null } }
}

@Composable
private fun LockCard(idx: Int, onOpen: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "lock")
    val angle by inf.animateFloat(
        initialValue = -10f, targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "wob"
    )
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFFF8A4C), Pri, Color(0xFFD9481C))))
            .clickable { onOpen() }
            .padding(vertical = 30.dp, horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🔒", fontSize = 64.sp, modifier = Modifier.rotate(angle))
        Text("Reto del día $idx", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(top = 10.dp))
        Text("Tu nuevo objetivo está listo.\nToca para desbloquearlo", fontSize = 17.sp, color = Color.White, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ChestCard(count: Int, onOpen: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "chest")
    val scale by inf.animateFloat(1f, 1.15f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "s")
    CardBox(GoldBg, Modifier.clickable { onOpen() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🎁", fontSize = (44 * scale).sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                H3(if (count > 1) "Tienes $count cofres sorpresa" else "¡Tienes un cofre sorpresa!")
                Body("Toca para abrirlo: puntos extra… ¡o un escudo!", color = Gold, size = 15)
            }
        }
    }
}

@Composable
private fun FamilyCard(r: Calc) {
    val s = Repo.state
    val recent = s.cheers.takeLast(4).reversed()
    CardBox {
        H3("💌 Tu familia")
        if (!Telegram.configured(s)) {
            Body("Cuando configuréis el grupo familiar (⚙️ Ajustes), aquí verás sus mensajes de ánimo.", Modifier.padding(top = 4.dp), color = Muted, size = 15)
        } else if (recent.isEmpty()) {
            Body("Tu familia verá en Telegram cada reto que cumplas. Sus mensajes aparecerán aquí.", Modifier.padding(top = 4.dp), color = Muted, size = 15)
        } else {
            recent.forEach { c ->
                Row(Modifier.padding(top = 10.dp)) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(PriSoft),
                        contentAlignment = Alignment.Center
                    ) { Text(c.from.take(1).uppercase(), fontWeight = FontWeight.Black, color = Pri, fontSize = 18.sp) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        val d = try { Content.shortDate(LocalDate.parse(c.date)) } catch (e: Exception) { "" }
                        Body("${c.from} · $d", color = Muted, size = 13, bold = true)
                        Body(c.text)
                    }
                }
            }
        }
    }
}

@Composable
private fun CheatCard(r: Calc) {
    val s = Repo.state
    val c = r.cheat
    val dow = Content.DOW[c.day.dayOfWeek.value]
    val name = Content.cap(s.cheatName)
    val bg = when (c.status) { "lost" -> BadBg; "won" -> GoldBg; else -> Color.White }
    CardBox(bg) {
        Row {
            Text(when (c.status) { "lost" -> "😢"; "won" -> "🏆"; else -> "🍕" }, fontSize = 40.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                when (c.status) {
                    "lost" -> {
                        H3("$name del $dow: perdida")
                        Body("No se cumplió el reto del ${Content.niceDate(c.failed.first())}. Esta semana toca comer sano… ¡la próxima la recuperas!", size = 15)
                    }
                    "won" -> {
                        H3("¡$name ganada!")
                        Body("Semana completa. Disfrútala hoy.", size = 15)
                    }
                    else -> {
                        H3("$name del $dow: en juego")
                        Body(
                            "Cumple el reto todos los días hasta el $dow para ganarla. Si fallas uno, se pierde. " +
                                (if (c.daysLeft == 1) "¡Es mañana!" else "Faltan ${c.daysLeft} días."),
                            color = Muted, size = 15
                        )
                    }
                }
            }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            c.items.forEach { (d, st) ->
                Dot(Content.DOW_S[d.dayOfWeek.value], st)
            }
            Dot(Content.DOW_S[c.day.dayOfWeek.value], null)
        }
        if (c.status == "lost") {
            Spacer(Modifier.height(12.dp))
            if (r.shieldStock > 0) {
                val f = c.failed.first()
                BigButton("🛡️ Usar un escudo para salvar el ${Content.DOW[f.dayOfWeek.value]}", Blue) {
                    UiBus.confirm = ConfirmData(
                        "🛡️", "¿Usar un escudo?",
                        "Salvará el ${Content.niceDate(f)}: mantienes la racha y la ${s.cheatName} sigue en juego.",
                        "Usar escudo"
                    ) {
                        Repo.update { shields.add(f.toString()); flags.remove("lost:${c.day}") }
                        Telegram.sendAsync("🛡️ ${s.name} ha usado un escudo para salvar el ${Content.niceDate(f)}. ¡La ${s.cheatName} sigue en juego!")
                    }
                }
                Body("Tienes ${r.shieldStock} escudo${if (r.shieldStock > 1) "s" else ""}", Modifier.fillMaxWidth().padding(top = 4.dp), color = Muted, size = 13, align = TextAlign.Center)
            } else {
                Body("Consejo: consigue un 🛡️ escudo en Premios o en un cofre para salvar un día malo.", color = Muted, size = 14)
            }
        }
    }
}

@Composable
private fun Dot(label: String, st: St?) {
    val (bg, fg, txt) = when (st) {
        St.DONE -> Triple(Ok, Color.White, "✓")
        St.SHIELD -> Triple(Blue, Color.White, "🛡")
        St.MISS -> Triple(Bad, Color.White, "✗")
        St.HALF -> Triple(Color(0xFFE8A39D), Color.White, "½")
        St.PENDING -> Triple(PriSoft, Pri, "•")
        null -> Triple(GoldBg, Ink, "🍕")
        else -> Triple(Chip, Muted, "")
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            Text(txt, color = fg, fontWeight = FontWeight.Black, fontSize = 14.sp)
        }
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Muted)
    }
}

@Composable
private fun StepsDialog(date: LocalDate, r: Calc, onClose: () -> Unit) {
    val s = Repo.state
    val key = date.toString()
    var v by remember { mutableStateOf((s.days[key] ?: 0).let { if (it > 0) it.toString() else "" }) }
    val day = r.map[date]
    val isToday = date == r.today
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color.White,
        title = { Text(if (isToday) "Pasos de hoy" else "Pasos del ${Content.niceDate(date)}", fontWeight = FontWeight.Black) },
        text = {
            Column {
                if (day != null) Body("Reto: ${fmt(day.goal)} pasos", color = Muted)
                Spacer(Modifier.height(8.dp))
                NumField(v, { v = it.filter { ch -> ch.isDigit() }.take(6) }, "Pasos totales del día")
                if (s.manual.contains(key)) {
                    TextButton(onClick = {
                        Repo.update { manual.remove(key) }
                        onClose()
                    }) { Text("Volver a usar los pasos de Samsung Health", color = Blue) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val n = v.toIntOrNull()
                if (n != null && n in 0..200000) {
                    Repo.update { days[key] = n; manual.add(key) }
                }
                onClose()
            }) { Text("Guardar", fontWeight = FontWeight.ExtraBold, color = Ok, fontSize = 17.sp) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancelar", color = Muted) } }
    )
}

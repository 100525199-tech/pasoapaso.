package es.familia.pasoapaso.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import es.familia.pasoapaso.data.Repo
import es.familia.pasoapaso.data.Reward
import es.familia.pasoapaso.data.Weight
import es.familia.pasoapaso.health.HealthSync
import es.familia.pasoapaso.logic.Calc
import es.familia.pasoapaso.logic.Content
import es.familia.pasoapaso.logic.Content.fmt
import es.familia.pasoapaso.net.Telegram
import es.familia.pasoapaso.work.Events
import es.familia.pasoapaso.work.Notifier
import kotlinx.coroutines.launch
import java.time.LocalDate

private val DAY_OPTIONS = listOf(1, 2, 3, 4, 5, 6, 7).map { it.toString() to Content.cap(Content.DOW[it]).take(3) }

private fun parseKg(v: String): Double? = v.replace(',', '.').toDoubleOrNull()?.takeIf { it in 30.0..250.0 }

@Composable
fun AjustesScreen(r: Calc, onBack: () -> Unit) {
    val s = Repo.state
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(s.name) }
    var female by remember { mutableStateOf(if (s.female) "f" else "m") }
    var startSteps by remember { mutableStateOf(s.startSteps.toString()) }
    var maxSteps by remember { mutableStateOf(s.maxSteps.toString()) }
    var pace by remember { mutableStateOf(s.pace) }
    var cheatDay by remember { mutableStateOf(s.cheatDay.toString()) }
    var cheatName by remember { mutableStateOf(s.cheatName) }
    var sw by remember { mutableStateOf(s.startWeight?.toString() ?: "") }
    var tw by remember { mutableStateOf(s.targetWeight?.toString() ?: "") }
    var len by remember { mutableStateOf(s.stepLen.toString()) }

    var token by remember { mutableStateOf(s.tgToken) }
    var tgMsg by remember { mutableStateOf<String?>(null) }
    var tgBusy by remember { mutableStateOf(false) }
    var alerts by remember { mutableStateOf(s.familyAlerts) }

    val rewards = remember { mutableStateListOf<Reward>().apply { addAll(s.rewards) } }

    var hcOk by remember { mutableStateOf(false) }
    val hcLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        scope.launch { hcOk = HealthSync.hasPermission(ctx); HealthSync.sync(ctx) }
    }
    LaunchedEffect(Unit) { hcOk = HealthSync.hasPermission(ctx) }

    LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp).imePadding()) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                H1("Ajustes ⚙️", Modifier.weight(1f))
                TextButton(onClick = onBack) { Text("Volver", color = Pri, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp) }
            }
        }

        // ---- Samsung Health ----
        item {
            CardBox {
                H3("🔗 Samsung Health")
                if (hcOk) {
                    Body("✅ Conectado. Los pasos se leen solos desde Health Connect.", Modifier.padding(top = 4.dp), size = 15)
                } else {
                    Body(
                        "1. Abre Samsung Health → menú (☰ o ⋮) → Ajustes → Health Connect y permite compartir «Pasos».\n" +
                            "2. Vuelve aquí y pulsa el botón.",
                        Modifier.padding(vertical = 6.dp), size = 15
                    )
                    when {
                        HealthSync.available(ctx) -> BigButton("Conectar pasos", Blue) { hcLauncher.launch(HealthSync.PERMISSIONS) }
                        HealthSync.needsUpdate(ctx) -> BigButton("Instalar / actualizar Health Connect", Blue) {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${HealthSync.PROVIDER}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        else -> Body("Este móvil no tiene Health Connect. Se pueden apuntar los pasos a mano.", color = Muted, size = 14)
                    }
                }
            }
        }

        // ---- Notificaciones y batería ----
        item {
            CardBox {
                H3("🔔 Avisos en el móvil")
                Body(
                    "La app avisa por la mañana (reto desbloqueado), por la tarde si va justo de pasos, a las 20:30 si falta, " +
                        "y cuando llega un mensaje de la familia.",
                    Modifier.padding(vertical = 6.dp), size = 15
                )
                if (!Notifier.canNotify(ctx)) {
                    BigButton("Activar notificaciones", Blue) {
                        ctx.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Body("En Samsung, para que los avisos lleguen a su hora: Batería → «Sin restricciones» para Paso a Paso.", color = Muted, size = 14)
                Spacer(Modifier.height(6.dp))
                BigButton("Abrir ajustes de batería de la app", Chip, Ink) {
                    ctx.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }

        // ---- Telegram ----
        item {
            CardBox {
                H3("👨‍👩‍👧 Grupo familiar de Telegram")
                if (Telegram.configured(s)) {
                    Body("✅ Conectado al grupo «${s.tgChatTitle}».", Modifier.padding(top = 4.dp), size = 15)
                } else {
                    Body(
                        "1. En Telegram, abre @BotFather, escribe /newbot y sigue los pasos. Te dará un «token».\n" +
                            "2. Crea un grupo con la familia y añade el bot.\n" +
                            "3. Escribe /start en el grupo.\n" +
                            "4. Pega aquí el token y pulsa «Buscar grupo».",
                        Modifier.padding(vertical = 6.dp), size = 15
                    )
                }
                TextIn(token, { token = it.trim() }, "Token del bot")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton(if (tgBusy) "Buscando…" else "Buscar grupo", Blue, modifier = Modifier.weight(1f), enabled = !tgBusy && token.isNotBlank()) {
                        tgBusy = true
                        tgMsg = null
                        scope.launch {
                            val (groups, err) = Telegram.findGroups(token)
                            if (err != null) {
                                tgMsg = "⚠️ $err"
                            } else {
                                val g = groups.last()
                                val off = Telegram.latestOffset(token)
                                val user = Telegram.botUsername(token) ?: ""
                                Repo.update { tgToken = token; tgChatId = g.id; tgChatTitle = g.title; tgOffset = off; tgBotUser = user }
                                Telegram.setCommands(token, Repo.state.name)
                                val nm = Repo.state.name
                                val ok = Telegram.send(
                                    "👋 ¡Hola, familia! Soy ${if (user.isNotBlank()) "@$user" else "el bot"}, el bot de los pasos de $nm.\n" +
                                        "Os avisaré cuando $nm cumpla su reto, si va justo de pasos por la noche y si gana o pierde la ${Repo.state.cheatName}.\n\n" +
                                        "💌 Para mandarle ánimos a $nm: responded a mis mensajes, o escribid /animo seguido del mensaje. Le llegará al móvil.\n" +
                                        "📊 Para ver cómo va: /estado (tocad «/» y elegid el de $nm si hay varios bots)."
                                )
                                tgMsg = if (ok) "✅ Conectado a «${g.title}». Mirad el grupo: os he saludado." else "⚠️ Encontré «${g.title}» pero no pude escribir en él."
                            }
                            tgBusy = false
                        }
                    }
                    if (Telegram.configured(s)) BigButton("Probar", Chip, Ink, Modifier.weight(1f)) {
                        scope.launch {
                            val ok = Telegram.send(Events.statusText())
                            tgMsg = if (ok) "✅ Mensaje enviado al grupo." else "⚠️ No se pudo enviar. ¿Hay internet?"
                        }
                    }
                }
                tgMsg?.let { Body(it, Modifier.padding(top = 8.dp), size = 15) }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Body("Enviar avisos a la familia", Modifier.weight(1f), bold = true)
                    Switch(checked = alerts, onCheckedChange = { alerts = it; Repo.update { familyAlerts = it } })
                }
                if (Telegram.configured(s)) TextButton(onClick = {
                    UiBus.confirm = ConfirmData("👋", "¿Desconectar Telegram?", "Dejarán de llegar avisos al grupo.", "Desconectar", true) {
                        Repo.update { tgChatId = ""; tgChatTitle = ""; tgOffset = 0L }
                    }
                }) { Text("Desconectar grupo", color = Bad) }
            }
        }

        // ---- Reto ----
        item {
            CardBox {
                H3("🎯 El reto")
                TextIn(name, { name = it }, "Nombre", Modifier.fillMaxWidth().padding(top = 8.dp))
                Body("Textos y niveles en", Modifier.padding(top = 12.dp, bottom = 6.dp), bold = true)
                Choice(listOf("f" to "Femenino", "m" to "Masculino"), female) { female = it }
                Body("Reto inicial", Modifier.padding(top = 12.dp, bottom = 6.dp), bold = true)
                Choice(listOf(1500, 2000, 2500, 3000, 3500, 4000, 5000, 6000).map { it.toString() to fmt(it) }, startSteps) { startSteps = it }
                Body("Reto máximo", Modifier.padding(top = 12.dp, bottom = 6.dp), bold = true)
                Choice(listOf(6000, 7000, 8000, 9000, 10000, 12000).map { it.toString() to fmt(it) }, maxSteps) { maxSteps = it }
                Body("Ritmo de subida", Modifier.padding(top = 12.dp, bottom = 6.dp), bold = true)
                Choice(Content.PACES.map { it.id to it.label }, pace) { pace = it }
                Body(Content.PACES.firstOrNull { it.id == pace }?.desc ?: "", color = Muted, size = 13)
                Body("Día de la comida libre", Modifier.padding(top = 12.dp, bottom = 6.dp), bold = true)
                Choice(DAY_OPTIONS, cheatDay) { cheatDay = it }
                TextIn(cheatName, { cheatName = it }, "¿Cómo la llamáis?", Modifier.fillMaxWidth().padding(top = 10.dp))
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumField(sw, { sw = it }, "Peso inicial (kg)", true, Modifier.weight(1f))
                    NumField(tw, { tw = it }, "Peso objetivo", true, Modifier.weight(1f))
                }
                NumField(len, { len = it }, "Longitud del paso (m)", true, Modifier.fillMaxWidth().padding(top = 10.dp))
                Spacer(Modifier.height(14.dp))
                BigButton("Guardar ajustes") {
                    val st = startSteps.toIntOrNull() ?: 3000
                    Repo.update {
                        this.name = name.trim().ifBlank { "Mamá" }
                        this.female = female == "f"
                        this.startSteps = st
                        this.maxSteps = maxOf(maxSteps.toIntOrNull() ?: 9000, st)
                        this.pace = pace
                        this.cheatDay = cheatDay.toIntOrNull() ?: 7
                        this.cheatName = cheatName.trim().ifBlank { "comida libre" }
                        this.startWeight = parseKg(sw)
                        this.targetWeight = parseKg(tw)
                        this.stepLen = len.replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.3..1.2 } ?: 0.65
                    }
                    UiBus.celebrate("✅", "Guardado", "Ajustes guardados.", "Vale")
                }
            }
        }

        // ---- Premios ----
        item {
            CardBox {
                H3("🎁 Premios de la tienda")
                Body("Pon premios que le hagan ilusión y que no sean comida (la comida libre ya es ese premio): planes, mimos o cosas para caminar. Como referencia: cumpliendo el reto se ganan unos 1.700-2.100 puntos por semana, y el escudo cuesta ${fmt(Content.SHIELD_COST)}.", color = Muted, size = 14)
                rewards.forEachIndexed { i, rw ->
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextIn(rw.emoji, { v -> rewards[i] = rw.copy(emoji = v.take(4)) }, "", Modifier.width(64.dp))
                        Spacer(Modifier.width(6.dp))
                        TextIn(rw.name, { v -> rewards[i] = rw.copy(name = v) }, "Premio", Modifier.weight(1f))
                        Spacer(Modifier.width(6.dp))
                        NumField(rw.cost.toString(), { v -> rewards[i] = rw.copy(cost = v.filter { it.isDigit() }.take(6).toIntOrNull() ?: 0) }, "Puntos", false, Modifier.width(96.dp))
                        TextButton(onClick = { rewards.removeAt(i) }) { Text("✕", color = Bad, fontSize = 18.sp) }
                    }
                }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton("+ Añadir", PriSoft, Pri, Modifier.weight(1f)) {
                        rewards.add(Reward("r" + System.currentTimeMillis(), "🎁", "Nuevo premio", 3000))
                    }
                    BigButton("Guardar premios", modifier = Modifier.weight(1f)) {
                        val list = rewards.map { it.copy(cost = maxOf(100, it.cost), name = it.name.ifBlank { "Premio" }) }
                        Repo.update { this.rewards = list.toMutableList() }
                        UiBus.celebrate("🎁", "Guardado", "Premios actualizados.", "Vale")
                    }
                }
            }
        }

        // ---- Cómo funciona ----
        item {
            CardBox {
                H3("ℹ️ Cómo funciona")
                Body(
                    "• Cada día se desbloquea un reto nuevo. Al cumplir retos, el siguiente sube 100 pasos según el ritmo, hasta el máximo.\n" +
                        "• Con la mitad del reto se salva la racha (medio reto), pero no da puntos ni cuenta para la comida libre.\n" +
                        "• Si se fallan 2 días seguidos, el reto baja 200 pasos para volver con fuerza.\n" +
                        "• La ${s.cheatName} del ${Content.DOW[s.cheatDay]} se gana cumpliendo los 7 días anteriores. Un día fallado la pierde, salvo que se use un 🛡️ escudo.\n" +
                        "• Cada reto cumplido da un 🎁 cofre sorpresa.\n" +
                        "• Si hay alguna condición de salud (corazón, rodillas, tensión…), conviene consultar el objetivo con el médico.",
                    Modifier.padding(top = 6.dp), size = 15
                )
            }
        }

        item {
            CardBox {
                H3("⚠️ Zona peligrosa")
                Body("Empezar de cero: borra pasos, puntos, peso y premios.", color = Muted, size = 14)
                Spacer(Modifier.height(8.dp))
                BigButton("Reiniciar todo", BadBg, Bad) {
                    UiBus.confirm = ConfirmData("⚠️", "¿Reiniciar todo?", "Se borrará todo el progreso. No se puede deshacer.", "Sí, borrar", true) {
                        Repo.reset()
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
fun SetupScreen() {
    var name by remember { mutableStateOf("") }
    var female by remember { mutableStateOf("f") }
    var startSteps by remember { mutableStateOf("3000") }
    var maxSteps by remember { mutableStateOf("9000") }
    var pace by remember { mutableStateOf("normal") }
    var cheatDay by remember { mutableStateOf("7") }
    var w by remember { mutableStateOf("") }
    var tw by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(horizontal = 16.dp)) {
        item {
            Column(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🚶‍♀️✨", fontSize = 60.sp)
                H1("Paso a Paso")
                Body(
                    "Retos de pasos que suben poco a poco, puntos, premios, cofres sorpresa y una comida libre semanal que hay que ganarse.",
                    color = Muted, align = TextAlign.Center
                )
            }
        }
        item {
            CardBox {
                TextIn(name, { name = it }, "¿Cómo te llamas?")
                Body("¿Para quién es?", Modifier.padding(top = 14.dp, bottom = 6.dp), bold = true)
                Choice(listOf("f" to "Para ella", "m" to "Para él"), female) { female = it }
                Body("¿Con cuántos pasos empezamos?", Modifier.padding(top = 14.dp), bold = true)
                Body("Mejor empezar por debajo de lo que haces ahora: los primeros días tienen que ser victorias.", Modifier.padding(bottom = 6.dp), color = Muted, size = 14)
                Choice(listOf(1500, 2000, 2500, 3000, 3500, 4000, 5000).map { it.toString() to fmt(it) }, startSteps) { startSteps = it }
                Body("¿Hasta dónde queremos llegar?", Modifier.padding(top = 14.dp, bottom = 6.dp), bold = true)
                Choice(listOf(7000, 8000, 9000, 10000).map { it.toString() to fmt(it) }, maxSteps) { maxSteps = it }
                Body("Ritmo de subida", Modifier.padding(top = 14.dp, bottom = 6.dp), bold = true)
                Choice(Content.PACES.map { it.id to it.label }, pace) { pace = it }
                Body(Content.PACES.firstOrNull { it.id == pace }?.desc ?: "", color = Muted, size = 13)
                Body("Día de la comida libre", Modifier.padding(top = 14.dp, bottom = 6.dp), bold = true)
                Choice(DAY_OPTIONS, cheatDay) { cheatDay = it }
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumField(w, { w = it }, "Peso actual (kg)", true, Modifier.weight(1f))
                    NumField(tw, { tw = it }, "Peso objetivo", true, Modifier.weight(1f))
                }
                Body("El peso es opcional.", Modifier.padding(top = 4.dp), color = Muted, size = 13)
                Spacer(Modifier.height(16.dp))
                BigButton("¡Empezar! 🚀") {
                    val today = LocalDate.now()
                    val kg = parseKg(w)
                    Repo.update {
                        this.name = name.trim().ifBlank { if (female == "f") "Mamá" else "Papá" }
                        this.female = female == "f"
                        this.startSteps = startSteps.toIntOrNull() ?: 3000
                        this.maxSteps = maxSteps.toIntOrNull() ?: 9000
                        this.pace = pace
                        this.cheatDay = cheatDay.toIntOrNull() ?: 7
                        this.startWeight = kg
                        this.targetWeight = parseKg(tw)
                        this.startDate = today
                        if (kg != null) weights.add(Weight(today.toString(), kg))
                        this.setupDone = true
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

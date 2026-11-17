package es.familia.pasoapaso

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import es.familia.pasoapaso.data.Repo
import es.familia.pasoapaso.health.HealthSync
import es.familia.pasoapaso.logic.Content.fmt
import es.familia.pasoapaso.logic.Engine
import es.familia.pasoapaso.logic.St
import es.familia.pasoapaso.ui.AjustesScreen
import es.familia.pasoapaso.ui.Bg
import es.familia.pasoapaso.ui.Body
import es.familia.pasoapaso.ui.CaminoScreen
import es.familia.pasoapaso.ui.GlobalDialogs
import es.familia.pasoapaso.ui.H1
import es.familia.pasoapaso.ui.HoyScreen
import es.familia.pasoapaso.ui.Ink
import es.familia.pasoapaso.ui.Muted
import es.familia.pasoapaso.ui.PasoTheme
import es.familia.pasoapaso.ui.Pri
import es.familia.pasoapaso.ui.PriSoft
import es.familia.pasoapaso.ui.PremiosScreen
import es.familia.pasoapaso.ui.ProgresoScreen
import es.familia.pasoapaso.ui.SetupScreen
import es.familia.pasoapaso.ui.UiBus
import es.familia.pasoapaso.work.AppVisibility
import es.familia.pasoapaso.work.Events
import es.familia.pasoapaso.work.Notifier
import es.familia.pasoapaso.work.SyncWorker
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Repo.init(this)
        Notifier.channels(this)
        SyncWorker.schedule(this)
        setContent { PasoTheme { AppRoot() } }
    }

    override fun onResume() {
        super.onResume()
        AppVisibility.visible = true
        lifecycleScope.launch {
            HealthSync.sync(this@MainActivity)
            Events.run(this@MainActivity)
        }
    }

    override fun onPause() {
        super.onPause()
        AppVisibility.visible = false
    }
}

/** Pantalla que Health Connect muestra para explicar por qué la app pide los pasos. */
class PrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PasoTheme {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Bg)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                ) {
                    H1("Paso a Paso y tus datos")
                    Body(
                        "Paso a Paso solo lee tu número de pasos de cada día para comprobar si cumples el reto. " +
                            "Los pasos se guardan únicamente en este móvil. Si configuras el grupo familiar de Telegram, " +
                            "la app envía a ese grupo los avisos del reto (pasos del día, rachas y logros). " +
                            "No se comparte nada más ni con nadie más.",
                        Modifier.padding(top = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AppRoot() {
    val tick by Repo.tick.collectAsState()
    val ctx = LocalContext.current
    val s = Repo.state

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    Box(Modifier.fillMaxSize().background(Bg)) {
        if (!s.setupDone) {
            SetupScreen()
        } else {
            val r = remember(tick) { Engine.compute(Repo.state) }
            var tab by rememberSaveable { mutableStateOf("hoy") }

            // Pide permiso de notificaciones una vez
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= 33 && !Notifier.canNotify(ctx)) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            // Celebración cuando se cumple el reto con la app abierta
            val prevDone = remember { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(tick) {
                val done = r.todayDay?.status == St.DONE
                if (prevDone.value == false && done) {
                    val t = r.todayDay!!
                    UiBus.celebrate(
                        "🎉", "¡Reto cumplido!",
                        "${fmt(t.steps)} pasos de ${fmt(t.goal)}.\n+${t.pts} puntos" +
                            (if (t.streak > 1) " · 🔥 racha de ${t.streak} días" else "") +
                            "\n\n¡Abre tu cofre sorpresa! 🎁", "¡Yupi!"
                    )
                }
                prevDone.value = done
            }

            Scaffold(
                containerColor = Bg,
                bottomBar = {
                    NavigationBar(containerColor = Color.White) {
                        val tabs = listOf(
                            Triple("hoy", "🏠", "Hoy"), Triple("camino", "🐚", "Camino"),
                            Triple("progreso", "📈", "Progreso"), Triple("premios", "🎁", "Premios")
                        )
                        tabs.forEach { (id, emo, label) ->
                            NavigationBarItem(
                                selected = tab == id,
                                onClick = { tab = id },
                                icon = { Text(emo, fontSize = 22.sp) },
                                label = { Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedTextColor = Pri, unselectedTextColor = Muted, indicatorColor = PriSoft
                                )
                            )
                        }
                    }
                }
            ) { pad ->
                Box(Modifier.padding(pad)) {
                    when (tab) {
                        "hoy" -> HoyScreen(r, onSettings = { tab = "ajustes" })
                        "camino" -> CaminoScreen(r, onSettings = { tab = "ajustes" })
                        "progreso" -> ProgresoScreen(r, onSettings = { tab = "ajustes" })
                        "premios" -> PremiosScreen(r, onSettings = { tab = "ajustes" })
                        "ajustes" -> AjustesScreen(r, onBack = { tab = "hoy" })
                    }
                }
            }
        }
        GlobalDialogs()
    }
}

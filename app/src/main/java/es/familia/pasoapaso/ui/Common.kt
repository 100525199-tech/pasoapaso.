package es.familia.pasoapaso.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.familia.pasoapaso.logic.Content.fmt

val Bg = Color(0xFFFFF6EC)
val Ink = Color(0xFF2B2320)
val Muted = Color(0xFF7D6E66)
val Line = Color(0xFFF1E3D5)
val Chip = Color(0xFFF4ECE4)
val Pri = Color(0xFFEF6332)
val Pri2 = Color(0xFFFF9B54)
val PriSoft = Color(0xFFFFE8DA)
val Ok = Color(0xFF23945F)
val OkBg = Color(0xFFE3F5EA)
val Bad = Color(0xFFC9483F)
val BadBg = Color(0xFFFCE8E6)
val Gold = Color(0xFF9A6A00)
val GoldBg = Color(0xFFFFF3D1)
val Blue = Color(0xFF3B74CF)
val BlueBg = Color(0xFFE5EEFB)

@Composable
fun PasoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Pri, onPrimary = Color.White, secondary = Blue, background = Bg,
            surface = Color.White, onSurface = Ink, onBackground = Ink, surfaceContainer = Color.White
        ),
        content = content
    )
}

data class DialogData(val emoji: String, val title: String, val text: String, val button: String = "¡Genial!")
data class ConfirmData(val emoji: String, val title: String, val text: String, val yes: String, val danger: Boolean = false, val onYes: () -> Unit)

/** Diálogos globales de celebración y confirmación. */
object UiBus {
    var dialog by mutableStateOf<DialogData?>(null)
    var confirm by mutableStateOf<ConfirmData?>(null)
    fun celebrate(emoji: String, title: String, text: String, button: String = "¡Genial!") {
        dialog = DialogData(emoji, title, text, button)
    }
}

@Composable
fun GlobalDialogs() {
    UiBus.dialog?.let { d ->
        AlertDialog(
            onDismissRequest = { UiBus.dialog = null },
            confirmButton = { BigButton(d.button) { UiBus.dialog = null } },
            title = null,
            text = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(d.emoji, fontSize = 60.sp)
                    Text(d.title, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                    Text(d.text, fontSize = 17.sp, color = Ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                }
            },
            containerColor = Color.White
        )
    }
    UiBus.confirm?.let { c ->
        AlertDialog(
            onDismissRequest = { UiBus.confirm = null },
            confirmButton = {
                TextButton(onClick = { UiBus.confirm = null; c.onYes() }) {
                    Text(c.yes, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = if (c.danger) Bad else Ok)
                }
            },
            dismissButton = {
                TextButton(onClick = { UiBus.confirm = null }) { Text("Cancelar", fontSize = 17.sp, color = Muted) }
            },
            text = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(c.emoji, fontSize = 52.sp)
                    Text(c.title, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Ink, textAlign = TextAlign.Center)
                    Text(c.text, fontSize = 16.sp, color = Ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                }
            },
            containerColor = Color.White
        )
    }
}

@Composable
fun CardBox(bg: Color = Color.White, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .padding(18.dp),
        content = content
    )
}

@Composable
fun H1(text: String, modifier: Modifier = Modifier) =
    Text(text, fontSize = 26.sp, fontWeight = FontWeight.Black, color = Ink, lineHeight = 30.sp, modifier = modifier)

@Composable
fun H3(text: String, modifier: Modifier = Modifier, color: Color = Ink) =
    Text(text, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = color, lineHeight = 23.sp, modifier = modifier)

@Composable
fun Body(text: String, modifier: Modifier = Modifier, color: Color = Ink, size: Int = 16, align: TextAlign? = null, bold: Boolean = false) =
    Text(
        text, fontSize = size.sp, color = color, lineHeight = (size + 6).sp, textAlign = align,
        fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Normal, modifier = modifier
    )

@Composable
fun Pill(text: String, bg: Color = Chip, fg: Color = Ink, modifier: Modifier = Modifier) {
    Text(
        text, color = fg, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
        modifier = modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

@Composable
fun BigButton(
    text: String,
    color: Color = Pri,
    textColor: Color = Color.White,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = textColor)
    ) {
        Text(text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun Choice(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (v, label) ->
            val on = v == selected
            Text(
                label,
                color = if (on) Color.White else Ink,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) Pri else Chip)
                    .clickable { onSelect(v) }
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            )
        }
    }
}

@Composable
fun ProgressBar(p: Float, color: Color = Pri, height: Dp = 14.dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Chip)
    ) {
        Box(
            Modifier
                .fillMaxWidth(p.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
fun NumField(value: String, onChange: (String) -> Unit, label: String, decimal: Boolean = false, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink),
        modifier = modifier
    )
}

@Composable
fun TextIn(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        textStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink),
        modifier = modifier
    )
}

@Composable
fun Ring(steps: Int, goal: Int) {
    val p = if (goal > 0) (steps.toFloat() / goal).coerceIn(0f, 1f) else 0f
    val anim by animateFloatAsState(targetValue = p, animationSpec = tween(900), label = "ring")
    val done = steps >= goal
    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 20.dp.toPx()
            val d = size.minDimension - sw
            val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
            drawArc(color = Chip, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = tl, size = Size(d, d), style = Stroke(sw))
            drawArc(
                color = if (done) Ok else Pri, startAngle = -90f, sweepAngle = 360f * anim, useCenter = false,
                topLeft = tl, size = Size(d, d), style = Stroke(sw, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(fmt(steps), fontSize = 40.sp, fontWeight = FontWeight.Black, color = Ink)
            Text("de ${fmt(goal)} pasos", fontSize = 16.sp, color = Muted, fontWeight = FontWeight.Bold)
            Pill(
                if (done) "✅ ¡Cumplido!" else "${(p * 100).toInt()} %",
                if (done) OkBg else Chip, if (done) Ok else Ink,
                Modifier.padding(top = 6.dp)
            )
        }
    }
}

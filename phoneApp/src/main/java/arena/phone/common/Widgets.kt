package arena.phone.common

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import arena.phone.Phone

@Composable
fun Title(s: String, size: Int = 36, color: Color = Color.White, mod: Modifier = Modifier) {
    Text(
        s.uppercase(),
        mod,
        color = color,
        fontFamily = Display,
        fontSize = size.sp,
        lineHeight = size.sp,
    )
}

@Composable
fun Copy(s: String, color: Color = Muted, size: Int = 15, mod: Modifier = Modifier) {
    Text(
        s,
        mod,
        color = color,
        fontSize = size.sp,
        lineHeight = (size + 5).sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
fun Tag(s: String, color: Color = Lime) {
    Text(
        s.uppercase(),
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.3.sp,
    )
}

val Round = RoundedCornerShape(18.dp)

@Composable
fun Tile(mod: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        mod.fillMaxWidth().background(Panel, Round).border(1.dp, Edge, Round).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun Key(s: String, mod: Modifier = Modifier, color: Color = Edge, click: () -> Unit) {
    Box(
        mod.fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(color)
            .clickable(onClick = click)
            .heightIn(min = 49.dp)
            .padding(horizontal = 5.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            s,
            color = if (color == Edge || color == Panel) Color.White else Ink,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun Meter(value: Float, color: Color = Lime) {
    Box(Modifier.fillMaxWidth().height(8.dp).clip(Round).background(Edge)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(value.coerceIn(0f, 1f)).background(color, Round))
    }
}

@Composable
fun Page(p: Phone, title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Key("‹", Modifier.width(48.dp)) { p.go("Home") }
            Title(title, 32)
        }
        content()
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun Choices(labels: List<String>, selected: String, click: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEach {
            Key(it, Modifier.weight(1f), if (it == selected) Lime else Edge) { click(it) }
        }
    }
}

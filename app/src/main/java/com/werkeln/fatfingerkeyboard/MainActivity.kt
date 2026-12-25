package com.werkeln.fatfingerkeyboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel

class MainActivity : ComponentActivity() {
    private val practice by viewModels<PracticeModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) {
                darkColorScheme(
                    background = Color(0xFF121D29), onBackground = Color.White,
                    primary = Color(0xFF99E1FF), onPrimary = Color(0xFF06243B),
                    surfaceVariant = Color(0xFF304659), onSurfaceVariant = Color.White,
                )
            } else {
                lightColorScheme(
                    background = Color.White, onBackground = Color(0xFF102031),
                    primary = Color(0xFF005D80), onPrimary = Color.White,
                    surfaceVariant = Color(0xFFE0EFF7), onSurfaceVariant = Color(0xFF102739),
                )
            }
            MaterialTheme(colorScheme = colors) {
                PracticeScreen(practice)
            }
        }
    }
}

class PracticeModel : ViewModel() {
    internal var state by mutableStateOf(Practice())
}

@Composable
private fun PracticeScreen(model: PracticeModel) {
    val state = model.state
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
        val available = maxHeight
        val compact = available < 460.dp
        val header = @Composable {
            Row(
                Modifier.fillMaxWidth().padding(8.dp).height(50.dp)
                    .clip(RoundedCornerShape(14.dp)).background(colors.surfaceVariant),
            ) {
                for (layout in Layout.entries) {
                    val active = state.layout == layout
                    Box(
                        Modifier.weight(1f).fillMaxHeight().padding(3.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (active) colors.primary else colors.surfaceVariant)
                            .semantics { selected = active }
                            .clickable(role = Role.Tab) {
                                model.state = model.state.copy(layout = layout, page = Page.Letters)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            (if (active) "✓ " else "") + layout.label,
                            color = if (active) colors.onPrimary else colors.onSurfaceVariant,
                            fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1,
                        )
                    }
                }
            }
        }
        if (compact) {
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(0.42f)) {
                    header()
                    Message(state.draft)
                }
                Box(Modifier.weight(0.58f)) { Keyboard(model, Modifier.fillMaxWidth()) }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                header()
                Box(Modifier.weight(1f)) { Message(state.draft) }
                Keyboard(model, Modifier.fillMaxWidth().heightIn(max = available - 124.dp))
            }
        }
    }
}

@Composable
private fun Keyboard(model: PracticeModel, modifier: Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            KeyboardView(context) { key ->
                // Two taps can arrive before the next Compose frame.
                model.state = model.state.press(key)
                model.state.board
            }
        },
        update = { it.show(model.state.board) },
    )
}

@Composable
private fun Message(draft: Draft) {
    val colors = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val cursor = layout?.takeIf { it.layoutInput.text.text == draft.text }?.getCursorRect(draft.cursor)
    LaunchedEffect(cursor, scroll.viewportSize) {
        if (cursor == null) return@LaunchedEffect
        val bottom = cursor.bottom.toInt() - scroll.viewportSize
        if (cursor.top < scroll.value) scroll.scrollTo(cursor.top.toInt())
        else if (bottom > scroll.value) scroll.scrollTo(bottom)
    }
    Box(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp).verticalScroll(scroll)) {
        val style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp, lineHeight = 32.sp)
        Text(
            draft.text, color = colors.onBackground, style = style,
            onTextLayout = { layout = it },
            modifier = Modifier.fillMaxWidth().drawWithContent {
                drawContent()
                if (cursor != null) {
                    val width = 2.5.dp.toPx()
                    drawRect(
                        colors.primary, topLeft = cursor.topLeft.copy(x = cursor.left.coerceAtMost(size.width - width)),
                        size = cursor.size.copy(width = width),
                    )
                }
            },
        )
    }
}

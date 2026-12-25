package com.thomaswcode.fatfingerkeyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun Keyboard(state: Practice, available: Dp, update: (Practice) -> Unit) {
    val stacked = state.layout == Layout.Stacked
    val rows = if (state.numbers) symbols else state.layout.rows
    val gap = if (stacked) 7.dp else 0.dp
    val height = minOf(
        if (stacked || state.numbers) 52.dp else 64.dp,
        (available - gap - 8.dp) / (rows.size + 2),
    )
    val bounds = remember(rows) { mutableMapOf<String, Rect>() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var held by remember(rows) { mutableStateOf<String?>(null) }
    val press by rememberUpdatedState<(String) -> Unit> { update(state.press(it)) }

    Column(
        Modifier.fillMaxWidth().background(Color(0xFF132839))
            .onGloballyPositioned { origin = it.boundsInRoot().topLeft }
            .pointerInput(rows) {
                // Use the entire cell for touch, including the narrow visual gap between key faces.
                fun keyAt(point: Offset) = bounds.entries.firstOrNull { (point + origin) in it.value }?.key
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    held = keyAt(down.position) ?: return@awaitEachGesture
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            val point = change.position
                            if (point.x !in 0f..size.width.toFloat() || point.y !in 0f..size.height.toFloat()) break
                            held = keyAt(point)
                            val released = change.changedToUp()
                            change.consume()
                            if (released) {
                                held?.let(press)
                                break
                            }
                        }
                    } finally {
                        held = null
                    }
                }
            }.padding(vertical = 4.dp),
    ) {
        @Composable
        fun RowScope.cell(key: String, weight: Float = 1f, lower: Boolean = false, narrow: Boolean = false) {
            Key(
                key = key, enabled = state.enabled(key),
                active = key == held || (key == "Shift" && state.capital && !state.numbers),
                lower = lower, narrow = narrow, onPress = { press(key) },
                modifier = Modifier.weight(weight).height(height)
                    .onGloballyPositioned { bounds[key] = it.boundsInRoot() },
            )
        }
        Row {
            cell("←")
            cell("→")
            cell("Undo", 1.35f)
            cell("Delete", 1.65f)
        }
        rows.forEachIndexed { index, letters ->
            if (index == 3 && stacked) Spacer(Modifier.height(gap))
            val narrow = !stacked && !state.numbers && index < 3
            val fraction = if (narrow) letters.length / 10f else 1f
            Row(Modifier.fillMaxWidth(fraction).align(Alignment.CenterHorizontally)) {
                for (letter in letters) {
                    cell(letter.toString(), lower = stacked && !state.numbers && index >= 3, narrow = narrow)
                }
            }
        }
        Row {
            cell(if (state.numbers) "ABC" else "123", 1.14f)
            cell("Shift", 1.24f)
            cell("Space", 2f)
            cell("↵")
        }
    }
}

@Composable
private fun Key(
    key: String, enabled: Boolean, active: Boolean, lower: Boolean, narrow: Boolean,
    onPress: () -> Unit, modifier: Modifier,
) {
    val dark = isSystemInDarkTheme()
    val arrow = key in listOf("←", "→", "↵")
    val control = key.length > 1 || arrow
    val fill = when {
        active && enabled -> if (dark) Color(0xFF92E0FF) else Color(0xFF00658F)
        key == "Delete" -> if (dark) Color(0xFF854710) else Color(0xFFFFD99C)
        control -> if (dark) Color(0xFF185377) else Color(0xFFACE2FA)
        lower -> if (dark) Color(0xFF27405E) else Color(0xFFDFEDFF)
        else -> if (dark) Color(0xFF3A495C) else Color.White
    }
    val ink = if (dark != (active && enabled)) Color.White else Color(0xFF0B1927)
    val description = when (key) {
        "←" -> "Move left"
        "→" -> "Move right"
        "↵" -> "New line"
        else -> key
    }
    BoxWithConstraints(
        modifier.clearAndSetSemantics {
            role = Role.Button
            contentDescription = description
            if (!enabled) disabled()
            if (key == "Shift") selected = active
            onClick { if (enabled) onPress(); enabled }
        }.padding(horizontal = if (narrow) 1.dp else 2.dp, vertical = 2.dp)
            .background(fill, RoundedCornerShape(if (narrow) 6.dp else 8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        val target = when {
            arrow -> 26.sp
            control -> 17.sp
            narrow -> 21.sp
            else -> 25.sp
        }
        val widthPerEm = if (control && !arrow) key.length * 0.65f else 1.05f
        val fontSize = with(LocalDensity.current) {
            minOf(target.toDp(), maxWidth / widthPerEm, maxHeight * 0.72f).toSp()
        }
        Text(
            key, color = if (enabled) ink else ink.copy(alpha = 0.52f),
            fontSize = fontSize, lineHeight = fontSize * 1.1f, maxLines = 1,
            fontWeight = FontWeight.Bold,
        )
    }
}

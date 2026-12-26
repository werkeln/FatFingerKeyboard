package com.werkeln.fatfingerkeyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModel
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val practice by viewModels<PracticeModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val config = resources.configuration
        val dark = config.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val compact = config.screenHeightDp < 460
        val message = Message(this, dark)
        val keyboard = KeyboardView(this) { key ->
            val next = practice.state.press(key)
            if (next.draft != practice.state.draft) message.show(next.draft)
            practice.state = next
            next.board
        }
        practice.state = practice.state.copy(layout = keyboard.selectedLayout)
        keyboard.show(practice.state.board)
        message.show(practice.state.draft)

        // Only the header needs Compose. Typing updates the two native views directly.
        val header = ComposeView(this).apply {
            setContent {
                var selected by remember { mutableStateOf(practice.state.layout) }
                Column {
                    LayoutSwitch(selected, dark) { layout ->
                        if (!keyboard.acceptPress()) return@LayoutSwitch
                        keyboard.selectedLayout = layout
                        practice.state = practice.state.copy(layout = layout, page = Page.Letters)
                        selected = layout
                        keyboard.show(practice.state.board)
                    }
                    if (selected == Layout.Stacked) {
                        var alternate by remember { mutableStateOf(keyboard.alternateRows) }
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(alternate, role = Role.Switch) {
                                    if (!keyboard.acceptPress()) return@toggleable
                                    alternate = it
                                    keyboard.alternateRows = it
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Alternate row colours", modifier = Modifier.weight(1f),
                                color = if (dark) Color.White else Color(0xFF102739),
                                fontSize = 16.sp, fontWeight = FontWeight.Medium,
                            )
                            Switch(
                                checked = alternate, onCheckedChange = null,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = Color(0xFF005D80),
                                    checkedThumbColor = Color.White,
                                ),
                            )
                        }
                    }
                }
            }
        }
        val root = LinearLayout(this).apply {
            orientation = if (compact) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            setBackgroundColor(if (dark) 0xFF121D29.toInt() else android.graphics.Color.WHITE)
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val edges = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(edges.left, edges.top, edges.right, edges.bottom)
            insets
        }
        val writing = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(header, MATCH_PARENT, WRAP_CONTENT)
            addView(ScrollView(context).apply { addView(message, MATCH_PARENT, WRAP_CONTENT) },
                LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        }
        if (compact) {
            root.addView(writing, LinearLayout.LayoutParams(0, MATCH_PARENT, 0.42f))
            root.addView(keyboard, LinearLayout.LayoutParams(0, MATCH_PARENT, 0.58f))
        } else {
            root.addView(writing, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            root.addView(keyboard, MATCH_PARENT, WRAP_CONTENT)
        }
        setContentView(root)
    }
}

class PracticeModel : ViewModel() {
    internal var state = Practice()
}

@Composable
private fun LayoutSwitch(current: Layout, dark: Boolean, select: (Layout) -> Unit) {
    val accent = if (dark) Color(0xFF99E1FF) else Color(0xFF005D80)
    val surface = if (dark) Color(0xFF304659) else Color(0xFFE0EFF7)
    Row(
        Modifier.fillMaxWidth().padding(8.dp).height(50.dp)
            .clip(RoundedCornerShape(14.dp)).background(surface),
    ) {
        for (layout in Layout.entries) {
            val active = current == layout
            Box(
                Modifier.weight(1f).fillMaxHeight().padding(3.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (active) accent else surface)
                    .semantics { selected = active }
                    .clickable(role = Role.Tab) { select(layout) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    (if (active) "✓ " else "") + layout.label,
                    color = if (dark != active) Color.White else Color(0xFF102739),
                    fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1,
                )
            }
        }
    }
}

private class Message(context: Context, dark: Boolean) : TextView(context) {
    private val density = resources.displayMetrics.density
    private val caret = Paint().apply {
        color = if (dark) 0xFF99E1FF.toInt() else 0xFF005D80.toInt()
        strokeWidth = 2.5f * density
    }
    private var cursor = 0

    init {
        textSize = 24f
        setTextColor(if (dark) android.graphics.Color.WHITE else 0xFF102031.toInt())
        val side = (14 * density).roundToInt()
        val vertical = (10 * density).roundToInt()
        setPadding(side, vertical, side, vertical)
    }

    fun show(draft: Draft) {
        cursor = draft.cursor
        if (text != draft.text) text = draft.text
        invalidate()
        post {
            val line = layout?.getLineForOffset(cursor) ?: return@post
            val scroll = parent as? ScrollView ?: return@post
            val top = layout.getLineTop(line) + paddingTop
            val bottom = layout.getLineBottom(line) + paddingTop
            if (top < scroll.scrollY) scroll.scrollTo(0, top)
            else if (bottom > scroll.scrollY + scroll.height) scroll.scrollTo(0, bottom - scroll.height)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val line = layout.getLineForOffset(cursor)
        val x = layout.getPrimaryHorizontal(cursor) + paddingLeft
        canvas.drawLine(x, layout.getLineTop(line) + paddingTop.toFloat(),
            x, layout.getLineBottom(line) + paddingTop.toFloat(), caret)
    }
}

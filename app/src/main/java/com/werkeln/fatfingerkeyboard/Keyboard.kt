package com.werkeln.fatfingerkeyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import kotlin.math.roundToInt

// Both the app and the input method keep the same key views between presses.
// Only a layout or symbol page switch changes the geometry.
internal class KeyboardView(context: Context, private val press: (String) -> Board) : ViewGroup(context) {
    private val density = resources.displayMetrics.density
    private val dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
        Configuration.UI_MODE_NIGHT_YES
    private lateinit var board: Board
    private var lines = emptyList<List<Key>>()
    private val fingers = mutableMapOf<Int, Key?>()

    init {
        setBackgroundColor(0xFF132839.toInt())
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun show(next: Board) {
        if (::board.isInitialized && next == board) return
        val rebuild = !::board.isInitialized || board.layout != next.layout || board.page != next.page
        board = next
        if (rebuild) {
            cancelTouches()
            removeAllViews()
            val mode = when (next.page) {
                Page.Letters -> "Shift"
                Page.Numbers -> "More"
                Page.More -> if (next.switcher) "Switch" else "123"
            }
            val toggle = if (next.page == Page.Letters) "123" else "ABC"
            lines = buildList {
                add(listOf(Key("←"), Key("→"), Key("Undo", 1.35f), Key("Delete", 1.65f)))
                next.rows.forEachIndexed { i, letters ->
                    add(letters.map {
                        Key(it.toString(),
                            lower = next.layout == Layout.Stacked && i >= 3 && next.page == Page.Letters,
                            rightHalf = paired && i % 2 == 1,
                            narrow = next.layout == Layout.Standard && i < 3 && next.page == Page.Letters)
                    })
                }
                add(listOf(Key(toggle, 1.14f), Key(mode, 1.24f), Key("Space", 2f), Key("↵")))
            }
            for (line in lines) for (key in line) addView(key)
        }
        for (line in lines) for (key in line) key.refresh()
    }

    private val paired get() = board.layout == Layout.Paired && board.page == Page.Letters
    private fun dp(value: Int) = (value * density).roundToInt()

    // Line zero contains the editing keys. Keep each wrapped QWERTY row together.
    private fun spacingBefore(line: Int) = when {
        paired && line >= 5 -> dp(14)
        paired && line >= 3 -> dp(7)
        !paired && board.layout != Layout.Standard && line >= 4 -> dp(7)
        else -> 0
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val rowHeight = if (board.layout == Layout.Standard && board.page == Page.Letters) 64 else 52
        val gap = spacingBefore(lines.lastIndex)
        val screenHeight = resources.configuration.screenHeightDp
        val desired = minOf(dp(rowHeight * lines.size + 8) + gap,
            dp((screenHeight - 140).coerceAtLeast(200)))
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = resolveSize(desired, heightMeasureSpec)
        setMeasuredDimension(w, h)
        val unit = (h - gap - dp(8)).coerceAtLeast(0) / lines.size.toFloat()
        lines.forEachIndexed { i, line ->
            val margin = if (line.first().narrow) w * (10 - line.size) / 20f else 0f
            var total = 0f
            for (key in line) total += key.weight
            var x = margin.roundToInt()
            var offset = 0f
            for (key in line) {
                offset += key.weight
                val end = (margin + (w - margin * 2) * offset / total).roundToInt()
                key.x0 = x
                key.y0 = dp(4) + (unit * i).roundToInt() + spacingBefore(i)
                val height = (unit * (i + 1)).roundToInt() - (unit * i).roundToInt()
                key.measure(MeasureSpec.makeMeasureSpec(end - x, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
                x = end
            }
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        for (line in lines) for (key in line) {
            key.layout(key.x0, key.y0, key.x0 + key.measuredWidth, key.y0 + key.measuredHeight)
        }
    }

    private fun keyAt(x: Float, y: Float): Key? {
        for (line in lines) {
            if (y < line.first().top || y >= line.first().bottom) continue
            for (key in line) if (x >= key.left && x < key.right) return key
        }
        return null
    }

    private fun cancelTouches() {
        for (key in fingers.values) key?.isPressed = false
        fingers.clear()
    }

    override fun onDetachedFromWindow() {
        cancelTouches()
        super.onDetachedFromWindow()
    }

    override fun onInterceptTouchEvent(event: MotionEvent) = true

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val index = event.actionIndex
        val id = event.getPointerId(index)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (event.actionMasked == MotionEvent.ACTION_DOWN) cancelTouches()
                val key = keyAt(event.getX(index), event.getY(index)) ?: return true
                fingers[id] = key
                key.isPressed = true
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val pointer = event.getPointerId(i)
                    if (pointer !in fingers) continue
                    val x = event.getX(i)
                    val y = event.getY(i)
                    val old = fingers[pointer]
                    if (x < 0 || y < 0 || x >= width || y >= height) {
                        fingers.remove(pointer)
                    } else {
                        fingers[pointer] = keyAt(x, y)
                    }
                    old?.isPressed = old in fingers.values
                    fingers[pointer]?.isPressed = true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (id !in fingers) return true
                val old = fingers.remove(id)
                old?.isPressed = old in fingers.values
                val key = keyAt(event.getX(index), event.getY(index))
                if (key != null && key.isEnabled) key.performClick()
            }
            MotionEvent.ACTION_CANCEL -> cancelTouches()
        }
        return true
    }

    private inner class Key(
        val code: String, val weight: Float = 1f,
        val lower: Boolean = false, val rightHalf: Boolean = false, val narrow: Boolean = false,
    ) : View(context) {
        var x0 = 0
        var y0 = 0
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        private val inset = if (narrow) density else 2 * density
        private val radius = if (narrow) 6 * density else 8 * density
        private var label = ""
        private var baseline = 0f

        init {
            isFocusable = true
            setOnClickListener { show(press(code)) }
        }

        fun refresh() {
            val next = board.label(code)
            isEnabled = board.enabled(code)
            isSelected = code == "Shift" && board.capital
            if (next == label) return
            label = next
            contentDescription = when (label) {
                "←" -> "Move left"
                "→" -> "Move right"
                "↵" -> "New line"
                else -> label
            }
            fit()
            invalidate()
        }

        override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

        override fun drawableStateChanged() {
            super.drawableStateChanged()
            invalidate()
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = fit()

        private fun fit() {
            if (width == 0 || height == 0) return
            val sp = when {
                label.length > 1 -> 17f
                narrow -> 21f
                else -> 25f
            }
            paint.textSize = minOf(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp,
                resources.displayMetrics), height * 0.68f)
            val room = (width - 2 * inset - 6 * density).coerceAtLeast(1f)
            val measured = paint.measureText(label)
            if (measured > room) paint.textSize *= room / measured
            baseline = (height - paint.ascent() - paint.descent()) / 2
        }

        override fun onDraw(canvas: Canvas) {
            val active = isEnabled && (isPressed || isSelected)
            paint.color = when {
                active -> if (dark) 0xFF92E0FF else 0xFF00658F
                code == "Delete" -> if (dark) 0xFF854710 else 0xFFFFD99C
                code.length > 1 || code in "←→↵" -> if (dark) 0xFF185377 else 0xFFACE2FA
                paired && code in "',.?" -> if (dark) 0xFF654675 else 0xFFF0D8FA
                rightHalf -> if (dark) 0xFF17436C else 0xFFBFD9FF
                paired -> if (dark) 0xFF4C596A else 0xFFFFFFFF
                lower -> if (dark) 0xFF27405E else 0xFFDFEDFF
                else -> if (dark) 0xFF3A495C else 0xFFFFFFFF
            }.toInt()
            canvas.drawRoundRect(inset, 2 * density, width - inset, height - 2 * density, radius, radius, paint)
            if (paired && !active && (code == "F" || code == "J")) {
                val edge = 5 * density
                paint.color = if (dark) 0xFF8CFBE0.toInt() else 0xFF00665D.toInt()
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f * density
                canvas.drawRoundRect(edge, edge, width - edge, height - edge, radius * 0.7f, radius * 0.7f, paint)
                paint.style = Paint.Style.FILL
            }
            paint.color = if (dark != active) 0xFFFFFFFF.toInt() else 0xFF0B1927.toInt()
            if (!isEnabled) paint.alpha = 135
            canvas.drawText(label, width / 2f, baseline, paint)
        }
    }
}

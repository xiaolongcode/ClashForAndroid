package com.github.kr328.clash.design.component

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View
import com.github.kr328.clash.common.compat.getDrawableCompat

class ProxyView(
    context: Context,
    config: ProxyViewConfig,
) : View(context) {

    init {
        background = context.getDrawableCompat(config.clickableBackground)
    }

    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private var titleLayout: StaticLayout? = null
    private var subtitleLayout: StaticLayout? = null
    private var measuredTitle: String? = null
    private var measuredSubtitle: String? = null

    var state: ProxyViewState? = null
        set(value) {
            field = value
            requestLayout()
            invalidate()
        }

    constructor(context: Context) : this(context, ProxyViewConfig(context, 2))

    @Suppress("DEPRECATION")
    private fun textLayout(text: String, width: Int): StaticLayout = StaticLayout(
        text, textPaint, width.coerceAtLeast(1), Layout.Alignment.ALIGN_NORMAL, 1f, 0f, false
    )

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val state = state ?: return super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        state.update(true)
        val width = when (MeasureSpec.getMode(widthMeasureSpec)) {
            MeasureSpec.UNSPECIFIED -> resources.displayMetrics.widthPixels
            else -> MeasureSpec.getSize(widthMeasureSpec)
        }
        textPaint.textSize = state.config.textSize
        // Reserve space for the largest supported delay so later speed tests do not
        // change the wrapping or cover the node name.
        val delayWidth = textPaint.measureText("32767") + state.config.textMargin
        val available = (width - state.config.layoutPadding * 2 -
            state.config.contentPadding * 2 - delayWidth).toInt().coerceAtLeast(1)
        titleLayout = textLayout(state.title, available)
        subtitleLayout = textLayout(state.subtitle, available)
        measuredTitle = state.title
        measuredSubtitle = state.subtitle
        contentDescription = listOf(state.title, state.subtitle, state.delayText)
            .filter { it.isNotBlank() }.joinToString(", ")
        val desiredHeight = (state.config.layoutPadding * 2 + state.config.contentPadding * 2 +
            titleLayout!!.height + state.config.textMargin + subtitleLayout!!.height).toInt()
        setMeasuredDimension(resolveSize(width, widthMeasureSpec), resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun draw(canvas: Canvas) {
        val state = state ?: return super.draw(canvas)

        if (state.update(false))
            postInvalidate()

        val width = width.toFloat()
        val height = height.toFloat()

        val paint = state.paint

        paint.reset()

        paint.color = state.background
        paint.style = Paint.Style.FILL

        // draw background
        canvas.apply {
            if (state.config.proxyLine==1) {
                drawRect(0f, 0f, width, height, paint)
            } else {
                val path = state.path

                path.reset()

                path.addRoundRect(
                    state.config.layoutPadding,
                    state.config.layoutPadding,
                    width - state.config.layoutPadding,
                    height - state.config.layoutPadding,
                    state.config.cardRadius,
                    state.config.cardRadius,
                    Path.Direction.CW,
                )

                paint.setShadowLayer(
                    state.config.cardRadius,
                    state.config.cardOffset,
                    state.config.cardOffset,
                    state.config.shadow
                )

                drawPath(path, paint)

                clipPath(path)
            }
        }

        super.draw(canvas)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val state = state ?: return
        if (measuredTitle != state.title || measuredSubtitle != state.subtitle) {
            requestLayout()
            return
        }
        val title = titleLayout ?: return
        val subtitle = subtitleLayout ?: return
        textPaint.color = state.controls
        val contentHeight = title.height + state.config.textMargin + subtitle.height
        val top = ((height - contentHeight) / 2f).coerceAtLeast(
            state.config.layoutPadding + state.config.contentPadding
        )
        val left = state.config.layoutPadding + state.config.contentPadding

        canvas.save()
        canvas.translate(left, top)
        title.draw(canvas)
        canvas.translate(0f, title.height + state.config.textMargin)
        subtitle.draw(canvas)
        canvas.restore()

        val delayWidth = textPaint.measureText(state.delayText)
        val delayX = width - state.config.layoutPadding - state.config.contentPadding - delayWidth
        val delayY = height / 2f - (textPaint.ascent() + textPaint.descent()) / 2f
        canvas.drawText(state.delayText, delayX, delayY, textPaint)
    }
}

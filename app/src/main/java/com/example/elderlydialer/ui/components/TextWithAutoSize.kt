package com.example.elderlydialer.ui.components

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

/**
 * Text that shrinks to fit its box (never overflows; ellipsizes only at [minFontSize]).
 *
 * PERFORMANCE (this sits on every contact card):
 * - It is a single, leaf layout node. No BoxWithConstraints / SubcomposeLayout (a nested
 *   composition per card that runs during layout, expensive inside a scrolling grid).
 * - The fitting is done in the measure pass and drawn directly with drawText.
 * - The result is cached per (text, style, constraints), so re-measuring a card while
 *   scrolling costs nothing.
 */
@Composable
fun AutoSizeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = 1,
    textAlign: TextAlign = TextAlign.Unspecified,
    minFontSize: TextUnit = 11.sp
) {
    val measurer = rememberTextMeasurer(cacheSize = 0) // we cache the fitted result ourselves
    val contentColor = LocalContentColor.current
    val finalColor = color.takeOrElse { style.color.takeOrElse { contentColor } }
    val finalStyle = remember(style, finalColor, textAlign) {
        style.copy(color = finalColor, textAlign = textAlign)
    }
    val holder = remember { FitHolder() }

    val measurePolicy = remember(text, finalStyle, maxLines, minFontSize, measurer) {
        MeasurePolicy { _, constraints ->
            val result = holder.resultFor(text, finalStyle, maxLines, minFontSize, measurer, constraints)
            val width = constraints.constrainWidth(result.size.width)
            val height = constraints.constrainHeight(result.size.height)
            holder.offset = Offset(
                ((width - result.size.width) / 2f).coerceAtLeast(0f),
                ((height - result.size.height) / 2f).coerceAtLeast(0f)
            )
            layout(width, height) {}
        }
    }

    Layout(
        modifier = modifier
            .semantics { this.text = AnnotatedString(text) }
            .drawBehind {
                holder.result?.let { drawText(it, topLeft = holder.offset) }
            },
        measurePolicy = measurePolicy
    )
}

private class FitHolder {
    /** State, so that a new result (new text in a recycled card) always triggers a redraw. */
    var result: TextLayoutResult? by mutableStateOf(null)
    var offset: Offset = Offset.Zero

    private var key: Any? = null

    fun resultFor(
        text: String,
        style: TextStyle,
        maxLines: Int,
        minFontSize: TextUnit,
        measurer: TextMeasurer,
        constraints: Constraints
    ): TextLayoutResult {
        val newKey = Key(text, style, maxLines, minFontSize, constraints)
        result?.let { if (newKey == key) return it }

        val fitted = fit(text, style, maxLines, minFontSize, measurer, constraints)
        key = newKey
        result = fitted
        return fitted
    }

    private data class Key(
        val text: String,
        val style: TextStyle,
        val maxLines: Int,
        val minFontSize: TextUnit,
        val constraints: Constraints
    )
}

private fun fit(
    text: String,
    style: TextStyle,
    maxLines: Int,
    minFontSize: TextUnit,
    measurer: TextMeasurer,
    constraints: Constraints
): TextLayoutResult {
    val maxWidth = constraints.maxWidth
    val maxHeight = constraints.maxHeight
    val softWrap = maxLines > 1

    val startSize = if (style.fontSize.isSpecified) style.fontSize.value else 16f
    val lineRatio = if (style.lineHeight.isSpecified && style.fontSize.isSpecified) {
        style.lineHeight.value / style.fontSize.value
    } else {
        1.2f
    }
    val min = minFontSize.value

    fun measureAt(size: Float, widthConstraints: Constraints): TextLayoutResult =
        measurer.measure(
            text = text,
            style = style.copy(fontSize = size.sp, lineHeight = (size * lineRatio).sp),
            overflow = TextOverflow.Ellipsis,
            softWrap = softWrap,
            maxLines = maxLines,
            constraints = widthConstraints
        )

    val loose = Constraints(maxWidth = maxWidth, maxHeight = maxHeight)
    var size = startSize
    var result = measureAt(size, loose)

    if (maxWidth != Constraints.Infinity) {
        while (result.hasVisualOverflow && size > min) {
            size = (size * 0.88f).coerceAtLeast(min)
            result = measureAt(size, loose)
        }
    }

    // Report the real text width (not the whole available width) so the text can be centred
    // as a group next to an icon, but never less than the minimum the parent requires.
    if (maxWidth != Constraints.Infinity) {
        val intrinsic = ceil(result.multiParagraph.maxIntrinsicWidth).toInt()
        val tight = intrinsic.coerceIn(constraints.minWidth, maxWidth)
        if (tight != result.size.width) {
            result = measureAt(size, Constraints(minWidth = tight, maxWidth = tight, maxHeight = maxHeight))
        }
    }
    return result
}

/**
 * Converts a dp size to a font size that is NOT multiplied by the phone's font-size setting.
 * Used for text that lives inside a fixed-size shape (keypad digits, round buttons): the shape
 * itself is already sized for easy reading, and letting the text grow past it caused overflow.
 */
@Composable
fun Dp.toFixedSp(): TextUnit = with(LocalDensity.current) { this@toFixedSp.toSp() }

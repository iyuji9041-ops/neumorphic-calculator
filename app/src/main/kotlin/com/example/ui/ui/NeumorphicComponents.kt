package com.example.ui.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ==========================================
// 1. NEUMORPHIC RENDERING ENGINE (CACHED & FAST)
// ==========================================
fun Modifier.neumorphic(
    cornerRadius: Dp = 100.dp,
    blurRadius: Dp = 10.dp,
    offsetX: Dp = 6.dp,
    offsetY: Dp = 6.dp,
    lightShadowColor: Color,
    darkShadowColor: Color,
    isInset: Boolean = false
): Modifier = this.drawWithCache {
    val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val blurPx = blurRadius.toPx().coerceAtLeast(0.5f)
    val offXPx = offsetX.toPx()
    val offYPx = offsetY.toPx()

    val lightPaint = Paint().apply {
        asFrameworkPaint().apply {
            isAntiAlias = true
            color = if (isInset) lightShadowColor.toArgb() else android.graphics.Color.TRANSPARENT
            setShadowLayer(
                blurPx,
                -offXPx,
                -offYPx,
                (if (isInset) lightShadowColor.copy(alpha = 0.85f) else lightShadowColor).toArgb()
            )
        }
    }

    val darkPaint = Paint().apply {
        asFrameworkPaint().apply {
            isAntiAlias = true
            color = if (isInset) darkShadowColor.toArgb() else android.graphics.Color.TRANSPARENT
            setShadowLayer(
                blurPx,
                offXPx,
                offYPx,
                (if (isInset) darkShadowColor.copy(alpha = 0.65f) else darkShadowColor).toArgb()
            )
        }
    }

    val innerClipPath = if (isInset) {
        Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, size.width, size.height),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            )
        }
    } else null

    val outerHollowPath = if (isInset) {
        val pad = blurPx * 3f + maxOf(offXPx, offYPx) + 8f
        Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(-pad, -pad, size.width + pad, size.height + pad))
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, size.width, size.height),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            )
        }
    } else null

    onDrawBehind {
        if (!isInset) {
            drawIntoCanvas { canvas ->
                canvas.drawRoundRect(
                    0f, 0f, size.width, size.height,
                    radiusPx, radiusPx, lightPaint
                )
                canvas.drawRoundRect(
                    0f, 0f, size.width, size.height,
                    radiusPx, radiusPx, darkPaint
                )
            }
        } else if (innerClipPath != null && outerHollowPath != null) {
            drawIntoCanvas { canvas ->
                canvas.save()
                canvas.clipPath(innerClipPath)
                canvas.drawPath(outerHollowPath, darkPaint)
                canvas.drawPath(outerHollowPath, lightPaint)
                canvas.restore()
            }
        }
    }
}

// ==========================================
// 2. MOBINKAKEI CSS ANIMATED SWITCH
// ==========================================
@Composable
fun MobinkakeiToggleRow(
    modifier: Modifier = Modifier,
    isDarkMode: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    baseColor: Color,
    lShadowColor: Color,
    dShadowColor: Color,
    textColor: Color
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch
            ) { onCheckedChange(!isDarkMode) }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isDarkMode) "White" else "Dark",
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(end = 10.dp)
        )

        val thumbOffset by animateDpAsState(
            targetValue = if (isDarkMode) 28.dp else 0.dp,
            animationSpec = tween(
                durationMillis = 400,
                easing = CubicBezierEasing(0.85f, 0.05f, 0.18f, 1.35f)
            ),
            label = "themeThumbOffset"
        )

        Box(
            modifier = Modifier
                .width(56.dp)
                .height(28.dp)
                .background(baseColor, RoundedCornerShape(14.dp))
                .neumorphic(
                    cornerRadius = 14.dp,
                    blurRadius = 5.dp,
                    offsetX = 2.5.dp,
                    offsetY = 2.5.dp,
                    lightShadowColor = lShadowColor,
                    darkShadowColor = dShadowColor,
                    isInset = true
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(28.dp)
                    .neumorphic(
                        cornerRadius = 14.dp,
                        blurRadius = 4.dp,
                        offsetX = 2.dp,
                        offsetY = 2.dp,
                        lightShadowColor = lShadowColor,
                        darkShadowColor = dShadowColor,
                        isInset = false
                    )
                    .background(baseColor, RoundedCornerShape(14.dp))
            )
        }
    }
}

// ==========================================
// 3. SUBTLE TOP-LEFT CONTROL PILLS (SCI / HIST / DEG)
// ==========================================
@Composable
fun NeumorphicMiniPill(
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    activeColor: Color,
    baseColor: Color,
    lShadowColor: Color,
    dShadowColor: Color,
    contentDescriptionText: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val bg = if (isActive) activeColor else baseColor
    Box(
        modifier = modifier
            .height(28.dp)
            .semantics { contentDescription = contentDescriptionText }
            .neumorphic(
                cornerRadius = 14.dp,
                blurRadius = 4.dp,
                offsetX = 2.dp,
                offsetY = 2.dp,
                lightShadowColor = lShadowColor,
                darkShadowColor = dShadowColor,
                isInset = isActive
            )
            .background(bg, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun HistoryGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(15.dp)) {
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val radius = size.minDimension * 0.42f
        val center = Offset(size.width / 2f, size.height / 2f)
        // Circular arc
        drawArc(
            color = color,
            startAngle = -55f,
            sweepAngle = 295f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = stroke
        )
        // Clock hands
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x, center.y - radius * 0.55f),
            strokeWidth = 1.7.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x + radius * 0.45f, center.y + radius * 0.2f),
            strokeWidth = 1.7.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

// ==========================================
// 4. REUSABLE BUTTON COMPONENT (RESPONSIVE + HAPTIC)
// ==========================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalcButton(
    symbol: String,
    modifier: Modifier = Modifier,
    height: Dp = 68.dp,
    fontSize: TextUnit = 26.sp,
    fontWeight: FontWeight = FontWeight.Medium,
    backgroundColor: Color,
    textColor: Color = Color.Unspecified,
    textColorOverride: Color? = null,
    cornerRadius: Dp = 34.dp,
    accessibilityLabel: String = symbol,
    onClick: (String) -> Unit,
    onLongClick: (() -> Unit)? = null,
    lShadowColor: Color,
    dShadowColor: Color
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "btnScale"
    )

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = accessibilityLabel }
            .neumorphic(
                cornerRadius = cornerRadius,
                blurRadius = if (isPressed) 4.dp else 10.dp,
                offsetX = if (isPressed) 2.dp else 6.dp,
                offsetY = if (isPressed) 2.dp else 6.dp,
                lightShadowColor = lShadowColor,
                darkShadowColor = dShadowColor,
                isInset = false
            )
            .background(backgroundColor, RoundedCornerShape(cornerRadius))
            .clip(RoundedCornerShape(cornerRadius))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick(symbol)
                },
                onLongClick = onLongClick?.let { longAction ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        longAction()
                    }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            fontSize = fontSize,
            fontWeight = fontWeight,
            color = textColorOverride ?: textColor,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
fun CompactSciButton(
    symbol: String,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    highlightColor: Color = Color.Transparent,
    backgroundColor: Color,
    textColor: Color,
    onClick: (String) -> Unit,
    lShadowColor: Color,
    dShadowColor: Color
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 70),
        label = "sciScale"
    )
    val bg = if (isHighlighted) highlightColor else backgroundColor
    val fg = if (isHighlighted) Color.White else textColor

    Box(
        modifier = modifier
            .height(40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .neumorphic(
                cornerRadius = 14.dp,
                blurRadius = if (isPressed) 3.dp else 6.dp,
                offsetX = if (isPressed) 1.5.dp else 3.dp,
                offsetY = if (isPressed) 1.5.dp else 3.dp,
                lightShadowColor = lShadowColor,
                darkShadowColor = dShadowColor,
                isInset = isHighlighted
            )
            .background(bg, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick(symbol)
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            fontSize = if (symbol.length > 3) 12.sp else 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1
        )
    }
}

package com.policyboss.policybosspro.ui.components.coachmark

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.theme.AppColors
import kotlin.math.roundToInt

/**
 * Full-screen RailOne-style spotlight walkthrough overlay.
 * Punches a crisp rounded cutout over the active UI target and positions a pointer tooltip card
 * either above (for bottom-bar tabs) or below (for Get Quotes tabs) with Skip, step counter,
 * and Next / Finish controls.
 */
@Composable
fun SpotlightCoachMarkOverlay(
    steps: List<HomeTourStep>,
    currentStepIndex: Int,
    targetRect: Rect,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty() || currentStepIndex !in steps.indices || targetRect.isEmpty) return

    BackHandler { onSkip() }

    val step = steps[currentStepIndex]
    val isLastStep = currentStepIndex == steps.lastIndex
    val density = LocalDensity.current

    val desiredCutout = remember(targetRect, step.style, density) {
        with(density) {
            when (step.style) {
                SpotlightShapeStyle.QUOTE_PILL -> {
                    val pad = 4.dp.toPx()
                    Rect(
                        left = targetRect.left - pad,
                        top = targetRect.top - pad,
                        right = targetRect.right + pad,
                        bottom = targetRect.bottom + pad
                    )
                }

                SpotlightShapeStyle.BOTTOM_TAB -> {
                    val horizontalPad = 2.dp.toPx()
                    val verticalInset = 8.dp.toPx()
                    Rect(
                        left = targetRect.left - horizontalPad,
                        top = (targetRect.top + verticalInset).coerceAtMost(targetRect.center.y),
                        right = targetRect.right + horizontalPad,
                        bottom = (targetRect.bottom - verticalInset).coerceAtLeast(targetRect.center.y)
                    )
                }
            }
        }
    }

    val animatedCutout by animateRectAsState(
        targetValue = desiredCutout,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "coachMarkCutout"
    )

    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var bubbleSize by remember { mutableStateOf(IntSize.Zero) }

    val marginPx = with(density) { 16.dp.toPx() }
    val gapPx = with(density) { 10.dp.toPx() }
    val arrowHeightPx = with(density) { 10.dp.toPx() }
    val arrowWidthPx = with(density) { 20.dp.toPx() }
    val cornerRadiusPx = with(density) { 16.dp.toPx() }
    val cutoutCornerPx = with(density) {
        if (step.style == SpotlightShapeStyle.QUOTE_PILL) 14.dp.toPx() else 18.dp.toPx()
    }
    val ringStrokePx = with(density) { 2.dp.toPx() }

    val arrowOnTop = rootSize.height == 0 || animatedCutout.center.y < rootSize.height * 0.55f

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
            // Consume underlying taps so controls cannot be clicked accidentally during the tour
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        // 1. Dimmed backdrop with punched spotlight cutout and highlight frame
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(color = AppColors.Slate950.copy(alpha = 0.76f))

            drawRoundRect(
                color = Color.Transparent,
                topLeft = animatedCutout.topLeft,
                size = animatedCutout.size,
                cornerRadius = CornerRadius(cutoutCornerPx, cutoutCornerPx),
                blendMode = BlendMode.Clear
            )

            drawRoundRect(
                color = AppColors.White.copy(alpha = 0.95f),
                topLeft = animatedCutout.topLeft,
                size = animatedCutout.size,
                cornerRadius = CornerRadius(cutoutCornerPx, cutoutCornerPx),
                style = Stroke(width = ringStrokePx)
            )
        }

        // 2. Positioned floating tooltip bubble with pointer arrow
        if (rootSize.width > 0 && rootSize.height > 0) {
            val bubbleOffset = remember(animatedCutout, bubbleSize, rootSize, arrowOnTop) {
                val maxX = (rootSize.width - bubbleSize.width - marginPx.roundToInt()).coerceAtLeast(marginPx.roundToInt())
                val x = (animatedCutout.center.x - bubbleSize.width / 2f)
                    .roundToInt()
                    .coerceIn(marginPx.roundToInt(), maxX)

                val y = if (arrowOnTop) {
                    val maxY = (rootSize.height - bubbleSize.height - marginPx.roundToInt()).coerceAtLeast(marginPx.roundToInt())
                    (animatedCutout.bottom + gapPx).roundToInt().coerceIn(marginPx.roundToInt(), maxY)
                } else {
                    (animatedCutout.top - bubbleSize.height - gapPx).roundToInt().coerceAtLeast(marginPx.roundToInt())
                }
                IntOffset(x, y)
            }

            val minArrowX = cornerRadiusPx + arrowWidthPx / 2f + 4f
            val maxArrowX = (bubbleSize.width - cornerRadiusPx - arrowWidthPx / 2f - 4f).coerceAtLeast(minArrowX)
            val arrowCenterX = (animatedCutout.center.x - bubbleOffset.x).coerceIn(minArrowX, maxArrowX)

            val bubbleShape = remember(arrowOnTop, arrowCenterX, cornerRadiusPx, arrowWidthPx, arrowHeightPx) {
                TooltipBubbleShape(
                    arrowOnTop = arrowOnTop,
                    arrowCenterX = arrowCenterX,
                    cornerRadiusPx = cornerRadiusPx,
                    arrowWidthPx = arrowWidthPx,
                    arrowHeightPx = arrowHeightPx
                )
            }

            Surface(
                modifier = Modifier
                    .offset { bubbleOffset }
                    .widthIn(min = 250.dp, max = 316.dp)
                    .onSizeChanged { bubbleSize = it }
                    .graphicsLayer { alpha = if (bubbleSize.width > 0) 1f else 0f },
                shape = bubbleShape,
                color = AppColors.White,
                shadowElevation = 12.dp
            ) {
                val topContentPad = if (arrowOnTop) 26.dp else 16.dp
                val bottomContentPad = if (arrowOnTop) 12.dp else 22.dp

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = topContentPad,
                            bottom = bottomContentPad
                        )
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                        },
                        label = "coachMarkText"
                    ) { current ->
                        Column {
                            Text(
                                text = current.title,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = current.description,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Normal,
                                lineHeight = 19.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onSkip,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Skip",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppColors.TextSecondary
                            )
                        }

                        Text(
                            text = "${currentStepIndex + 1}/${steps.size}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppColors.Slate500
                        )

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { if (isLastStep) onFinish() else onNext() }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isLastStep) "Finish" else "Next",
                                fontSize = 14.5.sp,
                                fontWeight = if (isLastStep) FontWeight.Bold else FontWeight.SemiBold,
                                color = AppColors.PrimaryBlue
                            )
                            if (!isLastStep) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_chevron_right),
                                    contentDescription = null,
                                    tint = AppColors.PrimaryBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom rounded-rectangle tooltip bubble shape with a seamless directional pointer triangle
 * on the top or bottom edge, ensuring unified Surface clipping and elevation shadow.
 */
private class TooltipBubbleShape(
    private val arrowOnTop: Boolean,
    private val arrowCenterX: Float,
    private val cornerRadiusPx: Float,
    private val arrowWidthPx: Float,
    private val arrowHeightPx: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val bodyTop = if (arrowOnTop) arrowHeightPx else 0f
        val bodyBottom = if (arrowOnTop) size.height else (size.height - arrowHeightPx).coerceAtLeast(bodyTop + 1f)

        val bodyPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, bodyTop, size.width, bodyBottom),
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                )
            )
        }

        val halfArrow = arrowWidthPx / 2f
        val arrowPath = Path().apply {
            if (arrowOnTop) {
                moveTo(arrowCenterX - halfArrow, bodyTop + 1f)
                lineTo(arrowCenterX, 0f)
                lineTo(arrowCenterX + halfArrow, bodyTop + 1f)
                close()
            } else {
                moveTo(arrowCenterX - halfArrow, bodyBottom - 1f)
                lineTo(arrowCenterX, size.height)
                lineTo(arrowCenterX + halfArrow, bodyBottom - 1f)
                close()
            }
        }

        val combined = Path().apply {
            op(bodyPath, arrowPath, PathOperation.Union)
        }
        return Outline.Generic(combined)
    }
}

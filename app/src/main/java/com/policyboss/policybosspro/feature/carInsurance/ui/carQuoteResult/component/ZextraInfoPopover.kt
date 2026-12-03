package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.ui.theme.AppColors
import kotlin.math.roundToInt

/**
 * Anchored callout popover displayed directly below the Zextra Switch `(i)` icon,
 * featuring an upward caret aligned to [anchorCenterXPx], title, close button,
 * and automatic dismissal on outside tap or Back press.
 */
@Composable
internal fun ZextraInfoPopover(
    title: String,
    message: String,
    anchorCenterXPx: Float,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val bubbleWidth = remember(screenWidthDp) {
        minOf(304.dp, (screenWidthDp - 40).coerceAtLeast(220).dp)
    }

    val marginPx = remember(density) { with(density) { 20.dp.roundToPx() } }
    val gapPx = remember(density) { with(density) { 4.dp.roundToPx() } }
    val cornerRadiusPx = remember(density) { with(density) { 16.dp.toPx() } }
    val arrowWidthPx = remember(density) { with(density) { 18.dp.toPx() } }
    val arrowHeightPx = remember(density) { with(density) { 9.dp.toPx() } }

    // Pre-compute horizontal placement & caret X synchronously from measured anchor coordinates
    // so Frame 1 is always visible and aligned (never gated on async post-layout callbacks).
    val screenWidthPx = remember(density, screenWidthDp) { with(density) { screenWidthDp.dp.toPx() } }
    val bubbleWidthPx = remember(density, bubbleWidth) { with(density) { bubbleWidth.toPx() } }
    val effectiveAnchorX = if (anchorCenterXPx > 0f) anchorCenterXPx else screenWidthPx * 0.45f
    val maxPopupX = (screenWidthPx - bubbleWidthPx - marginPx).coerceAtLeast(marginPx.toFloat())
    val predictedPopupX = (effectiveAnchorX - bubbleWidthPx * 0.45f).coerceIn(marginPx.toFloat(), maxPopupX)
    val arrowCenterXPx = (effectiveAnchorX - predictedPopupX)
    val pivotFractionX = (arrowCenterXPx / bubbleWidthPx.coerceAtLeast(1f)).coerceIn(0.12f, 0.88f)

    val positionProvider = remember(marginPx, gapPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
                val desiredX = anchorBounds.center.x - (popupContentSize.width * 0.45f).roundToInt()
                val x = desiredX.coerceIn(marginPx, maxX)

                val maxY = (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx)
                val y = (anchorBounds.bottom + gapPx).coerceIn(marginPx, maxY)
                return IntOffset(x, y)
            }
        }
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        val animProgress = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            )
        }

        ZextraInfoPopoverCard(
            title = title,
            message = message,
            arrowCenterXPx = arrowCenterXPx,
            cornerRadiusPx = cornerRadiusPx,
            arrowWidthPx = arrowWidthPx,
            arrowHeightPx = arrowHeightPx,
            onDismiss = onDismiss,
            modifier = modifier
                .width(bubbleWidth)
                .graphicsLayer {
                    val p = animProgress.value
                    alpha = 0.25f + 0.75f * p
                    val scale = 0.93f + 0.07f * p
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(pivotFractionX, 0f)
                }
        )
    }
}

@Composable
private fun ZextraInfoPopoverCard(
    title: String,
    message: String,
    arrowCenterXPx: Float,
    cornerRadiusPx: Float,
    arrowWidthPx: Float,
    arrowHeightPx: Float,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bubbleShape = remember(arrowCenterXPx, cornerRadiusPx, arrowWidthPx, arrowHeightPx) {
        AnchoredTopCaretShape(
            arrowCenterXPx = arrowCenterXPx,
            cornerRadiusPx = cornerRadiusPx,
            arrowWidthPx = arrowWidthPx,
            arrowHeightPx = arrowHeightPx
        )
    }

    Surface(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {}
        ),
        shape = bubbleShape,
        color = AppColors.White,
        shadowElevation = 12.dp,
        border = BorderStroke(0.75.dp, AppColors.Slate200.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 12.dp, top = 21.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close",
                        tint = AppColors.Slate500,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = message,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = AppColors.Slate700,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
    }
}

/**
 * Rounded rectangle callout bubble with a softly tipped upward pointer caret
 * aligned to [arrowCenterXPx].
 */
private class AnchoredTopCaretShape(
    private val arrowCenterXPx: Float,
    private val cornerRadiusPx: Float,
    private val arrowWidthPx: Float,
    private val arrowHeightPx: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val bodyPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, arrowHeightPx, size.width, size.height),
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                )
            )
        }

        val halfArrow = arrowWidthPx / 2f
        val minCenter = cornerRadiusPx + halfArrow + 4f
        val maxCenter = (size.width - cornerRadiusPx - halfArrow - 4f).coerceAtLeast(minCenter)
        val cx = arrowCenterXPx.coerceIn(minCenter, maxCenter)
        val tipInsetX = arrowWidthPx * 0.14f
        val tipInsetY = arrowHeightPx * 0.22f

        val caretPath = Path().apply {
            moveTo(cx - halfArrow, arrowHeightPx + 1.5f)
            lineTo(cx - tipInsetX, tipInsetY)
            quadraticTo(cx, -0.5f, cx + tipInsetX, tipInsetY)
            lineTo(cx + halfArrow, arrowHeightPx + 1.5f)
            close()
        }

        val combined = Path().apply {
            op(bodyPath, caretPath, PathOperation.Union)
        }
        return Outline.Generic(combined)
    }
}

@Preview(name = "Zextra Info Popover", showBackground = true, backgroundColor = 0xFF6B99FC)
@Composable
private fun ZextraInfoPopoverPreview() {
    Box(modifier = Modifier.padding(16.dp)) {
        val option = CpaCoverageOption.ZEXTRA_SWITCH
        ZextraInfoPopoverCard(
            title = option.infoTitle,
            message = option.infoMessage,
            arrowCenterXPx = 340f,
            cornerRadiusPx = 42f,
            arrowWidthPx = 48f,
            arrowHeightPx = 24f,
            onDismiss = {}
        )
    }
}

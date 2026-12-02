package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.policyboss.policybosspro.ui.theme.AppColors

/**
 * Shared animated 2-stop linear gradient background used across Zextra-themed cards and pills
 * (Zextra Switch banner, Vahan Data card, CRN badge, and Zextra Switch Cover strip).
 * Smoothly transitions between [AppColors.MotorZextraGradientStart] -> [AppColors.MotorZextraGradientEnd]
 * when [isZextraTheme] is true and [defaultStart] -> [defaultEnd] otherwise.
 */
internal fun Modifier.zextraThemedGradientBackground(
    isZextraTheme: Boolean,
    defaultStart: Color,
    defaultEnd: Color,
    endYFraction: Float = 0.45f,
    durationMillis: Int = 300
): Modifier = composed {
    val startColor by animateColorAsState(
        targetValue = if (isZextraTheme) AppColors.MotorZextraGradientStart else defaultStart,
        animationSpec = tween(durationMillis = durationMillis),
        label = "zextraGradientStart"
    )
    val endColor by animateColorAsState(
        targetValue = if (isZextraTheme) AppColors.MotorZextraGradientEnd else defaultEnd,
        animationSpec = tween(durationMillis = durationMillis),
        label = "zextraGradientEnd"
    )
    drawBehind {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(startColor, endColor),
                start = Offset.Zero,
                end = Offset(size.width, size.height * endYFraction)
            )
        )
    }
}

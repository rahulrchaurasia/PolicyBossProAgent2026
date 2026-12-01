package com.policyboss.policybosspro.ui.components.loading

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.components.animation.AppLottieAnimation
import com.policyboss.policybosspro.ui.theme.AppColors

/**
 * Shared brand-blue circular loader powered by [R.raw.circular_loader_blue].
 *
 * Reversible switch:
 * Flip [USE_LOTTIE_CIRCULAR_LOADER] to `false` (or pass `useLottie = false`) to immediately
 * revert every call site back to native Material 3 [CircularProgressIndicator] with each screen's
 * preserved [fallbackColor], [fallbackSize], and [fallbackStrokeWidth].
 */
const val USE_LOTTIE_CIRCULAR_LOADER: Boolean = true

@Composable
fun AppCircularLottieLoader(
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    speed: Float = 1.25f,
    description: String = "Loading",
    fallbackSize: Dp = 36.dp,
    fallbackColor: Color = AppColors.PrimaryBlue,
    fallbackStrokeWidth: Dp = 3.dp,
    useLottie: Boolean = USE_LOTTIE_CIRCULAR_LOADER
) {
    if (useLottie) {
        AppLottieAnimation(
            rawResId = R.raw.circular_loader_blue,
            iterations = LottieConstants.IterateForever,
            speed = speed,
            modifier = modifier
                .size(size)
                .semantics { contentDescription = description }
        )
    } else {
        CircularProgressIndicator(
            modifier = modifier
                .size(fallbackSize)
                .semantics { contentDescription = description },
            color = fallbackColor,
            strokeWidth = fallbackStrokeWidth
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AppCircularLottieLoaderPreview() {
    AppCircularLottieLoader()
}

package com.policyboss.policybosspro.feature.pospDocs.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.components.animation.AppLottieAnimation
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold

/** The end of a POSP part: the tick of the Register success screen, with the confetti of the contact sync. */
@Composable
fun PospSuccessContent(
    title: String,
    message: String,
    onDoneClick: () -> Unit,
    extra: (@Composable () -> Unit)? = null,
) {
    // The confetti file ends with a few pieces still on screen, so it fades out when it finishes
    var isConfettiDone by rememberSaveable { mutableStateOf(false) }
    val confettiAlpha by animateFloatAsState(if (isConfettiDone) 0f else 1f, label = "confettiAlpha")
    Column(
        modifier = Modifier.fillMaxSize().background(AppColors.Surface).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            // Played once. The text below says it all, so no description.
            AppLottieAnimation(
                rawResId = R.raw.success,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().graphicsLayer { alpha = confettiAlpha },
                onAnimationEnd = { isConfettiDone = true }
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Box(
                    modifier = Modifier.size(130.dp).background(AppColors.SuccessContainerLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    AppLottieAnimation(rawResId = R.raw.registration_success, modifier = Modifier.size(110.dp))
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMediumNormal,
                    color = AppColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
                if (extra != null) {
                    Spacer(modifier = Modifier.height(20.dp))
                    extra()
                }
            }
        }
        PrimaryCTAButton(
            text = "Done",
            onClick = onDoneClick,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            textStyle = MaterialTheme.typography.labelMediumSemiBold,
            containerColor = AppColors.PrimaryBlue,
            contentColor = AppColors.White,
            arrowBackgroundColor = AppColors.White,
            arrowTint = AppColors.PrimaryBlue
        )
    }
}

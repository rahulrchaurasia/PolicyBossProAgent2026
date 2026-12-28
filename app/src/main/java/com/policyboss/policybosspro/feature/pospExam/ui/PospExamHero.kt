package com.policyboss.policybosspro.feature.pospExam.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.components.button.AppBackButton
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.offline.statusBarTopPadding
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold

private val SheetOverlap = 32.dp

/**
 * The full-screen message of the exam (ready, cleared, failed…): a picture in rings on a colour
 * fade, and a white sheet with the text and one button.
 */
@Composable
internal fun PospExamHero(
    @DrawableRes image: Int,
    title: String,
    message: String,
    buttonText: String,
    onButtonClick: () -> Unit,
    onBackClick: () -> Unit,
    isError: Boolean = false,
    isLoading: Boolean = false,
    /** Off for waiting screens, which have nothing to tap. */
    isButtonShown: Boolean = true,
    /** A second, quieter choice under the button. */
    secondaryText: String? = null,
    onSecondaryClick: () -> Unit = {},
    extra: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = if (isError) listOf(AppColors.PospExamFailTop, AppColors.PospExamFailBottom)
    else listOf(AppColors.PospExamHeroTop, AppColors.PospExamHeroBottom)
    Column(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(colors))) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds().rings()) {
            AppBackButton(
                onClick = onBackClick,
                tint = if (isError) AppColors.TextPrimary else AppColors.White,
                modifier = Modifier.padding(start = 12.dp, top = statusBarTopPadding() + 4.dp)
            )
            HeroPicture(image, isError, isLoading, Modifier.align(Alignment.Center))
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = SheetOverlap, topEnd = SheetOverlap),
            color = AppColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(top = 32.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = AppColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMediumNormal,
                    color = AppColors.TextSecondaryDark,
                    textAlign = TextAlign.Center
                )
                if (extra != null) {
                    Spacer(modifier = Modifier.height(20.dp))
                    extra()
                }
                Spacer(modifier = Modifier.height(24.dp))
                if (isButtonShown) {
                    PospExamButton(text = if (isLoading) "Please wait" else buttonText, onClick = onButtonClick, enabled = !isLoading)
                }
                if (secondaryText != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(onClick = onSecondaryClick, enabled = !isLoading, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(text = secondaryText, style = MaterialTheme.typography.labelMediumSemiBold, color = AppColors.PospExamButton)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PospExamButton(text: String, onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    PrimaryCTAButton(
        text = text,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        textStyle = MaterialTheme.typography.labelMediumSemiBold,
        containerColor = AppColors.PospExamButton,
        contentColor = AppColors.White,
        arrowBackgroundColor = AppColors.White,
        arrowTint = AppColors.PospExamButton
    )
}

@Composable
private fun HeroPicture(@DrawableRes image: Int, isError: Boolean, isLoading: Boolean, modifier: Modifier) {
    val badge = if (isError) Brush.linearGradient(listOf(AppColors.PospExamFailBadge, AppColors.PospExamFailBadge))
    else Brush.linearGradient(listOf(AppColors.PospExamBadgeStart, AppColors.PospExamBadgeEnd))
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.size(108.dp).background(badge, CircleShape))
        if (isLoading) {
            CircularProgressIndicator(color = if (isError) AppColors.White else AppColors.PospExamButton)
        } else {
            Image(
                painter = painterResource(id = image),
                contentDescription = null,
                // The cap is wider than its circle, as in the design
                modifier = if (image == R.drawable.ic_posp_exam_cap) Modifier.offset(y = 8.dp).size(172.dp) else Modifier.size(84.dp)
            )
        }
    }
}

private fun Modifier.rings() = drawBehind {
    listOf(102, 159, 206, 249, 292).forEachIndexed { index, radius ->
        drawCircle(
            color = AppColors.White.copy(alpha = 0.60f - index * 0.12f),
            radius = radius.dp.toPx(),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

package com.policyboss.policybosspro.feature.pospDocs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme

/** The picture of a step on the documents list, shown until its document is uploaded. */
@Composable
fun PospDocStepIcon(step: PospDocStep, modifier: Modifier = Modifier) {
    val art = step.art()
    Box(
        modifier = modifier
            .size(44.dp)
            .background(AppColors.LightGraySurface, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(painter = art.painter, contentDescription = null, tint = art.tint, modifier = Modifier.size(art.size))
        if (!art.hasShield) {
            Icon(
                painter = painterResource(R.drawable.ic_secure_key),
                contentDescription = null,
                tint = Color.Unspecified,
                // The same place and size as the shield drawn inside ic_education and ic_bank_detail
                modifier = Modifier
                    .offset(x = 9.dp, y = 9.dp)
                    .size(width = 11.dp, height = 12.dp)
            )
        }
    }
}

private class StepArt(
    val painter: Painter,
    val size: Dp = 34.dp,
    val tint: Color = Color.Unspecified,
    /** The picture has the shield in it already. */
    val hasShield: Boolean = false,
)

@Composable
private fun PospDocStep.art(): StepArt = when (this) {
    PospDocStep.SELF_PHOTO -> StepArt(painterResource(R.drawable.ic_self_photo), size = 28.dp)
    PospDocStep.EDUCATION -> StepArt(painterResource(R.drawable.ic_education), hasShield = true)
    PospDocStep.PAN -> StepArt(painterResource(R.drawable.ic_pan_card))
    PospDocStep.ADDRESS -> StepArt(painterResource(R.drawable.ic_home), size = 28.dp, tint = AppColors.PrimaryBlue)
    PospDocStep.BANK -> StepArt(painterResource(R.drawable.ic_bank_detail), hasShield = true)
    PospDocStep.NOMINEE -> StepArt(painterResource(R.drawable.ic_nominn_details), size = 26.dp)
    PospDocStep.OTHER_DETAILS ->
        StepArt(rememberVectorPainter(Icons.Outlined.Assignment), size = 26.dp, tint = AppColors.PrimaryBlue)
}

@Preview(showBackground = true)
@Composable
private fun PospDocStepIconPreview() {
    PolicyBossTheme {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PospDocStep.entries.forEach { PospDocStepIcon(it) }
        }
    }
}

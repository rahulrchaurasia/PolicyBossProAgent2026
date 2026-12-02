package com.policyboss.policybosspro.ui.components.image

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.theme.AppColors

const val ZEXTRA_SWITCH_LOGO_URL =
    "https://origin-cdnh.policyboss.com/fmweb/prod_info/zextra-switch/assets/zextraawitch-horizontal.png"

/**
 * Shared official Zextra Switch horizontal logo badge on its brand yellow pill background.
 * Loads from [ZEXTRA_SWITCH_LOGO_URL] and falls back to [R.drawable.ic_zextra_switch_logo]
 * during loading, offline/error states, and Compose previews.
 */
@Composable
fun ZextraSwitchLogo(
    modifier: Modifier = Modifier,
    height: Dp = 20.dp
) {
    val fallbackPainter = painterResource(id = R.drawable.ic_zextra_switch_logo)

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AppColors.BrokerageStart,
                        AppColors.HighlightCardGold
                    )
                )
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (LocalInspectionMode.current) {
            Image(
                painter = fallbackPainter,
                contentDescription = "Zextra Switch",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxHeight()
            )
        } else {
            AsyncImage(
                model = ZEXTRA_SWITCH_LOGO_URL,
                contentDescription = "Zextra Switch",
                placeholder = fallbackPainter,
                error = fallbackPainter,
                fallback = fallbackPainter,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxHeight()
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ZextraSwitchLogoPreview() {
    ZextraSwitchLogo(height = 24.dp)
}

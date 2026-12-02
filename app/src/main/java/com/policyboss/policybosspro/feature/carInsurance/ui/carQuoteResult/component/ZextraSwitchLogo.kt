package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.ui.components.image.ZextraSwitchLogo as SharedZextraSwitchLogo

/**
 * Official Zextra Switch logo badge. Delegates to the project-wide shared component in
 * `ui.components.image.ZextraSwitchLogo`.
 */
@Composable
fun ZextraSwitchLogo(
    modifier: Modifier = Modifier,
    height: Dp = 20.dp
) {
    SharedZextraSwitchLogo(
        modifier = modifier,
        height = height
    )
}

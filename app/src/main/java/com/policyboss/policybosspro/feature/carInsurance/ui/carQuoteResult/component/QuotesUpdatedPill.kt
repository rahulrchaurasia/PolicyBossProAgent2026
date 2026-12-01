package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.carInsurance.model.QuotesUpdatedNotice
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** How long the pill stays on screen before sliding away. */
private const val PILL_VISIBLE_MS = 2200L

/**
 * Floating "✓ Quotes updated" pill for the results screen: slides up, stays ~2 s, slides away,
 * then calls [onShown] so the ViewModel can clear the notice. A new [notice] (new id) replays it.
 */
@Composable
fun QuotesUpdatedPill(
    notice: QuotesUpdatedNotice?,
    onShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnShown by rememberUpdatedState(onShown)
    var visible by remember { mutableStateOf(false) }
    // Keep the last text while the exit animation plays
    var text by remember { mutableStateOf("") }

    LaunchedEffect(notice?.id) {
        if (notice == null) {
            visible = false
            return@LaunchedEffect
        }
        text = notice.message
        visible = true
        delay(PILL_VISIBLE_MS.milliseconds)
        visible = false
        delay(250.milliseconds) // let the exit animation finish
        currentOnShown()
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        ) { it } + fadeIn(tween(180)) + scaleIn(initialScale = 0.9f),
        exit = slideOutVertically(animationSpec = tween(220)) { it } + fadeOut(tween(200))
    ) {
        PillContent(text)
    }
}

@Composable
private fun PillContent(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFF0F172A),
        shadowElevation = 8.dp,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF4ADE80),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Preview(name = "Quotes updated pill")
@Composable
private fun QuotesUpdatedPillPreview() {
    PillContent("Quotes updated · No CPA")
}

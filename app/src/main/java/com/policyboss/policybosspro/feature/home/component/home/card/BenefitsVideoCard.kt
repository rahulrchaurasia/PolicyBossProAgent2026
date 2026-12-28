package com.policyboss.policybosspro.feature.home.component.home.card

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.ui.theme.AppColors

/** The small video card over Home: the video's picture, a play icon and close. Null hides it. */
@Composable
fun BenefitsVideoCard(
    videoId: String?,
    onOpenClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = videoId,
        transitionSpec = {
            (slideInVertically(tween(300)) { it } + fadeIn(tween(300))) togetherWith
                (slideOutVertically(tween(300)) { it } + fadeOut(tween(300)))
        },
        contentAlignment = Alignment.BottomEnd,
        label = "benefitsVideoCard",
        modifier = modifier
    ) { id ->
        if (id == null) Spacer(Modifier) else VideoCard(id, onOpenClick, onCloseClick)
    }
}

@Composable
private fun VideoCard(videoId: String, onOpenClick: () -> Unit, onCloseClick: () -> Unit) {
    Box(modifier = Modifier.padding(4.dp)) {
        Surface(
            onClick = onOpenClick,
            shape = RoundedCornerShape(12.dp),
            color = AppColors.AuthDarkNavy,
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(width = 120.dp, height = 200.dp)
                .semantics { contentDescription = "Play the POSP benefits video" }
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                // Not every video has the large picture; the smaller one always exists
                var isLargeMissing by remember(videoId) { mutableStateOf(false) }
                AsyncImage(
                    model = "https://i.ytimg.com/vi/$videoId/${if (isLargeMissing) "mqdefault" else "maxresdefault"}.jpg",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onError = { isLargeMissing = true },
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.size(44.dp).background(AppColors.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = AppColors.PrimaryBlue, modifier = Modifier.size(28.dp))
                }
            }
        }
        IconButton(onClick = onCloseClick, modifier = Modifier.align(Alignment.TopEnd).size(48.dp)) {
            // The dark circle keeps the icon readable on any picture
            Box(
                modifier = Modifier.size(24.dp).background(AppColors.Black.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close the video card", tint = AppColors.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BenefitsVideoCardPreview() {
    BenefitsVideoCard(videoId = "preview", onOpenClick = {}, onCloseClick = {})
}

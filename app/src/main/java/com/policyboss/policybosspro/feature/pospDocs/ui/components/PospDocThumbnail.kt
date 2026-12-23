package com.policyboss.policybosspro.feature.pospDocs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.labelSmallBold

/** True when a document URL points at a PDF (by its extension), rather than an image. */
fun isPdfDocUrl(docUrl: String): Boolean = docUrl.substringBefore('?').endsWith(".pdf", ignoreCase = true)

/** Loads a document's picture. Kept in memory only: ID documents shouldn't stay in the phone's storage. */
@Composable
fun pospDocImageRequest(url: String): ImageRequest {
    val context = LocalContext.current
    return remember(context, url) {
        ImageRequest.Builder(context)
            .data(url)
            .diskCachePolicy(CachePolicy.DISABLED)
            .build()
    }
}

/**
 * A small square preview of an uploaded document: the image itself for a photo, or a labelled "PDF"
 * tile for a PDF. Used in the document list rows and anywhere a compact preview is needed.
 */
@Composable
fun PospDocThumbnail(docUrl: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(AppColors.Gray50),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isPdfDocUrl(docUrl) -> PdfBadge()
            // Android Studio previews can't load a URL.
            LocalInspectionMode.current -> Icon(
                painter = painterResource(id = R.drawable.ic_gallery),
                contentDescription = null,
                tint = AppColors.TextPlaceholder,
                modifier = Modifier.size(20.dp),
            )
            else -> AsyncImage(
                model = pospDocImageRequest(docUrl),
                contentDescription = "Uploaded document",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** A file icon with a small red "PDF" label, so a PDF attachment reads at a glance. */
@Composable
fun PdfBadge(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(id = R.drawable.ic_file),
            contentDescription = null,
            tint = AppColors.PrimaryBlue,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = "PDF",
            style = MaterialTheme.typography.labelSmallBold,
            color = AppColors.Surface,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(3.dp))
                .background(AppColors.ErrorRed)
                .padding(horizontal = 3.dp),
        )
    }
}

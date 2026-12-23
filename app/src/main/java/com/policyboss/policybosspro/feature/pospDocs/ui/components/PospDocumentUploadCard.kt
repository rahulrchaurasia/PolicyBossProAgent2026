package com.policyboss.policybosspro.feature.pospDocs.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold

private val BoxShape = RoundedCornerShape(16.dp)

/**
 * One upload box: empty until a file is picked, then its preview with "Retake image" below.
 * Used for every document, and twice for Voter ID (front and back).
 */
@Composable
fun PospUploadBox(
    fileUri: String?,
    onPickClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int = R.drawable.ic_upload,
    emptyText: String = "Tap to upload",
    description: String = emptyText,
    height: Dp = 190.dp,
    isPortrait: Boolean = false,
    error: String? = null,
    /** A document already on the server (manage mode). Previewed when no new local file is picked. */
    existingDocUrl: String = "",
    /** Hides "Retake image" / "Change file". */
    isLocked: Boolean = false,
) {
    // A freshly picked local file wins; otherwise preview the one already on the server.
    val previewUri = fileUri ?: existingDocUrl.ifBlank { null }
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (previewUri == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .clip(BoxShape)
                    .background(AppColors.Gray50)
                    .then(if (error != null) Modifier.border(1.dp, AppColors.ErrorRed, BoxShape) else Modifier)
                    .clickable(role = Role.Button, onClick = onPickClick)
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = AppColors.TextPlaceholder,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            // For a local file the resolver tells us the type; for a server URL use its extension.
            val isPdf = if (fileUri != null) rememberIsPdf(fileUri)
            else previewUri.substringBefore('?').endsWith(".pdf", ignoreCase = true)
            PospFilePreview(previewUri, isPdf, height, isPortrait, description)
            if (!isLocked) Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onPickClick)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isPdf) "Change file" else "Retake image",
                    style = MaterialTheme.typography.labelMediumSemiBold,
                    color = AppColors.PrimaryBlue
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    painter = painterResource(id = if (isPdf) R.drawable.ic_upload else R.drawable.ic_camera),
                    contentDescription = null,
                    tint = AppColors.PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        PospFieldError(error, Modifier.align(Alignment.Start))
    }
}

@Composable
private fun PospFilePreview(
    fileUri: String,
    isPdf: Boolean,
    height: Dp,
    isPortrait: Boolean,
    description: String,
) {
    Box(
        modifier = Modifier
            .height(height)
            .then(if (isPortrait) Modifier.aspectRatio(0.8f) else Modifier.fillMaxWidth())
            .clip(BoxShape)
            .background(AppColors.Gray50),
        contentAlignment = Alignment.Center
    ) {
        when {
            isPdf -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_file),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = AppColors.PrimaryBlue
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "PDF added",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.TextPrimary
                )
            }
            // Android Studio previews can't load a uri
            LocalInspectionMode.current -> Icon(
                painter = painterResource(id = R.drawable.ic_gallery),
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = AppColors.TextPlaceholder
            )
            else -> AsyncImage(
                model = pospDocImageRequest(fileUri),
                contentDescription = description,
                modifier = Modifier.fillMaxSize(),
                contentScale = if (isPortrait) ContentScale.Crop else ContentScale.Fit
            )
        }
    }
}

@Composable
private fun rememberIsPdf(fileUri: String): Boolean {
    if (LocalInspectionMode.current) return fileUri.endsWith(".pdf")
    val resolver = LocalContext.current.contentResolver
    return remember(fileUri) {
        runCatching { resolver.getType(Uri.parse(fileUri)) }.getOrNull() == "application/pdf"
    }
}

/**
 * Yellow guideline box (e.g. "Required as per IRDAI guidelines"); [items] may be empty.
 */
@Composable
fun PospIrdaiInfoBox(
    title: String,
    modifier: Modifier = Modifier,
    items: List<String> = emptyList(),
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.HighlightCardBackground, shape)
            .border(1.dp, AppColors.HighlightCardDividerLight, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMediumSemiBold,
            color = AppColors.GoldText
        )
        items.forEach { item ->
            Row(modifier = Modifier.padding(start = 8.dp)) {
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.GoldText,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = item,
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.GoldText
                )
            }
        }
    }
}

/** [PospAlertBanner] for a step's notice; nothing when there is none. */
@Composable
fun PospNoticeBanner(notice: PospNotice?, modifier: Modifier = Modifier) {
    if (notice == null) return
    PospAlertBanner(
        title = notice.title,
        message = notice.message,
        type = if (notice.isError) PospAlertBannerType.ERROR else PospAlertBannerType.WARNING,
        modifier = modifier
    )
}

enum class PospAlertBannerType { WARNING, SUCCESS, ERROR }

/**
 * Status banner for verification feedback (e.g. PAN-Aadhaar TDS warning or ₹1 penny-drop).
 */
@Composable
fun PospAlertBanner(
    title: String,
    message: String,
    type: PospAlertBannerType,
    modifier: Modifier = Modifier,
) {
    val bgColor = when (type) {
        PospAlertBannerType.WARNING -> AppColors.WarmAmberBadge
        PospAlertBannerType.SUCCESS -> AppColors.BadgeSuccessBackground
        PospAlertBannerType.ERROR -> AppColors.BadgeErrorBackground
    }
    val accentColor = when (type) {
        PospAlertBannerType.WARNING -> AppColors.WarmAmberDark
        PospAlertBannerType.SUCCESS -> AppColors.BadgeSuccessText
        PospAlertBannerType.ERROR -> AppColors.BadgeErrorText
    }
    val icon = when (type) {
        PospAlertBannerType.WARNING -> Icons.Default.Warning
        PospAlertBannerType.SUCCESS -> Icons.Default.CheckCircle
        PospAlertBannerType.ERROR -> Icons.Default.Error
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMediumSemiBold,
                    color = accentColor
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.TextPrimary.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Upload box: empty, image, PDF, error")
@Composable
private fun PospUploadBoxPreview() {
    PolicyBossTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PospUploadBox(fileUri = null, onPickClick = {}, height = 110.dp)
            PospUploadBox(fileUri = "preview.jpg", onPickClick = {}, height = 110.dp)
            PospUploadBox(fileUri = "preview.pdf", onPickClick = {}, height = 110.dp)
            PospUploadBox(fileUri = null, onPickClick = {}, height = 110.dp, error = "Upload your PAN card.")
        }
    }
}

@Preview(showBackground = true, name = "Info box and banners")
@Composable
private fun PospBannersPreview() {
    PolicyBossTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PospIrdaiInfoBox(
                title = "Required as per IRDAI guidelines",
                items = listOf("To confirm legal identity", "To avoid impersonation")
            )
            PospAlertBanner("Saved", "Your details are saved.", PospAlertBannerType.SUCCESS)
            PospAlertBanner("Check your details", "Some details need another look.", PospAlertBannerType.WARNING)
            PospAlertBanner(
                "PAN verification failed",
                "We couldn't verify this PAN. Check the number and try again.",
                PospAlertBannerType.ERROR
            )
        }
    }
}

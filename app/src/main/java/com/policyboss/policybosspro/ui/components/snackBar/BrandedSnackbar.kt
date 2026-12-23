package com.policyboss.policybosspro.ui.components.snackBar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumSemiBold
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold

/** Pass this to `showSnackbar` to get a [BrandedSnackbar] with a view button instead of the plain one. */
data class BrandedSnackbarVisuals(
    override val message: String,
    override val actionLabel: String,
    // Goes away by itself, because it covers the button at the bottom of the screen
    override val duration: SnackbarDuration = SnackbarDuration.Long,
) : SnackbarVisuals {
    override val withDismissAction: Boolean = false
}

/** The PolicyBoss icon, a message, and a view button at the end. */
@Composable
fun BrandedSnackbar(
    visuals: BrandedSnackbarVisuals,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .shadow(12.dp, shape)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(AppColors.AuthDarkNavy, AppColors.DarkNavyBlue)))
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .heightIn(min = 64.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                // The app icon picture has a wide empty edge around it
                .scale(2.15f)
        )
        Text(
            text = visuals.message,
            style = MaterialTheme.typography.bodyMediumSemiBold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(AppColors.Primary)
                .clickable(role = Role.Button, onClick = onActionClick)
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Visibility,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = visuals.actionLabel,
                style = MaterialTheme.typography.labelMediumSemiBold,
                color = Color.White
            )
        }
    }
}

@Preview(widthDp = 375)
@Composable
private fun BrandedSnackbarPreview() {
    PolicyBossTheme { BrandedSnackbar(BrandedSnackbarVisuals("Saved to Downloads", "Open"), {}) }
}

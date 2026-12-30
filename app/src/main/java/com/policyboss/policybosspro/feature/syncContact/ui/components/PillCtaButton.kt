package com.policyboss.policybosspro.feature.syncContact.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme

private val ArrowSize = 34.dp

@Composable
fun PillCtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = AppColors.Primary,
    contentColor: Color = Color.White
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.5f),
            disabledContentColor = contentColor.copy(alpha = 0.7f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 4.dp
        ),
        // The arrow keeps the same gap to the right edge as to the top and bottom
        contentPadding = PaddingValues(horizontal = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            val style = MaterialTheme.typography.titleMedium
            // In dp, so a long text still fits when the phone's font size is large
            val smallest = with(LocalDensity.current) { 11.dp.toSp() }
            Text(
                text = text,
                style = style,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Gets smaller only when the text doesn't fit
                autoSize = TextAutoSize.StepBased(minFontSize = smallest, maxFontSize = style.fontSize, stepSize = 0.5.sp),
                // The arrow's space on both sides: never under the arrow, and still in the middle
                modifier = Modifier.align(Alignment.Center).padding(horizontal = ArrowSize + 8.dp)
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(ArrowSize)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = containerColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Preview(name = "Usual", widthDp = 300, showBackground = true)
@Preview(name = "Narrow", widthDp = 240, showBackground = true)
@Preview(name = "Large font", widthDp = 300, fontScale = 1.5f, showBackground = true)
@Composable
private fun PillCtaButtonPreview() {
    PolicyBossTheme {
        PillCtaButton(text = "Sync Contact DashBoard", onClick = {})
    }
}

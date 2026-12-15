package com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.zextraThemedGradientBackground
import com.policyboss.policybosspro.ui.components.image.buildTrimmedLogoRequest
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.insurerPlanSubtitle
import com.policyboss.policybosspro.ui.theme.insurerTitle

@Composable
fun PolicyDetailHeader(
    crnNumber: String,
    insurerName: String,
    /** Logo URL from the quote API (`Insurer_Logo_Name_Whatsapp`); the name is shown if it is missing or fails. */
    insurerLogoUrl: String?,
    onShareClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
    planName: String? = null,
    insurerLogoBackupUrl: String? = null,
    isSharingPdf: Boolean = false,
    isZextraTheme: Boolean = false
) {
    val cleanPlanName = planName?.trim()?.takeIf {
        it.isNotEmpty() && !it.equals(insurerName.trim(), ignoreCase = true)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            // ==========================================
            // Row 1: Compact CRN Pill + "Policy Details" Title + Circular Close (X)
            // ==========================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .shadow(elevation = 2.dp, shape = RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .zextraThemedGradientBackground(
                            isZextraTheme = isZextraTheme,
                            defaultStart = AppColors.MotorCrnDefaultStart,
                            defaultEnd = AppColors.MotorCrnDefaultEnd,
                            endYFraction = 0f
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (crnNumber.isNotBlank()) "CRN: $crnNumber" else "CRN",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Text(
                    text = "Policy Details",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.align(Alignment.Center)
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(AppColors.Slate100)
                        .clickable(role = Role.Button, onClick = onCloseClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = AppColors.Slate600,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(
                color = AppColors.Slate200,
                thickness = 1.dp
            )

            // ==========================================
            // Row 2: Larger Insurer Logo + Top-Aligned Insurer/Plan Name (Left) + Share Pill (Right)
            // ==========================================
            val logoUrl = insurerLogoUrl?.trim()?.replace(" ", "%20")?.takeIf { it.isNotEmpty() }
            val context = LocalContext.current
            var logoFailed by remember(logoUrl) { mutableStateOf(false) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (logoUrl != null && !logoFailed) {
                    val imageRequest = remember(logoUrl, insurerLogoBackupUrl, context) {
                        buildTrimmedLogoRequest(context, logoUrl, insurerLogoBackupUrl)
                    }
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = "$insurerName Logo",
                        contentScale = ContentScale.Fit,
                        onError = { logoFailed = true },
                        modifier = Modifier
                            .height(52.dp)
                            .widthIn(min = 64.dp, max = 116.dp)
//
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 2.dp)
                ) {
                    Text(
                        text = insurerName.ifBlank { "Tata AIG" },
                        style = MaterialTheme.typography.insurerTitle,
                        color = AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (cleanPlanName != null) {
                            Text(
                                text = cleanPlanName,
                                style = MaterialTheme.typography.insurerPlanSubtitle,
                                color = AppColors.Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedButton(
                            onClick = onShareClick,
                            enabled = !isSharingPdf,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, AppColors.Slate200),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            if (isSharingPdf) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = AppColors.PrimaryBlue
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = "Share",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.TextPrimary
                            )
                            if (!isSharingPdf) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share Quote PDF",
                                    tint = AppColors.PrimaryBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                color = Color(0xFFE2E8F0),
                thickness = 1.dp
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PolicyDetailHeaderPreview() {
    Column {
        PolicyDetailHeader(
            crnNumber = "12682505",
            insurerName = "Tata AIG",
            planName = "Gold",
            insurerLogoUrl = "https://origin-cdnh.policyboss.com/website/UI22/images/insurer_logo/chola.webp",

            onShareClick = {},
            onCloseClick = {}
        )
        PolicyDetailHeader(
            crnNumber = "12682505",
            insurerName = "Tata AIG",
            planName = "Basic",
            insurerLogoUrl = "https://origin-cdnh.policyboss.com/website/UI22/images/insurer_logo/chola.webp",
            isSharingPdf = true,
            onShareClick = {},
            onCloseClick = {}
        )
    }
}

package com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.component

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyVehicleInfo
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.zextraThemedGradientBackground
import com.policyboss.policybosspro.ui.theme.AppColors

@Composable
fun PolicyVehicleInfoCard(
    vehicleInfo: PolicyVehicleInfo,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
    bannerTitle: String = vehicleInfo.carModel,
    registrationNumber: String = "",
    isZextraTheme: Boolean = false
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val hasValidRegNo = registrationNumber.isNotBlank() &&
        !registrationNumber.equals("NEW CAR", ignoreCase = true)

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "policyVehicleInfoChevron"
    )

    // Extra bottom padding reserves space for the overlapping "View policy details" pill
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .padding(bottom = 18.dp)
    ) {
        // Blue Gradient Hero Container + Animated Expandable White Card inside
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(18.dp),
                    spotColor = AppColors.PrimaryBlue.copy(alpha = 0.18f)
                )
                .clip(RoundedCornerShape(18.dp))
                .zextraThemedGradientBackground(
                    isZextraTheme = isZextraTheme,
                    defaultStart = AppColors.MotorVahanDefaultStart,
                    defaultEnd = AppColors.MotorVahanDefaultEnd,
                    endYFraction = 0f
                )
        ) {
            // Subtle decorative watermark circle matching VahanDataCard
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .offset(x = (-26).dp, y = (-22).dp)
                    .background(
                        color = Color.White.copy(alpha = 0.09f),
                        shape = CircleShape
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 26.dp)
            ) {
                // Hero Top Row: Car + Shield visual on left, Make/Model & Reg No on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .background(
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = CircleShape
                                )
                        )

                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = "Vehicle",
                            tint = Color.White,
                            modifier = Modifier
                                .size(38.dp)
                                .align(Alignment.BottomEnd)
                        )

                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Verified Policy",
                            tint = Color.White,
                            modifier = Modifier
                                .size(20.dp)
                                .align(Alignment.TopStart)
                                .offset(x = 2.dp, y = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = bannerTitle.ifBlank { vehicleInfo.carModel },
                            fontSize = 14.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (hasValidRegNo) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        clipboardManager.setText(AnnotatedString(registrationNumber))
                                        Toast.makeText(
                                            context,
                                            "Copied $registrationNumber",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = registrationNumber,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy Registration Number",
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Expandable White Details Card inside the blue gradient container
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                    exit = shrinkVertically(
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 150))
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 1. Car Model (Full Width)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Car Model",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = AppColors.TextSecondary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = vehicleInfo.carModel,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.TextPrimary
                                )
                            }

                            // 2-3. Detail cells in 2 columns; IDV and New NCB are absent for TP-only
                            val cells = buildList {
                                vehicleInfo.idv?.let {
                                    add(Triple("IDV", "₹${MotorQuote.formatIndianCurrency(it)}", FontWeight.Bold))
                                }
                                add(Triple("CRN", vehicleInfo.crn, FontWeight.Bold))
                                add(Triple("Reg Date", vehicleInfo.regDate, FontWeight.SemiBold))
                                vehicleInfo.newNcb?.let { add(Triple("New NCB", it, FontWeight.SemiBold)) }
                            }
                            cells.chunked(2).forEach { rowCells ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    rowCells.forEach { (label, value, weight) ->
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = AppColors.TextSecondary
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = value,
                                                fontSize = 14.sp,
                                                fontWeight = weight,
                                                color = AppColors.TextPrimary
                                            )
                                        }
                                    }
                                    if (rowCells.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }

                            // 4. Plan Name (Full Width)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Plan Name",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = AppColors.TextSecondary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = vehicleInfo.planName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Overlapping Bottom-Center Pill: "View policy details" / "Hide policy details"
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 16.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { onToggleExpand() },
            shape = RoundedCornerShape(999.dp),
            color = Color.White,
            shadowElevation = 4.dp,
            border = BorderStroke(1.dp, AppColors.Slate200)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isExpanded) "Hide policy details" else "View policy details",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Hide policy details" else "View policy details",
                    tint = AppColors.TextPrimary,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PolicyVehicleInfoCardPreview() {
    PolicyVehicleInfoCard(
        vehicleInfo = PolicyVehicleInfo(
            carModel = "Maruti, Wagon R, Petrol, 1.0 VXI PLUS (998 CC)",
            idv = 110831,
            crn = "12682505",
            regDate = "18 Oct, 2011",
            newNcb = "20%",
            planName = "GOLD"
        ),
        bannerTitle = "Maruti Wagon R",
        registrationNumber = "MH 01 BB 0197",
        isExpanded = true,
        onToggleExpand = {}
    )
}

@Preview(name = "Vehicle Info - TP only", showBackground = true)
@Composable
private fun PolicyVehicleInfoCardPreviewTp() {
    PolicyVehicleInfoCard(
        vehicleInfo = PolicyVehicleInfo(
            carModel = "Maruti, Wagon R, Petrol, 1.0 VXI PLUS (998 CC)",
            idv = null,
            crn = "12682505",
            regDate = "18 Oct, 2011",
            newNcb = null,
            planName = "GOLD"
        ),
        bannerTitle = "Maruti Wagon R",
        registrationNumber = "",
        isExpanded = false,
        onToggleExpand = {}
    )
}

package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.badgeMicro

@Composable
fun QuoteResultsBottomBar(
    vehicleSummary: String,
    onEditVehicleClick: () -> Unit,
    onFiltersClick: () -> Unit,
    onSortClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeFilterCount: Int = 0,
    isSharingPdf: Boolean = false
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                spotColor = Color.Black.copy(alpha = 0.12f)
            ),
        color = AppColors.White,
        border = BorderStroke(1.dp, AppColors.Slate200)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Vehicle Info Summary Row with Edit Pencil
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = vehicleSummary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.Slate600,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onEditVehicleClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit Vehicle Details",
                        tint = AppColors.PrimaryBlue,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            HorizontalDivider(
                color = AppColors.Slate200,
                thickness = 1.dp
            )

            // Action Buttons: Filters | Sort by | Share
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Filters (with optional count badge anchored directly on the filter icon)
                val hasFilters = activeFilterCount > 0
                val filterLabelGap by animateDpAsState(
                    targetValue = if (hasFilters) 10.dp else 6.dp,
                    animationSpec = tween(durationMillis = 180),
                    label = "filterLabelGap"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onFiltersClick() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_filter),
                            contentDescription = "Filters",
                            tint = AppColors.Slate700,
                            modifier = Modifier.size(18.dp)
                        )

                        androidx.compose.animation.AnimatedVisibility(
                            visible = hasFilters,
                            enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.7f),
                            exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.7f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 6.dp, y = (-5).dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(AppColors.RedBadges)
                                    .border(1.dp, AppColors.White, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = activeFilterCount.toString(),
                                    style = MaterialTheme.typography.badgeMicro.copy(
                                        fontSize = 9.5.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = AppColors.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(filterLabelGap))

                    Text(
                        text = "Filters",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.Slate700
                    )
                }

                VerticalDivider(
                    modifier = Modifier.height(20.dp),
                    color = AppColors.Slate200,
                    thickness = 1.dp
                )

                // Sort by
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSortClick() }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sort_by),
                        contentDescription = "Sort by",
                        tint = AppColors.Slate700,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Sort by",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.Slate700
                    )
                }

                VerticalDivider(
                    modifier = Modifier.height(20.dp),
                    color = AppColors.Slate200,
                    thickness = 1.dp
                )

                // Share
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = !isSharingPdf) { onShareClick() }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSharingPdf) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = AppColors.PrimaryBlue
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share",
                            tint = AppColors.Slate700,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Share",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.Slate700
                    )
                }
            }
        }
    }
}

@Preview(name = "Quote Results Bottom Bar", showBackground = true)
@Composable
private fun QuoteResultsBottomBarPreview() {
    QuoteResultsBottomBar(
        vehicleSummary = "Kia Seltos • Diesel • Plus 1.5 GTX AT - Diesel - (1493 CC) • Comprehensive • NCB status: 0%",
        activeFilterCount = 0,
        onEditVehicleClick = {},
        onFiltersClick = {},
        onSortClick = {},
        onShareClick = {}
    )
}

@Preview(name = "Quote Results Bottom Bar - With Badge", showBackground = true)
@Composable
private fun QuoteResultsBottomBarWithBadgePreview() {
    QuoteResultsBottomBar(
        vehicleSummary = "Kia Seltos • Diesel • Plus 1.5 GTX AT - Diesel - (1493 CC) • Comprehensive • NCB status: 0%",
        activeFilterCount = 5,
        onEditVehicleClick = {},
        onFiltersClick = {},
        onSortClick = {},
        onShareClick = {}
    )
}


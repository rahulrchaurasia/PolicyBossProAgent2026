package com.policyboss.policybosspro.feature.bikeInsurance.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState
import com.policyboss.policybosspro.feature.carInsurance.model.CarBrandModelItem
import com.policyboss.policybosspro.feature.carInsurance.model.CarDetailsStep
import com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantState
import com.policyboss.policybosspro.feature.carInsurance.model.ModelListState
import com.policyboss.policybosspro.feature.carInsurance.model.NavigationDirection
import com.policyboss.policybosspro.ui.components.radio.AppRadioButton
import com.policyboss.policybosspro.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BikeDetailsBottomSheet(
    uiState: BikeUiState,
    onAction: (BikeAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { onAction(BikeAction.DismissBikeDetailsSheet) },
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 480.dp, max = 660.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (uiState.sheetStep != CarDetailsStep.MAKE_MODEL) {
                    IconButton(
                        onClick = { onAction(BikeAction.OnSheetBackClick) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = AppColors.TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                val title = when (uiState.sheetStep) {
                    CarDetailsStep.MAKE_MODEL -> "Select Bike Brand"
                    CarDetailsStep.FUEL -> "Select Fuel Type"
                    CarDetailsStep.VARIANT -> "Select Bike Variant"
                }
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onAction(BikeAction.DismissBikeDetailsSheet) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = AppColors.TextSecondary
                    )
                }
            }

            // 3-Step Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CarDetailsStep.entries.forEach { step ->
                    val isActive = uiState.sheetStep == step
                    val canTap = step == CarDetailsStep.MAKE_MODEL ||
                        uiState.draftBrandModel != null ||
                        uiState.modelId.isNotBlank()
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canTap) { onAction(BikeAction.OnSheetStepClick(step)) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isActive) AppColors.PrimaryBlue.copy(alpha = 0.1f) else Color(0xFFF3F4F6),
                        border = if (isActive) BorderStroke(1.dp, AppColors.PrimaryBlue) else null
                    ) {
                        Text(
                            text = when (step) {
                                CarDetailsStep.MAKE_MODEL -> "Make Model"
                                CarDetailsStep.FUEL -> "Fuel"
                                CarDetailsStep.VARIANT -> "Variant"
                            },
                            fontSize = 12.sp,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isActive) AppColors.PrimaryBlue else AppColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search bar
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AppColors.BorderSecondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(44.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = AppColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (uiState.sheetSearchQuery.isEmpty()) {
                            val hint = when (uiState.sheetStep) {
                                CarDetailsStep.MAKE_MODEL -> "Search bike brand or model..."
                                CarDetailsStep.FUEL -> "Search fuel..."
                                CarDetailsStep.VARIANT -> "Search bike variant..."
                            }
                            Text(text = hint, fontSize = 13.sp, color = AppColors.TextPlaceholder)
                        }
                        BasicTextField(
                            value = uiState.sheetSearchQuery,
                            onValueChange = { onAction(BikeAction.OnSheetSearchQueryChange(it)) },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, color = AppColors.TextPrimary),
                            cursorBrush = SolidColor(AppColors.PrimaryBlue),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFFF3F4F6))

            AnimatedContent(
                targetState = uiState.sheetStep,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = uiState.sheetNavigationDirection == NavigationDirection.FORWARD
                    (slideInHorizontally(tween(220)) { if (forward) it else -it } + fadeIn(tween(180)))
                        .togetherWith(slideOutHorizontally(tween(220)) { if (forward) -it else it } + fadeOut(tween(180)))
                },
                label = "BikeDetailsStepTransition"
            ) { step ->
                when (step) {
                    CarDetailsStep.MAKE_MODEL -> BrandModelGrid(
                        uiState = uiState,
                        onSelect = { onAction(BikeAction.OnDraftBrandModelSelected(it)) },
                        onRetry = { onAction(BikeAction.OnRetryModelList) }
                    )
                    CarDetailsStep.FUEL -> FuelList(
                        uiState = uiState,
                        onSelect = { onAction(BikeAction.OnDraftFuelSelected(it)) },
                        onRetry = { onAction(BikeAction.OnRetryFuelVariants) }
                    )
                    CarDetailsStep.VARIANT -> VariantList(
                        uiState = uiState,
                        onSelect = { onAction(BikeAction.OnDraftVariantSelected(it)) },
                        onRetry = { onAction(BikeAction.OnRetryFuelVariants) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandModelGrid(
    uiState: BikeUiState,
    onSelect: (CarBrandModelItem) -> Unit,
    onRetry: () -> Unit
) {
    if (uiState.modelListState is ModelListState.Loading && uiState.brandModels.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppColors.PrimaryBlue)
        }
        return
    }
    if (uiState.modelListState is ModelListState.Error && uiState.brandModels.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = uiState.modelListState.message, color = AppColors.TextSecondary, fontSize = 14.sp)
            TextButton(onClick = onRetry) { Text("Retry") }
        }
        return
    }

    val popular = uiState.popularBrandModels
    val all = uiState.filteredBrandModels
    val selectedKey = uiState.highlightedBrandModel?.key

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (popular.isNotEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "Popular Bikes",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextSecondary
                )
            }
            items(popular, key = { "pop_${it.modelId}_${it.key}" }) { item ->
                BrandModelCard(item = item, isSelected = item.key == selectedKey, onClick = { onSelect(item) })
            }
        }
        item(span = { GridItemSpan(2) }) {
            Text(
                text = "All Brands & Models",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.TextSecondary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        items(all, key = { "all_${it.modelId}_${it.key}" }) { item ->
            BrandModelCard(item = item, isSelected = item.key == selectedKey, onClick = { onSelect(item) })
        }
    }
}

@Composable
private fun BrandModelCard(
    item: CarBrandModelItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) AppColors.PrimaryBlue.copy(alpha = 0.08f) else Color.White,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) AppColors.PrimaryBlue else AppColors.BorderSecondary
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.makeName,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = AppColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.modelName,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) AppColors.PrimaryBlue else AppColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FuelList(
    uiState: BikeUiState,
    onSelect: (String) -> Unit,
    onRetry: () -> Unit
) {
    if (uiState.fuelVariantState is FuelVariantState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppColors.PrimaryBlue)
        }
        return
    }
    if (uiState.fuelVariantState is FuelVariantState.Error && uiState.filteredFuelTypes.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = uiState.fuelVariantState.message, color = AppColors.TextSecondary, fontSize = 14.sp)
            TextButton(onClick = onRetry) { Text("Retry") }
        }
        return
    }

    val fuels = uiState.filteredFuelTypes
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        items(fuels, key = { it }) { fuel ->
            val selected = (uiState.draftFuel ?: uiState.fuel).equals(fuel, ignoreCase = true)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(fuel) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = fuel,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                AppRadioButton(selected = selected, onClick = { onSelect(fuel) })
            }
            HorizontalDivider(color = Color(0xFFF3F4F6))
        }
    }
}

@Composable
private fun VariantList(
    uiState: BikeUiState,
    onSelect: (CarVariantItem) -> Unit,
    onRetry: () -> Unit
) {
    if (uiState.fuelVariantState is FuelVariantState.Loading && uiState.filteredVariants.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppColors.PrimaryBlue)
        }
        return
    }
    if (uiState.fuelVariantState is FuelVariantState.Error && uiState.filteredVariants.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = uiState.fuelVariantState.message, color = AppColors.TextSecondary, fontSize = 14.sp)
            TextButton(onClick = onRetry) { Text("Retry") }
        }
        return
    }

    val variants = uiState.filteredVariants
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        if (variants.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(text = "No matching variants found", color = AppColors.TextSecondary, fontSize = 14.sp)
                }
            }
        } else {
            items(variants, key = { "${it.variantId}_${it.variantName}" }) { variant ->
                val selected = variant.variantId.equals(uiState.variantId, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(variant) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = variant.displayLabel,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = AppColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    AppRadioButton(selected = selected, onClick = { onSelect(variant) })
                }
                HorizontalDivider(color = Color(0xFFF3F4F6))
            }
        }
    }
}

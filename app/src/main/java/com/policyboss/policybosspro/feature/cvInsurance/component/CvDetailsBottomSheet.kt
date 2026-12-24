package com.policyboss.policybosspro.feature.cvInsurance.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantState
import com.policyboss.policybosspro.feature.carInsurance.model.NavigationDirection
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAction
import com.policyboss.policybosspro.feature.cvInsurance.model.CvDetailsStep
import com.policyboss.policybosspro.feature.cvInsurance.model.CvMakeModelItem
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiState
import com.policyboss.policybosspro.feature.cvInsurance.model.CvVariant
import com.policyboss.policybosspro.ui.components.radio.AppRadioButton
import com.policyboss.policybosspro.ui.theme.AppColors

/**
 * 1:1 mirror of `BikeDetailsBottomSheet.kt` adapted for Commercial Vehicle (`Make Model` -> `Fuel` -> `Variant`
 * displaying `CC`, `GVW`, and `SC` specs, cascaded by the selected `Vehicle Class`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CvDetailsBottomSheet(
    uiState: CvUiState,
    onAction: (CvAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { onAction(CvAction.DismissCvDetailsSheet) },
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
                if (uiState.sheetStep != CvDetailsStep.MAKE_MODEL) {
                    IconButton(
                        onClick = { onAction(CvAction.OnSheetBackClick) },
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
                    CvDetailsStep.MAKE_MODEL -> "Select ${uiState.selectedVehicleClass.ifBlank { "CV" }} Brand & Model"
                    CvDetailsStep.FUEL -> "Select Fuel Type"
                    CvDetailsStep.VARIANT -> "Select CV Variant"
                }
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onAction(CvAction.DismissCvDetailsSheet) },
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
                CvDetailsStep.entries.forEach { step ->
                    val isActive = uiState.sheetStep == step
                    val canTap = step == CvDetailsStep.MAKE_MODEL ||
                        uiState.draftMakeModel != null ||
                        uiState.selectedMakeModel != null
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canTap) { onAction(CvAction.OnSheetStepClick(step)) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isActive) AppColors.PrimaryBlue.copy(alpha = 0.1f) else Color(0xFFF3F4F6),
                        border = if (isActive) BorderStroke(1.dp, AppColors.PrimaryBlue) else null
                    ) {
                        Text(
                            text = step.title,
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
                                CvDetailsStep.MAKE_MODEL -> "Search make or model..."
                                CvDetailsStep.FUEL -> "Search fuel..."
                                CvDetailsStep.VARIANT -> "Search variant..."
                            }
                            Text(text = hint, fontSize = 13.sp, color = AppColors.TextPlaceholder)
                        }
                        BasicTextField(
                            value = uiState.sheetSearchQuery,
                            onValueChange = { onAction(CvAction.OnSheetSearchQueryChange(it)) },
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
                label = "CvDetailsStepTransition"
            ) { step ->
                when (step) {
                    CvDetailsStep.MAKE_MODEL -> CvMakeModelGrid(
                        uiState = uiState,
                        onSelect = { onAction(CvAction.OnDraftMakeModelSelected(it)) },
                        onRetry = { onAction(CvAction.RetryMakeModelClass) }
                    )
                    CvDetailsStep.FUEL -> CvFuelList(
                        uiState = uiState,
                        onSelect = { onAction(CvAction.OnDraftFuelSelected(it)) },
                        onRetry = { onAction(CvAction.RetryFuelVariants) }
                    )
                    CvDetailsStep.VARIANT -> CvVariantList(
                        uiState = uiState,
                        onSelect = { onAction(CvAction.OnDraftVariantSelected(it)) },
                        onRetry = { onAction(CvAction.RetryFuelVariants) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CvMakeModelGrid(
    uiState: CvUiState,
    onSelect: (CvMakeModelItem) -> Unit,
    onRetry: () -> Unit
) {
    if (uiState.isLoadingMakeModelClass && uiState.makeModelByClass.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppColors.PrimaryBlue)
        }
        return
    }
    if (!uiState.makeModelClassError.isNullOrBlank() && uiState.makeModelByClass.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = uiState.makeModelClassError, color = AppColors.TextSecondary, fontSize = 14.sp)
            TextButton(onClick = onRetry) { Text("Retry") }
        }
        return
    }

    val items = uiState.filteredMakeModels
    val selectedKey = (uiState.draftMakeModel ?: uiState.selectedMakeModel)?.key

    if (items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "No models found for ${uiState.selectedVehicleClass}",
                color = AppColors.TextSecondary,
                fontSize = 14.sp
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(2) }) {
            Text(
                text = "${uiState.selectedVehicleClass} Models (${items.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.TextSecondary
            )
        }
        items(items, key = { "${it.key}" }) { item ->
            val isSelected = item.key == selectedKey
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(item) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) AppColors.PrimaryBlue.copy(alpha = 0.08f) else Color.White,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) AppColors.PrimaryBlue else AppColors.BorderSecondary
                )
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.make,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.model,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) AppColors.PrimaryBlue else AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CvFuelList(
    uiState: CvUiState,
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
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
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
            val selected = (uiState.draftFuel ?: uiState.selectedFuel).equals(fuel, ignoreCase = true)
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
private fun CvVariantList(
    uiState: CvUiState,
    onSelect: (CvVariant) -> Unit,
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
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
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
            items(variants, key = { "${it.vehicleId}_${it.variantName}" }) { variant ->
                val selected = variant.vehicleId == uiState.selectedVariant?.vehicleId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(variant) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = variant.displayLabel,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = AppColors.TextPrimary
                        )
                        if (variant.productType.isNotBlank() || variant.bodyType.isNotBlank()) {
                            Text(
                                text = listOf(variant.productType, variant.bodyType)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                fontSize = 11.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                    AppRadioButton(selected = selected, onClick = { onSelect(variant) })
                }
                HorizontalDivider(color = Color(0xFFF3F4F6))
            }
        }
    }
}

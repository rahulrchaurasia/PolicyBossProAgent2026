package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.ui

import com.policyboss.policybosspro.ui.components.offline.LocalStatusBarCoveredByBanner
import com.policyboss.policybosspro.ui.components.offline.statusBarTopPadding
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import com.policyboss.policybosspro.ui.theme.titleMediumBold
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.core.view.WindowCompat
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantState
import androidx.compose.material3.CircularProgressIndicator
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteControlInfo
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.FilterCategory
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.BuyNowConfirmationBottomSheet
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.FeedbackDialog
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.FilterBottomSheet
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteFetchTimedOutNote
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteFetchingFooter
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteRefreshErrorCard
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.InsurerQuoteCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteMorphingStatsBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteResultsBottomBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteSummaryBodyCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteValidityBanner
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuotePollingStoppedCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuotesUpdatedPill
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.RemoveZextraBundleBottomSheet
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.SortBottomSheet
import com.policyboss.policybosspro.ui.components.bottomSheet.AppSearchableBottomSheet
import com.policyboss.policybosspro.ui.components.collapsing.CollapsingScaffold
import com.policyboss.policybosspro.ui.components.dialog.AppConfirmPopup
import com.policyboss.policybosspro.ui.components.dialog.AppInfoPopup
import com.policyboss.policybosspro.ui.components.dialog.InfoPopupRow
import com.policyboss.policybosspro.ui.components.dialog.AppWarningPopup
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.utils.extension.findActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MotorQuoteResultsScreen(
    uiState: NewCarUiState,
    onAction: (NewCarAction) -> Unit,
    onBackClick: () -> Unit,
    onNavigateToFilters: (FilterCategory) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var lastHandledScrollTrigger by rememberSaveable { mutableIntStateOf(uiState.scrollToTopTrigger) }

    // Reset to top on filter, sort, or re-quote: snap immediately on filter return; jump near top + quick glide in place
    LaunchedEffect(uiState.scrollToTopTrigger) {
        if (uiState.scrollToTopTrigger != lastHandledScrollTrigger) {
            lastHandledScrollTrigger = uiState.scrollToTopTrigger
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                if (uiState.scrollToTopImmediate) {
                    listState.scrollToItem(index = 0, scrollOffset = 0)
                } else {
                    if (listState.firstVisibleItemIndex > 2) {
                        listState.scrollToItem(index = 1, scrollOffset = 0)
                    }
                    listState.animateScrollToItem(index = 0, scrollOffset = 0)
                }
            }
        }
    }

    val isZextraSelected = uiState.cpaCoverageOption == CpaCoverageOption.ZEXTRA_SWITCH
    val view = LocalView.current

    // Keep status bar icons light (white) against the colored header gradient
    if (!view.isInEditMode) {
        DisposableEffect(view) {
            val window = view.context.findActivity()?.window
            val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
            val previousLightStatusBars = insetsController?.isAppearanceLightStatusBars
            insetsController?.isAppearanceLightStatusBars = false
            onDispose {
                if (previousLightStatusBars != null) {
                    insetsController.isAppearanceLightStatusBars = previousLightStatusBars
                }
            }
        }
    }

    val statusBarTop = statusBarTopPadding()
    // The offline banner already sits below the cutout; don't pad for it twice
    val displayCutoutTop = if (LocalStatusBarCoveredByBanner.current) 0.dp
        else WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val topSafeArea = max(statusBarTop, displayCutoutTop)

    val headerGradientStart by animateColorAsState(
        targetValue = if (isZextraSelected) AppColors.MotorZextraHeaderStart else AppColors.MotorDefaultGradientStart,
        animationSpec = tween(durationMillis = 300),
        label = "headerGradientStart"
    )
    val headerGradientMid by animateColorAsState(
        targetValue = if (isZextraSelected) AppColors.MotorZextraHeaderMid else AppColors.MotorDefaultGradientMid,
        animationSpec = tween(durationMillis = 300),
        label = "headerGradientMid"
    )
    val headerGradientEnd by animateColorAsState(
        targetValue = if (isZextraSelected) AppColors.MotorZextraHeaderEnd else AppColors.MotorDefaultGradientEnd,
        animationSpec = tween(durationMillis = 300),
        label = "headerGradientEnd"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppColors.ScreenBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    containerColor = AppColors.Slate800,
                    contentColor = Color.White,
                    action = data.visuals.actionLabel?.let { label ->
                        {
                            TextButton(onClick = { data.dismiss() }) {
                                Text(
                                    text = label,
                                    color = AppColors.BlueTintBackground,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                ) {
                    Text(
                        text = data.visuals.message,
                        fontSize = 13.5.sp,
                        color = Color.White
                    )
                }
            }
        },
        bottomBar = {
            QuoteResultsBottomBar(
                vehicleSummary = uiState.vehicleSummaryText,
                activeFilterCount = uiState.appliedFilterCount,
                isSharingPdf = uiState.isSharingComparePdf,
                onEditVehicleClick = { onAction(NewCarAction.OnEditVehicleClick) },
                onFiltersClick = { onNavigateToFilters(FilterCategory.SET_IDV) },
                onSortClick = { onAction(NewCarAction.OnShowSortSheet(true)) },
                onShareClick = { onAction(NewCarAction.OnShareAllQuotesClick) }
            )
        }
    ) { innerPadding ->
        val expandedHeaderHeight = 198.dp
        val collapsedHeaderHeight = 62.dp
        val density = LocalDensity.current
        var chromeHeightPx by remember {
            mutableFloatStateOf(with(density) { 96.dp.toPx() })
        }

        // Pull down retries only what failed (a re-quote with no plans, or stopped polling);
        // a healthy list of real quotes has nothing to refresh, so pulling is off then.
        val canPullToRetry = uiState.isQuoteRefreshFailed || uiState.isQuotePollingStopped
        val pullToRefreshState = rememberPullToRefreshState()

        CollapsingScaffold(
            expandedHeaderHeight = expandedHeaderHeight,
            collapsedHeaderHeight = collapsedHeaderHeight,
            topInset = topSafeArea,
            bottomPadding = if (uiState.selectedQuotesForComparison.isNotEmpty()) 84.dp else 24.dp,
            resetHeaderTrigger = uiState.scrollToTopTrigger,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            collapsingContent = { collapseFraction, currentHeaderHeight ->
                val t = collapseFraction.coerceIn(0f, 1f)
                // Stage 1 (0% -> 30%): Clear the runway quickly so stats never collide with the banner
                val chromeAlpha = (1f - (t / 0.30f)).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(currentHeaderHeight)
                        .shadow(elevation = if (t > 0.95f) 8.dp else 0.dp)
                        .drawBehind {
                            val gradientBrush = if (isZextraSelected) {
                                // Scale sweep to live size.width x size.height so the full blue -> purple
                                // gradient remains rich in both expanded and collapsed header states.
                                Brush.linearGradient(
                                    colors = listOf(headerGradientStart, headerGradientMid, headerGradientEnd),
                                    start = Offset(0f, size.height),
                                    end = Offset(size.width * 0.85f, 0f)
                                )
                            } else {
                                Brush.linearGradient(
                                    colors = listOf(headerGradientStart, headerGradientMid, headerGradientEnd),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                )
                            }
                            drawRect(brush = gradientBrush)
                        }
                        .clipToBounds()
                ) {
                    // 1. Expanded chrome ("Top plans", "Feedback", Validity Banner) sliding up & fading out
                    if (chromeAlpha > 0.01f) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = topSafeArea)
                                .onSizeChanged { size ->
                                    if (size.height > 0) {
                                        chromeHeightPx = size.height.toFloat()
                                    }
                                }
                                .graphicsLayer {
                                    alpha = chromeAlpha
                                    translationY = -t * 72.dp.toPx()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Reserve space for the pinned Back arrow
                                Spacer(modifier = Modifier.size(40.dp))

                                Text(
                                    text = "Top plans",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onAction(NewCarAction.OnShowFeedbackDialog(true)) }
                                ) {
                                    Text(
                                        text = "Feedback",
                                        color = AppColors.PrimaryBlue,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            QuoteValidityBanner(
                                validUptoText = uiState.quoteValidUptoText,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // 2. Always-pinned Back arrow at top-left (slides slightly to stay centered in 62.dp collapsed bar)
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .padding(top = topSafeArea)
                            .padding(start = lerpDp(12.dp, 8.dp, t), top = lerpDp(6.dp, 11.dp, t))
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // 3. Single continuous 3-Stat Bar traveling from dynamically measured chromeHeightPx + 10.dp -> 9.dp
                    val statsStartPad = lerpDp(16.dp, 54.dp, t)
                    QuoteMorphingStatsBar(
                        uiState = uiState,
                        collapseFraction = t,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = topSafeArea)
                            .graphicsLayer {
                                val expandedTopPx = chromeHeightPx + 10.dp.toPx()
                                val collapsedTopPx = 9.dp.toPx()
                                translationY = lerpFloat(expandedTopPx, collapsedTopPx, t)
                            }
                            .padding(start = statsStartPad, end = 16.dp)
                    )
                }
            },
            bodyContent = { dynamicPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    // Scrollable Content
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .pullToRefresh(
                                isRefreshing = false,
                                state = pullToRefreshState,
                                enabled = canPullToRetry,
                                onRefresh = { onAction(NewCarAction.OnPullToRefreshQuotes) }
                            ),
                        contentPadding = PaddingValues(
                            top = dynamicPadding.calculateTopPadding() + 8.dp,
                            bottom = dynamicPadding.calculateBottomPadding()
                        )
                    ) {
                        // Summary Controls & Vehicle/Zextra/Vahan Card
                        item(key = "summary_card") {
                            QuoteSummaryBodyCard(
                                uiState = uiState,
                                onAction = onAction,
                                onNavigateToFilters = onNavigateToFilters,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }

                // premium_initiate succeeded but insurer quotes are not bound yet
                if (uiState.isAwaitingInsurerQuotes) {
                    item(key = "awaiting_quotes") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AppColors.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = uiState.awaitingQuotesMessage,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppColors.Slate800,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                // Recommended Quote Card Section
                val recommended = uiState.recommendedQuote
                if (recommended != null) {
                    item(key = "recommended_header") {
                        // Counts up as polling binds more plans
                        val animatedPlansCount by animateIntAsState(
                            targetValue = uiState.totalQuotesCount,
                            animationSpec = tween(durationMillis = 600),
                            label = "plansFound"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = plansFoundText(animatedPlansCount),
                                style = MaterialTheme.typography.titleMediumBold,
                                color = AppColors.TextPrimary
                            )
                        }
                    }

                    item(key = "quote_${recommended.id}") {
                        val selectedAdditionalCoverKeys = uiState.selectedAdditionalCoverBreakdownKeys

                        Surface(
                            modifier = Modifier
                                .animateItem()
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = AppColors.ProfileCardBackground,
                            border = BorderStroke(1.dp, AppColors.RewardPillBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(AppColors.PrimaryBlue)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = AppColors.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Recommended",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.White
                                        )
                                    }
                                }

                                InsurerQuoteCard(
                                    quote = recommended,
                                    isZextraBundleEnabled = uiState.isZextraBundleEnabled,
                                    showAddOns = !uiState.isTpOnlyFilter,
                                    showIdv = !uiState.isTpOnlyFilter,
                                    selectedFilterAddOnIds = uiState.appliedQuoteFilter.selectedAddOnIds,
                                    showAdditionalCoverBreakdown = selectedAdditionalCoverKeys.isNotEmpty(),
                                    selectedAdditionalCoverKeys = selectedAdditionalCoverKeys,
                                    isAddOnsExpanded = uiState.expandedAddOnQuoteIds.contains(recommended.id),
                                    isCompared = uiState.selectedQuotesForComparison.contains(recommended.id),
                                    isSharing = uiState.sharingQuoteId == recommended.id,
                                    onToggleAddOnsExpanded = {
                                        onAction(NewCarAction.ToggleAddOnsExpanded(recommended.id))
                                    },
                                    onToggleAddOn = { addOnId ->
                                        onAction(NewCarAction.ToggleAddOnSelected(recommended.id, addOnId))
                                    },
                                    onToggleCompare = {
                                        onAction(NewCarAction.ToggleCompareQuote(recommended.id))
                                    },
                                    onBuyNowClick = {
                                        onAction(NewCarAction.OnBuyNowClick(recommended))
                                    },
                                    onShareClick = {
                                        onAction(NewCarAction.OnShareQuoteClick(recommended))
                                    },
                                    onPolicyDetailsClick = {
                                        onAction(NewCarAction.OnPolicyDetailsClick(recommended))
                                    }
                                )
                            }
                        }
                    }
                }

                // Subhead: "Other X quotes"
                val otherQuotes = uiState.otherQuotes
                if (otherQuotes.isNotEmpty()) {
                    item(key = "other_quotes_header") {
                        Text(
                            text = "Other ${otherQuotes.size} quotes",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.Slate800,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                        )
                    }

                    // Remaining Insurer Quote Cards
                    items(
                        items = otherQuotes,
                        key = { it.id }
                    ) { quote ->
                        val selectedAdditionalCoverKeys = uiState.selectedAdditionalCoverBreakdownKeys
                        InsurerQuoteCard(
                            quote = quote,
                            isZextraBundleEnabled = uiState.isZextraBundleEnabled,
                            showAddOns = !uiState.isTpOnlyFilter,
                            showIdv = !uiState.isTpOnlyFilter,
                            selectedFilterAddOnIds = uiState.appliedQuoteFilter.selectedAddOnIds,
                            showAdditionalCoverBreakdown = selectedAdditionalCoverKeys.isNotEmpty(),
                            selectedAdditionalCoverKeys = selectedAdditionalCoverKeys,
                            isAddOnsExpanded = uiState.expandedAddOnQuoteIds.contains(quote.id),
                            isCompared = uiState.selectedQuotesForComparison.contains(quote.id),
                            isSharing = uiState.sharingQuoteId == quote.id,
                            onToggleAddOnsExpanded = {
                                onAction(NewCarAction.ToggleAddOnsExpanded(quote.id))
                            },
                            onToggleAddOn = { addOnId ->
                                onAction(NewCarAction.ToggleAddOnSelected(quote.id, addOnId))
                            },
                            onToggleCompare = {
                                onAction(NewCarAction.ToggleCompareQuote(quote.id))
                            },
                            onBuyNowClick = {
                                onAction(NewCarAction.OnBuyNowClick(quote))
                            },
                            onShareClick = {
                                onAction(NewCarAction.OnShareQuoteClick(quote))
                            },
                            onPolicyDetailsClick = {
                                onAction(NewCarAction.OnPolicyDetailsClick(quote))
                            },
                            // New insurers slide in and re-sorted cards animate as polling updates the list
                            modifier = Modifier
                                .animateItem()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                // Plans on screen but fetching paused (offline) or stopped (server): real plans stay
                if (uiState.quotes.isNotEmpty() &&
                    (uiState.isQuotePollingStopped || (uiState.isFetchingMoreQuotes && !uiState.isOnline))
                ) {
                    item(key = "quotes_polling_stopped") {
                        QuotePollingStoppedCard(
                            isOnline = uiState.isOnline,
                            onRetry = { onAction(NewCarAction.OnRetryQuotePolling) },
                            modifier = Modifier
                                .animateItem()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                } else if (uiState.isFetchingMoreQuotes) {
                    // "Loading more" footer while insurers are still answering (premium_list_db polling)
                    item(key = "quotes_fetching_footer") {
                        QuoteFetchingFooter(
                            progressText = uiState.premiumProgressText,
                            progress = uiState.premiumProgressFraction,
                            skeletonCount = if (uiState.quotes.isEmpty()) 2 else 1,
                            hasQuotes = uiState.quotes.isNotEmpty(),
                            modifier = Modifier
                                .animateItem()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                } else if (uiState.isQuoteRefreshFailed) {
                    // In-place re-quote failed: the applied filter values stay; Retry prices them again
                    item(key = "quotes_refresh_error") {
                        val error = uiState.quoteState as? QuoteFetchState.Error
                        QuoteRefreshErrorCard(
                            message = error?.message ?: uiState.errorMessage ?: ErrorMessages.UNKNOWN,
                            title = error?.title,
                            kind = error?.kind ?: ErrorKind.UNKNOWN,
                            code = error?.code,
                            onRetry = { onAction(NewCarAction.OnRetryQuoteRefresh) },
                            showPullToRetryHint = true,
                            modifier = Modifier
                                .animateItem()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                } else if (uiState.isQuotesFetchTimedOut) {
                    item(key = "quotes_timed_out_note") {
                        QuoteFetchTimedOutNote(
                            modifier = Modifier
                                .animateItem()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }

                    PullToRefreshDefaults.Indicator(
                        state = pullToRefreshState,
                        isRefreshing = false,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = dynamicPadding.calculateTopPadding() + 8.dp)
                    )

                    // "✓ Quotes updated" confirmation, floating above the bottom bar
                    QuotesUpdatedPill(
                        notice = uiState.quotesUpdatedNotice,
                        onShown = { onAction(NewCarAction.OnQuotesUpdatedNoticeShown) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    )

                    // Floating Compare Button on bottom-left when at least 1 quote is selected
                    AnimatedVisibility(
                        visible = uiState.selectedQuotesForComparison.isNotEmpty(),
                        enter = fadeIn(tween(180)) + expandVertically(),
                        exit = fadeOut(tween(180)) + shrinkVertically(),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, bottom = 16.dp)
                    ) {
                        FloatingCompareButton(
                            selectedCount = uiState.selectedQuotesForComparison.size,
                            onClick = { onAction(NewCarAction.OnCompareQuotesClick) }
                        )
                    }
                }
            }
        )

            // Floating Headset Support Button on Right Edge (matches mockup)
//            Surface(
//                modifier = Modifier
//                    .align(Alignment.CenterEnd)
//                    .padding(end = 8.dp)
//                    .shadow(elevation = 6.dp, shape = CircleShape)
//                    .clip(CircleShape)
//                    .clickable { onAction(NewCarAction.OnCpaEditClick) },
//                shape = CircleShape,
//                color = Color.White
//            )
//            {
//                Icon(
//                    painter = painterResource(R.drawable.ic_headset),
//                    contentDescription = "Customer Support",
//                    tint = AppColors.Slate600,
//                    modifier = Modifier
//                        .padding(9.dp)
//                        .size(22.dp)
//                )
//            }
    }

    // Modal Sheets and Dialogs
    if (uiState.showSortSheet) {
        SortBottomSheet(
            selectedOption = uiState.selectedSortOption,
            onOptionSelected = { onAction(NewCarAction.OnSortOptionSelected(it)) },
            onDismissRequest = { onAction(NewCarAction.OnShowSortSheet(false)) }
        )
    }

    if (uiState.showRemoveZextraSheet) {
        RemoveZextraBundleBottomSheet(
            initialOption = uiState.cpaCoverageOption,
            onDismiss = { onAction(NewCarAction.OnShowRemoveZextraSheet(false)) },
            onConfirm = { option -> onAction(NewCarAction.OnConfirmRemoveZextraBundle(option)) }
        )
    }

    if (uiState.showFilterSheet) {
        FilterBottomSheet(
            onDismissRequest = { onAction(NewCarAction.OnShowFilterSheet(false)) },
            onApplyFilters = { /* Handled in sheet */ }
        )
    }

    if (uiState.showFeedbackDialog) {
        FeedbackDialog(
            rating = uiState.feedbackRating,
            feedbackText = uiState.feedbackText,
            onRatingChange = { onAction(NewCarAction.OnFeedbackRatingChange(it)) },
            onFeedbackTextChange = { onAction(NewCarAction.OnFeedbackTextChange(it)) },
            onSubmit = { onAction(NewCarAction.OnSubmitFeedback) },
            onDismissRequest = { onAction(NewCarAction.OnShowFeedbackDialog(false)) }
        )
    }

    // Interactive Variant Selection Bottom Sheet
    if (uiState.showVariantSheet) {
        AppSearchableBottomSheet(
            title = "Select Variant",
            // beta_GetFuelVariant variants of the committed Make + Model + Fuel
            items = uiState.quoteVariantOptions,
            selectedItem = uiState.selectedQuoteVariantOption,
            onItemSelected = { option ->
                onAction(NewCarAction.OnVariantSelected(option))
            },
            onDismiss = { onAction(NewCarAction.OnShowVariantSheet(false)) },
            headerContent = {
                VariantSheetStatusHeader(
                    loadState = uiState.quoteVariantLoadState,
                    onRetry = { onAction(NewCarAction.OnRetryQuoteVariants) }
                )
            }
        )
    }

    // Buy Now Confirmation Bottom Sheet (essential premium summary before checkout)
    uiState.buyNowConfirmQuote?.let { confirmQuote ->
        BuyNowConfirmationBottomSheet(
            quote = confirmQuote,
            uiState = uiState,
            onConfirmBuyNow = { onAction(NewCarAction.OnConfirmBuyNow(confirmQuote)) },
            onDismiss = { onAction(NewCarAction.OnDismissBuyNowSheet) }
        )
    }

    // Confirm popup (texts in QuotePopup), e.g. Re-calculate after a variant change
    uiState.activeQuotePopup?.let { popup ->
        // key: a new popup gets a fresh entry animation
        key(popup) {
            AppConfirmPopup(
                title = popup.title,
                message = popup.message,
                confirmLabel = popup.confirmLabel,
                iconRes = popup.iconRes,
                contentAlign = popup.contentAlign,
                onConfirm = { onAction(NewCarAction.OnConfirmQuotePopup) },
                onDismiss = { onAction(NewCarAction.OnDismissQuotePopup) }
            )
        }
    }

    // Quote Control Info popup (IDV, Addons, Additional Cover, CPA options)
    uiState.quoteControlInfo?.let { info ->
        // key: switching to another info replays the entry animation
        key(info) {
            AppInfoPopup(
                title = info.title,
                message = info.message,
                badgeStyle = info.badge,
                rows = info.rows,
                onDismiss = { onAction(NewCarAction.OnDismissQuoteControlInfo) }
            )
        }
    }

    // Business Validation Alert Dialog (e.g. variant/re-quote validation from premium_initiate)
    uiState.validationAlert?.let { alert ->
        key(alert) {
            AppWarningPopup(
                title = alert.title,
                message = alert.message,
                confirmLabel = alert.confirmLabel,
                onDismiss = { onAction(NewCarAction.OnDismissValidationAlert) }
            )
        }
    }
}

/** Smoothly animates the variant sheet's loading / retry header so collapsing feels seamless. */
@Composable
private fun VariantSheetStatusHeader(
    loadState: FuelVariantState,
    onRetry: () -> Unit
) {
    AnimatedVisibility(
        visible = loadState is FuelVariantState.Loading,
        enter = fadeIn(tween(180)) + expandVertically(),
        exit = fadeOut(tween(180)) + shrinkVertically()
    ) {
        VariantSheetLoadingRow()
    }
    AnimatedVisibility(
        visible = loadState is FuelVariantState.Error,
        enter = fadeIn(tween(180)) + expandVertically(),
        exit = fadeOut(tween(180)) + shrinkVertically()
    ) {
        if (loadState is FuelVariantState.Error) {
            VariantSheetErrorRow(message = loadState.message, onRetry = onRetry)
        }
    }
}

/** Variant sheet: the catalogue is still loading; the committed variant stays selectable. */
@Composable
private fun VariantSheetLoadingRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = AppColors.PrimaryBlue
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = "Loading variants…", fontSize = 13.sp, color = AppColors.TextSecondary)
    }
}

/** Variant sheet: beta_GetFuelVariant failed; only the committed variant is listed. */
@Composable
private fun VariantSheetErrorRow(message: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message.ifBlank { MotorQuoteMessages.VARIANTS_LOAD_FAILED },
            fontSize = 13.sp,
            color = AppColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onRetry) {
            Text(text = "Retry", fontWeight = FontWeight.SemiBold, color = AppColors.PrimaryBlue)
        }
    }
}

@Preview(name = "Motor Quote Results Screen", showBackground = true, widthDp = 375, heightDp = 812)
@Composable
private fun MotorQuoteResultsScreenPreview() {
    MotorQuoteResultsScreen(
        uiState = NewCarUiState(
            make = "Kia",
            model = "Seltos",
            fuel = "Diesel",
            variant = "PLUS 1.5 GTX AT (1493 CC)",
            registrationNumber = "RJ14CV0002",
            vahanData = "KIA INDIA PRIVATE LIMITED, SELTOS D1.5 6AT GTX PLUS, DIESEL",
            crnNumber = "12678184",
            cpaCoverageOption = CpaCoverageOption.ZEXTRA_SWITCH,
            isZextraBundleEnabled = true,
            quotes = com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteDefaults.generateDefaultQuotes()
        ),
        onAction = {},
        onBackClick = {}
    )
}

/** Floating compare action pill on bottom-left showing compare arrows and selected count. */
@Composable
private fun FloatingCompareButton(
    selectedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = AppColors.PrimaryBlue
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = "Compare Quotes",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Box(
                modifier = Modifier
                    .background(AppColors.PrimaryDark)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = selectedCount.toString(),
                    style = MaterialTheme.typography.titleMediumBold,
                    color = Color.White
                )
            }
        }
    }
}

/** "1 Plan Found" / "14 Plans Found" for the header above the recommended quote. */
internal fun plansFoundText(count: Int): String =
    if (count == 1) "1 Plan Found" else "$count Plans Found"

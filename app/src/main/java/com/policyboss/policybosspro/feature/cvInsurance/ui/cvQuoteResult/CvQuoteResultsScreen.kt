package com.policyboss.policybosspro.feature.cvInsurance.ui.cvQuoteResult

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantState
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.DeclinedInsurersCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.FeedbackDialog
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteFetchTimedOutNote
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteFetchingFooter
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuotePollingStoppedCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteRefreshErrorCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteResultsBottomBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteValidityBanner
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuotesUpdatedPill
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAction
import com.policyboss.policybosspro.feature.cvInsurance.model.CvFilterCategory
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuote
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiEvent
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiState
import com.policyboss.policybosspro.feature.cvInsurance.ui.cvQuoteResult.component.CvBuyNowConfirmationBottomSheet
import com.policyboss.policybosspro.feature.cvInsurance.ui.cvQuoteResult.component.CvInsurerQuoteCard
import com.policyboss.policybosspro.feature.cvInsurance.ui.cvQuoteResult.component.CvQuoteMorphingStatsBar
import com.policyboss.policybosspro.feature.cvInsurance.ui.cvQuoteResult.component.CvQuoteSummaryBodyCard
import com.policyboss.policybosspro.feature.cvInsurance.ui.cvQuoteResult.component.CvSortBottomSheet
import com.policyboss.policybosspro.feature.cvInsurance.viewmodel.CvViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents
import com.policyboss.policybosspro.ui.components.bottomSheet.AppSearchableBottomSheet
import com.policyboss.policybosspro.ui.components.collapsing.CollapsingScaffold
import com.policyboss.policybosspro.ui.components.dialog.AppConfirmPopup
import com.policyboss.policybosspro.ui.components.dialog.AppInfoPopup
import com.policyboss.policybosspro.ui.components.dialog.AppWarningPopup
import com.policyboss.policybosspro.ui.components.dialog.PopupContentAlign
import com.policyboss.policybosspro.ui.components.offline.LocalStatusBarCoveredByBanner
import com.policyboss.policybosspro.ui.components.offline.statusBarTopPadding
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.titleMediumBold
import com.policyboss.policybosspro.utils.extension.findActivity
import kotlinx.coroutines.launch

@Composable
fun CvQuoteResultsRoute(
    viewModel: CvViewModel,
    onBack: () -> Unit,
    onEditClick: () -> Unit,
    onOpenFilter: (CvFilterCategory) -> Unit,
    onOpenPolicyDetail: () -> Unit,
    onOpenCompare: () -> Unit,
    onNavigateToBuyNow: (CvQuote) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    ObserveAsEvents(flow = viewModel.uiEvent) { event ->
        if (event is CvUiEvent.ShowSnackbar) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    BackHandler {
        viewModel.onAction(CvAction.OnLeaveQuoteResults)
        onBack()
    }

    val shareText: (List<CvQuote>) -> Unit = { list ->
        val body = buildString {
            append("Commercial Vehicle Insurance Quotes (CRN: ${uiState.crn})\n")
            append("${uiState.vehicleDisplayName}\n")
            list.forEach { q ->
                append("• ${q.insurerName}: ₹${MotorQuote.formatIndianCurrency(q.netPremium)} Ex. GST")
                if (!uiState.isTpOnlyFilter && q.idvValue > 0) append(" (IDV: ₹${q.idvFormatted})")
                append("\n")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share CV Quotes")) }
            .onFailure { Toast.makeText(context, "Unable to share quotes", Toast.LENGTH_SHORT).show() }
    }

    CvQuoteResultsScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction,
        onBackClick = {
            viewModel.onAction(CvAction.OnLeaveQuoteResults)
            onBack()
        },
        onEditFormClick = {
            viewModel.onAction(CvAction.OnOpenEditFromResults)
            onEditClick()
        },
        onNavigateToFilters = { cat ->
            viewModel.onAction(CvAction.OpenFilterScreen(cat))
            onOpenFilter(cat)
        },
        onOpenPolicyDetail = { quote ->
            viewModel.onAction(CvAction.SelectQuoteForDetail(quote))
            onOpenPolicyDetail()
        },
        onNavigateToCompareQuotes = onOpenCompare,
        onConfirmBuyNow = { quote ->
            viewModel.onAction(CvAction.OnDismissBuyNow)
            onNavigateToBuyNow(quote)
        },
        onShareQuoteClick = { quote -> shareText(listOf(quote)) },
        onShareAllClick = {
            val pool = uiState.selectedCompareQuotes.ifEmpty { uiState.sortedQuotes.take(3) }
            if (pool.isEmpty()) {
                Toast.makeText(context, "No quotes available to share", Toast.LENGTH_SHORT).show()
            } else {
                shareText(pool)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CvQuoteResultsScreen(
    uiState: CvUiState,
    onAction: (CvAction) -> Unit,
    onBackClick: () -> Unit,
    onEditFormClick: () -> Unit,
    onNavigateToFilters: (CvFilterCategory) -> Unit,
    onOpenPolicyDetail: (CvQuote) -> Unit,
    onNavigateToCompareQuotes: () -> Unit,
    onConfirmBuyNow: (CvQuote) -> Unit,
    onShareQuoteClick: (CvQuote) -> Unit,
    onShareAllClick: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var lastHandledScrollTrigger by rememberSaveable { mutableLongStateOf(uiState.scrollToTopTrigger) }
    var showVariantSheet by remember { mutableStateOf(false) }
    var expandedAddOnQuoteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var feedbackRating by remember { mutableIntStateOf(0) }
    var feedbackText by remember { mutableStateOf("") }

    LaunchedEffect(uiState.scrollToTopTrigger) {
        if (uiState.scrollToTopTrigger != lastHandledScrollTrigger) {
            lastHandledScrollTrigger = uiState.scrollToTopTrigger
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                listState.animateScrollToItem(index = 0, scrollOffset = 0)
            }
        }
    }

    val view = LocalView.current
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
    val displayCutoutTop = if (LocalStatusBarCoveredByBanner.current) 0.dp
    else WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val topSafeArea = max(statusBarTop, displayCutoutTop)

    val sortedQuotes = uiState.sortedQuotes
    val selectedAddOns = uiState.appliedQuoteFilter.selectedAddOnIds
    val (quotesWithAddOns, quotesWithoutAddOns) = if (selectedAddOns.isNotEmpty() && !uiState.isTpOnlyFilter) {
        sortedQuotes.partition { q -> selectedAddOns.any { (q.addonPrices[it] ?: 0) > 0 } }
    } else {
        sortedQuotes to emptyList()
    }

    val vehicleSummary = if (uiState.isNewCv) {
        "NEW CV"
    } else {
        uiState.cvNumber.ifBlank { "${uiState.displayMake} ${uiState.displayModel}".trim() }
    }

    val isFetchingMore = uiState.isRefreshingQuotesInPlace || uiState.pollStatus == PremiumPollStatus.POLLING
    val isPollingStopped = uiState.pollStatus == PremiumPollStatus.STOPPED_ON_ERROR
    val isTimedOut = uiState.pollStatus == PremiumPollStatus.TIMED_OUT
    val canPullToRetry = uiState.isQuoteRefreshFailed || isPollingStopped
    val pullToRefreshState = rememberPullToRefreshState()

    val expandedHeaderHeight = 198.dp
    val collapsedHeaderHeight = 62.dp
    val density = LocalDensity.current
    var chromeHeightPx by remember { mutableFloatStateOf(with(density) { 96.dp.toPx() }) }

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
                                Text(text = label, color = AppColors.BlueTintBackground, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                ) {
                    Text(text = data.visuals.message, fontSize = 13.5.sp, color = Color.White)
                }
            }
        },
        bottomBar = {
            QuoteResultsBottomBar(
                vehicleSummary = vehicleSummary,
                activeFilterCount = uiState.activeFilterCount,
                isSharingPdf = false,
                onEditVehicleClick = onEditFormClick,
                onFiltersClick = { onNavigateToFilters(uiState.availableFilterCategories.first()) },
                onSortClick = { onAction(CvAction.OnShowSortSheet(true)) },
                onShareClick = onShareAllClick
            )
        }
    ) { innerPadding ->
        CollapsingScaffold(
            expandedHeaderHeight = expandedHeaderHeight,
            collapsedHeaderHeight = collapsedHeaderHeight,
            topInset = topSafeArea,
            bottomPadding = if (uiState.compareSelectedIds.isNotEmpty()) 84.dp else 24.dp,
            resetHeaderTrigger = uiState.scrollToTopTrigger.toInt(),
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            collapsingContent = { collapseFraction, currentHeaderHeight ->
                val t = collapseFraction.coerceIn(0f, 1f)
                val chromeAlpha = (1f - (t / 0.30f)).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(currentHeaderHeight)
                        .shadow(elevation = if (t > 0.95f) 8.dp else 0.dp)
                        .drawBehind {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        AppColors.MotorDefaultGradientStart,
                                        AppColors.MotorDefaultGradientMid,
                                        AppColors.MotorDefaultGradientEnd
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                )
                            )
                        }
                        .clipToBounds()
                ) {
                    if (chromeAlpha > 0.01f) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = topSafeArea)
                                .onSizeChanged { size ->
                                    if (size.height > 0) chromeHeightPx = size.height.toFloat()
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
                                        .clickable { onAction(CvAction.OnShowFeedbackDialog(true)) }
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
                                validUptoText = uiState.quoteValidUpto,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                            )
                        }
                    }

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

                    val statsStartPad = lerpDp(16.dp, 54.dp, t)
                    CvQuoteMorphingStatsBar(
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
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .pullToRefresh(
                                isRefreshing = false,
                                state = pullToRefreshState,
                                enabled = canPullToRetry,
                                onRefresh = { onAction(CvAction.RetryQuoteRefresh) }
                            ),
                        contentPadding = PaddingValues(
                            top = dynamicPadding.calculateTopPadding() + 8.dp,
                            bottom = dynamicPadding.calculateBottomPadding()
                        )
                    ) {
                        item(key = "cv_summary_card") {
                            CvQuoteSummaryBodyCard(
                                uiState = uiState,
                                onAction = onAction,
                                onNavigateToFilters = onNavigateToFilters,
                                onOpenVariantSheet = {
                                    viewModelTriggerVariantLoad(onAction)
                                    showVariantSheet = true
                                },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }

                        if (sortedQuotes.isEmpty() && uiState.pollStatus == PremiumPollStatus.COMPLETE) {
                            item(key = "no_cv_quotes") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = AppColors.White,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = "Quotes are currently unavailable for this combination.",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AppColors.Slate800,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }

                        if (quotesWithAddOns.isNotEmpty()) {
                            item(key = "cv_plans_header") {
                                val animatedCount by animateIntAsState(
                                    targetValue = quotesWithAddOns.size,
                                    animationSpec = tween(durationMillis = 600),
                                    label = "cvPlansCount"
                                )
                                val heading = if (selectedAddOns.isNotEmpty() && !uiState.isTpOnlyFilter) {
                                    "$animatedCount Plans found with Add-ons"
                                } else if (animatedCount == 1) {
                                    "1 Plan found"
                                } else {
                                    "$animatedCount Plans found"
                                }
                                Text(
                                    text = heading,
                                    style = MaterialTheme.typography.titleMediumBold,
                                    color = AppColors.TextPrimary,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
                                )
                            }

                            items(items = quotesWithAddOns, key = { it.id }) { quote ->
                                CvInsurerQuoteCard(
                                    quote = quote,
                                    uiState = uiState,
                                    isCompared = quote.id in uiState.compareSelectedIds,
                                    isAddOnsExpanded = quote.id in expandedAddOnQuoteIds,
                                    selectedFilterAddOnIds = selectedAddOns,
                                    onToggleAddOnsExpanded = {
                                        expandedAddOnQuoteIds = if (quote.id in expandedAddOnQuoteIds) {
                                            expandedAddOnQuoteIds - quote.id
                                        } else {
                                            expandedAddOnQuoteIds + quote.id
                                        }
                                    },
                                    onToggleCompare = { onAction(CvAction.ToggleCompareQuote(quote.id)) },
                                    onBuyNowClick = { onAction(CvAction.OnRequestBuyNow(quote)) },
                                    onShareClick = { onShareQuoteClick(quote) },
                                    onPolicyDetailsClick = { onOpenPolicyDetail(quote) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (quotesWithoutAddOns.isNotEmpty()) {
                            item(key = "cv_without_addons_header") {
                                Text(
                                    text = "${quotesWithoutAddOns.size} Plans found without Add-ons",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.Slate800,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                                )
                            }
                            items(items = quotesWithoutAddOns, key = { "wo_${it.id}" }) { quote ->
                                CvInsurerQuoteCard(
                                    quote = quote,
                                    uiState = uiState,
                                    isCompared = quote.id in uiState.compareSelectedIds,
                                    isAddOnsExpanded = false,
                                    selectedFilterAddOnIds = emptySet(),
                                    onToggleAddOnsExpanded = {},
                                    onToggleCompare = { onAction(CvAction.ToggleCompareQuote(quote.id)) },
                                    onBuyNowClick = { onAction(CvAction.OnRequestBuyNow(quote)) },
                                    onShareClick = { onShareQuoteClick(quote) },
                                    onPolicyDetailsClick = { onOpenPolicyDetail(quote) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (uiState.declinedInsurers.isNotEmpty()) {
                            item(key = "cv_declined_insurers") {
                                DeclinedInsurersCard(
                                    insurers = uiState.declinedInsurers,
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }

                        if (sortedQuotes.isNotEmpty() && isPollingStopped) {
                            item(key = "cv_polling_stopped") {
                                QuotePollingStoppedCard(
                                    isOnline = true,
                                    onRetry = { onAction(CvAction.RetryQuoteRefresh) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        } else if (isFetchingMore) {
                            item(key = "cv_fetching_footer") {
                                QuoteFetchingFooter(
                                    progressText = uiState.progress.let { p ->
                                        val answered = (p.success + p.fail).coerceAtMost(p.total)
                                        if (p.total > 0) "$answered of ${p.total} insurers responded" else null
                                    },
                                    progress = uiState.progress.let { p ->
                                        val answered = (p.success + p.fail).coerceAtMost(p.total)
                                        if (p.total > 0) answered.toFloat() / p.total.toFloat() else null
                                    },
                                    skeletonCount = if (sortedQuotes.isEmpty()) 2 else 1,
                                    hasQuotes = sortedQuotes.isNotEmpty(),
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        } else if (uiState.isQuoteRefreshFailed) {
                            item(key = "cv_refresh_error") {
                                QuoteRefreshErrorCard(
                                    message = uiState.quoteRefreshError ?: ErrorMessages.UNKNOWN,
                                    title = null,
                                    kind = ErrorKind.UNKNOWN,
                                    code = null,
                                    onRetry = { onAction(CvAction.RetryQuoteRefresh) },
                                    showPullToRetryHint = true,
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        } else if (isTimedOut) {
                            item(key = "cv_timed_out") {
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

                    QuotesUpdatedPill(
                        notice = uiState.quotesUpdatedNotice,
                        onShown = { onAction(CvAction.OnConsumeQuotesUpdatedNotice) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    )

                    AnimatedVisibility(
                        visible = uiState.compareSelectedIds.isNotEmpty(),
                        enter = fadeIn(tween(180)) + expandVertically(),
                        exit = fadeOut(tween(180)) + shrinkVertically(),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, bottom = 16.dp)
                    ) {
                        CvFloatingCompareButton(
                            selectedCount = uiState.compareSelectedIds.size,
                            onClick = onNavigateToCompareQuotes
                        )
                    }
                }
            }
        )
    }

    if (uiState.showSortSheet) {
        CvSortBottomSheet(
            selectedOrder = uiState.sortOrder,
            onOrderSelected = { onAction(CvAction.SortOrderSelected(it)) },
            onDismissRequest = { onAction(CvAction.OnShowSortSheet(false)) }
        )
    }

    if (uiState.showFeedbackDialog) {
        FeedbackDialog(
            rating = feedbackRating,
            feedbackText = feedbackText,
            onRatingChange = { feedbackRating = it },
            onFeedbackTextChange = { feedbackText = it },
            onSubmit = {
                onAction(CvAction.OnShowFeedbackDialog(false))
                feedbackRating = 0
                feedbackText = ""
            },
            onDismissRequest = { onAction(CvAction.OnShowFeedbackDialog(false)) }
        )
    }

    if (showVariantSheet) {
        AppSearchableBottomSheet(
            title = "Select Variant",
            items = uiState.quoteVariantOptions,
            selectedItem = uiState.selectedQuoteVariantOption,
            showSearch = true,
            onItemSelected = { opt ->
                val picked = uiState.quoteVariantItems.firstOrNull { it.vehicleId.toString() == opt.value }
                if (picked != null) {
                    showVariantSheet = false
                    onAction(CvAction.OnPickQuoteVariant(picked))
                }
            },
            onDismiss = { showVariantSheet = false },
            headerContent = {
                AnimatedVisibility(visible = uiState.quoteVariantLoadState is FuelVariantState.Loading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AppColors.PrimaryBlue)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = "Loading variants...", fontSize = 13.sp, color = AppColors.TextSecondary)
                    }
                }
                val err = uiState.quoteVariantLoadState as? FuelVariantState.Error
                if (err != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = err.message.ifBlank { MotorQuoteMessages.VARIANTS_LOAD_FAILED },
                            fontSize = 13.sp,
                            color = AppColors.TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onAction(CvAction.OnRetryQuoteVariants) }) {
                            Text(text = "Retry", fontWeight = FontWeight.SemiBold, color = AppColors.PrimaryBlue)
                        }
                    }
                }
            }
        )
    }

    uiState.buyNowConfirmQuote?.let { confirmQuote ->
        CvBuyNowConfirmationBottomSheet(
            quote = confirmQuote,
            uiState = uiState,
            onConfirmBuyNow = { onConfirmBuyNow(confirmQuote) },
            onDismiss = { onAction(CvAction.OnDismissBuyNow) }
        )
    }

    if (uiState.showNoCpaConsentDialog) {
        AppConfirmPopup(
            title = "CPA Declaration",
            message = "By not choosing PA, you agree to either already having a PA cover of 15 Lakhs, or not a valid driving license.",
            confirmLabel = "Confirm",
            contentAlign = PopupContentAlign.Start,
            onConfirm = { onAction(CvAction.OnConfirmNoCpaConsent) },
            onDismiss = { onAction(CvAction.OnDismissNoCpaConsent) }
        )
    }

    if (uiState.showVariantConfirmDialog && uiState.pendingQuoteVariant != null) {
        AppConfirmPopup(
            title = "Variant changed",
            message = "Switching to ${uiState.pendingQuoteVariant.displayLabel} will recalculate quotes for this vehicle.",
            confirmLabel = "Re-calculate",
            onConfirm = { onAction(CvAction.OnConfirmQuoteVariantChange) },
            onDismiss = { onAction(CvAction.OnDismissQuoteVariantConfirm) }
        )
    }

    uiState.activeControlInfo?.let { info ->
        key(info) {
            AppInfoPopup(
                title = info.title.orEmpty(),
                message = info.message,
                onDismiss = { onAction(CvAction.OnDismissControlInfo) }
            )
        }
    }

    uiState.validationAlert?.let { alert ->
        key(alert) {
            AppWarningPopup(
                title = alert.title,
                message = alert.message,
                confirmLabel = "Got it",
                onDismiss = { onAction(CvAction.OnDismissValidationAlert) }
            )
        }
    }
}

private fun viewModelTriggerVariantLoad(onAction: (CvAction) -> Unit) {
    onAction(CvAction.OnOpenQuoteVariantSheet)
}

@Composable
private fun CvFloatingCompareButton(
    selectedCount: Int,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = AppColors.PrimaryBlue
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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

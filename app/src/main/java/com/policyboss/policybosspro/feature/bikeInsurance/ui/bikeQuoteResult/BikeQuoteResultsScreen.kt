package com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteResult

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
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
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCompareQuotesMapper
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCpaOption
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeFilterCategory
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuote
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuotePopup
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiEvent
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeCompare.pdf.BikeCompareQuotePdfGenerator
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteResult.component.BikeBuyNowConfirmationBottomSheet
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteResult.component.BikeInsurerQuoteCard
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteResult.component.BikeQuoteMorphingStatsBar
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteResult.component.BikeQuoteSummaryBodyCard
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteResult.component.BikeSortBottomSheet
import com.policyboss.policybosspro.feature.bikeInsurance.viewmodel.BikeViewModel
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantState
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.DeclinedInsurersCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.FeedbackDialog
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteFetchTimedOutNote
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteFetchingFooter
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuotePollingStoppedCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteRefreshErrorCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteResultsBottomBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteValidityBanner
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuotesUpdatedPill
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.RemoveZextraBundleBottomSheet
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BikeQuoteResultsRoute(
    viewModel: BikeViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToEditForm: () -> Unit,
    onNavigateToFilters: (BikeFilterCategory) -> Unit,
    onNavigateToPolicyDetail: () -> Unit,
    onNavigateToCompareQuotes: () -> Unit,
    onNavigateToBuyNow: (BikeQuote) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var sharingQuoteId by remember { mutableStateOf<String?>(null) }
    var isSharingAllPdf by remember { mutableStateOf(false) }

    ObserveAsEvents(flow = viewModel.uiEvent) { event ->
        if (event is BikeUiEvent.ShowSnackbar) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val shareQuotesPdf: (List<BikeQuote>, String?) -> Unit = { quotesToShare, singleId ->
        scope.launch {
            if (singleId != null) sharingQuoteId = singleId else isSharingAllPdf = true
            try {
                val compareState = BikeCompareQuotesMapper.map(quotesToShare, uiState)
                val file = withContext(Dispatchers.IO) {
                    BikeCompareQuotePdfGenerator.generateToCacheFile(context, compareState)
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Bike Quote PDF"))
            } catch (e: Exception) {
                Toast.makeText(context, "Unable to generate PDF: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                sharingQuoteId = null
                isSharingAllPdf = false
            }
        }
    }

    BackHandler {
        viewModel.onAction(BikeAction.OnLeaveQuoteResults)
        onNavigateBack()
    }

    BikeQuoteResultsScreen(
        uiState = uiState,
        sharingQuoteId = sharingQuoteId,
        isSharingAllPdf = isSharingAllPdf,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction,
        onBackClick = {
            viewModel.onAction(BikeAction.OnLeaveQuoteResults)
            onNavigateBack()
        },
        onEditFormClick = {
            viewModel.onAction(BikeAction.OnEditFromResultsClick)
            onNavigateToEditForm()
        },
        onNavigateToFilters = { category ->
            viewModel.onAction(BikeAction.OpenFilterScreen(category))
            onNavigateToFilters(category)
        },
        onOpenPolicyDetail = { quoteId ->
            viewModel.onAction(BikeAction.OnOpenPolicyDetail(quoteId))
            onNavigateToPolicyDetail()
        },
        onNavigateToCompareQuotes = onNavigateToCompareQuotes,
        onConfirmBuyNow = { quote ->
            viewModel.onAction(BikeAction.OnDismissBuyNow)
            onNavigateToBuyNow(quote)
        },
        onShareQuoteClick = { quote ->
            if (sharingQuoteId == null && !isSharingAllPdf) {
                shareQuotesPdf(listOf(quote), quote.id)
            }
        },
        onShareAllQuotesClick = {
            if (sharingQuoteId == null && !isSharingAllPdf) {
                val pool = uiState.selectedCompareQuotes.ifEmpty { uiState.sortedQuotes.take(3) }
                if (pool.isEmpty()) {
                    Toast.makeText(context, "No quotes available to share", Toast.LENGTH_SHORT).show()
                } else {
                    shareQuotesPdf(pool, null)
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BikeQuoteResultsScreen(
    uiState: BikeUiState,
    sharingQuoteId: String?,
    isSharingAllPdf: Boolean,
    onAction: (BikeAction) -> Unit,
    onBackClick: () -> Unit,
    onEditFormClick: () -> Unit,
    onNavigateToFilters: (BikeFilterCategory) -> Unit,
    onOpenPolicyDetail: (String) -> Unit,
    onNavigateToCompareQuotes: () -> Unit,
    onConfirmBuyNow: (BikeQuote) -> Unit,
    onShareQuoteClick: (BikeQuote) -> Unit,
    onShareAllQuotesClick: () -> Unit,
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

    val isZextraSelected = uiState.isZextraActive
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

    val headerGradientStart by animateColorAsState(
        targetValue = if (isZextraSelected) AppColors.MotorZextraHeaderStart else AppColors.MotorDefaultGradientStart,
        animationSpec = tween(durationMillis = 300),
        label = "bikeHeaderStart"
    )
    val headerGradientMid by animateColorAsState(
        targetValue = if (isZextraSelected) AppColors.MotorZextraHeaderMid else AppColors.MotorDefaultGradientMid,
        animationSpec = tween(durationMillis = 300),
        label = "bikeHeaderMid"
    )
    val headerGradientEnd by animateColorAsState(
        targetValue = if (isZextraSelected) AppColors.MotorZextraHeaderEnd else AppColors.MotorDefaultGradientEnd,
        animationSpec = tween(durationMillis = 300),
        label = "bikeHeaderEnd"
    )

    val sortedQuotes = uiState.sortedQuotes
    val recommendedQuote = sortedQuotes.firstOrNull { it.isRecommended } ?: sortedQuotes.firstOrNull()
    val otherQuotes = if (recommendedQuote != null) sortedQuotes.filter { it.id != recommendedQuote.id } else sortedQuotes

    val activeFilterCount = uiState.appliedQuoteFilter.activeFilterCount(
        isTpOnly = uiState.isTpOnlyFilter,
        isOdOnly = uiState.isOdOnlyFilter,
        isCompany = uiState.isCompany
    )
    val vehicleSummary = if (uiState.isNewBike) {
        "NEW BIKE"
    } else {
        uiState.registrationNumber.ifBlank { "${uiState.make} ${uiState.model}".trim() }
    }

    val isFetchingMore = uiState.isRefreshingQuotesInPlace || uiState.premiumPollStatus == PremiumPollStatus.POLLING
    val isPollingStopped = uiState.premiumPollStatus == PremiumPollStatus.STOPPED_ON_ERROR
    val isTimedOut = uiState.premiumPollStatus == PremiumPollStatus.TIMED_OUT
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
                activeFilterCount = activeFilterCount,
                isSharingPdf = isSharingAllPdf,
                onEditVehicleClick = onEditFormClick,
                onFiltersClick = { onNavigateToFilters(uiState.availableFilterCategories.first()) },
                onSortClick = { onAction(BikeAction.OnShowSortSheet(true)) },
                onShareClick = onShareAllQuotesClick
            )
        }
    ) { innerPadding ->
        CollapsingScaffold(
            expandedHeaderHeight = expandedHeaderHeight,
            collapsedHeaderHeight = collapsedHeaderHeight,
            topInset = topSafeArea,
            bottomPadding = if (uiState.selectedCompareQuoteIds.isNotEmpty()) 84.dp else 24.dp,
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
                            val gradientBrush = if (isZextraSelected) {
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
                                        .clickable { onAction(BikeAction.OnShowFeedbackDialog(true)) }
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
                                validUptoText = if (uiState.quoteValidUpto.isNotBlank()) {
                                    "Valid upto ${uiState.quoteValidUpto}"
                                } else {
                                    ""
                                },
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
                    BikeQuoteMorphingStatsBar(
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
                                onRefresh = { onAction(BikeAction.OnRetryQuoteRefresh) }
                            ),
                        contentPadding = PaddingValues(
                            top = dynamicPadding.calculateTopPadding() + 8.dp,
                            bottom = dynamicPadding.calculateBottomPadding()
                        )
                    ) {
                        item(key = "bike_summary_card") {
                            BikeQuoteSummaryBodyCard(
                                uiState = uiState,
                                onAction = onAction,
                                onNavigateToFilters = onNavigateToFilters,
                                onOpenVariantSheet = { showVariantSheet = true },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }

                        if (sortedQuotes.isEmpty() && uiState.premiumPollStatus == PremiumPollStatus.COMPLETE) {
                            item(key = "no_bike_quotes") {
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

                        if (recommendedQuote != null) {
                            item(key = "recommended_header") {
                                val animatedPlansCount by animateIntAsState(
                                    targetValue = uiState.totalQuotesCount,
                                    animationSpec = tween(durationMillis = 600),
                                    label = "bikePlansFound"
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (animatedPlansCount == 1) "1 Plan Found" else "$animatedPlansCount Plans Found",
                                        style = MaterialTheme.typography.titleMediumBold,
                                        color = AppColors.TextPrimary
                                    )
                                }
                            }

                            item(key = "quote_${recommendedQuote.id}") {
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

                                        BikeInsurerQuoteCard(
                                            quote = recommendedQuote,
                                            uiState = uiState,
                                            isCompared = recommendedQuote.id in uiState.selectedCompareQuoteIds,
                                            isAddOnsExpanded = recommendedQuote.id in expandedAddOnQuoteIds,
                                            isSharing = sharingQuoteId == recommendedQuote.id,
                                            onToggleAddOnsExpanded = {
                                                expandedAddOnQuoteIds = if (recommendedQuote.id in expandedAddOnQuoteIds) {
                                                    expandedAddOnQuoteIds - recommendedQuote.id
                                                } else {
                                                    expandedAddOnQuoteIds + recommendedQuote.id
                                                }
                                            },
                                            onToggleCompare = { onAction(BikeAction.OnToggleCompareQuote(recommendedQuote.id)) },
                                            onBuyNowClick = { onAction(BikeAction.OnRequestBuyNow(recommendedQuote)) },
                                            onShareClick = { onShareQuoteClick(recommendedQuote) },
                                            onPolicyDetailsClick = { onOpenPolicyDetail(recommendedQuote.id) }
                                        )
                                    }
                                }
                            }
                        }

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

                            items(items = otherQuotes, key = { it.id }) { quote ->
                                BikeInsurerQuoteCard(
                                    quote = quote,
                                    uiState = uiState,
                                    isCompared = quote.id in uiState.selectedCompareQuoteIds,
                                    isAddOnsExpanded = quote.id in expandedAddOnQuoteIds,
                                    isSharing = sharingQuoteId == quote.id,
                                    onToggleAddOnsExpanded = {
                                        expandedAddOnQuoteIds = if (quote.id in expandedAddOnQuoteIds) {
                                            expandedAddOnQuoteIds - quote.id
                                        } else {
                                            expandedAddOnQuoteIds + quote.id
                                        }
                                    },
                                    onToggleCompare = { onAction(BikeAction.OnToggleCompareQuote(quote.id)) },
                                    onBuyNowClick = { onAction(BikeAction.OnRequestBuyNow(quote)) },
                                    onShareClick = { onShareQuoteClick(quote) },
                                    onPolicyDetailsClick = { onOpenPolicyDetail(quote.id) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (uiState.declinedInsurers.isNotEmpty()) {
                            item(key = "declined_insurers") {
                                DeclinedInsurersCard(
                                    insurers = uiState.declinedInsurers,
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }

                        if (sortedQuotes.isNotEmpty() && isPollingStopped) {
                            item(key = "quotes_polling_stopped") {
                                QuotePollingStoppedCard(
                                    isOnline = true,
                                    onRetry = { onAction(BikeAction.OnRetryQuoteRefresh) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        } else if (isFetchingMore) {
                            item(key = "quotes_fetching_footer") {
                                QuoteFetchingFooter(
                                    progressText = uiState.premiumProgress?.let { p ->
                                        val answered = (p.success + p.fail).coerceAtMost(p.total)
                                        if (p.total > 0) "$answered of ${p.total} insurers responded" else null
                                    },
                                    progress = uiState.premiumProgress?.let { p ->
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
                            item(key = "quotes_refresh_error") {
                                QuoteRefreshErrorCard(
                                    message = uiState.quoteRefreshError ?: uiState.errorMessage ?: ErrorMessages.UNKNOWN,
                                    title = null,
                                    kind = ErrorKind.UNKNOWN,
                                    code = null,
                                    onRetry = { onAction(BikeAction.OnRetryQuoteRefresh) },
                                    showPullToRetryHint = true,
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        } else if (isTimedOut) {
                            item(key = "quotes_timed_out") {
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
                        onShown = { onAction(BikeAction.OnConsumeQuotesUpdatedNotice) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    )

                    AnimatedVisibility(
                        visible = uiState.selectedCompareQuoteIds.isNotEmpty(),
                        enter = fadeIn(tween(180)) + expandVertically(),
                        exit = fadeOut(tween(180)) + shrinkVertically(),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, bottom = 16.dp)
                    ) {
                        BikeFloatingCompareButton(
                            selectedCount = uiState.selectedCompareQuoteIds.size,
                            onClick = onNavigateToCompareQuotes
                        )
                    }
                }
            }
        )
    }

    if (uiState.showSortSheet) {
        BikeSortBottomSheet(
            selectedOrder = uiState.sortOrder,
            onOrderSelected = { onAction(BikeAction.OnSelectSortOrder(it)) },
            onDismissRequest = { onAction(BikeAction.OnShowSortSheet(false)) }
        )
    }

    if (uiState.showRemoveZextraSheet) {
        val initialCarOption = when (uiState.cpaOption) {
            BikeCpaOption.INSURER_CPA -> CpaCoverageOption.INSURER_CPA
            BikeCpaOption.NO_CPA -> CpaCoverageOption.NO_CPA
            else -> CpaCoverageOption.INSURER_CPA
        }
        RemoveZextraBundleBottomSheet(
            initialOption = initialCarOption,
            onDismiss = { onAction(BikeAction.OnDismissRemoveZextraSheet) },
            onConfirm = { chosen ->
                val mapped = when (chosen) {
                    CpaCoverageOption.INSURER_CPA -> BikeCpaOption.INSURER_CPA
                    CpaCoverageOption.NO_CPA -> BikeCpaOption.NO_CPA
                    else -> BikeCpaOption.NO_CPA
                }
                onAction(BikeAction.OnConfirmRemoveZextraBundle(mapped))
            }
        )
    }

    if (uiState.showFeedbackDialog) {
        FeedbackDialog(
            rating = feedbackRating,
            feedbackText = feedbackText,
            onRatingChange = { feedbackRating = it },
            onFeedbackTextChange = { feedbackText = it },
            onSubmit = {
                onAction(BikeAction.OnShowFeedbackDialog(false))
                feedbackRating = 0
                feedbackText = ""
            },
            onDismissRequest = { onAction(BikeAction.OnShowFeedbackDialog(false)) }
        )
    }

    if (showVariantSheet) {
        AppSearchableBottomSheet(
            title = "Select Variant",
            items = uiState.quoteVariantOptions,
            selectedItem = uiState.selectedQuoteVariantOption,
            showSearch = true,
            onItemSelected = { opt ->
                val picked = uiState.quoteVariantItems.firstOrNull { it.variantId == opt.value }
                if (picked != null) {
                    showVariantSheet = false
                    onAction(BikeAction.OnPickQuoteVariant(picked))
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
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = AppColors.PrimaryBlue
                        )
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
                        TextButton(onClick = { onAction(BikeAction.OnRetryQuoteVariants) }) {
                            Text(text = "Retry", fontWeight = FontWeight.SemiBold, color = AppColors.PrimaryBlue)
                        }
                    }
                }
            }
        )
    }

    uiState.buyNowConfirmQuote?.let { confirmQuote ->
        BikeBuyNowConfirmationBottomSheet(
            quote = confirmQuote,
            uiState = uiState,
            onConfirmBuyNow = { onConfirmBuyNow(confirmQuote) },
            onDismiss = { onAction(BikeAction.OnDismissBuyNow) }
        )
    }

    uiState.activeQuotePopup?.let { popup ->
        key(popup) {
            when (popup) {
                is BikeQuotePopup.ZextraBundleConsent -> AppConfirmPopup(
                    title = "Bundle Information",
                    message = "I hereby confirm that I am voluntarily opting for the bundled product (CPA + RSA) and acknowledge that the Company is acting solely as a facilitator, offering this bundle as a value-added service for the benefit of its customers. I understand that all underlying services and benefits associated with this product will be provided directly by the respective product providers.",
                    confirmLabel = "Confirm",
                    contentAlign = PopupContentAlign.Start,
                    onConfirm = { onAction(BikeAction.OnConfirmQuotePopup) },
                    onDismiss = { onAction(BikeAction.OnDismissQuotePopup) }
                )

                is BikeQuotePopup.NoCpaConsent -> AppConfirmPopup(
                    title = "Bundle Information",
                    message = "By not choosing PA, you agree to either already having a PA cover of 15 Lakhs, or not a valid driving license.",
                    confirmLabel = "Confirm",
                    contentAlign = PopupContentAlign.Start,
                    onConfirm = { onAction(BikeAction.OnConfirmQuotePopup) },
                    onDismiss = { onAction(BikeAction.OnDismissQuotePopup) }
                )
            }
        }
    }

    if (uiState.showVariantConfirmDialog && uiState.pendingQuoteVariant != null) {
        AppConfirmPopup(
            title = "Variant changed",
            message = "Switching to ${uiState.pendingQuoteVariant.displayLabel} will recalculate quotes for this bike.",
            confirmLabel = "Re-calculate",
            onConfirm = { onAction(BikeAction.OnConfirmQuoteVariantChange) },
            onDismiss = { onAction(BikeAction.OnDismissQuoteVariantConfirm) }
        )
    }

    uiState.activeControlInfo?.let { info ->
        key(info) {
            val parts = info.title.orEmpty().split("|", limit = 2)
            val popupTitle = parts.getOrNull(0).orEmpty()
            val popupMessage = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: info.message
            AppInfoPopup(
                title = popupTitle,
                message = popupMessage,
                onDismiss = { onAction(BikeAction.OnDismissControlInfo) }
            )
        }
    }

    uiState.validationAlert?.let { alert ->
        key(alert) {
            AppWarningPopup(
                title = alert.title,
                message = alert.message,
                confirmLabel = "Got it",
                onDismiss = { onAction(BikeAction.OnDismissValidationAlert) }
            )
        }
    }
}

@Composable
private fun BikeFloatingCompareButton(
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

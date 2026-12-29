package com.policyboss.policybosspro.feature.home.graph

import com.policyboss.policybosspro.feature.pospBenefits.navigation.pospBenefitsVideoScreen
import android.widget.Toast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.policyboss.policybosspro.anim.NavigationAnimations
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeEntryMode
import com.policyboss.policybosspro.feature.bikeInsurance.ui.BikeFormRoute
import com.policyboss.policybosspro.feature.bikeInsurance.ui.BikeQuoteLoadingRoute
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeCompare.BikeCompareQuotesRoute
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikePolicyDetail.BikePolicyDetailRoute
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteFilter.BikeQuoteFilterRoute
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteResult.BikeQuoteResultsRoute
import com.policyboss.policybosspro.feature.bikeInsurance.viewmodel.BikeViewModel
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAction
import com.policyboss.policybosspro.feature.cvInsurance.model.CvEntryMode
import com.policyboss.policybosspro.feature.cvInsurance.ui.CvFormRoute
import com.policyboss.policybosspro.feature.cvInsurance.ui.CvQuoteLoadingRoute
import com.policyboss.policybosspro.feature.cvInsurance.ui.cvCompare.CvCompareQuotesRoute
import com.policyboss.policybosspro.feature.cvInsurance.ui.cvPolicyDetail.CvPolicyDetailRoute
import com.policyboss.policybosspro.feature.cvInsurance.ui.cvQuoteFilter.CvQuoteFilterRoute
import com.policyboss.policybosspro.feature.cvInsurance.ui.cvQuoteResult.CvQuoteResultsRoute
import com.policyboss.policybosspro.feature.cvInsurance.viewmodel.CvViewModel
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.ui.NewCarRoute
import com.policyboss.policybosspro.feature.carInsurance.ui.QuoteLoadingRoute
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.CompareQuotesRoute
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.MotorPolicyDetailRoute
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.MotorQuoteFilterRoute
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.ui.MotorQuoteResultsRoute
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import com.policyboss.policybosspro.feature.home.ui_home.HomeRoute
import com.policyboss.policybosspro.feature.home.ui_Menu.MenuRoute
import com.policyboss.policybosspro.feature.syncContact.ui.SyncContactsRoute
import com.policyboss.policybosspro.feature.syncContact.ui.SyncProcessingRoute
import com.policyboss.policybosspro.feature.syncContact.ui.dashboard.SyncContactDashboardRoute
import com.policyboss.policybosspro.feature.pospDocs.navigation.pospDocsGraph
import com.policyboss.policybosspro.feature.pospExam.navigation.pospExamScreen
import com.policyboss.policybosspro.feature.pospPayment.navigation.pospPaymentScreen
import com.policyboss.policybosspro.feature.pospTraining.navigation.pospTrainingScreen
import com.policyboss.policybosspro.navigation.AppNavigator
import com.policyboss.policybosspro.navigation.Dest
import androidx.navigation.toRoute
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.profile.ui.ProfileRoute


/*
What is toRoute()?

toRoute() is an extension function provided by Navigation Compose's
type-safe navigation.

Its job is:
Read the navigation arguments from the NavBackStackEntry and convert
them back into your destination object.
 */

fun NavGraphBuilder.homeGraph(


    appNavigator: AppNavigator,
    padding: PaddingValues

) {

    navigation<Dest.HomeGraph>(
        startDestination = Dest.Home
    ) {

        composable<Dest.Home> {

            HomeRoute(
                modifier = Modifier,
               // contentPadding = PaddingValues(0.dp),
                contentPadding = padding, // <--- 2. FIX: Pass the scaffold padding here! Not PaddingValues(0.dp)
                // --- PASS THE NAVIGATION CALLBACKS HERE ---
                onNavigateToProfile = {
                    appNavigator.navigateTo(Dest.Profile) // Adjust based on your AppNavigator setup
                },
                onGetQuoteClick = { registrationNumber ->
                    appNavigator.navigateTo(
                        Dest.NewCarInsurance(
                            entryMode = CarEntryMode.WITH_CAR_NUMBER,
                            carNumber = registrationNumber
                        )
                    )
                },
                onGetBikeQuoteClick = { registrationNumber ->
                    appNavigator.navigateTo(
                        Dest.NewBikeInsurance(
                            entryMode = BikeEntryMode.WITH_BIKE_NUMBER,
                            bikeNumber = registrationNumber
                        )
                    )
                },
                onGetCvQuoteClick = { registrationNumber ->
                    appNavigator.navigateTo(
                        Dest.NewCvInsurance(
                            entryMode = CvEntryMode.WITH_CV_NUMBER,
                            cvNumber = registrationNumber
                        )
                    )
                },
                onNavigateToMenu = {
                    appNavigator.navigateTo(Dest.Menu)
                },
                onNavigateToNewCar = { entryMode ->
                    appNavigator.navigateTo(Dest.NewCarInsurance(entryMode = entryMode))
                },
                onNavigateToNewBike = { entryMode ->
                    appNavigator.navigateTo(Dest.NewBikeInsurance(entryMode = entryMode))
                },
                onNavigateToNewCv = { entryMode ->
                    appNavigator.navigateTo(Dest.NewCvInsurance(entryMode = entryMode))
                },
                onNavigateToSyncContact = {
                    appNavigator.navigateTo(Dest.SyncContact)
                },
                onNavigateToPospDocs = {
                    appNavigator.navigateTo(Dest.PospDocsGraph) { launchSingleTop = true }
                },
                onNavigateToPospExam = {
                    appNavigator.navigateTo(Dest.PospExam) { launchSingleTop = true }
                },
                onNavigateToPospTraining = {
                    appNavigator.navigateTo(Dest.PospTraining) { launchSingleTop = true }
                },
                onNavigateToPospPayment = {
                    appNavigator.navigateTo(Dest.PospPayment) { launchSingleTop = true }
                },
                onNavigateToBenefitsVideo = { videoId ->
                    appNavigator.navigateTo(Dest.PospBenefitsVideo(videoId)) { launchSingleTop = true }
                },
                onNavigateToWebView = { url, title ->
                    appNavigator.navigateTo(Dest.CommonWebView(url = url, title = title))
                }
            )
        }

        pospBenefitsVideoScreen(appNavigator)
        pospDocsGraph(appNavigator)
        pospExamScreen(appNavigator)
        pospTrainingScreen(appNavigator)
        pospPaymentScreen(appNavigator)

        composable<Dest.Menu>(
            // 1. Moving FORWARD into Menu (Appears from Bottom to Top)
            enterTransition = { NavigationAnimations.slideInBottom },

            // When navigating DEEPER from Menu (Menu hides smoothly)
            exitTransition = { NavigationAnimations.slideOutTop },

            // When returning TO Menu from a deeper screen (Menu reappears smoothly)
            popEnterTransition = { NavigationAnimations.slideInTop },

            // 2. Moving BACKWARD out of Menu (Closes from Top to Bottom)
            popExitTransition = { NavigationAnimations.slideOutBottom }
        ) {
            MenuRoute(
                contentPadding = padding,
                onCloseClick = {
                    // Trigger normal back navigation to close Menu
                    appNavigator.navigateBack()
                },
                onNavigateToProfile = {
                    appNavigator.navigateTo(Dest.Profile)
                },
                onLogoutSuccess = {
                    appNavigator.navigateToLoginAfterLogout()
                }
            )
        }

        composable<Dest.NewCarInsurance>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val route = backStackEntry.toRoute<Dest.NewCarInsurance>()
            val viewModel: NewCarViewModel = hiltViewModel(backStackEntry)
            NewCarRoute(
                entryMode = route.entryMode,
                carNumber = route.carNumber,
                viewModel = viewModel,
                onNavigateBack = {
                    appNavigator.navigateBack()
                },
                onCloseToHome = {
                    appNavigator.popBackToHome()
                },
                onNavigateToQuoteLoading = {
                    appNavigator.navigateTo(Dest.CarQuoteLoading) {
                        launchSingleTop = true
                    }
                },
                onOpenWebView = { url, title ->
                    appNavigator.navigateTo(Dest.CommonWebView(url = url, title = title))
                }
            )
        }

        composable<Dest.CarQuoteLoading>(
            enterTransition = { NavigationAnimations.fadeIn },
            exitTransition = { NavigationAnimations.fadeOut },
            popEnterTransition = { NavigationAnimations.fadeIn },
            popExitTransition = { NavigationAnimations.fadeOut }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCarInsurance>() ?: backStackEntry
            }
            val viewModel: NewCarViewModel = hiltViewModel(ownerEntry)
            QuoteLoadingRoute(
                viewModel = viewModel,
                onCloseLoading = {
                    appNavigator.popBackToHome()
                },
                onBackToForm = {
                    if (appNavigator.findBackStackEntryOrNull<Dest.EditCarDetails>() != null) {
                        appNavigator.popBackToRoute(Dest.EditCarDetails, inclusive = false)
                    } else {
                        appNavigator.popBackToNewCar()
                    }
                },
                onNavigateToQuotes = { _, _ ->
                    if (appNavigator.findBackStackEntryOrNull<Dest.MotorQuoteResults>() != null) {
                        // Replace old results + EditCarDetails + CarQuoteLoading with fresh MotorQuoteResults
                        appNavigator.navigateTo(Dest.MotorQuoteResults) {
                            popUpTo<Dest.MotorQuoteResults> { inclusive = true }
                            launchSingleTop = true
                        }
                    } else {
                        appNavigator.navigateTo(Dest.MotorQuoteResults) {
                            popUpTo<Dest.CarQuoteLoading> { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable<Dest.MotorQuoteResults>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCarInsurance>() ?: backStackEntry
            }
            val viewModel: NewCarViewModel = hiltViewModel(ownerEntry)
            MotorQuoteResultsRoute(
                viewModel = viewModel,
                onNavigateBack = {
                    viewModel.onAction(NewCarAction.OnLeaveQuoteResults)
                    appNavigator.popBackToHome()
                },
                onNavigateToForm = {
                    viewModel.onAction(NewCarAction.OnLeaveQuoteResults)
                    appNavigator.popBackToNewCar()
                },
                onNavigateToEditForm = {
                    appNavigator.navigateTo(Dest.EditCarDetails) {
                        launchSingleTop = true
                    }
                },
                onNavigateToUrl = { url, title ->
                    appNavigator.navigateTo(
                        Dest.CommonWebView(
                            url = url,
                            title = title
                        )
                    ) {
                        launchSingleTop = true
                    }
                },
                onNavigateToFilters = { category ->
                    viewModel.onAction(NewCarAction.OpenFilterScreen(category))
                    appNavigator.navigateTo(Dest.MotorQuoteFilter) {
                        launchSingleTop = true
                    }
                },
                onNavigateToPolicyDetail = {
                    appNavigator.navigateTo(Dest.MotorPolicyDetail) {
                        launchSingleTop = true
                    }
                },
                onNavigateToCompareQuotes = {
                    appNavigator.navigateTo(Dest.CompareQuotes) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<Dest.EditCarDetails>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCarInsurance>() ?: backStackEntry
            }
            val viewModel: NewCarViewModel = hiltViewModel(ownerEntry)
            NewCarRoute(
                entryMode = viewModel.uiState.value.entryMode,
                isEditMode = true,
                viewModel = viewModel,
                onNavigateBack = {
                    viewModel.onAction(NewCarAction.OnCancelEditFromResults)
                    appNavigator.navigateBack()
                },
                onCloseToHome = {
                    viewModel.onAction(NewCarAction.OnCancelEditFromResults)
                    appNavigator.navigateBack()
                },
                onNavigateToQuoteLoading = {
                    appNavigator.navigateTo(Dest.CarQuoteLoading) {
                        launchSingleTop = true
                    }
                },
                onOpenWebView = { url, title ->
                    appNavigator.navigateTo(Dest.CommonWebView(url = url, title = title))
                }
            )
        }

        composable<Dest.MotorQuoteFilter>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCarInsurance>() ?: backStackEntry
            }
            val viewModel: NewCarViewModel = hiltViewModel(ownerEntry)
            MotorQuoteFilterRoute(
                viewModel = viewModel,
                onNavigateBack = {
                    appNavigator.navigateBack()
                }
            )
        }

        composable<Dest.MotorPolicyDetail>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCarInsurance>() ?: backStackEntry
            }
            val viewModel: NewCarViewModel = hiltViewModel(ownerEntry)
            val openBuyPage = rememberBuyPageOpener(appNavigator)
            MotorPolicyDetailRoute(
                viewModel = viewModel,
                onNavigateBack = {
                    appNavigator.navigateBack()
                },
                onNavigateToBuyNow = { quote -> openBuyPage(quote.buyNowUrl) }
            )
        }

        composable<Dest.NewBikeInsurance>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val route = backStackEntry.toRoute<Dest.NewBikeInsurance>()
            val viewModel: BikeViewModel = hiltViewModel(backStackEntry)
            BikeFormRoute(
                entryMode = route.entryMode,
                bikeNumber = route.bikeNumber,
                viewModel = viewModel,
                onNavigateBack = { appNavigator.navigateBack() },
                onCloseToHome = { appNavigator.popBackToHome() },
                onNavigateToQuoteLoading = {
                    appNavigator.navigateTo(Dest.BikeQuoteLoading) { launchSingleTop = true }
                },
                onOpenWebView = { url, title ->
                    appNavigator.navigateTo(Dest.CommonWebView(url = url, title = title))
                }
            )
        }

        composable<Dest.BikeQuoteLoading>(
            enterTransition = { NavigationAnimations.fadeIn },
            exitTransition = { NavigationAnimations.fadeOut },
            popEnterTransition = { NavigationAnimations.fadeIn },
            popExitTransition = { NavigationAnimations.fadeOut }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewBikeInsurance>() ?: backStackEntry
            }
            val viewModel: BikeViewModel = hiltViewModel(ownerEntry)
            BikeQuoteLoadingRoute(
                viewModel = viewModel,
                onCloseLoading = { appNavigator.popBackToHome() },
                onBackToForm = {
                    if (appNavigator.findBackStackEntryOrNull<Dest.EditBikeDetails>() != null) {
                        appNavigator.popBackToRoute(Dest.EditBikeDetails, inclusive = false)
                    } else {
                        appNavigator.popBackToNewBike()
                    }
                },
                onNavigateToQuotes = { _, _ ->
                    if (appNavigator.findBackStackEntryOrNull<Dest.BikeQuoteResults>() != null) {
                        appNavigator.navigateTo(Dest.BikeQuoteResults) {
                            popUpTo<Dest.BikeQuoteResults> { inclusive = true }
                            launchSingleTop = true
                        }
                    } else {
                        appNavigator.navigateTo(Dest.BikeQuoteResults) {
                            popUpTo<Dest.BikeQuoteLoading> { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable<Dest.BikeQuoteResults>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewBikeInsurance>() ?: backStackEntry
            }
            val viewModel: BikeViewModel = hiltViewModel(ownerEntry)
            val openBuyPage = rememberBuyPageOpener(appNavigator)
            BikeQuoteResultsRoute(
                viewModel = viewModel,
                onNavigateBack = {
                    viewModel.onAction(BikeAction.OnLeaveQuoteResults)
                    appNavigator.popBackToHome()
                },
                onNavigateToEditForm = {
                    appNavigator.navigateTo(Dest.EditBikeDetails) { launchSingleTop = true }
                },
                onNavigateToFilters = { category ->
                    viewModel.onAction(BikeAction.OpenFilterScreen(category))
                    appNavigator.navigateTo(Dest.BikeQuoteFilter) { launchSingleTop = true }
                },
                onNavigateToPolicyDetail = {
                    appNavigator.navigateTo(Dest.BikePolicyDetail) { launchSingleTop = true }
                },
                onNavigateToCompareQuotes = {
                    appNavigator.navigateTo(Dest.BikeCompareQuotes) { launchSingleTop = true }
                },
                onNavigateToBuyNow = { quote -> openBuyPage(quote.buyNowUrl) }
            )
        }

        composable<Dest.EditBikeDetails>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewBikeInsurance>() ?: backStackEntry
            }
            val viewModel: BikeViewModel = hiltViewModel(ownerEntry)
            BikeFormRoute(
                entryMode = viewModel.uiState.value.entryMode,
                isEditMode = true,
                viewModel = viewModel,
                onNavigateBack = {
                    viewModel.onAction(BikeAction.OnCancelEditFromResults)
                    appNavigator.navigateBack()
                },
                onCloseToHome = {
                    viewModel.onAction(BikeAction.OnCancelEditFromResults)
                    appNavigator.navigateBack()
                },
                onNavigateToQuoteLoading = {
                    appNavigator.navigateTo(Dest.BikeQuoteLoading) { launchSingleTop = true }
                },
                onOpenWebView = { url, title ->
                    appNavigator.navigateTo(Dest.CommonWebView(url = url, title = title))
                }
            )
        }

        composable<Dest.BikeQuoteFilter>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewBikeInsurance>() ?: backStackEntry
            }
            val viewModel: BikeViewModel = hiltViewModel(ownerEntry)
            BikeQuoteFilterRoute(
                viewModel = viewModel,
                onNavigateBack = { appNavigator.navigateBack() }
            )
        }

        composable<Dest.BikePolicyDetail>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewBikeInsurance>() ?: backStackEntry
            }
            val viewModel: BikeViewModel = hiltViewModel(ownerEntry)
            val openBuyPage = rememberBuyPageOpener(appNavigator)
            BikePolicyDetailRoute(
                viewModel = viewModel,
                onNavigateBack = { appNavigator.navigateBack() },
                onNavigateToBuyNow = { quote -> openBuyPage(quote.buyNowUrl) }
            )
        }

        composable<Dest.BikeCompareQuotes>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewBikeInsurance>() ?: backStackEntry
            }
            val viewModel: BikeViewModel = hiltViewModel(ownerEntry)
            val openBuyPage = rememberBuyPageOpener(appNavigator)
            BikeCompareQuotesRoute(
                viewModel = viewModel,
                onNavigateBack = { appNavigator.navigateBack() },
                onNavigateToBuyNow = { quote -> openBuyPage(quote.buyNowUrl) }
            )
        }

        // --- Commercial Vehicle (CV) Insurance Flow ---
        composable<Dest.NewCvInsurance>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val route = backStackEntry.toRoute<Dest.NewCvInsurance>()
            val viewModel: CvViewModel = hiltViewModel(backStackEntry)
            CvFormRoute(
                viewModel = viewModel,
                entryMode = route.entryMode,
                cvNumber = route.cvNumber,
                onBack = { appNavigator.navigateBack() },
                onNavigateToLoading = {
                    appNavigator.navigateTo(Dest.CvQuoteLoading) { launchSingleTop = true }
                },
                onOpenWebView = { url, title ->
                    appNavigator.navigateTo(Dest.CommonWebView(url = url, title = title)) { launchSingleTop = true }
                }
            )
        }

        composable<Dest.CvQuoteLoading>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCvInsurance>() ?: backStackEntry
            }
            val viewModel: CvViewModel = hiltViewModel(ownerEntry)
            CvQuoteLoadingRoute(
                viewModel = viewModel,
                onBack = { appNavigator.navigateBack() },
                onQuotesReady = {
                    if (appNavigator.findBackStackEntryOrNull<Dest.CvQuoteResults>() != null) {
                        appNavigator.navigateTo(Dest.CvQuoteResults) {
                            popUpTo<Dest.CvQuoteResults> { inclusive = true }
                            launchSingleTop = true
                        }
                    } else {
                        appNavigator.navigateTo(Dest.CvQuoteResults) {
                            popUpTo<Dest.CvQuoteLoading> { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable<Dest.CvQuoteResults>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCvInsurance>() ?: backStackEntry
            }
            val viewModel: CvViewModel = hiltViewModel(ownerEntry)
            val openBuyPage = rememberBuyPageOpener(appNavigator)
            CvQuoteResultsRoute(
                viewModel = viewModel,
                onBack = {
                    viewModel.onAction(CvAction.OnLeaveQuoteResults)
                    appNavigator.popBackToHome()
                },
                onEditClick = {
                    appNavigator.navigateTo(Dest.EditCvDetails) { launchSingleTop = true }
                },
                onOpenFilter = { category ->
                    viewModel.onAction(CvAction.OpenFilterScreen(category))
                    appNavigator.navigateTo(Dest.CvQuoteFilter) { launchSingleTop = true }
                },
                onOpenPolicyDetail = {
                    appNavigator.navigateTo(Dest.CvPolicyDetail) { launchSingleTop = true }
                },
                onOpenCompare = {
                    appNavigator.navigateTo(Dest.CvCompareQuotes) { launchSingleTop = true }
                },
                onNavigateToBuyNow = { quote -> openBuyPage(quote.buyNowUrl) }
            )
        }

        composable<Dest.EditCvDetails>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCvInsurance>() ?: backStackEntry
            }
            val viewModel: CvViewModel = hiltViewModel(ownerEntry)
            CvFormRoute(
                viewModel = viewModel,
                entryMode = viewModel.uiState.value.entryMode,
                cvNumber = null,
                isEditingFromResults = true,
                onBack = {
                    viewModel.onAction(CvAction.OnCancelEditFromResults)
                    appNavigator.navigateBack()
                },
                onNavigateToLoading = {
                    appNavigator.navigateTo(Dest.CvQuoteLoading) { launchSingleTop = true }
                },
                onOpenWebView = { url, title ->
                    appNavigator.navigateTo(Dest.CommonWebView(url = url, title = title)) { launchSingleTop = true }
                }
            )
        }

        composable<Dest.CvQuoteFilter>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCvInsurance>() ?: backStackEntry
            }
            val viewModel: CvViewModel = hiltViewModel(ownerEntry)
            CvQuoteFilterRoute(
                viewModel = viewModel,
                onBack = { appNavigator.navigateBack() }
            )
        }

        composable<Dest.CvPolicyDetail>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCvInsurance>() ?: backStackEntry
            }
            val viewModel: CvViewModel = hiltViewModel(ownerEntry)
            val openBuyPage = rememberBuyPageOpener(appNavigator)
            CvPolicyDetailRoute(
                viewModel = viewModel,
                onBack = { appNavigator.navigateBack() },
                onNavigateToBuyNow = { quote -> openBuyPage(quote.buyNowUrl) }
            )
        }

        composable<Dest.CvCompareQuotes>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCvInsurance>() ?: backStackEntry
            }
            val viewModel: CvViewModel = hiltViewModel(ownerEntry)
            val openBuyPage = rememberBuyPageOpener(appNavigator)
            CvCompareQuotesRoute(
                viewModel = viewModel,
                onBack = { appNavigator.navigateBack() },
                onNavigateToBuyNow = { quote -> openBuyPage(quote.buyNowUrl) }
            )
        }

        composable<Dest.CompareQuotes>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val ownerEntry = remember(backStackEntry) {
                appNavigator.findBackStackEntryOrNull<Dest.NewCarInsurance>() ?: backStackEntry
            }
            val newCarViewModel: NewCarViewModel = hiltViewModel(ownerEntry)
            val openBuyPage = rememberBuyPageOpener(appNavigator)
            CompareQuotesRoute(
                newCarViewModel = newCarViewModel,
                onNavigateBack = {
                    appNavigator.navigateBack()
                },
                onNavigateToBuyNow = { quote -> openBuyPage(quote.buyNowUrl) }
            )
        }

        composable<Dest.CommonWebView>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) { backStackEntry ->
            val route = backStackEntry.toRoute<Dest.CommonWebView>()
            com.policyboss.policybosspro.feature.common.CommonWebViewScreen(
                url = route.url,
                title = route.title,
                onNavigateBack = {
                    appNavigator.navigateBack()
                }
            )
        }

        composable<Dest.SyncContact>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) {
            SyncContactsRoute(
                onBackClick = {
                    appNavigator.navigateBack()
                },
                onNavigateToProcessing = {
                    appNavigator.navigateTo(Dest.SyncContactProcess)
                }
            )
        }

        composable<Dest.SyncContactProcess>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) {
            SyncProcessingRoute(
                onNavigateToDashboard = {
                    appNavigator.navigateTo(Dest.SyncContactDashboard) {
                        popUpTo<Dest.SyncContactProcess> { inclusive = true }
                    }
                }
            )
        }

        // From the Home sync banner: dashboard -> back to the existing Home, sync screens popped.
        composable<Dest.SyncContactDashboard>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) {
            SyncContactDashboardRoute(
                onContinueToHome = {
                    appNavigator.safePopBackToRoute(
                        destination = Dest.HomeGraph,
                        inclusive = false,
                        fallback = { appNavigator.navigateToHome() }
                    )
                }
            )
        }

        composable<Dest.Profile>(
            enterTransition = { NavigationAnimations.slideInBottom },
            exitTransition = { NavigationAnimations.slideOutTop },
            popEnterTransition = { NavigationAnimations.slideInTop },
            popExitTransition = { NavigationAnimations.slideOutBottom }


        ) {
            ProfileRoute(
                onNavigateBack = {
                    appNavigator.navigateBack()
                },
                onNavigateToEditPersonalInfo = {
                    appNavigator.navigateTo(Dest.EditPersonalInfo)
                }
            )
        }

        composable<Dest.EditPersonalInfo>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition = { NavigationAnimations.slideOutRight }
        ) {
            com.policyboss.policybosspro.feature.profile.ui.EditPersonalInfoRoute(
                onNavigateBack = {
                    appNavigator.navigateBack()
                }
            )
        }
    }
}

/** Opens the insurer's own proposal page; without its link the agent is told, never sent elsewhere. */
@Composable
private fun rememberBuyPageOpener(appNavigator: AppNavigator): (String?) -> Unit {
    val context = LocalContext.current
    return remember(appNavigator, context) {
        { url ->
            if (url.isNullOrBlank()) {
                Toast.makeText(context, MotorQuoteMessages.BUY_LINK_MISSING, Toast.LENGTH_LONG).show()
            } else {
                appNavigator.navigateTo(Dest.CommonWebView(url = url, title = "Proposal & Payment")) {
                    launchSingleTop = true
                }
            }
        }
    }
}

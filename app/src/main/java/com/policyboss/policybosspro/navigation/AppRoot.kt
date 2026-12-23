package com.policyboss.policybosspro.navigation


import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.mainScreen.customBottomNavBar.BottomNavItem
import com.policyboss.policybosspro.mainScreen.customBottomNavBar.CustomBottomNavigationBar
import com.policyboss.policybosspro.navigation.graphs.authGraph
import com.policyboss.policybosspro.navigation.graphs.mainGraph
import com.policyboss.policybosspro.ui.CustomSplashScreen
import com.policyboss.policybosspro.ui.components.coachmark.HomeTourRegistry
import com.policyboss.policybosspro.ui.components.coachmark.HomeTourSteps
import com.policyboss.policybosspro.ui.components.coachmark.LocalHomeTourRegistry
import com.policyboss.policybosspro.ui.components.coachmark.SpotlightCoachMarkOverlay
import com.policyboss.policybosspro.ui.components.offline.ConnectivityBanner
import com.policyboss.policybosspro.ui.components.offline.ConnectivityBannerState
import com.policyboss.policybosspro.ui.components.offline.LocalStatusBarCoveredByBanner
import com.policyboss.policybosspro.ui.components.offline.rememberConnectivityBannerState
import androidx.compose.material3.Snackbar
import com.policyboss.policybosspro.ui.components.snackBar.BrandedSnackbar
import com.policyboss.policybosspro.ui.components.snackBar.BrandedSnackbarVisuals
import com.policyboss.policybosspro.ui.components.snackBar.LocalAppSnackbar
import com.policyboss.policybosspro.utils.extension.clearFocusOnTap
import kotlin.system.exitProcess

//import com.policyboss.policybosspro.feature.mainScreen.customBottomNavBar.BottomNavItem
//import com.policyboss.policybosspro.feature.mainScreen.customBottomNavBar.CustomBottomNavigationBar
//import com.policyboss.policybosspro.navigation.AppNavigator
//import com.policyboss.policybosspro.navigation.Dest
//import com.policyboss.policybosspro.ui.CustomSplashScreen
//import com.policyboss.policybosspro.ui.components.snackBar.LocalAppSnackbar
//import com.policyboss.policybosspro.utils.extension.clearFocusOnTap
//import kotlin.system.exitProcess

// 📁 AppRoot.kt (This replaces AppNavGraph and MainScreen completely)

/*
NavHostController = the real engine. It can do everything: navigate, pop, read back stack, get back stack entries, access saved state — all of it.
AppNavigator = a wrapper you built around that engine. It doesn't have new power of its own — it just holds a private reference to the real NavController and exposes only the specific pieces you decide screens are allowed to use (navigateTo, navigateBack, navigateToTab, etc.).


 */
/*

Q: Why did we need NavHostController in the first place?
Because one specific thing — sharing a ViewModel between Dest.Privilege
 and Dest.PrivilegeStories — requires calling getBackStackEntry<Dest.PrivilegeGraph>(). That method exists only on NavController/NavHostController, not anywhere else. So to do that one thing, privilegeGraph had to receive the controller as a parameter.

Q: What's the problem with just passing it in directly?
NavHostController can do everything — navigate anywhere, pop anything, read the whole app's back stack.
 Handing the whole thing to privilegeGraph gives it far more power than it actually needs (it only needed that one method), and it opens the door for anyone to bypass AppNavigator and call navController.navigate(...) directly — which is exactly what caused the repeated crashes earlier in this thread (wrong controller, wrong tree).

Q: So how do we resolve it using only AppNavigator?
Give AppNavigator its own version of that one method, so it wraps it instead of exposing the whole controller:
kotlin class AppNavigator(private val navController: NavController) {

    inline fun <reified T : Any> getBackStackEntry(): NavBackStackEntry {
        return navController.getBackStackEntry<T>()
    }

    // ... your other existing methods
}

Q: Then what changes in privilegeGraph?
kotlin// Before
navController.getBackStackEntry<Dest.PrivilegeGraph>()

// After
appNavigator.getBackStackEntry<Dest.PrivilegeGraph>()
Same result. navController parameter is no longer needed anywhere in the function.
Q: What's the one-sentence rule to remember?
Whenever a screen needs a new capability from NavController,
 add a small method for it on AppNavigator — never pass the raw controller down just to get that one thing.
*/


@Composable
fun AppRoot(
    navController: NavHostController,
    startDestination: Dest,
    initialDestinationOverride: String? = null,
    authStartDestination: Dest = Dest.Welcome,
    showHomeTour: Boolean = false,
    onDismissHomeTour: () -> Unit = {},
    /** App-wide connectivity; drives the offline banner above every screen. */
    isOnline: Boolean = true
) {
    val appNavigator = remember(navController) { AppNavigator(navController) }

    val currentDestination = appNavigator.currentDestination()

    androidx.compose.runtime.LaunchedEffect(initialDestinationOverride) {
        if (initialDestinationOverride == com.policyboss.policybosspro.MainActivity.DEST_SYNC_CONTACT) {
            appNavigator.navigateTo(Dest.SyncContact)
        }
    }





    // 1. Single Source of Truth for Tab Data
    val bottomNavItems = remember {
        listOf(
            BottomNavItem(
                icon = R.drawable.ic_home,
                title = "Home",
                graphDestination = Dest.HomeGraph,
                rootScreen = Dest.Home::class
            ),
            BottomNavItem(
                icon = R.drawable.ic_user_circle,
                title = "Leads",
                graphDestination = Dest.ClaimGraph,
                rootScreen = Dest.Leads::class
            ),
            BottomNavItem(
                icon = R.drawable.ic_dashboard,
                title = "Dashboard",
                graphDestination = Dest.DashboardGraph,
                rootScreen = Dest.Dashboard::class
            ),
            BottomNavItem(
                icon = R.drawable.ic_moneybag,
                title = "Sales",
                graphDestination = Dest.SalesGraph,
                rootScreen = Dest.Sales::class
            ),
            BottomNavItem(
                icon = R.drawable.ic_grow,
                title = "Grow",
                graphDestination = Dest.VaultGraph,
                rootScreen = Dest.Grow::class
            )
        )
    }

//    val shouldShowBottomBar = bottomNavItems.any { item ->
//        currentDestination?.hasRoute(item.destination::class) == true
//    }

    // 2. VISIBILITY LOGIC (Leaf Match Only)
    // Checks if the current leaf destination exactly matches any of our root screens.
    // E.g., If we are on Dest.AddManualPolicy, this returns false.



    /**
     * Show BottomBar only on the root screen of each tab.
     *
     * Visible:
     * Home
     * ClaimSupport
     * PolicyVault
     * Privilege
     *
     * Hidden:
     * Profile
     * AddManualPolicy
     * PrivilegeStories
     * JoinPrivilege
     */
    // 2. VISIBILITY LOGIC (Leaf Match Only)
    val shouldShowBottomBar = bottomNavItems.any { item ->
        currentDestination?.route == item.rootScreen.qualifiedName
    }


    val context = LocalContext.current
    var showExitDialog by remember { mutableStateOf(false) }

    // ==========================================
    // 3 & 4. NEW SMART BACK HANDLER LOGIC HERE
    // ==========================================
    val currentRoute = currentDestination?.route

    // Check if we are on the Home screen
    val isHomeRoot = currentRoute == Dest.Home::class.qualifiedName

    // Check if we are on the Root screen of ANY OTHER tab (Claim, Vault, Privilege)
    val isOtherTabRoot = bottomNavItems.any { item ->
        item.rootScreen.qualifiedName == currentRoute && item.rootScreen != Dest.Home::class
    }

    // ONLY intercept the back button if we are on a Tab's root screen.

    BackHandler(enabled = isHomeRoot || isOtherTabRoot) {
        if (isHomeRoot) {
            // We are on Home -> Show exit dialog
            showExitDialog = true
        } else {
            // We are on Claim, Vault, or Privilege -> Navigate back to Home Tab
            appNavigator.navigateToTab(Dest.HomeGraph)
        }
    }


    val appSnackbarHostState = remember { SnackbarHostState() }
    val tourRegistry = remember { HomeTourRegistry() }
    var tourStepIndex by rememberSaveable(showHomeTour) { mutableIntStateOf(0) }
    val tourSteps = HomeTourSteps.all
    val currentTourStep = tourSteps.getOrNull(tourStepIndex)
    val currentTourTarget = if (
        showHomeTour &&
        isHomeRoot &&
        tourRegistry.isHomeContentVisible &&
        currentTourStep != null
    ) {
        tourRegistry.targets[currentTourStep.target]?.takeIf { !it.isEmpty }
    } else {
        null
    }

    if (showExitDialog) {
        ExitConfirmationDialog(
            onConfirm = { (context as? Activity)?.finish() ?: exitProcess(0) },
            onDismiss = { showExitDialog = false }
        )
    }

    val bannerState = rememberConnectivityBannerState(isOnline)
    CompositionLocalProvider(
        LocalAppSnackbar provides appSnackbarHostState,
        LocalHomeTourRegistry provides tourRegistry,
        LocalStatusBarCoveredByBanner provides (bannerState != ConnectivityBannerState.HIDDEN)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        // App-wide offline strip: pushes the screens down and takes over the status-bar inset,
        // so no screen needs its own "no internet" check to tell the agent they're offline
        ConnectivityBanner(state = bannerState)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (bannerState != ConnectivityBannerState.HIDDEN) {
                        Modifier.consumeWindowInsets(WindowInsets.statusBars)
                    } else {
                        Modifier
                    }
                )
        ) {
            Scaffold(

                // 🚀 APPLIED GLOBALLY HERE: It covers the entire app's background
                modifier = Modifier
                    .fillMaxSize()
                    .clearFocusOnTap(),

                // 🚀 FIX: You must mount the SnackbarHost here!
                snackbarHost = {
                    SnackbarHost(hostState = appSnackbarHostState) { data ->
                        when (val visuals = data.visuals) {
                            is BrandedSnackbarVisuals -> BrandedSnackbar(visuals, onActionClick = data::performAction)
                            else -> Snackbar(data)
                        }
                    }
                },

                bottomBar = {
                    if (shouldShowBottomBar) {
                        CustomBottomNavigationBar(
                            items = bottomNavItems,
                            currentDestination = currentDestination,
                            onTabSelected = { destination -> appNavigator.navigateToTab(destination) }
                        )
                    }
                }
            ) { padding ->

                NavHost(
                    navController = navController,
                    startDestination = startDestination   // dynamic — decided by RootViewModel
                ) {

                    composable<Dest.CustomSplash> {
                        CustomSplashScreen(
                            onTimeout = {
                                appNavigator.navigateTo(Dest.AuthGraph) {
                                    popUpTo<Dest.CustomSplash> { inclusive = true }
                                }
                            }
                        )
                    }

                    authGraph(
                        navigator = appNavigator,
                        startDestination = authStartDestination
                    )

                    mainGraph(
                        // navController = navController,
                        navigator = appNavigator,
                        padding = padding
                    )
                }
            }

            if (currentTourTarget != null) {
                SpotlightCoachMarkOverlay(
                    steps = tourSteps,
                    currentStepIndex = tourStepIndex,
                    targetRect = currentTourTarget,
                    onNext = {
                        if (tourStepIndex < tourSteps.lastIndex) {
                            tourStepIndex++
                        } else {
                            onDismissHomeTour()
                        }
                    },
                    onSkip = onDismissHomeTour,
                    onFinish = onDismissHomeTour
                )
            }
        }
        }
    }
}

// * =========================================================
// * EXIT CONFIRMATION DIALOG
// * =========================================================
// */

@Composable
fun ExitConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {

    AlertDialog(

        onDismissRequest = onDismiss,

        title = {

            Text(
                text = "Exit App",
                style = MaterialTheme.typography.titleLarge,
                // Force it to use your defined onSurface color
                color = MaterialTheme.colorScheme.onSurface
            )
        },

        text = {

            Text(
                text = "Are you sure you want to exit?",
                style = MaterialTheme.typography.bodyMedium,
                // Force it to use your defined onSurface color to avoid the purple tint
                color = MaterialTheme.colorScheme.onSurface
            )
        },

        confirmButton = {

            TextButton(

                onClick = onConfirm,

                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {

                Text("Yes")
            }
        },

        dismissButton = {

            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Text("No")
            }
        },

        containerColor = MaterialTheme.colorScheme.surface,

        tonalElevation = 6.dp
    )
}
package com.policyboss.policybosspro.feature.syncContact.ui

import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.syncContact.model.SyncContactsAction
import com.policyboss.policybosspro.feature.syncContact.model.SyncContactsEvent
import com.policyboss.policybosspro.feature.syncContact.viewmodel.SyncContactsViewModel
import com.policyboss.policybosspro.utils.permission.PermissionPrefs
import com.policyboss.policybosspro.utils.permission.PermissionRationaleDialog
import com.policyboss.policybosspro.utils.permission.PermissionSettingsDialog
import com.policyboss.policybosspro.utils.permission.na.AppPermissionManager
import com.policyboss.policybosspro.utils.permission.openAppSettings

@Composable
fun SyncContactsRoute(
    onBackClick: () -> Unit,
    onNavigateToProcessing: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SyncContactsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showRationaleDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Whether any of the permissions being requested had been asked for before this launch.
    // A denial with no rationale afterwards then means Android has blocked the request.
    var askedBeforeLaunch by remember { mutableStateOf(false) }

    // Reusing the existing AppPermissionManager configuration
    val requiredPermissions = remember {
        AppPermissionManager.contactsAndCallLog
    }

    fun missingPermissions(): Array<String> = requiredPermissions.filter { perm ->
        ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
    }.toTypedArray()

    fun hasAllRequiredPermissions(): Boolean = missingPermissions().isEmpty()

    // true = denied before, but Android still lets us ask again
    fun shouldShowRationale(permissions: Array<String>): Boolean =
        activity != null && permissions.any { perm ->
            ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
        }

    // 1. Android Runtime Permission Launcher for Multiple Permissions
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        // Re-read the real state: the result map only holds the permissions just requested.
        val denied = missingPermissions()
        when {
            denied.isEmpty() -> {
                showRationaleDialog = false
                showSettingsDialog = false
                viewModel.onPermissionGranted()
            }
            // Soft denial: explain why, and let the user ask again
            shouldShowRationale(denied) -> showRationaleDialog = true
            // Asked before and no rationale now: Android blocked it, only Settings can fix it
            askedBeforeLaunch -> showSettingsDialog = true
            // First-ever request closed with Back/outside tap: not a denial yet
            else -> showRationaleDialog = true
        }
    }

    fun requestMissingPermissions() {
        val missing = missingPermissions()
        if (missing.isEmpty()) {
            viewModel.onPermissionGranted()
            return
        }
        askedBeforeLaunch = missing.any { PermissionPrefs.wasAsked(context, it) }
        PermissionPrefs.markAsked(context, missing)
        permissionLauncher.launch(missing)
    }

    // 2. Recheck permissions on screen resume (e.g. after returning from Settings)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (hasAllRequiredPermissions()) {
                    showRationaleDialog = false
                    showSettingsDialog = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // 3. Observe ViewModel Events
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is SyncContactsEvent.RequestContactPermission -> {
                    when {
                        hasAllRequiredPermissions() -> viewModel.onPermissionGranted()
                        // Denied earlier: explain first, then ask from the dialog
                        shouldShowRationale(missingPermissions()) -> showRationaleDialog = true
                        // Never asked, or blocked: a blocked request returns at once and
                        // the launcher result opens the Settings dialog
                        else -> requestMissingPermissions()
                    }
                }
                is SyncContactsEvent.NavigateNext -> {
                    onNavigateToProcessing()
                }
                is SyncContactsEvent.ShowError -> {
                    // Handle error if needed
                }
            }
        }
    }

    // 4. Safe Back Navigation
    BackHandler {
        if (activity != null && !activity.isFinishing) {
            activity.finish()
        } else {
            onBackClick()
        }
    }

    // 5. Permission Rationale Dialog if denied with rationale
    if (showRationaleDialog) {
        PermissionRationaleDialog(
            title = "Permissions Required",
            description = "To calculate your earning potential, sync your network, and earn rewards, please grant Contact and Call Log permissions.",
            onConfirm = {
                showRationaleDialog = false
                requestMissingPermissions()
            },
            onDismiss = { showRationaleDialog = false }
        )
    }

    // 6. Permission Settings Dialog if permanently denied
    if (showSettingsDialog) {
        PermissionSettingsDialog(
            title = "Permissions Denied",
            message = "Contact and Call Log permissions were permanently denied. Please enable them in App Settings to proceed with synchronization.",
            onConfirm = {
                showSettingsDialog = false
                openAppSettings(context)
            },
            onDismiss = {
                showSettingsDialog = false
            }
        )
    }

    // 7. Render UI Screen
    SyncContactsScreen(
        uiState = uiState,
        onSyncClicked = {
            viewModel.onAction(SyncContactsAction.OnSyncContactsClick)
        },
        modifier = modifier
    )
}

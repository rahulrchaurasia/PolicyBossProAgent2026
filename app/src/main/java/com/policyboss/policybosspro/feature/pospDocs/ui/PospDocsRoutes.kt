package com.policyboss.policybosspro.feature.pospDocs.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsEvent
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.ui.components.rememberPospDocumentPickerWithPermission
import com.policyboss.policybosspro.feature.pospDocs.viewmodel.PospDocsViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents
import com.policyboss.policybosspro.ui.components.snackBar.LocalAppSnackbar
import kotlinx.coroutines.launch

// Each route connects one stateless screen to the flow's ViewModel.

@Composable
fun PospDocumentListRoute(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val state by viewModel.list.collectAsStateWithLifecycle()
    // Runs again on every return to the list
    LaunchedEffect(viewModel) { viewModel.loadStatuses() }
    PospDocsEvents(viewModel, onEvent)
    PospDocumentListScreen(state = state, onAction = viewModel::onListAction)
}

@Composable
fun PospEmailRoute(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val state by viewModel.email.collectAsStateWithLifecycle()
    BackHandler { viewModel.onEmailAction(PospDocsAction.OnBackClick) }
    PospDocsEvents(viewModel, onEvent)
    PospEmailScreen(state = state, onAction = viewModel::onEmailAction)
}

@Composable
fun PospSelfPhotoRoute(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val state by viewModel.photo.collectAsStateWithLifecycle()
    val picker = rememberPospDocumentPickerWithPermission(
        onDocumentSelected = { viewModel.onPhotoPicked(it.toString()) },
        imagesOnly = true
    )
    BackHandler { viewModel.onPhotoAction(PospDocsAction.OnBackClick) }
    PospDocsEvents(viewModel, onEvent)
    PospSelfPhotoScreen(
        state = state,
        onAction = { action ->
            if (action is PospDocsAction.OnPickFileClick) {
                if (!state.isLoading) picker.open()
            } else {
                viewModel.onPhotoAction(action)
            }
        }
    )
}

@Composable
fun PospEducationRoute(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val state by viewModel.education.collectAsStateWithLifecycle()
    val picker = rememberPospDocumentPickerWithPermission(
        onDocumentSelected = { viewModel.onEducationFilePicked(it.toString()) }
    )
    BackHandler { viewModel.onEducationAction(PospDocsAction.OnBackClick) }
    PospDocsEvents(viewModel, onEvent)
    PospEducationScreen(
        state = state,
        onAction = { action ->
            if (action is PospDocsAction.OnPickFileClick) {
                if (!state.isLoading) picker.open()
            } else {
                viewModel.onEducationAction(action)
            }
        }
    )
}

@Composable
fun PospPanRoute(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val state by viewModel.pan.collectAsStateWithLifecycle()
    val picker = rememberPospDocumentPickerWithPermission(
        onDocumentSelected = { viewModel.onPanFilePicked(it.toString()) }
    )
    BackHandler { viewModel.onPanAction(PospDocsAction.OnBackClick) }
    PospDocsEvents(viewModel, onEvent)
    PospPanScreen(
        state = state,
        onAction = { action ->
            if (action is PospDocsAction.OnPickFileClick) {
                if (!state.isLoading) picker.open()
            } else {
                viewModel.onPanAction(action)
            }
        }
    )
}

@Composable
fun PospBankRoute(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val state by viewModel.bank.collectAsStateWithLifecycle()
    val picker = rememberPospDocumentPickerWithPermission(
        onDocumentSelected = { viewModel.onChequePicked(it.toString()) }
    )
    BackHandler { viewModel.onBankAction(PospDocsAction.OnBackClick) }
    PospDocsEvents(viewModel, onEvent)
    PospBankScreen(
        state = state,
        onAction = { action ->
            if (action is PospDocsAction.OnPickFileClick) {
                if (!state.isLoading) picker.open()
            } else {
                viewModel.onBankAction(action)
            }
        }
    )
}

@Composable
fun PospAddressRoute(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val state by viewModel.address.collectAsStateWithLifecycle()
    // Which box the picker was opened for; saved, because Android may close the app behind the camera
    var pickingFor by rememberSaveable { mutableStateOf(PospField.PROOF_FRONT) }
    val picker = rememberPospDocumentPickerWithPermission(
        onDocumentSelected = { viewModel.onAddressFilePicked(pickingFor, it.toString()) }
    )
    BackHandler { viewModel.onAddressAction(PospDocsAction.OnBackClick) }
    PospDocsEvents(viewModel, onEvent)
    PospAddressScreen(
        state = state,
        onAction = { action ->
            if (action is PospDocsAction.OnPickFileClick) {
                if (!state.isLoading) {
                    pickingFor = action.field
                    picker.open()
                }
            } else {
                viewModel.onAddressAction(action)
            }
        }
    )
}

@Composable
fun PospNomineeRoute(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val state by viewModel.nominee.collectAsStateWithLifecycle()
    BackHandler { viewModel.onNomineeAction(PospDocsAction.OnBackClick) }
    PospDocsEvents(viewModel, onEvent)
    PospNomineeScreen(state = state, onAction = viewModel::onNomineeAction)
}

@Composable
fun PospOtherDetailsRoute(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val state by viewModel.other.collectAsStateWithLifecycle()
    val picker = rememberPospDocumentPickerWithPermission(
        onDocumentSelected = { viewModel.onGstFilePicked(it.toString()) }
    )
    BackHandler { viewModel.onOtherDetailsAction(PospDocsAction.OnBackClick) }
    PospDocsEvents(viewModel, onEvent)
    PospOtherDetailsScreen(
        state = state,
        onAction = { action ->
            if (action is PospDocsAction.OnPickFileClick) {
                if (!state.isLoading) picker.open()
            } else {
                viewModel.onOtherDetailsAction(action)
            }
        }
    )
}

@Composable
fun PospDocumentsUploadedRoute(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    BackHandler { viewModel.onUploadedAction(PospDocsAction.OnBackClick) }
    PospDocsEvents(viewModel, onEvent)
    PospDocumentsUploadedScreen(onAction = viewModel::onUploadedAction)
}

@Composable
private fun PospDocsEvents(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is PospDocsEvent.ShowMessage -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(event.text)
            }
            is PospDocsEvent.OpenUrl -> openDocument(context, event.url) {
                scope.launch { snackbar.showSnackbar(it) }
            }
            else -> onEvent(event)
        }
    }
}

/** Opens an uploaded document in whatever app can view it; tells the user if nothing can. */
private fun openDocument(context: android.content.Context, url: String, onError: (String) -> Unit) {
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, url.toUri()).apply {
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
        .onFailure { onError("No app can open this document.") }
}

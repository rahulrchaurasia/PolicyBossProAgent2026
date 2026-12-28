package com.policyboss.policybosspro.feature.pospDocs.ui

import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import android.Manifest
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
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
import com.policyboss.policybosspro.ui.components.snackBar.BrandedSnackbarVisuals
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
        imagesOnly = true,
        frontCamera = true,
        squareCrop = true,
    )
    BackHandler { viewModel.onPhotoAction(PospDocsAction.OnBackClick) }
    PospDocsEvents(viewModel, onEvent)
    PospSelfPhotoScreen(
        state = state,
        lockNotice = lockNotice(viewModel, PospDocStep.SELF_PHOTO),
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
        lockNotice = lockNotice(viewModel, PospDocStep.EDUCATION),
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
        lockNotice = lockNotice(viewModel, PospDocStep.PAN),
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
        lockNotice = lockNotice(viewModel, PospDocStep.BANK),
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
        lockNotice = lockNotice(viewModel, PospDocStep.ADDRESS),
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
    PospNomineeScreen(
        state = state,
        onAction = viewModel::onNomineeAction,
        lockNotice = lockNotice(viewModel, PospDocStep.NOMINEE)
    )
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
        lockNotice = lockNotice(viewModel, PospDocStep.OTHER_DETAILS),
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
    val state by viewModel.kyc.collectAsStateWithLifecycle()
    // Runs again on every return from the KYC page
    LaunchedEffect(viewModel) { viewModel.loadKyc() }
    val list by viewModel.list.collectAsStateWithLifecycle()
    PospDocumentsUploadedScreen(
        state = state,
        onAction = viewModel::onUploadedAction,
        canChangeDocuments = list.canChangeDocuments
    )
}

@Composable
fun PospFinalSubmitRoute(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val state by viewModel.finalSubmit.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.loadFinal() }
    BackHandler { viewModel.onFinalAction(PospDocsAction.OnBackClick) }
    PospDocsEvents(viewModel, onEvent)
    PospFinalSubmitScreen(state = state, onAction = viewModel::onFinalAction)
}

/** Why [step] can only be viewed, or null while it can change. */
@Composable
private fun lockNotice(viewModel: PospDocsViewModel, step: PospDocStep): PospNotice? {
    val list by viewModel.list.collectAsStateWithLifecycle()
    return list.lockNotice(step)
}

@Composable
private fun PospDocsEvents(viewModel: PospDocsViewModel, onEvent: (PospDocsEvent) -> Unit) {
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { text ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(text)
        }
    }
    val download = rememberPospDownloader(snackbar, scope)
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is PospDocsEvent.ShowMessage -> showMessage(event.text)
            is PospDocsEvent.DownloadUrl -> download(event.url, event.fileName)
            else -> onEvent(event)
        }
    }
}

/**
 * Saves a document to the public Downloads folder with [DownloadManager], then offers to open it.
 * On Android 10+ this needs no permission; below that it asks for WRITE_EXTERNAL_STORAGE first
 * (declared maxSdkVersion=28), so older devices can save too. Returns a `(url, fileName) -> Unit`.
 */
@Composable
internal fun rememberPospDownloader(
    snackbar: SnackbarHostState,
    scope: CoroutineScope,
): (String, String) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<Pair<String, String>?>(null) }
    val start: (String, String) -> Unit = { url, fileName ->
        scope.launch { downloadAndOfferToOpen(context, snackbar, url, fileName) }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val job = pending
        pending = null
        when {
            job == null -> Unit
            granted -> start(job.first, job.second)
            else -> scope.launch { snackbar.showSnackbar("Allow storage access to save the file.") }
        }
    }
    return remember(context) {
        { url, fileName ->
            val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
                PackageManager.PERMISSION_GRANTED
            if (needsPermission) {
                pending = url to fileName
                permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                start(url, fileName)
            }
        }
    }
}

/** Enqueues the save, waits for it to finish, then shows a snackbar whose action opens the file. */
private suspend fun downloadAndOfferToOpen(
    context: Context,
    snackbar: SnackbarHostState,
    url: String,
    fileName: String,
) {
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val id = runCatching {
        manager.enqueue(
            DownloadManager.Request(url.toUri())
                .setTitle(fileName)
                .setMimeType(mimeTypeFor(fileName))
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName),
        )
    }.getOrNull()
    if (id == null) {
        snackbar.showSnackbar("Couldn't start the download.")
        return
    }
    snackbar.currentSnackbarData?.dismiss()
    // Wait for the system to finish writing the file (cap the wait at ~60s so we never hang).
    var status = manager.downloadStatus(id)
    var tries = 0
    while (status != DownloadManager.STATUS_SUCCESSFUL && status != DownloadManager.STATUS_FAILED && tries < 80) {
        delay(750)
        status = manager.downloadStatus(id)
        tries++
    }
    when (status) {
        DownloadManager.STATUS_SUCCESSFUL -> {
            val result = snackbar.showSnackbar(BrandedSnackbarVisuals("Saved to Downloads", actionLabel = "Open"))
            if (result == SnackbarResult.ActionPerformed) openDownloadedFile(context, manager, id, fileName)
        }
        DownloadManager.STATUS_FAILED -> snackbar.showSnackbar("Download failed.")
        else -> snackbar.showSnackbar("Saving to Downloads…")
    }
}

private fun DownloadManager.downloadStatus(id: Long): Int =
    query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
        else DownloadManager.STATUS_FAILED
    } ?: DownloadManager.STATUS_FAILED

private fun openDownloadedFile(context: Context, manager: DownloadManager, id: Long, fileName: String) {
    val uri = manager.getUriForDownloadedFile(id) ?: return
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeTypeFor(fileName))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun mimeTypeFor(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
    "pdf" -> "application/pdf"
    "png" -> "image/png"
    else -> "image/jpeg"
}

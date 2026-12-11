package com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.ComparePdfPospInfo
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesMapper
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesUiEvent
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesUiState
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.pdf.CompareQuotePdfGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class CompareQuotesViewModel @Inject constructor(
    private val appDataManager: AppDataManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CompareQuotesUiState())
    val uiState: StateFlow<CompareQuotesUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<CompareQuotesUiEvent>(extraBufferCapacity = 4)
    val uiEvent: SharedFlow<CompareQuotesUiEvent> = _uiEvent.asSharedFlow()

    private var cachedPospInfo = ComparePdfPospInfo()

    init {
        viewModelScope.launch {
            val pospInfo = runCatching {
                ComparePdfPospInfo(
                    name = appDataManager.getUserName().trim(),
                    email = appDataManager.getUserEmail().trim(),
                    mobile = appDataManager.getUserMobile().trim()
                )
            }.getOrDefault(ComparePdfPospInfo())
            cachedPospInfo = pospInfo
            _uiState.update { it.copy(pospInfo = pospInfo) }
        }
    }

    fun bindComparison(selectedQuotes: List<MotorQuote>, sourceUiState: NewCarUiState) {
        val mapped = CompareQuotesMapper.map(
            selectedQuotes = selectedQuotes,
            uiState = sourceUiState,
            pospInfo = cachedPospInfo
        )
        _uiState.update { current ->
            mapped.copy(
                expandedSectionIds = current.expandedSectionIds,
                isPdfGenerating = current.isPdfGenerating,
                pdfErrorMessage = null
            )
        }
    }

    fun toggleSection(sectionId: String) {
        _uiState.update { current ->
            val updated = current.expandedSectionIds.toMutableSet()
            if (!updated.add(sectionId)) {
                updated.remove(sectionId)
            }
            current.copy(expandedSectionIds = updated)
        }
    }

    fun onPremiumBuyNowClick(quote: MotorQuote) {
        _uiEvent.tryEmit(CompareQuotesUiEvent.OpenBuyNow(quote))
    }

    fun downloadPdf(context: Context) {
        if (_uiState.value.isPdfGenerating) return
        val appContext = context.applicationContext
        val snapshotState = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isPdfGenerating = true, pdfErrorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    CompareQuotePdfGenerator.generateAndSaveToDownloads(appContext, snapshotState)
                }
            }
            _uiState.update { it.copy(isPdfGenerating = false) }
            result.onSuccess { generated ->
                _uiEvent.tryEmit(
                    CompareQuotesUiEvent.PdfDownloaded(
                        uriString = generated.uri.toString(),
                        fileName = generated.fileName
                    )
                )
            }.onFailure { err ->
                val message = err.message ?: "Unable to save comparison PDF."
                _uiState.update { it.copy(pdfErrorMessage = message) }
                _uiEvent.tryEmit(CompareQuotesUiEvent.ShowMessage(message))
            }
        }
    }

    fun sharePdf(context: Context) {
        if (_uiState.value.isPdfGenerating) return
        val appContext = context.applicationContext
        val snapshotState = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isPdfGenerating = true, pdfErrorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    CompareQuotePdfGenerator.generateToCache(appContext, snapshotState)
                }
            }
            _uiState.update { it.copy(isPdfGenerating = false) }
            result.onSuccess { generated ->
                _uiEvent.tryEmit(
                    CompareQuotesUiEvent.SharePdfReady(uriString = generated.uri.toString())
                )
            }.onFailure { err ->
                val message = err.message ?: "Unable to generate comparison PDF for sharing."
                _uiState.update { it.copy(pdfErrorMessage = message) }
                _uiEvent.tryEmit(CompareQuotesUiEvent.ShowMessage(message))
            }
        }
    }
}

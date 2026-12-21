package com.policyboss.policybosspro.feature.register.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.repository.register.RegisterRepository
import com.policyboss.policybosspro.feature.register.data.model.CheckPospDataRequest
import com.policyboss.policybosspro.feature.register.data.model.RegistrationRequest
import com.policyboss.policybosspro.feature.register.model.RegisterEvent
import com.policyboss.policybosspro.feature.register.model.RegisterUiState
import com.policyboss.policybosspro.feature.register.util.NameSplitter
import com.policyboss.policybosspro.feature.register.util.RegisterValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val registerRepository: RegisterRepository,
    private val appDataManager: AppDataManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState = _uiState.asStateFlow()

    private val _event = MutableSharedFlow<RegisterEvent>()
    val event = _event.asSharedFlow()

    fun onFullNameChange(name: String) {
        _uiState.update { current ->
            val updatedErrors = current.fieldErrors - "fullName"
            current.copy(
                fullName = name,
                fieldErrors = updatedErrors,
                generalError = null
            )
        }
    }

    fun onMobileChange(mobile: String) {
        val filtered = mobile.filter { it.isDigit() }.take(10)
        _uiState.update { current ->
            val updatedErrors = current.fieldErrors - "mobile"
            current.copy(
                mobile = filtered,
                fieldErrors = updatedErrors,
                generalError = null
            )
        }
    }

    fun onEmailChange(email: String) {
        _uiState.update { current ->
            val updatedErrors = current.fieldErrors - "email"
            current.copy(
                email = email.trim(),
                fieldErrors = updatedErrors,
                generalError = null
            )
        }
    }

    fun onDobChange(dob: String) {
        _uiState.update { current ->
            val updatedErrors = current.fieldErrors - "dob"
            current.copy(
                dob = dob,
                isDatePickerVisible = false,
                fieldErrors = updatedErrors,
                generalError = null
            )
        }
    }

    fun onToggleDatePicker(show: Boolean) {
        _uiState.update { it.copy(isDatePickerVisible = show) }
    }

    fun onPincodeChange(pincode: String) {
        val filtered = pincode.filter { it.isDigit() }.take(6)
        _uiState.update { current ->
            val updatedErrors = current.fieldErrors - "pincode"
            current.copy(
                pincode = filtered,
                fieldErrors = updatedErrors,
                generalError = null
            )
        }
    }

    fun onCityChange(city: String) {
        _uiState.update { current ->
            val updatedErrors = current.fieldErrors - "city"
            current.copy(
                city = city,
                fieldErrors = updatedErrors,
                generalError = null
            )
        }
    }

    fun onPanChange(pan: String) {
        val normalized = pan.uppercase().take(10)
        _uiState.update { current ->
            val updatedErrors = current.fieldErrors - "pan"
            current.copy(
                pan = normalized,
                fieldErrors = updatedErrors,
                generalError = null
            )
        }
    }

    fun onGenderChange(gender: String) {
        _uiState.update { current ->
            val updatedErrors = current.fieldErrors - "gender"
            current.copy(
                gender = gender,
                fieldErrors = updatedErrors,
                generalError = null
            )
        }
    }

    fun onSubscriptionChange(subscription: String) {
        _uiState.update { current ->
            val updatedErrors = current.fieldErrors - "subscriptionType" - "subscription"
            current.copy(
                subscriptionType = subscription,
                fieldErrors = updatedErrors,
                generalError = null
            )
        }
    }

    fun onExistingAgentChange(isExisting: Boolean) {
        _uiState.update { current ->
            val updatedErrors = current.fieldErrors - "existingAgent"
            current.copy(
                isExistingAgent = isExisting,
                fieldErrors = updatedErrors,
                generalError = null
            )
        }
    }

    fun onDismissSuccessDialog() {
        _uiState.update { it.copy(isSuccessDialogVisible = false) }
        viewModelScope.launch {
            _event.emit(RegisterEvent.NavigateToLogin)
        }
    }

    /**
     * Sequential form validation adhering to the exact required order:
     * 1. Full Name
     * 2. Mobile
     * 3. Email
     * 4. DOB
     * 5. Pincode
     * 6. City (Mandatory)
     * 7. PAN
     * 8. Gender
     * 9. Subscription Type
     * 10. Existing Insurance Agent/POSP selection (Yes/No)
     *
     * Halts immediately on the first invalid field so that errors appear sequentially.
     */
    fun validateRegistration(): Boolean {
        val state = _uiState.value

        val error = RegisterValidator.validateSequential(
            fullName = state.fullName,
            mobile = state.mobile,
            email = state.email,
            dob = state.dob,
            pincode = state.pincode,
            city = state.city,
            pan = state.pan,
            gender = state.gender,
            subscriptionType = state.subscriptionType,
            isExistingAgent = state.isExistingAgent
        )

        return if (error != null) {
            _uiState.update {
                it.copy(
                    fieldErrors = mapOf(error.first to error.second),
                    generalError = null,
                    validationErrorTrigger = System.currentTimeMillis()
                )
            }
            viewModelScope.launch {
                _event.emit(RegisterEvent.FocusField(error.first))
            }
            false
        } else {
            _uiState.update {
                it.copy(
                    fieldErrors = emptyMap(),
                    generalError = null
                )
            }
            true
        }
    }

    fun onSubmitClick() {
        if (_uiState.value.isLoading || _uiState.value.isSuccess) return

        if (!validateRegistration()) {
            return
        }

        executeRegistrationFlow(_uiState.value)
    }

    private fun executeRegistrationFlow(state: RegisterUiState) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    loadingMessage = "Checking data availability...",
                    generalError = null,
                    fieldErrors = emptyMap()
                )
            }

            // Step 1: Check POSP Data Availability (Email, Mobile, PAN)
            val availabilityRequest = CheckPospDataRequest(
                email = state.email.trim(),
                mobile = state.mobile.trim(),
                pan = state.pan.trim().uppercase()
            )

            val availabilityResult = registerRepository.checkDataAvailability(availabilityRequest)

            availabilityResult.onSuccess {
                // Step 2: Prepare Registration Submission
                _uiState.update { it.copy(loadingMessage = "Submitting registration...") }

                val (firstName, middleName, lastName) = splitNameForApi(state.fullName)
                val apiDob = formatDobForApi(state.dob)
                val salesUid = appDataManager.getUserSsId().ifBlank { "" }

                val registrationRequest = RegistrationRequest(
                    FirstName = firstName,
                    Middle_Name = middleName,
                    LastName = lastName,
                    Mobile_1 = state.mobile.trim(),
                    EmailId = state.email.trim(),
                    DOB = apiDob,
                    PinCode = state.pincode.trim(),
                    City = state.city.trim(),
                    Posp_PAN = state.pan.trim().uppercase(),
                    Gender = state.gender,
                    // Source/AppSource/Subsciption_Amount/posp_amount/ERP_Series/Is_Test_User
                    // use the TPOS defaults on RegistrationRequest (matching the website).
                    Subscription_Type = state.subscriptionType.ifBlank { "All-In-One(₹999)" },
                    Is_Associated = if (state.isExistingAgent == true) "Yes" else "No",
                    field_sales_uid = salesUid
                )

                // Step 3: Submit Registration
                val submitResult = registerRepository.submitRegistration(registrationRequest)

                submitResult.onSuccess { response ->
                    val fbaId = response.MasterData?.fbaId ?: ""
                    val message = response.displayMessage

                    // Not logged in yet: the response has only the FBA id, while the app's API
                    // calls need the ss_id that OTP login returns. The user logs in next.
                    // Remember the number so Home shows the "Complete POSP set up" card once it logs in.
                    // TODO(before release): the server decides this instead (see PospSetupVisibility).
                    appDataManager.savePendingPospSetupMobile(state.mobile.trim())

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadingMessage = null,
                            registeredFbaId = fbaId,
                            successMessage = message,
                            isSuccess = true,
                            isSuccessDialogVisible = false
                        )
                    }

                    _event.emit(RegisterEvent.RegistrationSuccess(fbaId = fbaId, message = message))
                }.onFailure { submitError ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadingMessage = null,
                            generalError = submitError.message ?: "Registration submission failed. Please try again."
                        )
                    }
                }

            }.onFailure { availabilityError ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadingMessage = null,
                        generalError = availabilityError.message ?: "The entered details already exist in PolicyBoss."
                    )
                }
            }
        }
    }

    private fun formatDobForApi(dob: String): String {
        return try {
            if (dob.contains("/")) {
                val inputFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                // Website's insert-fba-registration expects dd-MMM-yyyy, e.g. 01-Jan-1990.
                // Locale.ENGLISH keeps the month abbreviation as Jan/Feb/… (not localized).
                val outputFormat = SimpleDateFormat("dd-MMM-yyyy", Locale.ENGLISH)
                val date = inputFormat.parse(dob)
                if (date != null) outputFormat.format(date) else dob
            } else {
                dob
            }
        } catch (e: Exception) {
            dob
        }
    }

    /**
     * Splits a full name into FirstName / Middle_Name / LastName, UPPERCASED, matching the
     * website's submit_user_details(): first = first word, last = last word, middle = everything
     * between. Single-word name → first only.
     */
    private fun splitNameForApi(fullName: String): Triple<String, String, String> {
        val parts = fullName.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> Triple("", "", "")
            parts.size == 1 -> Triple(parts[0].uppercase(), "", "")
            else -> {
                val first = parts.first().uppercase()
                val last = parts.last().uppercase()
                val middle = parts.subList(1, parts.size - 1).joinToString(" ").uppercase()
                Triple(first, middle, last)
            }
        }
    }
}


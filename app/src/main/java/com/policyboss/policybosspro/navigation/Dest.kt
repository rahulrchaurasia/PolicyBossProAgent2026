package com.policyboss.policybosspro.navigation



import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeEntryMode
import com.policyboss.policybosspro.feature.cvInsurance.model.CvEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.login.model.verifyAccount.VerifyOtpSource


import kotlinx.serialization.Serializable

@Serializable
sealed class Dest {

    // =====================================
    // ROOT
    // =====================================


    // =====================================
    // GRAPHS : 3 Is Main Node
    // =====================================


    @Serializable
    data object CustomSplash : Dest()

    @Serializable data object AuthGraph : Dest()
    @Serializable data object MainGraph : Dest()

  //  Bottom Graphs

    //region  Graphs
    @Serializable
    data object HomeGraph : Dest()

    @Serializable
    data object ClaimGraph : Dest()
    
    @Serializable
    data object VaultGraph : Dest()

    @Serializable
    data object SalesGraph : Dest()

    @Serializable
    data object DashboardGraph : Dest()

    @Serializable
    data object PrivilegeGraph : Dest()

    @Serializable
    data object PospDocsGraph : Dest()

    //endregion

    // =====================================
    // AUTH DESTINATIONS
    // =====================================

     // region AUTH DESTINATIONS
    @Serializable
    data object Welcome : Dest()

    @Serializable
    data object Login : Dest()

    @Serializable
    data object Register : Dest()

    @Serializable
    data class VerifyAccount(
        val fullName: String,
        val mobileNumber: String,
        val source: VerifyOtpSource,
        val loginInput: String = "",
        val ssId: String = ""
    ) : Dest()

    //endregion


    // =====================================
    // MAIN APP DESTINATIONS
    // =====================================

    // region MAIN APP DESTINATIONS
    @Serializable
    data object MainScreen : Dest()

    // --- Standalone Screens (Accessible from Home, but not bottom tabs) ---

    @Serializable
    data object Profile : Dest()

    @Serializable
    data object EditPersonalInfo : Dest()

    @Serializable
    data object Menu : Dest()

    //endregion

    // --- Bottom Navigation Destinations Tabs ---
    // region Bottom Navigation
    @Serializable
    data object Home : Dest()

    @Serializable
    data object Leads : Dest()

    @Serializable
    data class LeadDetails(val leadId: String) : Dest()
    @Serializable
    data object Dashboard : Dest()

    @Serializable
    data object Sales : Dest()
    @Serializable
    data class PolicyDetails(val policyId: String) : Dest()
    @Serializable
    data object SalesFilter : Dest()
    @Serializable
    data object Grow : Dest()
    //endregion

    @Serializable
    data object WelcomeSyncContact : Dest()

    @Serializable
    data object SyncContact : Dest() // Formerly EmailPan

    @Serializable
    data object SyncContactProcess : Dest()

    /** Sync Contact dashboard WebView shown after sync, before Home. */
    @Serializable
    data object SyncContactDashboard : Dest()
    //endregion


    // --- POSP documents ---
    @Serializable
    data object PospDocList : Dest()

    @Serializable
    data object PospEmail : Dest()

    @Serializable
    data object PospSelfPhoto : Dest()

    @Serializable
    data object PospEducation : Dest()

    @Serializable
    data object PospPan : Dest()

    @Serializable
    data object PospBank : Dest()

    @Serializable
    data object PospAddress : Dest()

    @Serializable
    data object PospNominee : Dest()

    @Serializable
    data object PospOtherDetails : Dest()

    @Serializable
    data object PospDocsUploaded : Dest()

    @Serializable
    data class PospKyc(val url: String) : Dest()

    @Serializable
    data object PospFinalSubmit : Dest()

    @Serializable
    data object PospExam : Dest()

    @Serializable
    data object PospTraining : Dest()

    @Serializable
    data object PospPayment : Dest()

    /** The "View Benefits" video, opened from the small card on Home. */
    @Serializable
    data class PospBenefitsVideo(val videoId: String) : Dest()

    @Serializable
    object CashlessGarage : Dest()


    @Serializable
    data class CommonWebView(
        val url: String,
        val title: String
    ) : Dest()

    @Serializable
    data class NewCarInsurance(
        val entryMode: CarEntryMode = CarEntryMode.WITHOUT_CAR_NUMBER,
        val carNumber: String? = null
    ) : Dest()

    @Serializable
    data object EditCarDetails : Dest()

    @Serializable
    data object CarQuoteLoading : Dest()

    @Serializable
    data object MotorQuoteResults : Dest()

    @Serializable
    data object MotorQuoteFilter : Dest()

    @Serializable
    data object MotorPolicyDetail : Dest()

    @Serializable
    data object CompareQuotes : Dest()

    // --- Bike Insurance Destinations ---
    @Serializable
    data class NewBikeInsurance(
        val entryMode: BikeEntryMode = BikeEntryMode.WITHOUT_BIKE_NUMBER,
        val bikeNumber: String? = null
    ) : Dest()

    @Serializable
    data object EditBikeDetails : Dest()

    @Serializable
    data object BikeQuoteLoading : Dest()

    @Serializable
    data object BikeQuoteResults : Dest()

    @Serializable
    data object BikeQuoteFilter : Dest()

    @Serializable
    data object BikePolicyDetail : Dest()

    @Serializable
    data object BikeCompareQuotes : Dest()

    // --- Commercial Vehicle (CV) Insurance Destinations ---
    @Serializable
    data class NewCvInsurance(
        val entryMode: CvEntryMode = CvEntryMode.WITHOUT_CV_NUMBER,
        val cvNumber: String? = null
    ) : Dest()

    @Serializable
    data object EditCvDetails : Dest()

    @Serializable
    data object CvQuoteLoading : Dest()

    @Serializable
    data object CvQuoteResults : Dest()

    @Serializable
    data object CvQuoteFilter : Dest()

    @Serializable
    data object CvPolicyDetail : Dest()

    @Serializable
    data object CvCompareQuotes : Dest()

    //endregion

    }


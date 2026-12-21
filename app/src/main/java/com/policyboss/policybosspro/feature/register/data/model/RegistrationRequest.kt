package com.policyboss.policybosspro.feature.register.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RegistrationRequest(
    @SerialName("FirstName") val FirstName: String,
    @SerialName("Middle_Name") val Middle_Name: String = "",
    @SerialName("LastName") val LastName: String,
    @SerialName("Mobile_1") val Mobile_1: String,
    @SerialName("EmailId") val EmailId: String,
    // Format the website expects: dd-MMM-yyyy (e.g. 01-Jan-1990).
    @SerialName("DOB") val DOB: String,
    @SerialName("PinCode") val PinCode: String,
    @SerialName("City") val City: String = "",
    @SerialName("Posp_PAN") val Posp_PAN: String,
    @SerialName("Gender") val Gender: String,
    // Source is the POS type (website sends "TPOS"), NOT the subscription plan.
    @SerialName("Source") val Source: String = "TPOS",
    @SerialName("AppSource") val AppSource: Int = 38,
    @SerialName("Subscription_Type") val Subscription_Type: String = "All-In-One(₹999)",
    // Server's key really is misspelled "Subsciption_Amount" — keep it exactly.
    @SerialName("Subsciption_Amount") val Subsciption_Amount: String = "999",
    @SerialName("posp_amount") val posp_amount: String = "999",
    @SerialName("ERP_Series") val ERP_Series: Int = 6,
    @SerialName("Is_Test_User") val Is_Test_User: String = "No",
    // Existing insurance Agent/POSP? "Yes"/"No" (stored server-side as Already_Posp).
    @SerialName("Is_Associated") val Is_Associated: String = "No",
    @SerialName("field_sales_uid") val field_sales_uid: String = ""
)


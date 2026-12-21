package com.policyboss.policybosspro.feature.pospDocs.model

/** [code] is what the API expects in `Education`. */
enum class PospQualification(val code: Int, val label: String) {
    TENTH(2, "10th"),
    TWELFTH(3, "12th"),
    GRADUATE(4, "Graduate"),
}

/**
 * [code] goes with the file (`Address_Proof_Type`); [apiName] goes with the profile details
 * (`address_proof_type`) and must stay exactly as on the website.
 */
enum class PospAddressProof(val code: Int, val label: String, val apiName: String, val note: String? = null) {
    PASSPORT(1, "Passport", "Copy Of Passport(page where name and passport no appears & address page)", "Include the page with your name and the address page"),
    PUBLIC_AUTHORITY_LETTER(2, "Letter from a public authority", "Letter from a recognized public authority or public servent verifying the address of POSP", "It must confirm your address"),
    DRIVING_LICENCE(3, "Driving licence", "Driving License(with Address)", "It must show your address"),
    UTILITY_BILL(4, "Utility bill", "Utility Bills(Electricity,Water,Gas,Telephone - Must be not older than 2 months)", "Not older than 2 months"),
    BANK_STATEMENT(5, "Bank statement or passbook", "Bank Account Statement or Passbook - Must not be older than 3 months", "Not older than 3 months"),
    VOTER_ID(6, "Voter ID card", "Voter ID Card", "Upload the front and the back"),
    RENT_AGREEMENT(7, "Registered rent or lease agreement", "Copy of Registered - Rent Agreement/Lease Agreement/Leave & License Agreement"),
    PROPERTY_TAX(8, "Municipal or property tax receipt", "Municipal Tax/Property Tax Receipt");

    val needsBackSide: Boolean get() = this == VOTER_ID
}

/** [label] is also the API value of `Nominee_Relationship`. */
enum class PospNomineeRelation(val label: String) {
    SELF("Self"), MOTHER("Mother"), FATHER("Father"), SPOUSE("Spouse"), SON("Son"), DAUGHTER("Daughter");

    val isParent: Boolean get() = this == MOTHER || this == FATHER
    val isChild: Boolean get() = this == SON || this == DAUGHTER
}

/** [label] is also the API value of `Marital_Status`. */
enum class PospMaritalStatus(val label: String) {
    SINGLE("Single"), MARRIED("Married"), DIVORCED("Divorced"), WIDOW("Widow"),
}

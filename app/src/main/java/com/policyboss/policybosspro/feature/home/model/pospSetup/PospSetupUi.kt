package com.policyboss.policybosspro.feature.home.model.pospSetup

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.BuildConfig
import com.policyboss.policybosspro.core.repository.posp.PospJourney
import com.policyboss.policybosspro.core.repository.posp.PospStatus
import java.net.URLEncoder

/**
 * What the Home "Complete POSP set up" card shows, built from the user's [PospStatus].
 * A null value means "unknown": the card hides that part.
 */
@Immutable
data class PospSetupUi(
    /** 0..100, or null when unknown (the ring shows no number). */
    val progressPercent: Int? = null,
    val steps: List<PospSetupStep> = emptyList(),
    /** Boss Coins held for the user; null hides the amount. */
    val bossCoins: Int? = null,
) {
    companion object {
        /** Card content for [status]; null when the journey is completed (usual Home, no card). */
        fun from(status: PospStatus): PospSetupUi? {
            if (status.journey == PospJourney.COMPLETED) return null
            return PospSetupUi(
                progressPercent = status.progressPercent,
                // The three modules run in parallel; the card lists them Training, Documentation, Pay.
                steps = listOf(
                    PospSetupStep(PospSetupStepType.TRAINING_EXAM, status.training.status, status.training.note, status.training.opensExam),
                    PospSetupStep(PospSetupStepType.DOCS_KYC, status.docsKyc.status, status.docsKyc.note),
                    PospSetupStep(PospSetupStepType.PAYMENT, status.payment.status, status.payment.note),
                ),
                bossCoins = status.bossCoins,
            )
        }
    }
}

@Immutable
data class PospSetupStep(
    val type: PospSetupStepType,
    val status: PospSetupStepStatus = PospSetupStepStatus.NOT_STARTED,
    /** Overrides the chip text, e.g. "12h 5m of 30h done" from the server. */
    val note: String? = null,
    /** Opens the app's exam instead of the training page. */
    val opensExam: Boolean = false,
)

enum class PospSetupStepType(val title: String) {
    DOCS_KYC("Documentation & KYC"),
    TRAINING_EXAM("Training & Exam"),
    PAYMENT("Pay ${PospSetupConfig.ONBOARDING_FEE_LABEL}"),
}

enum class PospSetupStepStatus(val label: String) {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    LOCKED("Locked"),
    DONE("Completed"),
}

/** Fixed values for the setup card, kept in one place. */
object PospSetupConfig {
    /** The one onboarding plan the Register screen offers ("All-In-One(₹999)"). */
    const val ONBOARDING_FEE_LABEL = "₹999"

    const val TRAINING_URL = "https://www.policyboss.com/posp-training-dashboard"
    const val TRAINING_TITLE = "POSP Training"
    const val DOCS_KYC_URL = "https://www.policyboss.com/posp-form"
    const val DOCS_KYC_TITLE = "Documents & KYC"

    /**
     * Debug builds open the app's own document and training screens; release builds keep the website form.
     * TODO(before release): switch on for release once the flow is checked with a test user on the real server.
     */
    val USE_NATIVE_DOCS: Boolean = BuildConfig.DEBUG

    /** Not known yet: Pay stays disabled while this is null. */
    val PAYMENT_URL: String? = null

    /**
     * The YouTube video "View Benefits" plays, as a normal YouTube link. It must allow embedding.
     * Not known yet: while this is null, "View Benefits" opens [BENEFITS_URL].
     */
    val BENEFITS_VIDEO_URL: String? = null

    /** The website's public POSP page, opened while there is no video. */
    val BENEFITS_URL: String? = "https://www.policyboss.com/posp"
    const val BENEFITS_TITLE = "POSP Benefits"
}

/** Where each part of the card leads; null = not known yet, so it stays disabled. */
object PospSetupLinks {
    fun urlFor(step: PospSetupStepType): String? = when (step) {
        PospSetupStepType.TRAINING_EXAM -> PospSetupConfig.TRAINING_URL
        PospSetupStepType.DOCS_KYC -> PospSetupConfig.DOCS_KYC_URL
        PospSetupStepType.PAYMENT -> PospSetupConfig.PAYMENT_URL
    }

    /**
     * The documents form with the user's login details: the website logs a phone in from
     * `app_version` + `ssid`. Without a valid [ssId] it is the plain link (website login page).
     */
    fun docsKycUrl(appVersion: String, ssId: String): String {
        val id = ssId.trim()
        if (id.isEmpty() || id == "0") return PospSetupConfig.DOCS_KYC_URL
        return "${PospSetupConfig.DOCS_KYC_URL}?app_version=${encode(appVersion)}&ssid=${encode(id)}"
    }

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    fun titleFor(step: PospSetupStepType): String = when (step) {
        PospSetupStepType.TRAINING_EXAM -> PospSetupConfig.TRAINING_TITLE
        PospSetupStepType.DOCS_KYC -> PospSetupConfig.DOCS_KYC_TITLE
        PospSetupStepType.PAYMENT -> step.title
    }

    fun benefitsUrl(): String? = PospSetupConfig.BENEFITS_URL

    /** The video's id from any usual YouTube link (watch, youtu.be, shorts, embed, live), or null. */
    fun benefitsVideoId(link: String? = PospSetupConfig.BENEFITS_VIDEO_URL): String? =
        link?.let { YOUTUBE_ID.find(it.trim())?.groupValues?.get(1) }

    private val YOUTUBE_ID =
        Regex("""^https://(?:(?:www\.|m\.)?youtube\.com/(?:watch\?(?:[^#]*&)?v=|shorts/|embed/|live/)|youtu\.be/)([\w-]{11})(?![\w-])""")
}

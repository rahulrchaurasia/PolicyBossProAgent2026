package com.policyboss.policybosspro.ui.components.coachmark

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/** Ordered targets highlighted in the post-login Home spotlight tour. */
enum class HomeTourTarget {
    QUOTE_TAB_CAR,
    QUOTE_TAB_TW,
    QUOTE_TAB_CV,
    BOTTOM_TAB_HOME,
    BOTTOM_TAB_LEADS,
    BOTTOM_TAB_DASHBOARD,
    BOTTOM_TAB_SALES,
    BOTTOM_TAB_GROW
}

/** Visual spotlight cutout style matched to the underlying UI element. */
enum class SpotlightShapeStyle {
    QUOTE_PILL,
    BOTTOM_TAB
}

/** Content and placement metadata for a single step in the Home spotlight tour. */
data class HomeTourStep(
    val target: HomeTourTarget,
    val title: String,
    val description: String,
    val style: SpotlightShapeStyle
)

/** Ordered 8-step walkthrough covering Get Quotes tabs (Car, TW, CV) and Bottom Navigation tabs. */
object HomeTourSteps {
    val all: List<HomeTourStep> = listOf(
        HomeTourStep(
            target = HomeTourTarget.QUOTE_TAB_CAR,
            title = "Car Insurance Quotes",
            description = "Enter a car registration number or proceed without RC to compare top insurer plans.",
            style = SpotlightShapeStyle.QUOTE_PILL
        ),
        HomeTourStep(
            target = HomeTourTarget.QUOTE_TAB_TW,
            title = "Two-Wheeler Quotes",
            description = "Switch here to fetch bike and scooter quotes with instant IDV and add-ons.",
            style = SpotlightShapeStyle.QUOTE_PILL
        ),
        HomeTourStep(
            target = HomeTourTarget.QUOTE_TAB_CV,
            title = "Commercial Vehicle",
            description = "Generate motor quotes for goods carriers, passenger vehicles, and commercial fleets.",
            style = SpotlightShapeStyle.QUOTE_PILL
        ),
        HomeTourStep(
            target = HomeTourTarget.BOTTOM_TAB_HOME,
            title = "Home Overview",
            description = "Your workspace hub for monthly earnings, quick motor quotes, and pending leads.",
            style = SpotlightShapeStyle.BOTTOM_TAB
        ),
        HomeTourStep(
            target = HomeTourTarget.BOTTOM_TAB_LEADS,
            title = "Manage Leads",
            description = "View, follow up, and share saved customer quotes and upcoming renewal reminders.",
            style = SpotlightShapeStyle.BOTTOM_TAB
        ),
        HomeTourStep(
            target = HomeTourTarget.BOTTOM_TAB_DASHBOARD,
            title = "Performance Dashboard",
            description = "Track conversion metrics, business trends, and active monthly targets in real time.",
            style = SpotlightShapeStyle.BOTTOM_TAB
        ),
        HomeTourStep(
            target = HomeTourTarget.BOTTOM_TAB_SALES,
            title = "Sales & Policies",
            description = "Access all issued policies, payout summaries, and customer documents anytime.",
            style = SpotlightShapeStyle.BOTTOM_TAB
        ),
        HomeTourStep(
            target = HomeTourTarget.BOTTOM_TAB_GROW,
            title = "Grow Your Business",
            description = "Explore sharing banners, training guides, and tools to reach more customers.",
            style = SpotlightShapeStyle.BOTTOM_TAB
        )
    )
}

/**
 * Shared registry holding root-window bounding boxes for Home tour targets across
 * [HomeScreen] and [CustomBottomNavigationBar].
 */
@Stable
class HomeTourRegistry {
    val targets = mutableStateMapOf<HomeTourTarget, Rect>()
    var isHomeContentVisible by mutableStateOf(false)
        private set

    fun reportTarget(target: HomeTourTarget, bounds: Rect) {
        if (!bounds.isEmpty) {
            targets[target] = bounds
        }
    }

    fun updateHomeContentVisibility(visible: Boolean) {
        isHomeContentVisible = visible
    }
}

val LocalHomeTourRegistry = compositionLocalOf<HomeTourRegistry?> { null }

/** Reports this composable's root bounds into [LocalHomeTourRegistry] when [target] is non-null. */
fun Modifier.homeTourTarget(target: HomeTourTarget?): Modifier {
    if (target == null) return this
    return composed {
        val registry = LocalHomeTourRegistry.current ?: return@composed this
        onGloballyPositioned { coordinates ->
            if (coordinates.isAttached) {
                registry.reportTarget(target, coordinates.boundsInRoot())
            }
        }
    }
}

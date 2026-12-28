package com.policyboss.policybosspro.feature.pospBenefits.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.policyboss.policybosspro.anim.NavigationAnimations
import com.policyboss.policybosspro.feature.pospBenefits.ui.PospBenefitsVideoRoute
import com.policyboss.policybosspro.navigation.AppNavigator
import com.policyboss.policybosspro.navigation.Dest

/** Slides up from the bottom over Home, and back down on close. */
fun NavGraphBuilder.pospBenefitsVideoScreen(appNavigator: AppNavigator) {
    composable<Dest.PospBenefitsVideo>(
        enterTransition = { NavigationAnimations.slideInBottom },
        exitTransition = { NavigationAnimations.fadeOut },
        popEnterTransition = { NavigationAnimations.fadeIn },
        popExitTransition = { NavigationAnimations.slideOutBottom }
    ) { entry ->
        PospBenefitsVideoRoute(
            videoId = entry.toRoute<Dest.PospBenefitsVideo>().videoId,
            onClose = { appNavigator.safePopBackToRoute(Dest.Home) }
        )
    }
}

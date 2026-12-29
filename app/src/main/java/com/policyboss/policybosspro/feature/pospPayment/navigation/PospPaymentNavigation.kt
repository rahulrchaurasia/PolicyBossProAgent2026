package com.policyboss.policybosspro.feature.pospPayment.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.policyboss.policybosspro.anim.NavigationAnimations
import com.policyboss.policybosspro.feature.pospPayment.ui.PospPaymentRoute
import com.policyboss.policybosspro.navigation.AppNavigator
import com.policyboss.policybosspro.navigation.Dest

fun NavGraphBuilder.pospPaymentScreen(appNavigator: AppNavigator) {
    composable<Dest.PospPayment>(
        enterTransition = { NavigationAnimations.slideInRight },
        exitTransition = { NavigationAnimations.slideOutLeft },
        popEnterTransition = { NavigationAnimations.slideInLeft },
        popExitTransition = { NavigationAnimations.slideOutRight }
    ) {
        PospPaymentRoute(
            viewModel = hiltViewModel(),
            onClose = { appNavigator.popBackToRoute(Dest.PospPayment, inclusive = true) }
        )
    }
}

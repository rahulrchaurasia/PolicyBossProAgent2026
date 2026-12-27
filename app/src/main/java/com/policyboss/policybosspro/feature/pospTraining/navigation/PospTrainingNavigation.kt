package com.policyboss.policybosspro.feature.pospTraining.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.policyboss.policybosspro.anim.NavigationAnimations
import com.policyboss.policybosspro.feature.pospTraining.ui.PospTrainingRoute
import com.policyboss.policybosspro.navigation.AppNavigator
import com.policyboss.policybosspro.navigation.Dest

/** Dashboard and reader are one destination, so the time is always saved before the hours are shown again. */
fun NavGraphBuilder.pospTrainingScreen(appNavigator: AppNavigator) {
    composable<Dest.PospTraining>(
        enterTransition = { NavigationAnimations.slideInRight },
        exitTransition = { NavigationAnimations.slideOutLeft },
        popEnterTransition = { NavigationAnimations.slideInLeft },
        popExitTransition = { NavigationAnimations.slideOutRight }
    ) {
        PospTrainingRoute(
            viewModel = hiltViewModel(),
            onClose = { appNavigator.popBackToRoute(Dest.PospTraining, inclusive = true) },
            onOpenExam = {
                appNavigator.navigateTo(Dest.PospExam) {
                    popUpTo<Dest.PospTraining> { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}

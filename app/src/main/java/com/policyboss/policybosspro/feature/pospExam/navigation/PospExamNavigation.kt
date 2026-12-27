package com.policyboss.policybosspro.feature.pospExam.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.policyboss.policybosspro.anim.NavigationAnimations
import com.policyboss.policybosspro.feature.pospExam.ui.PospExamRoute
import com.policyboss.policybosspro.navigation.AppNavigator
import com.policyboss.policybosspro.navigation.Dest

/** The exam is one destination, so Back can never reopen a submitted question. */
fun NavGraphBuilder.pospExamScreen(appNavigator: AppNavigator) {
    composable<Dest.PospExam>(
        enterTransition = { NavigationAnimations.slideInRight },
        exitTransition = { NavigationAnimations.slideOutLeft },
        popEnterTransition = { NavigationAnimations.slideInLeft },
        popExitTransition = { NavigationAnimations.slideOutRight }
    ) {
        PospExamRoute(
            viewModel = hiltViewModel(),
            onClose = { appNavigator.popBackToRoute(Dest.PospExam, inclusive = true) },
            // The exam is checked again the next time it is opened from Home
            onOpenDocuments = {
                appNavigator.navigateTo(Dest.PospDocsGraph) {
                    popUpTo<Dest.PospExam> { inclusive = true }
                    launchSingleTop = true
                }
            },
            onOpenTraining = {
                appNavigator.navigateTo(Dest.PospTraining) {
                    popUpTo<Dest.PospExam> { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}

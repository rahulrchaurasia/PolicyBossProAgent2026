package com.policyboss.policybosspro.feature.pospDocs.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.policyboss.policybosspro.anim.NavigationAnimations
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsEvent
import com.policyboss.policybosspro.feature.pospDocs.ui.PospAddressRoute
import com.policyboss.policybosspro.feature.pospDocs.ui.PospBankRoute
import com.policyboss.policybosspro.feature.pospDocs.ui.PospDocumentsUploadedRoute
import com.policyboss.policybosspro.feature.pospDocs.ui.PospDocumentListRoute
import com.policyboss.policybosspro.feature.pospDocs.ui.PospEducationRoute
import com.policyboss.policybosspro.feature.pospDocs.ui.PospEmailRoute
import com.policyboss.policybosspro.feature.pospDocs.ui.PospFinalSubmitRoute
import com.policyboss.policybosspro.feature.pospDocs.ui.PospKycScreen
import com.policyboss.policybosspro.feature.pospDocs.ui.PospNomineeRoute
import com.policyboss.policybosspro.feature.pospDocs.ui.PospOtherDetailsRoute
import com.policyboss.policybosspro.feature.pospDocs.ui.PospPanRoute
import com.policyboss.policybosspro.feature.pospDocs.ui.PospSelfPhotoRoute
import com.policyboss.policybosspro.feature.pospDocs.viewmodel.PospDocsViewModel
import com.policyboss.policybosspro.navigation.AppNavigator
import com.policyboss.policybosspro.navigation.Dest

/** POSP documents. Its own graph, so one ViewModel lives exactly as long as the flow. */
fun NavGraphBuilder.pospDocsGraph(appNavigator: AppNavigator) {
    val onEvent: (PospDocsEvent) -> Unit = { event -> appNavigator.handle(event) }

    navigation<Dest.PospDocsGraph>(
        startDestination = Dest.PospDocList,
        enterTransition = { NavigationAnimations.slideInRight },
        exitTransition = { NavigationAnimations.slideOutLeft },
        popEnterTransition = { NavigationAnimations.slideInLeft },
        popExitTransition = { NavigationAnimations.slideOutRight }
    ) {
        composable<Dest.PospDocList> { PospDocumentListRoute(flowViewModel(appNavigator, it), onEvent) }
        composable<Dest.PospEmail> { PospEmailRoute(flowViewModel(appNavigator, it), onEvent) }
        composable<Dest.PospSelfPhoto> { PospSelfPhotoRoute(flowViewModel(appNavigator, it), onEvent) }
        composable<Dest.PospEducation> { PospEducationRoute(flowViewModel(appNavigator, it), onEvent) }
        composable<Dest.PospPan> { PospPanRoute(flowViewModel(appNavigator, it), onEvent) }
        composable<Dest.PospAddress> { PospAddressRoute(flowViewModel(appNavigator, it), onEvent) }
        composable<Dest.PospBank> { PospBankRoute(flowViewModel(appNavigator, it), onEvent) }
        composable<Dest.PospNominee> { PospNomineeRoute(flowViewModel(appNavigator, it), onEvent) }
        composable<Dest.PospOtherDetails> { PospOtherDetailsRoute(flowViewModel(appNavigator, it), onEvent) }
        composable<Dest.PospDocsUploaded> { PospDocumentsUploadedRoute(flowViewModel(appNavigator, it), onEvent) }
        composable<Dest.PospKyc> {
            PospKycScreen(url = it.toRoute<Dest.PospKyc>().url, onClose = { appNavigator.popBackToRoute(Dest.PospDocsUploaded) })
        }
        composable<Dest.PospFinalSubmit> { PospFinalSubmitRoute(flowViewModel(appNavigator, it), onEvent) }
    }
}

@Composable
private fun flowViewModel(appNavigator: AppNavigator, entry: NavBackStackEntry): PospDocsViewModel {
    val flowEntry = remember(entry) { appNavigator.getBackStackEntry<Dest.PospDocsGraph>() }
    return hiltViewModel(flowEntry)
}

private fun AppNavigator.handle(event: PospDocsEvent) {
    when (event) {
        is PospDocsEvent.OpenStep -> openFromList(event.step.destination())
        PospDocsEvent.OpenEmail -> openFromList(Dest.PospEmail)
        PospDocsEvent.OpenUploaded -> openFromList(Dest.PospDocsUploaded)
        is PospDocsEvent.OpenKyc -> navigateTo(Dest.PospKyc(event.url)) { launchSingleTop = true }
        PospDocsEvent.OpenFinalSubmit -> navigateTo(Dest.PospFinalSubmit) { launchSingleTop = true }
        PospDocsEvent.OpenList -> popBackToRoute(Dest.PospDocList)
        PospDocsEvent.Close -> popBackToRoute(Dest.PospDocsGraph, inclusive = true)
        is PospDocsEvent.DownloadUrl -> Unit // saved by the screen (needs a Context)
        is PospDocsEvent.ShowMessage -> Unit // shown by the screen itself
    }
}

/** Only the list stays underneath, so Back from any step returns to the list. */
private fun AppNavigator.openFromList(destination: Dest) = navigateTo(destination) {
    popUpTo<Dest.PospDocList> { inclusive = false }
    launchSingleTop = true
}

private fun PospDocStep.destination(): Dest = when (this) {
    PospDocStep.SELF_PHOTO -> Dest.PospSelfPhoto
    PospDocStep.EDUCATION -> Dest.PospEducation
    PospDocStep.PAN -> Dest.PospPan
    PospDocStep.ADDRESS -> Dest.PospAddress
    PospDocStep.BANK -> Dest.PospBank
    PospDocStep.NOMINEE -> Dest.PospNominee
    PospDocStep.OTHER_DETAILS -> Dest.PospOtherDetails
}

package com.policyboss.policybosspro.feature.pospDocs.ui

import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospDocs.ui.components.VIEW_ONLY_BUTTON
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.model.PospNomineeRelation
import com.policyboss.policybosspro.feature.pospDocs.model.PospNomineeState
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDateField
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDropdown
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospStepScaffold
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospTextField
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme

/** Step 6. "Self" needs no name or date, as on the website. */
@Composable
fun PospNomineeScreen(
    state: PospNomineeState,
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
    lockNotice: PospNotice? = null,
) {
    val step = PospDocStep.NOMINEE
    PospStepScaffold(
        stepLabel = step.label,
        title = step.title,
        subtitle = step.subtitle,
        primaryText = if (lockNotice != null) VIEW_ONLY_BUTTON else "Next",
        onPrimaryClick = { onAction(PospDocsAction.OnPrimaryClick) },
        onBackClick = { onAction(PospDocsAction.OnBackClick) },
        onPreviousClick = { onAction(PospDocsAction.OnPreviousClick) }.takeIf { lockNotice == null },
        modifier = modifier,
        belowCard = lockNotice?.let { { PospNoticeBanner(it) } }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            PospDropdown(
                label = "Relation to nominee",
                options = PospNomineeRelation.entries,
                selected = state.relation,
                optionLabel = { it.label },
                onSelected = { onAction(PospDocsAction.OnNomineeRelationSelected(it)) },
                placeholder = "Select relation",
                enabled = lockNotice == null,
                error = state.errors[PospField.NOMINEE_RELATION]
            )
            if (state.needsDetails) {
                PospTextField(
                    label = "Name",
                    value = state.name,
                    onValueChange = {
                        onAction(
                            PospDocsAction.OnTextChange(
                                PospField.NOMINEE_NAME, it.take(PospDocValidator.MAX_NOMINEE_NAME)
                            )
                        )
                    },
                    placeholder = "Nominee's full name",
                    capitalization = KeyboardCapitalization.Words,
                    readOnly = lockNotice != null,
                    error = state.errors[PospField.NOMINEE_NAME]
                )
                PospDateField(
                    label = "Birthdate",
                    value = state.dob,
                    onDateSelected = { onAction(PospDocsAction.OnDateSelected(PospField.NOMINEE_DOB, it)) },
                    constraint = PospDocValidator.nomineeDobConstraint(state.relation, state.userDob),
                    enabled = lockNotice == null,
                    error = state.errors[PospField.NOMINEE_DOB]
                )
            }
        }
    }
}

// Sample values below are for previews only.

@Preview(name = "Empty", widthDp = 375, heightDp = 812)
@Composable
private fun PospNomineeEmptyPreview() {
    PolicyBossTheme { PospNomineeScreen(PospNomineeState(), {}) }
}

@Preview(name = "Self", widthDp = 375, heightDp = 812)
@Composable
private fun PospNomineeSelfPreview() {
    PolicyBossTheme { PospNomineeScreen(PospNomineeState(PospNomineeRelation.SELF), {}) }
}

@Preview(name = "Filled", widthDp = 375, heightDp = 812)
@Composable
private fun PospNomineeFilledPreview() {
    PolicyBossTheme { PospNomineeScreen(PospNomineeState(PospNomineeRelation.MOTHER, "Sample Name", "01/01/1960"), {}) }
}

@Preview(name = "Errors", widthDp = 375, heightDp = 812)
@Composable
private fun PospNomineeErrorPreview() {
    PolicyBossTheme { 
        PospNomineeState(PospNomineeRelation.MOTHER).let {
            PospNomineeScreen(it.copy(errors = PospDocValidator.nominee(it, userDob = "")), {})
        }
    }
}

@Preview(name = "View only", widthDp = 375, heightDp = 812)
@Composable
private fun PospNomineeViewOnlyPreview() {
    PolicyBossTheme {
        PospNomineeScreen(
            PospNomineeState(PospNomineeRelation.MOTHER, "Sample Name", "05/06/1960"), {}, lockNotice = PospDocsLock.IN_REVIEW.notice
        )
    }
}

package com.enil.logez.feature.workout.finish.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enil.logez.core.domain.model.ShareCustomization
import com.enil.logez.core.domain.model.ShareTemplate
import com.enil.logez.core.domain.model.ShareTemplateChoice
import com.enil.logez.core.domain.model.ShareTemplateRegistry
import com.enil.logez.core.domain.model.WorkoutKind
import com.enil.logez.core.domain.model.withDefaultCustomization
import com.enil.logez.core.domain.repository.ShareTemplateRepository
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch

internal class ShareTemplateState(
    val choice: ShareTemplateChoice,
    val select: (ShareTemplate) -> Unit,
    /** W4-02: saves new customization (background, tone, chips); the preview follows the saved value. */
    val customize: (ShareCustomization) -> Unit,
    /** W4-02: restores the default customization for this kind, keeping the chosen template. */
    val resetCustomization: () -> Unit,
)

@Composable
internal fun rememberShareTemplateState(kind: WorkoutKind): ShareTemplateState {
    val context = LocalContext.current
    val repository =
        remember(context) {
            EntryPointAccessors
                .fromApplication(context.applicationContext, WorkoutShareEntryPoint::class.java)
                .shareTemplateRepository()
        }
    return rememberShareTemplateState(kind, repository)
}

/** Same state over any [repository], so tests can drive the editor with an in-memory one. */
@Composable
internal fun rememberShareTemplateState(
    kind: WorkoutKind,
    repository: ShareTemplateRepository,
): ShareTemplateState {
    val flow = remember(repository, kind) { repository.choice(kind) }
    val choice by flow.collectAsStateWithLifecycle(initialValue = ShareTemplateRegistry.defaultChoice(kind))
    val scope = rememberCoroutineScope()
    return ShareTemplateState(
        choice = choice,
        select = { template -> scope.launch { repository.save(kind, choice.copy(template = template)) } },
        customize = { customization -> scope.launch { repository.save(kind, choice.copy(customization = customization)) } },
        resetCustomization = { scope.launch { repository.save(kind, choice.withDefaultCustomization(kind)) } },
    )
}

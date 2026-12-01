package com.enil.logez.fakes

import com.enil.logez.core.domain.model.ShareTemplateChoice
import com.enil.logez.core.domain.model.ShareTemplateRegistry
import com.enil.logez.core.domain.model.WorkoutKind
import com.enil.logez.core.domain.repository.ShareTemplateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [ShareTemplateRepository]: one saved choice per kind, defaults until something is saved. */
class FakeShareTemplateRepository : ShareTemplateRepository {
    private val saved = MutableStateFlow<Map<WorkoutKind, ShareTemplateChoice>>(emptyMap())

    override fun choice(kind: WorkoutKind): Flow<ShareTemplateChoice> = saved.map { it[kind] ?: ShareTemplateRegistry.defaultChoice(kind) }

    override suspend fun save(
        kind: WorkoutKind,
        choice: ShareTemplateChoice,
    ) {
        saved.value = saved.value + (kind to choice)
    }

    override suspend fun reset(kind: WorkoutKind) {
        saved.value = saved.value - kind
    }

    fun current(kind: WorkoutKind): ShareTemplateChoice = saved.value[kind] ?: ShareTemplateRegistry.defaultChoice(kind)
}

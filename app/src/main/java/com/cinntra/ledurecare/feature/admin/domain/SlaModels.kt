package com.cinntra.ledurecare.feature.admin.domain

import com.cinntra.ledurecare.core.common.AppResult
import javax.inject.Inject

/** The days a DLI may stay in one stage before it counts as late. [status] is the backend's stage code. */
data class SlaSetting(
    val status: String,
    val label: String,
    val days: Int,
)

interface SlaRepository {
    suspend fun getSla(): AppResult<List<SlaSetting>>

    /** Saves every stage's days and returns the stored values. */
    suspend fun updateSla(settings: List<SlaSetting>): AppResult<List<SlaSetting>>
}

class GetSlaUseCase @Inject constructor(private val repository: SlaRepository) {
    suspend operator fun invoke(): AppResult<List<SlaSetting>> = repository.getSla()
}

class UpdateSlaUseCase @Inject constructor(private val repository: SlaRepository) {
    suspend operator fun invoke(settings: List<SlaSetting>): AppResult<List<SlaSetting>> = repository.updateSla(settings)
}

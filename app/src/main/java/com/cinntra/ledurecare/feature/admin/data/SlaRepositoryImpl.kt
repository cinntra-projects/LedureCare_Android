package com.cinntra.ledurecare.feature.admin.data

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.common.IoDispatcher
import com.cinntra.ledurecare.core.common.safeCall
import com.cinntra.ledurecare.core.network.findArray
import com.cinntra.ledurecare.feature.admin.domain.SlaRepository
import com.cinntra.ledurecare.feature.admin.domain.SlaSetting
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import javax.inject.Inject
import javax.inject.Singleton

internal fun JsonElement.toSlaSettings(json: Json): List<SlaSetting> = findArray().mapNotNull { element ->
    val dto = runCatching { json.decodeFromJsonElement(SlaDto.serializer(), element) }.getOrNull() ?: return@mapNotNull null
    val status = dto.status?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
    SlaSetting(status, dto.statusLabel.orEmpty(), dto.slaDays)
}

@Singleton
class SlaRepositoryImpl @Inject constructor(
    private val api: SlaApi,
    private val json: Json,
    @IoDispatcher private val io: CoroutineDispatcher,
) : SlaRepository {

    override suspend fun getSla(): AppResult<List<SlaSetting>> = safeCall(io) { api.getSla().toSlaSettings(json) }

    override suspend fun updateSla(settings: List<SlaSetting>): AppResult<List<SlaSetting>> = safeCall(io) {
        api.updateSla(SlaUpdateRequest(settings.map { SlaUpdateItem(it.status, it.days) })).toSlaSettings(json)
    }
}

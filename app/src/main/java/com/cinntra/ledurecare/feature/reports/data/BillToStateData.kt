package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.common.IoDispatcher
import com.cinntra.ledurecare.core.common.safeCall
import com.cinntra.ledurecare.core.network.findArray
import com.cinntra.ledurecare.feature.dealers.data.BusinessPartnerDto
import com.cinntra.ledurecare.feature.dealers.data.BusinessPartnerRequest
import com.cinntra.ledurecare.feature.dealers.data.DealerDetailsApi
import com.cinntra.ledurecare.feature.reports.domain.BillToStateRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import javax.inject.Inject
import javax.inject.Singleton

/** The state of the Bill To address (`bo_BillTo`) of the first business partner in a `businesspartner/one` answer. */
internal fun JsonElement.toBillToState(json: Json): String? {
    val partner = findArray().firstNotNullOfOrNull {
        runCatching { json.decodeFromJsonElement(BusinessPartnerDto.serializer(), it) }.getOrNull()
    } ?: return null
    return partner.BPAddresses
        .firstOrNull { it.AddressType == "bo_BillTo" }
        ?.State
        ?.trim()
        ?.takeIf { it.isNotEmpty() && !it.equals("none", ignoreCase = true) }
}

@Singleton
class BillToStateRepositoryImpl @Inject constructor(
    private val api: DealerDetailsApi,
    private val json: Json,
    @IoDispatcher private val io: CoroutineDispatcher,
) : BillToStateRepository {
    override suspend fun billToState(cardCode: String): AppResult<String?> =
        safeCall(io) { api.getOne(BusinessPartnerRequest(cardCode)).toBillToState(json) }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BillToStateBindsModule {
    @Binds
    abstract fun bindBillToStateRepository(impl: BillToStateRepositoryImpl): BillToStateRepository
}

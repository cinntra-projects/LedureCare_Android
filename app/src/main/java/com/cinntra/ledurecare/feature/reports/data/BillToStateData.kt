package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.common.IoDispatcher
import com.cinntra.ledurecare.core.common.safeCall
import com.cinntra.ledurecare.core.network.findArray
import com.cinntra.ledurecare.feature.dealers.data.BusinessPartnerDto
import com.cinntra.ledurecare.feature.dealers.data.BusinessPartnerRequest
import com.cinntra.ledurecare.feature.dealers.data.DealerDetailsApi
import com.cinntra.ledurecare.feature.reports.domain.BillToStateRepository
import com.cinntra.ledurecare.feature.reports.domain.DealerBilling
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

/** The Bill To state and the `DiscountPercent` of the first business partner in a `businesspartner/one` answer. */
internal fun JsonElement.toDealerBilling(json: Json): DealerBilling {
    val partner = findArray().firstNotNullOfOrNull {
        runCatching { json.decodeFromJsonElement(BusinessPartnerDto.serializer(), it) }.getOrNull()
    }
    val discount = partner?.DiscountPercent?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content?.trim()?.takeIf { it.isNotEmpty() }
    return DealerBilling(toBillToState(json), discount)
}

@Singleton
class BillToStateRepositoryImpl @Inject constructor(
    private val api: DealerDetailsApi,
    private val json: Json,
    @IoDispatcher private val io: CoroutineDispatcher,
) : BillToStateRepository {
    override suspend fun billing(cardCode: String): AppResult<DealerBilling> =
        safeCall(io) { api.getOne(BusinessPartnerRequest(cardCode)).toDealerBilling(json) }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BillToStateBindsModule {
    @Binds
    abstract fun bindBillToStateRepository(impl: BillToStateRepositoryImpl): BillToStateRepository
}

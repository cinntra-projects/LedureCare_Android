package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.common.IoDispatcher
import com.cinntra.ledurecare.core.common.safeCall
import com.cinntra.ledurecare.core.network.BusinessPartnerServer
import com.cinntra.ledurecare.core.network.findArray
import com.cinntra.ledurecare.feature.reports.domain.SapLocation
import com.cinntra.ledurecare.feature.reports.domain.SapLocationRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.POST
import javax.inject.Inject
import javax.inject.Singleton

/** An empty JSON object, `{}`, as the body of a request that takes no filter. */
@Serializable
class EmptyRequest

/** The business-partner server (not the main API): no token is sent. */
interface SapLocationApi {
    /** Every SAP warehouse location, for the "Whse_SAP LOC" choice of an accounts review. */
    @POST("warehouse/all_filter_full")
    suspend fun getLocations(@Body body: EmptyRequest = EmptyRequest()): JsonElement
}

@Serializable
data class SapLocationDto(
    val id: Int = 0,
    val WarehouseCode: String? = null,
    val WarehouseName: String? = null,
    val City: String? = null,
    val Inactive: String? = null,
)

internal fun JsonElement.toSapLocations(json: Json): List<SapLocation> = findArray().mapNotNull { element ->
    val dto = runCatching { json.decodeFromJsonElement(SapLocationDto.serializer(), element) }.getOrNull() ?: return@mapNotNull null
    if (dto.Inactive.equals("tYES", ignoreCase = true)) return@mapNotNull null
    val code = dto.WarehouseCode?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
    SapLocation(code = code, name = dto.WarehouseName.orEmpty().ifBlank { code }, city = dto.City.orEmpty())
}

@Singleton
class SapLocationRepositoryImpl @Inject constructor(
    private val api: SapLocationApi,
    private val json: Json,
    @IoDispatcher private val io: CoroutineDispatcher,
) : SapLocationRepository {
    override suspend fun getLocations(): AppResult<List<SapLocation>> = safeCall(io) { api.getLocations().toSapLocations(json) }
}

@Module
@InstallIn(SingletonComponent::class)
object SapLocationProvidesModule {
    @Provides
    @Singleton
    fun provideSapLocationApi(@BusinessPartnerServer retrofit: Retrofit): SapLocationApi = retrofit.create(SapLocationApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SapLocationBindsModule {
    @Binds
    abstract fun bindSapLocationRepository(impl: SapLocationRepositoryImpl): SapLocationRepository
}

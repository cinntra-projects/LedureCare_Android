package com.cinntra.ledurecare.feature.admin.data

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.common.IoDispatcher
import com.cinntra.ledurecare.core.common.safeCall
import com.cinntra.ledurecare.core.network.BusinessPartnerServer
import com.cinntra.ledurecare.core.network.findArray
import com.cinntra.ledurecare.feature.admin.domain.Branch
import com.cinntra.ledurecare.feature.admin.domain.LookupRepository
import com.cinntra.ledurecare.feature.admin.domain.Zone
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
import retrofit2.http.GET
import javax.inject.Inject
import javax.inject.Singleton

/** The business-partner server (not the main API): no token is sent. */
interface LookupApi {
    /** Every branch, for the Branches choice of a user. */
    @GET("company/all_branches")
    suspend fun getBranches(): JsonElement

    /** Every business-partner zone, for the Zones choice of a user. */
    @GET("businesspartner/all_bp_zones")
    suspend fun getZones(): JsonElement
}

@Serializable
data class BranchDto(
    val BPLId: String? = null,
    val BPLName: String? = null,
    val Disabled: String? = null,
)

@Serializable
data class ZoneDto(
    val Code: String? = null,
    val Name: String? = null,
)

internal fun JsonElement.toBranches(json: Json): List<Branch> = findArray().mapNotNull { element ->
    val dto = runCatching { json.decodeFromJsonElement(BranchDto.serializer(), element) }.getOrNull() ?: return@mapNotNull null
    if (dto.Disabled.equals("tYES", ignoreCase = true)) return@mapNotNull null
    val name = dto.BPLName?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
    Branch(sapCode = dto.BPLId.orEmpty(), name = name)
}

internal fun JsonElement.toZones(json: Json): List<Zone> = findArray().mapNotNull { element ->
    val dto = runCatching { json.decodeFromJsonElement(ZoneDto.serializer(), element) }.getOrNull() ?: return@mapNotNull null
    (dto.Name ?: dto.Code)?.takeIf { it.isNotBlank() }?.let { Zone(it) }
}

@Singleton
class LookupRepositoryImpl @Inject constructor(
    private val api: LookupApi,
    private val json: Json,
    @IoDispatcher private val io: CoroutineDispatcher,
) : LookupRepository {
    override suspend fun getBranches(): AppResult<List<Branch>> = safeCall(io) { api.getBranches().toBranches(json) }
    override suspend fun getZones(): AppResult<List<Zone>> = safeCall(io) { api.getZones().toZones(json) }
}

@Module
@InstallIn(SingletonComponent::class)
object LookupProvidesModule {
    @Provides
    @Singleton
    fun provideLookupApi(@BusinessPartnerServer retrofit: Retrofit): LookupApi = retrofit.create(LookupApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class LookupBindsModule {
    @Binds
    abstract fun bindLookupRepository(impl: LookupRepositoryImpl): LookupRepository
}

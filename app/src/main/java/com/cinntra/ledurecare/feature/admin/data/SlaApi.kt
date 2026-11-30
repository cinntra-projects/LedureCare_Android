package com.cinntra.ledurecare.feature.admin.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface SlaApi {
    /** The SLA days of every stage. */
    @GET("api/settings/sla/")
    suspend fun getSla(): JsonElement

    /** Saves the SLA days; answers with the stored values. */
    @POST("api/settings/sla/update/")
    suspend fun updateSla(@Body body: SlaUpdateRequest): JsonElement
}

@Serializable
data class SlaUpdateRequest(val items: List<SlaUpdateItem>)

@Serializable
data class SlaUpdateItem(
    val status: String,
    @SerialName("sla_days") val slaDays: Int,
)

/** One entry of `data` in the SLA answer. */
@Serializable
data class SlaDto(
    val status: String? = null,
    @SerialName("status_label") val statusLabel: String? = null,
    @SerialName("sla_days") val slaDays: Int = 0,
)

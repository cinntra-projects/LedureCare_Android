package com.cinntra.ledurecare.feature.reports.data

import kotlinx.serialization.json.JsonElement
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/** Raw elements: bodies may be bare or wrapped in the usual `data` envelope. */
interface ReturnsApi {
    /** Role-aware overview; the stage counters are in `data.pipeline`. */
    @GET("api/returns/dashboard/")
    suspend fun getDashboard(): JsonElement

    /** The DLI list, one page at a time. `view=all` is what the Reports search sends. */
    @GET("api/returns/")
    suspend fun getReturns(
        @Query("view") view: String = "all",
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = null,
        @Query("date_from") dateFrom: String? = null,
        @Query("date_to") dateTo: String? = null,
        @Query("sort") sort: String? = null,
    ): JsonElement

    /**
     * Creates a DLI. Sent as multipart: plain text fields, `items` and `WarehouseAddress` as JSON text,
     * and one `attachments` part per file.
     */
    @Multipart
    @POST("api/returns/create/")
    suspend fun createReturn(@Part parts: List<MultipartBody.Part>): JsonElement

    /** Saves changes to a DLI; the same multipart fields as create. */
    @Multipart
    @POST("api/returns/{id}/edit/")
    suspend fun editReturn(@Path("id") id: Int, @Part parts: List<MultipartBody.Part>): JsonElement

    /** The service coordinator sends the goods on: transporter, LR number, pick-up date and a remark. */
    @POST("api/returns/{id}/dispatch/")
    suspend fun dispatchReturn(@Path("id") id: Int, @Body body: DispatchRequest): JsonElement

    /** The service coordinator confirms the goods reached the warehouse. */
    @POST("api/returns/{id}/mark-delivered/")
    suspend fun markDelivered(@Path("id") id: Int, @Body body: MarkDeliveredRequest): JsonElement

    /** Accounts submit their review: invoice reference, the lines with their locations and tax codes, and the head discount. */
    @POST("api/returns/{id}/accounts-review/")
    suspend fun accountsReview(@Path("id") id: Int, @Body body: AccountsReviewRequest): JsonElement

    /** The admin approves (the DLI goes to accounts) or rejects it (back for a re-audit). */
    @POST("api/returns/{id}/admin-decision/")
    suspend fun adminDecision(@Path("id") id: Int, @Body body: AdminDecisionRequest): JsonElement

    /** The warehouse reports what it found and sends the DLI on to admin approval. */
    @POST("api/returns/{id}/warehouse-audit/")
    suspend fun warehouseAudit(@Path("id") id: Int, @Body body: WarehouseAuditRequest): JsonElement

    /** Adds files to a DLI; the dispatch images go with `stage=DISPATCH` and one `attachments` part per file. */
    @Multipart
    @POST("api/returns/{id}/attachments/")
    suspend fun addAttachments(@Path("id") id: Int, @Part parts: List<MultipartBody.Part>): JsonElement

    @GET("api/returns/{id}/")
    suspend fun getReturn(@Path("id") id: Int): JsonElement
}

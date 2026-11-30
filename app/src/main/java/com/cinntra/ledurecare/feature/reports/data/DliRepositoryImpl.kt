package com.cinntra.ledurecare.feature.reports.data

import android.content.Context
import com.cinntra.ledurecare.core.common.AppError
import com.cinntra.ledurecare.feature.audit.data.UriRequestBody
import com.cinntra.ledurecare.feature.audit.domain.AuditFile
import com.cinntra.ledurecare.feature.reports.domain.AccountsReviewInput
import com.cinntra.ledurecare.feature.reports.domain.DispatchInput
import com.cinntra.ledurecare.feature.reports.domain.WarehouseAuditInput
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.MultipartBody
import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.common.IoDispatcher
import com.cinntra.ledurecare.core.common.safeCall
import com.cinntra.ledurecare.core.network.findArray
import com.cinntra.ledurecare.core.network.unwrapObject
import com.cinntra.ledurecare.feature.reports.domain.Dli
import com.cinntra.ledurecare.feature.reports.domain.DliDetail
import com.cinntra.ledurecare.feature.reports.domain.DliRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.json.Json
import com.cinntra.ledurecare.feature.reports.domain.DliPage
import com.cinntra.ledurecare.feature.reports.domain.DliFilter
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import java.util.concurrent.ConcurrentHashMap
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@javax.inject.Singleton
class DliRepositoryImpl @Inject constructor(
    private val api: ReturnsApi,
    private val json: Json,
    private val clock: Clock,
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) : DliRepository, com.cinntra.ledurecare.core.session.SessionScoped {

    override fun clearSessionData() {
        auditedBy.clear()
    }

    /** Who audited each DLI seen in the list, because the detail answer does not say. */
    private val auditedBy = ConcurrentHashMap<Int, String>()

    override suspend fun getDliPage(page: Int, pageSize: Int, filter: DliFilter): AppResult<DliPage> = safeCall(io) {
        val today = LocalDate.now(clock)
        val body = api.getReturns(
            view = "all",
            page = page,
            pageSize = pageSize,
            dateFrom = filter.from?.toString(),
            dateTo = (filter.to ?: filter.from)?.toString(),
            sort = filter.view.sort,
        )
        val items = body.findArray().mapNotNull {
            runCatching { json.decodeFromJsonElement(ReturnListDto.serializer(), it) }.getOrNull()?.toDomain(today)
        }
        items.forEach { dli -> dli.auditedBy?.let { auditedBy[dli.id] = it } }
        val paging = body.unwrapObject()
        fun number(key: String) = (paging?.get(key) as? JsonPrimitive)?.intOrNull
        DliPage(
            items = items,
            page = number("current_page") ?: page,
            totalPages = (number("total_pages") ?: 1).coerceAtLeast(1),
            totalCount = number("count") ?: items.size,
        )
    }

    override suspend fun getDli(id: Int): AppResult<DliDetail> = safeCall(io) {
        val detail = json.decodeFromJsonElement(
            ReturnDetailDto.serializer(),
            requireNotNull(api.getReturn(id).unwrapObject()) { "Unexpected DLI response" },
        )
        // The answer carries its own tracker: every stage reached, with the date it was entered.
        val changes = detail.tracker.mapNotNull { it.toChange() }
        detail.toDomain(json, changes, auditedBy[id], LocalDate.now(clock))
            ?: throw IllegalStateException("Unknown DLI status")
    }

    override suspend fun submitAccountsReview(id: Int, input: AccountsReviewInput): AppResult<Unit> = safeCall(io) {
        api.accountsReview(id, input.toRequest())
        Unit
    }

    override suspend fun submitAdminDecision(id: Int, approve: Boolean, remarks: String): AppResult<Unit> = safeCall(io) {
        api.adminDecision(id, AdminDecisionRequest(if (approve) "approve" else "reject", remarks.trim()))
        Unit
    }

    override suspend fun markDelivered(id: Int, remarks: String): AppResult<Unit> = safeCall(io) {
        api.markDelivered(id, MarkDeliveredRequest(remarks.trim()))
        Unit
    }

    override suspend fun submitDispatch(id: Int, input: DispatchInput): AppResult<Unit> = safeCall(io) {
        api.dispatchReturn(
            id,
            DispatchRequest(
                lrNo = input.lrNumber.trim(),
                transporterName = input.transporter.trim(),
                pickupDate = input.pickupDate.toString(),
                remarks = input.remarks.trim(),
            ),
        )
        uploadFiles(id, "DISPATCH", input.images)
    }

    override suspend fun submitWarehouseAudit(id: Int, input: WarehouseAuditInput): AppResult<Unit> = safeCall(io) {
        api.warehouseAudit(id, input.toRequest())
        uploadFiles(id, "WAREHOUSE", input.proofs)
    }

    override suspend fun uploadProof(id: Int, stage: String, files: List<AuditFile>): AppResult<Unit> = safeCall(io) {
        uploadFiles(id, stage, files)
    }

    /** One request with every file as its own `attachments` part, marked with the [stage] it belongs to. */
    private suspend fun uploadFiles(id: Int, stage: String, files: List<AuditFile>) {
        if (files.isEmpty()) return
        val parts = buildList {
            add(MultipartBody.Part.createFormData("stage", stage))
            files.forEach { file ->
                add(MultipartBody.Part.createFormData("attachments", file.name, UriRequestBody(context, file)))
            }
        }
        api.addAttachments(id, parts)
    }
}

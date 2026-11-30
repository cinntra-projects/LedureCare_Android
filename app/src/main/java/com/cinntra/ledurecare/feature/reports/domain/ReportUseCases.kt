package com.cinntra.ledurecare.feature.reports.domain

import com.cinntra.ledurecare.core.common.AppResult
import javax.inject.Inject

class GetStageSummariesUseCase @Inject constructor(private val repository: StageSummaryRepository) {
    suspend operator fun invoke(): AppResult<List<StageSummary>> = repository.getStageSummaries()
}

class GetDlisUseCase @Inject constructor(private val repository: DliRepository) {
    suspend operator fun invoke(page: Int = 1, pageSize: Int = DLI_PAGE_SIZE, filter: DliFilter = DliFilter()): AppResult<DliPage> =
        repository.getDliPage(page, pageSize, filter)
}

class GetDliDetailUseCase @Inject constructor(private val repository: DliRepository) {
    suspend operator fun invoke(id: Int): AppResult<DliDetail> = repository.getDli(id)
}

class SubmitDispatchUseCase @Inject constructor(private val repository: DliRepository) {
    suspend operator fun invoke(id: Int, input: DispatchInput): AppResult<Unit> = repository.submitDispatch(id, input)
}

class MarkDeliveredUseCase @Inject constructor(private val repository: DliRepository) {
    suspend operator fun invoke(id: Int, remarks: String): AppResult<Unit> = repository.markDelivered(id, remarks)
}

class UploadProofUseCase @Inject constructor(private val repository: DliRepository) {
    suspend operator fun invoke(id: Int, stage: String, files: List<com.cinntra.ledurecare.feature.audit.domain.AuditFile>): AppResult<Unit> =
        repository.uploadProof(id, stage, files)
}

class SubmitWarehouseAuditUseCase @Inject constructor(private val repository: DliRepository) {
    suspend operator fun invoke(id: Int, input: WarehouseAuditInput): AppResult<Unit> = repository.submitWarehouseAudit(id, input)
}

class SubmitAdminDecisionUseCase @Inject constructor(private val repository: DliRepository) {
    suspend operator fun invoke(id: Int, approve: Boolean, remarks: String): AppResult<Unit> =
        repository.submitAdminDecision(id, approve, remarks)
}

class SubmitAccountsReviewUseCase @Inject constructor(private val repository: DliRepository) {
    suspend operator fun invoke(id: Int, input: AccountsReviewInput): AppResult<Unit> = repository.submitAccountsReview(id, input)
}

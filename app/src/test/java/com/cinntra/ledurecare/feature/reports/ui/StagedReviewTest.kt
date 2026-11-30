package com.cinntra.ledurecare.feature.reports.ui

import com.cinntra.ledurecare.feature.auth.domain.UserRole
import com.cinntra.ledurecare.feature.reports.domain.DliDetail
import com.cinntra.ledurecare.feature.reports.domain.ReturnStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class StagedReviewTest {
    private fun detail(status: ReturnStatus) = DliDetail(
        id = 1, dliNo = "x", dealerName = "d", status = status, daysInStage = 0, stageSince = null, isOverSla = false,
        customerCode = "c", auditedBy = null, auditDate = null, totalBox = 0, totalQty = 0, warehouse = "",
        items = emptyList(), attachments = emptyList(), tracker = emptyList(),
    )

    private fun reviews(role: UserRole) =
        ReturnStatus.entries.filter { DliDetailUiState(role = role, detail = detail(it)).isAdminReview }

    @Test
    fun `the admin gets the staged review from the coordinator stage to credit note`() {
        assertEquals(
            listOf(ReturnStatus.Coord, ReturnStatus.Transit, ReturnStatus.Wh, ReturnStatus.AdminApproval, ReturnStatus.Acc, ReturnStatus.Cn),
            reviews(UserRole.Admin),
        )
    }

    @Test
    fun `accounts gets it from the warehouse stage, and no other role gets it`() {
        assertEquals(listOf(ReturnStatus.Wh, ReturnStatus.AdminApproval, ReturnStatus.Acc, ReturnStatus.Cn), reviews(UserRole.Accounts))
        assertEquals(emptyList<ReturnStatus>(), reviews(UserRole.Warehouse))
        assertEquals(emptyList<ReturnStatus>(), reviews(UserRole.ServiceEngineer))
    }
}

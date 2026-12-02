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

    @Test
    fun `the warehouse count has to equal the DLI's total quantity, not less and not more`() {
        val item = com.cinntra.ledurecare.feature.reports.domain.DliItem("A", "a", qty = 4, approved = null, rejected = null)
        val base = DliDetailUiState(
            role = UserRole.Warehouse,
            detail = detail(ReturnStatus.Wh).copy(totalQty = 10, items = listOf(item, item.copy(code = "B"))),
        )
        fun entry(qty: String) = WarehouseItemEntry(qty = qty, mfg = com.cinntra.ledurecare.feature.audit.ui.MfgPick(com.cinntra.ledurecare.feature.audit.domain.MfgType.Quarter, 1, 2026))
        fun state(a: String, b: String, added: Int = 0) = base.copy(
            warehouse = WarehouseCheckForm(
                mrn = "123", checked = setOf(0, 1), entries = mapOf(0 to entry(a), 1 to entry(b)),
                added = if (added > 0) listOf(WarehouseAddedItem(com.cinntra.ledurecare.feature.audit.domain.Product("X", "x"), added,
                    com.cinntra.ledurecare.feature.audit.ui.MfgPick(com.cinntra.ledurecare.feature.audit.domain.MfgType.Quarter, 1, 2026), true, "Used")) else emptyList(),
            ),
        )

        assertEquals(10, base.warehouseQtyExpected)
        assertEquals(true, state("6", "4").warehouseCheckComplete)          // 6 + 4 = 10
        assertEquals(true, state("6", "2", added = 2).warehouseCheckComplete) // 6 + 2 + 2 added = 10
        assertEquals(false, state("6", "3").warehouseCheckComplete)         // 9: less
        assertEquals(false, state("6", "5").warehouseCheckComplete)         // 11: more
        assertEquals(false, state("6", "4", added = 1).warehouseCheckComplete) // 11 with an added item: more
    }
}

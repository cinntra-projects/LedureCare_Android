package com.cinntra.ledurecare.feature.reports.domain

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.reports.data.SapLocationApi
import com.cinntra.ledurecare.feature.reports.data.SapLocationRepositoryImpl
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class AccountsFormTest {

    @Test
    fun `totals follow the web example`() {
        // 2 x 480 less 48% = 499.20; 1 x 1900 less 48% = 988; subtotal 993.2 less 2% head discount = 973.34.
        val form = AccountsForm(
            lines = listOf(
                AccountsLineForm(qty = "1", price = "1900", discountPercent = "48"),
                AccountsLineForm(qty = "1", price = "10", discountPercent = "48"),
            ),
            headDiscountPercent = "2",
        )
        assertEquals(BigDecimal("988.00"), form.lines[0].total)
        assertEquals(BigDecimal("5.20"), form.lines[1].total)
        assertEquals(BigDecimal("993.20"), form.subtotal)
        assertEquals(BigDecimal("19.86"), form.headDiscountAmount)
        assertEquals(BigDecimal("973.34"), form.finalPrice)
    }

    @Test
    fun `the form is complete only with an invoice ref, its date and a location on every line`() {
        val line = AccountsLineForm("1", "10", "0")
        val base = AccountsForm(refNo = "R1", refDate = LocalDate.of(2026, 11, 30), lines = listOf(line.copy(locationCode = "134-N")))
        assertTrue(base.isComplete)
        assertFalse(base.copy(refNo = "").isComplete)
        assertFalse(base.copy(refDate = null).isComplete)
        assertFalse(base.copy(lines = listOf(line)).isComplete)
        assertFalse(base.copy(lines = emptyList()).isComplete)
    }

    @Test
    fun `the SAP locations are read from the warehouse answer`() = runTest {
        val api = mockk<SapLocationApi>()
        coEvery { api.getLocations(any()) } returns NetworkModule.provideJson().parseToJsonElement(
            """{"message": "Success", "status": 200, "data": [
                {"id": 34, "WarehouseCode": "134-N", "WarehouseName": "Rejection FG-Used", "City": "Noida", "Inactive": "tNO"},
                {"id": 40, "WarehouseCode": "999-X", "WarehouseName": "Closed", "City": "X", "Inactive": "tYES"}]}"""
        )
        val repo = SapLocationRepositoryImpl(api, NetworkModule.provideJson(), Dispatchers.Unconfined)

        val list = (repo.getLocations() as AppResult.Success).data

        assertEquals(listOf("Rejection FG-Used (134-N)"), list.map { it.label })
    }
}

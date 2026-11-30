package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.audit.domain.MfgType
import com.cinntra.ledurecare.feature.audit.domain.Product
import com.cinntra.ledurecare.feature.reports.domain.AccountsAddedInput
import com.cinntra.ledurecare.feature.reports.domain.AccountsLineInput
import com.cinntra.ledurecare.feature.reports.domain.AccountsReviewInput
import com.cinntra.ledurecare.feature.reports.domain.WarehouseAddedInput
import com.cinntra.ledurecare.feature.reports.domain.WarehouseSnapshot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.LocalDate

class AccountsReviewRequestTest {
    private val json = NetworkModule.provideJson()

    private val input = AccountsReviewInput(
        refNo = "20219812",
        refDate = LocalDate.of(2026, 11, 18),
        headDiscountPercent = "5",
        remarks = "Checked",
        warehouse = WarehouseSnapshot(3, "Kolkata", "3rd Floor, Flat No.9 Srinath Das Lane", "Kolkata", "West Bengal", "700012", "India", "19AACCL8907C2ZH"),
        warehouseName = "Noida",
        lines = listOf(AccountsLineInput(101, 1, "500", "0", "131-N", "IGST18")),
        added = listOf(
            AccountsAddedInput(
                item = WarehouseAddedInput(
                    Product("16013", "Crates 600x400x320 (Big)", unitPrice = "100.00", hsn = "8205.40.00", uom = "Pcs", gst = "18", priceType = "MRPRATE"),
                    1, MfgType.Quarter, 1, 2026, true, "Packed Return", "", "",
                ),
                qty = 1, price = "100", discountPercent = "0", sapLocationCode = "131-N", taxCode = "IGST18",
            ),
        ),
    )

    @Test
    fun `the request has the keys of the accounts review endpoint`() {
        val body = json.parseToJsonElement(json.encodeToString(AccountsReviewRequest.serializer(), input.toRequest())).jsonObject

        assertEquals("false", body["is_draft"]!!.jsonPrimitive.content) // sent although it is the default
        assertEquals("Checked", body["remarks"]!!.jsonPrimitive.content)
        assertEquals("5.00", body["head_discount_pct"]!!.jsonPrimitive.content)
        assertEquals("20219812", body["original_ref_no"]!!.jsonPrimitive.content)
        assertEquals("2026-11-18", body["original_ref_date"]!!.jsonPrimitive.content)
        assertEquals("Kolkata", body["WarehouseAddress"]!!.jsonObject["name"]!!.jsonPrimitive.content)
        assertEquals("19AACCL8907C2ZH", body["WarehouseAddress"]!!.jsonObject["gstin"]!!.jsonPrimitive.content)

        val line = body["lines"]!!.jsonArray[0].jsonObject
        assertEquals("101", line["return_item_id"]!!.jsonPrimitive.content)
        assertEquals("500.00", line["price"]!!.jsonPrimitive.content)
        assertEquals("0", line["item_discount_pct"]!!.jsonPrimitive.content)
        assertEquals("Noida", line["warehouse_location"]!!.jsonPrimitive.content)
        assertEquals("131-N", line["sap_location_code"]!!.jsonPrimitive.content)
        assertEquals("IGST18", line["tax_code"]!!.jsonPrimitive.content)

        val added = body["added_items"]!!.jsonArray[0].jsonObject
        assertEquals("16013", added["item_code"]!!.jsonPrimitive.content)
        assertEquals("100.00", added["unit_price"]!!.jsonPrimitive.content)
        assertEquals("100.00", added["price"]!!.jsonPrimitive.content)
        assertEquals("MRPRATE", added["priceType"]!!.jsonPrimitive.content)
        assertEquals("Packed Return", added["condition_name"]!!.jsonPrimitive.content)
        assertEquals("QTR", added["mfg_type"]!!.jsonPrimitive.content)
        assertEquals("1", added["mfg_quarter"]!!.jsonPrimitive.content)
        assertFalse("mfg_month" in added)
        assertEquals("YES", added["warranty_status"]!!.jsonPrimitive.content)
        assertEquals("IGST18", added["tax_code"]!!.jsonPrimitive.content)
    }

    @Test
    fun `the review goes to the endpoint`() = runTest {
        val api = mockk<ReturnsApi>()
        coEvery { api.accountsReview(any(), any()) } returns JsonNull
        val repo = DliRepositoryImpl(api, json, Clock.systemUTC(), mockk(relaxed = true), Dispatchers.Unconfined)

        assertTrue(repo.submitAccountsReview(55, input) is AppResult.Success)
        coVerify { api.accountsReview(55, input.toRequest()) }
    }
}

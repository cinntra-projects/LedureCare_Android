package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.audit.domain.MfgType
import com.cinntra.ledurecare.feature.audit.domain.Product
import com.cinntra.ledurecare.feature.reports.domain.WarehouseAddedInput
import com.cinntra.ledurecare.feature.reports.domain.WarehouseAuditInput
import com.cinntra.ledurecare.feature.reports.domain.WarehouseItemInput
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

class WarehouseAuditRequestTest {

    private val json = NetworkModule.provideJson()

    private val input = WarehouseAuditInput(
        mrn = 234567854L,
        items = listOf(
            WarehouseItemInput(20, 3, "", "", MfgType.Quarter, 1, 2026, "Packed Return"),
            WarehouseItemInput(21, 3, "short", "Short quantity", MfgType.Month, 7, 2026, ""),
        ),
        added = listOf(
            WarehouseAddedInput(
                Product("30653FG", "12W Air Downlight Black (N.W.)", unitPrice = "480.00", discount = "45.0", hsn = "9405.40.90",
                    uom = "PCS", gst = "18", taxCode = "", priceType = "MRPRATE"),
                567, MfgType.Quarter, 1, 2026, true, "Used", "test", "test",
            ),
        ),
        remarks = "test remarks",
    )

    @Test
    fun `the request has the keys of the warehouse audit endpoint`() {
        val body = json.parseToJsonElement(json.encodeToString(WarehouseAuditRequest.serializer(), input.toRequest())).jsonObject

        assertEquals("234567854", body["mrn_no"]!!.jsonPrimitive.content)
        assertEquals("test remarks", body["remarks"]!!.jsonPrimitive.content)

        val first = body["items"]!!.jsonArray[0].jsonObject
        assertEquals("20", first["id"]!!.jsonPrimitive.content)
        assertEquals("true", first["is_checked"]!!.jsonPrimitive.content)
        assertEquals("3", first["received_qty"]!!.jsonPrimitive.content)
        assertEquals("QTR", first["received_mfg_type"]!!.jsonPrimitive.content)
        assertEquals("1", first["received_mfg_quarter"]!!.jsonPrimitive.content)
        assertFalse("received_mfg_month" in first)
        assertEquals("Packed Return", first["received_condition_name"]!!.jsonPrimitive.content)
        assertEquals("", first["mismatch_remarks"]!!.jsonPrimitive.content)
        assertFalse("issue_nature" in first) // empty, so left out

        val second = body["items"]!!.jsonArray[1].jsonObject
        assertEquals("MONTH", second["received_mfg_type"]!!.jsonPrimitive.content)
        assertEquals("7", second["received_mfg_month"]!!.jsonPrimitive.content)
        assertEquals("Short quantity", second["issue_nature"]!!.jsonPrimitive.content)

        val added = body["added_items"]!!.jsonArray[0].jsonObject
        assertEquals("30653FG", added["item_code"]!!.jsonPrimitive.content)
        assertEquals("MRPRATE", added["priceType"]!!.jsonPrimitive.content)
        assertEquals("YES", added["warranty_status"]!!.jsonPrimitive.content)
        assertEquals("45.0", added["item_discount"]!!.jsonPrimitive.content)
        assertEquals("567", added["qty"]!!.jsonPrimitive.content)
        assertEquals("Used", added["condition_name"]!!.jsonPrimitive.content)
        assertEquals("Used", added["received_condition_name"]!!.jsonPrimitive.content)
        assertEquals("QTR", added["mfg_type"]!!.jsonPrimitive.content)
        assertEquals("1", added["mfg_quarter"]!!.jsonPrimitive.content)
    }

    @Test
    fun `the check goes to the endpoint and, without proofs, no upload is made`() = runTest {
        val api = mockk<ReturnsApi>()
        coEvery { api.warehouseAudit(any(), any()) } returns JsonNull
        val repo = DliRepositoryImpl(api, json, Clock.systemUTC(), mockk(relaxed = true), Dispatchers.Unconfined)

        assertTrue(repo.submitWarehouseAudit(27, input) is AppResult.Success)
        coVerify { api.warehouseAudit(27, input.toRequest()) }
        coVerify(exactly = 0) { api.addAttachments(any(), any()) }
    }
}

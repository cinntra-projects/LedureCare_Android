package com.cinntra.ledurecare.feature.audit.data

import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.audit.domain.AuditDraft
import com.cinntra.ledurecare.feature.audit.domain.AuditItem
import com.cinntra.ledurecare.feature.audit.domain.MfgType
import com.cinntra.ledurecare.feature.audit.domain.WarrantyStatus
import com.cinntra.ledurecare.feature.dealers.data.toDealerDetails
import com.cinntra.ledurecare.feature.dealers.domain.Dealer
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** Follows the two discounts from the business-partner answers to the request a service engineer's audit sends. */
class DiscountFlowTest {

    private val json = NetworkModule.provideJson()

    private fun MultipartBody.Part.name() = Regex("name=\"([^\"]*)\"").find(headers!!["Content-Disposition"]!!)!!.groupValues[1]
    private fun MultipartBody.Part.text() = Buffer().also { body.writeTo(it) }.readUtf8()

    @Test
    fun `the dealer's DiscountPercent goes in the header and each item's discount follows its price type`() {
        // businesspartner/one: the dealer, with its DiscountPercent.
        val dealer = json.parseToJsonElement(
            """{"data": [{"CardCode": "6224", "DiscountPercent": 7.5, "BPAddresses": [{"AddressType": "bo_BillTo", "State": "HR"}]}]}"""
        ).toDealerDetails(json, Dealer("6224", "Arora", "6224", "Jhajjar"))!!

        // item/bp_order_items: one MRP-rate item with a special discount, and one flat-rate item.
        val products = json.parseToJsonElement(
            """{"data": [
                {"ItemCode": "M1", "ItemName": "Mrp item", "PriceType": "MRPRATE", "Discount": "0.0", "U_UTL_DLRD": "20", "U_UTL_SPCL": "10"},
                {"ItemCode": "F1", "ItemName": "Flat item", "PriceType": "FLATRATE", "Discount": "0.0", "U_CIS_AD": "15"}]}"""
        ).toProducts(json)

        val items = products.mapIndexed { i, p ->
            AuditItem(i + 1L, p, 1, 1, 0, 1, MfgType.Quarter, 1, 2026, "Used", WarrantyStatus.InWarranty, "")
        }
        val draft = AuditDraft(
            dealer = dealer, address = "a", customerCode = "6224", salesPerson = "s", inspectionDate = LocalDate.of(2026, 12, 18),
            totalBox = 1, totalQty = 2, items = items, warehouse = null, notes = "", files = emptyList(),
        )

        val parts = draft.toCreateParts(json) { "x".toRequestBody() }

        assertEquals("7.5", parts.first { it.name() == "DiscountPercent" }.text())
        val sent = json.parseToJsonElement(parts.first { it.name() == "items" }.text())
        val discounts = (sent as kotlinx.serialization.json.JsonArray).map { it.jsonObject["item_discount"]!!.jsonPrimitive.content }
        assertEquals(listOf("28", "15"), discounts) // MRP: 100 -> 80 -> 72 is 28% off; flat rate: U_CIS_AD
    }
}

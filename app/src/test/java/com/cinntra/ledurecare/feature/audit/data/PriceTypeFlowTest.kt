package com.cinntra.ledurecare.feature.audit.data

import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.audit.domain.MfgType
import com.cinntra.ledurecare.feature.audit.domain.Product
import com.cinntra.ledurecare.feature.reports.data.AccountsReviewRequest
import com.cinntra.ledurecare.feature.reports.data.ReturnItemDto
import com.cinntra.ledurecare.feature.reports.data.WarehouseAuditRequest
import com.cinntra.ledurecare.feature.reports.data.toRequest
import com.cinntra.ledurecare.feature.reports.domain.AccountsAddedInput
import com.cinntra.ledurecare.feature.reports.domain.AccountsReviewInput
import com.cinntra.ledurecare.feature.reports.domain.WarehouseAddedInput
import com.cinntra.ledurecare.feature.reports.domain.WarehouseAuditInput
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** The PriceType of an item from the item search goes out with the item in every flow that adds one. */
class PriceTypeFlowTest {

    private val json = NetworkModule.provideJson()
    private val product = Product("16013", "Crates", priceType = "MRPRATE")

    @Test
    fun `an item added in the service engineer's audit sends priceType`() {
        val item = com.cinntra.ledurecare.feature.audit.domain.AuditItem(
            1, product, 1, 1, 0, 1, MfgType.Quarter, 1, 2026, "Used",
            com.cinntra.ledurecare.feature.audit.domain.WarrantyStatus.InWarranty, "",
        )
        assertEquals("MRPRATE", item.toCreateDto().priceType)
    }

    @Test
    fun `an item added by the warehouse sends priceType`() {
        val added = WarehouseAddedInput(product, 1, MfgType.Quarter, 1, 2026, true, "Used", "", "")
        val request = WarehouseAuditInput(123, emptyList(), listOf(added), "").toRequest()
        assertEquals("MRPRATE", request.addedItems.single().priceType)
    }

    @Test
    fun `an item added by accounts sends priceType`() {
        val added = AccountsAddedInput(
            WarehouseAddedInput(product, 1, MfgType.Quarter, 1, 2026, true, "Used", "", ""),
            qty = 1, price = "100", discountPercent = "0", sapLocationCode = "131-N", taxCode = "IGST18",
        )
        val request = AccountsReviewInput("R1", LocalDate.of(2026, 12, 18), "0", "", null, "Noida", emptyList(), listOf(added)).toRequest()
        assertEquals("MRPRATE", request.addedItems.single().priceType)
    }

    @Test
    fun `editing keeps the PriceType of an existing item, which the detail answer spells priceType`() {
        val dto = json.decodeFromString(
            ReturnItemDto.serializer(),
            """{"id": 1, "item_code": "X", "item_name": "x", "qty": 1, "priceType": "FLATRATE", "mfg_type": "QTR", "mfg_quarter": 1, "mfg_year": 2026}""",
        )
        assertEquals("FLATRATE", dto.toAuditItem(1L, 2026).product.priceType)
        // The capitalised spelling is read too.
        val capital = json.decodeFromString(ReturnItemDto.serializer(), """{"id": 1, "PriceType": "MRPRATE", "qty": 1}""")
        assertEquals("MRPRATE", capital.toAuditItem(1L, 2026).product.priceType)
    }

    @Test
    fun `the item search gives PriceType and the items array carries it under the key priceType`() {
        val item = com.cinntra.ledurecare.feature.audit.domain.AuditItem(
            1, product, 1, 1, 0, 1, MfgType.Quarter, 1, 2026, "Used",
            com.cinntra.ledurecare.feature.audit.domain.WarrantyStatus.InWarranty, "",
        )
        val body = json.encodeToString(CreateItemDto.serializer(), item.toCreateDto())
        val sent = json.parseToJsonElement(body) as kotlinx.serialization.json.JsonObject
        assertEquals("MRPRATE", (sent["priceType"] as kotlinx.serialization.json.JsonPrimitive).content)
        assertEquals(false, "PriceType" in sent) // not the capitalised key
    }
}

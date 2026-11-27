package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.reports.domain.ReturnStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class CoordinatorDetailMappingTest {

    private val json = NetworkModule.provideJson()

    /** A trimmed copy of a real `api/returns/61/` answer for a DLI waiting at the service coordinator. */
    private val answer = """
        {"id": 61, "dli_no": "6235112626", "dealer_code": "6235", "dealer_name": "OPG Convertors LLP",
         "customer_code": "6235", "address": "Plot No. 69 Phase-5 Sector-53, Kundli, Sonipat, HR, 131018",
         "sales_person": "Umang", "bp_code": "6235", "audit_date": "2026-11-26", "inspection_date": "2026-11-26",
         "status": "coord", "total_qty": 1, "total_box": 1, "created_at": "2026-11-26T13:14:17.839171+05:30",
         "items": [{"item_code": "16908", "item_name": "LED Driver 5Amp 24V (SMPS, Cabinet)", "priceType": "",
           "qty": 1, "approved": 1, "rejected": 0, "total_approved": 1, "condition_name": "Packed Return",
           "mfg_type": "QTR", "mfg_month": null, "mfg_quarter": 1, "mfg_year": 2026, "remarks": "",
           "warranty_status": "IN_WARRANTY", "warranty_remarks": ""},
          {"item_code": "X1", "item_name": "Month item", "qty": 2, "total_approved": 2, "condition_name": "Defective",
           "mfg_type": "MONTH", "mfg_month": 7, "mfg_year": 2018, "remarks": "old",
           "warranty_status": "OUT_OF_WARRANTY", "warranty_remarks": "special"}]}
    """.trimIndent()

    @Test
    fun `the detail carries what the coordinator's review shows`() {
        val dto = json.decodeFromString(ReturnDetailDto.serializer(), answer)
        val detail = dto.toDomain(json, emptyList(), "Service Engineer", LocalDate.of(2026, 11, 27))!!

        assertEquals(ReturnStatus.Coord, detail.status)
        assertEquals("Umang", detail.salesPerson)
        assertEquals("Plot No. 69 Phase-5 Sector-53, Kundli, Sonipat, HR, 131018", detail.address)
        assertEquals(LocalDate.of(2026, 11, 26), detail.inspectionDate)
        assertNotNull(detail.submittedAt)

        val first = detail.items[0]
        assertEquals("Q1-2026", first.mfgLabel)
        assertEquals(true, first.inWarranty)
        assertEquals("Packed Return", first.condition)
        assertEquals(1, first.totalApproved)

        val second = detail.items[1]
        assertEquals("Jul-2018", second.mfgLabel)
        assertEquals(false, second.inWarranty)
        assertEquals("special", second.remark) // out of warranty: the special remark
    }

    @Test
    fun `the dispatch and the delivery note of an in transit DLI are read`() {
        val dto = json.decodeFromString(
            ReturnDetailDto.serializer(),
            """{"id": 27, "status": "transit",
                "dispatch": {"lr_no": "LR123455", "transporter_name": "transport name", "pickup_date": "2026-11-27",
                             "remarks": "test remark", "attachments": [{"id": 5, "url": "/media/a.png", "original_name": "image.png", "content_type": "image/png"}]},
                "delivered": {"remarks": "", "delivered_at": null}}""",
        )
        val detail = dto.toDomain(json, emptyList(), null, LocalDate.of(2026, 11, 27))!!

        val dispatch = detail.dispatch!!
        assertEquals("LR123455", dispatch.lrNumber)
        assertEquals("transport name", dispatch.transporter)
        assertEquals(LocalDate.of(2026, 11, 27), dispatch.pickupDate)
        assertEquals("test remark", dispatch.remarks)
        assertEquals(1, dispatch.attachments.size)
        assertEquals("", detail.deliveryRemarks)
    }

    @Test
    fun `the dispatch date and the delivery note use the server's real keys`() {
        val dto = json.decodeFromString(
            ReturnDetailDto.serializer(),
            """{"id": 9, "status": "wh",
                "dispatch": {"lr_no": "35464ADADA", "dispatch_date": "2026-10-29", "transporter_name": "Vansh Transport",
                             "pickup_date": "2026-10-28", "remarks": "ok", "attachments": []},
                "delivered": {"remarks": "test", "delivered_at": "2026-11-27T10:39:45.575579Z"}}""",
        )
        val detail = dto.toDomain(json, emptyList(), null, LocalDate.of(2026, 11, 27))!!

        assertEquals(LocalDate.of(2026, 10, 29), detail.dispatch!!.date)
        assertEquals(LocalDate.of(2026, 10, 28), detail.dispatch!!.pickupDate)
        assertEquals("test", detail.deliveryRemarks)
    }
}

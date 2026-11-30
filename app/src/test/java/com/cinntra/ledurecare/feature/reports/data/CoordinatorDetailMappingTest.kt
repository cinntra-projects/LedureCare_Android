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

    @Test
    fun `the warehouse check is read from the receipt and the per item received fields`() {
        val dto = json.decodeFromString(
            ReturnDetailDto.serializer(),
            """{"id": 9, "status": "admin_approval",
                "items": [
                  {"id": 1, "item_code": "11357", "item_name": "200w Curvy Highbay", "qty": 1, "condition_name": "Transit Damage",
                   "mfg_type": "QTR", "mfg_quarter": 4, "mfg_year": 2025, "warranty_status": "IN_WARRANTY",
                   "is_checked": true, "received_qty": 245, "received_condition_name": "Used", "mismatch_remarks": "short", "issue_nature": "qty"},
                  {"id": 2, "item_code": "X9", "item_name": "Extra", "qty": 3, "is_added_by_warehouse": true, "received_qty": 3}],
                "warehouse_receipt": {"mrn_no": "215767", "received_at": "2026-11-30T06:19:00Z", "remarks": "nomode",
                                      "attachments": [{"id": 2, "url": "/media/a.png", "original_name": "mrn.png", "content_type": "image/png"}]}}""",
        )
        val check = dto.toDomain(json, emptyList(), null, LocalDate.of(2026, 11, 30))!!.warehouseCheck!!

        assertEquals("215767", check.mrn)
        assertEquals("nomode", check.remarks)
        assertEquals(1, check.attachments.size)
        assertNotNull(check.checkedAt)
        val first = check.items[0]
        assertEquals(true, first.checked)
        assertEquals("Q4-2025", first.mfgLabel)
        assertEquals(245, first.receivedQty)
        assertEquals("Used", first.receivedCondition)
        assertEquals("short", first.remark)
        val added = check.items[1]
        assertEquals(true, added.addedByWarehouse)
        assertEquals(null, added.auditQty) // not on the audit
    }

    @Test
    fun `a DLI without a warehouse receipt has no warehouse check`() {
        val dto = json.decodeFromString(ReturnDetailDto.serializer(), """{"id": 9, "status": "coord", "warehouse_receipt": null}""")
        assertEquals(null, dto.toDomain(json, emptyList(), null, LocalDate.of(2026, 11, 30))!!.warehouseCheck)
    }

    @Test
    fun `the admin decisions and the accounts review are read from a credit note DLI`() {
        val dto = json.decodeFromString(
            ReturnDetailDto.serializer(),
            """{"id": 23, "status": "cn",
                "tracker": [{"status": "acc", "state": "completed", "at": "2026-10-28T09:53:38Z", "changed_by": "Admin"},
                            {"status": "cn", "state": "current", "at": "2026-11-26T07:01:01.769015Z", "changed_by": "Accounts"}],
                "last_admin_decision": [{"decision": "APPROVED", "remarks": "", "decided_at": "2026-10-28T09:53:38.394422Z"},
                                        {"decision": "REJECTED", "remarks": "no", "decided_at": "2026-10-27T10:00:30Z"}],
                "accounts_review": {"head_discount_pct": 10.0, "subtotal": 864.0, "head_discount_amount": 86.4, "final_price": 777.6,
                  "lines": [{"return_item_id": 40, "item_code": "30653FG", "item_name": "12W Air Downlight Black (N.W.)", "audit_qty": 2,
                             "accepted_qty": 2, "qty": 2, "price": 480.0, "item_discount_pct": 10.0, "line_amount": 864.0, "amount": 864.0,
                             "warehouse_location": "patna", "sap_location_code": "133-P", "tax_code": "IGST0"}],
                  "is_draft": false, "remarks": "", "original_ref_no": "980809"}}""",
        )
        val detail = dto.toDomain(json, emptyList(), null, LocalDate.of(2026, 11, 30))!!

        assertEquals(listOf(true, false), detail.adminDecisions.map { it.approved })
        val review = detail.accountsReview!!
        assertEquals("Accounts", review.approvedBy) // from the credit-note step of the tracker
        assertNotNull(review.reviewedAt)
        assertEquals("777.6", review.finalPrice)
        assertEquals("10.0", review.headDiscountPercent)
        val line = review.lines.single()
        assertEquals("30653FG", line.code)
        assertEquals("2", line.acceptedQty)
        assertEquals("480.0", line.price)
        assertEquals("10.0", line.itemDiscountPercent)
        assertEquals("IGST0", line.taxCode)
        assertEquals("864.0", line.total)
        assertEquals("patna", line.warehouse)
    }
}

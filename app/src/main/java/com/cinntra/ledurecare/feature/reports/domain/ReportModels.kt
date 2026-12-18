package com.cinntra.ledurecare.feature.reports.domain

import java.time.LocalDate

/** Stages of a DLI (return) in pipeline order. [code] is the backend's `status` value. */
enum class ReturnStatus(val code: String) {
    Coord("coord"),
    Transit("transit"),
    Wh("wh"),
    AdminApproval("admin_approval"),
    Acc("acc"),
    Sap("sap"),
    Cn("cn"),

    /** Closed and settled. Not a backend status yet; only the static data uses it. */
    Completed("completed");

    /** 1-based step number shown on the stage cards. */
    val step: Int get() = ordinal + 1

    companion object {
        fun fromCode(code: String?): ReturnStatus? = entries.firstOrNull { it.code == code }
    }
}

/** Whether the DLI was pushed to SAP, as the list shows it: yes (green), no (red), or not available. */
enum class SapStatus { NotAvailable, Yes, No }

data class Dli(
    val id: Int,
    val dliNo: String,
    val dealerName: String,
    val bpCode: String,
    val status: ReturnStatus,
    val auditDate: LocalDate?,
    val itemsCount: Int,
    val daysInStage: Int,
    val isOverSla: Boolean,
    val auditedBy: String?,
    /** Days from audit to closure; only set for completed DLIs. */
    val turnaroundDays: Int? = null,
    /** The server says this DLI can still be edited (`is_editable`). */
    val isEditable: Boolean = false,
    val sapStatus: SapStatus = SapStatus.NotAvailable,
) {
    fun matches(query: String): Boolean = query.isBlank() ||
        dliNo.contains(query, ignoreCase = true) ||
        dealerName.contains(query, ignoreCase = true) ||
        bpCode.contains(query, ignoreCase = true)
}

data class StageSummary(
    val status: ReturnStatus,
    val count: Int,
    val oldestDays: Int,
    val avgDays: Int,
    /** Average days from audit to closure; only for the Completed stage. */
    val avgTurnaroundDays: Double? = null,
)

enum class AttachmentKind { Pdf, Image, Other }

data class Attachment(
    val id: Int,
    val name: String,
    val url: String,
    val kind: AttachmentKind,
    val isAuditForm: Boolean,
)

data class DliItem(
    val code: String,
    val name: String,
    val qty: Int,
    val approved: Int?,
    val rejected: Int?,
    val totalApproved: Int? = null,
    /** Manufacturing date as shown to people, e.g. "Q1-2026" or "Jul-2018". */
    val mfgLabel: String = "",
    /** null when the server did not say. */
    val inWarranty: Boolean? = null,
    val remark: String = "",
    val condition: String = "",
    /** The server's id of the item; the warehouse reports on each item by it. */
    val id: Int = 0,
    // What accounts billed for the item (shown in the accounts review).
    val billingQty: Int? = null,
    val unitPrice: String = "",
    val itemDiscount: String = "",
    val taxCode: String = "",
    val billingUnitPrice: String = "",
    val billingAmount: String = "",
    val hsn: String = "",
    val gst: String = "",
)

enum class StepState { Done, Current, Upcoming }

/** One row of the tracker. [status] is null for the first "Submitted by Service Engineer" row. */
data class TrackerStep(
    val status: ReturnStatus?,
    val state: StepState,
    val date: LocalDate?,
)

data class DliDetail(
    val id: Int,
    val dliNo: String,
    val dealerName: String,
    val status: ReturnStatus,
    val daysInStage: Int,
    val stageSince: LocalDate?,
    val isOverSla: Boolean,
    val customerCode: String,
    val auditedBy: String?,
    val auditDate: LocalDate?,
    val totalBox: Int,
    val totalQty: Int,
    val warehouse: String,
    val items: List<DliItem>,
    val attachments: List<Attachment>,
    val tracker: List<TrackerStep>,
    val address: String = "",
    val salesPerson: String = "",
    val inspectionDate: LocalDate? = null,
    /** When the DLI was submitted, in the device time zone. */
    val submittedAt: java.time.ZonedDateTime? = null,
    /** What the coordinator entered when the goods were sent; null before the dispatch. */
    val dispatch: DispatchInfo? = null,
    /** What the warehouse noted on delivery. */
    val deliveryRemarks: String = "",
    /** The warehouse's check of the material; null until the warehouse has submitted it. */
    val warehouseCheck: WarehouseCheckInfo? = null,
    /** The admin's earlier approve / reject decisions, latest first. */
    val adminDecisions: List<AdminDecision> = emptyList(),
    /** Where the goods went: the warehouse's address text. */
    val warehouseAddress: String = "",
    /** The warehouse's state, for the tax code: its corporate state, or its dispatch state if it has no corporate one. */
    val warehouseState: String = "",
    /** The warehouse's city (dispatch city first, else corporate city), for the SAP location code. */
    val warehouseCity: String = "",
    /** The warehouse object the accounts review sends back. */
    val warehouseSnapshot: WarehouseSnapshot? = null,
    /** Accounts' review of the amounts; null until accounts has submitted it. */
    val accountsReview: AccountsReview? = null,
)

/** One approve or reject decision of the admin. */
data class AdminDecision(
    val approved: Boolean,
    val remarks: String,
    val decidedAt: java.time.ZonedDateTime?,
)

/**
 * Accounts' review: the totals and a line per item (amounts are kept as the server's numbers, to be shown as money).
 * Who approved and when come from the credit-note step of the tracker.
 */
data class AccountsReview(
    val approvedBy: String,
    val reviewedAt: java.time.ZonedDateTime?,
    val subtotal: String,
    val headDiscountPercent: String,
    val headDiscountAmount: String,
    val finalPrice: String,
    val lines: List<AccountsLine>,
)

data class AccountsLine(
    val code: String,
    val name: String,
    val auditQty: String,
    val acceptedQty: String,
    val price: String,
    val itemDiscountPercent: String,
    val taxCode: String,
    val total: String,
    val warehouse: String,
)

/** What the warehouse recorded when it checked the material (the admin reviews it). */
data class WarehouseCheckInfo(
    val mrn: String,
    val checkedAt: java.time.ZonedDateTime?,
    val remarks: String,
    val attachments: List<Attachment>,
    val items: List<WarehouseCheckItem>,
)

/** One line of the warehouse check. [addedByWarehouse] marks material that was not on the audit. */
data class WarehouseCheckItem(
    val code: String,
    val name: String,
    val checked: Boolean,
    val auditQty: Int?,
    val mfgLabel: String,
    val condition: String,
    val inWarranty: Boolean?,
    val receivedQty: Int?,
    val receivedCondition: String,
    val remark: String,
    val issue: String,
    val addedByWarehouse: Boolean,
)

/** The dispatch of a DLI as the server stored it. */
data class DispatchInfo(
    val lrNumber: String,
    val transporter: String,
    val date: LocalDate?,
    val pickupDate: LocalDate?,
    val remarks: String,
    val attachments: List<Attachment>,
)

data class StatusChange(val toStatus: String, val date: LocalDate)

/** What the service coordinator enters when dispatching a DLI. [images] go up as dispatch attachments. */
data class DispatchInput(
    val transporter: String,
    val lrNumber: String,
    val pickupDate: LocalDate,
    val remarks: String,
    val images: List<com.cinntra.ledurecare.feature.audit.domain.AuditFile> = emptyList(),
)

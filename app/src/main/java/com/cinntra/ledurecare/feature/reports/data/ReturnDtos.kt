package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.feature.reports.domain.WarehouseSnapshot
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class ReturnListDto(
    val id: Int,
    @SerialName("dli_no") val dliNo: String? = null,
    @SerialName("dealer_name") val dealerName: String? = null,
    @SerialName("bp_code") val bpCode: String? = null,
    @SerialName("audit_date") val auditDate: String? = null,
    val status: String? = null,
    @SerialName("is_draft") val isDraft: Boolean = false,
    @SerialName("items_count") val itemsCount: Int = 0,
    @SerialName("status_changed_at") val statusChangedAt: String? = null,
    @SerialName("created_by_name") val createdByName: String? = null,
    val sla: JsonObject? = null,
    /** True while the DLI may still be changed by its service engineer. */
    @SerialName("is_editable") val isEditable: Boolean = false,
    /** `""` when unknown, otherwise a boolean (a boolean or its text on the wire). */
    @SerialName("sap_push_status") val sapPushStatus: kotlinx.serialization.json.JsonPrimitive? = null,
)

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class ReturnItemDto(
    val id: Int? = null,
    // What the warehouse recorded for this item.
    @SerialName("billing_qty") val billingQty: Int? = null,
    @SerialName("billing_unit_price") val billingUnitPrice: String? = null,
    @SerialName("billing_amount") val billingAmount: String? = null,
    @SerialName("is_checked") val isChecked: Boolean = false,
    @SerialName("is_added_by_warehouse") val isAddedByWarehouse: Boolean = false,
    @SerialName("received_qty") val receivedQty: Int? = null,
    @SerialName("received_condition_name") val receivedConditionName: String? = null,
    @SerialName("mismatch_remarks") val mismatchRemarks: String? = null,
    @SerialName("issue_nature") val issueNature: String? = null,
    @SerialName("item_code") val itemCode: String? = null,
    @SerialName("item_name") val itemName: String? = null,
    val qty: Int = 0,
    val approved: Int? = null,
    val rejected: Int? = null,
    // The rest is what the edit form needs.
    @SerialName("total_approved") val totalApproved: Int? = null,
    @SerialName("condition_name") val conditionName: String? = null,
    @SerialName("mfg_type") val mfgType: String? = null,
    @SerialName("mfg_month") val mfgMonth: Int? = null,
    @SerialName("mfg_quarter") val mfgQuarter: Int? = null,
    @SerialName("mfg_year") val mfgYear: Int? = null,
    val remarks: String? = null,
    @SerialName("warranty_status") val warrantyStatus: String? = null,
    @SerialName("warranty_remarks") val warrantyRemarks: String? = null,
    @SerialName("unit_price") val unitPrice: String? = null,
    @SerialName("item_discount") val itemDiscount: String? = null,
    @SerialName("hsn_code") val hsnCode: String? = null,
    val uom: String? = null,
    @SerialName("tax_code") val taxCode: String? = null,
    // The detail answer spells it `priceType`; the key this app sends is `PriceType`. Both are read.
    @SerialName("PriceType") @kotlinx.serialization.json.JsonNames("priceType") val priceType: kotlinx.serialization.json.JsonPrimitive? = null,
    val gst: String? = null,
)

@Serializable
data class AttachmentDto(
    val id: Int = 0,
    val url: String? = null,
    @SerialName("original_name") val originalName: String? = null,
    @SerialName("content_type") val contentType: String? = null,
    val stage: String? = null,
    @SerialName("uploaded_by_name") val uploadedByName: String? = null,
)

@Serializable
data class ReturnDetailDto(
    val id: Int,
    @SerialName("dli_no") val dliNo: String? = null,
    @SerialName("dealer_name") val dealerName: String? = null,
    @SerialName("bp_code") val bpCode: String? = null,
    @SerialName("customer_code") val customerCode: String? = null,
    @SerialName("dealer_code") val dealerCode: String? = null,
    val address: String? = null,
    @SerialName("sales_person") val salesPerson: String? = null,
    val zone: String? = null,
    val notes: String? = null,
    @SerialName("inspection_date") val inspectionDate: String? = null,
    @SerialName("audit_date") val auditDate: String? = null,
    val status: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("status_changed_at") val statusChangedAt: String? = null,
    @SerialName("total_qty") val totalQty: Int = 0,
    @SerialName("total_box") val totalBox: Int = 0,
    val warehouse: String? = null,
    val items: List<ReturnItemDto> = emptyList(),
    val photos: List<AttachmentDto> = emptyList(),
    /** Each stage with its state ("completed", "current", "waiting") and when it was entered. */
    val tracker: List<TrackerEntryDto> = emptyList(),
    /** The warehouse the goods go to. The plain `warehouse` text is often empty; this carries the name. */
    @SerialName("WarehouseAddress") val warehouseAddress: WarehouseAddressDto? = null,
    val dispatch: JsonObject? = null,
    val delivered: JsonObject? = null,
    @SerialName("warehouse_receipt") val warehouseReceipt: JsonObject? = null,
    @SerialName("warehouse_check") val warehouseCheck: JsonObject? = null,
    @SerialName("accounts_review") val accountsReview: JsonObject? = null,
    @SerialName("last_admin_decision") val lastAdminDecision: List<JsonObject> = emptyList(),
    val sla: JsonObject? = null,
)

/** One row of `tracker` in the detail answer. */
@Serializable
data class TrackerEntryDto(
    val status: String? = null,
    val state: String? = null,
    val at: String? = null,
    @SerialName("changed_by") val changedBy: String? = null,
)

@Serializable
data class WarehouseAddressDto(
    val id: Int? = null,
    val name: String? = null,
    @SerialName("corporate_city") val corporateCity: String? = null,
    @SerialName("corporate_state") val corporateState: String? = null,
    @SerialName("dispatch_address") val dispatchAddress: String? = null,
    @SerialName("dispatch_city") val dispatchCity: String? = null,
    @SerialName("dispatch_state") val dispatchState: String? = null,
    @SerialName("dispatch_pincode") val dispatchPincode: String? = null,
    @SerialName("dispatch_country") val dispatchCountry: String? = null,
    val gstin: String? = null,
    // A warehouse that came from SAP names its state like this instead.
    @SerialName("StateName") val stateName: String? = null,
    @SerialName("State") val state: String? = null,
)

/** The warehouse as the accounts review sends it back; null when the DLI has no warehouse. */
internal fun WarehouseAddressDto.toSnapshot(): WarehouseSnapshot? {
    val label = name?.trim().orEmpty()
    if (id == null && label.isEmpty()) return null
    return WarehouseSnapshot(
        id = id,
        name = label,
        dispatchAddress = dispatchAddress.orEmpty(),
        city = dispatchCity.orEmpty(),
        state = dispatchState.orEmpty(),
        pincode = dispatchPincode.orEmpty(),
        country = dispatchCountry.orEmpty(),
        gstin = gstin.orEmpty(),
    )
}

/** The warehouse's city, for its SAP location: the dispatch city, or the corporate city when there is none. */
internal fun WarehouseAddressDto.locationCity(): String =
    listOf(dispatchCity, corporateCity).firstNotNullOfOrNull { it?.trim()?.takeIf { c -> c.isNotEmpty() } }.orEmpty()

/** The warehouse's state: the corporate one if it has one, otherwise the dispatch state. */
internal fun WarehouseAddressDto.taxState(): String =
    listOf(corporateState, dispatchState, stateName, state).firstNotNullOfOrNull { it?.trim()?.takeIf { s -> s.isNotEmpty() } }.orEmpty()

/** The address text of a warehouse: its dispatch address with the city, state and pincode after it. */
internal fun WarehouseAddressDto.fullAddress(): String =
    listOfNotNull(dispatchAddress, dispatchCity, dispatchState, dispatchPincode).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")

/** Body of `POST api/returns/{id}/dispatch/`. */
@Serializable
data class DispatchRequest(
    @SerialName("lr_no") val lrNo: String,
    @SerialName("transporter_name") val transporterName: String,
    @SerialName("pickup_date") val pickupDate: String,
    val remarks: String = "",
)

/** Body of `POST api/returns/{id}/mark-delivered/`. */
@Serializable
data class MarkDeliveredRequest(val remarks: String = "")

/** Body of `POST api/returns/{id}/admin-decision/`: [action] is "approve" or "reject". */
@Serializable
data class AdminDecisionRequest(val action: String, val remarks: String)

package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.feature.audit.domain.MfgType
import com.cinntra.ledurecare.feature.reports.domain.WarehouseAuditInput
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Body of `POST api/returns/{id}/warehouse-audit/`. Required fields have no default, so they are always sent. */
@Serializable
data class WarehouseAuditRequest(
    @SerialName("mrn_no") val mrnNo: Long,
    val items: List<WarehouseItemDto>,
    @SerialName("added_items") val addedItems: List<WarehouseAddedDto>,
    val remarks: String,
)

@Serializable
data class WarehouseItemDto(
    val id: Int,
    @SerialName("is_checked") val isChecked: Boolean,
    @SerialName("received_qty") val receivedQty: Int,
    @SerialName("mismatch_remarks") val mismatchRemarks: String,
    @SerialName("received_mfg_type") val receivedMfgType: String,
    @SerialName("received_mfg_month") val receivedMfgMonth: Int? = null,
    @SerialName("received_mfg_quarter") val receivedMfgQuarter: Int? = null,
    @SerialName("received_mfg_year") val receivedMfgYear: Int,
    @SerialName("received_condition_name") val receivedConditionName: String,
    @SerialName("issue_nature") val issueNature: String? = null,
)

@Serializable
data class WarehouseAddedDto(
    @SerialName("item_code") val itemCode: String,
    @SerialName("item_name") val itemName: String,
    @SerialName("unit_price") val unitPrice: String? = null,
    @SerialName("hsn_code") val hsnCode: String? = null,
    val uom: String? = null,
    @SerialName("tax_code") val taxCode: String? = null,
    @SerialName("item_discount") val itemDiscount: Double? = null,
    val gst: String? = null,
    @SerialName("priceType") val priceType: String? = null,
    val qty: Int,
    @SerialName("condition_name") val conditionName: String,
    @SerialName("warranty_status") val warrantyStatus: String,
    val remarks: String,
    @SerialName("received_condition_name") val receivedConditionName: String,
    @SerialName("issue_nature") val issueNature: String,
    @SerialName("mfg_type") val mfgType: String,
    @SerialName("mfg_month") val mfgMonth: Int? = null,
    @SerialName("mfg_quarter") val mfgQuarter: Int? = null,
    @SerialName("mfg_year") val mfgYear: Int,
)

private fun MfgType.wire() = if (this == MfgType.Quarter) "QTR" else "MONTH"

/** The request body for a warehouse check. `warranty_status` of an added item is "YES" or "NO", as the web sends it. */
internal fun WarehouseAuditInput.toRequest() = WarehouseAuditRequest(
    mrnNo = mrn,
    items = items.map {
        val quarter = it.mfgType == MfgType.Quarter
        WarehouseItemDto(
            id = it.id,
            isChecked = true,
            receivedQty = it.receivedQty,
            mismatchRemarks = it.remark,
            receivedMfgType = it.mfgType.wire(),
            receivedMfgMonth = it.mfgPeriod.takeIf { !quarter },
            receivedMfgQuarter = it.mfgPeriod.takeIf { quarter },
            receivedMfgYear = it.mfgYear,
            receivedConditionName = it.condition,
            issueNature = it.issue.takeIf { issue -> issue.isNotBlank() },
        )
    },
    addedItems = added.map {
        val quarter = it.mfgType == MfgType.Quarter
        WarehouseAddedDto(
            itemCode = it.product.code,
            itemName = it.product.name,
            unitPrice = it.product.unitPrice,
            hsnCode = it.product.hsn,
            uom = it.product.uom,
            taxCode = it.product.taxCode,
            itemDiscount = it.product.discount?.toDoubleOrNull(),
            gst = it.product.gst,
            priceType = it.product.priceType,
            qty = it.qty,
            conditionName = it.condition,
            warrantyStatus = if (it.inWarranty) "YES" else "NO",
            remarks = it.remark,
            receivedConditionName = it.condition,
            issueNature = it.issue,
            mfgType = it.mfgType.wire(),
            mfgMonth = it.mfgPeriod.takeIf { !quarter },
            mfgQuarter = it.mfgPeriod.takeIf { quarter },
            mfgYear = it.mfgYear,
        )
    },
    remarks = remarks,
)

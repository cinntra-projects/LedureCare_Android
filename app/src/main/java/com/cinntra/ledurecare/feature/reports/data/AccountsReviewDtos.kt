package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.feature.audit.domain.MfgType
import com.cinntra.ledurecare.feature.reports.domain.AccountsReviewInput
import com.cinntra.ledurecare.feature.reports.domain.WarehouseSnapshot
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.math.RoundingMode

/** Body of `POST api/returns/{id}/accounts-review/`. `final_price` is left null: the server works it out. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class AccountsReviewRequest(
    @EncodeDefault @SerialName("is_draft") val isDraft: Boolean = false,
    val remarks: String,
    @SerialName("head_discount_pct") val headDiscountPct: String,
    @SerialName("original_ref_no") val originalRefNo: String,
    @SerialName("original_ref_date") val originalRefDate: String,
    @SerialName("WarehouseAddress") val warehouseAddress: AccountsWarehouseDto? = null,
    val lines: List<AccountsLineDto>,
    @SerialName("added_items") val addedItems: List<AccountsAddedDto>,
)

@Serializable
data class AccountsWarehouseDto(
    val id: Int? = null,
    val name: String,
    @SerialName("dispatch_address") val dispatchAddress: String,
    @SerialName("dispatch_city") val dispatchCity: String,
    @SerialName("dispatch_state") val dispatchState: String,
    @SerialName("dispatch_pincode") val dispatchPincode: String,
    @SerialName("dispatch_country") val dispatchCountry: String,
    val gstin: String,
)

@Serializable
data class AccountsLineDto(
    @SerialName("return_item_id") val returnItemId: Int,
    val qty: Int,
    val price: String,
    @SerialName("item_discount_pct") val itemDiscountPct: String,
    @SerialName("warehouse_location") val warehouseLocation: String,
    @SerialName("sap_location_code") val sapLocationCode: String,
    @SerialName("tax_code") val taxCode: String,
)

@Serializable
data class AccountsAddedDto(
    @SerialName("item_code") val itemCode: String,
    @SerialName("item_name") val itemName: String,
    @SerialName("unit_price") val unitPrice: String,
    val price: String,
    val qty: Int,
    @SerialName("item_discount_pct") val itemDiscountPct: String,
    @SerialName("hsn_code") val hsnCode: String? = null,
    val uom: String? = null,
    val gst: String? = null,
    @SerialName("priceType") val priceType: String? = null,
    @SerialName("condition_name") val conditionName: String,
    @SerialName("mfg_type") val mfgType: String,
    @SerialName("mfg_month") val mfgMonth: Int? = null,
    @SerialName("mfg_quarter") val mfgQuarter: Int? = null,
    @SerialName("mfg_year") val mfgYear: Int,
    @SerialName("warranty_status") val warrantyStatus: String,
    val remarks: String,
    @SerialName("warehouse_location") val warehouseLocation: String,
    @SerialName("sap_location_code") val sapLocationCode: String,
    @SerialName("tax_code") val taxCode: String,
)

/** "500" as "500.00"; empty or not a number as "0.00". */
internal fun String.twoDecimals(): String =
    (toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP).toPlainString()

private fun WarehouseSnapshot.toDto() = AccountsWarehouseDto(
    id = id,
    name = name,
    dispatchAddress = dispatchAddress,
    dispatchCity = city,
    dispatchState = state,
    dispatchPincode = pincode,
    dispatchCountry = country,
    gstin = gstin,
)

internal fun AccountsReviewInput.toRequest() = AccountsReviewRequest(
    remarks = remarks.trim(),
    headDiscountPct = headDiscountPercent.twoDecimals(),
    originalRefNo = refNo.trim(),
    originalRefDate = refDate.toString(),
    warehouseAddress = warehouse?.toDto(),
    lines = lines.map {
        AccountsLineDto(
            returnItemId = it.itemId,
            qty = it.qty,
            price = it.price.twoDecimals(),
            itemDiscountPct = it.discountPercent.ifBlank { "0" },
            warehouseLocation = warehouseName,
            sapLocationCode = it.sapLocationCode,
            taxCode = it.taxCode,
        )
    },
    addedItems = added.map {
        val quarter = it.item.mfgType == MfgType.Quarter
        AccountsAddedDto(
            itemCode = it.item.product.code,
            itemName = it.item.product.name,
            unitPrice = it.price.twoDecimals(),
            price = it.price.twoDecimals(),
            qty = it.qty,
            itemDiscountPct = it.discountPercent.ifBlank { "0" },
            hsnCode = it.item.product.hsn,
            uom = it.item.product.uom,
            gst = it.item.product.gst,
            priceType = it.item.product.priceType,
            conditionName = it.item.condition,
            mfgType = if (quarter) "QTR" else "MONTH",
            mfgMonth = it.item.mfgPeriod.takeIf { !quarter },
            mfgQuarter = it.item.mfgPeriod.takeIf { quarter },
            mfgYear = it.item.mfgYear,
            warrantyStatus = if (it.item.inWarranty) "YES" else "NO",
            remarks = it.item.remark,
            warehouseLocation = warehouseName,
            sapLocationCode = it.sapLocationCode,
            taxCode = it.taxCode,
        )
    },
)

package com.cinntra.ledurecare.feature.reports.domain

import java.time.LocalDate

/** The DLI's warehouse as the accounts review sends it back (`WarehouseAddress`). */
data class WarehouseSnapshot(
    val id: Int?,
    val name: String,
    val dispatchAddress: String,
    val city: String,
    val state: String,
    val pincode: String,
    val country: String,
    val gstin: String,
)

/** One of the DLI's own items as accounts reviewed it. Prices and the discount are kept as typed. */
data class AccountsLineInput(
    val itemId: Int,
    val qty: Int,
    val price: String,
    val discountPercent: String,
    val sapLocationCode: String,
    val taxCode: String,
)

/** An item accounts added to the review. [item] holds what was entered in the Add item dialog. */
data class AccountsAddedInput(
    val item: WarehouseAddedInput,
    val qty: Int,
    val price: String,
    val discountPercent: String,
    val sapLocationCode: String,
    val taxCode: String,
)

/** The accounts review as sent to the server. */
data class AccountsReviewInput(
    val refNo: String,
    val refDate: LocalDate,
    val headDiscountPercent: String,
    val remarks: String,
    val warehouse: WarehouseSnapshot?,
    /** The name of the DLI's warehouse, sent as `warehouse_location` on every line. */
    val warehouseName: String,
    val lines: List<AccountsLineInput>,
    val added: List<AccountsAddedInput>,
)

package com.cinntra.ledurecare.feature.reports.domain

import com.cinntra.ledurecare.core.common.AppResult
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import javax.inject.Inject

/** A SAP warehouse location an accounts review can book an item to ("Whse_SAP LOC"). */
data class SapLocation(val code: String, val name: String, val city: String) {
    /** What the dropdown shows: the name with its code, as names repeat across cities. */
    val label: String get() = "$name ($code)"
}

interface SapLocationRepository {
    suspend fun getLocations(): AppResult<List<SapLocation>>
}

class GetSapLocationsUseCase @Inject constructor(private val repository: SapLocationRepository) {
    suspend operator fun invoke(): AppResult<List<SapLocation>> = repository.getLocations()
}

/** One line of the accounts review form: quantity, price and discount are editable, the location is required. */
data class AccountsLineForm(
    val qty: String,
    val price: String,
    val discountPercent: String,
    val locationCode: String? = null,
    /** CGST or IGST with the rate, worked out from the warehouse state and the dealer's Bill To state. */
    val taxCode: String = "",
    /** What accounts entered when adding the item (product, condition, MFG date and so on); null for the DLI's own items. */
    val added: WarehouseAddedInput? = null,
) {
    /** The line's total: quantity × price, less the item discount; 0 while a field is empty. */
    val total: BigDecimal
        get() {
            val q = qty.toBigDecimalOrNull() ?: return BigDecimal.ZERO
            val p = price.toBigDecimalOrNull() ?: return BigDecimal.ZERO
            val d = discountPercent.toBigDecimalOrNull() ?: BigDecimal.ZERO
            return (q * p * (BigDecimal(100) - d)).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        }
}

/** The accounts review form of a DLI at accounts: invoice reference, the lines, the head discount and remarks. */
data class AccountsForm(
    val refNo: String = "",
    val refDate: LocalDate? = null,
    val lines: List<AccountsLineForm> = emptyList(),
    val headDiscountPercent: String = "",
    val remarks: String = "",
) {
    val subtotal: BigDecimal get() = lines.fold(BigDecimal.ZERO) { sum, line -> sum + line.total }

    val headDiscountAmount: BigDecimal
        get() = (subtotal * (headDiscountPercent.toBigDecimalOrNull() ?: BigDecimal.ZERO))
            .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)

    val finalPrice: BigDecimal get() = subtotal - headDiscountAmount

    /** Everything the web marks as required is filled in: the invoice reference, its date and a location for each line. */
    val isComplete: Boolean
        get() = refNo.isNotBlank() && refDate != null && lines.isNotEmpty() && lines.all { it.locationCode != null }
}

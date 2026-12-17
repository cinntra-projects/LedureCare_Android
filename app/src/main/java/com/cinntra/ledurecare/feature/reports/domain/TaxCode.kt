package com.cinntra.ledurecare.feature.reports.domain

import com.cinntra.ledurecare.core.common.AppResult
import javax.inject.Inject

/** What the business-partner server says about how a dealer is billed. */
data class DealerBilling(
    /** The state of the dealer's Bill To address, or null when it has none. */
    val billToState: String?,
    /** The dealer's `DiscountPercent`, or null when there is none; the accounts review starts its head discount from it. */
    val discountPercent: String?,
)

interface BillToStateRepository {
    suspend fun billing(cardCode: String): AppResult<DealerBilling>
}

class GetDealerBillingUseCase @Inject constructor(private val repository: BillToStateRepository) {
    suspend operator fun invoke(cardCode: String): AppResult<DealerBilling> = repository.billing(cardCode)
}

/**
 * The tax code of an item: goods sent within one state carry CGST and SGST ("CGST"), goods sent across states
 * carry IGST. The rate follows (`CGST18`, `IGST18`); a missing rate counts as 0, as `IGST0` does on the web.
 * Null while either state is not known.
 */
fun taxCodeFor(warehouseState: String, billToState: String?, gst: String): String? {
    if (warehouseState.isBlank() || billToState.isNullOrBlank()) return null
    val prefix = if (sameState(warehouseState, billToState)) "CGST" else "IGST"
    val rate = gst.trim().toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString() ?: "0"
    return prefix + rate
}

/** Two state names or codes are the same state: "Haryana", "HR" and "hr" all match each other. */
fun sameState(a: String, b: String): Boolean = canonicalState(a) == canonicalState(b)

private fun canonicalState(value: String): String {
    val key = value.trim().lowercase().replace(Regex("\\s+"), " ")
    return StateAliases[key] ?: key
}

/**
 * State names and the codes they go by. The business-partner server uses SAP's codes, which are not always the
 * postal ones (Bihar is "BH", not "BR"), so every code seen is listed; anything unknown is compared as it is.
 */
private val StateAliases: Map<String, String> = buildMap {
    fun state(name: String, vararg codes: String) {
        put(name.lowercase(), name.lowercase())
        codes.forEach { put(it.lowercase(), name.lowercase()) }
    }
    state("Andaman and Nicobar Islands", "AN")
    state("Andhra Pradesh", "AP")
    state("Arunachal Pradesh", "AR")
    state("Assam", "AS")
    state("Bihar", "BR", "BH")
    state("Chandigarh", "CH")
    state("Chhattisgarh", "CG", "CT")
    state("Dadra and Nagar Haveli and Daman and Diu", "DD", "DN", "DH")
    state("Delhi", "DL")
    state("Goa", "GA")
    state("Gujarat", "GJ")
    state("Haryana", "HR")
    state("Himachal Pradesh", "HP")
    state("Jammu and Kashmir", "JK")
    state("Jharkhand", "JH")
    state("Karnataka", "KA")
    state("Kerala", "KL")
    state("Ladakh", "LA")
    state("Lakshadweep", "LD")
    state("Madhya Pradesh", "MP")
    state("Maharashtra", "MH")
    state("Manipur", "MN")
    state("Meghalaya", "ML")
    state("Mizoram", "MZ")
    state("Nagaland", "NL")
    state("Odisha", "OD", "OR")
    state("Puducherry", "PY")
    state("Punjab", "PB")
    state("Rajasthan", "RJ")
    state("Sikkim", "SK")
    state("Tamil Nadu", "TN")
    state("Telangana", "TS", "TG", "TL")
    state("Tripura", "TR")
    state("Uttar Pradesh", "UP")
    state("Uttarakhand", "UK", "UA")
    state("West Bengal", "WB")
}

private val LocationSuffix = mapOf(
    "noida" to "N", "jaipur" to "J", "patna" to "P", "pune" to "M", "kolkata" to "K", "lucknow" to "L",
)

private val ConditionCode = mapOf(
    "defective" to "131", "out of warranty" to "132", "packed" to "133", "used" to "134",
)

/**
 * The SAP warehouse code an item is booked to, as the web builds it: the condition's number, a dash and the
 * letter of the warehouse's city (`131-P` for a defective item at Patna). The condition is matched on its text,
 * so "Packed Return" counts as "packed". Null when the city or the condition has no code, so the user chooses.
 */
fun sapLocationCode(city: String, condition: String): String? {
    val suffix = LocationSuffix[city.trim().lowercase()] ?: return null
    val text = condition.trim().lowercase()
    val code = ConditionCode.entries.firstOrNull { text.contains(it.key) }?.value ?: return null
    return "$code-$suffix"
}

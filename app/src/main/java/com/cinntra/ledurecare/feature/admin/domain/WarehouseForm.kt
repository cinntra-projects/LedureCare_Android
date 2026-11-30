package com.cinntra.ledurecare.feature.admin.domain

/** What the Add warehouse form collects: contact and tax details, an optional corporate address and the dispatch address. */
data class WarehouseForm(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val pan: String = "",
    val gstin: String = "",
    val cin: String = "",
    val corporateAddress: String = "",
    val corporateCity: String = "",
    val corporateState: String = "",
    val corporatePincode: String = "",
    val corporateCountry: String = "India",
    val dispatchAddress: String = "",
    val dispatchCity: String = "",
    val dispatchState: String = "",
    val dispatchPincode: String = "",
    val dispatchCountry: String = "India",
) {
    /** The fields that are required, by their [WarehouseField]; empty when the form can be saved. */
    fun missing(): Set<WarehouseField> = buildSet {
        if (name.isBlank()) add(WarehouseField.Name)
        if (!email.trim().matches(EMAIL)) add(WarehouseField.Email)
        if (phone.isBlank()) add(WarehouseField.Phone)
        if (dispatchAddress.isBlank()) add(WarehouseField.DispatchAddress)
        if (dispatchCity.isBlank()) add(WarehouseField.DispatchCity)
        if (dispatchState.isBlank()) add(WarehouseField.DispatchState)
        if (dispatchPincode.isBlank()) add(WarehouseField.DispatchPincode)
    }

    private companion object {
        val EMAIL = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")
    }
}

enum class WarehouseField { Name, Email, Phone, DispatchAddress, DispatchCity, DispatchState, DispatchPincode }

/** The states and union territories of India, for the state dropdowns. */
val IndianStates = listOf(
    "Andaman and Nicobar Islands", "Andhra Pradesh", "Arunachal Pradesh", "Assam", "Bihar", "Chandigarh", "Chhattisgarh",
    "Dadra and Nagar Haveli and Daman and Diu", "Delhi", "Goa", "Gujarat", "Haryana", "Himachal Pradesh", "Jammu and Kashmir",
    "Jharkhand", "Karnataka", "Kerala", "Ladakh", "Lakshadweep", "Madhya Pradesh", "Maharashtra", "Manipur", "Meghalaya",
    "Mizoram", "Nagaland", "Odisha", "Puducherry", "Punjab", "Rajasthan", "Sikkim", "Tamil Nadu", "Telangana", "Tripura",
    "Uttar Pradesh", "Uttarakhand", "West Bengal",
)

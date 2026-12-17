package com.cinntra.ledurecare.feature.reports.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.common.AppError
import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.feature.audit.domain.AuditFile
import com.cinntra.ledurecare.feature.audit.domain.GetChallanUrlUseCase
import com.cinntra.ledurecare.feature.audit.domain.Product
import com.cinntra.ledurecare.feature.audit.domain.SearchProductsUseCase
import com.cinntra.ledurecare.feature.audit.ui.MfgPick
import com.cinntra.ledurecare.feature.auth.domain.AuthRepository
import com.cinntra.ledurecare.feature.auth.domain.UserRole
import com.cinntra.ledurecare.feature.reports.domain.DliDetail
import com.cinntra.ledurecare.feature.reports.domain.DispatchInput
import com.cinntra.ledurecare.feature.reports.domain.AccountsForm
import com.cinntra.ledurecare.feature.reports.domain.AccountsAddedInput
import com.cinntra.ledurecare.feature.reports.domain.AccountsLineInput
import com.cinntra.ledurecare.feature.reports.domain.AccountsReviewInput
import com.cinntra.ledurecare.feature.reports.domain.SubmitAccountsReviewUseCase
import com.cinntra.ledurecare.feature.reports.domain.AccountsLineForm
import com.cinntra.ledurecare.feature.reports.domain.DliItem
import com.cinntra.ledurecare.feature.reports.domain.GetDealerBillingUseCase
import com.cinntra.ledurecare.feature.reports.domain.GetDliDetailUseCase
import com.cinntra.ledurecare.feature.reports.domain.taxCodeFor
import com.cinntra.ledurecare.feature.reports.domain.sapLocationCode
import com.cinntra.ledurecare.feature.reports.domain.GetSapLocationsUseCase
import com.cinntra.ledurecare.feature.reports.domain.SapLocation
import com.cinntra.ledurecare.feature.reports.domain.MarkDeliveredUseCase
import com.cinntra.ledurecare.feature.reports.domain.ReportsInvalidator
import com.cinntra.ledurecare.feature.reports.domain.SubmitAdminDecisionUseCase
import com.cinntra.ledurecare.feature.reports.domain.SubmitDispatchUseCase
import com.cinntra.ledurecare.feature.reports.domain.SubmitWarehouseAuditUseCase
import com.cinntra.ledurecare.feature.reports.domain.WarehouseAddedInput
import com.cinntra.ledurecare.feature.reports.domain.WarehouseAuditInput
import com.cinntra.ledurecare.feature.reports.domain.WarehouseItemInput
import com.cinntra.ledurecare.feature.reports.domain.ReturnStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject

/** An image chosen for the dispatch. */
data class DispatchImage(val uri: String, val name: String, val mimeType: String = "image/*", val sizeBytes: Long = 0L)

/** What the service coordinator fills in when sending the goods on. */
data class DispatchForm(
    val transporter: String = "",
    val lrNumber: String = "",
    val date: LocalDate = LocalDate.now(),
    val pickupDate: LocalDate = LocalDate.now(),
    val remarks: String = "",
    val images: List<DispatchImage> = emptyList(),
)

/** An item the warehouse adds because extra material arrived. */
data class WarehouseAddedItem(
    val product: Product,
    val qty: Int,
    val mfg: MfgPick,
    val inWarranty: Boolean,
    val condition: String,
    val issue: String = "",
    val remark: String = "",
)

/** What the warehouse found for one audited item. Quantity and MFG date are required. */
data class WarehouseItemEntry(
    val qty: String = "",
    val remark: String = "",
    val mfg: MfgPick? = null,
    val condition: String? = null,
    val issue: String = "",
) {
    val isValid: Boolean get() = qty.isNotBlank() && mfg != null
}

/** The warehouse check: MRN number, which audited items were checked, items added, remarks and proof files. */
data class WarehouseCheckForm(
    val mrn: String = "",
    /** Positions in the DLI's item list that are ticked. */
    val checked: Set<Int> = emptySet(),
    /** What was entered for each audited item, by its position in the item list. */
    val entries: Map<Int, WarehouseItemEntry> = emptyMap(),
    val added: List<WarehouseAddedItem> = emptyList(),
    val remarks: String = "",
    val proofs: List<DispatchImage> = emptyList(),
)

data class DliDetailUiState(
    val isLoading: Boolean = true,
    val detail: DliDetail? = null,
    val error: AppError? = null,
    /** The challan page (the audit PDF) of this DLI; null when nobody is signed in. */
    val challanUrl: String? = null,
    val role: UserRole = UserRole.Other,
    val dispatch: DispatchForm = DispatchForm(),
    val isSubmitting: Boolean = false,
    /** Set after the first Submit tap, so required fields show their errors. */
    val showDispatchErrors: Boolean = false,
    val submitError: AppError? = null,
    /** What the coordinator types when confirming the goods reached the warehouse. */
    val deliveryRemarks: String = "",
    val isMarkingDelivered: Boolean = false,
    val warehouse: WarehouseCheckForm = WarehouseCheckForm(),
    val showWarehouseErrors: Boolean = false,
    val isSubmittingWarehouse: Boolean = false,
    /** The admin's note on the DLI: required to reject, optional to approve. */
    val adminRemarks: String = "",
    val showAdminError: Boolean = false,
    val isDeciding: Boolean = false,
    /** The accounts team's review form, and the SAP locations its lines can be booked to. */
    val accounts: AccountsForm = AccountsForm(),
    val sapLocations: List<SapLocation> = emptyList(),
    val showAccountsErrors: Boolean = false,
    val isSubmittingAccounts: Boolean = false,
    /** The state of the dealer's Bill To address, once known; the tax code of an added item needs it. */
    val billToState: String? = null,
    val productResults: List<Product> = emptyList(),
    val isSearchingProducts: Boolean = false,
    /** Set after a Mark-as-delivered tap with empty remarks, so the field shows its error. */
    val showDeliveryError: Boolean = false,
    /** A short note for the user (a string resource), shown once. */
    @StringRes val message: Int? = null,
) {
    /** The service coordinator reviewing a DLI that waits at the coordinator gets the review + dispatch layout. */
    val isCoordinatorReview: Boolean
        get() = role == UserRole.ServiceCoordinator && detail?.status == ReturnStatus.Coord

    /** The coordinator opening a DLI that is on its way: the audit, the dispatch made, and the delivery confirmation. */
    val isCoordinatorTransit: Boolean
        get() = role == UserRole.ServiceCoordinator && detail?.status == ReturnStatus.Transit

    /** The warehouse opening a DLI that is still on its way: the same audit and dispatch, view only. */
    val isWarehouseTransit: Boolean
        get() = role == UserRole.Warehouse && detail?.status == ReturnStatus.Transit

    /** The warehouse opening a DLI waiting at the warehouse: the audit, the dispatch, and the check form. */
    val isWarehousePending: Boolean
        get() = role == UserRole.Warehouse && detail?.status == ReturnStatus.Wh

    /** The accounts team opening a DLI that waits at accounts: the review form is shown. */
    val isAccountsPending: Boolean
        get() = role == UserRole.Accounts && detail?.status == ReturnStatus.Acc

    /**
     * The admin and the accounts team see what has been done so far on a DLI, stage by stage: the audit, then the
     * dispatch, then the warehouse check, the admin's decisions and accounts' review. The admin starts at the
     * coordinator stage; accounts starts at the warehouse stage. Other stages keep the normal layout.
     */
    val isAdminReview: Boolean
        get() = detail?.status in when (role) {
            UserRole.Admin -> setOf(
                ReturnStatus.Coord, ReturnStatus.Transit, ReturnStatus.Wh, ReturnStatus.AdminApproval,
                ReturnStatus.Acc, ReturnStatus.Cn,
            )
            UserRole.Accounts -> setOf(ReturnStatus.Wh, ReturnStatus.AdminApproval, ReturnStatus.Acc, ReturnStatus.Cn)
            else -> emptySet()
        }

    /** What the warehouse counted: the quantity entered for each audited item plus the quantity of every item it added. */
    val warehouseQtyTotal: Int
        get() {
            val counted = detail?.items?.indices?.sumOf { warehouse.entries[it]?.qty?.toIntOrNull() ?: 0 } ?: 0
            return counted + warehouse.added.sumOf { it.qty }
        }

    /** The DLI's total quantity, which the warehouse's count has to add up to exactly. */
    val warehouseQtyExpected: Int get() = detail?.totalQty ?: 0

    val warehouseQtyMatches: Boolean get() = warehouseQtyTotal == warehouseQtyExpected

    /** The MRN number is filled in, every audited item is ticked and filled, and the counted quantity equals the DLI's total. */
    val warehouseCheckComplete: Boolean
        get() = warehouse.mrn.isNotBlank() &&
            (detail?.items?.indices?.all { it in warehouse.checked && warehouse.entries[it]?.isValid == true } ?: false) &&
            warehouseQtyMatches
}

@HiltViewModel
class DliDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getDliDetail: GetDliDetailUseCase,
    private val getChallanUrl: GetChallanUrlUseCase,
    private val authRepository: AuthRepository,
    private val submitDispatchUseCase: SubmitDispatchUseCase,
    private val markDeliveredUseCase: MarkDeliveredUseCase,
    private val invalidator: ReportsInvalidator,
    private val getSapLocations: GetSapLocationsUseCase,
    private val getDealerBilling: GetDealerBillingUseCase,
    private val submitAccountsReviewUseCase: SubmitAccountsReviewUseCase,
    private val searchItems: SearchProductsUseCase,
    private val submitWarehouseAuditUseCase: SubmitWarehouseAuditUseCase,
    private val submitAdminDecisionUseCase: SubmitAdminDecisionUseCase,
) : ViewModel() {

    private val id: Int = checkNotNull(savedStateHandle.get<Int>("id")) { "DLI id missing" }

    private val _state = MutableStateFlow(DliDetailUiState())
    val state: StateFlow<DliDetailUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.observeUser().collect { user -> _state.update { it.copy(role = UserRole.of(user)) } }
        }
        load()
    }

    fun retry() = load()

    fun changeDispatch(change: (DispatchForm) -> DispatchForm) = _state.update { it.copy(dispatch = change(it.dispatch)) }

    /** Sends the dispatch and its images; on success the DLI moves on, so the detail is loaded again. */
    fun submitDispatch() {
        val current = _state.value
        if (current.isSubmitting) return
        val form = current.dispatch
        if (form.transporter.isBlank() || form.lrNumber.isBlank()) {
            _state.update { it.copy(showDispatchErrors = true) }
            return
        }
        _state.update { it.copy(isSubmitting = true, showDispatchErrors = false) }
        viewModelScope.launch {
            val input = DispatchInput(
                transporter = form.transporter,
                lrNumber = form.lrNumber,
                pickupDate = form.pickupDate,
                remarks = form.remarks,
                images = form.images.map { AuditFile(it.uri, it.name, it.sizeBytes, it.mimeType) },
            )
            when (val result = submitDispatchUseCase(id, input)) {
                is AppResult.Success -> {
                    _state.update { it.copy(isSubmitting = false, dispatch = DispatchForm(), message = R.string.dispatch_done) }
                    invalidator.invalidate()
                    load()
                }
                is AppResult.Failure -> _state.update { it.copy(isSubmitting = false, submitError = result.error) }
            }
        }
    }

    fun changeAdminRemarks(text: String) = _state.update { it.copy(adminRemarks = text, showAdminError = false) }

    /** Approving sends the DLI to accounts; the remark is optional. */
    fun approve() = decide(approve = true)

    /** Rejecting sends the DLI back for a re-audit and needs a remark. */
    fun reject() {
        if (_state.value.adminRemarks.isBlank()) {
            _state.update { it.copy(showAdminError = true) }
            return
        }
        decide(approve = false)
    }

    private fun decide(approve: Boolean) {
        val current = _state.value
        if (current.isDeciding) return
        _state.update { it.copy(isDeciding = true, showAdminError = false) }
        viewModelScope.launch {
            when (val result = submitAdminDecisionUseCase(id, approve, current.adminRemarks)) {
                is AppResult.Success -> {
                    _state.update {
                        it.copy(
                            isDeciding = false,
                            adminRemarks = "",
                            message = if (approve) R.string.admin_approved else R.string.admin_rejected,
                        )
                    }
                    invalidator.invalidate()
                    load()
                }
                is AppResult.Failure -> _state.update { it.copy(isDeciding = false, submitError = result.error) }
            }
        }
    }

    fun changeDeliveryRemarks(text: String) = _state.update { it.copy(deliveryRemarks = text, showDeliveryError = false) }

    /** Confirms delivery to the warehouse; the DLI then moves on, so the detail is loaded again. */
    fun markDelivered() {
        val current = _state.value
        if (current.isMarkingDelivered) return
        if (current.deliveryRemarks.isBlank()) {
            _state.update { it.copy(showDeliveryError = true) }
            return
        }
        _state.update { it.copy(isMarkingDelivered = true) }
        viewModelScope.launch {
            when (val result = markDeliveredUseCase(id, current.deliveryRemarks)) {
                is AppResult.Success -> {
                    _state.update { it.copy(isMarkingDelivered = false, deliveryRemarks = "", message = R.string.delivery_done) }
                    invalidator.invalidate()
                    load()
                }
                is AppResult.Failure -> _state.update { it.copy(isMarkingDelivered = false, submitError = result.error) }
            }
        }
    }

    fun changeWarehouse(change: (WarehouseCheckForm) -> WarehouseCheckForm) =
        _state.update { it.copy(warehouse = change(it.warehouse)) }

    private var productJob: Job? = null

    /** Looks the typed text up among the items of this DLI's dealer, a moment after the last key. */
    fun searchProducts(text: String) {
        productJob?.cancel()
        val query = text.trim()
        val card = _state.value.detail?.customerCode.orEmpty()
        if (card.isBlank() || query.length < 2) {
            _state.update { it.copy(productResults = emptyList(), isSearchingProducts = false) }
            return
        }
        productJob = viewModelScope.launch {
            delay(300)
            _state.update { it.copy(isSearchingProducts = true) }
            val found = (searchItems(card, query) as? AppResult.Success)?.data.orEmpty()
            _state.update { it.copy(productResults = found, isSearchingProducts = false) }
        }
    }

    fun clearProductResults() {
        productJob?.cancel()
        _state.update { it.copy(productResults = emptyList(), isSearchingProducts = false) }
    }

    /** Sends the warehouse check and its proof files; the DLI then moves to admin approval, so it is loaded again. */
    fun completeWarehouseCheck() {
        val current = _state.value
        if (current.isSubmittingWarehouse) return
        val detail = current.detail
        if (detail == null || !current.warehouseCheckComplete) {
            _state.update { it.copy(showWarehouseErrors = true) }
            return
        }
        val form = current.warehouse
        val input = WarehouseAuditInput(
            mrn = form.mrn.toLong(),
            items = detail.items.mapIndexed { index, item ->
                val entry = form.entries.getValue(index)
                val mfg = checkNotNull(entry.mfg)
                WarehouseItemInput(
                    id = item.id,
                    receivedQty = entry.qty.toInt(),
                    remark = entry.remark.trim(),
                    issue = entry.issue.trim(),
                    mfgType = mfg.type,
                    mfgPeriod = mfg.period,
                    mfgYear = mfg.year,
                    condition = entry.condition.orEmpty(),
                )
            },
            added = form.added.map {
                WarehouseAddedInput(it.product, it.qty, it.mfg.type, it.mfg.period, it.mfg.year, it.inWarranty, it.condition, it.issue, it.remark)
            },
            remarks = form.remarks.trim(),
            proofs = form.proofs.map { AuditFile(it.uri, it.name, it.sizeBytes, it.mimeType) },
        )
        _state.update { it.copy(isSubmittingWarehouse = true, showWarehouseErrors = false) }
        viewModelScope.launch {
            when (val result = submitWarehouseAuditUseCase(id, input)) {
                is AppResult.Success -> {
                    _state.update { it.copy(isSubmittingWarehouse = false, warehouse = WarehouseCheckForm(), message = R.string.wh_done) }
                    invalidator.invalidate()
                    load()
                }
                is AppResult.Failure -> _state.update { it.copy(isSubmittingWarehouse = false, submitError = result.error) }
            }
        }
    }

    fun messageShown() = _state.update { it.copy(message = null, submitError = null) }

    /**
     * For the accounts team on a DLI at accounts: fills the review form with each item's quantity, price and discount
     * (accounts' own figures if they exist, otherwise the audit's), and loads the SAP locations to choose from.
     */
    private fun startAccountsFormIfNeeded() {
        val s = _state.value
        val detail = s.detail ?: return
        if (!s.isAccountsPending || s.accounts.lines.isNotEmpty()) return
        _state.update { it.copy(accounts = AccountsForm(lines = detail.items.map { item -> item.toAccountsLine() })) }
        // The tax code needs the dealer's Bill To state, which comes from the business-partner server.
        viewModelScope.launch {
            val billing = (getDealerBilling(detail.customerCode) as? AppResult.Success)?.data
            val billTo = billing?.billToState
            _state.update { st ->
                st.copy(
                    billToState = billTo,
                    accounts = st.accounts.copy(
                        // The head discount starts from the dealer's DiscountPercent, unless the user already typed one.
                        headDiscountPercent = st.accounts.headDiscountPercent.ifBlank { billing?.discountPercent.orEmpty().plainNumber() },
                        lines = st.accounts.lines.mapIndexed { i, line ->
                            val gst = line.added?.product?.gst ?: detail.items.getOrNull(i)?.gst.orEmpty()
                            line.copy(taxCode = taxCodeFor(detail.warehouseState, billTo, gst) ?: line.taxCode)
                        },
                    ),
                )
            }
        }
        if (s.sapLocations.isEmpty()) {
            viewModelScope.launch {
                val loaded = (getSapLocations() as? AppResult.Success)?.data.orEmpty()
                _state.update { it.copy(sapLocations = loaded) }
                preselectLocations()
            }
        } else {
            preselectLocations()
        }
    }

    /**
     * Sets each line's SAP location to the one its condition and the warehouse's city point to (`131-P` for a defective
     * item at Patna), if the list has it. A line that already has a location, or has no matching code, is left for the user.
     */
    private fun preselectLocations() {
        _state.update { st ->
            val detail = st.detail ?: return@update st
            val known = st.sapLocations.map { it.code }.toSet()
            st.copy(
                accounts = st.accounts.copy(
                    lines = st.accounts.lines.mapIndexed { i, line ->
                        val suggested = detail.items.getOrNull(i)?.let { sapLocationCode(detail.warehouseCity, it.condition) }
                        if (line.locationCode == null && suggested != null && suggested in known) line.copy(locationCode = suggested) else line
                    },
                ),
            )
        }
    }

    /** Adds an item accounts found missing: its price, discount and tax code come from the item master, the rest is edited on the line. */
    fun addAccountsItem(item: WarehouseAddedItem) {
        val product = item.product
        _state.update { st ->
            val detail = st.detail ?: return@update st
            val line = AccountsLineForm(
                qty = item.qty.toString(),
                price = product.unitPrice.orEmpty().plainNumber(),
                discountPercent = product.discount.orEmpty().plainNumber(),
                taxCode = taxCodeFor(detail.warehouseState, st.billToState, product.gst.orEmpty()) ?: product.taxCode.orEmpty(),
                added = WarehouseAddedInput(product, item.qty, item.mfg.type, item.mfg.period, item.mfg.year, item.inWarranty, item.condition, item.issue, item.remark),
            )
            st.copy(accounts = st.accounts.copy(lines = st.accounts.lines + line))
        }
    }

    /** Removes an added line; the DLI's own lines (the first ones) cannot be removed. */
    fun removeAccountsLine(index: Int) {
        _state.update { st ->
            val own = st.detail?.items?.size ?: 0
            if (index < own || index !in st.accounts.lines.indices) st
            else st.copy(accounts = st.accounts.copy(lines = st.accounts.lines.filterIndexed { i, _ -> i != index }))
        }
    }

    fun changeAccounts(change: (AccountsForm) -> AccountsForm) = _state.update { it.copy(accounts = change(it.accounts)) }

    /** Checks the required fields; sending the review needs its own endpoint, which is not connected yet. */
    fun submitAccountsReview() {
        val current = _state.value
        if (current.isSubmittingAccounts) return
        val detail = current.detail
        val form = current.accounts
        val refDate = form.refDate
        if (detail == null || refDate == null || !form.isComplete) {
            _state.update { it.copy(showAccountsErrors = true) }
            return
        }
        // The DLI's own items come first, in the order of the detail; the added ones follow.
        val own = detail.items.size
        val input = AccountsReviewInput(
            refNo = form.refNo,
            refDate = refDate,
            headDiscountPercent = form.headDiscountPercent,
            remarks = form.remarks,
            warehouse = detail.warehouseSnapshot,
            warehouseName = detail.warehouse,
            lines = form.lines.take(own).mapIndexed { i, line ->
                AccountsLineInput(
                    itemId = detail.items[i].id,
                    qty = line.qty.toIntOrNull() ?: 0,
                    price = line.price,
                    discountPercent = line.discountPercent,
                    sapLocationCode = line.locationCode.orEmpty(),
                    taxCode = line.taxCode,
                )
            },
            added = form.lines.drop(own).mapNotNull { line ->
                line.added?.let {
                    AccountsAddedInput(
                        item = it,
                        qty = line.qty.toIntOrNull() ?: 0,
                        price = line.price,
                        discountPercent = line.discountPercent,
                        sapLocationCode = line.locationCode.orEmpty(),
                        taxCode = line.taxCode,
                    )
                }
            },
        )
        _state.update { it.copy(isSubmittingAccounts = true, showAccountsErrors = false) }
        viewModelScope.launch {
            when (val result = submitAccountsReviewUseCase(id, input)) {
                is AppResult.Success -> {
                    _state.update { it.copy(isSubmittingAccounts = false, accounts = AccountsForm(), message = R.string.accounts_done) }
                    invalidator.invalidate()
                    load()
                }
                is AppResult.Failure -> _state.update { it.copy(isSubmittingAccounts = false, submitError = result.error) }
            }
        }
    }

    private fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = getDliDetail(id)) {
                is AppResult.Success -> {
                    val challan = getChallanUrl(id)
                    Timber.d("Challan PDF url: %s", challan) // debug builds only
                    _state.update { it.copy(isLoading = false, detail = result.data, challanUrl = challan) }
                    startAccountsFormIfNeeded()
                }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }
}

/** "480.00" as "480", "10.50" as "10.5"; blank stays blank. */
private fun String.plainNumber(): String =
    toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString() ?: ""

/** The form line for an item: accounts' own quantity and price if they exist, otherwise the audit's. */
private fun DliItem.toAccountsLine() = AccountsLineForm(
    qty = (billingQty ?: qty).toString(),
    price = billingUnitPrice.ifBlank { unitPrice }.plainNumber(),
    discountPercent = itemDiscount.plainNumber(),
    taxCode = taxCode, // the server's, until the tax code is worked out from the states
)

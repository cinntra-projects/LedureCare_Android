package com.cinntra.ledurecare.feature.reports.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.ui.ClickableField
import com.cinntra.ledurecare.core.ui.confirmedSubmit
import com.cinntra.ledurecare.core.ui.LabeledField
import com.cinntra.ledurecare.core.ui.LedureDatePickerDialog
import com.cinntra.ledurecare.core.ui.LedureTextField
import com.cinntra.ledurecare.core.ui.PrimaryButton
import com.cinntra.ledurecare.core.ui.numericDate
import com.cinntra.ledurecare.feature.auth.domain.UserRole
import com.cinntra.ledurecare.feature.reports.domain.Attachment
import com.cinntra.ledurecare.feature.reports.domain.DliDetail
import com.cinntra.ledurecare.feature.reports.domain.DliItem
import com.cinntra.ledurecare.feature.reports.domain.ReturnStatus
import com.cinntra.ledurecare.ui.theme.BpCodeBg
import com.cinntra.ledurecare.ui.theme.BpCodeText
import com.cinntra.ledurecare.ui.theme.FieldBg
import com.cinntra.ledurecare.ui.theme.FieldBorder
import com.cinntra.ledurecare.ui.theme.GreenMint
import com.cinntra.ledurecare.ui.theme.GreenMintBorder
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted
import com.cinntra.ledurecare.ui.theme.PlanGreen
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * What a service coordinator sees for a DLI waiting at the coordinator: the submitted audit for review,
 * then the dispatch form. Other roles and other stages keep the normal detail layout.
 */
@Composable
internal fun CoordinatorReview(
    detail: DliDetail,
    state: DliDetailUiState,
    onChangeDispatch: ((DispatchForm) -> DispatchForm) -> Unit,
    onSubmitDispatch: () -> Unit,
    onOpenAttachment: (Attachment) -> Unit,
    onChangeDeliveryRemarks: (String) -> Unit = {},
    onMarkDelivered: () -> Unit = {},
    warehouse: WarehouseActions = WarehouseActions(),
    admin: AdminActions = AdminActions(),
) {
    DealerAuditCard(detail, state.challanUrl, onOpenAttachment)
    if (state.isAdminReview) {
        // Each stage adds what has been done in it: dispatch, then the warehouse check, then the decision.
        if (detail.status != ReturnStatus.Coord) {
            DispatchSummaryCard(detail, onOpenAttachment, showDeliveryRemarks = detail.status == ReturnStatus.Wh)
        }
        if (detail.status == ReturnStatus.Acc || detail.status == ReturnStatus.Cn) {
            // At accounts and after: everything up to the warehouse check, then the admin's decisions, then accounts' review.
            detail.warehouseCheck?.let { WarehouseCheckSummaryCard(it, onOpenAttachment) }
            if (detail.adminDecisions.isNotEmpty()) AdminDecisionsCard(detail.adminDecisions)
            if (state.isAccountsPending && state.accounts.lines.isNotEmpty()) {
                AccountsFormCard(
                    detail, state.accounts, state.sapLocations, state.showAccountsErrors, admin.onChangeAccounts, admin.onSubmitAccounts,
                    search = AccountsItemSearch(state.productResults, state.isSearchingProducts, warehouse.onSearch, warehouse.onClearSearch, admin.onAddAccountsItem),
                    onRemoveLine = admin.onRemoveAccountsLine,
                    isSubmitting = state.isSubmittingAccounts,
                )
            }
            if (detail.status == ReturnStatus.Cn) detail.accountsReview?.let { AccountsReviewCard(it) }
        }
        if (detail.status == ReturnStatus.AdminApproval) {
            detail.warehouseCheck?.let { WarehouseCheckSummaryCard(it, onOpenAttachment) }
            // Only the admin decides; accounts just reads what the warehouse did.
            if (state.role == UserRole.Admin) AdminApprovalCard(state.adminRemarks, state.showAdminError, state.isDeciding, admin.onChangeRemarks, admin.onApprove, admin.onReject)
        }
    } else if (state.isWarehousePending) {
        DispatchSummaryCard(detail, onOpenAttachment, showDeliveryRemarks = true)
        // A DLI the admin sent back comes here again, so the warehouse sees why before it checks the material.
        if (detail.adminDecisions.isNotEmpty()) AdminDecisionsCard(detail.adminDecisions)
        WarehouseCheckCard(detail, state, warehouse.onChange, warehouse.onSearch, warehouse.onClearSearch, warehouse.onComplete)
    } else if (state.isCoordinatorTransit || state.isWarehouseTransit) {
        DispatchSummaryCard(detail, onOpenAttachment)
        // Only the coordinator confirms delivery; the warehouse just looks.
        if (state.isCoordinatorTransit) DeliveryCard(state.deliveryRemarks, state.isMarkingDelivered, state.showDeliveryError, onChangeDeliveryRemarks, onMarkDelivered)
    } else {
        DispatchCard(state.dispatch, state.isSubmitting, state.showDispatchErrors, onChangeDispatch, onSubmitDispatch)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DealerAuditCard(detail: DliDetail, challanUrl: String?, onOpenAttachment: (Attachment) -> Unit) {
    var showAttachments by remember { mutableStateOf(false) }
    var showPdf by remember { mutableStateOf(false) }
    // Only the audit's own files belong to this card; the dispatch files have their own.
    val auditFiles = detail.attachments.filter { it.isAuditForm }
    val submitted = detail.submittedAt?.format(DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a", Locale.getDefault()))
    val auditDay = detail.auditDate?.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault()))

    SectionCard {
        CollapsibleColumn(header = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.review_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                val by = detail.auditedBy ?: stringResource(R.string.review_service_engineer)
                Text(
                    buildList {
                        add(if (auditDay != null) stringResource(R.string.review_audited_on, by, auditDay) else stringResource(R.string.review_audited, by))
                        if (submitted != null) add(stringResource(R.string.review_submitted, submitted))
                    }.joinToString(" "),
                    fontSize = 11.sp,
                    color = Muted,
                )
            }
        }) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CountChip(stringResource(R.string.review_total_box), detail.totalBox, BpCodeBg, BpCodeText)
                CountChip(stringResource(R.string.review_total_qty), detail.totalQty, GreenMint, PlanGreen)
                OutlineAction(
                    text = stringResource(R.string.review_attachments, auditFiles.size),
                    icon = Icons.Outlined.AttachFile,
                    active = showAttachments,
                    onClick = { showAttachments = !showAttachments },
                )
                if (challanUrl != null) {
                    OutlineAction(
                        text = stringResource(R.string.review_audit_pdf),
                        icon = Icons.Outlined.Description,
                        active = showPdf,
                        onClick = { showPdf = !showPdf },
                    )
                }
            }
            if (showAttachments) {
                if (auditFiles.isEmpty()) {
                    Text(stringResource(R.string.review_no_attachments), fontSize = 11.sp, color = Muted)
                } else {
                    AttachmentsCard(auditFiles, onOpenAttachment)
                }
            }
            if (showPdf && challanUrl != null) AuditPdfCard(challanUrl, detail.dliNo)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Pair2(stringResource(R.string.review_dealer), "${detail.dealerName} (${detail.customerCode})", stringResource(R.string.review_address), detail.address)
                Pair2(stringResource(R.string.detail_customer_code), detail.customerCode, stringResource(R.string.review_sales_person), detail.salesPerson)
                Pair2(stringResource(R.string.review_inspection_date), detail.inspectionDate?.numericDate().orEmpty(), "", "")
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                detail.items.forEachIndexed { index, item -> ItemReviewCard(index + 1, item) }
            }
        }
    }
}

@Composable
private fun CountChip(label: String, value: Int, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(50), color = bg, border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg)
            Text(value.toString(), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = fg)
        }
    }
}

@Composable
internal fun OutlineAction(text: String, icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (active) GreenMint else Color.White,
        border = BorderStroke(1.dp, if (active) GreenMintBorder else FieldBorder),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = Ink)
            Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }
    }
}

/** Two label/value pairs side by side; an empty second label leaves the right half blank. */
@Composable
private fun Pair2(labelA: String, valueA: String, labelB: String, valueB: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LabelValue(labelA, valueA, Modifier.weight(1f))
        if (labelB.isNotEmpty()) LabelValue(labelB, valueB, Modifier.weight(1f)) else Row(Modifier.weight(1f)) {}
    }
}

@Composable
internal fun LabelValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 11.sp, color = Muted)
        Text(value.ifBlank { "—" }, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

/** One item of the audit as a small card; a phone is too narrow for the web's eight-column table. */
@Composable
private fun ItemReviewCard(number: Int, item: DliItem) {
    var expanded by remember { mutableStateOf(false) }
    val yes = stringResource(R.string.review_yes)
    val no = stringResource(R.string.review_no)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FieldBg)
            .border(1.dp, FieldBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.review_item_no, number), fontSize = 11.sp, color = Muted)
        Text(
            listOf(item.code, item.name).filter { it.isNotBlank() }.joinToString(", "),
            modifier = Modifier.clickable { expanded = !expanded },
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Ink,
            maxLines = if (expanded) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(stringResource(R.string.review_qty), item.qty.toString(), Modifier.weight(1f))
            LabelValue(stringResource(R.string.review_total_approved), (item.totalApproved ?: item.approved)?.toString().orEmpty(), Modifier.weight(1f))
            LabelValue(stringResource(R.string.review_mfg_date), item.mfgLabel, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(
                stringResource(R.string.review_warranty),
                when (item.inWarranty) {
                    true -> yes
                    false -> no
                    null -> ""
                },
                Modifier.weight(1f),
            )
            LabelValue(stringResource(R.string.review_remark), item.remark, Modifier.weight(1f))
            LabelValue(stringResource(R.string.review_condition), item.condition, Modifier.weight(1f))
        }
    }
}

// ------------------------------------------------------------------ dispatch

@Composable
private fun DispatchCard(
    form: DispatchForm,
    isSubmitting: Boolean,
    showErrors: Boolean,
    onChange: ((DispatchForm) -> DispatchForm) -> Unit,
    onSubmit: () -> Unit,
) {
    val context = LocalContext.current
    var pickPickup by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            onChange { f ->
                val known = f.images.map { it.uri }.toSet()
                f.copy(images = f.images + uris.filter { it.toString() !in known }.map { context.dispatchImage(it) })
            }
        }
    }

    SectionCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.dispatch_title),
                    modifier = Modifier.weight(1f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                OutlineAction(stringResource(R.string.dispatch_add_images), Icons.Outlined.Add, active = false) { picker.launch("image/*") }
            }
            LabeledField(
                stringResource(R.string.dispatch_transporter),
                Modifier.fillMaxWidth(),
                required = true,
                error = if (showErrors && form.transporter.isBlank()) stringResource(R.string.dispatch_required) else null,
            ) {
                LedureTextField(
                    form.transporter,
                    { v -> onChange { it.copy(transporter = v) } },
                    stringResource(R.string.dispatch_transporter_hint),
                    isError = showErrors && form.transporter.isBlank(),
                )
            }
            LabeledField(
                stringResource(R.string.dispatch_lr),
                Modifier.fillMaxWidth(),
                required = true,
                error = if (showErrors && form.lrNumber.isBlank()) stringResource(R.string.dispatch_required) else null,
            ) {
                LedureTextField(
                    form.lrNumber,
                    { v -> onChange { it.copy(lrNumber = v) } },
                    stringResource(R.string.dispatch_lr_hint),
                    isError = showErrors && form.lrNumber.isBlank(),
                )
            }
            LabeledField(stringResource(R.string.dispatch_pickup_date)) {
                ClickableField(form.pickupDate.numericDate(), "", Icons.Outlined.CalendarMonth, { pickPickup = true })
            }
            LabeledField(stringResource(R.string.dispatch_remarks)) {
                LedureTextField(
                    value = form.remarks,
                    onValueChange = { v -> onChange { it.copy(remarks = v) } },
                    placeholder = stringResource(R.string.dispatch_remarks_hint),
                    singleLine = false,
                )
            }
            if (form.images.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    form.images.forEach { image ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FieldBg)
                                .border(1.dp, FieldBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(image.name, modifier = Modifier.weight(1f), fontSize = 12.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.dispatch_remove_image),
                                modifier = Modifier.size(18.dp).clickable { onChange { f -> f.copy(images = f.images - image) } },
                                tint = Muted,
                            )
                        }
                    }
                }
            }
            val ask = confirmedSubmit(ready = form.transporter.isNotBlank() && form.lrNumber.isNotBlank(), onSubmit = onSubmit)
            PrimaryButton(stringResource(R.string.dispatch_submit), ask, isLoading = isSubmitting, modifier = Modifier.height(48.dp))
        }
    }

    if (pickPickup) {
        LedureDatePickerDialog(form.pickupDate, { pickPickup = false }) { d ->
            pickPickup = false
            onChange { it.copy(pickupDate = d) }
        }
    }
}

/** A picked image with its display name, type and size, as the upload needs them. */
internal fun Context.dispatchImage(uri: Uri): DispatchImage {
    var name: String? = null
    var size = 0L
    runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                name = c.getString(0)
                size = if (c.isNull(1)) 0L else c.getLong(1)
            }
        }
    }
    return DispatchImage(
        uri = uri.toString(),
        name = name ?: uri.lastPathSegment.orEmpty().ifBlank { "image" },
        mimeType = contentResolver.getType(uri) ?: "image/*",
        sizeBytes = size,
    )
}

// ------------------------------------------------------------------ in transit

/** The dispatch the coordinator made, read-only: LR number, date, transporter, pick-up date and remarks. */
@Composable
private fun DispatchSummaryCard(detail: DliDetail, onOpenAttachment: (Attachment) -> Unit, showDeliveryRemarks: Boolean = false) {
    val dispatch = detail.dispatch
    var showFiles by remember { mutableStateOf(false) }
    val files = dispatch?.attachments.orEmpty()
    SectionCard {
        CollapsibleColumn(header = {
            Text(stringResource(R.string.dispatch_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlineAction(
                    stringResource(R.string.review_attachments, files.size),
                    Icons.Outlined.AttachFile,
                    active = showFiles,
                ) { showFiles = !showFiles }
            }
            if (showFiles) {
                if (files.isEmpty()) Text(stringResource(R.string.review_no_attachments), fontSize = 11.sp, color = Muted)
                else AttachmentsCard(files, onOpenAttachment)
            }
            Pair2(stringResource(R.string.dispatch_lr), dispatch?.lrNumber.orEmpty(), stringResource(R.string.dispatch_date), dispatch?.date?.numericDate().orEmpty())
            Pair2(stringResource(R.string.dispatch_transporter), dispatch?.transporter.orEmpty(), stringResource(R.string.dispatch_pickup_date), dispatch?.pickupDate?.numericDate().orEmpty())
            Pair2(
                stringResource(R.string.dispatch_remarks),
                dispatch?.remarks.orEmpty(),
                if (showDeliveryRemarks) stringResource(R.string.delivery_warehouse_remarks) else "",
                detail.deliveryRemarks,
            )
        }
    }
}

/** Where the coordinator confirms the consignment reached the warehouse. */
@Composable
private fun DeliveryCard(remarks: String, isBusy: Boolean, showError: Boolean, onChange: (String) -> Unit, onMark: () -> Unit) {
    SectionCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.delivery_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(stringResource(R.string.delivery_hint), fontSize = 11.sp, color = Muted)
            }
            LabeledField(
                stringResource(R.string.dispatch_remarks),
                required = true,
                error = if (showError) stringResource(R.string.dispatch_required) else null,
            ) {
                LedureTextField(
                    value = remarks,
                    onValueChange = onChange,
                    placeholder = stringResource(R.string.delivery_remarks_hint),
                    singleLine = false,
                    isError = showError,
                )
            }
            val ask = confirmedSubmit(ready = remarks.isNotBlank(), onSubmit = onMark)
            PrimaryButton(stringResource(R.string.delivery_mark), ask, isLoading = isBusy, modifier = Modifier.height(48.dp))
        }
    }
}

/** What the warehouse's check card can do; all of it lives in the view model. */
data class WarehouseActions(
    val onChange: ((WarehouseCheckForm) -> WarehouseCheckForm) -> Unit = {},
    val onSearch: (String) -> Unit = {},
    val onClearSearch: () -> Unit = {},
    val onComplete: () -> Unit = {},
)

/** What the admin's approval card can do; all of it lives in the view model. */
data class AdminActions(
    val onChangeRemarks: (String) -> Unit = {},
    val onApprove: () -> Unit = {},
    val onReject: () -> Unit = {},
    // The accounts team's review form.
    val onChangeAccounts: ((com.cinntra.ledurecare.feature.reports.domain.AccountsForm) -> com.cinntra.ledurecare.feature.reports.domain.AccountsForm) -> Unit = {},
    val onSubmitAccounts: () -> Unit = {},
    val onAddAccountsItem: (WarehouseAddedItem) -> Unit = {},
    val onRemoveAccountsLine: (Int) -> Unit = {},
)

package com.cinntra.ledurecare.feature.reports.ui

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.ui.ClickableField
import com.cinntra.ledurecare.core.ui.KeyboardSafeDialog
import com.cinntra.ledurecare.core.ui.confirmedSubmit
import com.cinntra.ledurecare.core.ui.DropdownField
import com.cinntra.ledurecare.core.ui.FormErrorText
import com.cinntra.ledurecare.core.ui.LabeledField
import com.cinntra.ledurecare.core.ui.LedureTextField
import com.cinntra.ledurecare.core.ui.PrimaryButton
import com.cinntra.ledurecare.feature.audit.data.SampleAuditCatalog
import com.cinntra.ledurecare.feature.audit.domain.Product
import com.cinntra.ledurecare.feature.audit.ui.MfgDatePickerDialog
import com.cinntra.ledurecare.feature.audit.ui.MfgPick
import com.cinntra.ledurecare.feature.audit.ui.label
import com.cinntra.ledurecare.feature.reports.domain.DliDetail
import com.cinntra.ledurecare.feature.reports.domain.DliItem
import com.cinntra.ledurecare.ui.theme.ErrorRed
import com.cinntra.ledurecare.ui.theme.FieldBg
import com.cinntra.ledurecare.ui.theme.FieldBorder
import com.cinntra.ledurecare.ui.theme.Green500
import com.cinntra.ledurecare.ui.theme.GreenMint
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted
import java.time.LocalDate

/** The MRN number is at most 10 digits. */
private const val MRN_MAX_DIGITS = 10

private val NumberKeyboard = KeyboardOptions(keyboardType = KeyboardType.Number)

/**
 * The warehouse's check of the material that arrived: MRN number, a tick for each audited item, extra items
 * found in the parcel, remarks and proof files. Completing it sends the DLI on to admin approval.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WarehouseCheckCard(
    detail: DliDetail,
    state: DliDetailUiState,
    onChange: ((WarehouseCheckForm) -> WarehouseCheckForm) -> Unit,
    onSearch: (String) -> Unit,
    onClearSearch: () -> Unit,
    onComplete: () -> Unit,
) {
    val form = state.warehouse
    val showErrors = state.showWarehouseErrors
    var addOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val proofPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            onChange { f ->
                val known = f.proofs.map { it.uri }.toSet()
                f.copy(proofs = f.proofs + uris.filter { it.toString() !in known }.map { context.dispatchImage(it) })
            }
        }
    }
    val allChecked = detail.items.indices.all { it in form.checked }

    SectionCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.wh_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(stringResource(R.string.wh_hint), fontSize = 11.sp, color = Muted)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlineAction(stringResource(R.string.wh_upload_proof), Icons.Outlined.Upload, active = false) { proofPicker.launch("*/*") }
                OutlineAction(stringResource(R.string.wh_add_item), Icons.Outlined.Add, active = false) { addOpen = true }
            }

            LabeledField(
                stringResource(R.string.wh_mrn),
                required = true,
                error = if (showErrors && form.mrn.isBlank()) stringResource(R.string.dispatch_required) else null,
            ) {
                LedureTextField(
                    form.mrn,
                    { v -> onChange { it.copy(mrn = v.filter(Char::isDigit).take(MRN_MAX_DIGITS)) } },
                    stringResource(R.string.wh_mrn_hint),
                    keyboardOptions = NumberKeyboard,
                    isError = showErrors && form.mrn.isBlank(),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                detail.items.forEachIndexed { index, item ->
                    val entry = form.entries[index] ?: WarehouseItemEntry()
                    CheckItemCard(
                        item = item,
                        checked = index in form.checked,
                        onToggle = { on -> onChange { f -> f.copy(checked = if (on) f.checked + index else f.checked - index) } },
                        entry = entry,
                        onEntry = { change -> onChange { f -> f.copy(entries = f.entries + (index to change(f.entries[index] ?: WarehouseItemEntry()))) } },
                        thisYear = LocalDate.now().year,
                        showErrors = showErrors,
                    )
                }
                form.added.forEachIndexed { index, added ->
                    AddedItemCard(added) { onChange { f -> f.copy(added = f.added.filterIndexed { i, _ -> i != index }) } }
                }
                if (showErrors && !allChecked) FormErrorText(stringResource(R.string.wh_check_all))

                // The count has to equal the DLI's total, not more and not less; it is shown as it changes.
                val matches = state.warehouseQtyMatches
                Text(
                    stringResource(R.string.wh_qty_summary, state.warehouseQtyTotal, state.warehouseQtyExpected),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (matches) Green500 else if (showErrors) ErrorRed else Muted,
                )
                if (showErrors && !matches) {
                    FormErrorText(
                        stringResource(
                            if (state.warehouseQtyTotal < state.warehouseQtyExpected) R.string.wh_qty_less else R.string.wh_qty_more,
                            state.warehouseQtyExpected,
                        ),
                    )
                }
            }

            LabeledField(stringResource(R.string.dispatch_remarks)) {
                LedureTextField(
                    value = form.remarks,
                    onValueChange = { v -> onChange { it.copy(remarks = v) } },
                    placeholder = stringResource(R.string.dispatch_remarks_hint),
                    singleLine = false,
                )
            }

            if (form.proofs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    form.proofs.forEach { proof ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FieldBg)
                                .border(1.dp, FieldBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(proof.name, modifier = Modifier.weight(1f), fontSize = 12.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.dispatch_remove_image),
                                modifier = Modifier.size(18.dp).clickable { onChange { f -> f.copy(proofs = f.proofs - proof) } },
                                tint = Muted,
                            )
                        }
                    }
                }
            }

            val ask = confirmedSubmit(ready = state.warehouseCheckComplete, onSubmit = onComplete)
            PrimaryButton(stringResource(R.string.wh_complete), ask, isLoading = state.isSubmittingWarehouse, modifier = Modifier.height(48.dp))
        }
    }

    if (addOpen) {
        AddItemDialog(
            results = state.productResults,
            searching = state.isSearchingProducts,
            thisYear = LocalDate.now().year,
            onSearch = onSearch,
            onDismiss = {
                addOpen = false
                onClearSearch()
            },
            onAdd = { item ->
                addOpen = false
                onClearSearch()
                onChange { it.copy(added = it.added + item) }
            },
        )
    }
}

/** One audited item with the tick the warehouse sets when the material is physically there. */
@Composable
private fun CheckItemCard(
    item: DliItem,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    entry: WarehouseItemEntry,
    onEntry: ((WarehouseItemEntry) -> WarehouseItemEntry) -> Unit,
    thisYear: Int,
    showErrors: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    var mfgOpen by remember { mutableStateOf(false) }
    val error = showErrors && (!checked || !entry.isValid)
    val required = stringResource(R.string.dispatch_required)
    val yes = stringResource(R.string.review_yes)
    val no = stringResource(R.string.review_no)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FieldBg)
            .border(if (error) 1.5.dp else 1.dp, if (error) ErrorRed else FieldBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = checked,
                onCheckedChange = onToggle,
                colors = CheckboxDefaults.colors(checkedColor = Green500),
            )
            Text(stringResource(R.string.wh_checked), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text(" *", fontSize = 12.sp, color = ErrorRed)
        }
        Text(item.code, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(
            item.name,
            modifier = Modifier.clickable { expanded = !expanded },
            fontSize = 12.sp,
            color = Ink,
            maxLines = if (expanded) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(stringResource(R.string.wh_audit_qty), item.qty.toString(), Modifier.weight(1f))
            LabelValue(stringResource(R.string.review_mfg_date), item.mfgLabel, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(stringResource(R.string.review_condition), item.condition, Modifier.weight(1f))
            LabelValue(
                stringResource(R.string.review_warranty),
                when (item.inWarranty) {
                    true -> yes
                    false -> no
                    null -> ""
                },
                Modifier.weight(1f),
            )
        }

        // What the warehouse actually received, same fields as Add item.
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledField(
                    stringResource(R.string.wh_qty_at_warehouse),
                    Modifier.weight(1f),
                    required = true,
                    error = if (showErrors && entry.qty.isBlank()) required else null,
                ) {
                    LedureTextField(
                        value = entry.qty,
                        onValueChange = { v -> onEntry { it.copy(qty = v.filter(Char::isDigit).take(6)) } },
                        placeholder = stringResource(R.string.wh_qty_hint),
                        keyboardOptions = NumberKeyboard,
                        isError = showErrors && entry.qty.isBlank(),
                    )
                }
                LabeledField(stringResource(R.string.wh_remark_at_warehouse), Modifier.weight(1f)) {
                    LedureTextField(entry.remark, { v -> onEntry { it.copy(remark = v) } }, stringResource(R.string.wh_remark_hint))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledField(
                    stringResource(R.string.audit_mfg_date),
                    Modifier.weight(1f),
                    required = true,
                    error = if (showErrors && entry.mfg == null) required else null,
                ) {
                    ClickableField(
                        text = entry.mfg?.label(),
                        placeholder = stringResource(R.string.audit_mfg_date_pick),
                        trailingIcon = Icons.Outlined.CalendarMonth,
                        onClick = { mfgOpen = true },
                        isError = showErrors && entry.mfg == null,
                    )
                }
                LabeledField(stringResource(R.string.wh_condition), Modifier.weight(1f)) {
                    DropdownField(
                        selected = entry.condition,
                        options = SampleAuditCatalog.conditions,
                        optionLabel = { it },
                        placeholder = stringResource(R.string.audit_select),
                        onSelect = { c -> onEntry { it.copy(condition = c) } },
                    )
                }
            }
            LabeledField(stringResource(R.string.wh_issue)) {
                LedureTextField(entry.issue, { v -> onEntry { it.copy(issue = v) } }, stringResource(R.string.wh_issue_hint))
            }
        }
    }

    if (mfgOpen) {
        MfgDatePickerDialog(
            current = entry.mfg,
            maxYear = thisYear,
            minYear = thisYear - 15,
            onApply = { pick ->
                onEntry { it.copy(mfg = pick) }
                mfgOpen = false
            },
            onClear = {
                onEntry { it.copy(mfg = null) }
                mfgOpen = false
            },
            onDismiss = { mfgOpen = false },
        )
    }
}

/** An extra item the warehouse added; it needs no tick and can be removed again. */
@Composable
private fun AddedItemCard(item: WarehouseAddedItem, onRemove: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GreenMint.copy(alpha = 0.5f))
            .border(1.dp, Green500, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.wh_added_by_warehouse), modifier = Modifier.weight(1f), fontSize = 11.sp, color = Muted)
            Icon(
                Icons.Filled.Close,
                contentDescription = stringResource(R.string.wh_remove_item),
                modifier = Modifier.size(18.dp).clickable(onClick = onRemove),
                tint = Muted,
            )
        }
        Text(item.product.code, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(item.product.name, fontSize = 12.sp, color = Ink)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(stringResource(R.string.wh_audit_qty), item.qty.toString(), Modifier.weight(1f))
            LabelValue(stringResource(R.string.review_mfg_date), item.mfg.label(), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(stringResource(R.string.review_condition), item.condition, Modifier.weight(1f))
            LabelValue(
                stringResource(R.string.review_warranty),
                stringResource(if (item.inWarranty) R.string.review_yes else R.string.review_no),
                Modifier.weight(1f),
            )
        }
        if (item.issue.isNotBlank()) LabelValue(stringResource(R.string.wh_issue), item.issue)
        if (item.remark.isNotBlank()) LabelValue(stringResource(R.string.review_remark), item.remark)
    }
}

/** "Add extra material received at the warehouse": product, quantity, MFG date, warranty, condition, notes. */
@Composable
internal fun AddItemDialog(
    results: List<Product>,
    searching: Boolean,
    thisYear: Int,
    onSearch: (String) -> Unit,
    onDismiss: () -> Unit,
    onAdd: (WarehouseAddedItem) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var product by remember { mutableStateOf<Product?>(null) }
    var qty by remember { mutableStateOf("") }
    var mfg by remember { mutableStateOf<MfgPick?>(null) }
    var inWarranty by remember { mutableStateOf<Boolean?>(null) }
    var condition by remember { mutableStateOf<String?>(null) }
    var issue by remember { mutableStateOf("") }
    var remark by remember { mutableStateOf("") }
    var tried by remember { mutableStateOf(false) }
    var mfgOpen by remember { mutableStateOf(false) }

    val quantity = qty.toIntOrNull()?.takeIf { it > 0 }
    val required = stringResource(R.string.dispatch_required)

    KeyboardSafeDialog(onDismiss) {
        Surface(shape = RoundedCornerShape(18.dp), color = Color.White) {
            Column(Modifier.heightIn(max = 640.dp)) {
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.wh_add_item), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                        Text(stringResource(R.string.wh_add_hint), fontSize = 11.sp, color = Muted)
                    }

                    LabeledField(
                        stringResource(R.string.wh_product),
                        required = true,
                        error = if (tried && product == null) required else null,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LedureTextField(
                                value = query,
                                onValueChange = {
                                    query = it
                                    product = null
                                    onSearch(it)
                                },
                                placeholder = stringResource(R.string.wh_product_hint),
                                leadingIcon = Icons.Filled.Search,
                                isError = tried && product == null,
                            )
                            if (searching) Text(stringResource(R.string.wh_searching), fontSize = 11.sp, color = Muted)
                            if (product == null && results.isNotEmpty()) {
                                Surface(shape = RoundedCornerShape(10.dp), color = Color.White, border = BorderStroke(1.dp, FieldBorder)) {
                                    Column {
                                        results.forEach { found ->
                                            Text(
                                                "${found.code} · ${found.name}",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        product = found
                                                        query = "${found.code} · ${found.name}"
                                                        onSearch("")
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                fontSize = 13.sp,
                                                color = Ink,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LabeledField(
                        stringResource(R.string.audit_qty),
                        required = true,
                        error = if (tried && quantity == null) required else null,
                    ) {
                        LedureTextField(
                            value = qty,
                            onValueChange = { qty = it.filter(Char::isDigit).take(6) },
                            placeholder = stringResource(R.string.wh_qty_hint),
                            keyboardOptions = NumberKeyboard,
                            isError = tried && quantity == null,
                        )
                    }

                    LabeledField(
                        stringResource(R.string.audit_mfg_date),
                        required = true,
                        error = if (tried && mfg == null) required else null,
                    ) {
                        ClickableField(
                            text = mfg?.label(),
                            placeholder = stringResource(R.string.audit_mfg_date_pick),
                            trailingIcon = Icons.Outlined.CalendarMonth,
                            onClick = { mfgOpen = true },
                            isError = tried && mfg == null,
                        )
                    }

                    LabeledField(
                        stringResource(R.string.audit_warranty),
                        required = true,
                        error = if (tried && inWarranty == null) required else null,
                    ) {
                        DropdownField(
                            selected = inWarranty,
                            options = listOf(true, false),
                            optionLabel = { stringResource(if (it) R.string.audit_warranty_in else R.string.audit_warranty_out) },
                            placeholder = stringResource(R.string.audit_select),
                            onSelect = { inWarranty = it },
                            isError = tried && inWarranty == null,
                        )
                    }

                    LabeledField(
                        stringResource(R.string.wh_condition),
                        required = true,
                        error = if (tried && condition == null) required else null,
                    ) {
                        DropdownField(
                            selected = condition,
                            options = SampleAuditCatalog.conditions,
                            optionLabel = { it },
                            placeholder = stringResource(R.string.audit_select),
                            onSelect = { condition = it },
                            isError = tried && condition == null,
                        )
                    }

                    LabeledField(stringResource(R.string.wh_issue)) {
                        LedureTextField(issue, { issue = it }, stringResource(R.string.wh_issue_hint))
                    }
                    LabeledField(stringResource(R.string.audit_remark)) {
                        LedureTextField(remark, { remark = it }, stringResource(R.string.wh_remark_hint))
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.sheet_cancel), color = Ink) }
                    Surface(
                        onClick = {
                            tried = true
                            val p = product
                            val m = mfg
                            val w = inWarranty
                            val c = condition
                            if (p != null && quantity != null && m != null && w != null && c != null) {
                                onAdd(WarehouseAddedItem(p, quantity, m, w, c, issue.trim(), remark.trim()))
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = Green500,
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                            Text(
                                stringResource(R.string.wh_add_item),
                                modifier = Modifier.padding(start = 6.dp),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }

    if (mfgOpen) {
        MfgDatePickerDialog(
            current = mfg,
            maxYear = thisYear,
            minYear = thisYear - 15,
            onApply = {
                mfg = it
                mfgOpen = false
            },
            onClear = {
                mfg = null
                mfgOpen = false
            },
            onDismiss = { mfgOpen = false },
        )
    }
}

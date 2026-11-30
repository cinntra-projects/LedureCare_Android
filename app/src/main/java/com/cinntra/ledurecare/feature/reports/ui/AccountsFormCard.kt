package com.cinntra.ledurecare.feature.reports.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.ui.ClickableField
import com.cinntra.ledurecare.core.ui.confirmedSubmit
import com.cinntra.ledurecare.core.ui.DropdownField
import com.cinntra.ledurecare.core.ui.LabeledField
import com.cinntra.ledurecare.core.ui.LedureDatePickerDialog
import com.cinntra.ledurecare.core.ui.LedureTextField
import com.cinntra.ledurecare.core.ui.PrimaryButton
import com.cinntra.ledurecare.core.ui.numericDate
import com.cinntra.ledurecare.feature.reports.domain.AccountsForm
import com.cinntra.ledurecare.feature.reports.domain.AccountsLineForm
import com.cinntra.ledurecare.feature.reports.domain.DliDetail
import com.cinntra.ledurecare.feature.reports.domain.SapLocation
import com.cinntra.ledurecare.ui.theme.FieldBg
import com.cinntra.ledurecare.ui.theme.FieldBorder
import com.cinntra.ledurecare.ui.theme.Green600
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted
import java.math.BigDecimal
import java.time.LocalDate

private val DecimalKeys = KeyboardOptions(keyboardType = KeyboardType.Decimal)

/** The item search and the add action of the accounts review's Add item (the same dialog as the warehouse's). */
data class AccountsItemSearch(
    val results: List<com.cinntra.ledurecare.feature.audit.domain.Product> = emptyList(),
    val searching: Boolean = false,
    val onSearch: (String) -> Unit = {},
    val onClear: () -> Unit = {},
    val onAdd: (WarehouseAddedItem) -> Unit = {},
)

/** A number as money, with trailing zeros dropped: 993.20 as ₹993.2. */
internal fun money(value: BigDecimal): String = "₹" + value.setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

/** Keeps only the digits and one decimal point. */
private fun String.decimal(): String {
    var dot = false
    return filter { c -> if (c == '.') (!dot).also { dot = true } else c.isDigit() }.take(12)
}

/**
 * The accounts team's review of a DLI at accounts: the invoice reference, each item's quantity, price, discount and
 * SAP location, the head discount, remarks, and the totals worked out from them.
 */
@Composable
internal fun AccountsFormCard(
    detail: DliDetail,
    form: AccountsForm,
    locations: List<SapLocation>,
    showErrors: Boolean,
    onChange: ((AccountsForm) -> AccountsForm) -> Unit,
    onSubmit: () -> Unit,
    search: AccountsItemSearch = AccountsItemSearch(),
    onRemoveLine: (Int) -> Unit = {},
    isSubmitting: Boolean = false,
) {
    var pickDate by remember { mutableStateOf(false) }
    var addOpen by remember { mutableStateOf(false) }
    var showAddress by remember { mutableStateOf(false) }
    val required = stringResource(R.string.dispatch_required)

    SectionCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.accounts_review_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(stringResource(R.string.accounts_form_hint), fontSize = 11.sp, color = Muted)
            }

            LabeledField(
                stringResource(R.string.accounts_ref_no),
                required = true,
                error = if (showErrors && form.refNo.isBlank()) required else null,
            ) {
                LedureTextField(
                    form.refNo,
                    { v -> onChange { it.copy(refNo = v) } },
                    stringResource(R.string.accounts_ref_no_hint),
                    isError = showErrors && form.refNo.isBlank(),
                )
            }
            LabeledField(
                stringResource(R.string.accounts_ref_date),
                required = true,
                error = if (showErrors && form.refDate == null) required else null,
            ) {
                ClickableField(
                    text = form.refDate?.numericDate(),
                    placeholder = stringResource(R.string.accounts_ref_date_hint),
                    trailingIcon = Icons.Outlined.CalendarMonth,
                    onClick = { pickDate = true },
                    isError = showErrors && form.refDate == null,
                )
            }

            OutlineAction(stringResource(R.string.wh_add_item), Icons.Outlined.Add, active = false) { addOpen = true }

            if (detail.warehouse.isNotBlank()) LabelValue(stringResource(R.string.detail_warehouse), detail.warehouse)
            if (detail.warehouseAddress.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.accounts_warehouse_address), fontSize = 11.sp, color = Muted)
                    Text(
                        detail.warehouseAddress,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        maxLines = if (showAddress) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(if (showAddress) R.string.accounts_read_less else R.string.accounts_read_more),
                        modifier = Modifier.clickable { showAddress = !showAddress },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Green600,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                form.lines.forEachIndexed { index, line ->
                    val item = detail.items.getOrNull(index)
                    LineCard(
                        code = item?.code ?: line.added?.product?.code.orEmpty(),
                        name = item?.name ?: line.added?.product?.name.orEmpty(),
                        hsn = item?.hsn ?: line.added?.product?.hsn.orEmpty(),
                        added = item == null,
                        onRemove = { onRemoveLine(index) },
                        line = line,
                        warehouse = detail.warehouse,
                        locations = locations,
                        showErrors = showErrors,
                        onChange = { change ->
                            onChange { f -> f.copy(lines = f.lines.mapIndexed { i, l -> if (i == index) change(l) else l }) }
                        },
                    )
                }
            }

            LabeledField(stringResource(R.string.accounts_head_discount_percent)) {
                LedureTextField(
                    form.headDiscountPercent,
                    { v -> onChange { it.copy(headDiscountPercent = v.decimal()) } },
                    "0",
                    keyboardOptions = DecimalKeys,
                )
            }
            LabeledField(stringResource(R.string.dispatch_remarks)) {
                LedureTextField(
                    value = form.remarks,
                    onValueChange = { v -> onChange { it.copy(remarks = v) } },
                    placeholder = stringResource(R.string.dispatch_remarks_hint),
                    singleLine = false,
                )
            }

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TotalRow(stringResource(R.string.accounts_subtotal), money(form.subtotal), bold = false)
                TotalRow(stringResource(R.string.accounts_head_discount), "- " + money(form.headDiscountAmount), bold = false)
                TotalRow(stringResource(R.string.accounts_final_price), money(form.finalPrice), bold = true)
            }

            val ask = confirmedSubmit(ready = form.isComplete, onSubmit = onSubmit)
            PrimaryButton(stringResource(R.string.accounts_submit), ask, isLoading = isSubmitting, modifier = Modifier.height(48.dp))
        }
    }

    if (addOpen) {
        AddItemDialog(
            results = search.results,
            searching = search.searching,
            thisYear = LocalDate.now().year,
            onSearch = search.onSearch,
            onDismiss = {
                addOpen = false
                search.onClear()
            },
            onAdd = { item ->
                addOpen = false
                search.onClear()
                search.onAdd(item)
            },
        )
    }

    if (pickDate) {
        LedureDatePickerDialog(form.refDate ?: LocalDate.now(), { pickDate = false }) { d ->
            pickDate = false
            onChange { it.copy(refDate = d) }
        }
    }
}

@Composable
private fun TotalRow(label: String, value: String, bold: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), fontSize = if (bold) 15.sp else 13.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Normal, color = Ink)
        Text(value, fontSize = if (bold) 16.sp else 13.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold, color = Ink, textAlign = TextAlign.End)
    }
}

@Composable
private fun LineCard(
    code: String,
    name: String,
    hsn: String,
    added: Boolean,
    onRemove: () -> Unit,
    line: AccountsLineForm,
    warehouse: String,
    locations: List<SapLocation>,
    showErrors: Boolean,
    onChange: ((AccountsLineForm) -> AccountsLineForm) -> Unit,
) {
    val noLocation = showErrors && line.locationCode == null
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FieldBg)
            .border(1.dp, FieldBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (added) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.accounts_added_by), modifier = Modifier.weight(1f), fontSize = 11.sp, color = Muted)
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.wh_remove_item),
                    modifier = Modifier.size(18.dp).clickable(onClick = onRemove),
                    tint = Muted,
                )
            }
        }
        Text(code, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(name, fontSize = 12.sp, color = Ink)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledField(stringResource(R.string.accounts_qty), Modifier.weight(1f)) {
                LedureTextField(line.qty, { v -> onChange { it.copy(qty = v.filter(Char::isDigit).take(6)) } }, "0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            LabeledField(stringResource(R.string.accounts_unit_price), Modifier.weight(1f)) {
                LedureTextField(line.price, { v -> onChange { it.copy(price = v.decimal()) } }, "0", keyboardOptions = DecimalKeys)
            }
            LabeledField(stringResource(R.string.accounts_discount), Modifier.weight(1f)) {
                LedureTextField(line.discountPercent, { v -> onChange { it.copy(discountPercent = v.decimal()) } }, "0", keyboardOptions = DecimalKeys)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(stringResource(R.string.accounts_tax_code), line.taxCode, Modifier.weight(1f))
            LabelValue(stringResource(R.string.accounts_total), money(line.total), Modifier.weight(1f))
            LabelValue(stringResource(R.string.detail_warehouse), warehouse, Modifier.weight(1f))
        }
        LabeledField(stringResource(R.string.accounts_sap_loc), required = true, error = if (noLocation) stringResource(R.string.dispatch_required) else null) {
            DropdownField(
                selected = locations.firstOrNull { it.code == line.locationCode },
                options = locations,
                optionLabel = { it.label },
                placeholder = stringResource(R.string.audit_select),
                onSelect = { chosen -> onChange { it.copy(locationCode = chosen.code) } },
                isError = noLocation,
            )
        }
        if (hsn.isNotBlank()) LabelValue(stringResource(R.string.accounts_hsn), hsn)
    }
}

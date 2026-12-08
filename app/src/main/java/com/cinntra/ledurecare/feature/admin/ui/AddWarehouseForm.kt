package com.cinntra.ledurecare.feature.admin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.ui.ConfirmDialog
import com.cinntra.ledurecare.core.ui.DropdownField
import com.cinntra.ledurecare.core.ui.LabeledField
import com.cinntra.ledurecare.core.ui.LedureTextField
import com.cinntra.ledurecare.core.ui.PrimaryButton
import com.cinntra.ledurecare.feature.admin.domain.IndianStates
import com.cinntra.ledurecare.feature.admin.domain.WarehouseField
import com.cinntra.ledurecare.feature.admin.domain.WarehouseForm
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted
import com.cinntra.ledurecare.ui.theme.PageBg

private val PlainKeys = KeyboardOptions(keyboardType = KeyboardType.Text)
private val EmailKeys = KeyboardOptions(keyboardType = KeyboardType.Email)
private val PhoneKeys = KeyboardOptions(keyboardType = KeyboardType.Phone)
private val DigitKeys = KeyboardOptions(keyboardType = KeyboardType.Number)

/** The Add warehouse form of the admin: contact and tax details, an optional corporate address, and the dispatch address. */
@Composable
fun AddWarehouseDialog(onDismiss: () -> Unit, isSaving: Boolean, onSave: (WarehouseForm) -> Unit) {
    var form by remember { mutableStateOf(WarehouseForm()) }
    var tried by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val missing = if (tried) form.missing() else emptySet()
    val required = stringResource(R.string.dispatch_required)
    fun err(field: WarehouseField) = if (field in missing) required else null

    if (confirm) ConfirmDialog(onConfirm = { confirm = false; onSave(form) }, onDismiss = { confirm = false })

    // Shown over the tab inside the app's own window, not in a separate dialog window: on Android 15+ (targetSdk 35/36) a
    // dialog window draws behind the navigation buttons and its insets are unreliable, which hid the Save button.
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().zIndex(1f)) {
        Surface(Modifier.fillMaxSize(), color = PageBg) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().background(Color.White).padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.wf_title), modifier = Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.sheet_cancel), modifier = Modifier.size(22.dp), tint = Muted)
                    }
                }

                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Field(R.string.wf_name, form.name, R.string.wf_name_hint, required = true, error = err(WarehouseField.Name)) { form = form.copy(name = it) }
                    Field(R.string.wf_email, form.email, R.string.wf_email_hint, required = true, error = err(WarehouseField.Email), keyboard = EmailKeys) {
                        form = form.copy(email = it)
                    }
                    Field(R.string.wf_phone, form.phone, R.string.wf_phone_hint, required = true, error = err(WarehouseField.Phone), keyboard = PhoneKeys) {
                        form = form.copy(phone = it.filter { c -> c.isDigit() || c == '+' || c == '-' || c == ' ' }.take(15))
                    }
                    Field(R.string.wf_pan, form.pan, R.string.wf_pan_hint) { form = form.copy(pan = it.uppercase().take(10)) }
                    Field(R.string.wf_gstin, form.gstin, R.string.wf_gstin_hint) { form = form.copy(gstin = it.uppercase().take(15)) }
                    Field(R.string.wf_cin, form.cin, R.string.wf_cin_hint) { form = form.copy(cin = it.uppercase().take(21)) }

                    Row(verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                        Text(stringResource(R.string.wf_corporate), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text(" " + stringResource(R.string.wf_optional), fontSize = 13.sp, color = Muted)
                    }
                    Field(R.string.wf_address, form.corporateAddress, R.string.wf_corporate_address_hint) { form = form.copy(corporateAddress = it) }
                    TwoColumns(
                        left = { Field(R.string.wf_city, form.corporateCity, R.string.wf_city_hint) { form = form.copy(corporateCity = it) } },
                        right = { StateField(form.corporateState, null) { form = form.copy(corporateState = it) } },
                    )
                    TwoColumns(
                        left = {
                            Field(R.string.wf_pincode, form.corporatePincode, R.string.wf_pincode_hint, keyboard = DigitKeys) {
                                form = form.copy(corporatePincode = it.filter(Char::isDigit).take(6))
                            }
                        },
                        right = { Field(R.string.wf_country, form.corporateCountry, R.string.wf_country_hint) { form = form.copy(corporateCountry = it) } },
                    )

                    Text(stringResource(R.string.wf_dispatch), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Field(R.string.wf_address, form.dispatchAddress, R.string.wf_dispatch_address_hint, required = true, error = err(WarehouseField.DispatchAddress)) {
                        form = form.copy(dispatchAddress = it)
                    }
                    TwoColumns(
                        left = {
                            Field(R.string.wf_city, form.dispatchCity, R.string.wf_city_hint, required = true, error = err(WarehouseField.DispatchCity)) {
                                form = form.copy(dispatchCity = it)
                            }
                        },
                        right = { StateField(form.dispatchState, err(WarehouseField.DispatchState), required = true) { form = form.copy(dispatchState = it) } },
                    )
                    TwoColumns(
                        left = {
                            Field(R.string.wf_pincode, form.dispatchPincode, R.string.wf_pincode_hint, required = true, error = err(WarehouseField.DispatchPincode), keyboard = DigitKeys) {
                                form = form.copy(dispatchPincode = it.filter(Char::isDigit).take(6))
                            }
                        },
                        right = { Field(R.string.wf_country, form.dispatchCountry, R.string.wf_country_hint) { form = form.copy(dispatchCountry = it) } },
                    )
                }

                Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 10.dp)) {
                    PrimaryButton(
                        stringResource(R.string.wf_save),
                        onClick = {
                            tried = true
                            if (form.missing().isEmpty()) confirm = true
                        },
                        isLoading = isSaving,
                        modifier = Modifier.height(52.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Field(
    label: Int,
    value: String,
    hint: Int,
    required: Boolean = false,
    error: String? = null,
    keyboard: KeyboardOptions = PlainKeys,
    onChange: (String) -> Unit,
) {
    LabeledField(stringResource(label), required = required, error = error) {
        LedureTextField(value, onChange, stringResource(hint), keyboardOptions = keyboard, isError = error != null)
    }
}

@Composable
private fun StateField(selected: String, error: String?, required: Boolean = false, onSelect: (String) -> Unit) {
    LabeledField(stringResource(R.string.wf_state), required = required, error = error) {
        DropdownField(
            selected = selected.ifBlank { null },
            options = IndianStates,
            optionLabel = { it },
            placeholder = stringResource(R.string.wf_state_hint),
            onSelect = onSelect,
            isError = error != null,
        )
    }
}

@Composable
private fun TwoColumns(left: @Composable () -> Unit, right: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) { left() }
        Column(Modifier.weight(1f)) { right() }
    }
}

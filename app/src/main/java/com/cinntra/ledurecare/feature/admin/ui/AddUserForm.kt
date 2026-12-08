package com.cinntra.ledurecare.feature.admin.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.ui.ConfirmDialog
import com.cinntra.ledurecare.core.ui.KeyboardSafeDialog
import com.cinntra.ledurecare.core.ui.DropdownField
import com.cinntra.ledurecare.core.ui.ErrorBox
import com.cinntra.ledurecare.core.ui.LabeledField
import com.cinntra.ledurecare.core.ui.LedureTextField
import com.cinntra.ledurecare.core.ui.PrimaryButton
import com.cinntra.ledurecare.core.ui.asMessage
import com.cinntra.ledurecare.feature.admin.domain.StaticRoles
import com.cinntra.ledurecare.feature.admin.domain.UserField
import com.cinntra.ledurecare.feature.admin.domain.UserForm
import com.cinntra.ledurecare.ui.theme.FieldBg
import com.cinntra.ledurecare.ui.theme.FieldBorder
import com.cinntra.ledurecare.ui.theme.Green500
import com.cinntra.ledurecare.ui.theme.GreenMint
import com.cinntra.ledurecare.ui.theme.PlanGreen
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted
import com.cinntra.ledurecare.ui.theme.PageBg
import com.cinntra.ledurecare.ui.theme.Placeholder

private val PlainKeys = KeyboardOptions(keyboardType = KeyboardType.Text)
private val EmailKeys = KeyboardOptions(keyboardType = KeyboardType.Email)
private val PhoneKeys = KeyboardOptions(keyboardType = KeyboardType.Phone)

/** The Add user form of the admin. Zones and branches come from the business-partner server. */
@Composable
fun AddUserDialog(
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    viewModel: AddUserViewModel = hiltViewModel(),
) {
    val choices by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // The view model outlives the dialog, so only a save made while this dialog is open closes it.
    val savedAtOpen = remember { choices.savedCount }
    LaunchedEffect(choices.savedCount) {
        if (choices.savedCount > savedAtOpen) onSaved()
    }
    choices.saveError?.let { error ->
        val text = error.asMessage()
        LaunchedEffect(error) {
            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            viewModel.saveErrorShown()
        }
    }
    var form by remember { mutableStateOf(UserForm()) }
    var tried by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    val missing = if (tried) form.missing() else emptySet()
    val required = stringResource(R.string.dispatch_required)
    fun err(field: UserField) = if (field in missing) required else null

    if (confirm) ConfirmDialog(onConfirm = { confirm = false; viewModel.create(form) }, onDismiss = { confirm = false })

    // Shown over the tab inside the app's own window, not in a separate dialog window: on Android 15+ (targetSdk 35/36) a
    // dialog window draws behind the navigation buttons and its insets are unreliable, which hid the Save button.
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().zIndex(1f)) {
        Surface(Modifier.fillMaxSize(), color = PageBg) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().background(Color.White).padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.uf_title), modifier = Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.sheet_cancel), modifier = Modifier.size(22.dp), tint = Muted)
                    }
                }

                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    LabeledField(stringResource(R.string.uf_name), required = true, error = err(UserField.Name)) {
                        LedureTextField(form.name, { form = form.copy(name = it) }, stringResource(R.string.uf_name_hint), keyboardOptions = PlainKeys, isError = UserField.Name in missing)
                    }
                    LabeledField(stringResource(R.string.uf_email), required = true, error = err(UserField.Email)) {
                        LedureTextField(form.email, { form = form.copy(email = it.trim()) }, stringResource(R.string.uf_email_hint), keyboardOptions = EmailKeys, isError = UserField.Email in missing)
                    }
                    LabeledField(stringResource(R.string.uf_role), required = true, error = err(UserField.Role)) {
                        DropdownField(
                            selected = form.role,
                            options = choices.roles,
                            optionLabel = { it.name },
                            placeholder = stringResource(R.string.uf_role_hint),
                            onSelect = { form = form.copy(role = it) },
                            isError = UserField.Role in missing,
                        )
                    }
                    LabeledField(stringResource(R.string.uf_phone), required = true, error = err(UserField.Phone)) {
                        LedureTextField(
                            form.phone,
                            { form = form.copy(phone = it.filter { c -> c.isDigit() || c == '+' || c == '-' || c == ' ' }.take(15)) },
                            stringResource(R.string.uf_phone_hint),
                            keyboardOptions = PhoneKeys,
                            isError = UserField.Phone in missing,
                        )
                    }
                    LabeledField(stringResource(R.string.uf_employee_code)) {
                        LedureTextField(form.employeeCode, { form = form.copy(employeeCode = it) }, stringResource(R.string.uf_employee_code_hint), keyboardOptions = PlainKeys)
                    }
                    LabeledField(stringResource(R.string.uf_password), required = true, error = err(UserField.Password)) {
                        LedureTextField(
                            value = form.password,
                            onValueChange = { form = form.copy(password = it) },
                            placeholder = stringResource(R.string.uf_password_hint),
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailing = {
                                Icon(
                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = stringResource(R.string.uf_toggle_password),
                                    modifier = Modifier.size(20.dp).clickable { showPassword = !showPassword },
                                    tint = Muted,
                                )
                            },
                            isError = UserField.Password in missing,
                        )
                    }

                    if (choices.error != null && !choices.isLoading) {
                        ErrorBox(choices.error!!, viewModel::load)
                    }
                    MultiSelectField(
                        label = stringResource(R.string.uf_zones),
                        placeholder = stringResource(R.string.uf_zones_hint),
                        options = choices.zones.map { it.name },
                        selected = form.zones,
                        onChange = { form = form.copy(zones = it) },
                        error = err(UserField.Zones),
                        loading = choices.isLoading,
                    )
                    MultiSelectField(
                        label = stringResource(R.string.uf_branches),
                        placeholder = stringResource(R.string.uf_branches_hint),
                        options = choices.branches.map { it.name },
                        selected = form.branches,
                        onChange = { form = form.copy(branches = it) },
                        error = err(UserField.Branches),
                        loading = choices.isLoading,
                    )
                }

                Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 10.dp)) {
                    PrimaryButton(
                        stringResource(R.string.uf_save),
                        onClick = {
                            tried = true
                            if (form.missing().isEmpty()) confirm = true
                        },
                        isLoading = choices.isSaving,
                        modifier = Modifier.height(52.dp),
                    )
                }
            }
        }
    }
}

/** A field that shows what is chosen and opens a checklist (with a search box) to choose several. Required, as in the web form. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiSelectField(
    label: String,
    placeholder: String,
    options: List<String>,
    selected: Set<String>,
    onChange: (Set<String>) -> Unit,
    error: String?,
    loading: Boolean,
) {
    var open by remember { mutableStateOf(false) }
    LabeledField(label, required = true, error = error) {
        Surface(
            onClick = { if (!loading) open = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            color = FieldBg,
            border = BorderStroke(if (error != null) 1.5.dp else 1.dp, if (error != null) com.cinntra.ledurecare.ui.theme.ErrorRed else FieldBorder),
        ) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (loading || selected.isEmpty()) {
                    Text(
                        text = if (loading) stringResource(R.string.uf_loading) else placeholder,
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp,
                        color = Placeholder,
                    )
                } else {
                    // What is chosen, as chips that can be removed one by one.
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        selected.sorted().forEach { item ->
                            Surface(shape = RoundedCornerShape(50), color = GreenMint) {
                                Row(Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(item, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PlanGreen, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp))
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = null,
                                        modifier = Modifier.padding(start = 4.dp).size(14.dp).clickable { onChange(selected - item) },
                                        tint = PlanGreen,
                                    )
                                }
                            }
                        }
                    }
                }
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(20.dp), tint = Muted)
            }
        }
    }
    if (open) {
        MultiSelectDialog(label, options, selected, onDone = { onChange(it); open = false }, onDismiss = { open = false })
    }
}

@Composable
private fun MultiSelectDialog(
    title: String,
    options: List<String>,
    initial: Set<String>,
    onDone: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var picked by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    val shown = options.filter { query.isBlank() || it.contains(query, ignoreCase = true) }
    KeyboardSafeDialog(onDismiss) {
        Surface(shape = RoundedCornerShape(18.dp), color = Color.White) {
            Column(Modifier.heightIn(max = 600.dp).padding(vertical = 16.dp)) {
                Text(title, modifier = Modifier.padding(horizontal = 18.dp), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Box(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                    LedureTextField(query, { query = it }, stringResource(R.string.uf_search))
                }
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(shown) { option ->
                        val on = option in picked
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { picked = if (on) picked - option else picked + option }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = on, onCheckedChange = { picked = if (it) picked + option else picked - option }, colors = CheckboxDefaults.colors(checkedColor = Green500))
                            Text(option, fontSize = 13.sp, color = Ink)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { picked = emptySet() }) { Text(stringResource(R.string.uf_clear), color = Muted) }
                    TextButton(onClick = { onDone(picked) }) { Text(stringResource(R.string.uf_done), color = Green500, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

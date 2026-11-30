package com.cinntra.ledurecare.feature.reports.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.ui.LabeledField
import com.cinntra.ledurecare.core.ui.LedureTextField
import com.cinntra.ledurecare.core.ui.confirmedSubmit
import com.cinntra.ledurecare.feature.reports.domain.Attachment
import com.cinntra.ledurecare.feature.reports.domain.WarehouseCheckInfo
import com.cinntra.ledurecare.feature.reports.domain.WarehouseCheckItem
import com.cinntra.ledurecare.ui.theme.ErrorRed
import com.cinntra.ledurecare.ui.theme.FieldBg
import com.cinntra.ledurecare.ui.theme.FieldBorder
import com.cinntra.ledurecare.ui.theme.Green500
import com.cinntra.ledurecare.ui.theme.GreenMint
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the warehouse recorded, read-only, for the admin: MRN, each item's check, the warehouse's remarks and files. */
@Composable
internal fun WarehouseCheckSummaryCard(check: WarehouseCheckInfo, onOpenAttachment: (Attachment) -> Unit) {
    var showFiles by remember { mutableStateOf(false) }
    val checkedAt = check.checkedAt?.format(DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a", Locale.getDefault()))
    SectionCard {
        CollapsibleColumn(header = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.wh_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                if (checkedAt != null) Text(stringResource(R.string.admin_checked_on, checkedAt), fontSize = 11.sp, color = Muted)
            }
        }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlineAction(
                    stringResource(R.string.review_attachments, check.attachments.size),
                    Icons.Outlined.AttachFile,
                    active = showFiles,
                ) { showFiles = !showFiles }
            }
            if (showFiles) {
                if (check.attachments.isEmpty()) Text(stringResource(R.string.review_no_attachments), fontSize = 11.sp, color = Muted)
                else AttachmentsCard(check.attachments, onOpenAttachment)
            }
            LabelValue(stringResource(R.string.wh_mrn), check.mrn)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                check.items.forEach { CheckedItemCard(it) }
            }
            LabelValue(stringResource(R.string.admin_warehouse_remarks), check.remarks)
        }
    }
}

@Composable
private fun CheckedItemCard(item: WarehouseCheckItem) {
    var expanded by remember { mutableStateOf(false) }
    val yes = stringResource(R.string.review_yes)
    val no = stringResource(R.string.review_no)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (item.addedByWarehouse) GreenMint.copy(alpha = 0.5f) else FieldBg)
            .border(1.dp, if (item.addedByWarehouse) Green500 else FieldBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (item.addedByWarehouse) Text(stringResource(R.string.wh_added_by_warehouse), fontSize = 11.sp, color = Muted)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(stringResource(R.string.wh_checked), if (item.checked || item.addedByWarehouse) yes else no, Modifier.weight(1f))
            LabelValue(stringResource(R.string.admin_code), item.code, Modifier.weight(1f))
        }
        Text(
            item.name,
            fontSize = 12.sp,
            color = Ink,
            maxLines = if (expanded) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp).then(Modifier),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(stringResource(R.string.wh_audit_qty), item.auditQty?.toString().orEmpty(), Modifier.weight(1f))
            LabelValue(stringResource(R.string.review_mfg_date), item.mfgLabel, Modifier.weight(1f))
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(stringResource(R.string.review_condition), item.condition, Modifier.weight(1f))
            LabelValue(stringResource(R.string.wh_qty_at_warehouse), item.receivedQty?.toString().orEmpty(), Modifier.weight(1f))
            LabelValue(stringResource(R.string.wh_condition), item.receivedCondition, Modifier.weight(1f))
        }
        if (item.remark.isNotBlank()) LabelValue(stringResource(R.string.wh_remark_at_warehouse), item.remark)
        if (item.issue.isNotBlank()) LabelValue(stringResource(R.string.wh_issue), item.issue)
    }
}

/** The admin's decision: approve to send the DLI to accounts, or reject it for a re-audit (a remark is required to reject). */
@Composable
internal fun AdminApprovalCard(
    remarks: String,
    showError: Boolean,
    isBusy: Boolean,
    onChange: (String) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    SectionCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.admin_approval_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(stringResource(R.string.admin_approval_hint), fontSize = 11.sp, color = Muted)
            }
            LabeledField(
                stringResource(R.string.dispatch_remarks),
                error = if (showError) stringResource(R.string.admin_reject_needs_remark) else null,
            ) {
                LedureTextField(
                    value = remarks,
                    onValueChange = onChange,
                    placeholder = stringResource(R.string.admin_remarks_hint),
                    singleLine = false,
                    isError = showError,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val askApprove = confirmedSubmit(
                    ready = true,
                    title = stringResource(R.string.confirm_approve_title),
                    message = stringResource(R.string.confirm_approve_message),
                    confirmLabel = stringResource(R.string.confirm_approve_yes),
                    onSubmit = onApprove,
                )
                // A reject without a remark goes straight to the view model, which asks for the remark.
                val askReject = confirmedSubmit(
                    ready = remarks.isNotBlank(),
                    title = stringResource(R.string.confirm_reject_title),
                    message = stringResource(R.string.confirm_reject_message),
                    confirmLabel = stringResource(R.string.confirm_reject_yes),
                    onSubmit = onReject,
                )
                DecisionButton(stringResource(R.string.admin_approve), Icons.Outlined.Check, Green500, !isBusy, askApprove)
                DecisionButton(stringResource(R.string.admin_reject), Icons.Outlined.Close, Color(0xFFC62828), !isBusy, askReject)
            }
        }
    }
}

@Composable
private fun DecisionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, enabled = enabled, shape = RoundedCornerShape(12.dp), color = if (enabled) color else color.copy(alpha = 0.5f)) {
        Row(
            Modifier.height(44.dp).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
            Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

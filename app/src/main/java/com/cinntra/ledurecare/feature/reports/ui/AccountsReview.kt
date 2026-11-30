package com.cinntra.ledurecare.feature.reports.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.feature.reports.domain.AccountsLine
import com.cinntra.ledurecare.feature.reports.domain.AccountsReview
import com.cinntra.ledurecare.feature.reports.domain.AdminDecision
import com.cinntra.ledurecare.ui.theme.ErrorBg
import com.cinntra.ledurecare.ui.theme.ErrorRed
import com.cinntra.ledurecare.ui.theme.FieldBg
import com.cinntra.ledurecare.ui.theme.FieldBorder
import com.cinntra.ledurecare.ui.theme.GreenMint
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted
import com.cinntra.ledurecare.ui.theme.PlanGreen
import java.time.format.DateTimeFormatter
import java.util.Locale

/** "864.00" as "₹864", "86.40" as "₹86.4"; blank stays blank. */
internal fun money(amount: String): String {
    val value = amount.trim().toDoubleOrNull() ?: return amount.trim()
    return "₹" + plain(value)
}

/** "10.00" as "10%"; blank stays blank. */
internal fun percent(value: String): String {
    val number = value.trim().toDoubleOrNull() ?: return value.trim()
    return plain(number) + "%"
}

private fun plain(value: Double): String =
    java.math.BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

private val DateTimeText: DateTimeFormatter get() = DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a", Locale.getDefault())

/** The admin's earlier approve and reject decisions on the DLI, latest first. */
@Composable
internal fun AdminDecisionsCard(decisions: List<AdminDecision>) {
    SectionCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.accounts_decisions_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(stringResource(R.string.accounts_decisions_hint), fontSize = 11.sp, color = Muted)
            }
            decisions.forEachIndexed { index, decision ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FieldBg)
                        .border(1.dp, FieldBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LabelValue("#", (index + 1).toString(), Modifier.weight(0.4f))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.accounts_decision), fontSize = 11.sp, color = Muted)
                            DecisionChip(decision.approved)
                        }
                    }
                    LabelValue(stringResource(R.string.dispatch_remarks), decision.remarks)
                    LabelValue(stringResource(R.string.accounts_decided_at), decision.decidedAt?.format(DateTimeText).orEmpty())
                }
            }
        }
    }
}

@Composable
private fun DecisionChip(approved: Boolean) {
    Surface(shape = RoundedCornerShape(50), color = if (approved) GreenMint else ErrorBg) {
        Text(
            stringResource(if (approved) R.string.accounts_approved else R.string.accounts_rejected),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (approved) PlanGreen else ErrorRed,
        )
    }
}

/** Accounts' review of the amounts: the totals and, for each item, what accounts billed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountsReviewCard(review: AccountsReview) {
    val reviewedAt = review.reviewedAt?.format(DateTimeText)
    SectionCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.accounts_review_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                val by = review.approvedBy.ifBlank { stringResource(R.string.accounts_team) }
                Text(
                    if (reviewedAt != null) stringResource(R.string.accounts_approved_by_on, by, reviewedAt)
                    else stringResource(R.string.accounts_approved_by, by),
                    fontSize = 11.sp,
                    color = Muted,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabelValue(stringResource(R.string.accounts_subtotal), money(review.subtotal))
                    LabelValue(stringResource(R.string.accounts_head_discount_percent), percent(review.headDiscountPercent))
                    LabelValue(stringResource(R.string.accounts_head_discount_amount), money(review.headDiscountAmount))
                    LabelValue(stringResource(R.string.accounts_final_price), money(review.finalPrice))
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                review.lines.forEach { BilledLineCard(it) }
            }
        }
    }
}

@Composable
private fun BilledLineCard(line: AccountsLine) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FieldBg)
            .border(1.dp, FieldBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(line.code, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(line.name, fontSize = 12.sp, color = Ink)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(stringResource(R.string.wh_audit_qty), line.auditQty, Modifier.weight(1f))
            LabelValue(stringResource(R.string.accounts_accepted_qty), line.acceptedQty, Modifier.weight(1f))
            LabelValue(stringResource(R.string.accounts_price), money(line.price), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelValue(stringResource(R.string.accounts_item_discount), percent(line.itemDiscountPercent), Modifier.weight(1f))
            LabelValue(stringResource(R.string.accounts_tax_code), line.taxCode, Modifier.weight(1f))
            LabelValue(stringResource(R.string.accounts_total), money(line.total), Modifier.weight(1f))
        }
        if (line.warehouse.isNotBlank()) LabelValue(stringResource(R.string.detail_warehouse), line.warehouse)
    }
}

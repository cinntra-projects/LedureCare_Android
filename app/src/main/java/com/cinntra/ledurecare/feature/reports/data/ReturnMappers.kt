package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.feature.reports.domain.AccountsReview
import com.cinntra.ledurecare.feature.reports.domain.AccountsLine
import com.cinntra.ledurecare.feature.reports.domain.AdminDecision
import com.cinntra.ledurecare.feature.reports.domain.Attachment
import com.cinntra.ledurecare.feature.reports.domain.AttachmentKind
import com.cinntra.ledurecare.feature.reports.domain.Dli
import com.cinntra.ledurecare.feature.reports.domain.DliDetail
import com.cinntra.ledurecare.feature.reports.domain.DliItem
import com.cinntra.ledurecare.feature.reports.domain.DispatchInfo
import com.cinntra.ledurecare.feature.reports.domain.ReturnStatus
import com.cinntra.ledurecare.feature.reports.domain.SapStatus
import com.cinntra.ledurecare.feature.reports.domain.StatusChange
import com.cinntra.ledurecare.feature.reports.domain.WarehouseCheckInfo
import com.cinntra.ledurecare.feature.reports.domain.WarehouseCheckItem
import com.cinntra.ledurecare.feature.reports.domain.buildTracker
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Accepts both `2026-10-09` and `2026-10-09T11:24:58+05:30`. */
internal fun parseDate(value: String?): LocalDate? =
    value?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

private val SlaBreachKeys = listOf("sla_breached", "breached", "is_breached", "breach", "over_sla", "is_over_sla", "overdue", "is_overdue")

/** The `sla` object's shape is not documented; any known "breached" flag set to true counts. */
internal fun JsonObject?.isOverSla(): Boolean =
    this != null && SlaBreachKeys.any { (this[it] as? JsonPrimitive)?.booleanOrNull == true }

private fun daysSince(since: LocalDate?, today: LocalDate): Int =
    since?.let { ChronoUnit.DAYS.between(it, today).toInt().coerceAtLeast(0) } ?: 0

/** Null for drafts and for statuses this app does not know. */
internal fun ReturnListDto.toDomain(today: LocalDate): Dli? {
    val parsedStatus = ReturnStatus.fromCode(status)
    if (isDraft || parsedStatus == null) return null
    val audit = parseDate(auditDate)
    return Dli(
        id = id,
        dliNo = dliNo.orEmpty(),
        dealerName = dealerName.orEmpty(),
        bpCode = bpCode.orEmpty(),
        status = parsedStatus,
        auditDate = audit,
        itemsCount = itemsCount,
        daysInStage = daysSince(parseDate(statusChangedAt) ?: audit, today),
        isOverSla = sla.isOverSla(),
        auditedBy = createdByName?.takeIf { it.isNotBlank() },
        isEditable = isEditable,
        sapStatus = sapPushStatus.toSapStatus(),
    )
}

internal fun AttachmentDto.toDomain(isAuditForm: Boolean): Attachment? {
    val link = url?.takeIf { it.isNotBlank() } ?: return null
    val name = originalName?.takeIf { it.isNotBlank() } ?: link.substringAfterLast('/')
    val type = contentType.orEmpty()
    val kind = when {
        type.contains("pdf", ignoreCase = true) || name.endsWith(".pdf", ignoreCase = true) -> AttachmentKind.Pdf
        type.startsWith("image", ignoreCase = true) -> AttachmentKind.Image
        else -> AttachmentKind.Other
    }
    return Attachment(id = id, name = name, url = link, kind = kind, isAuditForm = isAuditForm)
}

/** Reads `attachments: [...]` out of the dispatch / warehouse-receipt sections, ignoring other shapes. */
private fun JsonObject?.attachments(json: Json): List<AttachmentDto> =
    (this?.get("attachments") as? JsonArray).orEmpty().mapNotNull {
        runCatching { json.decodeFromJsonElement(AttachmentDto.serializer(), it) }.getOrNull()
    }

/** A stage that was reached has a date; one still "waiting" has none. */
internal fun TrackerEntryDto.toChange(): StatusChange? {
    val to = status ?: return null
    if (state.equals("waiting", ignoreCase = true)) return null
    val date = parseDate(at) ?: return null
    return StatusChange(to, date)
}

internal fun ReturnDetailDto.toDomain(
    json: Json,
    changes: List<StatusChange>,
    auditedBy: String?,
    today: LocalDate,
): DliDetail? {
    val parsedStatus = ReturnStatus.fromCode(status) ?: return null
    val audit = parseDate(auditDate)
    val since = parseDate(statusChangedAt) ?: changes.lastOrNull { it.toStatus == parsedStatus.code }?.date ?: audit
    val attachments = photos.mapNotNull { it.toDomain(isAuditForm = true) } +
        (dispatch.attachments(json) + warehouseReceipt.attachments(json)).mapNotNull { it.toDomain(isAuditForm = false) }
    return DliDetail(
        id = id,
        dliNo = dliNo.orEmpty(),
        dealerName = dealerName.orEmpty(),
        status = parsedStatus,
        daysInStage = daysSince(since, today),
        stageSince = since,
        isOverSla = sla.isOverSla(),
        customerCode = customerCode?.takeIf { it.isNotBlank() } ?: bpCode.orEmpty(),
        // The detail answer does not name the auditor; the list does, and the audit photos say who uploaded them.
        auditedBy = auditedBy ?: photos.firstNotNullOfOrNull { it.uploadedByName?.takeIf(String::isNotBlank) },
        auditDate = audit,
        totalBox = totalBox,
        totalQty = totalQty,
        warehouse = warehouse?.takeIf { it.isNotBlank() } ?: warehouseAddress?.name.orEmpty(),
        warehouseAddress = warehouseAddress?.fullAddress().orEmpty(),
        warehouseState = warehouseAddress?.taxState().orEmpty(),
        warehouseCity = warehouseAddress?.locationCity().orEmpty(),
        warehouseSnapshot = warehouseAddress?.toSnapshot(),
        items = items.map { it.toDliItem() },
        attachments = attachments,
        tracker = buildTracker(parsedStatus, audit, changes),
        address = address.orEmpty(),
        salesPerson = salesPerson.orEmpty(),
        inspectionDate = parseDate(inspectionDate),
        submittedAt = createdAt?.let { runCatching { java.time.OffsetDateTime.parse(it).atZoneSameInstant(java.time.ZoneId.systemDefault()) }.getOrNull() },
        dispatch = dispatch.toDispatchInfo(json),
        deliveryRemarks = delivered.text("remarks"),
        warehouseCheck = warehouseReceipt.toWarehouseCheck(json, items),
        adminDecisions = lastAdminDecision.mapNotNull { it.toAdminDecision() },
        accountsReview = accountsReview.toAccountsReview(tracker.firstOrNull { it.status == ReturnStatus.Cn.code }),
    )
}

/** An item of the detail answer, with what the coordinator's review table shows. */
internal fun ReturnItemDto.toDliItem(): DliItem {
    val quarter = mfgType.equals("QTR", ignoreCase = true) || mfgType.equals("QUARTER", ignoreCase = true)
    val label = when {
        mfgYear == null -> ""
        quarter -> mfgQuarter?.let { "Q$it-$mfgYear" }.orEmpty()
        else -> mfgMonth?.takeIf { it in 1..12 }
            ?.let { java.time.Month.of(it).getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH) + "-$mfgYear" }
            .orEmpty()
    }
    val inWarranty = warrantyStatus?.takeIf { it.isNotBlank() }?.let { it.equals("IN_WARRANTY", ignoreCase = true) }
    return DliItem(
        id = id ?: 0,
        code = itemCode.orEmpty(),
        name = itemName.orEmpty(),
        qty = qty,
        approved = approved,
        rejected = rejected,
        totalApproved = totalApproved,
        mfgLabel = label,
        inWarranty = inWarranty,
        remark = (if (inWarranty == false) warrantyRemarks?.takeIf { it.isNotBlank() } ?: remarks else remarks).orEmpty(),
        condition = conditionName.orEmpty(),
        billingQty = billingQty,
        unitPrice = unitPrice.orEmpty(),
        itemDiscount = itemDiscount.orEmpty(),
        taxCode = taxCode.orEmpty(),
        billingUnitPrice = billingUnitPrice.orEmpty(),
        billingAmount = billingAmount.orEmpty(),
        hsn = hsnCode.orEmpty(),
        gst = gst.orEmpty(),
    )
}

private fun JsonObject?.text(vararg keys: String): String =
    keys.firstNotNullOfOrNull { key -> (this?.get(key) as? JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content?.takeIf { it.isNotBlank() } }.orEmpty()

/**
 * The `dispatch` object of the detail answer. Its exact keys are not documented; it is read with the names
 * of the dispatch request (`lr_no`, `transporter_name`, `pickup_date`, `remarks`) and a few likely variants.
 */
internal fun JsonObject?.toDispatchInfo(json: Json): DispatchInfo? {
    if (this == null || isEmpty()) return null
    return DispatchInfo(
        lrNumber = text("lr_no", "lr_number", "lr"),
        transporter = text("transporter_name", "transporter"),
        date = parseDate(text("dispatch_date", "dispatched_at", "date", "created_at")),
        pickupDate = parseDate(text("pickup_date")),
        remarks = text("remarks"),
        attachments = attachments(json).mapNotNull { it.toDomain(isAuditForm = false) },
    )
}

/**
 * The warehouse's check: the receipt (`warehouse_receipt`: MRN, time, remarks, files) plus what it found per item,
 * which the detail answer carries on each item as `received_*`, `is_checked` and `is_added_by_warehouse`.
 * Null until the warehouse has submitted a receipt.
 */
internal fun JsonObject?.toWarehouseCheck(json: Json, auditItems: List<ReturnItemDto>): WarehouseCheckInfo? {
    if (this == null || isEmpty()) return null
    return WarehouseCheckInfo(
        mrn = text("mrn_no", "mrn"),
        checkedAt = text("received_at", "created_at").takeIf { it.isNotEmpty() }?.let {
            runCatching { java.time.OffsetDateTime.parse(it).atZoneSameInstant(java.time.ZoneId.systemDefault()) }.getOrNull()
        },
        remarks = text("remarks"),
        attachments = attachments(json).mapNotNull { it.toDomain(isAuditForm = false) },
        items = auditItems.map { it.toCheckItem() },
    )
}

private fun ReturnItemDto.toCheckItem(): WarehouseCheckItem {
    val audit = toDliItem()
    return WarehouseCheckItem(
        code = audit.code,
        name = audit.name,
        checked = isChecked,
        auditQty = if (isAddedByWarehouse) null else qty,
        mfgLabel = audit.mfgLabel,
        condition = audit.condition,
        inWarranty = audit.inWarranty,
        receivedQty = receivedQty,
        receivedCondition = receivedConditionName.orEmpty(),
        remark = mismatchRemarks.orEmpty(),
        issue = issueNature.orEmpty(),
        addedByWarehouse = isAddedByWarehouse,
    )
}

private fun String.toZoned(): java.time.ZonedDateTime? =
    takeIf { it.isNotEmpty() }?.let {
        runCatching { java.time.OffsetDateTime.parse(it).atZoneSameInstant(java.time.ZoneId.systemDefault()) }.getOrNull()
    }

/** One entry of `last_admin_decision`: `decision` ("APPROVED" or "REJECTED"), `remarks`, `decided_at`. */
internal fun JsonObject.toAdminDecision(): AdminDecision? {
    val decision = text("decision", "action").takeIf { it.isNotEmpty() } ?: return null
    return AdminDecision(
        approved = decision.startsWith("approv", ignoreCase = true),
        remarks = text("remarks"),
        decidedAt = text("decided_at", "created_at").toZoned(),
    )
}

/**
 * The `accounts_review` object: the totals (`subtotal`, `head_discount_pct`, `head_discount_amount`, `final_price`) and
 * `lines`, one per item. It does not say who approved it or when; that is the credit-note step of the tracker ([step]).
 */
internal fun JsonObject?.toAccountsReview(step: TrackerEntryDto?): AccountsReview? {
    if (this == null || isEmpty()) return null
    val lines = (this["lines"] as? kotlinx.serialization.json.JsonArray).orEmpty().mapNotNull { element ->
        (element as? JsonObject)?.let { line ->
            AccountsLine(
                code = line.text("item_code"),
                name = line.text("item_name"),
                auditQty = line.text("audit_qty"),
                acceptedQty = line.text("accepted_qty", "qty"),
                price = line.text("price"),
                itemDiscountPercent = line.text("item_discount_pct", "item_discount_percent"),
                taxCode = line.text("tax_code"),
                total = line.text("line_amount", "amount"),
                warehouse = line.text("warehouse_location", "warehouse"),
            )
        }
    }
    return AccountsReview(
        approvedBy = step?.changedBy.orEmpty(),
        reviewedAt = step?.at.orEmpty().toZoned(),
        subtotal = text("subtotal", "sub_total"),
        headDiscountPercent = text("head_discount_pct", "head_discount_percent"),
        headDiscountAmount = text("head_discount_amount"),
        finalPrice = text("final_price", "final_amount"),
        lines = lines,
    )
}

/** `sap_push_status`: "1" is yes, "0" is no, an empty text (or nothing) is not available. `true` and `false` count the same. */
internal fun JsonPrimitive?.toSapStatus(): SapStatus = when (this?.contentOrNull?.trim()?.lowercase()) {
    "1", "true" -> SapStatus.Yes
    "0", "false" -> SapStatus.No
    else -> SapStatus.NotAvailable
}

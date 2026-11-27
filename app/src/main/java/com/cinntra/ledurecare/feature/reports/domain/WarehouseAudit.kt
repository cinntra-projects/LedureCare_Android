package com.cinntra.ledurecare.feature.reports.domain

import com.cinntra.ledurecare.feature.audit.domain.AuditFile
import com.cinntra.ledurecare.feature.audit.domain.MfgType
import com.cinntra.ledurecare.feature.audit.domain.Product

/** What the warehouse found for one audited item. */
data class WarehouseItemInput(
    val id: Int,
    val receivedQty: Int,
    val remark: String,
    val issue: String,
    val mfgType: MfgType,
    val mfgPeriod: Int,
    val mfgYear: Int,
    val condition: String,
)

/** Extra material the warehouse found in the parcel. */
data class WarehouseAddedInput(
    val product: Product,
    val qty: Int,
    val mfgType: MfgType,
    val mfgPeriod: Int,
    val mfgYear: Int,
    val inWarranty: Boolean,
    val condition: String,
    val issue: String,
    val remark: String,
)

/** The warehouse check as sent to the server; [proofs] go up afterwards as warehouse attachments. */
data class WarehouseAuditInput(
    val mrn: Long,
    val items: List<WarehouseItemInput>,
    val added: List<WarehouseAddedInput>,
    val remarks: String,
    val proofs: List<AuditFile> = emptyList(),
)

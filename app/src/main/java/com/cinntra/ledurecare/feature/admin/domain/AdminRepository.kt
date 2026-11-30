package com.cinntra.ledurecare.feature.admin.domain

import com.cinntra.ledurecare.core.common.AppResult
import javax.inject.Inject

/** What the admin can add: warehouses and users. */
interface AdminRepository {
    suspend fun createWarehouse(form: WarehouseForm): AppResult<Unit>

    /** [branchCodes] are the SAP ids (`BPLId`) of the chosen branches. */
    suspend fun createEmployee(form: UserForm, branchCodes: List<String>): AppResult<Unit>
}

class CreateWarehouseUseCase @Inject constructor(private val repository: AdminRepository) {
    suspend operator fun invoke(form: WarehouseForm): AppResult<Unit> = repository.createWarehouse(form)
}

class CreateEmployeeUseCase @Inject constructor(private val repository: AdminRepository) {
    suspend operator fun invoke(form: UserForm, branchCodes: List<String>): AppResult<Unit> =
        repository.createEmployee(form, branchCodes)
}

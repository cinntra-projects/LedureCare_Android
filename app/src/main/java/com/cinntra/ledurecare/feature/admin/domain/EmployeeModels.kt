package com.cinntra.ledurecare.feature.admin.domain

import com.cinntra.ledurecare.core.common.AppResult
import javax.inject.Inject

/** How many employees one page of the Users list asks for. */
const val EMPLOYEE_PAGE_SIZE = 10

/** A person who can sign in to the app, as the admin's Users tab lists them. */
data class Employee(
    val id: Int,
    val name: String,
    val email: String,
    val phone: String,
    val roleId: Int?,
    val roleName: String,
    val roleCode: String,
    val isActive: Boolean,
    /** The signed-in admin themself. */
    val isSelf: Boolean,
    val zones: List<String>,
    val branches: List<String>,
) {
    fun matches(query: String): Boolean = query.isBlank() ||
        name.contains(query, ignoreCase = true) ||
        email.contains(query, ignoreCase = true) ||
        phone.contains(query, ignoreCase = true) ||
        roleName.contains(query, ignoreCase = true)
}

/** A role the Users list can be filtered by. */
data class RoleOption(val id: Int, val name: String)

/** What the server is asked to narrow the Users list by: a role id and/or active or inactive. */
data class EmployeeFilter(val roleId: Int? = null, val isActive: Boolean? = null)

data class EmployeePage(
    val items: List<Employee>,
    val page: Int,
    val totalPages: Int,
    val totalCount: Int,
) {
    val hasMore: Boolean get() = page < totalPages
}

interface EmployeeRepository {
    suspend fun getEmployees(page: Int, pageSize: Int, filter: EmployeeFilter): AppResult<EmployeePage>

    /** The active roles. */
    suspend fun getRoles(): AppResult<List<RoleOption>>
}

class GetRolesUseCase @Inject constructor(private val repository: EmployeeRepository) {
    suspend operator fun invoke(): AppResult<List<RoleOption>> = repository.getRoles()
}

class GetEmployeesUseCase @Inject constructor(private val repository: EmployeeRepository) {
    suspend operator fun invoke(page: Int, filter: EmployeeFilter = EmployeeFilter(), pageSize: Int = EMPLOYEE_PAGE_SIZE): AppResult<EmployeePage> =
        repository.getEmployees(page, pageSize, filter)
}

/**
 * The roles used until the real list has loaded, or if it cannot be loaded. The ids are the server's `role` ids: Admin 1, Service Engineer 2
 * and Accounts Team 5 come from login answers; the `api/roles/` answer confirms all five.
 */
val StaticRoles = listOf(
    RoleOption(5, "Accounts Team"),
    RoleOption(1, "Admin"),
    RoleOption(3, "Service Coordinator"),
    RoleOption(2, "Service Engineer"),
    RoleOption(4, "Warehouse"),
)

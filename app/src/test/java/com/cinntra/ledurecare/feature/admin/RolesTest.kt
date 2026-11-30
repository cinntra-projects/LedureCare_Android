package com.cinntra.ledurecare.feature.admin

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.admin.data.EmployeeRepositoryImpl
import com.cinntra.ledurecare.feature.admin.data.EmployeesApi
import com.cinntra.ledurecare.feature.admin.domain.StaticRoles
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RolesTest {
    private val json = NetworkModule.provideJson()

    private val answer = """
        {"status": 200, "message": "Success", "data": {"count": 5, "total_pages": 1, "current_page": 1, "results": [
          {"id": 5, "name": "Accounts Team", "code": "accounts_team", "is_active": true, "is_system": true},
          {"id": 1, "name": "Admin", "code": "admin", "is_active": true, "is_system": true},
          {"id": 3, "name": "Service Coordinator", "code": "service_coordinator", "is_active": true, "is_system": true},
          {"id": 2, "name": "Service Engineer", "code": "service_engineer", "is_active": true, "is_system": true},
          {"id": 4, "name": "Warehouse", "code": "warehouse", "is_active": true, "is_system": true},
          {"id": 9, "name": "Retired", "code": "retired", "is_active": false}]}}
    """.trimIndent()

    @Test
    fun `the roles are read from the roles answer, leaving out inactive ones`() = runTest {
        val api = mockk<EmployeesApi>()
        coEvery { api.getRoles() } returns json.parseToJsonElement(answer)

        val roles = (EmployeeRepositoryImpl(api, json, Dispatchers.Unconfined).getRoles() as AppResult.Success).data

        assertEquals(listOf("Accounts Team", "Admin", "Service Coordinator", "Service Engineer", "Warehouse"), roles.map { it.name })
        assertEquals(listOf(5, 1, 3, 2, 4), roles.map { it.id })
    }

    @Test
    fun `the fallback roles carry the same ids as the server`() {
        assertEquals(mapOf(5 to "Accounts Team", 1 to "Admin", 3 to "Service Coordinator", 2 to "Service Engineer", 4 to "Warehouse"), StaticRoles.associate { it.id to it.name })
    }
}

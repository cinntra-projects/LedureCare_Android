package com.cinntra.ledurecare.feature.admin

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.admin.data.EmployeeRepositoryImpl
import com.cinntra.ledurecare.feature.admin.data.EmployeesApi
import com.cinntra.ledurecare.feature.admin.domain.EmployeeFilter
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmployeesTest {

    private val json = NetworkModule.provideJson()

    private fun page(current: Int, total: Int, vararg names: String) = json.parseToJsonElement(
        """{"status": 200, "data": {"count": 3, "total_pages": $total, "current_page": $current, "page_size": null,
            "results": [${names.joinToString(",") { n ->
            """{"id": 1, "name": "$n", "email": "a@b.c", "phone": "", "employee_code": null,
                "role": {"id": 2, "name": "Service Engineer", "code": "service_engineer"},
                "is_active": true, "must_change_password": false, "is_self": ${n == "Admin"},
                "zone": ["E6 (Bihar - South)"], "branchDetails": [{"sap_code": "3", "name": "LLL-PATNA"}]}"""
        }}]}}"""
    )

    @Test
    fun `a page of employees is read with its paging, and the filter goes to the server`() = runTest {
        val api = mockk<EmployeesApi>()
        coEvery { api.getEmployees(any(), any(), any(), any()) } returns page(1, 2, "Aatish", "Admin")

        val result = EmployeeRepositoryImpl(api, json, Dispatchers.Unconfined)
            .getEmployees(1, 10, EmployeeFilter(roleId = 5, isActive = true)) as AppResult.Success
        val page = result.data

        assertEquals(listOf("Aatish", "Admin"), page.items.map { it.name })
        assertEquals("service_engineer", page.items[0].roleCode)
        assertEquals(2, page.items[0].roleId)
        assertEquals(listOf("LLL-PATNA"), page.items[0].branches)
        assertTrue(page.items[1].isSelf)
        assertEquals(2, page.totalPages)
        assertTrue(page.hasMore)
        coVerify { api.getEmployees(1, 10, 5, true) }
    }
}

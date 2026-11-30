package com.cinntra.ledurecare.feature.admin

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.admin.data.AdminApi
import com.cinntra.ledurecare.feature.admin.data.AdminRepositoryImpl
import com.cinntra.ledurecare.feature.admin.data.CreateEmployeeRequest
import com.cinntra.ledurecare.feature.admin.data.CreateWarehouseRequest
import com.cinntra.ledurecare.feature.admin.domain.StaticRoles
import com.cinntra.ledurecare.feature.admin.domain.UserForm
import com.cinntra.ledurecare.feature.admin.domain.WarehouseForm
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateRequestsTest {
    private val json = NetworkModule.provideJson()

    @Test
    fun `a warehouse is sent with every key of the create endpoint`() = runTest {
        val api = mockk<AdminApi>()
        coEvery { api.createWarehouse(any()) } returns JsonNull
        val form = WarehouseForm(
            name = "Chennai", email = "accounts@ledure.com", phone = "0120-4317328", pan = "AACCL8907C",
            gstin = "33AACCL8907C1ZX", cin = "U31500DL2015PLC282834",
            dispatchAddress = "Plot 12, Ambattur Industrial Estate", dispatchCity = "Chennai", dispatchState = "Tamil Nadu", dispatchPincode = "600058",
        )

        assertTrue(AdminRepositoryImpl(api, Dispatchers.Unconfined).createWarehouse(form) is AppResult.Success)

        coVerify {
            api.createWarehouse(
                CreateWarehouseRequest(
                    name = "Chennai", corporateAddress = "", corporateCity = "", corporateState = "", corporatePincode = "",
                    corporateCountry = "India", dispatchAddress = "Plot 12, Ambattur Industrial Estate", dispatchCity = "Chennai",
                    dispatchState = "Tamil Nadu", dispatchPincode = "600058", dispatchCountry = "India", email = "accounts@ledure.com",
                    phone = "0120-4317328", pan = "AACCL8907C", gstin = "33AACCL8907C1ZX", cin = "U31500DL2015PLC282834",
                ),
            )
        }
        val body = json.parseToJsonElement(
            json.encodeToString(
                CreateWarehouseRequest.serializer(),
                CreateWarehouseRequest("a", "", "", "", "", "India", "d", "c", "s", "p", "India", "e", "ph", "", "", ""),
            ),
        ).jsonObject
        assertEquals("India", body["corporate_country"]!!.jsonPrimitive.content)
        assertEquals("", body["corporate_address"]!!.jsonPrimitive.content) // empty ones are still sent
    }

    @Test
    fun `a user is sent with role id, zone names and branch ids`() = runTest {
        val api = mockk<AdminApi>()
        coEvery { api.createEmployee(any()) } returns JsonNull
        val form = UserForm(
            name = "Ramesh Kumar", email = "ramesh@example.com", role = StaticRoles.first { it.id == 2 }, phone = "9876543210",
            employeeCode = "EMP001", password = "Ledure@2026", zones = setOf("N1", "E6 (Bihar - South)", "E2"), branches = setOf("A", "B"),
        )

        AdminRepositoryImpl(api, Dispatchers.Unconfined).createEmployee(form, listOf("1", "3"))

        coVerify {
            api.createEmployee(match { it.roleId == 2 && it.branch == listOf("1", "3") && it.zone == listOf("E2", "E6 (Bihar - South)", "N1") })
        }
        val body = json.parseToJsonElement(
            json.encodeToString(
                CreateEmployeeRequest.serializer(),
                CreateEmployeeRequest("Ramesh Kumar", "ramesh@example.com", "9876543210", "EMP001", 2, "Ledure@2026", listOf("E2"), listOf("1", "3")),
            ),
        ).jsonObject
        assertEquals("2", body["role_id"]!!.jsonPrimitive.content)
        assertEquals(listOf("1", "3"), body["branch"]!!.jsonArray.map { it.jsonPrimitive.content })
        assertEquals("EMP001", body["employee_code"]!!.jsonPrimitive.content)
    }

    @Test
    fun `an empty employee code is left out`() {
        val body = json.parseToJsonElement(
            json.encodeToString(CreateEmployeeRequest.serializer(), CreateEmployeeRequest("a", "b", "c", null, 1, "p", emptyList(), emptyList())),
        ).jsonObject
        assertFalse("employee_code" in body)
    }
}

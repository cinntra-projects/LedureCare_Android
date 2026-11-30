package com.cinntra.ledurecare.feature.admin

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.admin.data.LookupApi
import com.cinntra.ledurecare.feature.admin.data.LookupRepositoryImpl
import com.cinntra.ledurecare.feature.admin.domain.StaticRoles
import com.cinntra.ledurecare.feature.admin.domain.UserForm
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LookupTest {
    private val json = NetworkModule.provideJson()

    @Test
    fun `branches and zones are read from the business-partner answers`() = runTest {
        val api = mockk<LookupApi>()
        coEvery { api.getBranches() } returns json.parseToJsonElement(
            """{"message": "Success", "status": 200, "data": [
                {"id": 2, "BPLId": "1", "BPLName": "LLL-NOIDA", "Disabled": "tNO", "City": "Noida"},
                {"id": 3, "BPLId": "9", "BPLName": "Old branch", "Disabled": "tYES"}]}"""
        )
        coEvery { api.getZones() } returns json.parseToJsonElement(
            """{"message": "Success", "status": 200, "data": [{"id": 1, "Code": "Accounts Payables", "Name": "Accounts Payables"}]}"""
        )
        val repo = LookupRepositoryImpl(api, json, Dispatchers.Unconfined)

        val branches = (repo.getBranches() as AppResult.Success).data
        assertEquals(listOf("LLL-NOIDA"), branches.map { it.name }) // the disabled one is left out
        assertEquals("1", branches[0].sapCode)
        assertEquals(listOf("Accounts Payables"), (repo.getZones() as AppResult.Success).data.map { it.name })
    }

    @Test
    fun `the user form needs every starred field`() {
        assertEquals(7, UserForm().missing().size)
        val ok = UserForm(
            name = "A", email = "a@b.co", role = StaticRoles[0], phone = "99", password = "x",
            zones = setOf("Z"), branches = setOf("B"),
        )
        assertTrue(ok.missing().isEmpty())
    }
}

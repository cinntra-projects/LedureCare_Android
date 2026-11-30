package com.cinntra.ledurecare.feature.admin

import com.cinntra.ledurecare.feature.admin.domain.WarehouseField
import com.cinntra.ledurecare.feature.admin.domain.WarehouseForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WarehouseFormTest {
    @Test
    fun `the required fields of the web form are checked`() {
        assertEquals(
            setOf(
                WarehouseField.Name, WarehouseField.Email, WarehouseField.Phone, WarehouseField.DispatchAddress,
                WarehouseField.DispatchCity, WarehouseField.DispatchState, WarehouseField.DispatchPincode,
            ),
            WarehouseForm().missing(),
        )
        val full = WarehouseForm(
            name = "Patna", email = "accounts@ledure.com", phone = "0120-4317328",
            dispatchAddress = "Plot 1", dispatchCity = "Patna", dispatchState = "Bihar", dispatchPincode = "800009",
        )
        assertTrue(full.missing().isEmpty())
        assertEquals(setOf(WarehouseField.Email), full.copy(email = "not an email").missing())
    }
}

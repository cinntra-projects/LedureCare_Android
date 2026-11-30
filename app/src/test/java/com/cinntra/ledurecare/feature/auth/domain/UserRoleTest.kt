package com.cinntra.ledurecare.feature.auth.domain

import com.cinntra.ledurecare.feature.home.HomeTabs
import com.cinntra.ledurecare.feature.home.tabsFor
import com.cinntra.ledurecare.feature.home.SlaTab
import com.cinntra.ledurecare.feature.home.UsersTab
import com.cinntra.ledurecare.feature.home.WarehousesTab
import com.cinntra.ledurecare.feature.reports.ui.ReportsGraph
import org.junit.Assert.assertEquals
import org.junit.Test

class UserRoleTest {
    private fun role(code: String, name: String = "") = UserRole.of(User("1", "n", "e", roleCode = code, roleName = name))

    @Test
    fun `role codes map to roles`() {
        assertEquals(UserRole.ServiceEngineer, role("service_engineer"))
        assertEquals(UserRole.ServiceCoordinator, role("service_coordinator"))
        assertEquals(UserRole.ServiceCoordinator, role("", "Service Coordinator"))
        assertEquals(UserRole.Warehouse, role("warehouse"))
        assertEquals(UserRole.Admin, role("admin"))
        assertEquals(UserRole.Accounts, role("accounts_team"))
        assertEquals(UserRole.Other, role("something_else"))
        assertEquals(UserRole.Other, UserRole.of(null))
    }

    @Test
    fun `tabs by role`() {
        assertEquals(HomeTabs, tabsFor(UserRole.ServiceEngineer))
        assertEquals(
            listOf<Any>(ReportsGraph, SlaTab, UsersTab, WarehousesTab),
            tabsFor(UserRole.Admin).map { it.route },
        )
        listOf(UserRole.ServiceCoordinator, UserRole.Warehouse, UserRole.Accounts, UserRole.Other).forEach {
            assertEquals(listOf<Any>(ReportsGraph), tabsFor(it).map { tab -> tab.route })
        }
    }
}

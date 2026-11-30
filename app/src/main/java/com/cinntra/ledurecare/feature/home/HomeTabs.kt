package com.cinntra.ledurecare.feature.home

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.feature.auth.domain.UserRole
import com.cinntra.ledurecare.feature.reports.ui.ReportsGraph
import kotlinx.serialization.Serializable

/** The My Plan tab: the plan itself plus the audit form opened from it. */
@Serializable
data object PlanGraph

@Serializable
data object PlanHomeDestination

@Serializable
data object DealersTab

@Serializable
data object SlaTab

@Serializable
data object UsersTab

@Serializable
data object WarehousesTab

/** One entry of the bottom bar. */
data class HomeTab(
    val route: Any,
    @StringRes val label: Int,
    val icon: ImageVector,
)

val HomeTabs = listOf(
    HomeTab(PlanGraph, R.string.nav_my_plan, Icons.Outlined.CalendarMonth),
    HomeTab(DealersTab, R.string.nav_my_dealers, Icons.Outlined.Storefront),
    HomeTab(ReportsGraph, R.string.nav_reports, Icons.Outlined.BarChart),
)

private val ReportsOnly = listOf(HomeTab(ReportsGraph, R.string.nav_reports, Icons.Outlined.BarChart))

private val AdminTabs = listOf(
    HomeTab(ReportsGraph, R.string.nav_reports, Icons.Outlined.BarChart),
    HomeTab(SlaTab, R.string.nav_sla, Icons.Outlined.Timer),
    HomeTab(UsersTab, R.string.nav_users, Icons.Outlined.Group),
    HomeTab(WarehousesTab, R.string.nav_warehouses, Icons.Outlined.Warehouse),
)

/** The bottom-bar tabs a role sees. Only a service engineer gets Plan and Dealers; an admin gets Reports, SLA, Users and Warehouses; the rest see Reports. */
fun tabsFor(role: UserRole): List<HomeTab> = when (role) {
    UserRole.ServiceEngineer -> HomeTabs
    UserRole.Admin -> AdminTabs
    else -> ReportsOnly
}

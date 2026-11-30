package com.cinntra.ledurecare.feature.reports.ui

import androidx.navigation.NavGraphBuilder
import com.cinntra.ledurecare.feature.reports.domain.ReturnStatus
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import kotlinx.serialization.Serializable

/** The Reports tab. Its screens live in this nested graph so the shell's header and tab bar stay put. */
@Serializable
data object ReportsGraph

@Serializable
data object ReportsHomeDestination

/** Property names double as argument keys; [DliListViewModel] reads them from its SavedStateHandle. */
@Serializable
data class DliListDestination(val stage: String? = null, val focusSearch: Boolean = false)

@Serializable
data class DliDetailDestination(val id: Int)

fun NavGraphBuilder.reportsGraph(navController: NavHostController, onEditDli: (returnId: Int) -> Unit) {
    navigation<ReportsGraph>(startDestination = ReportsHomeDestination) {
        composable<ReportsHomeDestination> {
            ReportsRoute(
                // The "All returns" card opens the whole list without the keyboard; only the search box puts the cursor in the search field.
                onOpenStage = {
                    navController.navigate(
                        if (it == ReturnStatus.Completed) DliListDestination() else DliListDestination(stage = it.code),
                    )
                },
                onOpenSearch = { navController.navigate(DliListDestination(focusSearch = true)) },
            )
        }
        composable<DliListDestination> {
            DliListRoute(
                onBack = { navController.popBackStack() },
                onOpenDli = { navController.navigate(DliDetailDestination(it)) },
                onEditDli = onEditDli,
            )
        }
        composable<DliDetailDestination> {
            DliDetailRoute(onBack = { navController.popBackStack() })
        }
    }
}

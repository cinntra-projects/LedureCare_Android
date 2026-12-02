package com.cinntra.ledurecare.feature.home

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.ui.ConfirmDialog
import com.cinntra.ledurecare.core.ui.LedureLoader
import com.cinntra.ledurecare.core.ui.LedureCareLogo
import com.cinntra.ledurecare.feature.auth.domain.UserRole
import com.cinntra.ledurecare.feature.dealers.ui.DealersRoute
import com.cinntra.ledurecare.feature.admin.ui.SlaRoute
import com.cinntra.ledurecare.feature.admin.ui.UsersRoute
import com.cinntra.ledurecare.feature.admin.ui.WarehousesRoute
import com.cinntra.ledurecare.feature.audit.ui.AuditDestination
import com.cinntra.ledurecare.feature.audit.ui.AuditFileDestination
import com.cinntra.ledurecare.feature.audit.ui.AuditFileRoute
import com.cinntra.ledurecare.feature.audit.ui.AuditRoute
import com.cinntra.ledurecare.feature.audit.ui.AuditSubmittedDestination
import com.cinntra.ledurecare.feature.audit.ui.AuditSubmittedRoute
import com.cinntra.ledurecare.feature.plan.ui.PlanRoute
import com.cinntra.ledurecare.feature.reports.ui.DliDetailDestination
import com.cinntra.ledurecare.feature.reports.ui.reportsGraph
import com.cinntra.ledurecare.ui.theme.GreenMint
import com.cinntra.ledurecare.ui.theme.Green600
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted
import com.cinntra.ledurecare.ui.theme.PageBg

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun HomeRoute(
    onLoggedOut: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val tabController = rememberNavController()
    // What the user sees depends on the role; the first tab is where the app opens.
    val tabs = tabsFor(UserRole.of(user))
    val imeVisible = WindowInsets.isImeVisible
    val startTab = tabs.first().route
    ExitOnDoubleBack(tabController)

    Scaffold(
        containerColor = PageBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LedureTopBar(
                subtitle = listOfNotNull(user?.name, user?.roleName?.takeIf { it.isNotBlank() }).joinToString(" · "),
                onSignOut = { viewModel.onLogout(onLoggedOut) },
            )
        },
        // The bar is hidden while the keyboard is up, so the keyboard does not push it into the way of the form.
        bottomBar = { if (tabs.size > 1 && !imeVisible) LedureBottomBar(tabController, tabs) },
    ) { padding ->
        // The start screen depends on the role, so wait until the signed-in user is known.
        if (user == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { LedureLoader() }
            return@Scaffold
        }
        NavHost(
            navController = tabController,
            startDestination = startTab,
            // With no bottom bar (one tab) nothing else keeps the content clear of the Android navigation buttons.
            // The keyboard lifts the content so its buttons stay visible.
            modifier = Modifier
                .padding(padding)
                .then(if (tabs.size > 1) Modifier else Modifier.navigationBarsPadding())
                .imePadding(),
            enterTransition = { fadeIn(tween(120)) },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { fadeIn(tween(120)) },
            popExitTransition = { ExitTransition.None },
        ) {
            navigation<PlanGraph>(startDestination = PlanHomeDestination) {
                composable<PlanHomeDestination> {
                    PlanRoute(
                        onStartAudit = { tabController.navigate(AuditDestination(it)) },
                        onViewDli = { tabController.navigate(DliDetailDestination(it)) },
                    )
                }
                composable<AuditDestination> {
                    AuditRoute(
                        onClose = { tabController.popBackStack() },
                        // The form is replaced by the confirmation, so Back goes to the plan, not into a spent form.
                        onSubmitted = { dliNo ->
                            tabController.navigate(AuditSubmittedDestination(dliNo)) {
                                popUpTo<AuditDestination> { inclusive = true }
                            }
                        },
                    )
                }
                composable<AuditSubmittedDestination> {
                    AuditSubmittedRoute(
                        onBackToPlan = { tabController.popBackStack(PlanHomeDestination, inclusive = false) },
                        onOpenFile = { dliNo, index -> tabController.navigate(AuditFileDestination(dliNo, index)) },
                    )
                }
                composable<AuditFileDestination> {
                    AuditFileRoute(onBack = { tabController.popBackStack() })
                }
            }
            composable<DealersTab> { DealersRoute() }
            composable<SlaTab> { SlaRoute() }
            composable<UsersTab> { UsersRoute() }
            composable<WarehousesTab> { WarehousesRoute() }
            reportsGraph(tabController, onEditDli = { tabController.navigate(AuditDestination(returnId = it)) })
        }
    }
}

/**
 * On the landing screen (nothing behind it to go back to) the first Back only shows a hint; a second
 * Back within two seconds leaves the app. Everywhere else Back keeps its normal job.
 */
@Composable
private fun ExitOnDoubleBack(navController: androidx.navigation.NavHostController) {
    val context = LocalContext.current
    val current by navController.currentBackStackEntryAsState()
    val atLanding = current != null && navController.previousBackStackEntry == null
    var lastBackAt by remember { mutableStateOf(0L) }
    val hint = stringResource(R.string.home_press_back_again)
    BackHandler(enabled = atLanding) {
        val now = System.currentTimeMillis()
        if (now - lastBackAt <= EXIT_WINDOW_MS) {
            (context as? android.app.Activity)?.finish()
        } else {
            lastBackAt = now
            Toast.makeText(context, hint, Toast.LENGTH_SHORT).show()
        }
    }
}

private const val EXIT_WINDOW_MS = 2_000L

@Composable
private fun LedureTopBar(subtitle: String, onSignOut: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Green600)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LedureCareLogo(height = 16.dp)
            if (subtitle.isNotBlank()) {
                Text(subtitle, fontSize = 10.sp, color = Color.White.copy(alpha = 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.White),
            ) {
                Icon(Icons.Outlined.Person, contentDescription = stringResource(R.string.home_account), tint = Ink)
            }
            if (confirmSignOut) {
                ConfirmDialog(
                    onConfirm = {
                        confirmSignOut = false
                        onSignOut()
                    },
                    onDismiss = { confirmSignOut = false },
                    title = stringResource(R.string.signout_title),
                    message = stringResource(R.string.signout_message),
                    confirmLabel = stringResource(R.string.signout_yes),
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.home_sign_out)) },
                    onClick = {
                        menuOpen = false
                        confirmSignOut = true
                    },
                )
            }
        }
    }
}

@Composable
private fun LedureBottomBar(navController: androidx.navigation.NavHostController, tabs: List<HomeTab>) {
    val destination = navController.currentBackStackEntryAsState().value?.destination
    NavigationBar(containerColor = Color.White) {
        tabs.forEach { tab ->
            val selected = destination?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label), fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Ink,
                    selectedTextColor = Ink,
                    indicatorColor = GreenMint,
                    unselectedIconColor = Muted,
                    unselectedTextColor = Muted,
                ),
            )
        }
    }
}

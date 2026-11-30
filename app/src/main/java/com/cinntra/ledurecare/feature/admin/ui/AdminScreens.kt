package com.cinntra.ledurecare.feature.admin.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.ui.ErrorBox
import com.cinntra.ledurecare.core.ui.LoadingBox
import com.cinntra.ledurecare.core.ui.asMessage
import com.cinntra.ledurecare.feature.admin.domain.Employee
import com.cinntra.ledurecare.feature.audit.domain.Warehouse
import com.cinntra.ledurecare.ui.theme.BpCodeBg
import com.cinntra.ledurecare.ui.theme.BpCodeText
import com.cinntra.ledurecare.ui.theme.ErrorBg
import com.cinntra.ledurecare.ui.theme.ErrorRed
import com.cinntra.ledurecare.ui.theme.FieldBorder
import com.cinntra.ledurecare.ui.theme.Green500
import com.cinntra.ledurecare.ui.theme.GreenMint
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted
import com.cinntra.ledurecare.ui.theme.PageBg
import com.cinntra.ledurecare.ui.theme.PlanGreen

/** Users tab of the admin: everyone who can sign in, with search and an Add option. The form is still to come. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersRoute(viewModel: UsersViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val added = stringResource(R.string.uf_saved)
    var showAdd by remember { mutableStateOf(false) }
    if (showAdd) {
        AddUserDialog(
            onDismiss = { showAdd = false },
            onSaved = {
                showAdd = false
                viewModel.refresh()
                Toast.makeText(context, added, Toast.LENGTH_SHORT).show()
            },
        )
    }
    PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize()) {
        AdminPage(
            title = stringResource(R.string.admin_users_title),
            subtitle = stringResource(R.string.admin_users_subtitle, state.totalCount),
            addLabel = stringResource(R.string.admin_add_user),
            onAdd = { showAdd = true },
        ) {
            SearchField(state.query, viewModel::onQueryChange, stringResource(R.string.admin_users_search_hint))
            UserFilters(state, viewModel::changeRole, viewModel::changeStatus)
            when {
                state.isLoading -> LoadingBox()
                state.error != null -> ErrorBox(state.error!!, viewModel::load)
                state.visible.isEmpty() -> EmptyCard(stringResource(R.string.admin_users_empty))
                else -> {
                    state.visible.forEach { UserCard(it) }
                    if (state.loadMoreError != null) {
                        ErrorBox(state.loadMoreError!!, viewModel::loadMore)
                    } else if (state.isLoadingMore) {
                        LoadingBox()
                    } else if (state.hasMore) {
                        LoadMoreButton(state.employees.size, state.totalCount, viewModel::loadMore)
                    }
                }
            }
        }
    }
}

/** Warehouses tab of the admin: the active warehouses, with an Add option. The form is still to come. */
@Composable
fun WarehousesRoute(viewModel: AdminWarehousesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val added = stringResource(R.string.wf_saved)
    var showAdd by remember { mutableStateOf(false) }
    var seenSaves by remember { mutableStateOf(state.savedCount) }
    LaunchedEffect(state.savedCount) {
        if (state.savedCount > seenSaves) {
            seenSaves = state.savedCount
            showAdd = false
            Toast.makeText(context, added, Toast.LENGTH_SHORT).show()
        }
    }
    state.saveError?.let { error ->
        val text = error.asMessage()
        LaunchedEffect(error) {
            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            viewModel.saveErrorShown()
        }
    }
    AdminPage(
        title = stringResource(R.string.admin_warehouses_title),
        subtitle = stringResource(R.string.admin_warehouses_subtitle, state.warehouses.size),
        addLabel = stringResource(R.string.admin_add_warehouse),
        onAdd = { showAdd = true },
    ) {
        when {
            state.isLoading -> LoadingBox()
            state.error != null -> ErrorBox(state.error!!, viewModel::load)
            state.warehouses.isEmpty() -> EmptyCard(stringResource(R.string.admin_warehouses_empty))
            else -> state.warehouses.forEach { WarehouseCard(it) }
        }
    }
    if (showAdd) {
        AddWarehouseDialog(
            onDismiss = { showAdd = false },
            isSaving = state.isSaving,
            onSave = viewModel::create,
        )
    }
}

@Composable
private fun AdminPage(
    title: String,
    subtitle: String,
    addLabel: String? = null,
    onAdd: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(subtitle, fontSize = 12.sp, color = Muted)
            }
            if (addLabel != null) AddButton(addLabel, onAdd)
        }
        content()
    }
}

@Composable
private fun AddButton(label: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(12.dp), color = Green500) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun EmptyCard(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, FieldBorder),
    ) {
        Text(text, modifier = Modifier.padding(20.dp), fontSize = 13.sp, color = Muted)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserCard(employee: Employee) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, FieldBorder),
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(GreenMint), contentAlignment = Alignment.Center) {
                Text(employee.name.take(1).uppercase(), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = PlanGreen)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(employee.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f, fill = false))
                    if (employee.isSelf) Chip(stringResource(R.string.admin_user_you), GreenMint, PlanGreen)
                }
                if (employee.email.isNotBlank()) Text(employee.email, fontSize = 12.sp, color = Muted)
                if (employee.phone.isNotBlank()) Text(employee.phone, fontSize = 12.sp, color = Muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (employee.roleName.isNotBlank()) Chip(employee.roleName, BpCodeBg, BpCodeText)
                    Chip(
                        stringResource(if (employee.isActive) R.string.admin_user_active else R.string.admin_user_inactive),
                        if (employee.isActive) GreenMint else ErrorBg,
                        if (employee.isActive) PlanGreen else ErrorRed,
                    )
                }
                val places = employee.branches.ifEmpty { employee.zones }
                if (places.isNotEmpty()) {
                    Text(
                        places.take(2).joinToString(", ") + if (places.size > 2) "  +${places.size - 2}" else "",
                        fontSize = 11.sp,
                        color = Muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String, background: Color, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = background) {
        Text(text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun WarehouseCard(warehouse: Warehouse) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, FieldBorder),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(warehouse.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
            if (warehouse.address.isNotBlank()) Text(warehouse.address, fontSize = 12.sp, color = Muted)
        }
    }
}

package com.cinntra.ledurecare.feature.admin.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.ui.DropdownField
import com.cinntra.ledurecare.feature.admin.domain.RoleOption
import com.cinntra.ledurecare.ui.theme.FieldBorder
import com.cinntra.ledurecare.ui.theme.PlanGreen

/** Role and status dropdowns of the Users tab; the server does the filtering. */
@Composable
internal fun UserFilters(state: UsersUiState, onRole: (Int?) -> Unit, onStatus: (Boolean?) -> Unit) {
    val allRoles = RoleOption(-1, stringResource(R.string.admin_filter_all_roles))
    val roleOptions = listOf(allRoles) + state.roles
    val selectedRole = state.roles.firstOrNull { it.id == state.filter.roleId } ?: allRoles
    val statuses = listOf<Boolean?>(null, true, false)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f)) {
            DropdownField(
                selected = selectedRole,
                options = roleOptions,
                optionLabel = { it.name },
                placeholder = allRoles.name,
                onSelect = { onRole(it.id.takeIf { id -> id >= 0 }) },
            )
        }
        Box(Modifier.weight(1f)) {
            DropdownField(
                selected = state.filter.isActive,
                options = statuses,
                optionLabel = {
                    stringResource(
                        when (it) {
                            true -> R.string.admin_user_active
                            false -> R.string.admin_user_inactive
                            null -> R.string.admin_filter_all_status
                        },
                    )
                },
                placeholder = stringResource(R.string.admin_filter_all_status),
                onSelect = onStatus,
            )
        }
    }
}

/** Loads the next page of the Users list. */
@Composable
internal fun LoadMoreButton(loaded: Int, total: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, FieldBorder),
    ) {
        Text(
            stringResource(R.string.admin_load_more, loaded, total),
            modifier = Modifier.padding(14.dp),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = PlanGreen,
            textAlign = TextAlign.Center,
        )
    }
}

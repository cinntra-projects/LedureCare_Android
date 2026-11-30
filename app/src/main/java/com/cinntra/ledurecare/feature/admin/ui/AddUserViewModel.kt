package com.cinntra.ledurecare.feature.admin.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinntra.ledurecare.core.common.AppError
import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.feature.admin.domain.Branch
import com.cinntra.ledurecare.feature.admin.domain.CreateEmployeeUseCase
import com.cinntra.ledurecare.feature.admin.domain.GetBranchesUseCase
import com.cinntra.ledurecare.feature.admin.domain.GetRolesUseCase
import com.cinntra.ledurecare.feature.admin.domain.RoleOption
import com.cinntra.ledurecare.feature.admin.domain.StaticRoles
import com.cinntra.ledurecare.feature.admin.domain.UserForm
import com.cinntra.ledurecare.feature.admin.domain.GetZonesUseCase
import com.cinntra.ledurecare.feature.admin.domain.Zone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The choices of the Add user form: the zones and branches the server knows. */
data class AddUserUiState(
    val isLoading: Boolean = true,
    val zones: List<Zone> = emptyList(),
    val branches: List<Branch> = emptyList(),
    /** The roles to choose from: the known ones first, the server's list once it is loaded. */
    val roles: List<RoleOption> = StaticRoles,
    val error: AppError? = null,
    val isSaving: Boolean = false,
    val saveError: AppError? = null,
    /** Goes up by one each time a user was saved, so the screen can close the form. */
    val savedCount: Int = 0,
)

@HiltViewModel
class AddUserViewModel @Inject constructor(
    private val getZones: GetZonesUseCase,
    private val getBranches: GetBranchesUseCase,
    private val createEmployee: CreateEmployeeUseCase,
    private val getRoles: GetRolesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(AddUserUiState())
    val state: StateFlow<AddUserUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = (getRoles() as? AppResult.Success)?.data.orEmpty()
            if (loaded.isNotEmpty()) _state.update { it.copy(roles = loaded) }
        }
        load()
    }

    /** Saves the user; the chosen branch names are sent as their SAP ids. */
    fun create(form: UserForm) {
        val current = _state.value
        if (current.isSaving) return
        val codes = current.branches.filter { it.name in form.branches }.map { it.sapCode }
        _state.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            when (val result = createEmployee(form, codes)) {
                is AppResult.Success -> _state.update { it.copy(isSaving = false, savedCount = it.savedCount + 1) }
                is AppResult.Failure -> _state.update { it.copy(isSaving = false, saveError = result.error) }
            }
        }
    }

    fun saveErrorShown() = _state.update { it.copy(saveError = null) }

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val (zones, branches) = coroutineScope {
                val z = async { getZones() }
                val b = async { getBranches() }
                z.await() to b.await()
            }
            val failure = (zones as? AppResult.Failure)?.error ?: (branches as? AppResult.Failure)?.error
            _state.update {
                it.copy(
                    isLoading = false,
                    zones = (zones as? AppResult.Success)?.data.orEmpty().sortedBy { z -> z.name },
                    branches = (branches as? AppResult.Success)?.data.orEmpty().sortedBy { b -> b.name },
                    error = failure,
                )
            }
        }
    }
}

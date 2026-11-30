package com.cinntra.ledurecare.feature.admin.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinntra.ledurecare.core.common.AppError
import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.feature.admin.domain.Employee
import com.cinntra.ledurecare.feature.admin.domain.EmployeeFilter
import com.cinntra.ledurecare.feature.admin.domain.GetEmployeesUseCase
import com.cinntra.ledurecare.feature.admin.domain.GetRolesUseCase
import com.cinntra.ledurecare.feature.admin.domain.RoleOption
import com.cinntra.ledurecare.feature.admin.domain.StaticRoles
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UsersUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val employees: List<Employee> = emptyList(),
    val page: Int = 0,
    val totalPages: Int = 1,
    val totalCount: Int = 0,
    val query: String = "",
    val filter: EmployeeFilter = EmployeeFilter(),
    /** The roles of the filter: a fixed list, as the web has them. */
    val roles: List<RoleOption> = StaticRoles,
    val error: AppError? = null,
    val loadMoreError: AppError? = null,
) {
    val hasMore: Boolean get() = page in 1 until totalPages

    /** The loaded people that match the search text (the server does the role and status filters). */
    val visible: List<Employee> get() = employees.filter { it.matches(query) }
}

@HiltViewModel
class UsersViewModel @Inject constructor(
    private val getEmployees: GetEmployeesUseCase,
    private val getRoles: GetRolesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(UsersUiState())
    val state: StateFlow<UsersUiState> = _state.asStateFlow()

    private var job: Job? = null

    init {
        // The role filter starts with the known roles and switches to the server's list once it is loaded.
        viewModelScope.launch {
            val loaded = (getRoles() as? AppResult.Success)?.data.orEmpty()
            if (loaded.isNotEmpty()) _state.update { it.copy(roles = loaded) }
        }
        load()
    }

    /** First page for the current filter, replacing the list. */
    fun load() {
        _state.update { it.copy(isLoading = true, error = null, loadMoreError = null) }
        fetchFirstPage()
    }

    /** Pull to refresh: the list stays on screen; on a failure the old one stays. */
    fun refresh() {
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true) }
        fetchFirstPage()
    }

    fun onQueryChange(text: String) = _state.update { it.copy(query = text) }

    fun changeRole(roleId: Int?) = changeFilter { it.copy(roleId = roleId) }

    fun changeStatus(isActive: Boolean?) = changeFilter { it.copy(isActive = isActive) }

    private fun changeFilter(change: (EmployeeFilter) -> EmployeeFilter) {
        _state.update { it.copy(filter = change(it.filter), employees = emptyList(), page = 0) }
        load()
    }

    private fun fetchFirstPage() {
        job?.cancel()
        job = viewModelScope.launch {
            when (val result = getEmployees(page = 1, filter = _state.value.filter)) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        employees = result.data.items,
                        page = result.data.page,
                        totalPages = result.data.totalPages,
                        totalCount = result.data.totalCount,
                    )
                }
                is AppResult.Failure -> _state.update {
                    if (it.isRefreshing) it.copy(isRefreshing = false) else it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    fun loadMore() {
        val s = _state.value
        if (!s.hasMore || s.isLoading || s.isLoadingMore) return
        _state.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        job = viewModelScope.launch {
            when (val result = getEmployees(page = s.page + 1, filter = s.filter)) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        isLoadingMore = false,
                        employees = it.employees + result.data.items,
                        page = result.data.page,
                        totalPages = result.data.totalPages,
                        totalCount = result.data.totalCount,
                    )
                }
                is AppResult.Failure -> _state.update { it.copy(isLoadingMore = false, loadMoreError = result.error) }
            }
        }
    }
}


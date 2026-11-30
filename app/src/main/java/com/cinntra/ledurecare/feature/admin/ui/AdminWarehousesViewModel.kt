package com.cinntra.ledurecare.feature.admin.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinntra.ledurecare.core.common.AppError
import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.feature.admin.domain.CreateWarehouseUseCase
import com.cinntra.ledurecare.feature.admin.domain.WarehouseForm
import com.cinntra.ledurecare.feature.audit.domain.Warehouse
import com.cinntra.ledurecare.feature.audit.domain.WarehouseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AdminWarehousesState(
    val isLoading: Boolean = true,
    val warehouses: List<Warehouse> = emptyList(),
    val error: AppError? = null,
    val isSaving: Boolean = false,
    val saveError: AppError? = null,
    /** Goes up by one each time a warehouse was saved, so the screen can close the form. */
    val savedCount: Int = 0,
)

@HiltViewModel
class AdminWarehousesViewModel @Inject constructor(
    private val repository: WarehouseRepository,
    private val createWarehouse: CreateWarehouseUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(AdminWarehousesState())
    val state: StateFlow<AdminWarehousesState> = _state.asStateFlow()

    init {
        load()
    }

    fun create(form: WarehouseForm) {
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            when (val result = createWarehouse(form)) {
                is AppResult.Success -> {
                    _state.update { it.copy(isSaving = false, savedCount = it.savedCount + 1) }
                    load()
                }
                is AppResult.Failure -> _state.update { it.copy(isSaving = false, saveError = result.error) }
            }
        }
    }

    fun saveErrorShown() = _state.update { it.copy(saveError = null) }

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.getWarehouses()) {
                is AppResult.Success -> _state.update { it.copy(isLoading = false, warehouses = result.data) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }
}

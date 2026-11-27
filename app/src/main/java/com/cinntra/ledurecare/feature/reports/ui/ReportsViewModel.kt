package com.cinntra.ledurecare.feature.reports.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinntra.ledurecare.core.common.AppError
import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.feature.reports.domain.GetStageSummariesUseCase
import com.cinntra.ledurecare.feature.reports.domain.ReportsInvalidator
import com.cinntra.ledurecare.feature.reports.domain.StageSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReportsUiState(
    val isLoading: Boolean = true,
    val summaries: List<StageSummary> = emptyList(),
    val error: AppError? = null,
    /** A pull-to-refresh is running; the cards stay on screen meanwhile. */
    val isRefreshing: Boolean = false,
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val getStageSummaries: GetStageSummariesUseCase,
    invalidator: ReportsInvalidator,
) : ViewModel() {

    private val _state = MutableStateFlow(ReportsUiState())
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    init {
        refresh()
        // A dispatch or delivery changed the stage counts: load them again.
        viewModelScope.launch { invalidator.changes.collect { pullToRefresh() } }
    }

    fun refresh() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = getStageSummaries()) {
                is AppResult.Success -> _state.update { ReportsUiState(isLoading = false, summaries = result.data) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    /** Pull to refresh: loads the counters again without clearing the cards; on a failure the old ones stay. */
    fun pullToRefresh() {
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            when (val result = getStageSummaries()) {
                is AppResult.Success -> _state.update { ReportsUiState(isLoading = false, summaries = result.data) }
                is AppResult.Failure -> _state.update { it.copy(isRefreshing = false) }
            }
        }
    }
}

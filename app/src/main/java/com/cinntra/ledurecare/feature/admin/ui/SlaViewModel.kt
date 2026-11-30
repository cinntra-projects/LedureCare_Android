package com.cinntra.ledurecare.feature.admin.ui

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.common.AppError
import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.feature.admin.domain.GetSlaUseCase
import com.cinntra.ledurecare.feature.admin.domain.SlaSetting
import com.cinntra.ledurecare.feature.admin.domain.UpdateSlaUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

const val SLA_MIN_DAYS = 1
const val SLA_MAX_DAYS = 99

/** The stages shown on the SLA screen, in the order of the design. Others (such as `cn`) are saved but not shown. */
private val SlaShown = listOf("coord", "wh", "transit", "admin_approval", "acc")

/** What a stage is called on this screen and who owns it; a stage the app does not know falls back to the server's label. */
private data class SlaNames(@StringRes val title: Int, @StringRes val owner: Int)

private val SlaNamesByStatus = mapOf(
    "coord" to SlaNames(R.string.sla_stage_coord, R.string.sla_owner_coord),
    "wh" to SlaNames(R.string.sla_stage_wh, R.string.sla_owner_wh),
    "transit" to SlaNames(R.string.sla_stage_transit, R.string.sla_owner_transit),
    "admin_approval" to SlaNames(R.string.sla_stage_admin, R.string.sla_owner_admin),
    "acc" to SlaNames(R.string.sla_stage_acc, R.string.sla_owner_acc),
)

/** One row of the SLA screen. */
data class SlaStage(
    val key: String,
    val number: Int,
    @StringRes val title: Int?,
    @StringRes val owner: Int?,
    val label: String,
    val days: Int,
) {
    val icon: ImageVector get() = slaIcon(key)
}

data class SlaUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    /** Every stage the server returned, including the ones not shown, so saving sends them all. */
    val settings: List<SlaSetting> = emptyList(),
    val isSaving: Boolean = false,
    @StringRes val message: Int? = null,
    val saveError: AppError? = null,
) {
    /** The rows to show: the stages of the design, in its order, numbered from 1. */
    val stages: List<SlaStage>
        get() = SlaShown.mapNotNull { key -> settings.firstOrNull { it.status == key } }
            .mapIndexed { index, setting ->
                val names = SlaNamesByStatus[setting.status]
                SlaStage(setting.status, index + 1, names?.title, names?.owner, setting.label, setting.days)
            }
}

@HiltViewModel
class SlaViewModel @Inject constructor(
    private val getSla: GetSlaUseCase,
    private val updateSla: UpdateSlaUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(SlaUiState())
    val state: StateFlow<SlaUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = getSla()) {
                is AppResult.Success -> _state.update { it.copy(isLoading = false, settings = result.data) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }


    fun change(key: String, days: Int) = _state.update { s ->
        s.copy(settings = s.settings.map { if (it.status == key) it.copy(days = days.coerceIn(SLA_MIN_DAYS, SLA_MAX_DAYS)) else it })
    }

    /** Saves every stage (also the ones not shown, unchanged) and shows what the server stored. */
    fun save() {
        val current = _state.value
        if (current.isSaving || current.settings.isEmpty()) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            when (val result = updateSla(current.settings)) {
                is AppResult.Success -> _state.update {
                    it.copy(isSaving = false, settings = result.data.ifEmpty { it.settings }, message = R.string.sla_saved)
                }
                is AppResult.Failure -> _state.update { it.copy(isSaving = false, saveError = result.error) }
            }
        }
    }

    fun messageShown() = _state.update { it.copy(message = null, saveError = null) }
}

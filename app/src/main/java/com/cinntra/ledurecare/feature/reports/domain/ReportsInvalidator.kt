package com.cinntra.ledurecare.feature.reports.domain

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tells the Reports screens that DLI data changed (a dispatch or a delivery was submitted), so the stage
 * counters and the DLI list behind the detail screen load again instead of showing old numbers.
 */
@Singleton
class ReportsInvalidator @Inject constructor() {
    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val changes: SharedFlow<Unit> = _changes.asSharedFlow()

    fun invalidate() {
        _changes.tryEmit(Unit)
    }
}

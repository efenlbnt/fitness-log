package com.efenlbnt.fitnesslog.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @property isRunning `true` while generating or deleting; both actions are ignored meanwhile.
 * @property result Outcome of the last finished action, `null` before the first one.
 */
data class DebugDataUiState(
    val isRunning: Boolean = false,
    val result: DebugDataResult? = null,
)

sealed interface DebugDataResult {
    data class Generated(val summary: SampleDataSummary) : DebugDataResult

    data object Cleared : DebugDataResult

    /** The action threw; [message] is the exception text (debug only, shown as is). */
    data class Failed(val message: String) : DebugDataResult
}

/** Actions in the debug section of the settings screen, sent after the user confirmed them. */
sealed interface DebugDataUiEvent {
    data object GenerateConfirmed : DebugDataUiEvent

    data object ClearConfirmed : DebugDataUiEvent
}

/** Debug builds only: generates or deletes sample data (see [SampleDataGenerator]). */
@HiltViewModel
class DebugDataViewModel @Inject constructor(
    private val generator: SampleDataGenerator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DebugDataUiState())
    val uiState: StateFlow<DebugDataUiState> = _uiState.asStateFlow()

    fun onEvent(event: DebugDataUiEvent) {
        if (_uiState.value.isRunning) return
        _uiState.update { it.copy(isRunning = true) }
        viewModelScope.launch {
            val result = run(event)
            _uiState.update { DebugDataUiState(isRunning = false, result = result) }
        }
    }

    /** Cancellation is rethrown; any other exception becomes [DebugDataResult.Failed] instead of crashing the app. */
    @Suppress("TooGenericExceptionCaught")
    private suspend fun run(event: DebugDataUiEvent): DebugDataResult = try {
        when (event) {
            DebugDataUiEvent.GenerateConfirmed -> DebugDataResult.Generated(
                generator.generate(ZoneId.systemDefault(), WeekFields.of(Locale.getDefault())),
            )

            DebugDataUiEvent.ClearConfirmed -> {
                generator.clear()
                DebugDataResult.Cleared
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DebugDataResult.Failed(e.toString())
    }
}

package ru.werdex.recipebox.presentation.recipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.werdex.recipebox.domain.model.CookingTimer
import ru.werdex.recipebox.domain.repository.TimerRepository

internal data class ActiveTimersUiState(
    val timers: List<CookingTimer> = emptyList(),
    val now: Long = 0L,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val cancelFailed: Boolean = false,
    val cancelling: Set<CookingTimer> = emptySet()
)

internal class ActiveTimersViewModel(private val repository: TimerRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ActiveTimersUiState())
    val uiState = _uiState.asStateFlow()
    val count = uiState.map { it.timers.size }.distinctUntilChanged()
    private var observation: Job? = null

    init { reload() }

    fun reload() {
        observation?.cancel()
        _uiState.update { it.copy(loading = true, loadFailed = false) }
        observation = viewModelScope.launch {
            repository.observeTimers().catch {
                _uiState.update { state -> state.copy(loading = false, loadFailed = true) }
            }.collectLatest { timers ->
                val ordered = timers.sortedBy { it.endTimeMillis }
                while (true) {
                    val now = System.currentTimeMillis()
                    val active = ordered.filter { it.endTimeMillis > now }
                    _uiState.update { it.copy(timers = active, now = now, loading = false) }
                    if (active.isEmpty()) break
                    val nextTick = active.minOf {
                        val remaining = it.remainingMillis(now)
                        (remaining % 1_000L).takeIf { remainder -> remainder != 0L } ?: 1_000L
                    }
                    delay(nextTick)
                }
            }
        }
    }

    fun cancel(timer: CookingTimer) {
        if (timer in _uiState.value.cancelling) return
        _uiState.update { it.copy(cancelling = it.cancelling + timer, cancelFailed = false) }
        viewModelScope.launch {
            try {
                repository.cancel(timer.recipeId, timer.stepNumber)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(cancelFailed = true) }
            } finally {
                _uiState.update { it.copy(cancelling = it.cancelling - timer) }
            }
        }
    }
}

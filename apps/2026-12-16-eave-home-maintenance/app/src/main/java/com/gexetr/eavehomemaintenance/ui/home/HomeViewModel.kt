package com.gexetr.eavehomemaintenance.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.SettingsStore
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Home screen state holder.
 *
 * The ledger is read on the IO dispatcher so a growing file never blocks the main thread; settings
 * arrive as a flow so a changed due-soon horizon reclassifies the due list without reopening the
 * screen. The constructor takes plain lambdas rather than Android stores, keeping the class free of
 * Context and making the mapping in [buildHomeUiState] independently testable.
 */
class HomeViewModel(
    private val loadLedger: () -> Ledger,
    private val settingsFlow: Flow<AppSettings>,
    private val today: () -> LocalDate = { LocalDate.now() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    @Volatile
    private var ledger: Ledger = Ledger()
    private var settings: AppSettings = AppSettings()
    private var hasLedger: Boolean = false

    init {
        viewModelScope.launch {
            settingsFlow.collect { value ->
                settings = value
                rebuild()
            }
        }
        refresh()
    }

    /** Reloads the ledger off the main thread and recomputes the home state; called on ON_RESUME. */
    fun refresh() {
        viewModelScope.launch {
            val loaded = withContext(ioDispatcher) { loadLedger() }
            ledger = loaded
            hasLedger = true
            rebuild()
        }
    }

    fun dismissMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun rebuild() {
        if (!hasLedger) return
        _uiState.value = buildHomeUiState(ledger, settings, today())
    }

    companion object {
        fun factory(
            ledger: LedgerRepository,
            settingsStore: SettingsStore,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(
                loadLedger = { ledger.load() },
                settingsFlow = settingsStore.settings,
            ) as T
        }
    }
}

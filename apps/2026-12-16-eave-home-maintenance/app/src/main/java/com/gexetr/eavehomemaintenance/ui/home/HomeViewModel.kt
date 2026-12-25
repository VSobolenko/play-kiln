package com.gexetr.eavehomemaintenance.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.SettingsStore
import com.gexetr.eavehomemaintenance.domain.StoreRecovery
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Home screen state holder.
 *
 * The ledger is read on the IO dispatcher so a growing file never blocks the main thread; settings
 * arrive as a flow so a changed due-soon horizon reclassifies the due list without reopening the
 * screen. Recovery state is observed from the repository and a pending recovery is never hidden.
 * The search query is persisted in [SavedStateHandle] so it survives process recreation.
 */
class HomeViewModel(
    private val loadLedger: () -> Ledger,
    private val settingsFlow: Flow<AppSettings>,
    private val today: () -> LocalDate = { LocalDate.now() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val recoveryFlow: Flow<StoreRecovery?> = flowOf(null),
    private val restoreFromQuarantineAction: () -> Boolean = { false },
    private val startFreshAction: () -> Boolean = { false },
    private val dismissRecoveryAction: () -> Boolean = { false },
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    @Volatile
    private var ledger: Ledger = Ledger()
    private var settings: AppSettings = AppSettings()
    private var hasLedger: Boolean = false
    private var recovery: StoreRecovery? = null
    private val isUnlockedFlow = MutableStateFlow(false)

    private var queryValue: String
        get() = savedStateHandle[KEY_QUERY] ?: ""
        set(value) {
            savedStateHandle[KEY_QUERY] = value
        }

    init {
        viewModelScope.launch {
            settingsFlow.collect { value ->
                settings = value
                rebuild()
            }
        }
        viewModelScope.launch {
            recoveryFlow.collect { value ->
                recovery = value
                rebuild()
            }
        }
        refresh()
    }

    /** Updates the Free/Paid transition state so limit banners stay truthful offline too. */
    fun setUnlocked(unlocked: Boolean) {
        isUnlockedFlow.value = unlocked
        rebuild()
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

    fun setQuery(value: String) {
        queryValue = value
        rebuild()
    }

    fun setFilter(value: HomeFilter) {
        savedStateHandle[KEY_FILTER] = value.name
        rebuild()
    }

    fun setSort(value: HomeSort) {
        savedStateHandle[KEY_SORT] = value.name
        rebuild()
    }

    fun restoreFromQuarantine() = resolveRecovery(restoreFromQuarantineAction)

    fun startFresh() = resolveRecovery(startFreshAction)

    fun dismissRecovery() = resolveRecovery(dismissRecoveryAction)

    private fun resolveRecovery(action: () -> Boolean) {
        viewModelScope.launch {
            val success = withContext(ioDispatcher) {
                try {
                    action()
                } catch (_: Exception) {
                    false
                }
            }
            if (success) {
                refresh()
            } else {
                _uiState.update { it.copy(snackbarMessage = HomeMessage.RECOVERY_ACTION_FAILED) }
            }
        }
    }

    fun dismissMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun rebuild() {
        if (!hasLedger) return
        val current = _uiState.value
        val savedFilter = savedStateHandle.get<String>(KEY_FILTER)
            ?.let { runCatching { HomeFilter.valueOf(it) }.getOrNull() }
            ?: HomeFilter.ALL
        val savedSort = savedStateHandle.get<String>(KEY_SORT)
            ?.let { runCatching { HomeSort.valueOf(it) }.getOrNull() }
            ?: HomeSort.NAME
        // Keep the current in-memory selection when a value is already present in the handle.
        val filter = savedFilter
        val sort = savedSort
        val rebuilt = buildHomeUiState(
            ledger = ledger,
            settings = settings,
            today = today(),
            isUnlocked = isUnlockedFlow.value,
            query = queryValue,
            filter = filter,
            sort = sort,
            recovery = recovery,
        )
        _uiState.value = rebuilt.copy(
            snackbarMessage = current.snackbarMessage,
        )
    }

    companion object {
        private const val KEY_QUERY = "home_query"
        private const val KEY_FILTER = "home_filter"
        private const val KEY_SORT = "home_sort"

        fun factory(
            ledger: LedgerRepository,
            settingsStore: SettingsStore,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(
                loadLedger = { ledger.load() },
                settingsFlow = settingsStore.settings,
                recoveryFlow = ledger.recovery,
                restoreFromQuarantineAction = { ledger.restoreFromQuarantine() },
                startFreshAction = { ledger.startFresh() },
                dismissRecoveryAction = { ledger.dismissRecovery() },
            ) as T

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val handle = extras.createSavedStateHandle()
                return HomeViewModel(
                    loadLedger = { ledger.load() },
                    settingsFlow = settingsStore.settings,
                    recoveryFlow = ledger.recovery,
                    restoreFromQuarantineAction = { ledger.restoreFromQuarantine() },
                    startFreshAction = { ledger.startFresh() },
                    dismissRecoveryAction = { ledger.dismissRecovery() },
                    savedStateHandle = handle,
                ) as T
            }
        }
    }
}

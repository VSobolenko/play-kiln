package com.gexetr.eavehomemaintenance.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.eavehomemaintenance.data.AppSettings
import com.gexetr.eavehomemaintenance.data.DataStoreSettingsStore
import com.gexetr.eavehomemaintenance.data.LedgerStore
import com.gexetr.eavehomemaintenance.domain.Ledger
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Home screen state holder.
 *
 * The ledger is a synchronous file read, so [refresh] reloads it directly; settings arrive as a
 * flow so a changed due-soon horizon reclassifies the due list without reopening the screen. The
 * constructor takes plain lambdas rather than Android stores, keeping the class free of Context
 * and making the mapping in [buildHomeUiState] independently testable.
 */
class HomeViewModel(
    private val loadLedger: () -> Ledger,
    private val settingsFlow: Flow<AppSettings>,
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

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

    /** Reloads the ledger from disk and recomputes the home state; called on ON_RESUME. */
    fun refresh() {
        ledger = loadLedger()
        hasLedger = true
        rebuild()
    }

    fun dismissMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun rebuild() {
        if (!hasLedger) return
        _uiState.value = buildHomeUiState(ledger, settings, today())
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val applicationContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val ledgerStore = LedgerStore(applicationContext)
                    val settingsStore = DataStoreSettingsStore(applicationContext)
                    return HomeViewModel(
                        loadLedger = { ledgerStore.load() },
                        settingsFlow = settingsStore.settings,
                    ) as T
                }
            }
        }
    }
}

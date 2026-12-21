package com.gexetr.eavehomemaintenance.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.SettingsStore
import com.gexetr.eavehomemaintenance.domain.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The settings screen's state holder.
 *
 * It owns no state of its own: the DataStore is the single source of truth, so the ViewModel forwards
 * the store's flow and the user's writes. A `MutableStateFlow` mirror here would be a second copy of
 * the truth that can drift from the file — the defect a settings screen is most likely to ship,
 * because a mirror looks correct until two writers disagree.
 *
 * `WhileSubscribed(5_000)` keeps the flow alive across a configuration change without keeping it
 * alive while the screen is off the back stack.
 */
class SettingsViewModel(private val store: SettingsStore) : ViewModel() {

    val state: StateFlow<AppSettings> = store.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = AppSettings(),
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { store.setThemeMode(mode) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { store.setHapticsEnabled(enabled) }
    }

    fun setConfirmBeforeDelete(enabled: Boolean) {
        viewModelScope.launch { store.setConfirmBeforeDelete(enabled) }
    }

    fun setDueSoonDays(days: Int) {
        viewModelScope.launch { store.setDueSoonDays(days) }
    }

    companion object {
        /**
         * Builds the ViewModel against the container's domain contract.
         *
         * The store is supplied by the composition root, so the screen and ViewModel never name the
         * data implementation and a preview or test can supply an in-memory store.
         */
        fun factory(store: SettingsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SettingsViewModel(store) as T
            }
    }
}

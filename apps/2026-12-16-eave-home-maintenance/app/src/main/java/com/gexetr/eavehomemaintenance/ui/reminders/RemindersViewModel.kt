package com.gexetr.eavehomemaintenance.ui.reminders

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.eavehomemaintenance.data.AppSettings
import com.gexetr.eavehomemaintenance.data.DataStoreSettingsStore
import com.gexetr.eavehomemaintenance.data.LedgerStore
import com.gexetr.eavehomemaintenance.data.ReminderScheduler
import com.gexetr.eavehomemaintenance.data.SettingsStore
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.DueTask
import com.gexetr.eavehomemaintenance.domain.Ledger
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ReminderRow(
    val task: DueTask,
    val status: DueStatus,
)

enum class ReminderSectionKind {
    OVERDUE,
    DUE_SOON,
    SCHEDULED,
    WARRANTY,
}

@Immutable
data class ReminderSection(
    val kind: ReminderSectionKind,
    val rows: List<ReminderRow>,
)

@Immutable
data class RemindersUiState(
    val loaded: Boolean = false,
    val sections: List<ReminderSection> = emptyList(),
    val totalTasks: Int = 0,
)

/**
 * Builds the reminders screen's grouped list from the ledger using [DueDates.tasks] and keeps the
 * OS alarm schedule in sync with it. Sections: overdue, due soon, scheduled (with warranty tasks
 * given their own watch section), all ordered by due date.
 */
class RemindersViewModel(
    private val context: Context,
    private val ledgerStore: LedgerStore,
    private val reminderScheduler: ReminderScheduler,
    private val settingsStore: SettingsStore,
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(RemindersUiState())
    val uiState: StateFlow<RemindersUiState> = _uiState.asStateFlow()

    private var settings = AppSettings()
    private var ledger: Ledger = Ledger()

    init {
        runCatching { ReminderScheduler.ensureChannel(context) }
        reload()
        viewModelScope.launch {
            settingsStore.settings.collect { current ->
                settings = current
                reload()
            }
        }
        syncReminders()
    }

    /** Recomputes the list from disk; called on resume so sibling edits appear. */
    fun reload() {
        val loaded = ledgerStore.load()
        ledger = loaded
        val now = today()
        val dueSoonDays = settings.dueSoonDays
        val tasks = DueDates.tasks(loaded, now, dueSoonDays).map { task ->
            ReminderRow(task = task, status = DueDates.status(task.dueDate, now, dueSoonDays))
        }
        val overdue = tasks.filter { it.status == DueStatus.OVERDUE }
        val dueSoon = tasks.filter { it.status == DueStatus.DUE_SOON }
        val scheduled = tasks.filter {
            !it.task.isWarranty && (it.status == DueStatus.SCHEDULED || it.status == DueStatus.NONE)
        }
        val warranty = tasks.filter {
            it.task.isWarranty && it.status != DueStatus.OVERDUE && it.status != DueStatus.DUE_SOON
        }
        val sections = buildList {
            if (overdue.isNotEmpty()) add(ReminderSection(ReminderSectionKind.OVERDUE, overdue))
            if (dueSoon.isNotEmpty()) add(ReminderSection(ReminderSectionKind.DUE_SOON, dueSoon))
            if (scheduled.isNotEmpty()) add(ReminderSection(ReminderSectionKind.SCHEDULED, scheduled))
            if (warranty.isNotEmpty()) add(ReminderSection(ReminderSectionKind.WARRANTY, warranty))
        }
        val total = overdue.size + dueSoon.size + scheduled.size + warranty.size
        _uiState.update {
            it.copy(loaded = true, sections = sections, totalTasks = total)
        }
    }

    /** Ensures the notification channel and re-syncs scheduled alarms from the current ledger. */
    fun syncReminders() {
        runCatching { ReminderScheduler.ensureChannel(context) }
        runCatching { reminderScheduler.sync(ledgerStore.load(), today()) }
        reload()
    }

    fun onResume() {
        reload()
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    RemindersViewModel(
                        context = appContext,
                        ledgerStore = LedgerStore(appContext),
                        reminderScheduler = ReminderScheduler(appContext),
                        settingsStore = DataStoreSettingsStore(appContext),
                    ) as T
            }
        }
    }
}

package com.gexetr.eavehomemaintenance.ui.reminders

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.DueTask
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import com.gexetr.eavehomemaintenance.domain.SettingsStore
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
 *
 * Ledger reads and WorkManager syncs run on the IO dispatcher; only the state publication happens
 * on the main thread.
 */
class RemindersViewModel(
    private val ledgerStore: LedgerRepository,
    private val reminderScheduler: ReminderSchedulerService,
    private val settingsStore: SettingsStore,
    private val today: () -> LocalDate = { LocalDate.now() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RemindersUiState())
    val uiState: StateFlow<RemindersUiState> = _uiState.asStateFlow()

    private var settings = AppSettings()
    private var ledger: Ledger = Ledger()
    private var reloadJob: Job? = null

    init {
        ensureChannelAsync()
        reload()
        viewModelScope.launch {
            settingsStore.settings.collect { current ->
                settings = current
                reload()
            }
        }
        syncReminders()
    }

    private fun ensureChannelAsync() {
        viewModelScope.launch(ioDispatcher) {
            runCatching { reminderScheduler.ensureChannel() }
        }
    }

    /** Recomputes the list from disk off the main thread; called on resume so sibling edits appear. */
    fun reload() {
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            val loaded = withContext(ioDispatcher) { ledgerStore.load() }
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
    }

    /** Ensures the notification channel and re-syncs scheduled alarms from the current ledger. */
    fun syncReminders() {
        ensureChannelAsync()
        viewModelScope.launch {
            withContext(ioDispatcher) {
                runCatching { reminderScheduler.sync(ledgerStore.load(), today()) }
            }
            reload()
        }
    }

    fun onResume() {
        reload()
    }

    companion object {
        fun factory(
            ledger: LedgerRepository,
            reminders: ReminderSchedulerService,
            settings: SettingsStore,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = RemindersViewModel(
                ledgerStore = ledger,
                reminderScheduler = reminders,
                settingsStore = settings,
            ) as T
        }
    }
}

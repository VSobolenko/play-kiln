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
import com.gexetr.eavehomemaintenance.domain.ReminderInterval
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import com.gexetr.eavehomemaintenance.domain.SettingsStore
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class ReminderRow(
    val task: DueTask,
    val status: DueStatus,
    val intervalId: String? = null,
    val intervalMonths: Int? = null,
    val lastDoneDate: String? = null,
    val nextDueDate: String? = null,
    val enabled: Boolean = true,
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
data class ReminderAssetOption(
    val id: String,
    val name: String,
)

@Immutable
data class IntervalEditorState(
    val isNew: Boolean = true,
    val intervalId: String? = null,
    val assetId: String = "",
    val taskLabel: String = "",
    val intervalMonths: String = "12",
    val lastDoneDate: String = "",
    val nextDueDate: String = "",
    val enabled: Boolean = true,
    val taskError: Boolean = false,
    val monthsError: Boolean = false,
    val lastDoneError: Boolean = false,
    val nextDueError: Boolean = false,
    val assetError: Boolean = false,
)

enum class RemindersMessage {
    SAVED,
    COMPLETED,
    SNOOZED,
    DELETED,
    UPDATED,
    RESTORED,
    RESTORE_FAILED,
    NO_ASSETS,
    FAILED,
}

@Immutable
data class RemindersUiState(
    val loaded: Boolean = false,
    val sections: List<ReminderSection> = emptyList(),
    val totalTasks: Int = 0,
    val assets: List<ReminderAssetOption> = emptyList(),
    val editor: IntervalEditorState? = null,
    val pendingDeleteIntervalId: String? = null,
    val message: RemindersMessage? = null,
    val canUndo: Boolean = false,
)

/**
 * Builds the reminders screen's grouped list from the ledger using [DueDates.tasks] and keeps the
 * OS alarm schedule in sync with it. Sections: overdue, due soon, scheduled (with warranty tasks
 * given their own watch section), all ordered by due date.
 *
 * The list is readable on every plan; mutation actions (create/edit/complete/snooze/delete) are
 * gated on the paid entitlement here as well as at the scheduling boundary. Ledger reads and
 * syncs run on the IO dispatcher; only state publication happens on the main thread.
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
    private var unlocked: Boolean = true
    private var undoAction: UndoAction? = null

    private sealed interface UndoAction {
        data class RestoreInterval(
            val assetId: String,
            val interval: ReminderInterval,
        ) : UndoAction

        data class ReinsertInterval(
            val assetId: String,
            val interval: ReminderInterval,
        ) : UndoAction
    }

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

    fun setUnlocked(value: Boolean) {
        if (unlocked != value) {
            unlocked = value
            if (!value) {
                _uiState.update { it.copy(editor = null, pendingDeleteIntervalId = null) }
            }
            syncReminders()
        }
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
            val intervalsByAsset = loaded.assets.associate { asset ->
                asset.id to asset.intervals.associateBy { it.id }
            }
            val tasks = DueDates.tasks(loaded, now, dueSoonDays).map { task ->
                val interval = intervalsByAsset[task.assetId]?.get(task.id)
                ReminderRow(
                    task = task,
                    status = DueDates.status(task.dueDate, now, dueSoonDays),
                    intervalId = if (task.isWarranty) null else task.id,
                    intervalMonths = interval?.intervalMonths,
                    lastDoneDate = interval?.lastDoneDate,
                    nextDueDate = interval?.nextDueDate,
                    enabled = interval?.enabled ?: true,
                )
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
            val assets = loaded.assets
                .filter { it.archivedAt == null }
                .map { ReminderAssetOption(id = it.id, name = it.name) }
            _uiState.update {
                it.copy(
                    loaded = true,
                    sections = sections,
                    totalTasks = total,
                    assets = assets,
                )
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

    // ----- Interval editor -------------------------------------------------------------------

    fun openNewIntervalEditor() {
        if (!unlocked) return
        val assets = ledger.assets.filter { it.archivedAt == null }
        if (assets.isEmpty()) {
            _uiState.update { it.copy(message = RemindersMessage.NO_ASSETS) }
            return
        }
        _uiState.update {
            it.copy(
                editor = IntervalEditorState(
                    isNew = true,
                    assetId = assets.first().id,
                    nextDueDate = today().toString(),
                ),
            )
        }
    }

    fun openEditInterval(intervalId: String) {
        if (!unlocked) return
        val asset = ledger.assets.firstOrNull { asset ->
            asset.intervals.any { it.id == intervalId }
        } ?: return
        val interval = asset.intervals.first { it.id == intervalId }
        _uiState.update {
            it.copy(
                editor = IntervalEditorState(
                    isNew = false,
                    intervalId = interval.id,
                    assetId = asset.id,
                    taskLabel = interval.taskLabel,
                    intervalMonths = interval.intervalMonths.toString(),
                    lastDoneDate = interval.lastDoneDate.orEmpty(),
                    nextDueDate = interval.nextDueDate.orEmpty(),
                    enabled = interval.enabled,
                ),
            )
        }
    }

    fun updateEditor(transform: (IntervalEditorState) -> IntervalEditorState) {
        _uiState.update { state ->
            state.editor?.let { state.copy(editor = transform(it)) } ?: state
        }
    }

    fun closeEditor() {
        _uiState.update { it.copy(editor = null) }
    }

    fun saveEditor() {
        if (!unlocked) return
        val editor = _uiState.value.editor ?: return
        val taskLabel = editor.taskLabel.trim()
        val months = editor.intervalMonths.trim().toIntOrNull()
        val lastDone = editor.lastDoneDate.trim().ifEmpty { null }
        val nextDue = editor.nextDueDate.trim().ifEmpty { null }
        val taskError = taskLabel.isEmpty()
        val monthsError = months == null || months !in 1..120
        val lastDoneError = lastDone != null && DueDates.parseDate(lastDone) == null
        val nextDueError = nextDue != null && DueDates.parseDate(nextDue) == null
        val assetError = editor.assetId.isEmpty() ||
            ledger.assets.none { it.id == editor.assetId && it.archivedAt == null }
        if (taskError || monthsError || lastDoneError || nextDueError || assetError) {
            _uiState.update { state ->
                state.copy(
                    editor = editor.copy(
                        taskError = taskError,
                        monthsError = monthsError,
                        lastDoneError = lastDoneError,
                        nextDueError = nextDueError,
                        assetError = assetError,
                    ),
                )
            }
            return
        }
        val assetId = editor.assetId
        val intervalId = editor.intervalId ?: UUID.randomUUID().toString()
        val interval = ReminderInterval(
            id = intervalId,
            assetId = assetId,
            taskLabel = taskLabel,
            intervalMonths = months,
            lastDoneDate = lastDone,
            nextDueDate = nextDue,
            enabled = editor.enabled,
        )
        mutate(
            transform = { current ->
                current.copy(
                    assets = current.assets.map { asset ->
                        if (asset.id != assetId) {
                            asset
                        } else {
                            val existing = asset.intervals.any { it.id == interval.id }
                            val intervals = if (existing) {
                                asset.intervals.map { if (it.id == interval.id) interval else it }
                            } else {
                                asset.intervals + interval
                            }
                            asset.copy(intervals = intervals)
                        }
                    },
                )
            },
            message = RemindersMessage.SAVED,
            undo = null,
        )
        _uiState.update { it.copy(editor = null) }
    }

    // ----- Row actions -----------------------------------------------------------------------

    fun completeInterval(intervalId: String) {
        if (!unlocked) return
        val asset = ledger.assets.firstOrNull { asset ->
            asset.intervals.any { it.id == intervalId }
        } ?: return
        val previous = asset.intervals.first { it.id == intervalId }
        val completionDate = today()
        mutate(
            transform = { current ->
                current.copy(
                    assets = current.assets.map { a ->
                        if (a.id != asset.id) {
                            a
                        } else {
                            a.copy(
                                intervals = a.intervals.map { interval ->
                                    if (interval.id == intervalId) {
                                        DueDates.complete(interval, completionDate)
                                    } else {
                                        interval
                                    }
                                },
                            )
                        }
                    },
                )
            },
            message = RemindersMessage.COMPLETED,
            undo = UndoAction.RestoreInterval(asset.id, previous),
        )
    }

    /** Postpones the next due date by [days] (default 7), keeping the recurrence interval. */
    fun snoozeInterval(intervalId: String, days: Long = 7) {
        if (!unlocked) return
        val asset = ledger.assets.firstOrNull { asset ->
            asset.intervals.any { it.id == intervalId }
        } ?: return
        val newAnchor = today().plusDays(days).toString()
        mutate(
            transform = { current ->
                current.copy(
                    assets = current.assets.map { a ->
                        if (a.id != asset.id) {
                            a
                        } else {
                            a.copy(
                                intervals = a.intervals.map { interval ->
                                    if (interval.id == intervalId) {
                                        interval.copy(nextDueDate = newAnchor)
                                    } else {
                                        interval
                                    }
                                },
                            )
                        }
                    },
                )
            },
            message = RemindersMessage.SNOOZED,
            undo = null,
        )
    }

    fun toggleIntervalEnabled(intervalId: String) {
        if (!unlocked) return
        mutate(
            transform = { current ->
                current.copy(
                    assets = current.assets.map { asset ->
                        if (asset.intervals.none { it.id == intervalId }) {
                            asset
                        } else {
                            asset.copy(
                                intervals = asset.intervals.map { interval ->
                                    if (interval.id == intervalId) {
                                        interval.copy(enabled = !interval.enabled)
                                    } else {
                                        interval
                                    }
                                },
                            )
                        }
                    },
                )
            },
            message = RemindersMessage.UPDATED,
            undo = null,
        )
    }

    fun requestDeleteInterval(intervalId: String) {
        if (!unlocked) return
        if (settings.confirmBeforeDelete) {
            _uiState.update { it.copy(pendingDeleteIntervalId = intervalId) }
        } else {
            deleteInterval(intervalId)
        }
    }

    fun dismissDeleteInterval() {
        _uiState.update { it.copy(pendingDeleteIntervalId = null) }
    }

    fun confirmDeleteInterval() {
        val id = _uiState.value.pendingDeleteIntervalId ?: return
        _uiState.update { it.copy(pendingDeleteIntervalId = null) }
        deleteInterval(id)
    }

    private fun deleteInterval(intervalId: String) {
        if (!unlocked) return
        val asset = ledger.assets.firstOrNull { asset ->
            asset.intervals.any { it.id == intervalId }
        } ?: return
        val previous = asset.intervals.first { it.id == intervalId }
        mutate(
            transform = { current ->
                current.copy(
                    assets = current.assets.map { a ->
                        if (a.id != asset.id) {
                            a
                        } else {
                            a.copy(intervals = a.intervals.filterNot { it.id == intervalId })
                        }
                    },
                )
            },
            message = RemindersMessage.DELETED,
            undo = UndoAction.ReinsertInterval(asset.id, previous),
        )
    }

    fun undo() {
        val action = undoAction ?: return
        undoAction = null
        val transform: (Ledger) -> Ledger = when (action) {
            is UndoAction.RestoreInterval -> { current ->
                current.copy(
                    assets = current.assets.map { asset ->
                        if (asset.id != action.assetId) {
                            asset
                        } else {
                            val exists = asset.intervals.any { it.id == action.interval.id }
                            asset.copy(
                                intervals = if (exists) {
                                    asset.intervals.map {
                                        if (it.id == action.interval.id) action.interval else it
                                    }
                                } else {
                                    asset.intervals + action.interval
                                },
                            )
                        }
                    },
                )
            }
            is UndoAction.ReinsertInterval -> { current ->
                current.copy(
                    assets = current.assets.map { asset ->
                        if (asset.id != action.assetId) {
                            asset
                        } else if (asset.intervals.any { it.id == action.interval.id }) {
                            asset
                        } else {
                            asset.copy(intervals = asset.intervals + action.interval)
                        }
                    },
                )
            }
        }
        mutate(transform = transform, message = RemindersMessage.RESTORED, undo = null)
    }

    fun discardUndo() {
        undoAction = null
        _uiState.update { it.copy(canUndo = false) }
    }

    fun messageConsumed() {
        _uiState.update { it.copy(message = null) }
    }

    private fun mutate(
        transform: (Ledger) -> Ledger,
        message: RemindersMessage,
        undo: UndoAction?,
    ) {
        undoAction = undo
        viewModelScope.launch {
            val result = withContext(ioDispatcher) {
                runCatching {
                    val updated = ledgerStore.update(transform)
                    runCatching { reminderScheduler.sync(updated, today()) }
                    updated
                }
            }
            if (result.isSuccess) {
                ledger = result.getOrThrow()
                _uiState.update {
                    it.copy(
                        message = message,
                        canUndo = undo != null,
                    )
                }
            } else {
                undoAction = null
                _uiState.update {
                    it.copy(message = RemindersMessage.FAILED, canUndo = false)
                }
            }
            reload()
        }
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

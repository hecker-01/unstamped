package com.unstamped.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Phase { Idle, Folders, Scanning, Preview, Moving, Result }
enum class Filter { All, Photos, Videos }

data class UiState(
    val phase: Phase = Phase.Idle,
    val folders: List<FolderInfo> = emptyList(),
    val folder: String? = null,
    val destination: String = DEFAULT_DESTINATION,
    val destinations: List<String> = emptyList(),
    val scannedCount: Int = 0,
    val skipped: Int = 0,
    val items: List<MediaItem> = emptyList(),
    val selected: Set<String> = emptySet(),
    val filter: Filter = Filter.All,
    val outcomes: List<MoveOutcome> = emptyList(),
) {
    val visible: List<MediaItem>
        get() = when (filter) {
            Filter.All -> items
            Filter.Photos -> items.filter { it.kind == MediaKind.Image }
            Filter.Videos -> items.filter { it.kind == MediaKind.Video }
        }
    val selectedVisible: List<MediaItem> get() = visible.filter { it.key in selected }
    val destinationName: String get() = cleanDestination(destination)
    val moved: Int get() = outcomes.count { it.success }
    val failed: Int get() = outcomes.count { !it.success }
}

class UnstampedViewModel(app: Application) : AndroidViewModel(app) {
    private val scanner = MediaScanner(app)
    private val mover = MediaMover(app.contentResolver)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var pendingMove: List<MediaItem> = emptyList()
    private var pendingDestination: String = DEFAULT_DESTINATION

    /** Loads the folder list only from Idle, so rotation never reloads. */
    fun startIfIdle() {
        if (_state.value.phase == Phase.Idle) loadFolders()
    }

    fun loadFolders() {
        val destination = _state.value.destination
        _state.value = UiState(phase = Phase.Idle, destination = destination)
        viewModelScope.launch {
            val folders = scanner.listFolders()
            val destinations = scanner.listDestinations()
            val default = folders.firstOrNull { it.path.equals("DCIM/Camera/", ignoreCase = true) }
                ?: folders.firstOrNull()
            _state.value = UiState(
                phase = Phase.Folders,
                folders = folders,
                folder = default?.path,
                destination = destination,
                destinations = destinations,
            )
        }
    }

    fun setDestination(name: String) = _state.update { it.copy(destination = name) }

    fun selectFolder(path: String) = _state.update { it.copy(folder = path) }

    fun scan() {
        val folder = _state.value.folder ?: return
        _state.value = UiState(phase = Phase.Scanning, folder = folder, destination = _state.value.destination)
        viewModelScope.launch {
            val result = scanner.scan(folder) { count -> _state.update { it.copy(scannedCount = count) } }
            _state.update {
                it.copy(
                    phase = Phase.Preview,
                    items = result.items,
                    skipped = result.skipped,
                    selected = result.items.map { item -> item.key }.toSet(),
                )
            }
        }
    }

    fun toggle(item: MediaItem) = _state.update {
        it.copy(selected = if (item.key in it.selected) it.selected - item.key else it.selected + item.key)
    }

    fun selectAll() = _state.update { it.copy(selected = it.selected + it.visible.map { i -> i.key }) }

    fun clear() = _state.update { it.copy(selected = it.selected - it.visible.map { i -> i.key }.toSet()) }

    fun setFilter(filter: Filter) = _state.update { it.copy(filter = filter) }

    /** Returns the consent request for the selected visible items, or null if none. */
    fun prepareMove(): android.app.PendingIntent? {
        val items = _state.value.selectedVisible
        if (items.isEmpty()) return null
        pendingMove = items
        pendingDestination = _state.value.destinationName
        return mover.createConsentRequest(items)
    }

    fun onConsent(granted: Boolean) {
        val items = pendingMove
        pendingMove = emptyList()
        if (!granted || items.isEmpty()) return
        _state.update { it.copy(phase = Phase.Moving) }
        viewModelScope.launch {
            val outcomes = mover.move(items, pendingDestination)
            _state.update { it.copy(phase = Phase.Result, outcomes = outcomes) }
        }
    }
}

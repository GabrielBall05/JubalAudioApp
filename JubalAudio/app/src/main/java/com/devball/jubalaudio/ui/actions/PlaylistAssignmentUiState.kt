package com.devball.jubalaudio.ui.actions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

//Identifies the currently displayed playlist-assignment overlay
sealed interface PlaylistAssignmentOverlay {
    object None : PlaylistAssignmentOverlay
    object Picker : PlaylistAssignmentOverlay
    object CreatePlaylist : PlaylistAssignmentOverlay
}

//State holder for the playlist-assignment workflow.
//Manages presentation state only.
//Actual playlist operations are delegated to the calling screen's ViewModel.
@Stable
class PlaylistAssignmentUiState {
    var overlay by mutableStateOf<PlaylistAssignmentOverlay>(PlaylistAssignmentOverlay.None)
        private set

    //Media items currently being assigned to playlists
    var mediaIds by mutableStateOf<List<Int>>(emptyList())
        private set

    //Selections survive transitions between Picker and CreatePlaylist
    private var _selectedPlaylistIds by mutableStateOf<List<Int>>(emptyList())
    val selectedPlaylistIds: List<Int>
        get() = _selectedPlaylistIds

    //Changes only when a new assignment workflow is opened - used by the host to refresh available playlists
    var refreshRequestId by mutableIntStateOf(0)
        private set

    //Opens a new assignment workflow
    fun showPicker(mediaIds: List<Int>) {
        val items = mediaIds.distinct()

        if (items.isEmpty()) {
            dismiss()
            return
        }

        this.mediaIds = items
        _selectedPlaylistIds = emptyList()
        refreshRequestId++
        overlay = PlaylistAssignmentOverlay.Picker
    }

    //Transitions to playlist creation without losing assignment state
    fun showCreatePlaylist() {
        if (overlay == PlaylistAssignmentOverlay.Picker) overlay = PlaylistAssignmentOverlay.CreatePlaylist
    }

    //Returns to the picker while preserving selections and media IDs
    fun returnToPicker() {
        if (overlay == PlaylistAssignmentOverlay.CreatePlaylist) overlay = PlaylistAssignmentOverlay.Picker
    }

    //Toggles selection for a given playlist in the Picker
    fun togglePlaylistSelection(playlistId: Int) {
        _selectedPlaylistIds = if (playlistId in _selectedPlaylistIds) _selectedPlaylistIds - playlistId
        else _selectedPlaylistIds + playlistId
    }

    //Clears the entire assignment workflow
    fun dismiss() {
        overlay = PlaylistAssignmentOverlay.None
        mediaIds = emptyList()
        _selectedPlaylistIds = emptyList()
    }
}

//Creates and remembers a PlaylistAssignmentUiState for a screen
@Composable
fun rememberPlaylistAssignmentUiState(): PlaylistAssignmentUiState {
    return remember { PlaylistAssignmentUiState() }
}
package com.devball.jubalaudio.ui.actions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.devball.jubalaudio.data.local.entity.MediaEntity
import com.devball.jubalaudio.data.local.entity.PlaylistEntity

//Identifies the screen/context from which a playlist action originated
//This determines which options are available and provides
//any additional context required by those actions.
sealed interface PlaylistActionContext {
    data class Playlists(val playlist: PlaylistEntity) : PlaylistActionContext
    data class PlaylistDetails(val playlist: PlaylistEntity) : PlaylistActionContext
}

//Represents the currently displayed playlist-related overlay.
//Only one overlay can be active at a time.
sealed interface PlaylistActionOverlay {
    object None : PlaylistActionOverlay

    data class Options(
        val playlist: PlaylistEntity,
        val context: PlaylistActionContext
    ) : PlaylistActionOverlay

    data class Edit(
        val playlist: PlaylistEntity
    ) : PlaylistActionOverlay

    data class MediaPicker(
        val playlist: PlaylistEntity
    ) : PlaylistActionOverlay

    data class DeleteConfirmation(
        val playlist: PlaylistEntity
    ) : PlaylistActionOverlay
}

//Events emitted by the playlist overlay host.
//The screen receives these events and delegates actual operations to its ViewModel.
sealed interface PlaylistActionEvent {
    data class PlayNow(
        val playlistId: Int,
        val startItemId: Int? = null //TODO: Not needed since PlayNow button in this menu always starts from the beginning?
    ) : PlaylistActionEvent

    data class AddToQueue(
        val playlistId: Int
    ) : PlaylistActionEvent

    data class PlaylistUpdated(
        val playlist: PlaylistEntity
    ) : PlaylistActionEvent

    data class ReorderItems(
        val playlist: PlaylistEntity
    ) : PlaylistActionEvent

    data class MediaAddedToPlaylist(
        val playlistId: Int,
        val mediaIds: List<Int>
    ) : PlaylistActionEvent

    data class DeletePlaylist(
        val playlist: PlaylistEntity
    ) : PlaylistActionEvent
}

//State holder for the playlist-action UI feature.
//Manages presentation state only. No knowledge of ViewModels, repositories, navigation, or business operations.
@Stable
class PlaylistActionUiState {
    var overlay by mutableStateOf<PlaylistActionOverlay>(PlaylistActionOverlay.None)
        private set

    fun showOptions(playlist: PlaylistEntity, context: PlaylistActionContext) {
        overlay = PlaylistActionOverlay.Options(playlist, context)
    }

    fun showEdit(playlist: PlaylistEntity) {
        overlay = PlaylistActionOverlay.Edit(playlist)
    }

    fun showMediaPicker(playlist: PlaylistEntity) {
        overlay = PlaylistActionOverlay.MediaPicker(playlist)
    }

    fun showDeleteConfirmation(playlist: PlaylistEntity) {
        overlay = PlaylistActionOverlay.DeleteConfirmation(playlist)
    }

    fun dismiss() {
        overlay = PlaylistActionOverlay.None
    }
}

//Creates and remembers a PlaylistActionUiState for a screen
@Composable
fun rememberPlaylistActionUiState(): PlaylistActionUiState {
    return remember { PlaylistActionUiState() }
}
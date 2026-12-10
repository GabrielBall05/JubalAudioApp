package com.devball.jubalaudio.ui.actions

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.devball.jubalaudio.data.local.entity.MediaEntity
import com.devball.jubalaudio.data.local.entity.PlaylistEntity
import com.devball.jubalaudio.ui.components.dialogs.ConfirmationDialog
import com.devball.jubalaudio.ui.components.dialogs.MediaPicker
import com.devball.jubalaudio.ui.components.dialogs.PlaylistFormDialog
import com.devball.jubalaudio.ui.components.menus.PlaylistOption
import com.devball.jubalaudio.ui.components.menus.PlaylistOptionsSheet
import com.devball.jubalaudio.ui.components.menus.PlaylistSheetAction

//Displays the active playlist action overlay. Host renders UI and emits events.
//Calling screen is responsible for handling those events through its ViewModel.
@Composable
fun PlaylistActionOverlayHost(
    state: PlaylistActionUiState,
    loadMediaNotInPlaylist: suspend (PlaylistEntity) -> List<MediaEntity>,
    onAction: (PlaylistActionEvent) -> Unit
) {
    val overlay = state.overlay

    var mediaNotInPlaylist by remember { mutableStateOf<List<MediaEntity>>(emptyList()) }
    var isFetchingMedia by remember { mutableStateOf(false) }

    //Fetch media not in playlist when media picker is shown
    LaunchedEffect(overlay) {
        if (overlay is PlaylistActionOverlay.MediaPicker) {
            isFetchingMedia = true
            try { mediaNotInPlaylist = loadMediaNotInPlaylist(overlay.playlist) }
            finally { isFetchingMedia = false }
        } else {
            mediaNotInPlaylist = emptyList()
        }
    }

    when (overlay) {
        is PlaylistActionOverlay.None -> Unit

        is PlaylistActionOverlay.Options -> {
            PlaylistOptionsBottomSheet(
                overlay = overlay,
                state = state,
                onAction = onAction
            )
        }

        is PlaylistActionOverlay.Edit -> {
            PlaylistFormDialog(
                playlistToEdit = overlay.playlist,
                onDismiss = { state.dismiss() },
                onConfirm = { updatedPlaylist ->
                    state.dismiss()
                    onAction(PlaylistActionEvent.PlaylistUpdated(updatedPlaylist))
                }
            )
        }

        is PlaylistActionOverlay.MediaPicker -> {
            if (!isFetchingMedia) {
                MediaPicker(
                    media = mediaNotInPlaylist.filter { !it.isStaleUri },
                    onDismiss = { state.dismiss() },
                    onConfirm = { mediaIds ->
                        state.dismiss()
                        onAction(
                            PlaylistActionEvent.MediaAddedToPlaylist(
                                overlay.playlist.playlistId,
                                mediaIds
                            )
                        )
                    }
                )
            }
        }

        is PlaylistActionOverlay.DeleteConfirmation -> {
            ConfirmationDialog(
                title = "Are you sure you want to delete playlist: \"${overlay.playlist.name}\"?",
                text = "This action cannot be undone",
                onDismiss = { state.dismiss() },
                onConfirm = {
                    state.dismiss()
                    onAction(PlaylistActionEvent.DeletePlaylist(overlay.playlist))
                }
            )
        }
    }
}

//Options sheet is separated internally so its sheet state is only remembered while the options sheet is composed
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistOptionsBottomSheet(
    overlay: PlaylistActionOverlay.Options,
    state: PlaylistActionUiState,
    onAction: (PlaylistActionEvent) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    ModalBottomSheet(
        onDismissRequest = { state.dismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        PlaylistOptionsSheet(
            title = overlay.playlist.name,
            onDismiss = { state.dismiss() },
            actions = overlay.context.availablePlaylistOptions().map { option ->
                PlaylistSheetAction(
                    option = option,
                    onClick = {
                        val playlist = overlay.playlist

                        when (option) {
                            PlaylistOption.EDIT -> {
                                state.showEdit(playlist)
                            }

                            PlaylistOption.PLAY_NOW -> {
                                onAction(PlaylistActionEvent.PlayNow(playlist.playlistId))
                            }

                            PlaylistOption.ADD_TO_QUEUE -> {
                                onAction(PlaylistActionEvent.AddToQueue(playlist.playlistId))
                            }

                            PlaylistOption.REORDER -> { /* Handled locally */ }

                            PlaylistOption.ADD_MEDIA -> {
                                state.showMediaPicker(playlist)
                            }

                            PlaylistOption.DELETE -> {
                                state.showDeleteConfirmation(playlist)
                            }
                        }
                    }
                )
            }
        )
    }
}


//Centralized definition of which options are available in each context
private fun PlaylistActionContext.availablePlaylistOptions(): List<PlaylistOption> {
    return when (this) {
        is PlaylistActionContext.Playlists -> listOf(
            PlaylistOption.EDIT,
            PlaylistOption.PLAY_NOW,
            PlaylistOption.ADD_TO_QUEUE,
            PlaylistOption.ADD_MEDIA,
            PlaylistOption.DELETE
        )

        is PlaylistActionContext.PlaylistDetails -> listOf(
            PlaylistOption.EDIT,
            PlaylistOption.PLAY_NOW,
            PlaylistOption.ADD_TO_QUEUE,
            PlaylistOption.REORDER,
            PlaylistOption.ADD_MEDIA,
            PlaylistOption.DELETE
        )
    }
}
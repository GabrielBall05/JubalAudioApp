package com.devball.jubalaudio.ui.actions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.devball.jubalaudio.data.local.entity.PlaylistEntity
import com.devball.jubalaudio.ui.components.dialogs.PlaylistFormDialog
import com.devball.jubalaudio.ui.components.dialogs.PlaylistPicker

@Composable
fun PlaylistAssignmentOverlayHost(
    state: PlaylistAssignmentUiState,
    playlists: List<PlaylistEntity>,
    onRefreshPlaylists: (List<Int>) -> Unit,
    onAddMediaToPlaylists: (List<Int>, List<Int>) -> Unit,
    onCreatePlaylist: (PlaylistEntity, List<Int>) -> Unit
) {
    //Refresh available playlists when a new assignment workflow opens
    LaunchedEffect(state.refreshRequestId) {
        if (state.overlay == PlaylistAssignmentOverlay.Picker) {
            onRefreshPlaylists(state.mediaIds)
        }
    }

    when (state.overlay) {
        is PlaylistAssignmentOverlay.None -> Unit

        is PlaylistAssignmentOverlay.Picker -> {
            PlaylistPicker(
                playlists = playlists,
                selectedPlaylistIds = state.selectedPlaylistIds,
                onTogglePlaylist = { playlistId ->
                    state.togglePlaylistSelection(playlistId)
                },
                onCreateClick = { state.showCreatePlaylist() },
                onDismiss = { state.dismiss() },
                onConfirm = { selectedIds ->
                    onAddMediaToPlaylists(state.mediaIds, selectedIds)
                    state.dismiss()
                }
            )
        }

        is PlaylistAssignmentOverlay.CreatePlaylist -> {
            PlaylistFormDialog(
                onDismiss = { state.returnToPicker() }, //TODO: Undecided behavior: state.dismiss() instead?
                onConfirm = { newPlaylist ->
                    onCreatePlaylist(newPlaylist, state.mediaIds)
                    state.returnToPicker()
                }
            )
        }
    }
}
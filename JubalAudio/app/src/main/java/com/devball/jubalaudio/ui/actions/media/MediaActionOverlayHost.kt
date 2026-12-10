package com.devball.jubalaudio.ui.actions.media

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import com.devball.jubalaudio.data.local.entity.MediaEntity
import com.devball.jubalaudio.data.local.entity.PlaylistEntity
import com.devball.jubalaudio.ui.components.dialogs.ConfirmationDialog
import com.devball.jubalaudio.ui.components.dialogs.EditMediaBulkDialog
import com.devball.jubalaudio.ui.components.dialogs.EditMediaDialog
import com.devball.jubalaudio.ui.components.menus.MediaOption
import com.devball.jubalaudio.ui.components.menus.MediaOptionsSheet
import com.devball.jubalaudio.ui.components.menus.MediaSheetAction

//Displays the active media action overlay
//Host renders UI and emits events.
//Calling screen is responsible for handling those events through its ViewModel.
@Composable
fun MediaActionOverlayHost(
    state: MediaActionUiState,
    onAction: (MediaActionEvent) -> Unit
) {
    when (val overlay = state.overlay) {
        is MediaActionOverlay.None -> Unit

        is MediaActionOverlay.Options -> {
            MediaOptionsBottomSheet(
                overlay = overlay,
                state = state,
                onAction = onAction
            )
        }

        is MediaActionOverlay.Edit -> {
            EditMediaDialog(
                media = overlay.media,
                onDismiss = { state.dismiss() },
                onConfirm = { updatedMedia ->
                    state.dismiss()
                    onAction(MediaActionEvent.MediaUpdated(updatedMedia))
                }
            )
        }

        is MediaActionOverlay.BulkEdit -> {
            EditMediaBulkDialog(
                itemCount = overlay.mediaIds.size,
                commonCreator = overlay.commonCreator,
                commonArtwork = overlay.commonArtwork,
                onDismiss = { state.dismiss() },
                onConfirmCreator = { creator ->
                    onAction(
                        MediaActionEvent.CreatorBulkUpdated(
                            creator = creator,
                            mediaIds = overlay.mediaIds
                        )
                    )
                },
                onConfirmArtwork = { artworkUri ->
                    onAction(
                        MediaActionEvent.ArtworkBulkUpdated(
                            artworkUri = artworkUri,
                            mediaIds = overlay.mediaIds
                        )
                    )
                }
            )
        }

        is MediaActionOverlay.DeleteConfirmation -> {
            val media = overlay.media

            ConfirmationDialog(
                title = "Are you sure you want to delete ${media.descriptionForConfirmation()} from your library?",
                text = "This action cannot be undone",
                onDismiss = { state.dismiss() },
                onConfirm = {
                    state.dismiss()
                    onAction(MediaActionEvent.DeleteMedia(mediaIds = media.map { it.mediaId }))
                }
            )
        }

        is MediaActionOverlay.RemoveFromPlaylistConfirmation -> {
            val media = overlay.media
            val playlist = overlay.playlist

            ConfirmationDialog(
                title = "Are you sure you want to remove ${media.descriptionForConfirmation()} from \"${playlist.name}\"?",
                text = "You can always re-add ${if (media.size > 1) "them" else "it"}.",
                confirmText = "Remove",
                onDismiss = { state.dismiss() },
                onConfirm = {
                    state.dismiss()
                    onAction(
                        MediaActionEvent.RemoveMediaFromPlaylist(
                            mediaIds = media.map { it.mediaId },
                            playlistId = playlist.playlistId
                        )
                    )
                }
            )
        }
    }
}

//Options sheet is separated internally so its sheet state is only remembered while the options sheet is composed
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MediaOptionsBottomSheet(
    overlay: MediaActionOverlay.Options,
    state: MediaActionUiState,
    onAction: (MediaActionEvent) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    val availableOptions = overlay.context.availableMediaOptions()

    ModalBottomSheet(
        onDismissRequest = { state.dismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        MediaOptionsSheet(
            title = overlay.media.title,
            onDismiss = { state.dismiss() },
            actions = availableOptions.map { option ->
                MediaSheetAction(
                    option = option,
                    onClick = {
                        val media = overlay.media

                        when (option) {
                            MediaOption.EDIT -> {
                                state.showEdit(media)
                            }

                            MediaOption.PLAY_NOW -> {
                                onAction(MediaActionEvent.PlayNow(media))
                            }

                            MediaOption.ADD_TO_QUEUE -> {
                                onAction(MediaActionEvent.AddToQueue(listOf(media)))
                            }

                            MediaOption.ADD_TO_PLAYLIST -> {
                                onAction(MediaActionEvent.AddToPlaylists(listOf(media.mediaId)))
                            }

                            MediaOption.DELETE -> {
                                state.showDeleteConfirmation(listOf(media))
                            }

                            MediaOption.REMOVE_FROM_PLAYLIST -> {
                                overlay.context.playlistForRemoval()?.let { playlist ->
                                    state.showRemoveFromPlaylistConfirmation(
                                        mediaItems = listOf(media),
                                        playlist = playlist
                                    )
                                }
                            }
                        }
                    }
                )
            }
        )
    }
}

//Centralized definition of which options are available in each context
private fun MediaActionContext.availableMediaOptions(): List<MediaOption> {
    return when (this) {
        is MediaActionContext.Library -> listOf(
            MediaOption.EDIT,
            MediaOption.PLAY_NOW,
            MediaOption.ADD_TO_QUEUE,
            MediaOption.ADD_TO_PLAYLIST,
            MediaOption.DELETE
        )

        is MediaActionContext.PlaylistDetails -> listOf(
            MediaOption.EDIT,
            MediaOption.PLAY_NOW,
            MediaOption.ADD_TO_QUEUE,
            MediaOption.ADD_TO_PLAYLIST,
            MediaOption.REMOVE_FROM_PLAYLIST
        )

        is MediaActionContext.Player -> buildList {
            add(MediaOption.EDIT)
            add(MediaOption.ADD_TO_QUEUE)
            add(MediaOption.ADD_TO_PLAYLIST)
            if (isMediaInCurrentPlaylist) add(MediaOption.REMOVE_FROM_PLAYLIST)
        }
    }
}

//Returns the playlist relevant to a Remove From Playlist action if the current context has one
private fun MediaActionContext.playlistForRemoval(): PlaylistEntity? {
    return when (this) {
        is MediaActionContext.Library -> null
        is MediaActionContext.PlaylistDetails -> playlist
        is MediaActionContext.Player -> currentPlaylist
    }
}

//Formats 1 or multiple media items for grammatically correct text
private fun List<MediaEntity>.descriptionForConfirmation(): String {
    return when (size) {
        1 -> "\"${first().title}\""
        else -> "these $size items"
    }
}
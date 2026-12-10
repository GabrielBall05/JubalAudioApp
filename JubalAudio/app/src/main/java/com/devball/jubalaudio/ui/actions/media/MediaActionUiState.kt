package com.devball.jubalaudio.ui.actions.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.devball.jubalaudio.data.local.entity.MediaEntity
import com.devball.jubalaudio.data.local.entity.PlaylistEntity

//Identifies the screen/context from which a media action originated
//This determines which options are available and provides
//any additional context required by those actions.
sealed interface MediaActionContext {
    object Library : MediaActionContext
    data class PlaylistDetails(val playlist: PlaylistEntity) : MediaActionContext
    data class Player(
        val currentPlaylist: PlaylistEntity?,
        val isMediaInCurrentPlaylist: Boolean
    ) : MediaActionContext
}

//Represents the currently displayed media-related overlay.
//Only one overlay can be active at a time.
sealed interface MediaActionOverlay {
    object None : MediaActionOverlay

    data class Options(
        val media: MediaEntity,
        val context: MediaActionContext
    ) : MediaActionOverlay

    data class Edit(
        val media: MediaEntity
    ) : MediaActionOverlay

    data class BulkEdit(
        val mediaIds: List<Int>,
        val commonCreator: String,
        val commonArtwork: String?
    ) : MediaActionOverlay

    data class DeleteConfirmation(
        val media: List<MediaEntity>
    ) : MediaActionOverlay

    data class RemoveFromPlaylistConfirmation(
        val media: List<MediaEntity>,
        val playlist: PlaylistEntity
    ) : MediaActionOverlay
}

//Events emitted by the media overlay host.
//The screen receives these events and delegates actual operations to its ViewModel.
sealed interface MediaActionEvent {
    data class PlayNow(
        val media: MediaEntity
    ) : MediaActionEvent

    data class AddToQueue(
        val media: List<MediaEntity>
    ) : MediaActionEvent

    data class AddToPlaylists(
        val mediaIds: List<Int>
    ) : MediaActionEvent

    data class MediaUpdated(
        val media: MediaEntity
    ) : MediaActionEvent

    data class CreatorBulkUpdated(
        val creator: String,
        val mediaIds: List<Int>
    ) : MediaActionEvent

    data class ArtworkBulkUpdated(
        val artworkUri: String?,
        val mediaIds: List<Int>
    ) : MediaActionEvent

    data class DeleteMedia(
        val mediaIds: List<Int>
    ) : MediaActionEvent

    data class RemoveMediaFromPlaylist(
        val mediaIds: List<Int>,
        val playlistId: Int
    ) : MediaActionEvent
}

//State holder for the media-action UI feature.
//Manages presentation state only. No knowledge of ViewModels, repositories, navigation, or business operations.
@Stable
class MediaActionUiState {

    var overlay by mutableStateOf<MediaActionOverlay>(MediaActionOverlay.None)
        private set

    fun showOptions(
        media: MediaEntity,
        context: MediaActionContext
    ) {
        overlay = MediaActionOverlay.Options(
            media = media,
            context = context
        )
    }

    fun showEdit(media: MediaEntity) {
        overlay = MediaActionOverlay.Edit(media)
    }

    //Opens either the single-item edit dialog or the bulk edit dialog depending on the number of selected media items.
    fun showEditSelection(
        mediaItems: List<MediaEntity>,
        commonCreator: String = "",
        commonArtwork: String? = null
    ) {
        val items = mediaItems.distinctBy { it.mediaId }

        when (items.size) {
            0 -> dismiss()
            1 -> showEdit(items.first())
            else -> {
                overlay = MediaActionOverlay.BulkEdit(
                    mediaIds = items.map { it.mediaId },
                    commonCreator = commonCreator,
                    commonArtwork = commonArtwork
                )
            }
        }
    }

    fun showDeleteConfirmation(mediaItems: List<MediaEntity>) {
        val items = mediaItems.distinctBy { it.mediaId }

        overlay = if (items.isEmpty()) {
            MediaActionOverlay.None
        } else {
            MediaActionOverlay.DeleteConfirmation(items)
        }
    }

    fun showRemoveFromPlaylistConfirmation(
        mediaItems: List<MediaEntity>,
        playlist: PlaylistEntity
    ) {
        val items = mediaItems.distinctBy { it.mediaId }

        overlay = if (items.isEmpty()) {
            MediaActionOverlay.None
        } else {
            MediaActionOverlay.RemoveFromPlaylistConfirmation(
                media = items,
                playlist = playlist
            )
        }
    }

    fun dismiss() {
        overlay = MediaActionOverlay.None
    }
}

//Creates and remembers a MediaActionUiState for a screen
@Composable
fun rememberMediaActionUiState(): MediaActionUiState {
    return remember { MediaActionUiState() }
}
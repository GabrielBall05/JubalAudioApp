package com.devball.jubalaudio.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import com.devball.jubalaudio.data.local.entity.PlaylistEntity
import com.devball.jubalaudio.ui.components.dialogs.ConfirmationDialog
import com.devball.jubalaudio.ui.components.listitems.QueueItem
import com.devball.jubalaudio.ui.components.listitems.QueueItemImageSize
import com.devball.jubalaudio.ui.components.listitems.QueueItemPadding
import com.devball.jubalaudio.ui.utilui.SwipeDismissable
import com.devball.jubalaudio.ui.utilui.SwipeDismissableBackground
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun QueueScreen(
    infinitePlaybackSetting: Boolean,
    activePlaylist: PlaylistEntity?,
    currentlyPlaying: MediaItem?,
    manualQueue: List<MediaItem>,
    upNext: List<MediaItem>,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
    onClearQueue: () -> Unit,
    onMoveManualQueueItem: (Int, Int) -> Unit,
    onMoveUpNextItem: (Int, Int) -> Unit,
    onManualQueueSkipToIndex: (Int) -> Unit,
    onUpNextSkipToIndex: (Int) -> Unit,
    onRemoveItemAtIndex: (Int, Boolean) -> Unit,
    onQueueItemLongClick: (Int) -> Unit
) {
    BackHandler(onBack = onDismiss)

    var showClearQueueConfirmation by rememberSaveable { mutableStateOf(false) }

    var scrollToTopTrigger by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    //Scroll to top of list/screen on skipTo operations
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.scrollToItem(0)
        }
    }

    //Dynamic offset calculations
    val nowPlayingSectionCount = if (currentlyPlaying != null) 1 else 0
    val manualQueueSectionCount = if (manualQueue.isNotEmpty()) manualQueue.size + 1 else 0

    //Reorderable list states
    val reorderableManualQueueListState = rememberReorderableLazyListState(listState) { from, to ->
        val offset = nowPlayingSectionCount + 1
        onMoveManualQueueItem(from.index - offset, to.index - offset)
    }
    val reorderableUpNextListState = rememberReorderableLazyListState(listState) { from, to ->
        val offset = nowPlayingSectionCount + manualQueueSectionCount + 1
        onMoveUpNextItem(from.index - offset, to.index - offset)
    }

    //Screen UI
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState
    ) {
        //Currently Playing
        currentlyPlaying?.let { current ->
            item {
                //Section Header
                Text(
                    text = "Now Playing",
                    modifier = Modifier.padding(all = 12.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                //Row Item Content
                QueueItem(
                    item = current,
                    isPlaying = true
                )
            }
        }

        //Queue
        if (manualQueue.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    //Section Header
                    Text(
                        text = "Queue",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    //Clear Queue Option
                    OutlinedButton(onClick = { showClearQueueConfirmation = true }) {
                        Text("Clear Queue")
                    }
                }
            }
            itemsIndexed(
                items = manualQueue,
                key = { _, item -> item.mediaId }
            ) { index, item ->
                ReorderableItem(
                    state = reorderableManualQueueListState,
                    key = item.mediaId,
                    modifier = Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = {
                            (item.mediaMetadata.extras?.getString("ORIGINAL_MEDIA_ID")?.toIntOrNull()
                                ?: item.mediaId.toIntOrNull())?.let { onQueueItemLongClick(it) }
                        }
                    )
                ) { isDragging ->
                    //TODO: Implement dragging indicator (elevation perhaps)
                    SwipeDismissable(
                        modifier = Modifier.animateItem(),
                        onDismiss = { onRemoveItemAtIndex(index, true) },
                        background = { SwipeDismissableBackground(
                            imageVector = Icons.Default.DeleteOutline,
                            modifier = Modifier.padding(QueueItemPadding),
                            iconSize = QueueItemImageSize
                        ) }
                    ) {
                        QueueItem(
                            item = item,
                            dragHandleModifier = Modifier.draggableHandle(),
                            onClick = {
                                onManualQueueSkipToIndex(index)
                                scrollToTopTrigger++
                            }
                        )
                    }
                }
            }
        }

        //Up Next
        if (upNext.isNotEmpty()) {
            item {
                //Section Header
                Text(
                    text = "Up Next",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            itemsIndexed(
                items = upNext,
                key = { _, item -> item.mediaId }
            ) { index, item ->
                ReorderableItem(
                    state = reorderableUpNextListState,
                    key = item.mediaId,
                    modifier = Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = {
                            (item.mediaMetadata.extras?.getString("ORIGINAL_MEDIA_ID")?.toIntOrNull()
                                ?: item.mediaId.toIntOrNull())?.let { onQueueItemLongClick(it) }
                        }
                    )
                ) { isDragging ->
                    //TODO: Implement dragging indicator (elevation perhaps)
                    SwipeDismissable(
                        modifier = Modifier.animateItem(),
                        onDismiss = { onRemoveItemAtIndex(index, false) },
                        background = { SwipeDismissableBackground(
                            imageVector = Icons.Default.DeleteOutline,
                            modifier = Modifier.padding(QueueItemPadding),
                            iconSize = QueueItemImageSize
                        ) }
                    ) {
                        QueueItem(
                            item = item,
                            dragHandleModifier = Modifier.draggableHandle(),
                            onClick = {
                                onUpNextSkipToIndex(index)
                                scrollToTopTrigger++
                            }
                        )
                    }
                }
            }
        }

        //Infinite Playback message
        item {
            Text(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 32.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                text = buildAnnotatedString {
                    if (infinitePlaybackSetting && activePlaylist != null) {
                        append("${activePlaylist.name} will repeat when this message is reached. Full playlist will be fetched.")
                    }
                    else if (!infinitePlaybackSetting && activePlaylist != null) {
                        append("Infinite Playback is turned off. ${activePlaylist.name} will not be repeated.")
                    }
                    else {
                        append("End of timeline.")
                        if (infinitePlaybackSetting) {
                            append(" No currently active playlist to repeat.")
                        }
                    }
                },
                textAlign = TextAlign.Center
            )
        }
    }


    //Show confirmation dialog if user hits Clear Queue button
    if (showClearQueueConfirmation) {
        ConfirmationDialog(
            title = "Clear Queue?",
            text = "Are you sure you want to clear the queue?",
            confirmText = "Clear",
            onDismiss = { showClearQueueConfirmation = false },
            onConfirm = {
                onClearQueue()
                showClearQueueConfirmation = false
            }
        )
    }
}
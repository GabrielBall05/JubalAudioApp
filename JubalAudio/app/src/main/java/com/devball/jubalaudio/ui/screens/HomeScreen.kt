package com.devball.jubalaudio.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToQueue
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devball.jubalaudio.data.local.entity.MediaEntity
import com.devball.jubalaudio.ui.actions.media.MediaActionContext
import com.devball.jubalaudio.ui.actions.media.MediaActionEvent
import com.devball.jubalaudio.ui.actions.media.MediaActionOverlayHost
import com.devball.jubalaudio.ui.actions.media.rememberMediaActionUiState
import com.devball.jubalaudio.ui.components.bars.BulkActionsBar
import com.devball.jubalaudio.ui.components.layout.EmptyMessage
import com.devball.jubalaudio.ui.components.bars.ExpandableTopBar
import com.devball.jubalaudio.ui.components.dialogs.ConfirmationDialog
import com.devball.jubalaudio.ui.components.dialogs.EditMediaBulkDialog
import com.devball.jubalaudio.ui.components.dialogs.EditMediaDialog
import com.devball.jubalaudio.ui.components.dialogs.LoadingDialog
import com.devball.jubalaudio.ui.components.dialogs.PlaylistFormDialog
import com.devball.jubalaudio.ui.components.dialogs.PlaylistPicker
import com.devball.jubalaudio.ui.components.dialogs.SortOrderDialog
import com.devball.jubalaudio.ui.components.listitems.MediaListItemSelectable
import com.devball.jubalaudio.ui.components.listitems.StaleUriListItem
import com.devball.jubalaudio.ui.components.menus.MediaOption
import com.devball.jubalaudio.ui.components.menus.MediaOptionsSheet
import com.devball.jubalaudio.ui.components.menus.MediaSheetAction
import com.devball.jubalaudio.viewmodels.HomeViewModel
import com.devball.jubalaudio.utilgen.MediaSortOrder
import com.devball.jubalaudio.viewmodels.events.ObserveUiEvents
import com.devball.jubalaudio.ui.utilui.PullToRefresh
import com.devball.jubalaudio.ui.modifiers.indicatorBorder
import com.devball.jubalaudio.utilgen.getCommonArtwork
import com.devball.jubalaudio.utilgen.getCommonArtworkForIds
import com.devball.jubalaudio.utilgen.getCommonCreator
import com.devball.jubalaudio.utilgen.getCommonCreatorForIds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(), //Let Hilt inject the ViewModel
    onPlayMediaClick: (MediaEntity) -> Unit,
    onAddToQueueClick: (List<MediaEntity>) -> Unit
) {
    //Ui Event Observer
    ObserveUiEvents(eventFlow = viewModel.uiEvent)

    //Collect states from ViewModel
    val hasMedia by viewModel.hasMedia.collectAsStateWithLifecycle()
    val mediaList by viewModel.filteredMedia.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedMediaIds.collectAsStateWithLifecycle()
    val isAnySelected by viewModel.isAnySelected.collectAsStateWithLifecycle()
    val availablePlaylists by viewModel.availablePlaylists.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val allStaleMedia by viewModel.allStaleMedia.collectAsStateWithLifecycle()

    //Media action UI state
    val mediaActionState = rememberMediaActionUiState()

    //Other screen-specific dialog/workflow states
    var idsToAddToPlaylists by rememberSaveable { mutableStateOf<List<Int>>(emptyList()) }
    var showSortDialog by rememberSaveable { mutableStateOf(false) }
    var creatingPlaylist by rememberSaveable { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val mediaMap = remember(mediaList) { mediaList.associateBy { it.mediaId } }

    //States for handling stale items
    val staleListForDisplay by remember { derivedStateOf { mediaList.filter { it.isStaleUri } } }
    var mediaIdToRelink by rememberSaveable { mutableStateOf<Int?>(null) }
    var showOnlyStale by rememberSaveable { mutableStateOf(false) }


    //Bulk File Picker launcher
    val filePickerLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.importMedia(uris)
    }

    //Single File Picker Launcher
    val relinkLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { newUri -> mediaIdToRelink?.let { id ->
            viewModel.relinkMedia(id, newUri)
        } }
        mediaIdToRelink = null
    }

    //Jump to top of list when list size changes, sort order is changed, or stale list only toggled
    LaunchedEffect(mediaList.size, sortOrder, showOnlyStale) {
        if (mediaList.isNotEmpty()) listState.scrollToItem(0)
    }

    //Refresh available playlists when the selection for playlist addition is set
    LaunchedEffect(idsToAddToPlaylists, availablePlaylists.size) {
        if (idsToAddToPlaylists.isNotEmpty()) viewModel.refreshAvailablePlaylists(idsToAddToPlaylists)
    }

    //Reset stale filter if all stale items are resolved
    LaunchedEffect(allStaleMedia.isEmpty()) {
        if (allStaleMedia.isEmpty() && showOnlyStale) showOnlyStale = false
    }


    //Screen UI
    Column(modifier = Modifier.fillMaxSize()) {
        //Search/Title + Other Buttons
        ExpandableTopBar(
            title = "Library",
            titlePadding = PaddingValues(start = 12.dp),
            searchQuery = searchQuery,
            onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
            placeholderText = "Search all media..."
        ) {
            //Show Stale Media Button
            if (allStaleMedia.isNotEmpty()) {
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    modifier = Modifier
                        .indicatorBorder(enabled = showOnlyStale, color = MaterialTheme.colorScheme.error)
                        .clip(CircleShape),
                    onClick = { showOnlyStale = !showOnlyStale }
                ) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        tint = MaterialTheme.colorScheme.error,
                        contentDescription = "Show Invalid Media"
                    )
                }
            }

            //Sort
            IconButton(onClick = { showSortDialog = true }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Default.Sort,
                    contentDescription = "Sort List"
                )
            }

            //Upload Media Button
            IconButton(onClick = { filePickerLauncher.launch(arrayOf("audio/*")) }) {
                Icon(
                    imageVector = Icons.Default.Add,
                    tint = MaterialTheme.colorScheme.primary,
                    contentDescription = "Upload Media"
                )
            }
        }

        if (!showOnlyStale) {
            //Bulk Actions
            BulkActionsBar(
                isAnySelected = isAnySelected,
                isAllSelected = mediaList.isNotEmpty() && mediaList.size == selectedIds.size,
                onToggleAllClick = { viewModel.toggleSelectAll() },
                onClearSelectionClick = { viewModel.clearSelection() }
            ) {
                //Edit Selection
                IconButton(onClick = {
                    val selectedMedia = mediaList.filter { it.mediaId in selectedIds }
                    mediaActionState.showEditSelection(
                        mediaItems = selectedMedia,
                        commonCreator = mediaList.getCommonCreator(),
                        commonArtwork = mediaList.getCommonArtwork()
                    )
                }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Selection")
                }
                //Add Selection to Playlist
                IconButton(onClick = { idsToAddToPlaylists = selectedIds.toList() }) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "Add Selection To Playlist")
                }
                //Add Selection to Queue
                IconButton(onClick = { onAddToQueueClick(selectedIds.mapNotNull { id -> mediaMap[id] }) }) {
                    Icon(Icons.Default.AddToQueue, contentDescription = "Add Selection to Queue")
                }
                //Delete Selection
                IconButton(onClick = { mediaActionState.showDeleteConfirmation(mediaList.filter { it.mediaId in selectedIds }) }) {
                    Icon(Icons.Default.DeleteForever, tint = MaterialTheme.colorScheme.error, contentDescription = "Delete Selection")
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(start = 16.dp, end = 8.dp),
                horizontalArrangement = Arrangement.Absolute.Left,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    text = "The following have invalid file paths.\nFix using relink buttons or delete."
                )
                TextButton(
                    onClick = { mediaActionState.showDeleteConfirmation(allStaleMedia) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete ALL")
                }
            }
        }

        //Media List
        PullToRefresh(onRefresh = { viewModel.scanUris() }) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 6.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                if (!hasMedia) {
                    item {
                        EmptyMessage(text = "You have no items uploaded. Add some using the \"+\" button at the top-right of your screen.")
                    }
                } else {
                    val activeList = if (showOnlyStale) staleListForDisplay else mediaList

                    if (activeList.isEmpty()) {
                        item {
                            EmptyMessage(text = if (showOnlyStale) "No invalid media match your search." else "No matches found.")
                        }
                    } else {
                        items(
                            items = activeList,
                            key = { it.mediaId }
                        ) { media ->
                            //Show selectable list item under normal circumstances
                            if (!media.isStaleUri) {
                                MediaListItemSelectable(
                                    media = media,
                                    isSelected = selectedIds.contains(media.mediaId),
                                    onSelect = { viewModel.toggleSelection(media.mediaId) },
                                    constrainSelectToCheckbox = false,
                                    onMoreClick = { mediaActionState.showOptions(media, context = MediaActionContext.Library) }
                                )
                            } else { //Show error list item when uri is stale
                                StaleUriListItem(
                                    media = media,
                                    onRelinkClick = {
                                        mediaIdToRelink = media.mediaId
                                        relinkLauncher.launch(arrayOf("audio/*"))
                                    },
                                    onDeleteClick = { mediaActionState.showDeleteConfirmation(listOf(media)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    //Show SortOrderDialog if user clicks Sort button
    if (showSortDialog) {
        SortOrderDialog(
            title = "Sort Media By",
            options = MediaSortOrder.entries.toTypedArray(),
            currentSelection = sortOrder,
            onDismiss = { showSortDialog = false },
            onOptionSelected = { option ->
                showSortDialog = false
                viewModel.onSortOrderChange(option)
            }
        )
    }

    //Media action overlay host for handling media-related dialogs
    MediaActionOverlayHost(
        state = mediaActionState,
        onAction = { event ->
            when (event) {
                is MediaActionEvent.PlayNow -> { onPlayMediaClick(event.media) }
                is MediaActionEvent.AddToQueue -> { onAddToQueueClick(event.media) }
                is MediaActionEvent.AddToPlaylists -> { idsToAddToPlaylists = event.mediaIds }
                is MediaActionEvent.MediaUpdated -> { viewModel.updateMediaItem(event.media) }
                is MediaActionEvent.CreatorBulkUpdated -> { viewModel.updateCreatorBulk(event.creator, event.mediaIds) }
                is MediaActionEvent.ArtworkBulkUpdated ->  { viewModel.updateArtworkBulk(event.artworkUri, event.mediaIds) }
                is MediaActionEvent.DeleteMedia -> {
                    viewModel.deleteMediaByIds(event.mediaIds)
                    viewModel.clearSelection()
                }
                is MediaActionEvent.RemoveMediaFromPlaylist -> { /* Not applicable in this screen */ }
            }
        }
    )

    //Show PlaylistPicker if user clicks Add to Playlist (bulk or single)
    if (idsToAddToPlaylists.isNotEmpty()) {
        PlaylistPicker(
            playlists = availablePlaylists,
            onCreateClick = { creatingPlaylist = true },
            onDismiss = { idsToAddToPlaylists = emptyList() },
            onConfirm = { playlistIds ->
                viewModel.addMediaToPlaylists(idsToAddToPlaylists, playlistIds)
                idsToAddToPlaylists = emptyList()
            }
        )
    }

    //Show PlaylistFormDialog if user clicked the Create Playlist shortcut in PlaylistPicker
    if (creatingPlaylist) {
        PlaylistFormDialog(
            onDismiss = { creatingPlaylist = false },
            onConfirm = { playlist ->
                viewModel.createPlaylist(playlist, idsToAddToPlaylists)
                creatingPlaylist = false
            }
        )
    }

    //Show loading screen for potentially long operations
    if (isLoading) {
        LoadingDialog()
    }
}

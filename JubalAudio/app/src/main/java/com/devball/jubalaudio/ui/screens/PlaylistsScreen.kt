package com.devball.jubalaudio.ui.screens

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.devball.jubalaudio.data.local.entity.MediaEntity
import com.devball.jubalaudio.ui.Screen
import com.devball.jubalaudio.ui.actions.PlaylistActionContext
import com.devball.jubalaudio.ui.actions.PlaylistActionEvent
import com.devball.jubalaudio.ui.actions.PlaylistActionOverlay
import com.devball.jubalaudio.ui.actions.PlaylistActionOverlayHost
import com.devball.jubalaudio.ui.actions.rememberPlaylistActionUiState
import com.devball.jubalaudio.ui.components.layout.EmptyMessage
import com.devball.jubalaudio.ui.components.bars.ExpandableTopBar
import com.devball.jubalaudio.ui.components.dialogs.LoadingDialog
import com.devball.jubalaudio.ui.components.dialogs.PlaylistFormDialog
import com.devball.jubalaudio.ui.components.dialogs.SortOrderDialog
import com.devball.jubalaudio.ui.components.listitems.PlaylistListItemStandard
import com.devball.jubalaudio.viewmodels.PlaylistsViewModel
import com.devball.jubalaudio.viewmodels.events.ObserveUiEvents
import com.devball.jubalaudio.utilgen.PlaylistsSortOrder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    navController: NavController,
    viewModel: PlaylistsViewModel = hiltViewModel(), //Let Hilt inject the ViewModel
    onPlayPlaylistClick: (Int) -> Unit,
    onAddPlaylistToQueueClick: (Int) -> Unit
) {
    //Ui Event Observer
    ObserveUiEvents(eventFlow = viewModel.uiEvent)

    //Collect states from ViewModel
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val playlistList by viewModel.filteredPlaylists.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    //Immutable states
    val playlistActionState = rememberPlaylistActionUiState()
    val listState = rememberLazyListState()

    //Other screen-specific dialog/workflow states
    var creatingPlaylist by rememberSaveable { mutableStateOf(false) }
    var showSortDialog by rememberSaveable { mutableStateOf(false) }

    //Jump to top of list when list size changes or sort order is changed
    LaunchedEffect(playlistList.size, sortOrder) {
        if (playlistList.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }


    //Search/Sort + Create Playlist
    Column(modifier = Modifier.fillMaxSize()) {
        ExpandableTopBar(
            title = "All Playlists",
            titlePadding = PaddingValues(start = 12.dp),
            searchQuery = searchQuery,
            onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
            placeholderText = "Search playlists..."
        ) {
            //Sort
            IconButton(onClick = { showSortDialog = true }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Default.Sort,
                    contentDescription = "Sort List"
                )
            }

            //Create Playlist Button
            IconButton(onClick = { creatingPlaylist = true }) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create Playlist"
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 8.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )

        //Playlist List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(top = 6.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            if (playlistList.isNotEmpty()) {
                items(
                    items = playlistList,
                    key = { it.playlist.playlistId }
                ) { playlistWithCount ->
                    PlaylistListItemStandard(
                        playlist = playlistWithCount.playlist,
                        countText = "${playlistWithCount.itemCount} items",
                        modifier = Modifier.combinedClickable(
                            onClick = { navController.navigate(Screen.PlaylistDetails.createRoute(playlistWithCount.playlist.playlistId)) },
                            onLongClick = {
                                playlistActionState.showOptions(
                                    playlist = playlistWithCount.playlist,
                                    context = PlaylistActionContext.Playlists(playlistWithCount.playlist)
                                )
                            }
                        ),
                        onMoreClick = {
                            playlistActionState.showOptions(
                                playlist = playlistWithCount.playlist,
                                context = PlaylistActionContext.Playlists(playlistWithCount.playlist)
                            )
                        }
                    )
                }
            } else {
                item {
                    EmptyMessage(text = "You have no playlists made. Create one using the \"+\" button at the top-right of your screen.")
                }
            }
        }
    }

    //Show PlaylistFormDialog if user clicks FAB
    if (creatingPlaylist) {
        PlaylistFormDialog(
            onDismiss = { creatingPlaylist = false },
            onConfirm = { playlist ->
                viewModel.createPlaylist(playlist)
                creatingPlaylist = false
            }
        )
    }

    //Show SortOrderDialog if user clicks Sort button
    if (showSortDialog) {
        SortOrderDialog(
            title = "Sort Playlists By",
            options = PlaylistsSortOrder.entries.toTypedArray(),
            currentSelection = sortOrder,
            onDismiss = { showSortDialog = false },
            onOptionSelected = { option ->
                showSortDialog = false
                viewModel.onSortOrderChange(option)
            }
        )
    }

    //Shared playlist action overlay host
    PlaylistActionOverlayHost(
        state = playlistActionState,
        loadMediaNotInPlaylist = { viewModel.getMediaNotInPlaylist(it.playlistId) },
        onAction = { event ->
            when (event) {
                is PlaylistActionEvent.PlayNow -> { onPlayPlaylistClick(event.playlistId) }
                is PlaylistActionEvent.AddToQueue -> { onAddPlaylistToQueueClick(event.playlistId) }
                is PlaylistActionEvent.PlaylistUpdated -> { viewModel.editPlaylist(event.playlist) }
                is PlaylistActionEvent.ReorderItems -> { /* Not applicable in this screen */ }
                is PlaylistActionEvent.MediaAddedToPlaylist -> { viewModel.addMediaToPlaylists(event.mediaIds, listOf(event.playlistId)) }
                is PlaylistActionEvent.DeletePlaylist -> { viewModel.deletePlaylist(event.playlist) }
            }
        }
    )

    //Show loading screen for potentially long operations
    if (isLoading) {
        LoadingDialog()
    }
}

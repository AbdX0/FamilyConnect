package com.usd.familyconnect.features.files

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.usd.familyconnect.data.model.FamilyMember
import com.usd.familyconnect.data.model.MediaItem
import com.usd.familyconnect.data.model.MediaType
import com.usd.familyconnect.ui.components.FloatingBackButton
import com.usd.familyconnect.ui.theme.AppColors
import com.usd.familyconnect.ui.theme.AppDimensions
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FilesScreen(
    user: FamilyMember,
    viewModel: FilesViewModel,
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedItems by viewModel.selectedItems.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val selectedTabIndex by viewModel.selectedTabIndex.collectAsState()
    
    val tabs = listOf("Photos", "Videos", "Documents")
    val pagerState = rememberPagerState(pageCount = { tabs.size })

    // Sync Pager -> Tabs (on swipe)
    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedTab(pagerState.currentPage)
    }

    // Sync Tabs -> Pager (on tap)
    LaunchedEffect(selectedTabIndex) {
        if (pagerState.currentPage != selectedTabIndex) {
            pagerState.animateScrollToPage(selectedTabIndex)
        }
    }
    
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete selected files?") },
            text = { Text("This will permanently remove the selected media from chats and storage.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSelectedItems()
                        showDeleteConfirmation = false
                    }
                ) {
                    Text("Delete", color = AppColors.Error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(Color.White)) {
                TopAppBar(
                    title = { Text("Files", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppDimensions.PaddingMedium, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        FilterChip(
                            selected = selectedTabIndex == index,
                            onClick = {
                                viewModel.updateSelectedTab(index)
                            },
                            label = { Text(title) },
                            shape = RoundedCornerShape(24.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.Primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (isSelectionMode) {
                    ExtendedFloatingActionButton(
                        onClick = { 
                            if (selectedItems.isNotEmpty()) {
                                showDeleteConfirmation = true
                            } else {
                                viewModel.toggleSelectionMode()
                            }
                        },
                        containerColor = AppColors.Error,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        text = { 
                            val count = selectedItems.size
                            Text(if (count == 0) "Exit" else "Delete ($count)") 
                        },
                        shape = CircleShape
                    )
            } else {
                FloatingActionButton(
                    onClick = { viewModel.toggleSelectionMode() },
                    containerColor = AppColors.Error,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Selection Mode")
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(padding)
        ) {
            when (val state = uiState) {
                is FilesUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is FilesUiState.Empty -> {
                    Text(
                        text = "No photos or videos shared yet",
                        modifier = Modifier.align(Alignment.Center),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Gray
                    )
                }
                is FilesUiState.Error -> {
                    Text(
                        text = state.message,
                        modifier = Modifier.align(Alignment.Center),
                        color = AppColors.Error
                    )
                }
                is FilesUiState.Success -> {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIndex ->
                        val items = when(pageIndex) {
                            0 -> state.photos
                            1 -> state.videos
                            else -> state.documents
                        }
                        
                        if (items.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No ${tabs[pageIndex].lowercase()} shared yet", color = Color.Gray)
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(1),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(AppDimensions.PaddingMedium),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = items,
                                    key = { it.id }
                                ) { item ->
                                    FileCard(
                                        item = item,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = selectedItems.contains(item.id),
                                        onToggleSelection = { viewModel.toggleSelection(item.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FloatingBackButton(
                onClick = onBackClick,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(AppDimensions.PaddingLarge)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileCard(
    item: MediaItem,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { if (isSelectionMode) onToggleSelection() },
                onLongClick = onToggleSelection
            ),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AppColors.Background),
                contentAlignment = Alignment.Center
            ) {
                if (item.mediaType == MediaType.IMAGE) {
                    AsyncImage(
                        model = item.downloadUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (item.mediaType == MediaType.VIDEO) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = AppColors.Primary)
                } else {
                    Text("DOC", fontWeight = FontWeight.Bold, color = AppColors.Primary)
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Metadata
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (item.mediaType == MediaType.IMAGE) "Photo" else if (item.mediaType == MediaType.VIDEO) "Video" else "Document",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.Primary
                )
                Text(
                    text = "Shared by ${item.uploaderName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(item.uploadedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                if (item.fileSize > 0) {
                    Text(
                        text = "${item.fileSize / 1024} KB",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }

            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelection() },
                    colors = CheckboxDefaults.colors(checkedColor = AppColors.Primary)
                )
            }
        }
    }
}

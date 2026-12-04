package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WorkspaceFolder
import com.example.i18n.AppStrings
import com.example.model.AiMode
import com.example.model.WorkbookSummary
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ChartAmber
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelLightGreen
import com.example.ui.theme.ExcelMintBorder
import com.example.ui.theme.ExcelMintTint
import com.example.ui.theme.FormulaBlue
import com.example.ui.theme.GridLineGray
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class FilesFilter { ALL, RECENT, FAVORITES }

@Composable
fun HomeDashboardScreen(
    strings: AppStrings,
    workbooks: List<WorkbookSummary>,
    folders: List<WorkspaceFolder>,
    activeWorkbookId: String,
    isOnline: Boolean,
    initialFilter: FilesFilter = FilesFilter.ALL,
    onCreateNewWorkbook: (String) -> Unit,
    onOpenWorkbook: (String) -> Unit,
    onDeleteWorkbook: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onAssignFolder: (String, String?) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenAiMode: (AiMode) -> Unit,
    onOpenAnalytics: () -> Unit,
    onImportFile: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterTab by remember(initialFilter) { mutableStateOf(initialFilter) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var showNewBookDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var assignBookId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(workbooks, searchQuery, filterTab, selectedFolderId) {
        workbooks.filter { wb ->
            val matchSearch = searchQuery.isBlank() ||
                wb.name.contains(searchQuery, ignoreCase = true) ||
                wb.sector.contains(searchQuery, ignoreCase = true)
            val matchFolder = selectedFolderId == null || wb.folderId == selectedFolderId
            val matchTab = when (filterTab) {
                FilesFilter.ALL -> true
                FilesFilter.RECENT -> true
                FilesFilter.FAVORITES -> wb.isFavorite
            }
            matchSearch && matchFolder && matchTab
        }.let { list ->
            if (filterTab == FilesFilter.RECENT) list.take(8) else list
        }
    }

    val favorites = remember(workbooks) { workbooks.filter { it.isFavorite } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Quick-Action Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ExcelGreen),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(listOf(ExcelDarkGreen, ExcelGreen, ExcelLightGreen))
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.tagline,
                        color = PureWhite.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "${workbooks.size} Spreadsheets • ${favorites.size} Favorites • 31 Sector Templates",
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroActionChip(Icons.Rounded.Add, strings.newSpreadsheet) { showNewBookDialog = true }
                        HeroActionChip(Icons.Rounded.GridView, strings.navTemplates, onOpenTemplates)
                        HeroActionChip(Icons.Rounded.FileUpload, "Import XLSX/CSV", onImportFile)
                    }
                }
            }
        }

        // AI & Analytics Launchpad
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickLauncherCard(
                    icon = Icons.Rounded.Bolt,
                    title = strings.fastAi,
                    subtitle = if (isOnline) "Instant formulas" else "Requires internet",
                    accent = ExcelGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenAiMode(AiMode.FAST) }
                )
                QuickLauncherCard(
                    icon = Icons.Rounded.Psychology,
                    title = strings.advancedAi,
                    subtitle = if (isOnline) "Deep BI analysis" else "Requires internet",
                    accent = FormulaBlue,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenAiMode(AiMode.ADVANCED) }
                )
                QuickLauncherCard(
                    icon = Icons.Rounded.Analytics,
                    title = strings.navAnalytics,
                    subtitle = "6 charts & pivot",
                    accent = ExcelDarkGreen,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAnalytics
                )
            }
        }

        // Offline / Online clarity pill
        if (!isOnline) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ExcelMintTint,
                    border = BorderStroke(1.dp, ExcelMintBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.offlineNotice,
                        color = ExcelDarkGreen,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Search & Filter Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchFiles) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ExcelGreen) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_files_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = filterTab == FilesFilter.ALL,
                        onClick = { filterTab = FilesFilter.ALL },
                        label = { Text(strings.navFiles) }
                    )
                    FilterChip(
                        selected = filterTab == FilesFilter.RECENT,
                        onClick = { filterTab = FilesFilter.RECENT },
                        label = { Text(strings.recentFiles) }
                    )
                    FilterChip(
                        selected = filterTab == FilesFilter.FAVORITES,
                        onClick = { filterTab = FilesFilter.FAVORITES },
                        label = { Text("${strings.favorites} (${favorites.size})") }
                    )
                }
            }
        }

        // Folders Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.folders, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = InkPrimary)
                TextButton(onClick = { showNewFolderDialog = true }) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = ExcelGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("New Folder", color = ExcelGreen, fontWeight = FontWeight.SemiBold)
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedFolderId == null,
                        onClick = { selectedFolderId = null },
                        label = { Text("All Folders") }
                    )
                }
                items(folders, key = { it.id }) { folder ->
                    FilterChip(
                        selected = selectedFolderId == folder.id,
                        onClick = {
                            selectedFolderId = if (selectedFolderId == folder.id) null else folder.id
                        },
                        leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, tint = ExcelGreen, modifier = Modifier.size(16.dp)) },
                        trailingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete folder ${folder.name}",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onDeleteFolder(folder.id) }
                            )
                        },
                        label = { Text(folder.name) }
                    )
                }
            }
        }

        // Workbook File List
        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.dp, GridLineGray),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(34.dp))
                        Text("No spreadsheets match this filter.", color = InkSecondary, fontSize = 14.sp)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { wb ->
                val isCurrent = wb.id == activeWorkbookId
                val folderName = folders.firstOrNull { it.id == wb.folderId }?.name
                WorkbookListCard(
                    wb = wb,
                    folderName = folderName,
                    isCurrent = isCurrent,
                    onOpen = { onOpenWorkbook(wb.id) },
                    onToggleFavorite = { onToggleFavorite(wb.id) },
                    onAssignFolder = { assignBookId = wb.id },
                    onDelete = { onDeleteWorkbook(wb.id) }
                )
            }
        }
    }

    if (showNewBookDialog) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewBookDialog = false },
            title = { Text(strings.newSpreadsheet) },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Workbook name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateNewWorkbook(title.ifBlank { "Untitled Workbook" })
                        showNewBookDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewBookDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showNewFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New Folder") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateFolder(name)
                        showNewFolderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (assignBookId != null) {
        val targetId = assignBookId!!
        AlertDialog(
            onDismissRequest = { assignBookId = null },
            title = { Text("Move to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        onAssignFolder(targetId, null)
                        assignBookId = null
                    }) { Text("No Folder (Root)") }
                    folders.forEach { f ->
                        TextButton(onClick = {
                            onAssignFolder(targetId, f.id)
                            assignBookId = null
                        }) { Text(f.name) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { assignBookId = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun HeroActionChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = PureWhite,
        modifier = Modifier
            .heightIn(min = 42.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = ExcelDarkGreen, modifier = Modifier.size(18.dp))
            Text(label, color = ExcelDarkGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun QuickLauncherCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, GridLineGray),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(title, color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
            Text(subtitle, color = InkSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WorkbookListCard(
    wb: WorkbookSummary,
    folderName: String?,
    isCurrent: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAssignFolder: () -> Unit,
    onDelete: () -> Unit
) {
    val formattedDate = remember(wb.updatedAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(wb.updatedAt))
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) ExcelGreen else GridLineGray),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = wb.name,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${wb.sector} • ${wb.sheetCount} sheet(s) • $formattedDate" +
                            (folderName?.let { " • 📁 $it" } ?: ""),
                        color = InkSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (wb.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (wb.isFavorite) ChartAmber else InkSecondary
                        )
                    }
                    IconButton(onClick = onAssignFolder, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Folder, contentDescription = "Assign folder", tint = ExcelGreen)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete workbook", tint = ErrorRed)
                    }
                }
            }
        }
    }
}

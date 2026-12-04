package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.LocalizationProvider
import com.example.ui.components.GridmindLogo
import com.example.ui.theme.AppBackground
import com.example.ui.theme.ChartAmber
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelLightGreen
import com.example.ui.theme.ExcelMintTint
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.GridmindViewModel

enum class AppDestination {
    HOME, EDITOR, TEMPLATES, AI, ANALYTICS, PROFILE
}

@Composable
fun AppShell(
    viewModel: GridmindViewModel
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(state.preferences.language) {
        LocalizationProvider.stringsFor(state.preferences.language)
    }

    var currentDest by remember { mutableStateOf(AppDestination.HOME) }
    var renameWorkbookOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    if (currentDest != AppDestination.HOME) {
        BackHandler { currentDest = AppDestination.HOME }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importSpreadsheet(context, uri)
            currentDest = AppDestination.EDITOR
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportCsv(context, uri)
    }

    val exportXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        if (uri != null) viewModel.exportXlsx(context, uri)
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.exportPdf(context, uri)
    }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusOrError()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = AppBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Surface(
                color = ExcelDarkGreen,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = currentDest == AppDestination.EDITOR) {
                                renameWorkbookOpen = true
                            }
                    ) {
                        GridmindLogo(size = 32.dp)
                        Column {
                            Text(
                                text = if (currentDest == AppDestination.EDITOR) state.workbook.name else "GRIDMIND",
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (currentDest == AppDestination.EDITOR) {
                                    "${state.workbook.sector} • ${state.workbook.activeSheet.name}"
                                } else {
                                    strings.tagline
                                },
                                color = PureWhite.copy(alpha = 0.80f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentDest == AppDestination.EDITOR) {
                            IconButton(onClick = { viewModel.toggleFavoriteWorkbook(state.workbook.id) }) {
                                Icon(
                                    imageVector = if (state.workbook.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Favorite workbook",
                                    tint = if (state.workbook.isFavorite) ChartAmber else PureWhite
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PureWhite.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (state.isOnline) ExcelLightGreen else ChartAmber)
                                )
                                Text(
                                    text = if (state.isOnline) "Online" else "Offline",
                                    color = PureWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = PureWhite) {
                val items = listOf(
                    Triple(AppDestination.HOME, strings.navHome, Icons.Rounded.Home),
                    Triple(AppDestination.EDITOR, "Sheet", Icons.Rounded.GridOn),
                    Triple(AppDestination.TEMPLATES, strings.navTemplates, Icons.Rounded.GridView),
                    Triple(AppDestination.AI, "AI", Icons.Rounded.AutoAwesome),
                    Triple(AppDestination.ANALYTICS, "Charts", Icons.Rounded.Analytics),
                    Triple(AppDestination.PROFILE, strings.navProfile, Icons.Rounded.Settings)
                )
                items.forEach { (dest, label, icon) ->
                    NavigationBarItem(
                        selected = currentDest == dest,
                        onClick = { currentDest = dest },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ExcelDarkGreen,
                            selectedTextColor = ExcelDarkGreen,
                            indicatorColor = ExcelMintTint,
                            unselectedIconColor = InkSecondary,
                            unselectedTextColor = InkSecondary
                        ),
                        modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentDest) {
                AppDestination.HOME -> HomeDashboardScreen(
                    strings = strings,
                    workbooks = state.workbooks,
                    folders = state.folders,
                    activeWorkbookId = state.workbook.id,
                    isOnline = state.isOnline,
                    onCreateNewWorkbook = { name ->
                        viewModel.createNewWorkbook(name)
                        currentDest = AppDestination.EDITOR
                    },
                    onOpenWorkbook = { id ->
                        viewModel.openWorkbook(id)
                        currentDest = AppDestination.EDITOR
                    },
                    onDeleteWorkbook = viewModel::deleteWorkbook,
                    onToggleFavorite = viewModel::toggleFavoriteWorkbook,
                    onCreateFolder = { name -> viewModel.createFolder(name) },
                    onDeleteFolder = viewModel::deleteFolder,
                    onAssignFolder = viewModel::assignWorkbookToFolder,
                    onOpenTemplates = { currentDest = AppDestination.TEMPLATES },
                    onOpenAiMode = { mode ->
                        viewModel.setAiMode(mode)
                        currentDest = AppDestination.AI
                    },
                    onOpenAnalytics = {
                        viewModel.refreshLocalChart()
                        currentDest = AppDestination.ANALYTICS
                    },
                    onImportFile = {
                        importLauncher.launch(
                            arrayOf(
                                "text/*",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel",
                                "*/*"
                            )
                        )
                    }
                )

                AppDestination.EDITOR -> SpreadsheetEditorScreen(
                    state = state,
                    viewModel = viewModel,
                    onImportFile = {
                        importLauncher.launch(
                            arrayOf(
                                "text/*",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel",
                                "*/*"
                            )
                        )
                    },
                    onExportCsv = { exportCsvLauncher.launch("${state.workbook.name}.csv") },
                    onExportXlsx = { exportXlsxLauncher.launch("${state.workbook.name}.xlsx") },
                    onExportPdf = { exportPdfLauncher.launch("${state.workbook.name}.pdf") },
                    onPrint = { viewModel.printWorkbook(context) }
                )

                AppDestination.TEMPLATES -> TemplatesScreen(
                    onLaunchTemplate = { tpl ->
                        viewModel.createFromSectorTemplate(tpl)
                        currentDest = AppDestination.EDITOR
                    }
                )

                AppDestination.AI -> AiStudioScreen(
                    strings = strings,
                    state = state,
                    onSelectMode = viewModel::setAiMode,
                    onSendPrompt = viewModel::sendAiPrompt,
                    onCancelRequest = viewModel::cancelAiRequest,
                    onRetryRequest = viewModel::retryLastAiPrompt,
                    onApplyResponse = { resp ->
                        viewModel.applyAiResponsePatches(resp)
                        currentDest = AppDestination.EDITOR
                    }
                )

                AppDestination.ANALYTICS -> AnalyticsDashboardScreen(
                    state = state,
                    onSelectChartType = viewModel::selectChartType,
                    onRefreshLocalChart = { viewModel.refreshLocalChart() },
                    onAnalyzeWithAi = viewModel::generateAiChartAnalysis,
                    onSelectPivotCols = viewModel::setPivotColumns
                )

                AppDestination.PROFILE -> ProfileSettingsScreen(
                    strings = strings,
                    state = state,
                    onSelectLanguage = viewModel::setLanguage,
                    onSetReducedMotion = viewModel::setReducedMotion,
                    onConfigureWorkspaceLock = viewModel::setWorkspaceLock,
                    onDeleteLocalData = viewModel::deleteLocalWorkspaceData
                )
            }
        }
    }

    if (renameWorkbookOpen) {
        var nameDraft by remember(state.workbook.name) { mutableStateOf(state.workbook.name) }
        AlertDialog(
            onDismissRequest = { renameWorkbookOpen = false },
            title = { Text("Rename Workbook") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    singleLine = true,
                    label = { Text("Workbook title") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameCurrentWorkbook(nameDraft)
                        renameWorkbookOpen = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameWorkbookOpen = false }) { Text("Cancel") }
            }
        )
    }

    if (state.isWorkspaceLocked) {
        var pinAttempt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {},
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = ExcelGreen, modifier = Modifier.size(32.dp)) },
            title = { Text("GRIDMIND Workspace Locked") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your workspace PIN to unlock your spreadsheets.")
                    OutlinedTextField(
                        value = pinAttempt,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinAttempt = it },
                        label = { Text("PIN") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.unlockWorkspace(pinAttempt) },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Unlock") }
            }
        )
    }
}

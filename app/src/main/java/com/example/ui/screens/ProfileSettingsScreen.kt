package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.GridmindLogo
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelMintBorder
import com.example.ui.theme.ExcelMintTint
import com.example.ui.theme.GridLineGray
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.GridmindUiState

@Composable
fun ProfileSettingsScreen(
    strings: AppStrings,
    state: GridmindUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onConfigureWorkspaceLock: (Boolean, String?) -> Unit,
    onDeleteLocalData: () -> Unit
) {
    var showPinDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Personal Workspace Header Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = BorderStroke(1.dp, GridLineGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GridmindLogo(size = 52.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GRIDMIND Personal Workspace",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = InkPrimary
                        )
                        Text(
                            text = "Private on-device spreadsheets • No sign-in required",
                            fontSize = 12.sp,
                            color = InkSecondary
                        )
                    }
                }
            }
        }

        // Language, Accessibility & Workspace Security
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = BorderStroke(1.dp, GridLineGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.settingsTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = InkPrimary)

                    Text(strings.languageLabel, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = lang == state.preferences.language
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) ExcelGreen else ElevatedSurface,
                                modifier = Modifier.clickable { onSelectLanguage(lang) }
                            ) {
                                Text(
                                    lang.nativeName,
                                    color = if (selected) PureWhite else InkPrimary,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(strings.reducedMotionLabel, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Simplifies splash and transitions for accessibility.", fontSize = 11.sp, color = InkSecondary)
                        }
                        Switch(
                            checked = state.preferences.reducedMotion,
                            onCheckedChange = onSetReducedMotion,
                            colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = ExcelGreen)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(strings.biometricLockLabel, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Require 4-digit PIN when opening GRIDMIND.", fontSize = 11.sp, color = InkSecondary)
                        }
                        Switch(
                            checked = state.preferences.workspaceLockEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) showPinDialog = true else onConfigureWorkspaceLock(false, "")
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = ExcelGreen)
                        )
                    }
                }
            }
        }

        // Offline vs Online Capabilities & Data Controls
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ExcelMintTint),
                border = BorderStroke(1.dp, ExcelMintBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Offline vs Online Capabilities", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ExcelDarkGreen)
                    Text("• Offline (No Internet): Spreadsheet editing, all 43 Excel formulas, 31 templates, CSV/XLSX/PDF import & export, local charts, pivot tables, local Room DB.", fontSize = 12.sp, color = InkPrimary)
                    Text("• Online Only: Fast AI and Advanced Deep Analysis.", fontSize = 12.sp, color = InkPrimary)
                    Text("• Legacy .xls note: Supports Excel 2003 XML & TSV/CSV .xls files; legacy binary BIFF8 .xls files show a prompt to save as .xlsx.", fontSize = 11.sp, color = InkSecondary)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onDeleteLocalData,
                border = BorderStroke(1.dp, ErrorRed),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Reset Local Workspace Data", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = ExcelGreen) },
            title = { Text("Set Workspace PIN") },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    label = { Text("4-6 digit numeric PIN") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pin.length >= 4) {
                            onConfigureWorkspaceLock(true, pin)
                            showPinDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Enable Lock") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel") }
            }
        )
    }
}

package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SheetData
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

@Composable
fun SheetTabsBar(
    sheets: List<SheetData>,
    activeIndex: Int,
    onSelectSheet: (Int) -> Unit,
    onAddSheet: () -> Unit,
    onRenameSheet: (Int, String) -> Unit,
    onDeleteSheet: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var renameIndex by remember { mutableIntStateOf(-1) }
    var renameDraft by remember { mutableStateOf("") }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(CardSurface)
            .border(1.dp, GridLineGray)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            sheets.forEachIndexed { index, sheet ->
                val isSelected = index == activeIndex
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) ExcelMintTint else ElevatedSurface)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) ExcelGreen else GridLineGray,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectSheet(index) }
                        .padding(start = 12.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = sheet.name,
                        color = if (isSelected) ExcelDarkGreen else InkPrimary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename sheet ${sheet.name}",
                            tint = ExcelGreen,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable {
                                    renameIndex = index
                                    renameDraft = sheet.name
                                }
                        )
                        if (sheets.size > 1) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Delete sheet ${sheet.name}",
                                tint = ErrorRed,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onDeleteSheet(index) }
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ExcelMintTint)
                .border(1.dp, ExcelMintBorder, RoundedCornerShape(10.dp))
                .clickable { onAddSheet() }
                .testTag("add_sheet_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add new worksheet",
                tint = ExcelDarkGreen
            )
        }
    }

    if (renameIndex in sheets.indices) {
        AlertDialog(
            onDismissRequest = { renameIndex = -1 },
            title = { Text("Rename Worksheet") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Sheet name") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameSheet(renameIndex, renameDraft)
                        renameIndex = -1
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameIndex = -1 }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }
}

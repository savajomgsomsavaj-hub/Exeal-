package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.WrapText
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BorderAll
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CellAlignment
import com.example.model.NumberFormatType
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelMintBorder
import com.example.ui.theme.ExcelMintTint
import com.example.ui.theme.GridLineGray
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.PureWhite

@Composable
fun ExcelRibbonToolbar(
    canUndo: Boolean,
    canRedo: Boolean,
    hasClipboard: Boolean,
    isBold: Boolean,
    isItalic: Boolean,
    isUnderline: Boolean,
    isWrapped: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onPaste: () -> Unit,
    onAutofill: () -> Unit,
    onMerge: () -> Unit,
    onToggleFreezeRow: () -> Unit,
    onToggleFreezeCol: () -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onToggleBorder: () -> Unit,
    onToggleWrap: () -> Unit,
    onCycleBgColor: () -> Unit,
    onSetAlignment: (CellAlignment) -> Unit,
    onSetNumberFormat: (NumberFormatType) -> Unit,
    onAddRow: () -> Unit,
    onDeleteRow: () -> Unit,
    onAddCol: () -> Unit,
    onDeleteCol: () -> Unit,
    onHideRow: () -> Unit,
    onUnhideAll: () -> Unit,
    onOpenResizeDialog: () -> Unit,
    onSortAsc: () -> Unit,
    onSortDesc: () -> Unit,
    onOpenFilterDialog: () -> Unit,
    onOpenFindReplaceDialog: () -> Unit,
    onOpenConditionalDialog: () -> Unit,
    onOpenValidationDialog: () -> Unit,
    onOpenNamedRangeDialog: () -> Unit,
    onImportFile: () -> Unit,
    onExportCsv: () -> Unit,
    onExportXlsx: () -> Unit,
    onExportPdf: () -> Unit,
    onPrint: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Home", "Format", "Data", "File & Print")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardSurface)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val active = idx == selectedTab
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) ExcelGreen else ElevatedSurface,
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clickable { selectedTab = idx }
                ) {
                    Text(
                        text = label,
                        color = if (active) PureWhite else InkPrimary,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (selectedTab) {
                0 -> {
                    RibbonBtn(Icons.AutoMirrored.Rounded.Undo, "Undo", enabled = canUndo, onClick = onUndo)
                    RibbonBtn(Icons.AutoMirrored.Rounded.Redo, "Redo", enabled = canRedo, onClick = onRedo)
                    RibbonBtn(Icons.Rounded.ContentCopy, "Copy", onClick = onCopy)
                    RibbonBtn(Icons.Rounded.ContentCut, "Cut", onClick = onCut)
                    RibbonBtn(Icons.Rounded.ContentPaste, "Paste", enabled = hasClipboard, onClick = onPaste)
                    RibbonBtn(Icons.Rounded.AutoFixHigh, "Autofill", onClick = onAutofill)
                    RibbonBtn(Icons.AutoMirrored.Rounded.MergeType, "Merge", onClick = onMerge)
                    RibbonBtn(Icons.Rounded.AcUnit, "Freeze Row", onClick = onToggleFreezeRow)
                    RibbonBtn(Icons.Rounded.AcUnit, "Freeze Col", onClick = onToggleFreezeCol)
                }
                1 -> {
                    RibbonBtn(Icons.Rounded.FormatBold, "Bold", active = isBold, onClick = onToggleBold)
                    RibbonBtn(Icons.Rounded.FormatItalic, "Italic", active = isItalic, onClick = onToggleItalic)
                    RibbonBtn(Icons.Rounded.FormatUnderlined, "Underline", active = isUnderline, onClick = onToggleUnderline)
                    RibbonBtn(Icons.Rounded.FormatColorFill, "Highlight", onClick = onCycleBgColor)
                    RibbonBtn(Icons.Rounded.BorderAll, "Border", onClick = onToggleBorder)
                    RibbonBtn(Icons.AutoMirrored.Rounded.WrapText, "Wrap", active = isWrapped, onClick = onToggleWrap)
                    RibbonBtn(Icons.AutoMirrored.Rounded.FormatAlignLeft, "Left", onClick = { onSetAlignment(CellAlignment.LEFT) })
                    RibbonBtn(Icons.Rounded.FormatAlignCenter, "Center", onClick = { onSetAlignment(CellAlignment.CENTER) })
                    RibbonBtn(Icons.AutoMirrored.Rounded.FormatAlignRight, "Right", onClick = { onSetAlignment(CellAlignment.RIGHT) })
                    RibbonBtn(Icons.Rounded.AttachMoney, "$ Currency", onClick = { onSetNumberFormat(NumberFormatType.CURRENCY) })
                    RibbonBtn(Icons.Rounded.Percent, "% Percent", onClick = { onSetNumberFormat(NumberFormatType.PERCENT) })
                    RibbonBtn(Icons.Rounded.CalendarToday, "Date", onClick = { onSetNumberFormat(NumberFormatType.DATE) })
                }
                2 -> {
                    RibbonBtn(Icons.Rounded.AddBox, "+Row", onClick = onAddRow)
                    RibbonBtn(Icons.Rounded.DeleteOutline, "-Row", onClick = onDeleteRow)
                    RibbonBtn(Icons.Rounded.AddBox, "+Col", onClick = onAddCol)
                    RibbonBtn(Icons.Rounded.DeleteOutline, "-Col", onClick = onDeleteCol)
                    RibbonBtn(Icons.Rounded.SortByAlpha, "Sort A-Z", onClick = onSortAsc)
                    RibbonBtn(Icons.Rounded.SortByAlpha, "Sort Z-A", onClick = onSortDesc)
                    RibbonBtn(Icons.Rounded.FilterAlt, "Filter", onClick = onOpenFilterDialog)
                    RibbonBtn(Icons.Rounded.FindReplace, "Find/Replace", onClick = onOpenFindReplaceDialog)
                    RibbonBtn(Icons.AutoMirrored.Rounded.Rule, "Cond. Rule", onClick = onOpenConditionalDialog)
                    RibbonBtn(Icons.AutoMirrored.Rounded.Rule, "Validation", onClick = onOpenValidationDialog)
                    RibbonBtn(Icons.Rounded.AddBox, "Named Range", onClick = onOpenNamedRangeDialog)
                    RibbonBtn(Icons.Rounded.VisibilityOff, "Hide Row", onClick = onHideRow)
                    RibbonBtn(Icons.Rounded.VisibilityOff, "Unhide All", onClick = onUnhideAll)
                    RibbonBtn(Icons.Rounded.FormatAlignCenter, "Resize", onClick = onOpenResizeDialog)
                }
                else -> {
                    RibbonBtn(Icons.Rounded.FileUpload, "Import (XLSX/XLS/CSV)", onClick = onImportFile)
                    RibbonBtn(Icons.Rounded.FileDownload, "Export XLSX", onClick = onExportXlsx)
                    RibbonBtn(Icons.Rounded.FileDownload, "Export CSV", onClick = onExportCsv)
                    RibbonBtn(Icons.Rounded.PictureAsPdf, "Export PDF", onClick = onExportPdf)
                    RibbonBtn(Icons.Rounded.Print, "Print", onClick = onPrint)
                }
            }
        }
    }
}

@Composable
private fun RibbonBtn(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) ExcelMintTint else ElevatedSurface,
        border = BorderStroke(1.dp, if (active) ExcelMintBorder else GridLineGray),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    !enabled -> InkMuted
                    active -> ExcelDarkGreen
                    else -> ExcelGreen
                },
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = if (!enabled) InkMuted else if (active) ExcelDarkGreen else InkPrimary,
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

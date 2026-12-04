package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.FormulaEngine
import com.example.engine.SheetOperations
import com.example.model.CellAddress
import com.example.model.ChartType
import com.example.ui.components.ChartCanvasCard
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelMintBorder
import com.example.ui.theme.ExcelMintTint
import com.example.ui.theme.GridLineGray
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.GridmindUiState

@Composable
fun AnalyticsDashboardScreen(
    state: GridmindUiState,
    onSelectChartType: (ChartType) -> Unit,
    onRefreshLocalChart: () -> Unit,
    onAnalyzeWithAi: () -> Unit,
    onSelectPivotCols: (Int, Int) -> Unit
) {
    val activeSheet = state.workbook.activeSheet
    val kpis = remember(activeSheet) { SheetOperations.extractKpis(activeSheet) }
    val pivotRows = remember(activeSheet, state.pivotGroupCol, state.pivotValueCol) {
        SheetOperations.computePivotTable(activeSheet, state.pivotGroupCol, state.pivotValueCol)
    }

    val headerCols = remember(activeSheet) {
        (0 until activeSheet.colCount.coerceAtMost(8)).map { c ->
            c to activeSheet.cellAt(0, c).computedValue.ifBlank { "Col ${CellAddress.colToLetters(c)}" }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // KPI Dashboard Row
        if (kpis.isNotEmpty()) {
            item {
                Text("Live KPI Scorecard (${activeSheet.name})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkPrimary)
                Spacer(Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    kpis.forEach { kpi ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            border = BorderStroke(1.dp, ExcelMintBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(kpi.label, color = InkSecondary, fontSize = 11.sp, maxLines = 1)
                                Text(
                                    kpi.value,
                                    color = ExcelDarkGreen,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Chart Type Selector (all 6 types)
        item {
            Text("Interactive Charts", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkPrimary)
            Spacer(Modifier.size(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChartType.entries.forEach { type ->
                    FilterChip(
                        selected = state.selectedChartType == type,
                        onClick = { onSelectChartType(type) },
                        label = { Text(type.displayName) }
                    )
                }
            }
        }

        // Chart Canvas Card
        item {
            if (state.lastGeneratedChart != null) {
                ChartCanvasCard(spec = state.lastGeneratedChart)
            } else {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.dp, GridLineGray),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Add numeric values to ${activeSheet.name} to generate reactive charts.",
                        color = InkSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }

        // Chart Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRefreshLocalChart,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Sync Local Chart", fontSize = 12.sp)
                }
                Button(
                    onClick = onAnalyzeWithAi,
                    enabled = !state.isChartLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    if (state.isChartLoading) {
                        CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("AI Chart Insights", fontSize = 12.sp)
                    }
                }
            }

            if (!state.lastChartInsights.isNullOrBlank()) {
                Spacer(Modifier.size(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ExcelMintTint,
                    border = BorderStroke(1.dp, ExcelMintBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.lastChartInsights,
                        color = ExcelDarkGreen,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Interactive Pivot Table Builder
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = BorderStroke(1.dp, GridLineGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pivot Table Summary", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = InkPrimary)

                    Text("Group By Column:", fontSize = 12.sp, color = InkSecondary, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        headerCols.forEach { (colIdx, label) ->
                            FilterChip(
                                selected = state.pivotGroupCol == colIdx,
                                onClick = { onSelectPivotCols(colIdx, state.pivotValueCol) },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }

                    Text("Aggregate Value Column:", fontSize = 12.sp, color = InkSecondary, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        headerCols.forEach { (colIdx, label) ->
                            FilterChip(
                                selected = state.pivotValueCol == colIdx,
                                onClick = { onSelectPivotCols(state.pivotGroupCol, colIdx) },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }

                    if (pivotRows.isEmpty()) {
                        Text("Select a text Group column and a numeric Value column.", color = InkSecondary, fontSize = 12.sp)
                    } else {
                        Surface(shape = RoundedCornerShape(10.dp), color = ElevatedSurface) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Group", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1.4f))
                                    Text("Count", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(0.6f))
                                    Text("Sum", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Text("Avg", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                }
                                pivotRows.take(12).forEach { pr ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(pr.groupKey, fontSize = 12.sp, modifier = Modifier.weight(1.4f))
                                        Text("${pr.count}", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, modifier = Modifier.weight(0.6f))
                                        Text(FormulaEngine.formatNumber(pr.sum), fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                        Text(FormulaEngine.formatNumber(pr.average), fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

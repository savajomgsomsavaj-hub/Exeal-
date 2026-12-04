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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.templates.SectorTemplates
import com.example.i18n.AppStrings
import com.example.model.AiAssistantResponse
import com.example.model.AiChatMessage
import com.example.model.AiMode
import com.example.ui.components.ChartCanvasCard
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelMintBorder
import com.example.ui.theme.ExcelMintTint
import com.example.ui.theme.FormulaBlue
import com.example.ui.theme.GridLineGray
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningBg
import com.example.ui.viewmodel.GridmindUiState

@Composable
fun AiStudioScreen(
    strings: AppStrings,
    state: GridmindUiState,
    onSelectMode: (AiMode) -> Unit,
    onSendPrompt: (String) -> Unit,
    onCancelRequest: () -> Unit,
    onRetryRequest: () -> Unit,
    onApplyResponse: (AiAssistantResponse) -> Unit
) {
    var inputPrompt by remember { mutableStateOf("") }

    val quickPrompts = remember(state.workbook.sector) {
        val sectorWf = SectorTemplates.bySector(state.workbook.sector)?.aiWorkflows.orEmpty()
        (sectorWf + listOf(
            "Calculate total and highest item",
            "Generate a formula for selected cells",
            "Deep analyze trends, anomalies, and create a chart",
            "Create a monthly expense report sheet"
        )).distinct().take(5)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Smart AI Router Mode Selector
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            AiMode.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                    selected = state.aiMode == mode,
                    onClick = { onSelectMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = AiMode.entries.size),
                    icon = {
                        when (mode) {
                            AiMode.AUTO -> Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            AiMode.FAST -> Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            AiMode.ADVANCED -> Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                ) {
                    Text(
                        text = when (mode) {
                            AiMode.AUTO -> strings.smartRouter
                            AiMode.FAST -> strings.fastAi
                            AiMode.ADVANCED -> strings.advancedAi
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Mode explanation & online status
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (state.isOnline) ExcelMintTint else WarningBg,
            border = BorderStroke(1.dp, if (state.isOnline) ExcelMintBorder else WarningAmber.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (!state.isOnline) {
                    strings.offlineNotice
                } else when (state.aiMode) {
                    AiMode.AUTO -> "Smart Router: Automatically selects Fast AI for quick formulas/edits or Advanced Deep AI for complex analysis & multi-sheet audits."
                    AiMode.FAST -> "Fast AI (Low-Latency): Quick formulas, instant calculations, summaries, and rapid formatting."
                    AiMode.ADVANCED -> "Advanced Deep Analysis: Financial & statistical modeling, anomaly/trend detection, methodology, assumptions & chart BI."
                },
                color = if (state.isOnline) ExcelDarkGreen else WarningAmber,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        // Quick prompt chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { qp ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, GridLineGray),
                    modifier = Modifier.clickable { onSendPrompt(qp) }
                ) {
                    Text(
                        text = qp,
                        color = InkPrimary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Chat Feed
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.aiMessages.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.dp, GridLineGray),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Ask GRIDMIND AI", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ExcelDarkGreen)
                            Text(
                                "Active Sheet: ${state.workbook.activeSheet.name} • Active Cell: ${state.activeCell.toA1()}",
                                fontSize = 12.sp,
                                color = InkSecondary
                            )
                            Text(
                                "Try a quick prompt above or ask for Excel formulas, financial analysis, anomaly detection, or a new report sheet.",
                                fontSize = 13.sp,
                                color = InkPrimary
                            )
                        }
                    }
                }
            }

            items(state.aiMessages, key = { it.id }) { msg ->
                AiMessageBubble(
                    msg = msg,
                    onApplyResponse = onApplyResponse,
                    onRetry = if (msg.isError && state.lastFailedPrompt != null) onRetryRequest else null
                )
            }

            if (state.isAiLoading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ExcelMintTint,
                        border = BorderStroke(1.dp, ExcelMintBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = ExcelGreen,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "GRIDMIND AI streaming response...",
                                        color = ExcelDarkGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    if (state.aiStreamChars > 0) {
                                        Text(
                                            text = "${state.aiStreamChars} chars received",
                                            color = InkSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = onCancelRequest,
                                border = BorderStroke(1.dp, ErrorRed),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Cancel", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Input Composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputPrompt,
                onValueChange = { inputPrompt = it },
                placeholder = { Text("Ask Fast AI or Advanced Deep Analysis...") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input")
            )
            IconButton(
                onClick = {
                    val prompt = inputPrompt.trim()
                    if (prompt.isNotEmpty()) {
                        inputPrompt = ""
                        onSendPrompt(prompt)
                    }
                },
                enabled = !state.isAiLoading && inputPrompt.isNotBlank(),
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        color = if (inputPrompt.isNotBlank() && !state.isAiLoading) ExcelGreen else GridLineGray,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .testTag("ai_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send AI prompt", tint = PureWhite)
            }
        }
    }
}

@Composable
private fun AiMessageBubble(
    msg: AiChatMessage,
    onApplyResponse: (AiAssistantResponse) -> Unit,
    onRetry: (() -> Unit)?
) {
    if (msg.isUser) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ExcelGreen,
                modifier = Modifier.fillMaxWidth(0.86f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(msg.modeUsed.label, color = PureWhite.copy(alpha = 0.78f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(msg.text, color = PureWhite, fontSize = 14.sp)
                }
            }
        }
        return
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (msg.isError) ErrorBg else CardSurface),
        border = BorderStroke(1.dp, if (msg.isError) ErrorRed.copy(alpha = 0.4f) else GridLineGray),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (msg.isError) ErrorRed else if (msg.modeUsed == AiMode.ADVANCED) FormulaBlue else ExcelMintTint
            ) {
                Text(
                    text = if (msg.isError) "Notice" else msg.modeUsed.label,
                    color = if (msg.isError || msg.modeUsed == AiMode.ADVANCED) PureWhite else ExcelDarkGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Text(
                text = msg.text,
                color = if (msg.isError) ErrorRed else InkPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            val resp = msg.response
            if (resp != null) {
                if (resp.keyFindings.isNotEmpty()) {
                    StructuredSection("Key Findings", resp.keyFindings)
                }
                if (!resp.methodology.isNullOrBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = ElevatedSurface, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Calculation Methodology", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ExcelDarkGreen)
                            Text(resp.methodology, fontSize = 12.sp, color = InkPrimary)
                        }
                    }
                }
                if (resp.trends.isNotEmpty()) {
                    StructuredSection("Trends & Anomalies", resp.trends)
                }
                if (resp.assumptions.isNotEmpty()) {
                    StructuredSection("Assumptions & Data Caveats", resp.assumptions)
                }
                if (resp.recommendations.isNotEmpty()) {
                    StructuredSection("Recommendations", resp.recommendations)
                }
                if (!resp.suggestedFormula.isNullOrBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = ExcelMintTint, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Suggested Formula (${resp.targetCell ?: "Active Cell"}): ${resp.suggestedFormula}",
                            color = ExcelDarkGreen,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                if (resp.chartSpec != null) {
                    ChartCanvasCard(spec = resp.chartSpec)
                }
                if (resp.cellPatches.isNotEmpty() || !resp.suggestedFormula.isNullOrBlank()) {
                    Button(
                        onClick = { onApplyResponse(resp) },
                        colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = if (resp.cellPatches.isNotEmpty()) {
                                "Apply ${resp.cellPatches.size} Cell Update(s) to Sheet"
                            } else {
                                "Apply Formula to Sheet"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (onRetry != null) {
                OutlinedButton(onClick = onRetry) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Retry Request")
                }
            }
        }
    }
}

@Composable
private fun StructuredSection(title: String, bullets: List<String>) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ElevatedSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ExcelDarkGreen)
            bullets.forEach { b ->
                Text("• $b", fontSize = 12.sp, color = InkPrimary)
            }
        }
    }
}

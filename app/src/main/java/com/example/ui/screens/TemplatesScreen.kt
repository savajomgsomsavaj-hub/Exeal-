package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.templates.SectorTemplate
import com.example.data.templates.SectorTemplates
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelMintTint
import com.example.ui.theme.GridLineGray
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite

@Composable
fun TemplatesScreen(
    onLaunchTemplate: (SectorTemplate) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf("All") }

    val groups = remember {
        listOf("All", "Financial", "Business & Commerce", "Education & Health", "Operations & Supply", "Services & Public")
    }

    val filtered = remember(search, selectedGroup) {
        SectorTemplates.allTemplates.filter { tpl ->
            val matchGroup = selectedGroup == "All" || tpl.categoryGroup == selectedGroup
            val matchSearch = search.isBlank() ||
                tpl.sector.contains(search, ignoreCase = true) ||
                tpl.title.contains(search, ignoreCase = true) ||
                tpl.description.contains(search, ignoreCase = true)
            matchGroup && matchSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "31 Industry Sector Templates",
            color = InkPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )
        Text(
            text = "Pre-built with live Excel formulas, conditional formatting, chart presets, and AI workflows.",
            color = InkSecondary,
            fontSize = 12.sp
        )

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search sector (e.g. Banking, Healthcare, Hotel)...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ExcelGreen) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("templates_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            groups.forEach { group ->
                FilterChip(
                    selected = selectedGroup == group,
                    onClick = { selectedGroup = group },
                    label = { Text(group) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { tpl ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.dp, GridLineGray),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ExcelMintTint
                            ) {
                                Text(
                                    text = tpl.sector,
                                    color = ExcelDarkGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.BarChart, contentDescription = null, tint = ExcelGreen, modifier = Modifier.size(16.dp))
                                Text(tpl.defaultChartType.displayName, color = InkSecondary, fontSize = 11.sp)
                            }
                        }

                        Text(tpl.title, color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(tpl.description, color = InkSecondary, fontSize = 12.sp, lineHeight = 17.sp)

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElevatedSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ExcelGreen, modifier = Modifier.size(14.dp))
                                    Text("Suggested AI Workflows:", fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = ExcelDarkGreen)
                                }
                                tpl.aiWorkflows.take(2).forEach { wf ->
                                    Text("• $wf", fontSize = 11.sp, color = InkSecondary)
                                }
                            }
                        }

                        Button(
                            onClick = { onLaunchTemplate(tpl) },
                            colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("use_template_${tpl.id}")
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Create ${tpl.sector} Spreadsheet", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

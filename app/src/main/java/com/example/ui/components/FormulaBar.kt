package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.FormulaCatalog
import com.example.model.CellAddress
import com.example.model.CellRange
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelMintBorder
import com.example.ui.theme.ExcelMintTint
import com.example.ui.theme.FormulaBlue
import com.example.ui.theme.GridLineGray
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PureWhite

@Composable
fun FormulaBar(
    activeCell: CellAddress,
    selectedRange: CellRange?,
    formulaInput: String,
    onFormulaChange: (String) -> Unit,
    onCommit: () -> Unit,
    onOpenAiFormula: () -> Unit,
    modifier: Modifier = Modifier
) {
    val refLabel = if (selectedRange != null && !selectedRange.isSingleCell) {
        selectedRange.toA1()
    } else {
        activeCell.toA1()
    }

    val suggestions = remember(formulaInput) {
        if (formulaInput.startsWith("=")) FormulaCatalog.suggest(formulaInput) else emptyList()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardSurface)
            .border(1.dp, GridLineGray)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ExcelMintTint)
                    .border(1.dp, ExcelMintBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = refLabel,
                    color = ExcelDarkGreen,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            Icon(
                imageVector = Icons.Rounded.Functions,
                contentDescription = "Formula",
                tint = ExcelGreen,
                modifier = Modifier.size(18.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ElevatedSurface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (formulaInput.isEmpty()) {
                    Text(
                        text = "Enter text, number, or =SUM(A1:A5)",
                        color = InkMuted,
                        fontSize = 13.sp
                    )
                }
                BasicTextField(
                    value = formulaInput,
                    onValueChange = onFormulaChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = if (formulaInput.startsWith("=")) FormulaBlue else InkPrimary,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(ExcelGreen),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onCommit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("formula_input_field")
                )
            }

            IconButton(
                onClick = onOpenAiFormula,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("ai_formula_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AI Formula Generator",
                    tint = ExcelGreen
                )
            }

            IconButton(
                onClick = onCommit,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ExcelGreen)
                    .testTag("formula_commit_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Apply cell edit",
                    tint = PureWhite
                )
            }
        }

        if (suggestions.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(suggestions, key = { it.name }) { doc ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ExcelMintTint,
                        border = BorderStroke(1.dp, ExcelMintBorder),
                        modifier = Modifier.clickable {
                            onFormulaChange("=${doc.name}(")
                        }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = doc.name,
                                color = ExcelDarkGreen,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = doc.description,
                                color = InkSecondary,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

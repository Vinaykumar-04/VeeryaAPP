package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VeeryaTheme

data class VeeryaTableColumn(
    val title: String,
    val weight: Float = 1f,
    val alignment: TextAlign = TextAlign.Start
)

data class VeeryaTableCell(
    val text: String,
    val subtext: String? = null,
    val badgeText: String? = null,
    val badgeIsAccent: Boolean = false,
    val isPrimary: Boolean = false,
    val isMonospace: Boolean = false
)

data class VeeryaTableRowData(
    val id: String,
    val cells: List<VeeryaTableCell>,
    val isHighlighted: Boolean = false,
    val onClick: (() -> Unit)? = null
)

/**
 * Reusable Theme-Reactive Data Table for Veerya Charya.
 * Automatically adapts to Light Mode (#FFFFFF card / #E2E2E2 hairline / #111111 ink),
 * OLED Dark Mode (#0D0D0D card / #1F1F1F hairline / #FFFFFF ink), and the active accent color.
 */
@Composable
fun VeeryaDataTable(
    columns: List<VeeryaTableColumn>,
    rows: List<VeeryaTableRowData>,
    modifier: Modifier = Modifier,
    emptyMessage: String = "No entries recorded yet.",
    testTag: String = "veerya_data_table"
) {
    val vc = VeeryaTheme.colors
    val cardBg = if (vc.isDark) Color(0xFF0D0D0D) else Color(0xFFFFFFFF)
    val altRowBg = if (vc.isDark) Color(0xFF131316) else Color(0xFFF7F7FA)
    val hairline = if (vc.isDark) Color(0xFF1F1F24) else Color(0xFFE2E2E6)
    val headerBg = vc.accent.copy(alpha = if (vc.isDark) 0.14f else 0.09f)
    val inkPrimary = if (vc.isDark) Color(0xFFFFFFFF) else Color(0xFF111111)
    val inkMuted = vc.muted

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, hairline, RoundedCornerShape(16.dp))
    ) {
        // Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            columns.forEach { col ->
                Text(
                    text = col.title.uppercase(),
                    color = vc.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    textAlign = col.alignment,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(col.weight)
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = hairline)

        if (rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp, horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emptyMessage,
                    color = inkMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            rows.forEachIndexed { rowIdx, row ->
                val rowBg = when {
                    row.isHighlighted -> vc.accent.copy(alpha = if (vc.isDark) 0.14f else 0.08f)
                    rowIdx % 2 == 1 -> altRowBg
                    else -> cardBg
                }
                val clickModifier = if (row.onClick != null) {
                    Modifier.clickable(onClick = row.onClick)
                } else {
                    Modifier
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(rowBg)
                        .then(clickModifier)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    columns.forEachIndexed { colIdx, col ->
                        val cell = row.cells.getOrNull(colIdx) ?: VeeryaTableCell("—")
                        val colAlign = when (col.alignment) {
                            TextAlign.End -> Alignment.End
                            TextAlign.Center -> Alignment.CenterHorizontally
                            else -> Alignment.Start
                        }

                        Column(
                            modifier = Modifier.weight(col.weight),
                            horizontalAlignment = colAlign,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (cell.badgeText != null) {
                                val badgeBg = if (cell.badgeIsAccent) {
                                    vc.accent.copy(alpha = if (vc.isDark) 0.22f else 0.14f)
                                } else {
                                    if (vc.isDark) Color(0xFF1F1F24) else Color(0xFFECECF1)
                                }
                                val badgeFg = if (cell.badgeIsAccent) vc.accent else inkMuted
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(badgeBg)
                                        .border(
                                            0.75.dp,
                                            if (cell.badgeIsAccent) vc.accent.copy(alpha = 0.45f) else hairline,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = cell.badgeText,
                                        color = badgeFg,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    text = cell.text,
                                    color = if (cell.isPrimary) inkPrimary else inkMuted,
                                    fontSize = if (cell.isPrimary) 12.5.sp else 12.sp,
                                    fontWeight = if (cell.isPrimary) FontWeight.SemiBold else FontWeight.Medium,
                                    fontFamily = if (cell.isMonospace) FontFamily.Monospace else FontFamily.Default,
                                    textAlign = col.alignment,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!cell.subtext.isNullOrBlank()) {
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    text = cell.subtext,
                                    color = inkMuted,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = col.alignment
                                )
                            }
                        }
                    }
                }
                if (rowIdx < rows.lastIndex) {
                    HorizontalDivider(thickness = 0.75.dp, color = hairline)
                }
            }
        }
    }
}

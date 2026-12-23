package com.kgps.result.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ai.AiChartBlock
import com.kgps.result.ai.AiChartType
import com.kgps.result.ai.AiKpiCard
import com.kgps.result.ai.AiSourceBadge
import com.kgps.result.ai.AiTableBlock
import com.kgps.result.ai.AiTone
import com.kgps.result.ai.StructuredAiResponse
import com.kgps.result.bn
import com.kgps.result.fmtEn
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.TealPrimary
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private fun toneColor(tone: AiTone): Color = when (tone) {
    AiTone.TEAL -> TealPrimary
    AiTone.INDIGO -> IndigoOffice
    AiTone.EMERALD -> EmeraldGrade
    AiTone.AMBER -> AmberNotice
    AiTone.ROSE -> RoseDanger
    AiTone.SKY -> SkyInfo
    AiTone.SLATE -> SlateMuted
}

private fun chartAccentColor(key: String, index: Int): Color {
    val palette = listOf(
        TealPrimary,
        IndigoOffice,
        EmeraldGrade,
        AmberNotice,
        RoseDanger,
        SkyInfo
    )
    return when (key.lowercase().trim()) {
        "teal" -> TealPrimary
        "indigo" -> IndigoOffice
        "emerald", "green" -> EmeraldGrade
        "amber", "orange" -> AmberNotice
        "rose", "red" -> RoseDanger
        "sky", "blue" -> SkyInfo
        else -> palette[index % palette.size]
    }
}

private fun formatChartNum(v: Double, unit: String = ""): String {
    val core = if (v % 1.0 == 0.0) bn(v.roundToInt().toString()) else bn(fmtEn(v))
    return if (unit.isNotBlank()) "$core$unit" else core
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStructuredAnswerView(
    structured: StructuredAiResponse,
    onFollowUpClick: (String) -> Unit,
    onCopyText: (StructuredAiResponse) -> Unit,
    onShareText: (StructuredAiResponse) -> Unit,
    onExportCsv: (StructuredAiResponse) -> Unit,
    onExportPdf: (StructuredAiResponse) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = structured.summaryText,
            fontSize = 12.8.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (structured.usedSources.isNotEmpty()) {
            AiSourcesDisclosureBar(
                sources = structured.usedSources,
                includeContactInfo = structured.includeContactInfoUsed
            )
        }

        if (structured.kpis.isNotEmpty()) {
            AiKpiGrid(kpis = structured.kpis)
        }

        structured.charts.filter { it.hasRenderableData }.forEachIndexed { idx, chart ->
            AiChartCard(
                chart = chart,
                testTag = "ai_chart_card_$idx"
            )
        }

        structured.tables.forEachIndexed { idx, table ->
            AiDataTableCard(
                table = table,
                testTag = "ai_table_card_$idx"
            )
        }

        if (structured.hasRichVisuals) {
            AiReportExportActionRow(
                onCopy = { onCopyText(structured) },
                onShare = { onShareText(structured) },
                onCsv = { onExportCsv(structured) },
                onPdf = { onExportPdf(structured) }
            )
        }

        if (structured.followUpSuggestions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "পরবর্তী প্রশ্ন করতে পারেন",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    structured.followUpSuggestions.forEachIndexed { idx, suggestion ->
                        Surface(
                            color = TealPrimary.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.28f)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onFollowUpClick(suggestion) }
                                .testTag("ai_followup_chip_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = TealPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    suggestion,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TealPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiSourcesDisclosureBar(
    sources: List<AiSourceBadge>,
    includeContactInfo: Boolean
) {
    var expanded by remember { mutableStateOf(false) }
    val summaryNames = sources.joinToString(" · ") { it.module.shortBn }
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { expanded = !expanded }
            .testTag("ai_sources_toggle")
    ) {
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    Icons.Rounded.PrivacyTip,
                    contentDescription = "ব্যবহৃত তথ্য",
                    tint = TealPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    "ব্যবহৃত তথ্য: $summaryNames",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "সংকুচিত করুন" else "বিস্তারিত দেখুন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    sources.forEach { src ->
                        Text(
                            "• ${src.labelBn}: ${bn(src.recordCount.toString())} টি রেকর্ড" +
                                (if (src.note.isNotBlank()) " (${src.note})" else ""),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        if (includeContactInfo) "গোপনীয়তা: প্রশ্নের প্রয়োজনে মোবাইল/ঠিকানা যুক্ত ছিল।"
                        else "গোপনীয়তা: মোবাইল ও ঠিকানা API-তে পাঠানো হয়নি।",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (includeContactInfo) AmberNotice else EmeraldGrade
                    )
                }
            }
        }
    }
}

@Composable
private fun AiKpiGrid(kpis: List<AiKpiCard>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        kpis.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowItems.forEach { kpi ->
                    val accent = toneColor(kpi.tone)
                    Surface(
                        color = accent.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accent)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    kpi.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    kpi.value,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (kpi.subtitle.isNotBlank()) {
                                    Text(
                                        kpi.subtitle,
                                        fontSize = 9.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AiDataTableCard(
    table: AiTableBlock,
    testTag: String
) {
    val accent = toneColor(table.tone)
    val colCount = table.headers.size.coerceAtLeast(1)
    val colWidth = if (colCount <= 3) 96.dp else 86.dp

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.TableChart, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                Text(
                    table.title,
                    fontSize = 11.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${bn(table.rows.size.toString())} সারি",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                // Header row
                Row(
                    modifier = Modifier
                        .background(accent)
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    table.headers.forEachIndexed { idx, h ->
                        Text(
                            text = h,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = if (idx == 0) TextAlign.Start else TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(min = colWidth, max = 140.dp)
                                .padding(horizontal = 4.dp)
                        )
                    }
                }

                // Data rows
                table.rows.forEachIndexed { rIdx, row ->
                    val rowBg = if (rIdx % 2 == 1) accent.copy(alpha = 0.055f) else Color.Transparent
                    Row(
                        modifier = Modifier
                            .background(rowBg)
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        table.headers.indices.forEach { cIdx ->
                            val cell = row.getOrElse(cIdx) { "" }
                            val isFailBadge = cell.contains("অনুত্তীর্ণ") || cell == "F"
                            val isPassBadge = cell.contains("উত্তীর্ণ") || cell == "A+"
                            val cellColor = when {
                                isFailBadge -> RoseDanger
                                isPassBadge -> EmeraldGrade
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Text(
                                text = cell,
                                fontSize = 11.sp,
                                fontWeight = if (cIdx == 0 || isFailBadge || isPassBadge) FontWeight.SemiBold else FontWeight.Normal,
                                color = cellColor,
                                textAlign = if (cIdx == 0) TextAlign.Start else TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .widthIn(min = colWidth, max = 140.dp)
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }
                    if (rIdx < table.rows.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), thickness = 0.6.dp)
                    }
                }
            }

            if (table.footnote.isNotBlank()) {
                Text(
                    table.footnote,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiChartCard(
    chart: AiChartBlock,
    testTag: String
) {
    var selectedIdx by remember(chart) { mutableStateOf<Int?>(null) }
    val primaryAccent = chartAccentColor(
        chart.series.firstOrNull()?.tone?.id ?: chart.points.firstOrNull()?.colorKey ?: "teal",
        0
    )
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val surfaceColor = MaterialTheme.colorScheme.surface

    Surface(
        color = surfaceColor,
        border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(primaryAccent)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        chart.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (chart.subtitle.isNotBlank()) {
                        Text(
                            chart.subtitle,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = primaryAccent.copy(alpha = 0.11f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        chart.type.labelBn,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Interactive tooltip for selected bar/slice/point
            selectedIdx?.let { idx ->
                val tooltipText = when (chart.type) {
                    AiChartType.LINE -> {
                        val lbl = chart.labels.getOrNull(idx) ?: chart.points.getOrNull(idx)?.label.orEmpty()
                        val vals = if (chart.series.isNotEmpty()) {
                            chart.series.joinToString(" · ") { s ->
                                "${s.name}: ${formatChartNum(s.values.getOrElse(idx) { 0.0 }, chart.unit)}"
                            }
                        } else {
                            formatChartNum(chart.points.getOrNull(idx)?.value ?: 0.0, chart.unit)
                        }
                        "$lbl — $vals"
                    }
                    else -> {
                        val pt = chart.points.getOrNull(idx)
                        if (pt != null) {
                            val total = chart.points.sumOf { max(0.0, it.value) }.takeIf { it > 0.0 } ?: 1.0
                            val pct = (max(0.0, pt.value) * 100.0 / total)
                            "${pt.label}: ${formatChartNum(pt.value, chart.unit)}" +
                                if (chart.type == AiChartType.PIE || chart.type == AiChartType.DONUT) " (${bn(fmtEn(pct))}%)" else ""
                        } else ""
                    }
                }
                if (tooltipText.isNotBlank()) {
                    Surface(
                        color = primaryAccent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            tooltipText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            when (chart.type) {
                AiChartType.BAR -> BarChartCanvas(
                    chart = chart,
                    selectedIdx = selectedIdx,
                    gridColor = gridColor,
                    onSelect = { selectedIdx = if (selectedIdx == it) null else it }
                )
                AiChartType.PIE, AiChartType.DONUT -> PieOrDonutChartCanvas(
                    chart = chart,
                    selectedIdx = selectedIdx,
                    centerCutout = chart.type == AiChartType.DONUT,
                    holeColor = surfaceColor,
                    onSelect = { selectedIdx = if (selectedIdx == it) null else it }
                )
                AiChartType.LINE -> LineChartCanvas(
                    chart = chart,
                    selectedIdx = selectedIdx,
                    gridColor = gridColor,
                    onSelect = { selectedIdx = if (selectedIdx == it) null else it }
                )
            }

            // Legend
            if (chart.type == AiChartType.PIE || chart.type == AiChartType.DONUT) {
                val total = chart.points.sumOf { max(0.0, it.value) }.takeIf { it > 0.0 } ?: 1.0
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    chart.points.forEachIndexed { idx, pt ->
                        val c = chartAccentColor(pt.colorKey, idx)
                        val pct = max(0.0, pt.value) * 100.0 / total
                        val active = selectedIdx == idx
                        Surface(
                            color = if (active) c.copy(alpha = 0.15f) else Color.Transparent,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .clickable { selectedIdx = if (active) null else idx }
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Box(Modifier.size(9.dp).clip(CircleShape).background(c))
                                Text(
                                    "${pt.label}: ${formatChartNum(pt.value, chart.unit)} (${bn(fmtEn(pct))}%)",
                                    fontSize = 10.2.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else if (chart.type == AiChartType.LINE && chart.series.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    chart.series.forEachIndexed { idx, s ->
                        val c = chartAccentColor(s.tone.id, idx)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(Modifier.width(12.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(c))
                            Text(s.name, fontSize = 10.2.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarChartCanvas(
    chart: AiChartBlock,
    selectedIdx: Int?,
    gridColor: Color,
    onSelect: (Int) -> Unit
) {
    val points = if (chart.points.isNotEmpty()) {
        chart.points
    } else {
        val firstSeries = chart.series.firstOrNull()
        chart.labels.mapIndexed { i, lbl ->
            com.kgps.result.ai.AiChartPoint(lbl, firstSeries?.values?.getOrElse(i) { 0.0 } ?: 0.0)
        }
    }
    if (points.isEmpty()) return
    val maxVal = points.maxOf { max(0.0, it.value) }.takeIf { it > 0.0 } ?: 1.0

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val slot = size.width.toFloat() / points.size.coerceAtLeast(1)
                        val idx = (offset.x / slot).toInt().coerceIn(0, points.lastIndex)
                        onSelect(idx)
                    }
                }
        ) {
            val topPad = 14f
            val bottomPad = 6f
            val chartH = size.height - topPad - bottomPad
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
            for (g in 0..3) {
                val y = topPad + (chartH * g / 3f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f, pathEffect = dash)
            }
            val slotW = size.width / points.size
            val barW = (slotW * 0.56f).coerceIn(14f, 64f)
            points.forEachIndexed { idx, pt ->
                val ratio = (max(0.0, pt.value) / maxVal).toFloat().coerceIn(0f, 1f)
                val barH = max(ratio * chartH, if (pt.value > 0) 6f else 0f)
                val x = idx * slotW + (slotW - barW) / 2f
                val y = topPad + chartH - barH
                val baseColor = chartAccentColor(pt.colorKey, idx)
                val isSelected = selectedIdx == idx
                val alpha = if (selectedIdx == null || isSelected) 1f else 0.42f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(baseColor.copy(alpha = alpha), baseColor.copy(alpha = alpha * 0.76f))
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                if (isSelected) {
                    drawRoundRect(
                        color = baseColor,
                        topLeft = Offset(x - 2f, y - 2f),
                        size = Size(barW + 4f, barH + 2f),
                        cornerRadius = CornerRadius(12f, 12f),
                        style = Stroke(width = 3f)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEachIndexed { idx, pt ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(idx) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        formatChartNum(pt.value, chart.unit),
                        fontSize = 9.5.sp,
                        fontWeight = if (selectedIdx == idx) FontWeight.ExtraBold else FontWeight.Bold,
                        color = chartAccentColor(pt.colorKey, idx),
                        maxLines = 1
                    )
                    Text(
                        pt.label,
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PieOrDonutChartCanvas(
    chart: AiChartBlock,
    selectedIdx: Int?,
    centerCutout: Boolean,
    holeColor: Color,
    onSelect: (Int) -> Unit
) {
    val points = chart.points.filter { it.value > 0 }
    if (points.isEmpty()) return
    val total = points.sumOf { it.value }.takeIf { it > 0 } ?: 1.0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(164.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        if (hypot(dx.toDouble(), dy.toDouble()) <= size.width / 2f) {
                            var deg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat() + 90f
                            if (deg < 0f) deg += 360f
                            var acc = 0f
                            points.forEachIndexed { idx, pt ->
                                val sweep = ((pt.value / total) * 360.0).toFloat()
                                if (deg in acc..(acc + sweep)) {
                                    onSelect(idx)
                                    return@detectTapGestures
                                }
                                acc += sweep
                            }
                        }
                    }
                }
        ) {
            val pad = 12f
            val baseDiameter = size.minDimension - pad * 2
            var startAngle = -90f
            points.forEachIndexed { idx, pt ->
                val sweep = ((pt.value / total) * 360.0).toFloat()
                val isSelected = selectedIdx == idx
                val c = chartAccentColor(pt.colorKey, idx)
                val alpha = if (selectedIdx == null || isSelected) 1f else 0.45f
                val midRad = ((startAngle + sweep / 2f) * PI / 180.0)
                val shift = if (isSelected) 9f else 0f
                val ox = pad + (cos(midRad) * shift).toFloat()
                val oy = pad + (sin(midRad) * shift).toFloat()
                drawArc(
                    color = c.copy(alpha = alpha),
                    startAngle = startAngle + 0.8f,
                    sweepAngle = (sweep - 1.6f).coerceAtLeast(1f),
                    useCenter = true,
                    topLeft = Offset(ox, oy),
                    size = Size(baseDiameter, baseDiameter)
                )
                startAngle += sweep
            }
            if (centerCutout) {
                drawCircle(
                    color = holeColor,
                    radius = baseDiameter * 0.29f,
                    center = Offset(size.width / 2f, size.height / 2f)
                )
            }
        }

        if (centerCutout) {
            val labelText = selectedIdx?.let { points.getOrNull(it)?.label }
                ?: chart.centerLabel.ifBlank { bn(fmtEn(total)) }
            val subText = selectedIdx?.let { formatChartNum(points.getOrNull(it)?.value ?: 0.0, chart.unit) } ?: "মোট"
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    labelText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 82.dp)
                )
                Text(
                    subText,
                    fontSize = 9.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LineChartCanvas(
    chart: AiChartBlock,
    selectedIdx: Int?,
    gridColor: Color,
    onSelect: (Int) -> Unit
) {
    val labels = if (chart.labels.isNotEmpty()) chart.labels else chart.points.map { it.label }
    val series = if (chart.series.isNotEmpty()) {
        chart.series
    } else if (chart.points.isNotEmpty()) {
        listOf(com.kgps.result.ai.AiChartSeries(chart.title, com.kgps.result.ai.AiTone.SKY, chart.points.map { it.value }))
    } else emptyList()

    if (labels.isEmpty() || series.isEmpty()) return
    val maxVal = series.flatMap { it.values }.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
    val count = labels.size

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(count) {
                    detectTapGestures { offset ->
                        if (count <= 1) onSelect(0) else {
                            val step = size.width.toFloat() / (count - 1)
                            val idx = ((offset.x + step / 2f) / step).toInt().coerceIn(0, count - 1)
                            onSelect(idx)
                        }
                    }
                }
        ) {
            val topPad = 16f
            val bottomPad = 10f
            val sidePad = 16f
            val w = (size.width - sidePad * 2).coerceAtLeast(1f)
            val h = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
            for (g in 0..3) {
                val y = topPad + h * g / 3f
                drawLine(gridColor, Offset(sidePad, y), Offset(size.width - sidePad, y), strokeWidth = 1f, pathEffect = dash)
            }

            series.forEachIndexed { sIdx, s ->
                val color = chartAccentColor(s.tone.id, sIdx)
                val pts = labels.indices.map { idx ->
                    val v = s.values.getOrElse(idx) { 0.0 }
                    val x = if (count <= 1) size.width / 2f else sidePad + (w * idx / (count - 1))
                    val y = topPad + h - ((max(0.0, v) / maxVal).toFloat().coerceIn(0f, 1f) * h)
                    Offset(x, y)
                }
                if (pts.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 1 until pts.size) {
                            val prev = pts[i - 1]
                            val cur = pts[i]
                            val midX = (prev.x + cur.x) / 2f
                            cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                        }
                    }
                    if (sIdx == 0) {
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(pts.last().x, topPad + h)
                            lineTo(pts.first().x, topPad + h)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                listOf(color.copy(alpha = 0.24f), color.copy(alpha = 0.02f)),
                                startY = topPad,
                                endY = topPad + h
                            )
                        )
                    }
                    drawPath(
                        path = linePath,
                        color = color,
                        style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                pts.forEachIndexed { idx, p ->
                    val active = selectedIdx == idx
                    drawCircle(color = color, radius = if (active) 9f else 5.5f, center = p)
                    drawCircle(color = Color.White, radius = if (active) 4f else 2.5f, center = p)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            labels.forEachIndexed { idx, lbl ->
                Text(
                    text = lbl,
                    fontSize = 9.5.sp,
                    fontWeight = if (selectedIdx == idx) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedIdx == idx) TealPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(idx) }
                )
            }
        }
    }
}

@Composable
private fun AiReportExportActionRow(
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onCsv: () -> Unit,
    onPdf: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AiExportActionChip("কপি", Icons.Rounded.ContentCopy, TealPrimary, "ai_export_copy_btn", onCopy)
        AiExportActionChip("শেয়ার", Icons.Rounded.Share, IndigoOffice, "ai_export_share_btn", onShare)
        AiExportActionChip("CSV/Excel", Icons.Rounded.TableChart, EmeraldGrade, "ai_export_csv_btn", onCsv)
        AiExportActionChip("PDF", Icons.Rounded.PictureAsPdf, RoseDanger, "ai_export_pdf_btn", onPdf)
    }
}

@Composable
private fun AiExportActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = color.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(15.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

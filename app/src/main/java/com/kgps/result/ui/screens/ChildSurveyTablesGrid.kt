package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.SurveyBgCount
import com.kgps.result.SurveyResolvedTables
import com.kgps.result.SurveyTableDrilldownGender
import com.kgps.result.SurveyTableDrilldownKind
import com.kgps.result.bn
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SkySoft
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary

internal enum class SurveyTableSheetKind(val id: String, val labelBn: String) {
    TABLE_1("table1", "ছক-১"),
    TABLE_2("table2", "ছক-২"),
    MOVEMENT("movement", "গতিবিধি"),
    COHORT("cohort", "কোহর্ট")
}

internal fun SurveyTableSheetKind.toDrilldownKindOrNull(): SurveyTableDrilldownKind? = when (this) {
    SurveyTableSheetKind.TABLE_1 -> SurveyTableDrilldownKind.TABLE_1
    SurveyTableSheetKind.TABLE_2 -> SurveyTableDrilldownKind.TABLE_2
    SurveyTableSheetKind.MOVEMENT -> SurveyTableDrilldownKind.MOVEMENT
    SurveyTableSheetKind.COHORT -> null
}

internal enum class SurveyTableGenderColumnMode(val id: String, val labelBn: String) {
    BOYS_GIRLS_TOTAL("bgt", "বালক · বালিকা · মোট"),
    BOYS_GIRLS_ONLY("bg", "বালক ও বালিকা"),
    TOTAL_ONLY("total", "শুধু মোট")
}

internal data class SurveyBgGridColumnSpec(
    val titleBn: String,
    val emphasizeTotal: Boolean = false
)

internal data class SurveyBgGridRowSpec(
    val ageLabel: String,
    val ageYears: Int = -1,
    val isTotalRow: Boolean = false,
    val cells: List<SurveyBgCount>
)

internal fun buildTable1GridColumns(): List<SurveyBgGridColumnSpec> = listOf(
    SurveyBgGridColumnSpec("জরিপ"),
    SurveyBgGridColumnSpec("প্রাক-প্রা."),
    SurveyBgGridColumnSpec("১ম শ্রেণি"),
    SurveyBgGridColumnSpec("২য় শ্রেণি"),
    SurveyBgGridColumnSpec("৩য় শ্রেণি"),
    SurveyBgGridColumnSpec("৪র্থ শ্রেণি"),
    SurveyBgGridColumnSpec("৫ম শ্রেণি"),
    SurveyBgGridColumnSpec("মোট (১-৫)", emphasizeTotal = true)
)

internal fun buildTable1GridRows(tables: SurveyResolvedTables): List<SurveyBgGridRowSpec> =
    (tables.table1Rows + tables.table1Total).map { r ->
        SurveyBgGridRowSpec(
            ageLabel = r.ageLabel,
            ageYears = r.ageYears,
            isTotalRow = r.ageYears < 0,
            cells = listOf(
                r.surveyedGeneral,
                r.prePrimary,
                r.cls1,
                r.cls2,
                r.cls3,
                r.cls4,
                r.cls5,
                r.total1To5
            )
        )
    }

internal fun buildTable2GridColumns(): List<SurveyBgGridColumnSpec> = listOf(
    SurveyBgGridColumnSpec("জরিপ"),
    SurveyBgGridColumnSpec("সহনশীল"),
    SurveyBgGridColumnSpec("তীব্র"),
    SurveyBgGridColumnSpec("১ম শ্রেণি"),
    SurveyBgGridColumnSpec("২য় শ্রেণি"),
    SurveyBgGridColumnSpec("৩য় শ্রেণি"),
    SurveyBgGridColumnSpec("৪র্থ শ্রেণি"),
    SurveyBgGridColumnSpec("৫ম শ্রেণি"),
    SurveyBgGridColumnSpec("মোট (১-৫)", emphasizeTotal = true)
)

internal fun buildTable2GridRows(tables: SurveyResolvedTables): List<SurveyBgGridRowSpec> =
    (tables.table2Rows + tables.table2Total).map { r ->
        SurveyBgGridRowSpec(
            ageLabel = r.ageLabel,
            ageYears = r.ageYears,
            isTotalRow = r.ageYears < 0,
            cells = listOf(
                r.surveyedCwsn,
                r.mildEligible,
                r.severeIneligible,
                r.cls1,
                r.cls2,
                r.cls3,
                r.cls4,
                r.cls5,
                r.total1To5
            )
        )
    }

internal fun buildMovementGridColumns(): List<SurveyBgGridColumnSpec> = listOf(
    SurveyBgGridColumnSpec("জরিপ"),
    SurveyBgGridColumnSpec("নিজ বিদ্যালয়"),
    SurveyBgGridColumnSpec("অন্য বিদ্যালয়"),
    SurveyBgGridColumnSpec("অভর্তি"),
    SurveyBgGridColumnSpec("ঝরে পড়া"),
    SurveyBgGridColumnSpec("বাহির থেকে")
)

internal fun buildMovementGridRows(tables: SurveyResolvedTables): List<SurveyBgGridRowSpec> =
    (tables.movementRows + tables.movementTotal).map { r ->
        SurveyBgGridRowSpec(
            ageLabel = r.ageLabel,
            ageYears = r.ageYears,
            isTotalRow = r.ageYears < 0,
            cells = listOf(
                r.surveyed,
                r.ownSchool,
                r.otherSchool,
                r.notEnrolled,
                r.dropoutThisYear,
                r.fromOutsideSurvey
            )
        )
    }

internal enum class SurveySubColKind(val id: String, val labelBn: String) {
    BOYS("boys", "বালক"),
    GIRLS("girls", "বালিকা"),
    TOTAL("total", "মোট");

    fun toDrilldownGender(): SurveyTableDrilldownGender = when (this) {
        BOYS -> SurveyTableDrilldownGender.BOYS
        GIRLS -> SurveyTableDrilldownGender.GIRLS
        TOTAL -> SurveyTableDrilldownGender.TOTAL
    }
}

private fun subColumnsForMode(mode: SurveyTableGenderColumnMode): List<SurveySubColKind> = when (mode) {
    SurveyTableGenderColumnMode.BOYS_GIRLS_TOTAL -> listOf(
        SurveySubColKind.BOYS,
        SurveySubColKind.GIRLS,
        SurveySubColKind.TOTAL
    )
    SurveyTableGenderColumnMode.BOYS_GIRLS_ONLY -> listOf(
        SurveySubColKind.BOYS,
        SurveySubColKind.GIRLS
    )
    SurveyTableGenderColumnMode.TOTAL_ONLY -> listOf(SurveySubColKind.TOTAL)
}

private fun SurveyBgCount.valueFor(kind: SurveySubColKind): Int = when (kind) {
    SurveySubColKind.BOYS -> boys
    SurveySubColKind.GIRLS -> girls
    SurveySubColKind.TOTAL -> total
}

private fun Modifier.blockSpreadsheetParentPagerSwipe(): Modifier =
    this.nestedScroll(object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset = if (source == NestedScrollSource.UserInput) {
            Offset(x = available.x, y = 0f)
        } else {
            Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
            Velocity(x = available.x, y = 0f)
    })

private fun Modifier.spreadsheetCellBorders(
    rightColor: Color,
    rightWidth: Dp,
    bottomColor: Color,
    bottomWidth: Dp
): Modifier = this.drawBehind {
    if (rightWidth > 0.dp) {
        val stroke = rightWidth.toPx()
        val x = size.width - stroke / 2f
        drawLine(
            color = rightColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = stroke
        )
    }
    if (bottomWidth > 0.dp) {
        val stroke = bottomWidth.toPx()
        val y = size.height - stroke / 2f
        drawLine(
            color = bottomColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = stroke
        )
    }
}

@Composable
internal fun SurveyFrozenBgSpreadsheetCard(
    title: String,
    subtitle: String,
    columns: List<SurveyBgGridColumnSpec>,
    rows: List<SurveyBgGridRowSpec>,
    genderMode: SurveyTableGenderColumnMode,
    hScroll: ScrollState = rememberScrollState(),
    vScroll: ScrollState = rememberScrollState(),
    onCellClick: ((rowSpec: SurveyBgGridRowSpec, colIndex: Int, subColKind: SurveySubColKind, count: Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val subCols = subColumnsForMode(genderMode)
    val isTwoTierHeader = subCols.size > 1
    val ageColWidth = 56.dp
    val subColWidth = when (genderMode) {
        SurveyTableGenderColumnMode.BOYS_GIRLS_TOTAL -> 44.dp
        SurveyTableGenderColumnMode.BOYS_GIRLS_ONLY -> 48.dp
        SurveyTableGenderColumnMode.TOTAL_ONLY -> 66.dp
    }
    val groupWidth = subColWidth * subCols.size
    val groupHeaderHeight = 28.dp
    val subHeaderHeight = 25.dp
    val singleHeaderHeight = 38.dp
    val totalHeaderHeight = if (isTwoTierHeader) groupHeaderHeight + subHeaderHeight else singleHeaderHeight
    val bodyRowHeight = 34.dp
    val totalRowHeight = 36.dp

    val bodyRows = rows.filterNot { it.isTotalRow }
    val totalRow = rows.lastOrNull { it.isTotalRow }

    val gridLineColor = SlateOutline
    val groupDividerColor = TealPrimary.copy(alpha = 0.45f)
    val frozenDividerColor = TealPrimary.copy(alpha = 0.65f)
    val zebraBg = SlateSurfaceVariant.copy(alpha = 0.55f)
    val normalRowBg = SurveyThemeTokens.cardSurface()
    val headerTopBg = SurveyThemeTokens.headerSurface()
    val totalRowBg = IndigoSoft

    Card(
        colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
        border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.testTag("survey_tables_spreadsheet_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 10.5.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = if (onCellClick != null) "সংখ্যায় ট্যাপ করুন • স্ক্রল ↔↕" else "ডানে-বামে ও নিচে স্ক্রল করুন ↔↕",
                    fontSize = 10.sp,
                    color = TealDark,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Spreadsheet frame: Top Header frozen (Y), Left Age Column frozen (X), Total Row pinned (Y)
            Surface(
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, frozenDividerColor),
                color = normalRowBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(10.dp))
                    .blockSpreadsheetParentPagerSwipe()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 1. TOP FROZEN HEADER ROW
                    Row(modifier = Modifier.fillMaxWidth()) {
                        // Top-left frozen corner cell ("বয়স")
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(ageColWidth)
                                .height(totalHeaderHeight)
                                .background(headerTopBg)
                                .spreadsheetCellBorders(
                                    rightColor = frozenDividerColor,
                                    rightWidth = 1.4.dp,
                                    bottomColor = frozenDividerColor,
                                    bottomWidth = 1.4.dp
                                )
                        ) {
                            Text(
                                text = "বয়স",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                textAlign = TextAlign.Center
                            )
                        }

                        // Top-right horizontally synced header
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(hScroll)
                        ) {
                            columns.forEach { colSpec ->
                                Column(
                                    modifier = Modifier.width(groupWidth)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(if (isTwoTierHeader) groupHeaderHeight else singleHeaderHeight)
                                            .background(
                                                if (colSpec.emphasizeTotal) IndigoSoft else headerTopBg
                                            )
                                            .spreadsheetCellBorders(
                                                rightColor = groupDividerColor,
                                                rightWidth = 1.2.dp,
                                                bottomColor = if (isTwoTierHeader) gridLineColor else frozenDividerColor,
                                                bottomWidth = if (isTwoTierHeader) 0.8.dp else 1.4.dp
                                            )
                                            .padding(horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = colSpec.titleBn,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (colSpec.emphasizeTotal) IndigoOffice else TealDark,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (isTwoTierHeader) {
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            subCols.forEachIndexed { subIdx, sub ->
                                                val isLastSub = subIdx == subCols.lastIndex
                                                val subBg = when (sub) {
                                                    SurveySubColKind.BOYS -> SkySoft
                                                    SurveySubColKind.GIRLS -> RoseBg
                                                    SurveySubColKind.TOTAL -> SurveyThemeTokens.headerSubSurface()
                                                }
                                                val subColor = when (sub) {
                                                    SurveySubColKind.BOYS -> SkyInfo
                                                    SurveySubColKind.GIRLS -> RoseDanger
                                                    SurveySubColKind.TOTAL -> IndigoOffice
                                                }
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .width(subColWidth)
                                                        .height(subHeaderHeight)
                                                        .background(subBg)
                                                        .spreadsheetCellBorders(
                                                            rightColor = if (isLastSub) groupDividerColor else gridLineColor,
                                                            rightWidth = if (isLastSub) 1.2.dp else 0.7.dp,
                                                            bottomColor = frozenDividerColor,
                                                            bottomWidth = 1.4.dp
                                                        )
                                                ) {
                                                    Text(
                                                        text = sub.labelBn,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = subColor,
                                                        maxLines = 1,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. VERTICALLY SCROLLABLE BODY (Left age column frozen horizontally, Right cells synced)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(vScroll)
                    ) {
                        // Frozen left age column
                        Column(modifier = Modifier.width(ageColWidth)) {
                            bodyRows.forEachIndexed { rIdx, rowSpec ->
                                val rowBg = if (rIdx % 2 == 1) zebraBg else normalRowBg
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(bodyRowHeight)
                                        .background(rowBg)
                                        .spreadsheetCellBorders(
                                            rightColor = frozenDividerColor,
                                            rightWidth = 1.4.dp,
                                            bottomColor = gridLineColor,
                                            bottomWidth = 0.7.dp
                                        )
                                ) {
                                    Text(
                                        text = rowSpec.ageLabel,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        // Scrollable right data grid
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(hScroll)
                        ) {
                            bodyRows.forEachIndexed { rIdx, rowSpec ->
                                val rowBg = if (rIdx % 2 == 1) zebraBg else normalRowBg
                                Row {
                                    rowSpec.cells.forEachIndexed { colIdx, bgCount ->
                                        val isEmphasizedGroup = columns.getOrNull(colIdx)?.emphasizeTotal == true
                                        subCols.forEachIndexed { subIdx, sub ->
                                            val isLastSub = subIdx == subCols.lastIndex
                                            val v = bgCount.valueFor(sub)
                                            val cellBg = when {
                                                isEmphasizedGroup && sub == SurveySubColKind.TOTAL -> IndigoSoft.copy(alpha = 0.55f)
                                                sub == SurveySubColKind.BOYS && v > 0 -> SkySoft.copy(alpha = 0.45f)
                                                sub == SurveySubColKind.GIRLS && v > 0 -> RoseBg.copy(alpha = 0.45f)
                                                else -> rowBg
                                            }
                                            val txtColor = when {
                                                v == 0 -> SlateMuted.copy(alpha = 0.52f)
                                                sub == SurveySubColKind.BOYS -> SkyInfo
                                                sub == SurveySubColKind.GIRLS -> RoseDanger
                                                isEmphasizedGroup || sub == SurveySubColKind.TOTAL -> SlateText
                                                else -> SlateText
                                            }
                                            val isClickable = v > 0 && onCellClick != null
                                            val cellModifier = Modifier
                                                .width(subColWidth)
                                                .height(bodyRowHeight)
                                                .background(cellBg)
                                                .then(
                                                    if (isClickable) {
                                                        Modifier
                                                            .clickable(
                                                                onClickLabel = "${rowSpec.ageLabel} ${columns.getOrNull(colIdx)?.titleBn.orEmpty()} ${sub.labelBn} শিক্ষার্থী দেখুন"
                                                            ) {
                                                                onCellClick?.invoke(rowSpec, colIdx, sub, v)
                                                            }
                                                            .testTag("survey_grid_cell_${rowSpec.ageYears}_${colIdx}_${sub.id}")
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .spreadsheetCellBorders(
                                                    rightColor = if (isLastSub) groupDividerColor else gridLineColor,
                                                    rightWidth = if (isLastSub) 1.2.dp else 0.7.dp,
                                                    bottomColor = gridLineColor,
                                                    bottomWidth = 0.7.dp
                                                )
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = cellModifier
                                            ) {
                                                Text(
                                                    text = bn(v.toString()),
                                                    fontSize = 11.sp,
                                                    fontWeight = if (v > 0 && (sub == SurveySubColKind.TOTAL || isEmphasizedGroup)) {
                                                        FontWeight.Bold
                                                    } else if (v > 0) {
                                                        FontWeight.SemiBold
                                                    } else {
                                                        FontWeight.Normal
                                                    },
                                                    color = txtColor,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. BOTTOM PINNED TOTAL ROW (Synced horizontally + frozen age cell)
                    if (totalRow != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    val stroke = 1.4.dp.toPx()
                                    drawLine(
                                        color = frozenDividerColor,
                                        start = Offset(0f, stroke / 2f),
                                        end = Offset(size.width, stroke / 2f),
                                        strokeWidth = stroke
                                    )
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(ageColWidth)
                                    .height(totalRowHeight)
                                    .background(totalRowBg)
                                    .spreadsheetCellBorders(
                                        rightColor = frozenDividerColor,
                                        rightWidth = 1.4.dp,
                                        bottomColor = Color.Transparent,
                                        bottomWidth = 0.dp
                                    )
                            ) {
                                Text(
                                    text = totalRow.ageLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IndigoOffice,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(hScroll)
                            ) {
                                totalRow.cells.forEachIndexed { colIdx, bgCount ->
                                    subCols.forEachIndexed { subIdx, sub ->
                                        val isLastSub = subIdx == subCols.lastIndex
                                        val v = bgCount.valueFor(sub)
                                        val txtColor = when {
                                            v == 0 -> SlateMuted.copy(alpha = 0.65f)
                                            sub == SurveySubColKind.BOYS -> SkyInfo
                                            sub == SurveySubColKind.GIRLS -> RoseDanger
                                            else -> IndigoOffice
                                        }
                                        val isTotalCellClickable = v > 0 && onCellClick != null
                                        val totalCellModifier = Modifier
                                            .width(subColWidth)
                                            .height(totalRowHeight)
                                            .background(totalRowBg)
                                            .then(
                                                if (isTotalCellClickable) {
                                                    Modifier
                                                        .clickable(
                                                            onClickLabel = "মোট ${columns.getOrNull(colIdx)?.titleBn.orEmpty()} ${sub.labelBn} শিক্ষার্থী দেখুন"
                                                        ) {
                                                            onCellClick?.invoke(totalRow, colIdx, sub, v)
                                                        }
                                                        .testTag("survey_grid_total_cell_${colIdx}_${sub.id}")
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .spreadsheetCellBorders(
                                                rightColor = if (isLastSub) groupDividerColor else gridLineColor,
                                                rightWidth = if (isLastSub) 1.2.dp else 0.7.dp,
                                                bottomColor = Color.Transparent,
                                                bottomWidth = 0.dp
                                            )
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = totalCellModifier
                                        ) {
                                            Text(
                                                text = bn(v.toString()),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = txtColor,
                                                textAlign = TextAlign.Center
                                            )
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
}

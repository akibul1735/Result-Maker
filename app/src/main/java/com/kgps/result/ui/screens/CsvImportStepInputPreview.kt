package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kgps.result.ClassResolver
import com.kgps.result.CsvDetectedClassSummary
import com.kgps.result.CsvRowStatus
import com.kgps.result.CsvValidatedRow
import com.kgps.result.CsvValidationReport
import androidx.compose.ui.draw.clip
import com.kgps.result.Repo
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.activeSchoolClasses
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.fromBn
import com.kgps.result.subjectsFor
import com.kgps.result.termNameBn
import com.kgps.result.ui.components.CompactEditModeButton
import com.kgps.result.ui.components.CompactFocusReviewBanner
import com.kgps.result.ui.components.CompactMetricFilterChip
import com.kgps.result.ui.components.CompactSaveImpactBar
import com.kgps.result.ui.components.CompactTableZoomControls
import com.kgps.result.ui.components.CompactViewModeSwitch
import com.kgps.result.ui.components.FullScreenImagePage
import com.kgps.result.ui.components.ReviewPhotoCompareDockedPanel
import com.kgps.result.ui.components.ReviewPhotoCompareFloatingButton
import com.kgps.result.ui.components.ReviewPhotoCompareState
import com.kgps.result.ui.components.ReviewViewMode
import com.kgps.result.ui.components.pinchToZoomTable
import com.kgps.result.ui.components.rememberReviewPhotoCompareState
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

enum class CsvPreviewFilter(val id: String, val labelBn: String) {
    ALL("all", "সব"),
    ISSUES("issues", "সতর্কতা/ত্রুটি"),
    ADD("add", "নতুন"),
    UPDATE("update", "হালনাগাদ")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CsvStepInputAndMapping(
    rawText: String,
    onRawTextChange: (String) -> Unit,
    parsedSheet: Repo.CsvParsedSheet,
    parsedRows: List<List<String>>,
    columns: List<Repo.CsvColMapping>,
    onColumnsChange: (List<Repo.CsvColMapping>) -> Unit,
    fallbackCls: Int,
    onFallbackClsChange: (Int) -> Unit,
    contextTerm: Int? = null,
    onContextTermChange: (Int?) -> Unit = {},
    contextSubjectKey: String?,
    onContextSubjectKeyChange: (String?) -> Unit,
    sharedWorkingDaysByTerm: Map<Int, String> = emptyMap(),
    onSharedWorkingDaysChange: (Map<Int, String>) -> Unit = {},
    settings: Settings,
    classOverrides: Map<String, ClassResolver.ClassOverride> = emptyMap(),
    onClassOverridesChange: (Map<String, ClassResolver.ClassOverride>) -> Unit = {},
    onPickFile: () -> Unit,
    onPasteClipboard: () -> Unit,
    onGoToPreview: () -> Unit,
    validationReport: CsvValidationReport? = null,
    selectedClassFilter: Int? = null,
    onSelectedClassFilterChange: (Int?) -> Unit = {},
    skipDuplicates: Boolean = false,
    onSkipDuplicatesChange: (Boolean) -> Unit = {},
    scannedBanner: CsvScannedSheetBannerInfo? = null,
    detectedClipboardCsv: String? = null,
    detectedClipboardRowCount: Int = 0,
    onUseDetectedClipboard: (String) -> Unit = {},
    onDismissClipboardBanner: () -> Unit = {},
    onMergeClipboard: ((String?) -> Unit)? = null
) {
    var mappingExpanded by remember(columns.size) {
        mutableStateOf(columns.any { it.isNew })
    }
    val hasCodeFences = remember(rawText) { rawText.contains("```") }
    val newCols = columns.count { it.isNew }
    val matchedCols = columns.size - newCols
    val clsSubjects = remember(fallbackCls, settings.customClasses) { subjectsFor(fallbackCls.coerceIn(1, 20), "ইসলাম", settings) }
    val clsColIndices = remember(columns) {
        columns.filter { it.targetType == "standard" && it.targetKey == "cls" }.map { it.colIndex }
    }
    val rawClsValues = remember(parsedRows, clsColIndices) {
        if (parsedRows.size < 2 || clsColIndices.isEmpty()) emptyList()
        else parsedRows.drop(1).flatMap { r ->
            clsColIndices.mapNotNull { idx -> r.getOrNull(idx)?.trim()?.takeIf { it.isNotBlank() } }
        }
    }
    val detectedUnregisteredClasses = remember(rawClsValues, settings.customClasses) {
        ClassResolver.detectUnregisteredClasses(rawClsValues, settings.customClasses)
    }
    val excludedNonClasses = remember(rawClsValues, settings.customClasses, classOverrides) {
        ClassResolver.detectExcludedNonClasses(rawClsValues, settings.customClasses, classOverrides)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        if (!detectedClipboardCsv.isNullOrBlank() && rawText.trim() != detectedClipboardCsv.trim()) {
            Surface(
                color = TealSoft,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, TealPrimary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "ক্লিপবোর্ডে ${bn(detectedClipboardRowCount.toString())} জন শিক্ষার্থীর তথ্য পাওয়া গেছে",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark
                        )
                        Text(
                            "সরাসরি পেস্ট ও প্রিভিউ করতে পাশের বাটনে ট্যাপ করুন",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                    Button(
                        onClick = { onUseDetectedClipboard(detectedClipboardCsv) },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Text("ব্যবহার করুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (scannedBanner != null) {
            Surface(
                color = TealContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TealDark, modifier = Modifier.size(17.dp))
                    Text(
                        "QR প্রসঙ্গ যুক্ত: ${scannedBanner.summaryBn}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "AI আউটপুট বা এক্সেল ডেটা পেস্ট করুন",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = SlateText
            )
            Text(
                "CSV, Excel কপি, Markdown টেবিল অথবা .csv / .xlsx ফাইল সাপোর্ট করে",
                fontSize = 12.sp,
                color = SlateMuted
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPasteClipboard,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("csv_paste_clipboard_btn")
            ) {
                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text(if (rawText.isNotBlank() && onMergeClipboard != null) "নতুন পেস্ট" else "পেস্ট করুন", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }

            if (rawText.isNotBlank() && onMergeClipboard != null) {
                OutlinedButton(
                    onClick = { onMergeClipboard(null) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, EmeraldGrade),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("csv_merge_clipboard_btn")
                ) {
                    Text("+ মার্জ", fontSize = 12.5.sp, color = EmeraldGrade, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = onPickFile,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, TealPrimary),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("csv_pick_file_btn")
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = TealDark, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text("ফাইল (.csv/.xlsx)", fontSize = 13.sp, color = TealDark, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }

        OutlinedTextField(
            value = rawText,
            onValueChange = onRawTextChange,
            label = { Text("CSV / Excel Tab / Markdown টেবিল / ```csv কোড ব্লক", fontSize = 12.sp) },
            minLines = if (parsedRows.isEmpty()) 6 else 4,
            maxLines = 8,
            shape = RoundedCornerShape(12.dp),
            trailingIcon = if (rawText.isNotBlank()) {
                {
                    TextButton(
                        onClick = { onRawTextChange("") },
                        modifier = Modifier.testTag("csv_clear_raw_btn")
                    ) {
                        Text("মুছুন", fontSize = 11.sp, color = RoseDanger)
                    }
                }
            } else null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("csv_raw_input")
        )

        val hasSmartDetections = hasCodeFences ||
            parsedSheet.detectedCls != null ||
            parsedSheet.detectedSubjectKey != null ||
            parsedSheet.detectedWorkingDaysByTerm.isNotEmpty() ||
            parsedSheet.usedTwoRowHeader
        if (hasSmartDetections && parsedRows.isNotEmpty()) {
            val parts = buildList {
                parsedSheet.detectedCls?.let { add("শ্রেণি: ${classShortBn(it, settings)}") }
                parsedSheet.detectedSubjectKey?.let { sk ->
                    val sName = clsSubjects.find { it.key == sk }?.bn?.substringBefore(" (") ?: sk
                    add("বিষয়: $sName")
                }
                if (parsedSheet.detectedWorkingDaysByTerm.isNotEmpty()) {
                    val wdSummary = parsedSheet.detectedWorkingDaysByTerm.entries
                        .sortedBy { it.key }
                        .joinToString(", ") { (t, d) -> "${termNameBn(t)}: ${bn(d)}" }
                    add("কার্যদিবস ($wdSummary)")
                }
                if (parsedSheet.usedTwoRowHeader) add("২-সারি প্রান্তিক হেডার")
                if (hasCodeFences) add("AI কোড ব্লক পরিষ্কার")
            }
            Surface(
                color = TealSoft,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, TealContainer)
            ) {
                Text(
                    "✓ স্বয়ংক্রিয় শনাক্ত: ${parts.joinToString(" · ")}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealDark,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        val hasAttendanceOrTraitCol = columns.any {
            it.targetType == "text" && (
                it.targetKey.startsWith("PRES_") ||
                    it.targetKey.startsWith("ACT_") ||
                    it.targetKey.startsWith("DISC_") ||
                    it.targetKey.startsWith("COND_") ||
                    it.targetKey.startsWith("DAYS_")
                )
        }
        if (parsedRows.isNotEmpty() && (hasAttendanceOrTraitCol || sharedWorkingDaysByTerm.isNotEmpty())) {
            Surface(
                color = SlateBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SlateOutline)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "সবার প্রান্তিক কার্যদিবস (CSV-তে কলাম না থাকলে একবার এখানে দিন):",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 2, 3).forEach { t ->
                            val raw = sharedWorkingDaysByTerm[t].orEmpty()
                            OutlinedTextField(
                                value = if (raw.isEmpty()) "" else bn(raw),
                                onValueChange = { txt ->
                                    val clean = fromBn(txt).filter { it.isDigit() }.take(3)
                                    val next = sharedWorkingDaysByTerm.toMutableMap()
                                    if (clean.isEmpty()) next.remove(t) else next[t] = clean
                                    onSharedWorkingDaysChange(next)
                                },
                                label = { Text(termNameBn(t), fontSize = 10.sp) },
                                placeholder = { Text("ফাঁকা", fontSize = 10.sp) },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 11.5.sp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("csv_shared_wd_$t")
                            )
                        }
                    }
                }
            }
        }

        if (parsedRows.isNotEmpty()) {
            val dataCount = (parsedRows.size - 1).coerceAtLeast(0)
            Surface(
                color = SlateBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SlateOutline)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "শনাক্তকৃত ডেটা: ${bn(dataCount.toString())}টি সারি · ${bn(columns.size.toString())}টি কলাম (মিলেছে ${bn(matchedCols.toString())}, নতুন ${bn(newCols.toString())})",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = if (newCols > 0) AmberNotice else TealPrimary
                    )

                    Text("শ্রেণি (CSV-তে না থাকলে ব্যবহৃত হবে):", fontSize = 11.5.sp, color = SlateMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        activeSchoolClasses(settings).forEach { cDef ->
                            val c = cDef.id
                            val isFallbackSel = fallbackCls == c
                            FilterChip(
                                selected = isFallbackSel,
                                onClick = { onFallbackClsChange(c) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(isFallbackSel),
                                label = {
                                    Text(
                                        cDef.shortBn,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isFallbackSel) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier.testTag("csv_fallback_cls_$c")
                            )
                        }
                    }

                    if (excludedNonClasses.isNotEmpty()) {
                        ExcludedNonClassSummaryBanner(excludedGroups = excludedNonClasses)
                    }
                    if (detectedUnregisteredClasses.isNotEmpty()) {
                        UnregisteredClassesResolutionCard(
                            detectedUnregisteredClasses = detectedUnregisteredClasses,
                            settings = settings,
                            classOverrides = classOverrides,
                            onClassOverridesChange = onClassOverridesChange,
                            tagPrefix = "csv"
                        )
                    }
                    if (validationReport != null && validationReport.totalRows > 0) {
                        CsvClassFilterAndDuplicateCard(
                            detectedClasses = validationReport.detectedClassSummaries,
                            totalUsableRows = validationReport.rows.count { it.status != CsvRowStatus.ERROR },
                            duplicateCount = validationReport.duplicateCount,
                            selectedClassFilter = selectedClassFilter,
                            onSelectedClassFilterChange = onSelectedClassFilterChange,
                            skipDuplicates = skipDuplicates,
                            onSkipDuplicatesChange = onSkipDuplicatesChange,
                            tagPrefix = "csv_map"
                        )
                    }

                    Text("প্রান্তিক (শিরোনামে না থাকলে একক প্রান্তিক কলামের জন্য):", fontSize = 11.5.sp, color = SlateMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val isAutoTerm = contextTerm == null
                        FilterChip(
                            selected = isAutoTerm,
                            onClick = { onContextTermChange(null) },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(isAutoTerm),
                            label = { Text("স্বয়ংক্রিয়", fontSize = 11.sp) },
                            modifier = Modifier.testTag("csv_ctx_term_auto")
                        )
                        (1..3).forEach { t ->
                            val isTermSel = contextTerm == t
                            FilterChip(
                                selected = isTermSel,
                                onClick = { onContextTermChange(t) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(isTermSel),
                                label = {
                                    Text(
                                        termNameBn(t),
                                        fontSize = 11.sp,
                                        fontWeight = if (isTermSel) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier.testTag("csv_ctx_term_$t")
                            )
                        }
                    }

                    Text("বিষয় (শিরোনামহীন 'ধারাবাহিক/সামষ্টিক' কলামের জন্য):", fontSize = 11.5.sp, color = SlateMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val isNoneSub = contextSubjectKey == null
                        FilterChip(
                            selected = isNoneSub,
                            onClick = { onContextSubjectKeyChange(null) },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(isNoneSub),
                            label = {
                                Text("স্বয়ংক্রিয়", fontSize = 11.sp)
                            },
                            modifier = Modifier.testTag("csv_ctx_sub_auto")
                        )
                        clsSubjects.forEach { s ->
                            val isSubSel = contextSubjectKey == s.key
                            FilterChip(
                                selected = isSubSel,
                                onClick = { onContextSubjectKeyChange(s.key) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(isSubSel),
                                label = {
                                    Text(
                                        s.bn.substringBefore(" ("),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSubSel) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier.testTag("csv_ctx_sub_${s.key}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mappingExpanded = !mappingExpanded }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "কলাম ম্যাপিং যাচাই ও কাস্টমাইজ করুন",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = SlateText
                        )
                        Icon(
                            if (mappingExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (mappingExpanded) "সংকুচিত করুন" else "বিস্তারিত দেখুন",
                            tint = SlateMuted
                        )
                    }

                    AnimatedVisibility(visible = mappingExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (newCols > 0) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onColumnsChange(
                                                columns.map {
                                                    if (it.isNew) it.copy(targetType = "create_new", newLabel = it.header) else it
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("csv_create_all_new_btn"),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("নতুন সব তৈরি করুন", fontSize = 11.sp, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onColumnsChange(
                                                columns.map {
                                                    if (it.isNew) it.copy(targetType = "skip") else it
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("csv_skip_all_new_btn"),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("নতুনগুলো বাদ দিন", fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                            }

                            columns.forEachIndexed { idx, col ->
                                CsvColumnMappingCard(
                                    index = idx,
                                    col = col,
                                    fallbackCls = fallbackCls,
                                    contextSubjectKey = contextSubjectKey,
                                    settings = settings,
                                    onUpdateCol = { updated ->
                                        onColumnsChange(
                                            columns.map { if (it.colIndex == col.colIndex) updated else it }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (dataCount > 0) {
                Button(
                    onClick = onGoToPreview,
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("csv_input_to_preview_btn")
                ) {
                    Text("ভ্যালিডেশন ও প্রিভিউ দেখুন (${bn(dataCount.toString())}টি সারি) →", fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun CsvColumnMappingCard(
    index: Int,
    col: Repo.CsvColMapping,
    fallbackCls: Int,
    contextSubjectKey: String?,
    settings: Settings,
    onUpdateCol: (Repo.CsvColMapping) -> Unit
) {
    var dropdownOpen by remember(col.colIndex) { mutableStateOf(false) }
    val targetDesc = when (col.targetType) {
        "create_new" -> "+ নতুন ফিল্ড: ${col.newLabel}"
        "skip" -> "✕ বাদ দিন"
        "standard" -> Repo.STANDARD_FIELDS.find { it.first == col.targetKey }?.second ?: col.targetKey
        "custom" -> "কাস্টম: ${settings.customFields.find { it.key == col.targetKey }?.label ?: col.targetKey}"
        "mark" -> Repo.friendlyMarkHeader(col.targetKey, com.kgps.result.CsvHeaderStyle.FRIENDLY_BN)
        "text" -> Repo.friendlyTextHeader(col.targetKey, com.kgps.result.CsvHeaderStyle.FRIENDLY_BN)
        else -> col.targetKey
    }
    val clsSubs = remember(fallbackCls, settings.customClasses) { subjectsFor(fallbackCls.coerceIn(1, 20), "ইসলাম", settings) }
    val activeSub = contextSubjectKey?.let { key -> clsSubs.find { it.key == key } } ?: clsSubs.first()
    val quickMarkTargets = remember(activeSub) {
        buildList {
            (1..3).forEach { t ->
                add(com.kgps.result.mk(activeSub.key, t, "CONT"))
                if (activeSub.written > 0) add(com.kgps.result.mk(activeSub.key, t, "WR"))
                add(com.kgps.result.mk(activeSub.key, t, "TOTAL"))
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (col.isNew && col.targetType == "create_new") AmberBg else MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (col.isNew && col.targetType == "create_new") AmberBorder else SlateOutline),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${bn((index + 1).toString())}. ${col.header}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    when {
                        col.targetType == "skip" -> "বাদ"
                        col.isNew && col.targetType == "create_new" -> "নতুন কলাম"
                        else -> "মিলেছে"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        col.targetType == "skip" -> SlateMuted
                        col.isNew && col.targetType == "create_new" -> AmberNotice
                        else -> EmeraldGrade
                    }
                )
            }
            if (col.samples.isNotEmpty()) {
                Text(
                    "নমুনা: ${col.samples.joinToString(" · ")}",
                    fontSize = 11.sp,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                OutlinedButton(
                    onClick = { dropdownOpen = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("$targetDesc ▾", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                DropdownMenu(expanded = dropdownOpen, onDismissRequest = { dropdownOpen = false }) {
                    val isCreateNewSel = col.targetType == "create_new"
                    DropdownMenuItem(
                        modifier = Modifier.background(if (isCreateNewSel) TealContainer else Color.Transparent),
                        text = {
                            Text(
                                "+ নতুন ফিল্ড তৈরি করুন (ডাটাবেসে যোগ হবে)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCreateNewSel) TealDark else AmberNotice
                            )
                        },
                        trailingIcon = if (isCreateNewSel) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                        } else null,
                        onClick = {
                            onUpdateCol(col.copy(targetType = "create_new", newLabel = col.header))
                            dropdownOpen = false
                        }
                    )
                    val isSkipSel = col.targetType == "skip"
                    DropdownMenuItem(
                        modifier = Modifier.background(if (isSkipSel) TealContainer else Color.Transparent),
                        text = {
                            Text(
                                "✕ বাদ দিন (ইমপোর্ট করবেন না)",
                                fontSize = 12.sp,
                                fontWeight = if (isSkipSel) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSkipSel) TealDark else SlateMuted
                            )
                        },
                        trailingIcon = if (isSkipSel) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                        } else null,
                        onClick = {
                            onUpdateCol(col.copy(targetType = "skip"))
                            dropdownOpen = false
                        }
                    )
                    HorizontalDivider()
                    Repo.STANDARD_FIELDS.forEach { (fKey, fLabel) ->
                        val isStdSel = col.targetType == "standard" && col.targetKey == fKey
                        DropdownMenuItem(
                            modifier = Modifier.background(if (isStdSel) TealContainer else Color.Transparent),
                            text = {
                                Text(
                                    fLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (isStdSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isStdSel) TealDark else SlateText
                                )
                            },
                            trailingIcon = if (isStdSel) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                onUpdateCol(col.copy(targetType = "standard", targetKey = fKey))
                                dropdownOpen = false
                            }
                        )
                    }
                    HorizontalDivider()
                    quickMarkTargets.forEach { mKey ->
                        val isMarkSel = col.targetType == "mark" && col.targetKey == mKey
                        DropdownMenuItem(
                            modifier = Modifier.background(if (isMarkSel) TealContainer else Color.Transparent),
                            text = {
                                Text(
                                    Repo.friendlyMarkHeader(mKey, com.kgps.result.CsvHeaderStyle.FRIENDLY_BN),
                                    fontSize = 12.sp,
                                    fontWeight = if (isMarkSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isMarkSel) TealDark else SlateText
                                )
                            },
                            trailingIcon = if (isMarkSel) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                onUpdateCol(col.copy(isNew = false, targetType = "mark", targetKey = mKey))
                                dropdownOpen = false
                            }
                        )
                    }
                    HorizontalDivider()
                    Repo.TEXT_KEYS.forEach { tKey ->
                        val isTextSel = col.targetType == "text" && col.targetKey == tKey
                        DropdownMenuItem(
                            modifier = Modifier.background(if (isTextSel) TealContainer else Color.Transparent),
                            text = {
                                Text(
                                    Repo.friendlyTextHeader(tKey, com.kgps.result.CsvHeaderStyle.FRIENDLY_BN),
                                    fontSize = 12.sp,
                                    fontWeight = if (isTextSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isTextSel) TealDark else SlateText
                                )
                            },
                            trailingIcon = if (isTextSel) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                onUpdateCol(col.copy(isNew = false, targetType = "text", targetKey = tKey))
                                dropdownOpen = false
                            }
                        )
                    }
                    if (settings.customFields.isNotEmpty()) {
                        HorizontalDivider()
                        settings.customFields.forEach { cf ->
                            val isCustomSel = col.targetType == "custom" && col.targetKey == cf.key
                            DropdownMenuItem(
                                modifier = Modifier.background(if (isCustomSel) TealContainer else Color.Transparent),
                                text = {
                                    Text(
                                        "কাস্টম: ${cf.label}",
                                        fontSize = 12.sp,
                                        fontWeight = if (isCustomSel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isCustomSel) TealDark else SlateText
                                    )
                                },
                                trailingIcon = if (isCustomSel) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    onUpdateCol(col.copy(targetType = "custom", targetKey = cf.key))
                                    dropdownOpen = false
                                }
                            )
                        }
                    }
                }
            }
            if (col.targetType == "create_new") {
                OutlinedTextField(
                    value = col.newLabel,
                    onValueChange = { lbl -> onUpdateCol(col.copy(newLabel = lbl)) },
                    label = { Text("নতুন ডাটাবেস ফিল্ডের নাম", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun CsvClassFilterAndDuplicateCard(
    detectedClasses: List<CsvDetectedClassSummary>,
    totalUsableRows: Int,
    duplicateCount: Int,
    selectedClassFilter: Int?,
    onSelectedClassFilterChange: (Int?) -> Unit,
    skipDuplicates: Boolean,
    onSkipDuplicatesChange: (Boolean) -> Unit,
    tagPrefix: String = "csv",
    allowSkipDuplicatesEdit: Boolean = true
) {
    val activeSummary = selectedClassFilter?.let { selId ->
        detectedClasses.find { it.clsId == selId }
    }
    val scopedDupCount = activeSummary?.duplicateRows ?: duplicateCount

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(9.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (detectedClasses.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "শ্রেণি:",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark
                    )
                    val isAllSel = selectedClassFilter == null
                    Surface(
                        onClick = { onSelectedClassFilterChange(null) },
                        color = if (isAllSel) TealPrimary else SlateBg,
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(1.dp, if (isAllSel) TealPrimary else SlateOutline),
                        modifier = Modifier.testTag("${tagPrefix}_class_filter_all")
                    ) {
                        Text(
                            "সব (${bn(totalUsableRows.toString())})",
                            fontSize = 10.5.sp,
                            fontWeight = if (isAllSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isAllSel) Color.White else SlateText,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    detectedClasses.forEach { cs ->
                        val isClsSel = selectedClassFilter == cs.clsId
                        val chipLabel = when {
                            skipDuplicates && cs.duplicateRows > 0 && cs.newRows > 0 ->
                                "${cs.label} (${bn(cs.newRows.toString())} নতুন)"
                            skipDuplicates && cs.duplicateRows > 0 && cs.newRows == 0 ->
                                "${cs.label} (${bn(cs.totalRows.toString())}·আছে)"
                            else ->
                                "${cs.label} (${bn(cs.totalRows.toString())})"
                        }
                        Surface(
                            onClick = {
                                onSelectedClassFilterChange(if (isClsSel) null else cs.clsId)
                            },
                            color = if (isClsSel) TealPrimary else SlateBg,
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(1.dp, if (isClsSel) TealPrimary else SlateOutline),
                            modifier = Modifier.testTag("${tagPrefix}_class_filter_${cs.clsId}")
                        ) {
                            Text(
                                chipLabel,
                                fontSize = 10.5.sp,
                                fontWeight = if (isClsSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isClsSel) Color.White else SlateText,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (activeSummary != null) {
                        Surface(
                            color = TealSoft,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f))
                        ) {
                            Text(
                                "শুধু ${activeSummary.fullNameBn}",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                color = if (skipDuplicates) TealSoft else AmberBg,
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(
                    1.dp,
                    if (skipDuplicates) TealPrimary.copy(alpha = 0.3f) else AmberBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (allowSkipDuplicatesEdit) 1f else 0.72f)
                    .then(
                        if (allowSkipDuplicatesEdit) Modifier.clickable { onSkipDuplicatesChange(!skipDuplicates) }
                        else Modifier
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 7.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val statusHint = when {
                        skipDuplicates && scopedDupCount > 0 -> "· চালু (${bn(scopedDupCount.toString())} বাদ)"
                        skipDuplicates -> "· চালু"
                        else -> "· বন্ধ (হালনাগাদ)"
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "ডুপ্লিকেট বাদ দিন",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (skipDuplicates) TealDark else AmberNotice,
                            maxLines = 1
                        )
                        Text(
                            statusHint,
                            fontSize = 9.5.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = skipDuplicates,
                        onCheckedChange = onSkipDuplicatesChange,
                        enabled = allowSkipDuplicatesEdit,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = TealPrimary
                        ),
                        modifier = Modifier
                            .height(22.dp)
                            .scale(0.72f)
                            .testTag("${tagPrefix}_skip_duplicates_switch")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CsvStepPreviewAndSave(
    report: CsvValidationReport,
    selectedRowIndices: Set<Int>,
    onToggleRow: (Int) -> Unit,
    onSelectAllValid: () -> Unit,
    onClearSelection: () -> Unit,
    filter: CsvPreviewFilter,
    onFilterChange: (CsvPreviewFilter) -> Unit,
    onJumpToInput: () -> Unit,
    selectedClassFilter: Int? = null,
    onSelectedClassFilterChange: (Int?) -> Unit = {},
    skipDuplicates: Boolean = false,
    onSkipDuplicatesChange: (Boolean) -> Unit = {},
    newCustomFieldLabels: List<String> = emptyList(),
    nonAdminSchemaBlocked: Boolean = false,
    columns: List<Repo.CsvColMapping> = emptyList(),
    existingStudents: List<Student> = emptyList(),
    sharedWorkingDaysByTerm: Map<Int, String> = emptyMap(),
    onEditCell: ((dataRowIndex: Int, colIndex: Int, newValue: String) -> Unit)? = null,
    photoPages: List<FullScreenImagePage> = emptyList(),
    preferredPhotoId: String? = null,
    photoCompareState: ReviewPhotoCompareState? = null,
    onActivePhotoChanged: (String) -> Unit = {},
    onOpenFullScreenPhoto: (String?) -> Unit = {},
    impactAddedCount: Int? = null,
    impactUpdatedCount: Int? = null,
    impactSkippedCount: Int? = null,
    constraintChecks: Map<Int, CsvRowConstraintCheck> = emptyMap(),
    onMergeClipboard: ((String?) -> Unit)? = null
) {
    if (report.totalRows == 0) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(10.dp))
            Text("এখনো কোনো CSV ডেটা পাওয়া যায়নি", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateText)
            Spacer(Modifier.height(4.dp))
            Text(
                "আগের ধাপে AI-এর দেওয়া CSV ডেটা পেস্ট করুন অথবা .csv ফাইল আপলোড করুন।",
                fontSize = 12.sp,
                color = SlateMuted
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onJumpToInput,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier.testTag("csv_empty_go_input_btn")
            ) {
                Text("CSV পেস্ট / আপলোড ধাপে যান")
            }
        }
        return
    }

    var viewMode by remember { mutableStateOf(ReviewViewMode.CARD) }
    var editMode by remember { mutableStateOf(false) }
    var tableZoom by remember { mutableFloatStateOf(1.0f) }
    var focusMode by remember { mutableStateOf(false) }
    var focusIssueCursor by remember { mutableIntStateOf(0) }
    val compareState = photoCompareState ?: rememberReviewPhotoCompareState()

    BackHandler(enabled = compareState.isOpen && photoPages.isNotEmpty()) {
        compareState.close()
    }

    val editableColumns = remember(columns) { buildEditableCsvColumns(columns) }
    val tableHScroll = rememberScrollState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showJumpTopChip by remember(focusMode) {
        derivedStateOf {
            !focusMode && (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 90)
        }
    }

    val classScopedRows = remember(report.rows, selectedClassFilter) {
        if (selectedClassFilter == null) report.rows
        else report.rows.filter { it.resolvedCls == selectedClassFilter }
    }
    val issueScopedRows = remember(classScopedRows, skipDuplicates, constraintChecks) {
        classScopedRows.filter {
            it.status != CsvRowStatus.VALID ||
                constraintChecks[it.dataRowIndex]?.hasIssues == true ||
                (skipDuplicates && (it.isDuplicateInExisting || it.isDuplicateWithinCsv))
        }
    }
    val filteredRows = remember(classScopedRows, filter, skipDuplicates, constraintChecks) {
        when (filter) {
            CsvPreviewFilter.ALL -> classScopedRows
            CsvPreviewFilter.ISSUES -> classScopedRows.filter {
                it.status != CsvRowStatus.VALID ||
                    constraintChecks[it.dataRowIndex]?.hasIssues == true ||
                    (skipDuplicates && (it.isDuplicateInExisting || it.isDuplicateWithinCsv))
            }
            CsvPreviewFilter.ADD -> classScopedRows.filter {
                it.status != CsvRowStatus.ERROR &&
                    !it.isUpdate &&
                    !(skipDuplicates && (it.isDuplicateInExisting || it.isDuplicateWithinCsv)) &&
                    !it.isDuplicateWithinCsv
            }
            CsvPreviewFilter.UPDATE -> classScopedRows.filter {
                it.status != CsvRowStatus.ERROR &&
                    it.isUpdate &&
                    !(skipDuplicates && (it.isDuplicateInExisting || it.isDuplicateWithinCsv)) &&
                    !it.isDuplicateWithinCsv
            }
        }
    }

    val usableScoped = remember(classScopedRows) { classScopedRows.filter { it.status != CsvRowStatus.ERROR } }
    val dupSkippedScopedCount = remember(usableScoped, skipDuplicates) {
        if (skipDuplicates) {
            usableScoped.count { it.isDuplicateInExisting || it.isDuplicateWithinCsv }
        } else {
            usableScoped.count { it.isDuplicateWithinCsv }
        }
    }
    val newScopedCount = remember(usableScoped, skipDuplicates) {
        usableScoped.count {
            !it.isUpdate &&
                !(skipDuplicates && (it.isDuplicateInExisting || it.isDuplicateWithinCsv)) &&
                !it.isDuplicateWithinCsv
        }
    }
    val updateScopedCount = remember(usableScoped, skipDuplicates) {
        if (skipDuplicates) 0 else usableScoped.count { it.isUpdate && !it.isDuplicateWithinCsv }
    }
    val warningScopedCount = remember(classScopedRows) {
        classScopedRows.count { it.status == CsvRowStatus.WARNING }
    }
    val errorScopedCount = remember(classScopedRows) {
        classScopedRows.count { it.status == CsvRowStatus.ERROR }
    }
    val scopedAutoCreatedClasses = remember(report.autoCreatedClasses, selectedClassFilter) {
        if (selectedClassFilter == null) report.autoCreatedClasses
        else report.autoCreatedClasses.filter { it.id == selectedClassFilter }
    }

    val safeFocusIdx = if (issueScopedRows.isEmpty()) 0 else focusIssueCursor.coerceIn(0, issueScopedRows.lastIndex)
    val displayedRows = if (focusMode) {
        listOfNotNull(issueScopedRows.getOrNull(safeFocusIdx))
    } else {
        filteredRows
    }
    val isTableActive = viewMode == ReviewViewMode.TABLE && !focusMode && editableColumns.isNotEmpty() && displayedRows.isNotEmpty()

    val hasImpactBar = impactAddedCount != null && impactUpdatedCount != null && impactSkippedCount != null

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val dockedPanelHeight = (maxHeight * 0.42f).coerceIn(170.dp, 340.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (photoPages.isNotEmpty()) {
                ReviewPhotoCompareDockedPanel(
                    pages = photoPages,
                    state = compareState,
                    panelHeight = dockedPanelHeight,
                    preferredActivePageId = preferredPhotoId,
                    onActivePageChanged = { pageId, _ -> onActivePhotoChanged(pageId) },
                    onOpenFullScreen = { pageId -> onOpenFullScreenPhoto(pageId) },
                    testTagPrefix = "csv_photo_compare"
                )
            }

            // Slim Pinned Row 1: View Switch + Focus Fix + Table Zoom / Scroll-to-Filter + Edit Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CompactViewModeSwitch(
                mode = viewMode,
                onModeChange = {
                    focusMode = false
                    viewMode = it
                },
                testTagPrefix = "csv_preview_view"
            )
            if (issueScopedRows.isNotEmpty()) {
                Surface(
                    onClick = {
                        focusMode = !focusMode
                        focusIssueCursor = 0
                    },
                    color = if (focusMode) RoseDanger else RoseBg,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("csv_focus_review_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CenterFocusStrong,
                            contentDescription = null,
                            tint = if (focusMode) Color.White else RoseDanger,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            "১টি ঠিক (${bn(issueScopedRows.size.toString())})",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (focusMode) Color.White else RoseDanger,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            if (isTableActive) {
                CompactTableZoomControls(
                    zoom = tableZoom,
                    onZoomChange = { tableZoom = it },
                    testTagPrefix = "csv_table_zoom"
                )
            } else if (showJumpTopChip) {
                Surface(
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    color = TealSoft,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("csv_scroll_top_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "উপরে যান",
                            tint = TealDark,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            "ফিল্টার",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark,
                            maxLines = 1
                        )
                    }
                }
            }
            CompactEditModeButton(
                editMode = editMode,
                onToggle = { editMode = !editMode },
                testTag = "csv_edit_mode_btn"
            )
        }

        // Slim Pinned Row 2: Metric Filter Chips + Inline Edit Bulk Actions (only when editMode is active)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactMetricFilterChip(
                label = "সব",
                count = classScopedRows.size,
                selected = !focusMode && filter == CsvPreviewFilter.ALL,
                accentColor = TealPrimary,
                softBg = Color.White,
                onClick = {
                    focusMode = false
                    onFilterChange(CsvPreviewFilter.ALL)
                },
                testTag = "csv_preview_filter_all"
            )
            CompactMetricFilterChip(
                label = "নতুন",
                count = newScopedCount,
                selected = !focusMode && filter == CsvPreviewFilter.ADD,
                accentColor = EmeraldGrade,
                softBg = TealSoft,
                onClick = {
                    focusMode = false
                    onFilterChange(CsvPreviewFilter.ADD)
                },
                testTag = "csv_preview_filter_add"
            )
            if (skipDuplicates) {
                CompactMetricFilterChip(
                    label = "বাদ",
                    count = dupSkippedScopedCount,
                    selected = !focusMode && filter == CsvPreviewFilter.ISSUES,
                    accentColor = AmberNotice,
                    softBg = AmberBg,
                    onClick = {
                        focusMode = false
                        onFilterChange(CsvPreviewFilter.ISSUES)
                    },
                    testTag = "csv_preview_filter_skipped"
                )
            } else {
                CompactMetricFilterChip(
                    label = "আপডেট",
                    count = updateScopedCount,
                    selected = !focusMode && filter == CsvPreviewFilter.UPDATE,
                    accentColor = TealDark,
                    softBg = TealContainer.copy(alpha = 0.55f),
                    onClick = {
                        focusMode = false
                        onFilterChange(CsvPreviewFilter.UPDATE)
                    },
                    testTag = "csv_preview_filter_update"
                )
            }
            CompactMetricFilterChip(
                label = "সমস্যা",
                count = warningScopedCount + errorScopedCount,
                selected = !focusMode && filter == CsvPreviewFilter.ISSUES,
                accentColor = if (errorScopedCount > 0) RoseDanger else AmberNotice,
                softBg = if (errorScopedCount > 0) RoseBg else AmberBg,
                onClick = {
                    focusMode = false
                    onFilterChange(CsvPreviewFilter.ISSUES)
                },
                testTag = "csv_preview_filter_issues"
            )
            if (editMode) {
                Surface(
                    onClick = onSelectAllValid,
                    color = TealSoft,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("csv_select_all_valid_btn")
                ) {
                    Text(
                        "বৈধ সব",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    onClick = onClearSelection,
                    color = SlateBg,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.testTag("csv_clear_sel_btn")
                ) {
                    Text(
                        "বাদ",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateMuted,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (focusMode) {
            CompactFocusReviewBanner(
                currentIndex = safeFocusIdx,
                totalIssues = issueScopedRows.size,
                onPrev = {
                    if (issueScopedRows.isNotEmpty()) {
                        focusIssueCursor = if (safeFocusIdx > 0) safeFocusIdx - 1 else issueScopedRows.lastIndex
                    }
                },
                onNext = {
                    if (issueScopedRows.isNotEmpty()) {
                        focusIssueCursor = (safeFocusIdx + 1) % issueScopedRows.size
                    }
                },
                onExitFocus = { focusMode = false },
                testTagPrefix = "csv_focus"
            )
        }

        // Scrollable preview area: class/duplicate card + student rows
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (isTableActive) {
                        Modifier.pinchToZoomTable(zoom = tableZoom, onZoomChange = { tableZoom = it })
                    } else Modifier
                ),
            verticalArrangement = Arrangement.spacedBy(if (isTableActive) 0.dp else 5.dp),
            contentPadding = PaddingValues(bottom = if (photoPages.isNotEmpty()) 58.dp else 4.dp)
        ) {

            if (!focusMode) {
                item(key = "csv_class_dup_card") {
                    CsvClassFilterAndDuplicateCard(
                        detectedClasses = report.detectedClassSummaries,
                        totalUsableRows = report.rows.count { it.status != CsvRowStatus.ERROR },
                        duplicateCount = report.duplicateCount,
                        selectedClassFilter = selectedClassFilter,
                        onSelectedClassFilterChange = onSelectedClassFilterChange,
                        skipDuplicates = skipDuplicates,
                        onSkipDuplicatesChange = onSkipDuplicatesChange,
                        tagPrefix = "csv_preview",
                        allowSkipDuplicatesEdit = editMode
                    )
                }
            }
            if (report.hasMissingRollOrNameMapping) {
                item(key = "banner_missing_roll_name") {
                    Surface(
                        color = RoseBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.35f))
                    ) {
                        Text(
                            "কমপক্ষে 'রোল (roll)' অথবা 'শিক্ষার্থীর নাম (name)' কলাম ম্যাপ করতে হবে। আগের ধাপ থেকে ঠিক করুন।",
                            fontSize = 11.sp,
                            color = RoseDanger,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (nonAdminSchemaBlocked) {
                item(key = "banner_non_admin_schema") {
                    Surface(
                        color = RoseBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                            Text(
                                "নতুন শ্রেণি বা কাস্টম ফিল্ড যোগ করতে অ্যাডমিন অনুমতি প্রয়োজন। ধাপ ২ থেকে বাদ দিন বা বিদ্যমান ফিল্ডে ম্যাপ করুন।",
                                fontSize = 11.sp,
                                color = RoseDanger,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (newCustomFieldLabels.isNotEmpty()) {
                item(key = "banner_new_custom_fields") {
                    Surface(
                        color = AmberBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AmberBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "নতুন কাস্টম ফিল্ড যুক্ত হবে (${bn(newCustomFieldLabels.size.toString())}টি): ${newCustomFieldLabels.joinToString(", ") { "+ $it" }}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AmberNotice
                            )
                        }
                    }
                }
            }

            if (scopedAutoCreatedClasses.isNotEmpty()) {
                item(key = "banner_auto_classes") {
                    Surface(
                        color = TealSoft,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f))
                    ) {
                        Text(
                            "স্বয়ংক্রিয় নতুন শ্রেণি (${bn(scopedAutoCreatedClasses.size.toString())}টি): ${scopedAutoCreatedClasses.joinToString(", ") { "+ ${it.nameBn} (${it.shortBn})" }}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (report.excludedNonClassCount > 0 && selectedClassFilter == null) {
                item(key = "banner_excluded_non_class") {
                    Surface(
                        color = SlateBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.testTag("csv_excluded_non_class_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.DoNotDisturbOn,
                                contentDescription = null,
                                tint = SlateMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "শ্রেণি নয় — ${bn(report.excludedNonClassCount.toString())}টি সারি বাদ (${report.excludedClassValues.joinToString(", ")})।",
                                fontSize = 11.sp,
                                color = SlateText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (report.customFieldLimitWarning) {
                item(key = "banner_custom_field_limit") {
                    Surface(
                        color = AmberBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AmberBorder)
                    ) {
                        Text(
                            "সতর্কতা: কাস্টম ফিল্ডের সর্বোচ্চ সীমা ৩০টি পূর্ণ হয়েছে — অতিরিক্ত নতুন কলাম স্কিপ হতে পারে।",
                            fontSize = 11.sp,
                            color = AmberNotice,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            val solverIssueRowCount = classScopedRows.count { constraintChecks[it.dataRowIndex]?.hasIssues == true }
            if (solverIssueRowCount > 0 && !focusMode) {
                item(key = "csv_solver_notice_strip") {
                    Surface(
                        color = AmberBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AmberBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("csv_solver_notice_strip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(14.dp))
                            Text(
                                "${bn(solverIssueRowCount.toString())}টি সারিতে হিসাব অমিল বা অস্পষ্ট লেখা ([?]) আছে — ১-ট্যাপ প্রস্তাবে ঠিক করুন।",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AmberNotice,
                                modifier = Modifier.weight(1f)
                            )
                            if (filter != CsvPreviewFilter.ISSUES) {
                                TextButton(
                                    onClick = { onFilterChange(CsvPreviewFilter.ISSUES) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.heightIn(min = 28.dp)
                                ) {
                                    Text("দেখুন", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                                }
                            }
                        }
                    }
                }
            }

            if (!focusMode) {
                item(key = "preview_list_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 1.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "প্রিভিউ (${bn(displayedRows.size.toString())} জন)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateMuted
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onMergeClipboard != null) {
                                Text(
                                    "+ আরও মার্জ",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldGrade,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { onMergeClipboard(null) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("csv_preview_merge_more_btn")
                                )
                            }
                            Text(
                                "নির্বাচিত: ${bn(selectedRowIndices.size.toString())} জন",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark
                            )
                        }
                    }
                }
            }

            if (viewMode == ReviewViewMode.TABLE && !focusMode && editableColumns.isNotEmpty() && displayedRows.isNotEmpty()) {
                item(key = "csv_table_header") {
                    CsvCompactTableHeaderRow(
                        editableColumns = editableColumns,
                        horizontalScrollState = tableHScroll,
                        tableZoom = tableZoom
                    )
                }
                items(displayedRows, key = { it.dataRowIndex }) { row ->
                    CsvCompactTableDataRow(
                        row = row,
                        selected = selectedRowIndices.contains(row.dataRowIndex),
                        skipDuplicates = skipDuplicates,
                        editableColumns = editableColumns,
                        horizontalScrollState = tableHScroll,
                        editMode = editMode,
                        tableZoom = tableZoom,
                        onToggle = { onToggleRow(row.dataRowIndex) },
                        onEditCell = onEditCell,
                        constraintCheck = constraintChecks[row.dataRowIndex]
                    )
                }
            } else {
                items(displayedRows, key = { it.dataRowIndex }) { row ->
                    if (onEditCell != null && editableColumns.isNotEmpty()) {
                        CompactCsvEditableRowCard(
                            row = row,
                            selected = selectedRowIndices.contains(row.dataRowIndex),
                            skipDuplicates = skipDuplicates,
                            editableColumns = editableColumns,
                            existingStudents = existingStudents,
                            sharedWorkingDaysByTerm = sharedWorkingDaysByTerm,
                            forceExpanded = focusMode,
                            editMode = editMode,
                            onToggle = { onToggleRow(row.dataRowIndex) },
                            onEditCell = onEditCell,
                            onEnableUpdatesForDuplicates = { onSkipDuplicatesChange(false) },
                            constraintCheck = constraintChecks[row.dataRowIndex]
                        )
                    } else {
                        CsvPreviewRowCard(
                            row = row,
                            selected = selectedRowIndices.contains(row.dataRowIndex),
                            skipDuplicates = skipDuplicates,
                            editMode = editMode,
                            onToggle = { onToggleRow(row.dataRowIndex) }
                        )
                    }
                }
            }
        }

            if (hasImpactBar) {
                CompactSaveImpactBar(
                    addedCount = impactAddedCount!!,
                    updatedCount = impactUpdatedCount!!,
                    skippedCount = impactSkippedCount!!
                )
            }
        }

        if (photoPages.isNotEmpty()) {
            ReviewPhotoCompareFloatingButton(
                isOpen = compareState.isOpen,
                photoCount = photoPages.size,
                onClick = { compareState.toggle() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .zIndex(20f)
                    .padding(end = 10.dp, bottom = if (hasImpactBar) 48.dp else 10.dp),
                testTag = "csv_photo_compare_fab"
            )
        }
    }
}

@Composable
private fun CsvPreviewRowCard(
    row: CsvValidatedRow,
    selected: Boolean,
    skipDuplicates: Boolean = false,
    editMode: Boolean = false,
    onToggle: () -> Unit
) {
    val isError = row.status == CsvRowStatus.ERROR
    val isExcluded = row.isExcludedNonClass
    val isDupBlocked = !isError && !isExcluded && (row.isDuplicateWithinCsv || (skipDuplicates && row.isDuplicateInExisting))
    val isInteractive = !isError && !isDupBlocked
    val bg = when {
        isExcluded -> SlateBg
        isDupBlocked -> SlateBg
        row.status == CsvRowStatus.ERROR -> RoseBg
        row.status == CsvRowStatus.WARNING -> AmberBg
        selected -> TealContainer.copy(alpha = 0.4f)
        else -> Color.White
    }
    val border = when {
        isExcluded || isDupBlocked -> SlateOutline
        row.status == CsvRowStatus.ERROR -> RoseDanger.copy(alpha = 0.4f)
        row.status == CsvRowStatus.WARNING -> if (selected) AmberNotice else AmberBorder
        selected -> TealPrimary
        else -> SlateOutline
    }
    val badgeText = when {
        isExcluded -> "বাদ"
        isDupBlocked -> "ডুপ্লিকেট"
        isError -> "ত্রুটি"
        row.isUpdate -> "হালনাগাদ"
        else -> "নতুন"
    }
    val badgeColor = when {
        isExcluded || isDupBlocked -> SlateMuted
        isError -> RoseDanger
        row.isUpdate -> TealPrimary
        else -> EmeraldGrade
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(if (isInteractive && selected) 1.5.dp else 1.dp, border),
        shape = RoundedCornerShape(9.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Checkbox(
                checked = isInteractive && selected,
                onCheckedChange = { if (editMode && isInteractive) onToggle() },
                enabled = editMode && isInteractive,
                modifier = Modifier
                    .size(28.dp)
                    .scale(0.85f)
                    .testTag("csv_row_check_${row.dataRowIndex}")
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val clsStr = row.resolvedClassLabel.ifBlank { row.resolvedCls?.let { classShortBn(it) } ?: "?" }
                    val rollStr = row.resolvedRoll?.let { "রোল ${bn(it.toString())}" } ?: "স্বয়ংক্রিয় রোল"
                    val nameStr = row.resolvedName.ifBlank { "(নাম নেই)" }
                    Text(
                        "$clsStr · $rollStr · $nameStr",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (row.isAutoCreatedClass) {
                            Surface(
                                color = TealContainer,
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    "নতুন শ্রেণি",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Surface(
                            color = badgeColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                badgeText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                if (row.parsedMarksCount > 0 || row.parsedFieldsPreview.isNotBlank()) {
                    val info = buildString {
                        if (row.parsedMarksCount > 0) append("${bn(row.parsedMarksCount.toString())}টি নম্বর · ")
                        append(row.parsedFieldsPreview)
                    }
                    Text(
                        info,
                        fontSize = 10.5.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (row.messages.isNotEmpty()) {
                    val msgIcon = when {
                        isExcluded -> Icons.Rounded.DoNotDisturbOn
                        isError -> Icons.Rounded.ErrorOutline
                        else -> Icons.Rounded.WarningAmber
                    }
                    val msgColor = when {
                        isExcluded -> SlateText
                        isError -> RoseDanger
                        else -> AmberNotice
                    }
                    row.messages.forEach { msg ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(msgIcon, contentDescription = null, tint = msgColor, modifier = Modifier.size(12.dp))
                            Text(msg, fontSize = 10.5.sp, color = msgColor)
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(12.dp))
                        Text("সারি ${bn(row.lineNumber.toString())} · বৈধ", fontSize = 10.sp, color = EmeraldGrade)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExcludedNonClassSummaryBanner(
    excludedGroups: List<ClassResolver.ExcludedNonClassGroup>
) {
    if (excludedGroups.isEmpty()) return
    val autoGroups = excludedGroups.filter { it.isAutoStatus }
    if (autoGroups.isEmpty()) return
    val totalAutoRows = autoGroups.sumOf { it.rowCount }
    val labels = autoGroups.joinToString(", ") { "${it.displayLabel} (${bn(it.rowCount.toString())})" }
    Surface(
        color = SlateBg,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("excluded_non_class_auto_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.DoNotDisturbOn,
                contentDescription = null,
                tint = SlateMuted,
                modifier = Modifier.size(16.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    "শ্রেণি নয় — ${bn(totalAutoRows.toString())}টি সারি স্বয়ংক্রিয়ভাবে বাদ",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateText
                )
                Text(
                    "মান: $labels — নতুন শ্রেণি হবে না ও ইমপোর্ট থেকে বাদ যাবে।",
                    fontSize = 10.sp,
                    color = SlateMuted
                )
            }
        }
    }
}

@Composable
internal fun UnregisteredClassesResolutionCard(
    detectedUnregisteredClasses: List<ClassResolver.DetectedUnregisteredClass>,
    settings: Settings,
    classOverrides: Map<String, ClassResolver.ClassOverride>,
    onClassOverridesChange: (Map<String, ClassResolver.ClassOverride>) -> Unit,
    tagPrefix: String
) {
    if (detectedUnregisteredClasses.isEmpty()) return
    val activeClasses = remember(settings.customClasses) { activeSchoolClasses(settings) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = TealSoft,
        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.Class, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp))
                Text(
                    "অ্যাপে না থাকা শ্রেণি / মান শনাক্ত (${bn(detectedUnregisteredClasses.size.toString())}টি)",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealDark
                )
            }

            detectedUnregisteredClasses.forEach { det ->
                val currentOv = classOverrides[det.canonicalKey]
                val isRejected = currentOv is ClassResolver.ClassOverride.Reject
                val mappedId = (currentOv as? ClassResolver.ClassOverride.MapToExisting)?.classId
                val customOv = currentOv as? ClassResolver.ClassOverride.CreateCustom
                val displayName = customOv?.nameBn ?: det.suggestedNameBn
                val displayShort = customOv?.shortBn ?: det.suggestedShortBn
                val displayTier = customOv?.syllabusTier ?: det.suggestedTier
                var mapMenuOpen by remember(det.canonicalKey) { mutableStateOf(false) }

                Surface(
                    color = if (isRejected) SlateBg else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isRejected) RoseDanger.copy(alpha = 0.35f) else SlateOutline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isRejected) "$displayName (বাদ)" else displayName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isRejected) SlateMuted else TealDark
                                )
                                Text(
                                    "${det.rawVariants.joinToString(", ")} (${bn(det.rowCount.toString())} সারি)",
                                    fontSize = 10.sp,
                                    color = SlateMuted
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        val next = classOverrides.toMutableMap()
                                        if (isRejected) {
                                            next.remove(det.canonicalKey)
                                        } else {
                                            next[det.canonicalKey] = ClassResolver.ClassOverride.Reject
                                        }
                                        onClassOverridesChange(next)
                                    },
                                    color = if (isRejected) RoseBg else SlateBg,
                                    shape = RoundedCornerShape(7.dp),
                                    border = BorderStroke(1.dp, if (isRejected) RoseDanger else SlateOutline),
                                    modifier = Modifier.testTag("${tagPrefix}_class_reject_btn_${det.canonicalKey}")
                                ) {
                                    Text(
                                        if (isRejected) "বাদ হয়েছে" else "✕ বাদ",
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isRejected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isRejected) RoseDanger else SlateText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }

                                Box {
                                    Surface(
                                        onClick = { mapMenuOpen = true },
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(7.dp),
                                        border = BorderStroke(1.dp, SlateOutline),
                                        modifier = Modifier.testTag("${tagPrefix}_class_override_btn_${det.canonicalKey}")
                                    ) {
                                        val modeLabel = when {
                                            isRejected -> "বাদ ▾"
                                            mappedId != null -> {
                                                val target = activeClasses.find { it.id == mappedId }
                                                "মিলান: ${target?.shortBn ?: mappedId} ▾"
                                            }
                                            else -> "+ নতুন শ্রেণি ▾"
                                        }
                                        Text(
                                            modeLabel,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TealDark,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = mapMenuOpen,
                                        onDismissRequest = { mapMenuOpen = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "+ নতুন শ্রেণি হিসেবে তৈরি করুন ($displayName)",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            onClick = {
                                                val next = classOverrides.toMutableMap()
                                                next[det.canonicalKey] = ClassResolver.ClassOverride.CreateCustom(
                                                    nameBn = displayName,
                                                    shortBn = displayShort,
                                                    syllabusTier = displayTier
                                                )
                                                onClassOverridesChange(next)
                                                mapMenuOpen = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "✕ শ্রেণি নয় — বাদ দিন (ইমপোর্ট হবে না)",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = RoseDanger
                                                )
                                            },
                                            onClick = {
                                                val next = classOverrides.toMutableMap()
                                                next[det.canonicalKey] = ClassResolver.ClassOverride.Reject
                                                onClassOverridesChange(next)
                                                mapMenuOpen = false
                                            }
                                        )
                                        HorizontalDivider()
                                        activeClasses.forEach { existingCls ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        "বিদ্যমান শ্রেণি: ${existingCls.nameBn} (${existingCls.shortBn})",
                                                        fontSize = 12.sp
                                                    )
                                                },
                                                onClick = {
                                                    val next = classOverrides.toMutableMap()
                                                    next[det.canonicalKey] = ClassResolver.ClassOverride.MapToExisting(existingCls.id)
                                                    onClassOverridesChange(next)
                                                    mapMenuOpen = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isRejected) {
                            Text(
                                "শ্রেণি হিসেবে যুক্ত হবে না — এই মান থাকা ${bn(det.rowCount.toString())}টি সারি ইমপোর্ট থেকে বাদ যাবে।",
                                fontSize = 11.sp,
                                color = RoseDanger,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else if (mappedId == null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = displayShort,
                                    onValueChange = { sVal ->
                                        val next = classOverrides.toMutableMap()
                                        next[det.canonicalKey] = ClassResolver.ClassOverride.CreateCustom(
                                            nameBn = displayName,
                                            shortBn = sVal.take(12),
                                            syllabusTier = displayTier
                                        )
                                        onClassOverridesChange(next)
                                    },
                                    label = { Text("সংক্ষিপ্ত নাম", fontSize = 10.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { nVal ->
                                        val next = classOverrides.toMutableMap()
                                        next[det.canonicalKey] = ClassResolver.ClassOverride.CreateCustom(
                                            nameBn = nVal.take(40),
                                            shortBn = displayShort,
                                            syllabusTier = displayTier
                                        )
                                        onClassOverridesChange(next)
                                    },
                                    label = { Text("পূর্ণ নাম", fontSize = 10.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = displayTier <= 2,
                                    onClick = {
                                        val next = classOverrides.toMutableMap()
                                        next[det.canonicalKey] = ClassResolver.ClassOverride.CreateCustom(
                                            nameBn = displayName,
                                            shortBn = displayShort,
                                            syllabusTier = 1
                                        )
                                        onClassOverridesChange(next)
                                    },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(displayTier <= 2),
                                    label = { Text("১ম–২য় ধরন (সমন্বিত)", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = displayTier > 2,
                                    onClick = {
                                        val next = classOverrides.toMutableMap()
                                        next[det.canonicalKey] = ClassResolver.ClassOverride.CreateCustom(
                                            nameBn = displayName,
                                            shortBn = displayShort,
                                            syllabusTier = 3
                                        )
                                        onClassOverridesChange(next)
                                    },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(displayTier > 2),
                                    label = { Text("৩য়–৫ম ধরন (বিজ্ঞান/বাওবি)", fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

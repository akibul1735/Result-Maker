package com.kgps.result

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.ceil
import kotlin.math.max

data class TemplateRuntimeContext(
    val settings: Settings,
    val resolvedYearText: String,
    val students: List<Student>,
    val attendanceSummary: AttendanceMonthReportSummary? = null,
    val surveyChildren: List<SurveyChildRecord> = emptyList(),
    val surveyHouseholds: List<SurveyHousehold> = emptyList(),
    val headTeacherName: String = "",
    val headTeacherTitle: String = "প্রধান শিক্ষক",
    val todayFormattedRaw: String = "",
    val allowedClassIds: List<Int>? = null
)

data class TemplateResolvedRow(
    val index: Int,
    val cells: List<String>,
    val rowKey: String = "row_$index",
    val isCustom: Boolean = false,
    val isExcluded: Boolean = false,
    val hasManualOverride: Boolean = false,
    val previewLabel: String = ""
)

data class InlineRichRun(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false
)

data class TemplatePageSlice(
    val pageIndex: Int,
    val totalPages: Int,
    val rowStart: Int,
    val rowEndExclusive: Int,
    val includeHeader: Boolean,
    val includeTotals: Boolean,
    val includeClosingAndSignatures: Boolean,
    val introBlockStart: Int = 0,
    val introBlockEndExclusive: Int = Int.MAX_VALUE
)

data class TemplateDocumentSpec(
    val template: SavedTemplate,
    val pageWidthPt: Int,
    val pageHeightPt: Int,
    val resolvedYearDisplay: String,
    val headerLines: List<TemplateHeaderLine>,
    val titleLines: List<TemplateHeaderLine>,
    val metaRows: List<TemplateMetaRow>,
    val introBlocks: List<TemplateTextBlock>,
    val columns: List<TemplateColumnDef>,
    val headerGroups: List<TemplateColumnGroup>,
    val rows: List<TemplateResolvedRow>,
    val totalCells: List<String>,
    val closingBlocks: List<TemplateTextBlock>,
    val signatureSlots: List<TemplateSignatureSlot>,
    val footerLeft: String,
    val footerCenter: String,
    val footerRight: String,
    val bnFontId: String,
    val enFontId: String,
    val pages: List<TemplatePageSlice>,
    val mappedColumnCount: Int,
    val unmappedColumnCount: Int,
    val allRows: List<TemplateResolvedRow> = rows,
    val hiddenColumnCount: Int = 0,
    val excludedRowCount: Int = 0,
    val effectiveTotalLabelSpan: Int = template.totalLabelSpan.coerceIn(1, columns.size.coerceAtLeast(1)),
    val resolvedPlaceholders: Map<String, String> = emptyMap(),
    val autoPlaceholders: Map<String, String> = emptyMap(),
    val missingTokens: Set<String> = emptySet(),
    val usedTokens: Set<String> = emptySet(),
    val rowHeights: List<Float> = emptyList(),
    val headerLevelCount: Int = 0,
    val bodyMerges: List<TemplateCellMerge> = emptyList(),
    val extraSections: List<TemplateExtraSection> = emptyList()
)

object TemplateMakerPlanner {

    const val START_ROW_ANCHOR = "__START__"

    fun cellOverrideKey(rowKey: String, colId: String): String = "$rowKey::$colId"

    fun customRowKey(customRowId: String): String = "custom:$customRowId"

    fun termDisplayName(term: Int): String = when (term) {
        1 -> "প্রথম প্রান্তিক মূল্যায়ন"
        2 -> "দ্বিতীয় প্রান্তিক মূল্যায়ন"
        3 -> "তৃতীয় প্রান্তিক মূল্যায়ন"
        0 -> "বার্ষিক চূড়ান্ত মূল্যায়ন"
        else -> "পরীক্ষার ফলাফল"
    }

    fun sourceTermFor(term: Int): ResultSummaryDataSourceTerm = when (term) {
        1 -> ResultSummaryDataSourceTerm.TERM_1
        2 -> ResultSummaryDataSourceTerm.TERM_2
        3 -> ResultSummaryDataSourceTerm.TERM_3
        0 -> ResultSummaryDataSourceTerm.ANNUAL
        else -> ResultSummaryDataSourceTerm.TERM_3
    }

    fun buildDocumentSpec(
        template: SavedTemplate,
        runtime: TemplateRuntimeContext
    ): TemplateDocumentSpec {
        val mode = template.numeralMode
        val settings = runtime.settings
        val rawYear = runtime.resolvedYearText.trim().ifBlank { settings.year.trim() }.ifBlank { "২০২৬" }
        val yearDisplay = ResultSummaryPlanner.formatDigits(rawYear, mode)
        val orderedClasses = ResultSummaryPlanner.orderedClassIds(settings, runtime.allowedClassIds)
        val allowedSet = orderedClasses.toSet()
        val scopedStudents = runtime.students
            .filter { it.cls in allowedSet }
            .filter { template.selectedClassId == null || it.cls == template.selectedClassId }
            .sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll }, { it.name }))

        val rankedByStudentId = hashMapOf<String, RankedStudentResult>()
        val evalByClass = scopedStudents.groupBy { it.cls }
        evalByClass.forEach { (_, clsStudents) ->
            ResultRulesEngine.rankClassStudents(
                classStudents = clsStudents,
                rules = settings.resultRules,
                scopedTerm = template.selectedTerm.coerceIn(0, 3),
                settings = settings
            ).forEach { rankedByStudentId[it.student.id] = it }
        }

        val summaryRows = orderedClasses.map { cls ->
            ResultSummaryPlanner.fetchRowForClass(
                classId = cls,
                students = runtime.students,
                settings = settings,
                sourceTerm = sourceTermFor(template.selectedTerm),
                included = true
            )
        }
        val summaryTotals = summaryRows.fold(intArrayOf(0, 0, 0, 0)) { acc, r ->
            val t = ResultSummaryPlanner.parseNonNegativeInt(r.totalText) ?: 0
            val a = ResultSummaryPlanner.parseNonNegativeInt(r.appearedText) ?: 0
            val p = ResultSummaryPlanner.parseNonNegativeInt(r.passedText) ?: 0
            val f = (a - p).coerceAtLeast(0)
            acc[0] += t
            acc[1] += a
            acc[2] += p
            acc[3] += f
            acc
        }

        val namedScopedStudents = scopedStudents.namedStudents()
        val boysCount = namedScopedStudents.count { StudentGender.fromRaw(it.x[X_KEY_GENDER]) == StudentGender.BOY }
        val girlsCount = namedScopedStudents.count { StudentGender.fromRaw(it.x[X_KEY_GENDER]) == StudentGender.GIRL }
        val classTeacher = template.selectedClassId?.let { settings.teachers[it].orEmpty().trim() }.orEmpty()
        val classTeacherMobile = template.selectedClassId?.let { settings.teacherMobiles[it].orEmpty().trim() }.orEmpty()
        val monthLabel = runtime.attendanceSummary?.monthTitleBn?.ifBlank {
            if (template.attendanceMonth in 1..12) returnMonthNameBn(template.attendanceMonth) else ""
        }.orEmpty()
        val workingDaysText = runtime.attendanceSummary?.workingDays?.takeIf { it > 0 }?.let {
            ResultSummaryPlanner.formatDigits(it.toString(), mode)
        }.orEmpty()

        val termSafe = template.selectedTerm.coerceIn(0, 3)
        val selectedStudent = template.selectedStudentId.takeIf { it.isNotBlank() }?.let { sid ->
            runtime.students.firstOrNull { it.id == sid }
        }
        val selectedStudentRanked = selectedStudent?.let { st ->
            rankedByStudentId[st.id] ?: ResultRulesEngine.rankClassStudents(
                classStudents = runtime.students.filter { it.cls == st.cls },
                rules = settings.resultRules,
                scopedTerm = termSafe,
                settings = settings
            ).firstOrNull { it.student.id == st.id }
        }
        val selectedSurveyChild = template.selectedSurveyChildId.takeIf { it.isNotBlank() }?.let { cid ->
            runtime.surveyChildren.firstOrNull { it.id == cid }
        }
        val selectedSurveyHousehold = selectedSurveyChild?.let { ch ->
            runtime.surveyHouseholds.firstOrNull { it.id == ch.householdId }
        }

        val autoPlaceholders = linkedMapOf(
            "school_name" to settings.school.trim().ifBlank { "সরকারি প্রাথমিক বিদ্যালয়" },
            "school_address" to settings.schoolAddress.trim(),
            "year" to yearDisplay,
            "today" to ResultSummaryPlanner.formatDigits(runtime.todayFormattedRaw.trim(), mode),
            "class_name" to (template.selectedClassId?.let { classNameBn(it, settings) } ?: "সকল শ্রেণি"),
            "class_short" to (template.selectedClassId?.let { classShortBn(it, settings) } ?: "সকল"),
            "class_teacher" to classTeacher,
            "class_teacher_mobile" to ResultSummaryPlanner.formatDigits(classTeacherMobile, mode),
            "exam_name" to termDisplayName(template.selectedTerm),
            "month_name" to monthLabel,
            "head_name" to runtime.headTeacherName.trim(),
            "head_title" to runtime.headTeacherTitle.trim().ifBlank { "প্রধান শিক্ষক" },
            "total_students" to ResultSummaryPlanner.formatDigits(namedScopedStudents.size.toString(), mode),
            "total_boys" to ResultSummaryPlanner.formatDigits(boysCount.toString(), mode),
            "total_girls" to ResultSummaryPlanner.formatDigits(girlsCount.toString(), mode),
            "total_appeared" to ResultSummaryPlanner.formatDigits(summaryTotals[1].toString(), mode),
            "total_passed" to ResultSummaryPlanner.formatDigits(summaryTotals[2].toString(), mode),
            "total_failed" to ResultSummaryPlanner.formatDigits(summaryTotals[3].toString(), mode),
            "overall_pass_rate" to ResultSummaryPlanner.formatRate(
                summaryTotals[2].takeIf { summaryTotals[1] > 0 },
                summaryTotals[1].takeIf { it > 0 },
                mode,
                ResultSummaryRatePrecision.INTEGER
            ),
            "working_days" to workingDaysText
        )

        if (selectedStudent != null) {
            fun stVal(key: String) = resolveStudentField(1, selectedStudent, selectedStudentRanked, key, termSafe, settings, mode)
            autoPlaceholders["student_name"] = stVal("name")
            autoPlaceholders["student_father"] = stVal("father")
            autoPlaceholders["student_mother"] = stVal("mother")
            autoPlaceholders["student_guardian"] = stVal("guardian")
            autoPlaceholders["student_roll"] = stVal("roll")
            autoPlaceholders["student_class"] = stVal("class_name")
            autoPlaceholders["student_class_short"] = stVal("class_short")
            autoPlaceholders["student_dob"] = stVal("dob")
            autoPlaceholders["student_gender"] = stVal("gender")
            autoPlaceholders["student_religion"] = stVal("religion")
            autoPlaceholders["student_mobile"] = stVal("mobile")
            autoPlaceholders["student_village"] = stVal("village")
            autoPlaceholders["student_post"] = stVal("post")
            autoPlaceholders["student_union"] = stVal("union")
            autoPlaceholders["student_upazila"] = stVal("upazila")
            autoPlaceholders["student_district"] = stVal("district")
            autoPlaceholders["student_address"] = stVal("full_address")
            autoPlaceholders["student_email"] = stVal("email")
            autoPlaceholders["student_admission_date"] = stVal("admission_date")
            autoPlaceholders["student_result"] = stVal("result_status")
            autoPlaceholders["student_grade"] = stVal("grade")
            autoPlaceholders["student_total_marks"] = stVal("total_marks")
            autoPlaceholders["student_max_marks"] = stVal("max_marks")
            autoPlaceholders["student_pct"] = stVal("percentage")
            autoPlaceholders["student_merit_rank"] = stVal("merit_rank")
            autoPlaceholders["student_attendance_pct"] = stVal("attendance_pct")
            autoPlaceholders["student_present_days"] = stVal("present_days")
            autoPlaceholders["student_working_days"] = stVal("working_days")
            autoPlaceholders["student_remark"] = stVal("remark")
            settings.customFields.forEach { cf ->
                if (cf.key.isNotBlank()) autoPlaceholders["custom:${cf.key}"] = stVal("custom:${cf.key}")
            }
            subjectsFor(selectedStudent.cls, selectedStudent.religion, settings).forEach { sub ->
                autoPlaceholders["sub:${sub.key}"] = stVal("sub:${sub.key}")
            }
        }

        if (selectedSurveyChild != null) {
            fun svVal(key: String) = resolveSurveyField(1, selectedSurveyChild, selectedSurveyHousehold, key, mode)
            autoPlaceholders["survey_name"] = svVal("name")
            autoPlaceholders["survey_father"] = svVal("father")
            autoPlaceholders["survey_mother"] = svVal("mother")
            autoPlaceholders["survey_dob"] = svVal("dob")
            autoPlaceholders["survey_birth_reg"] = svVal("birth_reg_no")
            autoPlaceholders["survey_house_no"] = svVal("house_no")
            autoPlaceholders["survey_gender"] = svVal("gender")
            autoPlaceholders["survey_religion"] = svVal("religion")
            autoPlaceholders["survey_village"] = svVal("village")
            autoPlaceholders["survey_mobile"] = svVal("mobile")
            val addr = listOf(
                selectedSurveyChild.village.ifBlank { selectedSurveyHousehold?.village.orEmpty() },
                selectedSurveyChild.post,
                selectedSurveyChild.union.ifBlank { selectedSurveyHousehold?.union.orEmpty() },
                selectedSurveyChild.upazila.ifBlank { selectedSurveyHousehold?.upazila.orEmpty() },
                selectedSurveyChild.district.ifBlank { selectedSurveyHousehold?.district.orEmpty() }
            ).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
            autoPlaceholders["survey_address"] = ResultSummaryPlanner.formatDigits(addr, mode)
        }

        val allPlaceholderKeys = linkedSetOf<String>().apply {
            addAll(TemplateFieldCatalog.ALL_TOKENS.mapNotNull { if (it.group != null) it.key else null })
            addAll(autoPlaceholders.keys)
            addAll(template.fetchedFieldOverrides.keys)
            addAll(template.detectedSamples.keys.map { TemplateMakerDataBindings.canonicalTokenKey(it) })
        }
        val placeholders = linkedMapOf<String, String>()
        allPlaceholderKeys.forEach { key ->
            val grp = TemplateFieldCatalog.tokenGroup(key)
            val isEnabled = grp == null || template.isFetchGroupEnabled(grp)
            placeholders[key] = when {
                template.fetchedFieldOverrides.containsKey(key) -> template.fetchedFieldOverrides[key].orEmpty()
                isEnabled -> autoPlaceholders[key].orEmpty()
                else -> template.detectedSamples[key].orEmpty()
            }
        }

        val usedTokens = linkedSetOf<String>()
        val missingTokens = linkedSetOf<String>()
        fun resolveText(raw: String, preservePageTokens: Boolean = false): String =
            TemplateMakerDataBindings.resolvePlaceholders(
                raw = raw,
                values = placeholders,
                preservePageTokens = preservePageTokens,
                onTokenSeen = { usedTokens.add(it) },
                onMissing = { key ->
                    if (!template.fetchedFieldOverrides.containsKey(key)) {
                        missingTokens.add(key)
                    }
                }
            )

        val allSafeColumns = template.columns.take(24).ifEmpty {
            listOf(
                TemplateColumnDef("c1", "ক্রমিক", 0.6f, "serial"),
                TemplateColumnDef("c2", "বিবরণ", 2.0f, "", TemplateAlign.LEFT),
                TemplateColumnDef("c3", "মন্তব্য", 1.2f, "")
            )
        }
        val rawVisibleIndices = allSafeColumns.indices.filter { allSafeColumns[it].visible }
        val visibleIndices = rawVisibleIndices.ifEmpty { listOf(0) }
        val hiddenColCount = (allSafeColumns.size - visibleIndices.size).coerceAtLeast(0)
        val safeColumns = visibleIndices.map { allSafeColumns[it] }
        val origToVisible = HashMap<Int, Int>(visibleIndices.size).apply {
            visibleIndices.forEachIndexed { visIdx, origIdx -> put(origIdx, visIdx) }
        }
        val remappedGroups = template.headerGroups.mapNotNull { g ->
            if (g.label.isBlank() || g.span < 2) return@mapNotNull null
            val mapped = (g.startCol until (g.startCol + g.span)).mapNotNull { origToVisible[it] }
            if (mapped.size < 2) return@mapNotNull null
            TemplateColumnGroup(g.label, mapped.first(), mapped.size, level = g.level.coerceIn(0, 2))
        }
        val safeGroups = sanitizeHeaderGroups(remappedGroups, safeColumns.size)
        val headerLevelCount = if (safeGroups.isEmpty()) 0 else (safeGroups.maxOf { it.level } + 1).coerceIn(1, 3)
        val origSpan = template.totalLabelSpan.coerceIn(1, allSafeColumns.size)
        val effectiveSpan = (0 until origSpan).count { origToVisible.containsKey(it) }
            .coerceIn(1, safeColumns.size.coerceAtLeast(1))

        val baseRows = buildDataRows(
            template = template,
            columns = safeColumns,
            settings = settings,
            scopedStudents = scopedStudents,
            allStudents = runtime.students,
            orderedClasses = orderedClasses,
            rankedByStudentId = rankedByStudentId,
            summaryRows = summaryRows,
            attendanceSummary = runtime.attendanceSummary,
            surveyChildren = runtime.surveyChildren,
            surveyHouseholds = runtime.surveyHouseholds,
            mode = mode,
            resolveText = { raw -> resolveText(raw) }
        )

        val combined = baseRows.toMutableList()
        if (template.showTable && template.customRows.isNotEmpty()) {
            var startInsertIdx = 0
            template.customRows.forEach { cr ->
                val item = InternalRow(
                    rowKey = customRowKey(cr.id),
                    isCustom = true,
                    baseCells = List(safeColumns.size) { "" },
                    customCells = cr.cells
                )
                val anchor = cr.insertAfterRowKey
                when {
                    anchor == START_ROW_ANCHOR -> {
                        combined.add(startInsertIdx.coerceIn(0, combined.size), item)
                        startInsertIdx++
                    }
                    anchor != null -> {
                        val pos = combined.indexOfFirst { it.rowKey == anchor }
                        if (pos >= 0) combined.add(pos + 1, item) else combined.add(item)
                    }
                    else -> combined.add(item)
                }
            }
        }

        val allowLegacyIndexKey = template.excludedRowKeys.isEmpty() && template.customRows.isEmpty()
        val allResolvedRows = ArrayList<TemplateResolvedRow>(combined.size)
        val resolvedRows = ArrayList<TemplateResolvedRow>(combined.size)
        var visibleSerial = 0

        combined.forEachIndexed { rawIdx, ir ->
            val excluded = ir.rowKey in template.excludedRowKeys
            if (!excluded) visibleSerial++
            val visIdx = if (!excluded) visibleSerial - 1 else -1
            var anyOverride = false

            val finalCells = safeColumns.mapIndexed { cIdx, col ->
                val isSerial = col.fieldKey == "serial"
                val isBlankField = col.fieldKey.isBlank() || col.fieldKey == "blank"
                val resolvedDefault = if (col.defaultValue.isNotBlank()) {
                    resolveText(col.defaultValue)
                } else ""

                if (ir.isCustom) {
                    val customVal = ir.customCells[col.id]
                    when {
                        customVal != null -> customVal
                        isSerial && !excluded -> ResultSummaryPlanner.formatDigits(visibleSerial.toString(), mode)
                        isSerial -> ""
                        else -> resolvedDefault
                    }
                } else {
                    val rawBase = ir.baseCells.getOrNull(cIdx).orEmpty()
                    val autoVal = when {
                        isSerial && !excluded -> ResultSummaryPlanner.formatDigits(visibleSerial.toString(), mode)
                        isSerial -> ""
                        isBlankField && rawBase.isBlank() && resolvedDefault.isNotEmpty() -> resolvedDefault
                        else -> rawBase
                    }
                    val stableKey = cellOverrideKey(ir.rowKey, col.id)
                    val stableOv = template.cellOverrides[stableKey]
                    val legacyOv = if (stableOv == null && allowLegacyIndexKey && visIdx >= 0) {
                        template.cellOverrides["${visIdx}_${col.id}"]
                    } else null
                    val ov = stableOv ?: legacyOv
                    if (ov != null) {
                        anyOverride = true
                        ov
                    } else autoVal
                }
            }

            val previewParts = safeColumns.mapIndexedNotNull { cIdx, col ->
                if (col.fieldKey == "serial") return@mapIndexedNotNull null
                finalCells.getOrNull(cIdx)?.trim()?.takeIf { it.isNotEmpty() }
            }.take(2)
            val previewLabel = previewParts.joinToString(" · ").ifBlank {
                if (ir.isCustom) "নতুন সারি" else "সারি ${ResultSummaryPlanner.formatDigits((rawIdx + 1).toString(), mode)}"
            }

            val rowObj = TemplateResolvedRow(
                index = if (!excluded) visIdx else rawIdx,
                cells = finalCells,
                rowKey = ir.rowKey,
                isCustom = ir.isCustom,
                isExcluded = excluded,
                hasManualOverride = anyOverride,
                previewLabel = previewLabel
            )
            allResolvedRows.add(rowObj)
            if (!excluded) resolvedRows.add(rowObj)
        }
        val excludedRowCount = allResolvedRows.size - resolvedRows.size

        val totalCells = if (template.showTable && template.showTotalRow) {
            computeTotalRow(template, safeColumns, resolvedRows, summaryTotals, mode)
        } else {
            emptyList()
        }

        val headerLines = template.headerLines.map { it.copy(text = resolveText(it.text)) }
        val titleLines = template.titleLines.map { it.copy(text = resolveText(it.text)) }
        val metaRows = template.metaRows.map { row ->
            row.copy(items = row.items.map { item ->
                item.copy(
                    label = resolveText(item.label),
                    valueTemplate = resolveText(item.valueTemplate)
                )
            })
        }
        val introBlocks = template.introBlocks.map { it.copy(text = resolveText(it.text)) }
        val closingBlocks = template.closingBlocks.map { it.copy(text = resolveText(it.text)) }
        val signatureSlots = template.signatureSlots.map { slot ->
            slot.copy(
                title = resolveText(slot.title),
                subtitleLines = slot.subtitleLines
                    .map { resolveText(it).trim() }
                    .filter { it.isNotEmpty() },
                dateText = resolveText(slot.dateText)
            )
        }

        val resolvedExtraSections = template.extraSections.map { sec ->
            sec.copy(
                title = resolveText(sec.title),
                bodyText = resolveText(sec.bodyText),
                items = sec.items.map { resolveText(it) },
                rows = sec.rows.map { r -> r.map { resolveText(it) } }
            )
        }
        val safeBodyMerges = sanitizeBodyMerges(template.tableBodyMerges, resolvedRows.size, safeColumns.size)

        val resolvedFooterLeft = resolveText(template.footerLeft, preservePageTokens = true)
        val resolvedFooterCenter = resolveText(template.footerCenter, preservePageTokens = true)
        val resolvedFooterRight = resolveText(template.footerRight, preservePageTokens = true)
        val hasFooterText = template.showFooter && (
            resolvedFooterLeft.isNotBlank() || resolvedFooterCenter.isNotBlank() || resolvedFooterRight.isNotBlank()
        )

        val computedRowHeights = computeRowHeights(template, safeColumns, resolvedRows, safeBodyMerges)

        val pages = paginate(
            template = template,
            headerLines = headerLines,
            titleLines = titleLines,
            metaRows = metaRows,
            introBlocks = introBlocks,
            hasHeaderGroups = safeGroups.isNotEmpty(),
            headerLevelCount = headerLevelCount,
            rowCount = if (template.showTable) resolvedRows.size else 0,
            rowHeights = computedRowHeights,
            closingBlocks = closingBlocks,
            signatureSlots = signatureSlots,
            extraSections = resolvedExtraSections,
            hasFooterText = hasFooterText
        )

        val nonSerialCols = safeColumns.filterNot { it.fieldKey == "serial" }
        val mappedCount = nonSerialCols.count { TemplateFieldCatalog.isKnownAutoMappedKey(it.fieldKey) }
        val unmappedCount = (nonSerialCols.size - mappedCount).coerceAtLeast(0)

        return TemplateDocumentSpec(
            template = template,
            pageWidthPt = template.pageWidthPt,
            pageHeightPt = template.pageHeightPt,
            resolvedYearDisplay = yearDisplay,
            headerLines = headerLines,
            titleLines = titleLines,
            metaRows = metaRows,
            introBlocks = introBlocks,
            columns = safeColumns,
            headerGroups = safeGroups,
            rows = resolvedRows,
            totalCells = totalCells,
            closingBlocks = closingBlocks,
            signatureSlots = signatureSlots,
            footerLeft = resolvedFooterLeft,
            footerCenter = resolvedFooterCenter,
            footerRight = resolvedFooterRight,
            bnFontId = template.bnFontId.ifBlank { settings.pdfFont.ifBlank { "noto_serif" } },
            enFontId = template.enFontId.ifBlank { settings.pdfEnglishFont.ifBlank { "times_new_roman" } },
            pages = pages,
            mappedColumnCount = mappedCount,
            unmappedColumnCount = unmappedCount,
            allRows = allResolvedRows,
            hiddenColumnCount = hiddenColCount,
            excludedRowCount = excludedRowCount,
            effectiveTotalLabelSpan = effectiveSpan,
            resolvedPlaceholders = placeholders,
            autoPlaceholders = autoPlaceholders,
            missingTokens = missingTokens,
            usedTokens = usedTokens,
            rowHeights = computedRowHeights,
            headerLevelCount = headerLevelCount,
            bodyMerges = safeBodyMerges,
            extraSections = resolvedExtraSections
        )
    }

    fun resolvePlaceholders(
        raw: String,
        values: Map<String, String>,
        preservePageTokens: Boolean = false
    ): String = TemplateMakerDataBindings.resolvePlaceholders(raw, values, preservePageTokens)

    fun parseInlineRichRuns(text: String): List<InlineRichRun> {
        if (text.isEmpty()) return emptyList()
        val out = mutableListOf<InlineRichRun>()
        val buf = StringBuilder()
        var i = 0
        fun flush(bold: Boolean = false, italic: Boolean = false, underline: Boolean = false) {
            if (buf.isNotEmpty()) {
                out.add(InlineRichRun(buf.toString(), bold = bold, italic = italic, underline = underline))
                buf.setLength(0)
            }
        }
        while (i < text.length) {
            when {
                text.startsWith("**", i) -> {
                    val close = text.indexOf("**", i + 2)
                    if (close > i + 2) {
                        flush()
                        out.add(InlineRichRun(text.substring(i + 2, close), bold = true))
                        i = close + 2
                    } else {
                        buf.append("**")
                        i += 2
                    }
                }
                text.startsWith("__", i) -> {
                    val close = text.indexOf("__", i + 2)
                    if (close > i + 2) {
                        flush()
                        out.add(InlineRichRun(text.substring(i + 2, close), underline = true))
                        i = close + 2
                    } else {
                        buf.append("__")
                        i += 2
                    }
                }
                text[i] == '*' && !text.startsWith("**", i) -> {
                    val close = text.indexOf('*', i + 1)
                    if (close > i + 1) {
                        flush()
                        out.add(InlineRichRun(text.substring(i + 1, close), italic = true))
                        i = close + 1
                    } else {
                        buf.append('*')
                        i += 1
                    }
                }
                else -> {
                    buf.append(text[i])
                    i += 1
                }
            }
        }
        flush()
        return out
    }

    fun stripInlineMarkup(text: String): String =
        if (!text.contains('*') && !text.contains("__")) text
        else parseInlineRichRuns(text).joinToString("") { it.text }

    internal fun estimateTextWidthPt(text: String, fontPt: Float): Float {
        if (text.isEmpty()) return 0f
        var units = 0f
        for (ch in text) {
            units += when {
                ch == ' ' -> 0.28f
                ch in '\u09BE'..'\u09CD' || ch == '\u09D7' || ch == '\u09BC' || ch == '\u0981' || ch == '\u0982' -> 0.18f
                ch in '\u0980'..'\u09FF' -> 0.72f
                ch in 'A'..'Z' -> 0.62f
                ch in 'a'..'z' || ch in '0'..'9' -> 0.50f
                else -> 0.42f
            }
        }
        return units * fontPt
    }

    internal fun estimateWrappedLines(text: String, availWidthPt: Float, fontPt: Float, firstLineIndentPt: Float = 0f): Int {
        if (text.isBlank()) return 1
        val safeAvail = availWidthPt.coerceAtLeast(24f)
        return text.split("\n").sumOf { para ->
            if (para.isBlank()) {
                1
            } else {
                val words = para.split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (words.isEmpty()) 1
                else {
                    var lines = 1
                    var curW = firstLineIndentPt.coerceAtLeast(0f)
                    val spaceW = fontPt * 0.28f
                    words.forEach { word ->
                        val w = estimateTextWidthPt(word, fontPt)
                        if (curW > firstLineIndentPt && curW + spaceW + w > safeAvail) {
                            lines++
                            curW = w
                        } else if (curW == 0f || (lines == 1 && curW == firstLineIndentPt)) {
                            curW += w
                        } else {
                            curW += spaceW + w
                        }
                        if (w > safeAvail) {
                            lines += ((w / safeAvail).toInt()).coerceAtLeast(0)
                        }
                    }
                    lines.coerceAtLeast(1)
                }
            }
        }.coerceIn(1, 60)
    }

    fun sanitizeHeaderGroups(groups: List<TemplateColumnGroup>, colCount: Int): List<TemplateColumnGroup> {
        if (groups.isEmpty() || colCount <= 1) return emptyList()
        val out = mutableListOf<TemplateColumnGroup>()
        val byLevel = groups.groupBy { it.level.coerceIn(0, 2) }
        byLevel.keys.sorted().forEach { lvl ->
            val used = BooleanArray(colCount)
            byLevel[lvl].orEmpty().sortedBy { it.startCol }.forEach { g ->
                val label = g.label.trim()
                if (label.isEmpty() || g.span < 2) return@forEach
                val start = g.startCol
                val end = start + g.span - 1
                if (start < 0 || end >= colCount) return@forEach
                if ((start..end).any { used[it] }) return@forEach
                (start..end).forEach { used[it] = true }
                out.add(TemplateColumnGroup(label, start, g.span, level = lvl))
            }
        }
        return out
    }

    fun sanitizeBodyMerges(
        merges: List<TemplateCellMerge>,
        rowCount: Int,
        colCount: Int
    ): List<TemplateCellMerge> {
        if (merges.isEmpty() || rowCount <= 0 || colCount <= 0) return emptyList()
        val occupied = Array(rowCount) { BooleanArray(colCount) }
        val out = mutableListOf<TemplateCellMerge>()
        merges.sortedWith(compareBy({ it.rowIdx }, { it.colIdx })).forEach { m ->
            if (m.rowIdx !in 0 until rowCount || m.colIdx !in 0 until colCount) return@forEach
            val rSpan = m.rowSpan.coerceIn(1, rowCount - m.rowIdx)
            val cSpan = m.colSpan.coerceIn(1, colCount - m.colIdx)
            if (rSpan == 1 && cSpan == 1) return@forEach
            var clash = false
            for (r in m.rowIdx until m.rowIdx + rSpan) {
                for (c in m.colIdx until m.colIdx + cSpan) {
                    if (occupied[r][c]) { clash = true; break }
                }
                if (clash) break
            }
            if (clash) return@forEach
            for (r in m.rowIdx until m.rowIdx + rSpan) {
                for (c in m.colIdx until m.colIdx + cSpan) {
                    occupied[r][c] = true
                }
            }
            out.add(TemplateCellMerge(m.rowIdx, m.colIdx, rSpan, cSpan))
        }
        return out
    }

    private fun computeRowHeights(
        template: SavedTemplate,
        columns: List<TemplateColumnDef>,
        rows: List<TemplateResolvedRow>,
        bodyMerges: List<TemplateCellMerge>
    ): List<Float> {
        val baseH = template.safeRowHeightPt
        if (rows.isEmpty()) return emptyList()
        if (!template.autoRowHeight || columns.isEmpty()) return List(rows.size) { baseH }

        val contentW = (template.pageWidthPt - template.safeMarginLeftPt - template.safeMarginRightPt).coerceAtLeast(120f)
        val totalWeight = columns.sumOf { it.widthWeight.coerceAtLeast(0.25f).toDouble() }.toFloat().coerceAtLeast(0.25f)
        val colWidths = columns.map { contentW * (it.widthWeight.coerceAtLeast(0.25f) / totalWeight) }
        val fontPt = template.safeTableFontPt
        val lineH = fontPt * 1.28f
        val mergeByOrigin = bodyMerges.associateBy { it.rowIdx to it.colIdx }

        return rows.mapIndexed { rIdx, row ->
            var maxLines = 1
            columns.indices.forEach { cIdx ->
                val raw = row.cells.getOrNull(cIdx).orEmpty()
                if (raw.isNotBlank()) {
                    val merge = mergeByOrigin[rIdx to cIdx]
                    val spanW = if (merge != null && merge.colSpan > 1) {
                        (cIdx until (cIdx + merge.colSpan).coerceAtMost(colWidths.size)).sumOf { colWidths[it].toDouble() }.toFloat()
                    } else {
                        colWidths[cIdx]
                    }
                    val lines = estimateWrappedLines(stripInlineMarkup(raw), (spanW - 6f).coerceAtLeast(16f), fontPt)
                    val effectiveLines = if (merge != null && merge.rowSpan > 1) {
                        ceil(lines.toDouble() / merge.rowSpan).toInt()
                    } else lines
                    if (effectiveLines > maxLines) maxLines = effectiveLines
                }
            }
            if (maxLines <= 1) baseH
            else max(baseH, maxLines * lineH + 8f).coerceAtMost(160f)
        }
    }

    private data class InternalRow(
        val rowKey: String,
        val isCustom: Boolean,
        val baseCells: List<String>,
        val customCells: Map<String, String> = emptyMap()
    )

    private fun buildDataRows(
        template: SavedTemplate,
        columns: List<TemplateColumnDef>,
        settings: Settings,
        scopedStudents: List<Student>,
        allStudents: List<Student>,
        orderedClasses: List<Int>,
        rankedByStudentId: Map<String, RankedStudentResult>,
        summaryRows: List<ResultSummaryRowEntry>,
        attendanceSummary: AttendanceMonthReportSummary?,
        surveyChildren: List<SurveyChildRecord>,
        surveyHouseholds: List<SurveyHousehold>,
        mode: TabulationNumeralMode,
        resolveText: (String) -> String = { it }
    ): List<InternalRow> {
        if (!template.showTable) return emptyList()
        val rows = mutableListOf<InternalRow>()
        when (template.dataSource) {
            TemplateDataSource.STUDENTS -> {
                val term = template.selectedTerm.coerceIn(0, 3)
                scopedStudents.forEachIndexed { idx, student ->
                    val ranked = rankedByStudentId[student.id]
                    rows.add(
                        InternalRow(
                            rowKey = "stu:${student.id}",
                            isCustom = false,
                            baseCells = columns.map { col ->
                                resolveStudentField(idx + 1, student, ranked, col.fieldKey, term, settings, mode)
                            }
                        )
                    )
                }
            }

            TemplateDataSource.CLASS_SUMMARY -> {
                val summaryByClass = summaryRows.associateBy { it.classId }
                orderedClasses.forEachIndexed { idx, cls ->
                    val clsStudents = allStudents.filter { it.cls == cls }
                    val sr = summaryByClass[cls]
                    rows.add(
                        InternalRow(
                            rowKey = "cls:$cls",
                            isCustom = false,
                            baseCells = columns.map { col ->
                                resolveClassSummaryField(idx + 1, cls, clsStudents, sr, col.fieldKey, settings, mode)
                            }
                        )
                    )
                }
            }

            TemplateDataSource.ATTENDANCE_CLASS -> {
                val attRows = attendanceSummary?.classRows.orEmpty()
                attRows.forEachIndexed { idx, ar ->
                    rows.add(
                        InternalRow(
                            rowKey = "att:${ar.bucket.id}",
                            isCustom = false,
                            baseCells = columns.map { col ->
                                resolveAttendanceField(idx + 1, ar, col.fieldKey, mode)
                            }
                        )
                    )
                }
            }

            TemplateDataSource.CHILD_SURVEY -> {
                val hhById = surveyHouseholds.associateBy { it.id }
                val sortedChildren = surveyChildren.sortedWith(
                    compareBy({ hhById[it.householdId]?.houseNo.orEmpty() }, { it.name })
                )
                sortedChildren.forEachIndexed { idx, child ->
                    val hh = hhById[child.householdId]
                    rows.add(
                        InternalRow(
                            rowKey = "srv:${child.id}",
                            isCustom = false,
                            baseCells = columns.map { col ->
                                resolveSurveyField(idx + 1, child, hh, col.fieldKey, mode)
                            }
                        )
                    )
                }
            }

            TemplateDataSource.CUSTOM_BLANK -> {
                template.fixedRows.forEachIndexed { idx, fixed ->
                    rows.add(
                        InternalRow(
                            rowKey = "blank:$idx",
                            isCustom = false,
                            baseCells = columns.mapIndexed { cIdx, col ->
                                val rawV = fixed.getOrNull(cIdx).orEmpty()
                                val v = if (rawV.contains("{{")) resolveText(rawV) else rawV
                                if (v.isNotEmpty()) v
                                else if (col.fieldKey == "serial") ResultSummaryPlanner.formatDigits((idx + 1).toString(), mode)
                                else ""
                            }
                        )
                    )
                }
            }
        }

        val targetMin = if (template.dataSource == TemplateDataSource.CUSTOM_BLANK) template.safeMinBlankRows else 0
        while (rows.size < targetMin) {
            val idx = rows.size
            rows.add(
                InternalRow(
                    rowKey = "blank:$idx",
                    isCustom = false,
                    baseCells = columns.map { col ->
                        if (col.fieldKey == "serial") ResultSummaryPlanner.formatDigits((idx + 1).toString(), mode) else ""
                    }
                )
            )
        }
        return rows
    }

    private fun resolveStudentField(
        serial: Int,
        s: Student,
        ranked: RankedStudentResult?,
        key: String,
        term: Int,
        settings: Settings,
        mode: TabulationNumeralMode
    ): String {
        val k = key.trim()
        if (k.isEmpty() || k == "blank") return ""
        if (k.startsWith("custom:")) {
            return s.x[k.removePrefix("custom:")].orEmpty().trim()
        }
        if (k.startsWith("sub:")) {
            val subKey = k.removePrefix("sub:")
            return resolveStudentSubjectMark(s, subKey, term, mode)
        }
        val eval = ranked?.eval
        val tSuffix = if (term in 1..3) term else 3
        val raw = when (k) {
            "serial" -> serial.toString()
            "roll" -> s.roll.toString()
            "name" -> s.name.trim()
            "class_short" -> classShortBn(s.cls, settings)
            "class_name" -> classNameBn(s.cls, settings)
            "father" -> s.x[X_KEY_FATHER].orEmpty().trim()
            "mother" -> s.x[X_KEY_MOTHER].orEmpty().trim()
            "guardian" -> s.guardian.trim().ifBlank { s.x[X_KEY_FATHER].orEmpty().trim() }
            "dob" -> s.x[X_KEY_DOB].orEmpty().trim()
            "gender" -> StudentGender.fromRaw(s.x[X_KEY_GENDER])?.labelBn ?: s.x[X_KEY_GENDER].orEmpty().trim()
            "religion" -> s.religion.trim()
            "mobile" -> s.mobile.trim()
            "village" -> s.village.trim()
            "post" -> s.post.trim()
            "union" -> s.union.trim()
            "upazila" -> s.upazila.trim()
            "district" -> s.district.trim()
            "full_address" -> listOf(s.village, s.post, s.union, s.upazila, s.district)
                .map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
            "email" -> s.x[X_KEY_EMAIL].orEmpty().trim()
            "admission_date" -> s.x[X_KEY_ADMISSION_DATE].orEmpty().trim()
            "special_needs" -> s.x[X_KEY_SPECIAL_NEEDS].orEmpty().trim()
            "total_marks" -> if (eval != null && eval.hasAnyData) formatNumber(eval.obtainedAvgTotal) else ""
            "max_marks" -> if (eval != null && eval.hasAnyData) formatNumber(eval.maxTotal) else ""
            "percentage" -> if (eval != null && eval.hasAnyData) "${formatNumber(eval.pct)}%" else ""
            "grade" -> if (eval != null && eval.hasAnyData) eval.grade else ""
            "merit_rank" -> if (ranked != null && ranked.eval.hasAnyData && ranked.rank > 0) ranked.rank.toString() else ""
            "result_status" -> when {
                eval == null || !eval.hasAnyData -> ""
                eval.isPromoted -> "উত্তীর্ণ"
                else -> "অনুত্তীর্ণ"
            }
            "attendance_pct" -> eval?.attendancePct?.let { "${formatNumber(it)}%" }.orEmpty()
            "present_days" -> s.x["PRES_$tSuffix"].orEmpty().trim()
            "working_days" -> s.x["DAYS_$tSuffix"].orEmpty().trim()
            "remark" -> s.x["REM_$tSuffix"].orEmpty().trim()
            else -> ""
        }
        return if (k == "email" || k == "grade") raw else ResultSummaryPlanner.formatDigits(raw, mode)
    }

    private fun resolveStudentSubjectMark(s: Student, subKey: String, term: Int, mode: TabulationNumeralMode): String {
        val terms = if (term in 1..3) listOf(term) else listOf(1, 2, 3)
        val totals = terms.mapNotNull { t ->
            val prefix = "${subKey}_${t}_"
            val entries = s.m.filterKeys { it.startsWith(prefix) }
            if (entries.isEmpty()) null
            else entries["${prefix}TOTAL"] ?: entries.values.sum()
        }
        if (totals.isEmpty()) return ""
        val value = if (term in 1..3) totals.first() else totals.average()
        return ResultSummaryPlanner.formatDigits(formatNumber(value), mode)
    }

    private fun resolveClassSummaryField(
        serial: Int,
        cls: Int,
        clsStudents: List<Student>,
        sr: ResultSummaryRowEntry?,
        key: String,
        settings: Settings,
        mode: TabulationNumeralMode
    ): String {
        val k = key.trim()
        val named = clsStudents.namedStudents()
        val total = named.size
        val boys = named.count { StudentGender.fromRaw(it.x[X_KEY_GENDER]) == StudentGender.BOY }
        val girls = named.count { StudentGender.fromRaw(it.x[X_KEY_GENDER]) == StudentGender.GIRL }
        val muslim = named.count { it.religion.contains("ইসলাম") || it.religion.contains("Islam", true) }
        val hindu = named.count { it.religion.contains("হিন্দু") || it.religion.contains("Hindu", true) }
        val otherRel = (total - muslim - hindu).coerceAtLeast(0)
        val special = named.count { it.x[X_KEY_SPECIAL_NEEDS].orEmpty().isNotBlank() && it.x[X_KEY_SPECIAL_NEEDS] != "NONE" }
        val appeared = ResultSummaryPlanner.parseNonNegativeInt(sr?.appearedText)
        val passed = ResultSummaryPlanner.parseNonNegativeInt(sr?.passedText)
        val failed = if (appeared != null && passed != null) (appeared - passed).coerceAtLeast(0) else null
        val absent = if (appeared != null) (total - appeared).coerceAtLeast(0) else null

        val raw = when (k) {
            "serial" -> serial.toString()
            "class_short" -> classShortBn(cls, settings)
            "class_name" -> classNameBn(cls, settings)
            "class_teacher" -> settings.teachers[cls].orEmpty().trim()
            "total_students" -> total.toString()
            "boys" -> boys.toString()
            "girls" -> girls.toString()
            "muslim" -> muslim.toString()
            "hindu" -> hindu.toString()
            "other_religion" -> otherRel.toString()
            "special_needs" -> special.toString()
            "appeared" -> appeared?.toString().orEmpty()
            "absent" -> absent?.toString().orEmpty()
            "passed" -> passed?.toString().orEmpty()
            "failed" -> failed?.toString().orEmpty()
            "pass_rate" -> ResultSummaryPlanner.formatRate(passed, appeared, mode, ResultSummaryRatePrecision.INTEGER)
            else -> ""
        }
        return if (k == "pass_rate") raw else ResultSummaryPlanner.formatDigits(raw, mode)
    }

    private fun resolveAttendanceField(
        serial: Int,
        ar: AttendanceClassMonthlySummary,
        key: String,
        mode: TabulationNumeralMode
    ): String {
        val raw = when (key.trim()) {
            "serial" -> serial.toString()
            "class_short" -> ar.bucket.shortBn.ifBlank { ar.bucket.labelBn }
            "working_days" -> ar.workingDays.toString()
            "enrolled_boys" -> ar.enrolled.boys.toString()
            "enrolled_girls" -> ar.enrolled.girls.toString()
            "enrolled_total" -> ar.enrolled.total.toString()
            "avg_present_boys" -> formatNumber(ar.avgPresent.boys)
            "avg_present_girls" -> formatNumber(ar.avgPresent.girls)
            "avg_present_total" -> formatNumber(ar.avgPresent.total)
            "rate_boys" -> "${formatNumber(ar.ratePct.boysPct)}%"
            "rate_girls" -> "${formatNumber(ar.ratePct.girlsPct)}%"
            "rate_total" -> "${formatNumber(ar.ratePct.totalPct)}%"
            else -> ""
        }
        return ResultSummaryPlanner.formatDigits(raw, mode)
    }

    private fun resolveSurveyField(
        serial: Int,
        c: SurveyChildRecord,
        hh: SurveyHousehold?,
        key: String,
        mode: TabulationNumeralMode
    ): String {
        val raw = when (key.trim()) {
            "serial" -> serial.toString()
            "house_no" -> hh?.houseNo.orEmpty()
            "name" -> c.name
            "father" -> c.fatherName
            "mother" -> c.motherName
            "dob" -> c.dob
            "birth_reg_no" -> c.birthRegNo
            "gender" -> if (c.gender == SurveyGender.UNKNOWN) "" else c.gender.labelBn
            "religion" -> c.religion
            "village" -> c.village.ifBlank { hh?.village.orEmpty() }
            "mobile" -> c.mobile.ifBlank { hh?.mobile.orEmpty() }
            "special_needs" -> if (c.specialNeeds.name == "NONE") "" else c.specialNeeds.name
            else -> ""
        }
        return ResultSummaryPlanner.formatDigits(raw, mode)
    }

    private fun computeTotalRow(
        template: SavedTemplate,
        columns: List<TemplateColumnDef>,
        rows: List<TemplateResolvedRow>,
        summaryTotals: IntArray,
        mode: TabulationNumeralMode
    ): List<String> = columns.mapIndexed { idx, col ->
        when (col.totalMode) {
            TemplateTotalMode.NONE -> ""
            TemplateTotalMode.LABEL -> col.totalCustomText.ifBlank { template.totalLabel.ifBlank { "মোট" } }
            TemplateTotalMode.CUSTOM -> ResultSummaryPlanner.formatDigits(col.totalCustomText, mode)
            TemplateTotalMode.COUNT -> {
                val cnt = rows.count { it.cells.getOrNull(idx).orEmpty().isNotBlank() }
                ResultSummaryPlanner.formatDigits(cnt.toString(), mode)
            }
            TemplateTotalMode.SUM -> {
                val nums = rows.mapNotNull { parseDouble(it.cells.getOrNull(idx)) }
                if (nums.isEmpty()) "" else ResultSummaryPlanner.formatDigits(formatNumber(nums.sum()), mode)
            }
            TemplateTotalMode.AVG -> {
                val nums = rows.mapNotNull { parseDouble(it.cells.getOrNull(idx)) }
                if (nums.isEmpty()) "" else ResultSummaryPlanner.formatDigits(formatNumber(nums.average()), mode)
            }
            TemplateTotalMode.PASS_RATE -> {
                val appearedIdx = columns.indexOfFirst { it.fieldKey == "appeared" }
                val passedIdx = columns.indexOfFirst { it.fieldKey == "passed" }
                val appSum = if (appearedIdx >= 0) {
                    rows.mapNotNull { ResultSummaryPlanner.parseNonNegativeInt(it.cells.getOrNull(appearedIdx)) }.sum()
                } else summaryTotals[1]
                val passSum = if (passedIdx >= 0) {
                    rows.mapNotNull { ResultSummaryPlanner.parseNonNegativeInt(it.cells.getOrNull(passedIdx)) }.sum()
                } else summaryTotals[2]
                ResultSummaryPlanner.formatRate(
                    passSum.takeIf { appSum > 0 },
                    appSum.takeIf { it > 0 },
                    mode,
                    ResultSummaryRatePrecision.INTEGER
                )
            }
        }
    }

    private fun parseDouble(raw: String?): Double? {
        val cleaned = fromBn(raw.orEmpty()).trim().replace(",", "").removeSuffix("%")
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    private fun formatNumber(value: Double): String {
        if (!value.isFinite()) return ""
        val bd = BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP)
        return if (bd.compareTo(BigDecimal.ZERO) == 0) "0" else bd.stripTrailingZeros().toPlainString()
    }

    internal fun paginate(
        template: SavedTemplate,
        headerLines: List<TemplateHeaderLine>,
        titleLines: List<TemplateHeaderLine>,
        metaRows: List<TemplateMetaRow>,
        introBlocks: List<TemplateTextBlock>,
        hasHeaderGroups: Boolean,
        rowCount: Int,
        closingBlocks: List<TemplateTextBlock>,
        signatureSlots: List<TemplateSignatureSlot>,
        headerLevelCount: Int = if (hasHeaderGroups) 1 else 0,
        rowHeights: List<Float> = emptyList(),
        extraSections: List<TemplateExtraSection> = emptyList(),
        hasFooterText: Boolean = template.showFooter
    ): List<TemplatePageSlice> {
        val footerReserve = if (hasFooterText || template.showPageNumbers) (template.safeFooterFontPt + 12f) else 0f
        val contentW = (template.pageWidthPt - template.safeMarginLeftPt - template.safeMarginRightPt).coerceAtLeast(120f)
        val bodyH = (template.pageHeightPt - template.safeMarginTopPt - template.safeMarginBottomPt - footerReserve)
            .coerceAtLeast(160f)

        fun estBlockH(b: TemplateTextBlock): Float {
            val effW = (contentW - b.leftIndentPt.coerceIn(0f, contentW * 0.35f) - b.rightIndentPt.coerceIn(0f, contentW * 0.35f)).coerceAtLeast(60f)
            val estLines = estimateWrappedLines(
                text = stripInlineMarkup(b.text),
                availWidthPt = effW,
                fontPt = b.fontPt.coerceIn(6f, 30f),
                firstLineIndentPt = b.firstLineIndentPt.coerceIn(0f, 120f)
            )
            val lh = b.fontPt.coerceIn(6f, 30f) * b.lineHeightMult.coerceIn(1.0f, 2.4f) * 1.10f
            return b.spaceBeforePt.coerceIn(0f, 48f) + estLines * lh + b.spaceAfterPt.coerceIn(0f, 48f)
        }

        fun estExtraSectionH(sec: TemplateExtraSection): Float {
            val titlePart = if (sec.title.isNotBlank()) 18f else 0f
            val bodyPart = when (sec.kind) {
                TemplateExtraSectionKind.TEXT -> {
                    val lines = estimateWrappedLines(stripInlineMarkup(sec.bodyText), contentW, template.safeTableFontPt)
                    lines * template.safeTableFontPt * 1.42f + 4f
                }
                TemplateExtraSectionKind.TABLE -> {
                    val hdr = if (sec.columns.isNotEmpty()) 24f else 0f
                    hdr + sec.rows.size.coerceAtLeast(1) * 22f + 6f
                }
                TemplateExtraSectionKind.CHECKLIST -> sec.items.size * 16f + 4f
                TemplateExtraSectionKind.PHOTO_BOX -> 96f
            }
            return sec.spaceBeforePt.coerceIn(0f, 48f) + titlePart + bodyPart
        }

        val activeLogos = template.resolvedLogoSlots().filter { it.hasRenderableSource && !it.behindText }
        val headerLinesH = if (template.showHeader) {
            headerLines.sumOf { (it.spaceBeforePt.coerceIn(0f, 48f) + it.fontPt.coerceIn(6f, 34f) * it.lineHeightMult.coerceIn(1.0f, 2.2f) + it.spaceAfterPt.coerceIn(0f, 48f)).toDouble() }.toFloat()
        } else 0f
        val topCenterLogoH = if (template.showHeader) {
            activeLogos.filter { it.position == TemplateLogoPosition.TOP_CENTER }
                .maxOfOrNull { it.safeHeightPt + it.offsetYPt.coerceAtLeast(0f) + 6f } ?: 0f
        } else 0f
        val sideLogoH = if (template.showHeader) {
            activeLogos.filter { it.position == TemplateLogoPosition.TOP_LEFT || it.position == TemplateLogoPosition.TOP_RIGHT }
                .maxOfOrNull { it.safeHeightPt + 4f } ?: 0f
        } else 0f
        val headerBandH = topCenterLogoH + max(headerLinesH, sideLogoH)
        val dividerH = if (template.showHeader) template.safePadDividerGapBelowPt + (if (template.showPadDivider) 5f else 0f) else 0f
        val titleH = titleLines.sumOf { (it.spaceBeforePt.coerceIn(0f, 48f) + it.fontPt.coerceIn(6f, 34f) * it.lineHeightMult.coerceIn(1.0f, 2.2f) + it.spaceAfterPt.coerceIn(0f, 48f)).toDouble() }.toFloat()
        val metaH = metaRows.sumOf { (it.spaceBeforePt.coerceIn(0f, 48f) + it.fontPt.coerceIn(6.5f, 18f) * 1.56f + it.spaceAfterPt.coerceIn(0f, 48f)).toDouble() }.toFloat()
        val introH = introBlocks.sumOf { estBlockH(it).toDouble() }.toFloat()
        val extraH = extraSections.sumOf { estExtraSectionH(it).toDouble() }.toFloat()
        val firstPageHeaderMetaH = headerBandH + dividerH + titleH + metaH
        val firstPageTopH = firstPageHeaderMetaH + introH +
            (if (template.showTable) template.safeTableTopGapPt else 0f)

        val closingH = closingBlocks.sumOf { estBlockH(it).toDouble() }.toFloat()
        val maxSubLines = signatureSlots.maxOfOrNull { it.subtitleLines.size } ?: 0
        val hasSigImg = signatureSlots.any { it.useHeadSignatureImage }
        val maxSigFont = signatureSlots.maxOfOrNull { it.fontPt.coerceIn(6.5f, 16f) } ?: 9.6f
        val sigH = if (template.showSignatures && signatureSlots.isNotEmpty()) {
            template.safeSignatureTopGapPt + (if (hasSigImg) 26f else 8f) + maxSigFont * 1.7f + maxSubLines * (maxSigFont * 1.25f)
        } else 0f
        val bottomLogoH = activeLogos.filter {
            it.position == TemplateLogoPosition.BOTTOM_LEFT ||
                it.position == TemplateLogoPosition.BOTTOM_CENTER ||
                it.position == TemplateLogoPosition.BOTTOM_RIGHT
        }.maxOfOrNull { it.safeHeightPt + 8f } ?: 0f
        val tailH = extraH + closingH + max(sigH, bottomLogoH)

        if (!template.showTable) {
            if (!template.allowMultiPageText || introBlocks.isEmpty()) {
                val fitsTail = firstPageTopH + tailH <= bodyH + 6f
                return if (!template.allowMultiPageText || fitsTail) {
                    listOf(TemplatePageSlice(0, 1, 0, 0, includeHeader = true, includeTotals = false, includeClosingAndSignatures = true))
                } else {
                    listOf(
                        TemplatePageSlice(0, 2, 0, 0, includeHeader = true, includeTotals = false, includeClosingAndSignatures = false, introBlockStart = 0, introBlockEndExclusive = introBlocks.size),
                        TemplatePageSlice(1, 2, 0, 0, includeHeader = false, includeTotals = false, includeClosingAndSignatures = true, introBlockStart = introBlocks.size, introBlockEndExclusive = introBlocks.size)
                    )
                }
            }
            val blockSlices = mutableListOf<TemplatePageSlice>()
            var bCursor = 0
            var pageIdx = 0
            while (pageIdx < 24) {
                val isFirst = pageIdx == 0
                val avail = if (isFirst) (bodyH - firstPageHeaderMetaH).coerceAtLeast(80f) else bodyH
                var used = 0f
                val start = bCursor
                while (bCursor < introBlocks.size) {
                    val bh = estBlockH(introBlocks[bCursor])
                    if (bCursor > start && used + bh > avail) break
                    used += bh
                    bCursor++
                }
                val isLastText = bCursor >= introBlocks.size
                val fitsTail = isLastText && (used + tailH <= avail + 6f)
                blockSlices.add(
                    TemplatePageSlice(
                        pageIndex = pageIdx,
                        totalPages = 1,
                        rowStart = 0,
                        rowEndExclusive = 0,
                        includeHeader = isFirst,
                        includeTotals = false,
                        includeClosingAndSignatures = fitsTail,
                        introBlockStart = start,
                        introBlockEndExclusive = bCursor
                    )
                )
                if (isLastText) {
                    if (!fitsTail && tailH > 1f) {
                        blockSlices.add(
                            TemplatePageSlice(
                                pageIndex = pageIdx + 1,
                                totalPages = 1,
                                rowStart = 0,
                                rowEndExclusive = 0,
                                includeHeader = false,
                                includeTotals = false,
                                includeClosingAndSignatures = true,
                                introBlockStart = introBlocks.size,
                                introBlockEndExclusive = introBlocks.size
                            )
                        )
                    }
                    break
                }
                pageIdx++
            }
            val count = blockSlices.size.coerceAtLeast(1)
            return blockSlices.mapIndexed { i, s -> s.copy(pageIndex = i, totalPages = count) }
        }

        val levels = headerLevelCount.coerceIn(0, 3)
        val tHeaderH = when {
            levels >= 2 -> max(template.safeHeaderHeightPt, 24f + levels * 16f)
            hasHeaderGroups -> max(template.safeHeaderHeightPt, 36f)
            else -> template.safeHeaderHeightPt
        }
        val baseRowH = template.safeRowHeightPt
        fun rowHAt(idx: Int): Float = rowHeights.getOrNull(idx) ?: baseRowH
        val totalH = if (template.showTotalRow) max(baseRowH, 22f) else 0f

        val rawSlices = mutableListOf<TemplatePageSlice>()
        var cursor = 0
        var pageIdx = 0
        while (pageIdx < 40) {
            val isFirst = pageIdx == 0
            val avail = if (isFirst) (bodyH - firstPageTopH - tHeaderH).coerceAtLeast(baseRowH) else (bodyH - tHeaderH).coerceAtLeast(baseRowH)
            var used = 0f
            var nextCursor = cursor
            while (nextCursor < rowCount) {
                val rh = rowHAt(nextCursor)
                if (nextCursor > cursor && used + rh > avail) break
                used += rh
                nextCursor++
            }
            val isLastData = nextCursor >= rowCount
            val usedAfterRows = used + (if (isLastData) totalH else 0f)
            val fitsTail = isLastData && (usedAfterRows + tailH <= avail + 6f)
            val fitsTotal = isLastData && (used + totalH <= avail + 4f)

            if (isLastData && !fitsTotal && (nextCursor - cursor) > 1) {
                rawSlices.add(TemplatePageSlice(pageIdx, 1, cursor, nextCursor - 1, isFirst, includeTotals = false, includeClosingAndSignatures = false))
                cursor = nextCursor - 1
            } else {
                rawSlices.add(TemplatePageSlice(pageIdx, 1, cursor, nextCursor, isFirst, includeTotals = isLastData, includeClosingAndSignatures = fitsTail))
                cursor = nextCursor
                if (isLastData) {
                    if (!fitsTail && tailH > 1f) {
                        rawSlices.add(TemplatePageSlice(pageIdx + 1, 1, rowCount, rowCount, includeHeader = false, includeTotals = false, includeClosingAndSignatures = true))
                    }
                    break
                }
            }
            pageIdx++
        }
        val count = rawSlices.size.coerceAtLeast(1)
        return rawSlices.mapIndexed { i, s -> s.copy(pageIndex = i, totalPages = count) }
    }
}

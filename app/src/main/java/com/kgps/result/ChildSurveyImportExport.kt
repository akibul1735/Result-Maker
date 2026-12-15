package com.kgps.result

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.io.BufferedReader
import java.io.StringReader
import java.util.Locale

data class SurveyCsvImportOutcome(
    val updatedDb: ChildSurveyDatabase,
    val importedChildrenCount: Int,
    val updatedChildrenCount: Int,
    val createdHouseholdsCount: Int,
    val detectedYear: Int
)

data class SurveyFormerImportOutcome(
    val updatedDb: ChildSurveyDatabase,
    val importedCount: Int,
    val updatedCount: Int,
    val skippedWithinFileDuplicateCount: Int = 0,
    val skippedExistingFormerDuplicateCount: Int = 0,
    val skippedCurrentActiveDuplicateCount: Int = 0
) {
    val totalSkippedDuplicatesCount: Int
        get() = skippedWithinFileDuplicateCount +
            skippedExistingFormerDuplicateCount +
            skippedCurrentActiveDuplicateCount
}

object ChildSurveyImportExport {

    fun parseDelimitedRows(rawText: String): List<List<String>> {
        val cleaned = rawText.removePrefix("\uFEFF")
        if (cleaned.isBlank()) return emptyList()
        val lines = ArrayList<String>(256)
        BufferedReader(StringReader(cleaned)).useLines { seq ->
            seq.forEach { line ->
                if (line.isNotBlank()) lines.add(line)
            }
        }
        if (lines.isEmpty()) return emptyList()

        val delimiter = detectDelimiter(lines)
        return lines.map { line -> splitDelimitedLine(line, delimiter) }
    }

    suspend fun parseDelimitedRowsAsync(
        rawText: String,
        onProgress: ((processed: Int, total: Int) -> Unit)? = null
    ): List<List<String>> = withContext(Dispatchers.Default) {
        val cleaned = rawText.removePrefix("\uFEFF")
        if (cleaned.isBlank()) return@withContext emptyList()
        val lines = ArrayList<String>(512)
        var lineCounter = 0
        BufferedReader(StringReader(cleaned)).use { br ->
            while (true) {
                val line = br.readLine() ?: break
                if (line.isNotBlank()) {
                    lines.add(line)
                }
                lineCounter++
                if (lineCounter % 400 == 0) yield()
            }
        }
        if (lines.isEmpty()) return@withContext emptyList()

        val delimiter = detectDelimiter(lines)
        val total = lines.size
        val rows = ArrayList<List<String>>(total)
        val chunkSize = 200
        var i = 0
        while (i < total) {
            val end = minOf(i + chunkSize, total)
            for (idx in i until end) {
                rows.add(splitDelimitedLine(lines[idx], delimiter))
            }
            i = end
            onProgress?.invoke(i, total)
            if (i < total) yield()
        }
        rows
    }

    private fun detectDelimiter(lines: List<String>): Char {
        val sampleCount = minOf(5, lines.size)
        var tabScore = 0
        var commaScore = 0
        var semiScore = 0
        for (i in 0 until sampleCount) {
            val line = lines[i]
            for (ch in line) {
                when (ch) {
                    '\t' -> tabScore++
                    ',' -> commaScore++
                    ';' -> semiScore++
                }
            }
        }
        return when {
            tabScore >= commaScore && tabScore >= semiScore && tabScore > 0 -> '\t'
            semiScore > commaScore && semiScore > 0 -> ';'
            else -> ','
        }
    }

    private fun splitDelimitedLine(line: String, delimiter: Char): List<String> {
        if (delimiter == '\t') {
            return line.split('\t').map { it.trim() }
        }
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result += sb.toString().trim()
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        result += sb.toString().trim()
        return result
    }

    fun importDelimitedText(
        db: ChildSurveyDatabase,
        rawText: String,
        targetSurveyYear: Int,
        settings: Settings
    ): SurveyCsvImportOutcome {
        val rows = parseDelimitedRows(rawText)
        if (rows.isEmpty()) {
            return SurveyCsvImportOutcome(db, 0, 0, 0, targetSurveyYear)
        }

        // Find the strongest header row in the top few rows (skipping optional single-cell title banners)
        var bestHeaderIdx = 0
        var bestScore = -1
        val maxCols = rows.maxOfOrNull { it.size } ?: 0
        val scanLimit = minOf(3, rows.lastIndex)
        fun headerKeywordScore(cell: String): Int {
            val low = cell.trim().lowercase(Locale.ROOT)
            if (low.isEmpty()) return 0
            val kws = listOf(
                "unique", "surveyid", "studentid", "শিক্ষার্থীর নাম", "শিশুর নাম", "নাম", "name",
                "পিতা", "father", "মাতা", "mother", "জন্ম", "dob", "শ্রেণি", "শ্রেণী", "class",
                "রোল", "roll", "মোবাইল", "mobile", "phone", "গ্রাম", "village", "বিশেষ",
                "চাহিদা", "cwsn", "প্রতিবন্ধী", "special", "disabilit", "লিঙ্গ", "gender",
                "শিক্ষাবর্ষ", "survey"
            )
            return if (kws.any { low.contains(it) }) 1 else 0
        }
        for (rIdx in 0..scanLimit) {
            val row = rows[rIdx]
            val nonBlankCount = row.count { it.isNotBlank() }
            if (nonBlankCount == 0) continue
            val isSingleBanner = nonBlankCount == 1 && rows.drop(rIdx + 1).any { it.count { c -> c.isNotBlank() } >= 2 }
            val hits = row.sumOf { headerKeywordScore(it) }
            if (!isSingleBanner && hits > bestScore) {
                bestScore = hits
                bestHeaderIdx = rIdx
            }
        }
        val hasHeader = bestScore >= 2 || (maxCols == 1 && bestScore >= 1)
        val header = if (hasHeader) rows[bestHeaderIdx] else emptyList()
        val dataRows = if (hasHeader) rows.drop(bestHeaderIdx + 1) else rows

        fun colIdx(
            vararg keywords: String,
            fallback: Int? = null,
            exclude: List<String> = emptyList()
        ): Int? {
            if (header.isNotEmpty()) {
                for (kw in keywords) {
                    val idx = header.indexOfFirst { h ->
                        val low = h.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
                        low.contains(kw) && exclude.none { ex -> low.contains(ex) }
                    }
                    if (idx >= 0) return idx
                }
                return null
            }
            return fallback
        }

        val idxId = colIdx("unique", "surveyid", "survey id", "studentid", "student id", fallback = 0)
        val idxClass = colIdx("শ্রেণি", "শ্রেণী", "class", "grade", fallback = 1)
        val idxRoll = colIdx("রোল", "roll", fallback = 2)
        val idxName = colIdx(
            "শিক্ষার্থীর নাম", "শিশুর নাম", "student name", "child name", "নাম", "name",
            fallback = 3,
            exclude = listOf("পিতা", "বাবা", "মাতা", "মায়ের", "মায়ের", "বিদ্যাল", "প্রতিষ্ঠান", "স্কুল", "father", "mother", "school", "institution")
        )
        val idxFather = colIdx("পিতা", "father", fallback = 4)
        val idxMother = colIdx("মাতা", "mother", fallback = 5)
        val idxDob = colIdx("জন্মতারিখ", "জন্ম তারিখ", "dob", "birth date", fallback = 6)
        val idxAge = colIdx("বয়স", "বয়স", "age", fallback = 7)
        val idxMobile = colIdx("মোবাইল", "ফোন", "mobile", "phone", "contact", fallback = 8)
        val idxVillage = colIdx("গ্রাম", "মহল্লা", "village", fallback = 9)
        val idxYear = colIdx("শিক্ষাবর্ষ", "জরিপ বছর", "survey year", "সেশন", "session", "সাল", "year", fallback = 10)
        val idxAddress = colIdx("ঠিকানা", "address", fallback = 11)
        val idxBrn = colIdx("জন্মনিবন্ধন", "জন্ম নিবন্ধন", "নিবন্ধন", "brn", "birth reg", fallback = 12)
        val idxGender = colIdx("লিঙ্গ", "জেন্ডার", "gender", "sex", fallback = 13)
        val idxSpecial = colIdx(
            "বিশেষ চাহিদা", "বিশেষ", "চাহিদা", "প্রতিবন্ধী", "প্রতিবন্ধক", "স্বতন্ত্র", "অটিজম",
            "cwsn", "special", "disabilit", "disabled", "autism",
            fallback = 14
        )
        val idxStatus = colIdx("শিক্ষা অবস্থা", "অবস্থা", "status", fallback = null)
        val idxInstitution = colIdx("প্রতিষ্ঠান", "বিদ্যালয়", "বিদ্যালয়", "স্কুল", "institution", "school", fallback = null)
        val idxAttends = colIdx("নিয়মিত", "নিয়মিত", "regular", "attends", fallback = null)
        val idxDropoutReason = colIdx("ছেড়ে", "ছেড়ে", "কারণ", "dropout", "reason", fallback = null)
        val idxEntryDate = colIdx("এন্ট্রি তারিখ", "entry date", "entrydate", fallback = null)
        val idxRemarks = colIdx("মন্তব্য", "remark", "note", fallback = null)

        // Detect M/d/yyyy vs d/M/yyyy across the whole import batch
        val preferMonthFirst = dataRows.any { r ->
            val rawDob = idxDob?.let { r.getOrNull(it) }.orEmpty()
            val parts = fromBn(rawDob).trim().split('/', '-', '.')
            parts.size == 3 && (parts[1].toIntOrNull() ?: 0) > 12 && (parts[0].toIntOrNull() ?: 0) in 1..12
        }

        val households = db.households.toMutableList()
        val childrenById = db.children.associateBy { it.id }.toMutableMap()
        val snapshotsByKey = db.snapshots.associateBy { "${it.surveyYear}_${it.childId}" }.toMutableMap()

        var importedCount = 0
        var updatedCount = 0
        var createdHhCount = 0
        var lastYearSeen = targetSurveyYear
        val ownSchoolName = settings.school.trim().ifBlank { "নিজ বিদ্যালয়" }

        fun findExistingChildForRow(
            name: String,
            father: String,
            mother: String,
            village: String,
            brn: String
        ): SurveyChildRecord? {
            val brnDigits = fromBn(brn).filter { it.isDigit() }
            if (brnDigits.length >= 10 && brnDigits.toSet().size > 1) {
                childrenById.values.firstOrNull { c ->
                    val cBrn = fromBn(c.birthRegNo).filter { it.isDigit() }
                    cBrn.length >= 10 && cBrn == brnDigits
                }?.let { return it }
            }
            val nTok = ChildSurveyEngine.normalizePersonToken(name)
            if (nTok.isEmpty()) return null
            val fTok = ChildSurveyEngine.normalizePersonToken(father)
            val mTok = ChildSurveyEngine.normalizePersonToken(mother)
            val vTok = ChildSurveyEngine.normalizePersonToken(village)
            return childrenById.values.firstOrNull { c ->
                val cnTok = ChildSurveyEngine.normalizePersonToken(c.name)
                if (cnTok != nTok) return@firstOrNull false
                val cfTok = ChildSurveyEngine.normalizePersonToken(c.fatherName)
                val cmTok = ChildSurveyEngine.normalizePersonToken(c.motherName)
                val cvTok = ChildSurveyEngine.normalizePersonToken(c.village)
                val fConflict = fTok.isNotEmpty() && cfTok.isNotEmpty() && fTok != cfTok
                val mConflict = mTok.isNotEmpty() && cmTok.isNotEmpty() && mTok != cmTok
                val vConflict = vTok.isNotEmpty() && cvTok.isNotEmpty() && vTok != cvTok
                if (fConflict || mConflict) return@firstOrNull false
                val fMatch = fTok.isNotEmpty() && cfTok.isNotEmpty() && fTok == cfTok
                val mMatch = mTok.isNotEmpty() && cmTok.isNotEmpty() && mTok == cmTok
                val vMatch = vTok.isNotEmpty() && cvTok.isNotEmpty() && vTok == cvTok
                (fMatch && mMatch && (!vConflict || vMatch)) ||
                    (fMatch && !vConflict) ||
                    (mMatch && !vConflict) ||
                    (vMatch && fTok.isEmpty() && mTok.isEmpty())
            }
        }

        val newlyCreatedHhIds = hashSetOf<String>()
        dataRows.forEach { row ->
            fun cell(idx: Int?): String = idx?.let { row.getOrNull(it) }?.trim().orEmpty()
            val name = cell(idxName)
            if (name.isBlank()) return@forEach

            val rawId = cell(idxId)
            val rawClass = cell(idxClass)
            val roll = cell(idxRoll)
            val father = cell(idxFather)
            val mother = cell(idxMother)
            val rawDob = cell(idxDob)
            val parsedDob = ChildSurveyEngine.parseSurveyDate(rawDob, preferMonthFirst = preferMonthFirst)
            val cleanDob = parsedDob?.toAsciiDdMmYyyy() ?: rawDob
            val rawAgeDigits = fromBn(cell(idxAge)).filter { it.isDigit() }.toIntOrNull()
            val mobile = cell(idxMobile)
            val village = cell(idxVillage)
            val rawYearDigits = fromBn(cell(idxYear)).filter { it.isDigit() }.toIntOrNull()
            val rowYear = if (rawYearDigits != null && rawYearDigits in 2015..2050) rawYearDigits else targetSurveyYear
            lastYearSeen = rowYear

            val addr = cell(idxAddress)
            val brn = cell(idxBrn).takeUnless { it == "0" || it.equals("H", ignoreCase = true) }.orEmpty()
            val gender = SurveyGender.fromIdOrLabel(cell(idxGender))
            val rawSpecialText = cell(idxSpecial)
            val special = SurveySpecialNeedsType.fromIdOrLabel(rawSpecialText)
            val rawStatus = cell(idxStatus)
            val rawInstitution = cell(idxInstitution)
            val rawAttends = cell(idxAttends)
            val rawDropoutReason = cell(idxDropoutReason)
            val rawEntryDate = cell(idxEntryDate)
            val rawRemarks = cell(idxRemarks)

            val matchedChild = if (rawId.isNotBlank()) {
                childrenById[rawId]
            } else {
                findExistingChildForRow(name, father, mother, village, brn)
            }
            val childId = rawId.ifBlank {
                matchedChild?.id ?: ChildSurveyEngine.generateSurveyId(childrenById.values.toList())
            }
            val existingChild = childrenById[childId]
            val snapKey = "${rowYear}_$childId"
            val existingSnap = snapshotsByKey[snapKey]

            val resolvedStatus = when {
                rawStatus.contains("অন্য") -> SurveyEducationStatus.OTHER_SCHOOL
                rawStatus.contains("অভর্তি") -> SurveyEducationStatus.NOT_ENROLLED
                rawStatus.contains("ঝরে") -> SurveyEducationStatus.DROPOUT
                rawStatus.contains("ভাসমান") || rawStatus.contains("হোল্ড") || rawStatus.contains("হদিস") ||
                    rawStatus.equals("hold", ignoreCase = true) || rawStatus.equals("on hold", ignoreCase = true) ||
                    rawStatus.contains("প্রাক্তন") ||
                    rawClass.equals("hold", ignoreCase = true) || rawClass.equals("on hold", ignoreCase = true) ||
                    rawClass.contains("ভাসমান") || rawClass.contains("হোল্ড") -> SurveyEducationStatus.HOLD_OR_COMPLETED
                rawClass.contains("অভর্তি") -> SurveyEducationStatus.NOT_ENROLLED
                rawInstitution.isNotBlank() && rawInstitution != ownSchoolName -> SurveyEducationStatus.OTHER_SCHOOL
                idxStatus == null && idxInstitution == null && existingSnap != null -> existingSnap.educationStatus
                else -> SurveyEducationStatus.OWN_SCHOOL
            }

            val resolvedInst = when {
                rawInstitution.isNotBlank() -> rawInstitution
                existingSnap != null && idxInstitution == null && idxStatus == null -> existingSnap.institutionName
                resolvedStatus == SurveyEducationStatus.OWN_SCHOOL -> ownSchoolName
                else -> ""
            }

            val hhId = existingChild?.householdId?.takeIf { it.isNotBlank() } ?: run {
                val id = ChildSurveyEngine.findOrCreateHouseholdId(
                    existing = households,
                    fatherName = father,
                    motherName = mother,
                    mobile = mobile,
                    village = village,
                    children = childrenById.values.toList()
                )
                if (households.none { it.id == id }) {
                    households += SurveyHousehold(
                        id = id,
                        headName = father.ifBlank { mother }.ifBlank { name },
                        village = village,
                        mobile = mobile,
                        totalFamilyMembers = 3,
                        isCatchmentArea = true
                    )
                    newlyCreatedHhIds += id
                    createdHhCount++
                }
                id
            }

            val resolvedSpecial = when {
                rawSpecialText.isNotBlank() -> special
                else -> existingChild?.specialNeeds ?: SurveySpecialNeedsType.NONE
            }

            val nextChild = SurveyChildRecord(
                id = childId,
                householdId = hhId,
                name = name,
                fatherName = father.ifBlank { existingChild?.fatherName.orEmpty() },
                motherName = mother.ifBlank { existingChild?.motherName.orEmpty() },
                dob = cleanDob.ifBlank { existingChild?.dob.orEmpty() },
                birthRegNo = brn.ifBlank { existingChild?.birthRegNo.orEmpty() },
                gender = if (gender != SurveyGender.UNKNOWN) gender else (existingChild?.gender ?: SurveyGender.UNKNOWN),
                specialNeeds = resolvedSpecial,
                religion = existingChild?.religion ?: "ইসলাম",
                village = village.ifBlank { existingChild?.village.orEmpty() },
                mobile = mobile.ifBlank { existingChild?.mobile.orEmpty() },
                addressNote = addr.ifBlank { existingChild?.addressNote.orEmpty() },
                linkedStudentId = existingChild?.linkedStudentId.orEmpty(),
                createdYear = existingChild?.createdYear ?: rowYear
            )
            if (existingChild == null) importedCount++ else updatedCount++
            childrenById[childId] = nextChild

            val parsedEntryDate = ChildSurveyEngine.parseSurveyDate(rawEntryDate, preferMonthFirst = preferMonthFirst)?.toAsciiDdMmYyyy()
                ?: rawEntryDate
            val resolvedEntryDate = parsedEntryDate.ifBlank { existingSnap?.entryDate.orEmpty() }
                .ifBlank { ChildSurveyEngine.todayEntryDateStr() }
            snapshotsByKey[snapKey] = SurveyYearSnapshot(
                snapshotId = existingSnap?.snapshotId ?: snapKey,
                childId = childId,
                surveyYear = rowYear,
                ageYearsOverride = rawAgeDigits ?: existingSnap?.ageYearsOverride,
                educationStatus = resolvedStatus,
                institutionName = resolvedInst,
                classLabel = rawClass.ifBlank { existingSnap?.classLabel.orEmpty() },
                rollNo = roll.ifBlank { existingSnap?.rollNo.orEmpty() },
                enrollmentSource = existingSnap?.enrollmentSource ?: SurveyEnrollmentSource.IN_CATCHMENT_SURVEY,
                isRepeater = existingSnap?.isRepeater ?: false,
                attendsRegularly = rawAttends.ifBlank { existingSnap?.attendsRegularly.orEmpty() },
                dropoutReason = rawDropoutReason.ifBlank { existingSnap?.dropoutReason.orEmpty() },
                entryDate = resolvedEntryDate,
                remarks = rawRemarks.ifBlank { existingSnap?.remarks.orEmpty() },
                confirmedAtMs = System.currentTimeMillis()
            )
        }

        val allChildrenList = childrenById.values.toList()
        val syncedHouseholds = households.map { hh ->
            if (hh.id in newlyCreatedHhIds) {
                val childCount = allChildrenList.count { it.householdId == hh.id }
                hh.copy(totalFamilyMembers = (2 + childCount).coerceIn(1, 50))
            } else hh
        }

        val nextDb = ChildSurveyEngine.pruneEmptyHouseholds(
            db.copy(
                activeYear = lastYearSeen,
                households = syncedHouseholds,
                children = allChildrenList,
                snapshots = snapshotsByKey.values.toList(),
                updatedAtMs = System.currentTimeMillis()
            )
        )
        return SurveyCsvImportOutcome(
            updatedDb = nextDb,
            importedChildrenCount = importedCount,
            updatedChildrenCount = updatedCount,
            createdHouseholdsCount = createdHhCount,
            detectedYear = lastYearSeen
        )
    }

    fun exportCsvForYear(
        db: ChildSurveyDatabase,
        surveyYear: Int,
        students: List<Student>,
        settings: Settings
    ): String {
        val items = ChildSurveyEngine.resolveItemsForYear(db, surveyYear, students, settings)
        fun esc(v: String): String {
            val clean = v.replace("\r", " ").replace("\n", " ")
            return if (clean.contains(',') || clean.contains('"')) "\"${clean.replace("\"", "\"\"")}\"" else clean
        }
        val headers = listOf(
            "Unique ID", "শ্রেণি", "রোল নম্বর", "নাম", "পিতার নাম", "মাতার নাম",
            "জন্মতারিখ", "বয়স", "মোবাইল নম্বর", "গ্রাম", "শিক্ষাবর্ষ", "ঠিকানা",
            "জন্মনিবন্ধন নম্বর", "লিঙ্গ", "বিশেষ চাহিদা সম্পন্ন কিনা?", "শিক্ষা অবস্থা",
            "প্রতিষ্ঠান", "বিদ্যালয়ে নিয়মিত আসে কিনা", "লেখাপড়া ছেড়ে দেওয়ার কারণ", "এন্ট্রি তারিখ", "মন্তব্য", "খানা ও সদস্য"
        )
        return buildString {
            appendLine(headers.joinToString(",") { esc(it) })
            items.forEach { item ->
                val c = item.child
                val s = item.snapshot
                val hhText = item.household?.let { "${it.id} (${it.totalFamilyMembers} জন)" }.orEmpty()
                val cells = listOf(
                    c.id,
                    s.classLabel,
                    s.rollNo,
                    c.name,
                    c.fatherName,
                    c.motherName,
                    c.dob,
                    item.resolvedAgeYears?.toString().orEmpty(),
                    c.mobile,
                    c.village,
                    s.surveyYear.toString(),
                    c.addressNote,
                    c.birthRegNo,
                    c.gender.labelBn,
                    c.specialNeeds.shortBn,
                    s.educationStatus.labelBn,
                    s.institutionName,
                    s.attendsRegularly,
                    s.dropoutReason,
                    ChildSurveyEngine.resolveSnapshotEntryDate(s),
                    s.remarks,
                    hhText
                )
                appendLine(cells.joinToString(",") { esc(it) })
            }
        }.trim()
    }

    enum class FormerImportField(val key: String, val labelBn: String) {
        IGNORE("ignore", "বাদ দিন (Ignore)"),
        NAME("name", "শিক্ষার্থীর নাম"),
        NAME_EN("name_en", "নাম (ইংরেজি)"),
        FATHER("father", "পিতার নাম"),
        FATHER_EN("father_en", "পিতার নাম (ইংরেজি)"),
        MOTHER("mother", "মাতার নাম"),
        MOTHER_EN("mother_en", "মাতার নাম (ইংরেজি)"),
        DOB("dob", "জন্মতারিখ"),
        BRN("brn", "জন্মনিবন্ধন নম্বর"),
        MOBILE("mobile", "মোবাইল নম্বর"),
        VILLAGE("village", "গ্রাম / মহল্লা"),
        POST("post", "ডাকঘর"),
        UNION("union", "ইউনিয়ন / ওয়ার্ড"),
        UPAZILA("upazila", "উপজেলা"),
        DISTRICT("district", "জেলা"),
        BIRTH_PLACE("birth_place", "জন্মস্থান"),
        ADDRESS("address", "ঠিকানা"),
        LAST_CLASS("last_class", "শেষ শ্রেণি"),
        LAST_ROLL("last_roll", "শেষ রোল"),
        EXIT_YEAR("exit_year", "সেশন"),
        GENDER("gender", "লিঙ্গ"),
        SPECIAL_NEEDS("special_needs", "বিশেষ চাহিদা"),
        RELIGION("religion", "ধর্ম"),
        NOTE("note", "বর্তমান অবস্থান / মন্তব্য")
    }

    data class FormerImportColumnAnalysis(
        val columnIndex: Int,
        val headerText: String,
        val sampleValues: List<String>,
        val detectedField: FormerImportField,
        val autoConfidenceNote: String
    )

    data class FormerImportSheetAnalysis(
        val rows: List<List<String>>,
        val delimiterLabel: String,
        val hasHeaderRow: Boolean,
        val headerRowIndex: Int,
        val columnCount: Int,
        val columns: List<FormerImportColumnAnalysis>
    )

    enum class FormerImportRowStatus {
        NEW_RECORD,
        UPDATE_EXISTING_FORMER,
        SKIP_WITHIN_FILE_DUPLICATE,
        SKIP_EXISTING_FORMER_DUPLICATE,
        SKIP_CURRENT_ACTIVE_DUPLICATE,
        EXCLUDED_BY_USER
    }

    data class FormerImportPreviewRow(
        val sourceRowNumber: Int,
        val record: SurveyFormerStudent,
        val isUpdate: Boolean,
        val isPartial: Boolean,
        val missingSummary: List<String>,
        val status: FormerImportRowStatus = if (isUpdate) FormerImportRowStatus.UPDATE_EXISTING_FORMER else FormerImportRowStatus.NEW_RECORD,
        val duplicateReasonBn: String = ""
    )

    data class FormerImportPlanPreview(
        val totalDataRows: Int,
        val readyNewCount: Int,
        val readyUpdateCount: Int,
        val skippedBlankNameCount: Int,
        val partialCount: Int,
        val sampleRows: List<FormerImportPreviewRow>,
        val skippedWithinFileDuplicateCount: Int = 0,
        val skippedExistingFormerDuplicateCount: Int = 0,
        val skippedCurrentActiveDuplicateCount: Int = 0,
        val skippedSampleRows: List<FormerImportPreviewRow> = emptyList(),
        val readyRows: List<FormerImportPreviewRow> = sampleRows,
        val skippedRows: List<FormerImportPreviewRow> = skippedSampleRows,
        val excludedRows: List<FormerImportPreviewRow> = emptyList(),
        val skippedExcludedCount: Int = 0
    ) {
        val totalSkippedDuplicatesCount: Int
            get() = skippedWithinFileDuplicateCount +
                skippedExistingFormerDuplicateCount +
                skippedCurrentActiveDuplicateCount
    }

    private val WORD_SPLIT_REGEX = Regex("[\\s_\\-./():,;\\[\\]]+")

    fun matchFormerHeaderField(headerText: String): FormerImportField {
        val norm = headerText.trim()
            .replace("\u200B", "")
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)
        if (norm.isEmpty()) return FormerImportField.IGNORE

        val words = norm.split(WORD_SPLIT_REGEX).filter { it.isNotBlank() }
        fun hasWord(vararg targets: String): Boolean = words.any { w -> w in targets }
        fun hasAnyPhrase(vararg phrases: String): Boolean = phrases.any { p -> norm.contains(p) }

        val isEnglishMarker = hasWord("en", "eng", "english") || norm.contains("ইংরেজি")

        // Ignore obvious serial / ID columns
        if (norm in setOf("ক্রমিক", "ক্রঃ নং", "ক্রমিক নং", "নং", "sl", "s/l", "s.l", "serial", "no", "no.", "#", "id", "uid") ||
            hasAnyPhrase("ক্রমিক", "serial no", "sl no")
        ) {
            return FormerImportField.IGNORE
        }

        // Birth Reg No
        if (hasAnyPhrase("জন্মনিবন্ধন", "জন্ম নিবন্ধন", "নিবন্ধন", "birth reg", "birth_reg", "birthreg") ||
            hasWord("brn", "brid", "bc")
        ) {
            return FormerImportField.BRN
        }

        // DOB
        if (hasAnyPhrase("জন্মতারিখ", "জন্ম তারিখ", "date of birth", "birth date", "birthdate") ||
            hasWord("dob")
        ) {
            return FormerImportField.DOB
        }

        // Birth Place
        if (hasAnyPhrase("জন্মস্থান", "birth place", "birthplace", "place of birth")) {
            return FormerImportField.BIRTH_PLACE
        }

        // Father
        if (hasAnyPhrase("পিতার নাম", "বাবার নাম", "পিতা", "father", "fathers", "guardian", "অভিভাবক") ||
            hasWord("বাবা")
        ) {
            return if (isEnglishMarker) FormerImportField.FATHER_EN else FormerImportField.FATHER
        }

        // Mother
        if (hasAnyPhrase("মাতার নাম", "মায়ের নাম", "মায়ের নাম", "মাতা", "mother", "mothers") ||
            hasWord("মা")
        ) {
            return if (isEnglishMarker) FormerImportField.MOTHER_EN else FormerImportField.MOTHER
        }

        // Mobile
        if (hasAnyPhrase("মোবাইল", "ফোন", "যোগাযোগ", "হোয়াটসঅ্যাপ", "whatsapp", "mobile", "phone", "contact", "cell")) {
            return FormerImportField.MOBILE
        }

        // Upazila (check before জেলা because উপজেলা contains জেলা!)
        if (hasAnyPhrase("উপজেলা", "থানা", "upazila", "upazilla", "thana")) {
            return FormerImportField.UPAZILA
        }

        // District
        if (hasAnyPhrase("জেলা", "district") || hasWord("dist")) {
            return FormerImportField.DISTRICT
        }

        // Post
        if (hasAnyPhrase("ডাকঘর", "পোস্ট", "post office", "postoffice") || hasWord("post", "po")) {
            return FormerImportField.POST
        }

        // Union
        if (hasAnyPhrase("ইউনিয়ন", "ইউনিয়ন", "ওয়ার্ড", "ওয়ার্ড", "পৌরসভা", "union", "ward")) {
            return FormerImportField.UNION
        }

        // Village
        if (hasAnyPhrase("গ্রাম", "মহল্লা", "পাড়া", "পাড়া", "village", "vill", "para", "mohalla") ||
            hasWord("বাড়ি", "বাড়ি", "বাড়ী", "বাড়ী")
        ) {
            return FormerImportField.VILLAGE
        }

        // Address
        if (hasAnyPhrase("ঠিকানা", "address", "addr")) {
            return FormerImportField.ADDRESS
        }

        // Class
        if (hasAnyPhrase("শেষ শ্রেণি", "শেষ শ্রেণী", "শ্রেণি", "শ্রেণী", "ক্লাস", "last class", "class", "grade") ||
            hasWord("cls", "class")
        ) {
            return FormerImportField.LAST_CLASS
        }

        // Roll
        if (hasAnyPhrase("শেষ রোল", "রোল", "roll", "merit")) {
            return FormerImportField.LAST_ROLL
        }

        // Session / Academic Year
        if (hasAnyPhrase("সেশন", "শিক্ষাবর্ষ", "academic year", "বিদায়ের সাল", "বিদায়", "বিদায়", "পাসের সাল", "পাশের সাল", "উত্তীর্ণ", "সমাপ্তি", "exit year", "passing year", "pass year", "session", "year") ||
            hasWord("সাল", "বর্ষ", "year", "yr", "batch", "session")
        ) {
            return FormerImportField.EXIT_YEAR
        }

        // Special Needs / CWSN
        if (hasAnyPhrase(
                "বিশেষ চাহিদা", "বিশেষ চাহিদাসম্পন্ন", "চাহিদা", "প্রতিবন্ধী", "প্রতিবন্ধক", "স্বতন্ত্র", "অটিজম",
                "special need", "cwsn", "disabilit", "disabled", "autism", "impairment"
            ) || hasWord("বিশেষ", "special", "cwsn")
        ) {
            return FormerImportField.SPECIAL_NEEDS
        }

        // Gender
        if (hasAnyPhrase("লিঙ্গ", "জেন্ডার", "ছেলে/মেয়ে", "ছেলে/মেয়ে", "gender", "sex")) {
            return FormerImportField.GENDER
        }

        // Religion
        if (hasAnyPhrase("ধর্ম", "religion")) {
            return FormerImportField.RELIGION
        }

        // Note / Status
        if (hasAnyPhrase("বর্তমান অবস্থান", "অবস্থান", "বর্তমান বিদ্যালয়", "বর্তমান স্কুল", "মন্তব্য", "status", "remark", "remarks", "comment") ||
            hasWord("নোট", "note", "notes")
        ) {
            return FormerImportField.NOTE
        }

        // Name (checked AFTER father/mother/village/etc. so "পিতার নাম" doesn't hit NAME!)
        if (hasAnyPhrase("শিক্ষার্থীর নাম", "ছাত্র-ছাত্রীর নাম", "ছাত্র/ছাত্রীর নাম", "ছাত্রছাত্রীর নাম", "ছাত্রীর নাম", "ছাত্রের নাম", "student name", "full name", "pupil name") ||
            hasWord("নাম", "name")
        ) {
            return if (isEnglishMarker) FormerImportField.NAME_EN else FormerImportField.NAME
        }

        return FormerImportField.IGNORE
    }

    private fun looksLikeBdMobileCell(raw: String): Boolean {
        val digits = fromBn(raw).filter { it.isDigit() }
        return (digits.length == 11 && digits.startsWith("01") && digits[2] in '3'..'9') ||
            (digits.length == 10 && digits.startsWith("1") && digits[1] in '3'..'9') ||
            (digits.length == 13 && digits.startsWith("8801") && digits[4] in '3'..'9')
    }

    private fun normalizeImportedMobile(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val digits = fromBn(trimmed).filter { it.isDigit() }
        return when {
            digits.length == 10 && digits.startsWith("1") && digits[1] in '3'..'9' -> "0$digits"
            digits.length == 13 && digits.startsWith("8801") && digits[4] in '3'..'9' -> digits.drop(2)
            else -> trimmed
        }
    }

    private fun looksLikeBrnCell(raw: String): Boolean {
        val digits = fromBn(raw).filter { it.isDigit() }
        return digits.length in 13..17
    }

    private fun looksLikeExitYearCell(raw: String): Boolean {
        val ascii = fromBn(raw).trim()
        val yr = ascii.toIntOrNull()
        if (yr != null && yr in 1985..2045) return true
        val rangeMatch = Regex("^(\\d{4})[-/](\\d{2}|\\d{4})$").matchEntire(ascii) ?: return false
        val startYr = rangeMatch.groupValues[1].toIntOrNull() ?: return false
        return startYr in 1985..2045
    }

    private fun looksLikeDobCell(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || looksLikeExitYearCell(trimmed) || looksLikeBrnCell(trimmed)) return false
        val ascii = fromBn(trimmed)
        if (!ascii.contains('/') && !ascii.contains('-') && !ascii.contains('.') &&
            ascii.none { it.isLetter() }
        ) return false
        return ChildSurveyEngine.parseSurveyDate(trimmed) != null
    }

    private fun looksLikeClassCell(raw: String): Boolean {
        val norm = fromBn(raw).trim().lowercase(Locale.ROOT)
        if (norm.isEmpty()) return false
        return norm in setOf(
            "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10",
            "১ম", "২য়", "২য়", "৩য়", "৩য়", "৪র্থ", "৫ম", "৬ষ্ঠ", "৭ম", "৮ম", "৯ম", "১০ম",
            "প্রথম", "দ্বিতীয়", "দ্বিতীয়", "তৃতীয়", "তৃতীয়", "চতুর্থ", "পঞ্চম",
            "ষষ্ঠ", "সপ্তম", "অষ্টম", "নবম", "দশম",
            "প্রাক", "প্রাক-প্রাথমিক", "শিশু", "প্লে", "নার্সারি", "কেজি",
            "class 1", "class 2", "class 3", "class 4", "class 5",
            "class-1", "class-2", "class-3", "class-4", "class-5",
            "one", "two", "three", "four", "five", "pre-primary", "kg"
        ) || norm.startsWith("প্রাক") || norm.startsWith("class ")
    }

    private fun looksLikeGenderCell(raw: String): Boolean {
        val norm = raw.trim().lowercase(Locale.ROOT)
        return norm in setOf(
            "ছেলে", "বালক", "পুরুষ", "ছাত্র",
            "মেয়ে", "মেয়ে", "বালিকা", "মহিলা", "ছাত্রী",
            "অন্যান্য", "boy", "girl", "male", "female", "m", "f", "other"
        )
    }

    private fun looksLikeSpecialNeedsCell(raw: String): Boolean {
        val norm = java.text.Normalizer.normalize(raw.trim(), java.text.Normalizer.Form.NFC)
            .lowercase(Locale.ROOT)
        if (norm.isEmpty()) return false
        return listOf(
            "সহনশীল", "ভর্তিযোগ্য", "তীব্র", "গুরুতর", "যোগ্য নয়", "যোগ্য নয়", "অযোগ্য",
            "বিশেষ চাহিদা", "প্রতিবন্ধী", "অটিজম", "স্বতন্ত্র", "cwsn", "mild", "severe",
            "special need", "disabled", "disability", "autism"
        ).any { norm.contains(it) }
    }

    private fun looksLikeReligionCell(raw: String): Boolean {
        val norm = raw.trim().lowercase(Locale.ROOT)
        return norm in setOf(
            "ইসলাম", "হিন্দু", "সনাতন", "বৌদ্ধ", "খ্রীষ্টান", "খ্রিস্টান", "খ্রিষ্টান",
            "islam", "muslim", "hindu", "sanatan", "buddhist", "christian"
        )
    }

    private fun looksLikeAsciiPersonText(raw: String): Boolean {
        val clean = raw.trim()
        return clean.any { it in 'A'..'Z' || it in 'a'..'z' } &&
            clean.none { it in '\u0980'..'\u09FF' }
    }

    fun analyzeFormerStudentDelimitedText(rawText: String): FormerImportSheetAnalysis {
        val rows = parseDelimitedRows(rawText)
        return analyzeFormerStudentRows(rows, rawText)
    }

    suspend fun analyzeFormerStudentDelimitedTextAsync(
        rawText: String,
        onProgress: ((processed: Int, total: Int, phaseBn: String) -> Unit)? = null
    ): FormerImportSheetAnalysis = withContext(Dispatchers.Default) {
        onProgress?.invoke(0, 1, "ফাইলের সারি পড়া হচ্ছে...")
        val rows = parseDelimitedRowsAsync(rawText) { done, total ->
            onProgress?.invoke(done, total, "সারি বিশ্লেষণ: ${bn(done.toString())}/${bn(total.toString())}")
        }
        yield()
        analyzeFormerStudentRows(rows, rawText)
    }

    private fun analyzeFormerStudentRows(
        rows: List<List<String>>,
        rawText: String
    ): FormerImportSheetAnalysis {
        val cleanedPrefixSample = rawText.removePrefix("\uFEFF").take(4096)
        val delimiterLabel = when {
            cleanedPrefixSample.contains('\t') -> "Tab (TSV / Excel)"
            cleanedPrefixSample.count { it == ';' } > cleanedPrefixSample.count { it == ',' } -> "Semicolon CSV"
            else -> "CSV"
        }
        if (rows.isEmpty()) {
            return FormerImportSheetAnalysis(
                rows = emptyList(),
                delimiterLabel = delimiterLabel,
                hasHeaderRow = false,
                headerRowIndex = 0,
                columnCount = 0,
                columns = emptyList()
            )
        }

        // Search top few rows for the strongest header row (handles optional title banner row above headers)
        var bestHeaderIdx = 0
        var bestScore = -1
        val scanLimit = minOf(4, rows.lastIndex)
        for (rIdx in 0..scanLimit) {
            val row = rows[rIdx]
            val nonBlankCount = row.count { it.isNotBlank() }
            if (nonBlankCount == 0) continue
            val matchedFields = row.map { matchFormerHeaderField(it) }
                .filter { it != FormerImportField.IGNORE }
                .distinct()
            val hasSerialHeader = row.any {
                val low = it.trim().lowercase(Locale.ROOT)
                low in setOf("ক্রমিক", "ক্রঃ নং", "sl", "serial", "no", "নং")
            }
            val score = matchedFields.size * 10 + if (hasSerialHeader) 3 else 0
            // Avoid mistaking a single-cell title containing a word like "নাম" as a multi-column header when later rows have more columns
            val isSingleBannerCell = nonBlankCount == 1 && (rIdx + 1..minOf(rows.lastIndex, rIdx + 8)).any { idx ->
                rows[idx].count { c -> c.isNotBlank() } >= 2
            }
            if (!isSingleBannerCell && score > bestScore) {
                bestScore = score
                bestHeaderIdx = rIdx
            }
        }

        val maxCols = rows.maxOfOrNull { it.size } ?: 0
        val bestRow = rows.getOrNull(bestHeaderIdx).orEmpty()
        val bestMatches = bestRow.map { matchFormerHeaderField(it) }.count { it != FormerImportField.IGNORE }
        val hasHeader = bestMatches >= 2 || (maxCols == 1 && bestMatches == 1)
        val headerRowIndex = if (hasHeader) bestHeaderIdx else 0

        val columns = reanalyzeFormerColumns(
            rows = rows,
            hasHeaderRow = hasHeader,
            headerRowIndex = headerRowIndex
        )

        return FormerImportSheetAnalysis(
            rows = rows,
            delimiterLabel = delimiterLabel,
            hasHeaderRow = hasHeader,
            headerRowIndex = headerRowIndex,
            columnCount = columns.size,
            columns = columns
        )
    }

    fun reanalyzeFormerColumns(
        rows: List<List<String>>,
        hasHeaderRow: Boolean,
        headerRowIndex: Int = 0
    ): List<FormerImportColumnAnalysis> {
        if (rows.isEmpty()) return emptyList()
        val colCount = rows.maxOfOrNull { it.size } ?: 0
        if (colCount == 0) return emptyList()

        val safeHeaderIdx = if (hasHeaderRow) headerRowIndex.coerceIn(0, rows.lastIndex) else 0
        val headerRow = if (hasHeaderRow) rows.getOrNull(safeHeaderIdx).orEmpty() else emptyList()
        val dataRows = if (hasHeaderRow) rows.drop(safeHeaderIdx + 1) else rows
        val sampleLimit = minOf(25, dataRows.size)
        val samplesForCol: List<List<String>> = (0 until colCount).map { cIdx ->
            dataRows.take(sampleLimit)
                .mapNotNull { r -> r.getOrNull(cIdx)?.trim()?.takeIf { it.isNotEmpty() } }
        }

        if (hasHeaderRow) {
            val assigned = MutableList(colCount) { FormerImportField.IGNORE }
            val notes = MutableList(colCount) { "অমিল / বাদ" }
            val used = HashSet<FormerImportField>()

            for (c in 0 until colCount) {
                val hdr = headerRow.getOrNull(c).orEmpty().trim()
                val candidate = matchFormerHeaderField(hdr)
                if (candidate != FormerImportField.IGNORE && candidate !in used) {
                    assigned[c] = candidate
                    used += candidate
                    notes[c] = "হেডার থেকে শনাক্ত"
                } else if (candidate in used) {
                    notes[c] = "ডুপ্লিকেট হেডার (বাদ)"
                } else if (hdr.isNotBlank()) {
                    notes[c] = "অচেনা হেডার — ম্যানুয়ালি বাছুন"
                }
            }
            return (0 until colCount).map { c ->
                FormerImportColumnAnalysis(
                    columnIndex = c,
                    headerText = headerRow.getOrNull(c).orEmpty().trim(),
                    sampleValues = samplesForCol[c].take(3),
                    detectedField = assigned[c],
                    autoConfidenceNote = notes[c]
                )
            }
        }

        // Headerless content-based auto-detection
        val assigned = MutableList<FormerImportField?>(colCount) { null }
        val notes = MutableList(colCount) { "" }
        val used = HashSet<FormerImportField>()

        fun ratio(col: Int, predicate: (String) -> Boolean): Double {
            val vals = samplesForCol[col]
            if (vals.isEmpty()) return 0.0
            return vals.count(predicate).toDouble() / vals.size.toDouble()
        }

        // Check whether it strongly matches the standard 10-column template layout:
        // নাম, পিতা, মাতা, জন্মতারিখ, জন্মনিবন্ধন, মোবাইল, গ্রাম, শেষ শ্রেণি, রোল, বিদায়ের সাল
        val looksLikeStandard10 = colCount in 9..17 && (
            ratio(3, ::looksLikeDobCell) >= 0.5 ||
                ratio(4, ::looksLikeBrnCell) >= 0.5 ||
                ratio(5, ::looksLikeBdMobileCell) >= 0.5 ||
                ratio(7, ::looksLikeClassCell) >= 0.5
            )
        if (looksLikeStandard10) {
            val std = listOf(
                FormerImportField.NAME,
                FormerImportField.FATHER,
                FormerImportField.MOTHER,
                FormerImportField.DOB,
                FormerImportField.BRN,
                FormerImportField.MOBILE,
                FormerImportField.VILLAGE,
                FormerImportField.LAST_CLASS,
                FormerImportField.LAST_ROLL,
                FormerImportField.EXIT_YEAR,
                FormerImportField.GENDER,
                FormerImportField.RELIGION,
                FormerImportField.POST,
                FormerImportField.UNION,
                FormerImportField.UPAZILA,
                FormerImportField.DISTRICT,
                FormerImportField.NOTE,
                FormerImportField.SPECIAL_NEEDS
            )
            return (0 until colCount).map { c ->
                val f = std.getOrElse(c) { FormerImportField.IGNORE }
                FormerImportColumnAnalysis(
                    columnIndex = c,
                    headerText = "",
                    sampleValues = samplesForCol[c].take(3),
                    detectedField = f,
                    autoConfidenceNote = if (f != FormerImportField.IGNORE) "স্ট্যান্ডার্ড ক্রম থেকে শনাক্ত" else "বাদ দেওয়া"
                )
            }
        }

        // Step 0: Detect leading serial no column (e.g. 1, 2, 3... or ১, ২, ৩... in column 0) before class/roll detection
        if (colCount >= 2) {
            val col0Vals = samplesForCol[0]
            val col0Ints = col0Vals.mapNotNull { fromBn(it).trim().toIntOrNull() }
            val hasLaterNonEmpty = (1 until colCount).any { samplesForCol[it].isNotEmpty() }
            val looksSequentialSerial = col0Ints.size.toDouble() / col0Vals.size.coerceAtLeast(1) >= 0.7 &&
                col0Ints.all { it in 1..999 } &&
                (
                    (col0Ints.size == 1 && col0Ints.first() == 1) ||
                        (col0Ints.size >= 2 && col0Ints.first() in 1..10 && col0Ints.zipWithNext().all { (a, b) -> b == a + 1 })
                    )
            if (col0Vals.isNotEmpty() && hasLaterNonEmpty && looksSequentialSerial) {
                assigned[0] = FormerImportField.IGNORE
                notes[0] = "ক্রমিক নং (বাদ দেওয়া)"
            }
        }

        // Step 1: Detect strongly-typed columns across arbitrary column layouts (supports partial tables!)
        for (c in 0 until colCount) {
            if (assigned[c] != null) continue
            val vals = samplesForCol[c]
            if (vals.isEmpty()) continue
            val candidate: Pair<FormerImportField, String>? = when {
                ratio(c, ::looksLikeBrnCell) >= 0.5 && FormerImportField.BRN !in used ->
                    FormerImportField.BRN to "তথ্য থেকে শনাক্ত (নিবন্ধন)"
                ratio(c, ::looksLikeBdMobileCell) >= 0.5 && FormerImportField.MOBILE !in used ->
                    FormerImportField.MOBILE to "তথ্য থেকে শনাক্ত (মোবাইল)"
                ratio(c, ::looksLikeDobCell) >= 0.5 && FormerImportField.DOB !in used ->
                    FormerImportField.DOB to "তথ্য থেকে শনাক্ত (জন্মতারিখ)"
                ratio(c, ::looksLikeExitYearCell) >= 0.5 && FormerImportField.EXIT_YEAR !in used ->
                    FormerImportField.EXIT_YEAR to "তথ্য থেকে শনাক্ত (সেশন)"
                ratio(c, ::looksLikeSpecialNeedsCell) >= 0.4 && FormerImportField.SPECIAL_NEEDS !in used ->
                    FormerImportField.SPECIAL_NEEDS to "তথ্য থেকে শনাক্ত (বিশেষ চাহিদা)"
                ratio(c, ::looksLikeGenderCell) >= 0.5 && FormerImportField.GENDER !in used ->
                    FormerImportField.GENDER to "তথ্য থেকে শনাক্ত (লিঙ্গ)"
                ratio(c, ::looksLikeReligionCell) >= 0.5 && FormerImportField.RELIGION !in used ->
                    FormerImportField.RELIGION to "তথ্য থেকে শনাক্ত (ধর্ম)"
                ratio(c, ::looksLikeClassCell) >= 0.5 && FormerImportField.LAST_CLASS !in used ->
                    FormerImportField.LAST_CLASS to "তথ্য থেকে শনাক্ত (শ্রেণি)"
                else -> null
            }
            if (candidate != null) {
                assigned[c] = candidate.first
                used += candidate.first
                notes[c] = candidate.second
            }
        }

        // Step 2: Detect numeric serial vs roll columns
        for (c in 0 until colCount) {
            if (assigned[c] != null) continue
            val vals = samplesForCol[c]
            if (vals.isEmpty()) continue
            val smallInts = vals.mapNotNull { fromBn(it).trim().toIntOrNull() }
            if (smallInts.size.toDouble() / vals.size >= 0.7 && smallInts.all { it in 1..999 }) {
                val hasLaterText = (c + 1 until colCount).any { later ->
                    assigned[later] == null && samplesForCol[later].isNotEmpty()
                }
                if (c == 0 && colCount >= 2 && hasLaterText) {
                    assigned[c] = FormerImportField.IGNORE
                    notes[c] = "ক্রমিক নং (বাদ দেওয়া)"
                } else if (FormerImportField.LAST_ROLL !in used) {
                    assigned[c] = FormerImportField.LAST_ROLL
                    used += FormerImportField.LAST_ROLL
                    notes[c] = "তথ্য থেকে শনাক্ত (রোল)"
                }
            }
        }

        // Step 3: Assign remaining text columns sequentially (Name, Father, Mother, Village, Address/Note)
        val textFallbackOrder = listOf(
            FormerImportField.NAME,
            FormerImportField.FATHER,
            FormerImportField.MOTHER,
            FormerImportField.VILLAGE,
            FormerImportField.ADDRESS,
            FormerImportField.NOTE
        )
        for (c in 0 until colCount) {
            if (assigned[c] != null) continue
            val vals = samplesForCol[c]
            if (vals.isEmpty()) {
                assigned[c] = FormerImportField.IGNORE
                notes[c] = "খালি কলাম"
                continue
            }
            if (FormerImportField.NAME in used && FormerImportField.NAME_EN !in used &&
                vals.count(::looksLikeAsciiPersonText) == vals.size && c == 1
            ) {
                assigned[c] = FormerImportField.NAME_EN
                used += FormerImportField.NAME_EN
                notes[c] = "ইংরেজি নাম অনুমান"
                continue
            }
            val nextText = textFallbackOrder.firstOrNull { it !in used }
            if (nextText != null) {
                assigned[c] = nextText
                used += nextText
                notes[c] = "অবস্থান থেকে অনুমান (ম্যানুয়ালি বদলানো যাবে)"
            } else {
                assigned[c] = FormerImportField.IGNORE
                notes[c] = "অতিরিক্ত কলাম (বাদ)"
            }
        }

        return (0 until colCount).map { c ->
            FormerImportColumnAnalysis(
                columnIndex = c,
                headerText = "",
                sampleValues = samplesForCol[c].take(3),
                detectedField = assigned[c] ?: FormerImportField.IGNORE,
                autoConfidenceNote = notes[c].ifBlank { "বাদ দেওয়া" }
            )
        }
    }

    fun previewFormerStudentsImport(
        db: ChildSurveyDatabase,
        rows: List<List<String>>,
        hasHeaderRow: Boolean,
        headerRowIndex: Int,
        columnMappings: List<FormerImportField>,
        defaultExitYear: String = "",
        defaultClassLabel: String = "",
        sampleLimit: Int = 5,
        targetSurveyYear: Int = db.activeYear,
        students: List<Student> = emptyList(),
        settings: Settings = DEFAULT_SETTINGS,
        skipWithinFileDuplicates: Boolean = true,
        skipExistingFormerDuplicates: Boolean = false,
        skipCurrentActiveDuplicates: Boolean = true,
        excludedRowNumbers: Set<Int> = emptySet(),
        overrideExitYear: Boolean = false
    ): FormerImportPlanPreview {
        val result = executeFormerStudentsImportPlan(
            db = db,
            rows = rows,
            hasHeaderRow = hasHeaderRow,
            headerRowIndex = headerRowIndex,
            columnMappings = columnMappings,
            defaultExitYear = defaultExitYear,
            defaultClassLabel = defaultClassLabel,
            targetSurveyYear = targetSurveyYear,
            students = students,
            settings = settings,
            skipWithinFileDuplicates = skipWithinFileDuplicates,
            skipExistingFormerDuplicates = skipExistingFormerDuplicates,
            skipCurrentActiveDuplicates = skipCurrentActiveDuplicates,
            excludedRowNumbers = excludedRowNumbers,
            overrideExitYear = overrideExitYear,
            sampleLimit = sampleLimit,
            collectPreview = true
        )
        return result.preview
    }

    suspend fun previewFormerStudentsImportAsync(
        db: ChildSurveyDatabase,
        rows: List<List<String>>,
        hasHeaderRow: Boolean,
        headerRowIndex: Int,
        columnMappings: List<FormerImportField>,
        defaultExitYear: String = "",
        defaultClassLabel: String = "",
        sampleLimit: Int = Int.MAX_VALUE,
        targetSurveyYear: Int = db.activeYear,
        students: List<Student> = emptyList(),
        settings: Settings = DEFAULT_SETTINGS,
        skipWithinFileDuplicates: Boolean = true,
        skipExistingFormerDuplicates: Boolean = false,
        skipCurrentActiveDuplicates: Boolean = true,
        excludedRowNumbers: Set<Int> = emptySet(),
        overrideExitYear: Boolean = false,
        onProgress: ((processed: Int, total: Int, phaseBn: String) -> Unit)? = null
    ): FormerImportPlanPreview = withContext(Dispatchers.Default) {
        executeFormerStudentsImportPlanAsync(
            db = db,
            rows = rows,
            hasHeaderRow = hasHeaderRow,
            headerRowIndex = headerRowIndex,
            columnMappings = columnMappings,
            defaultExitYear = defaultExitYear,
            defaultClassLabel = defaultClassLabel,
            targetSurveyYear = targetSurveyYear,
            students = students,
            settings = settings,
            skipWithinFileDuplicates = skipWithinFileDuplicates,
            skipExistingFormerDuplicates = skipExistingFormerDuplicates,
            skipCurrentActiveDuplicates = skipCurrentActiveDuplicates,
            excludedRowNumbers = excludedRowNumbers,
            overrideExitYear = overrideExitYear,
            sampleLimit = sampleLimit,
            collectPreview = true,
            onProgress = onProgress
        ).preview
    }

    private data class ParsedFormerRowData(
        val name: String,
        val nameEn: String,
        val fatherName: String,
        val fatherEn: String,
        val motherName: String,
        val motherEn: String,
        val dob: String,
        val birthRegNo: String,
        val gender: SurveyGender,
        val specialNeeds: SurveySpecialNeedsType,
        val religion: String,
        val village: String,
        val post: String,
        val union: String,
        val upazila: String,
        val district: String,
        val birthPlace: String,
        val mobile: String,
        val addressNote: String,
        val exitYear: String,
        val lastClassLabel: String,
        val lastRollNo: String,
        val currentStatusNote: String
    )

    private class FormerColumnExtractor(columnMappings: List<FormerImportField>) {
        private val fieldPositions: Array<IntArray?> = arrayOfNulls(FormerImportField.entries.size)
        private val buckets = Array(FormerImportField.entries.size) { StringBuilder() }

        init {
            val grouped = Array(FormerImportField.entries.size) { mutableListOf<Int>() }
            columnMappings.forEachIndexed { colIdx, field ->
                if (field != FormerImportField.IGNORE) {
                    grouped[field.ordinal].add(colIdx)
                }
            }
            for (f in FormerImportField.entries) {
                val list = grouped[f.ordinal]
                if (list.isNotEmpty()) {
                    fieldPositions[f.ordinal] = list.toIntArray()
                }
            }
        }

        fun valueFor(row: List<String>, field: FormerImportField): String {
            val cols = fieldPositions[field.ordinal] ?: return ""
            if (cols.size == 1) {
                return row.getOrNull(cols[0])?.trim().orEmpty()
            }
            val sb = buckets[field.ordinal]
            sb.setLength(0)
            for (c in cols) {
                val v = row.getOrNull(c)?.trim().orEmpty()
                if (v.isNotEmpty()) {
                    if (sb.isNotEmpty()) sb.append(' ')
                    sb.append(v)
                }
            }
            return sb.toString()
        }
    }

    private fun parseMappedFormerRow(
        row: List<String>,
        extractor: FormerColumnExtractor,
        preferMonthFirst: Boolean,
        chosenDefaultSession: String,
        defaultClassLabel: String,
        overrideExitYear: Boolean = false
    ): ParsedFormerRowData? {
        val rawNameBn = extractor.valueFor(row, FormerImportField.NAME)
        val nameEn = extractor.valueFor(row, FormerImportField.NAME_EN)
        val resolvedName = rawNameBn.ifBlank { nameEn }
        if (resolvedName.isBlank()) return null

        val rawDob = extractor.valueFor(row, FormerImportField.DOB)
        val parsedDob = if (rawDob.isNotEmpty()) {
            ChildSurveyEngine.parseSurveyDate(rawDob, preferMonthFirst = preferMonthFirst)
        } else null
        val cleanDob = parsedDob?.toAsciiDdMmYyyy() ?: rawDob
        val rawBrn = extractor.valueFor(row, FormerImportField.BRN)
        val brn = rawBrn
            .takeUnless { it == "0" || it.equals("H", ignoreCase = true) || it == "-" }
            .orEmpty()
        val mobile = normalizeImportedMobile(extractor.valueFor(row, FormerImportField.MOBILE))
        val cls = extractor.valueFor(row, FormerImportField.LAST_CLASS).ifBlank { defaultClassLabel }
        val rawSessionText = extractor.valueFor(row, FormerImportField.EXIT_YEAR)
        val year = if (overrideExitYear && chosenDefaultSession.isNotEmpty()) {
            chosenDefaultSession
        } else if (rawSessionText.isNotEmpty()) {
            val normalizedSessionCell = fromBn(rawSessionText).trim()
            val rawExitYear = normalizedSessionCell
                .filter { it.isDigit() }
                .takeIf { it.length == 4 && normalizedSessionCell.length == 4 }
                ?: normalizedSessionCell.ifBlank { rawSessionText }
            rawExitYear.ifBlank { chosenDefaultSession }
        } else {
            chosenDefaultSession
        }

        return ParsedFormerRowData(
            name = resolvedName,
            nameEn = nameEn,
            fatherName = extractor.valueFor(row, FormerImportField.FATHER),
            fatherEn = extractor.valueFor(row, FormerImportField.FATHER_EN),
            motherName = extractor.valueFor(row, FormerImportField.MOTHER),
            motherEn = extractor.valueFor(row, FormerImportField.MOTHER_EN),
            dob = cleanDob,
            birthRegNo = brn,
            gender = SurveyGender.fromIdOrLabel(extractor.valueFor(row, FormerImportField.GENDER)),
            specialNeeds = SurveySpecialNeedsType.fromIdOrLabel(extractor.valueFor(row, FormerImportField.SPECIAL_NEEDS)),
            religion = extractor.valueFor(row, FormerImportField.RELIGION),
            village = extractor.valueFor(row, FormerImportField.VILLAGE),
            post = extractor.valueFor(row, FormerImportField.POST),
            union = extractor.valueFor(row, FormerImportField.UNION),
            upazila = extractor.valueFor(row, FormerImportField.UPAZILA),
            district = extractor.valueFor(row, FormerImportField.DISTRICT),
            birthPlace = extractor.valueFor(row, FormerImportField.BIRTH_PLACE),
            mobile = mobile,
            addressNote = extractor.valueFor(row, FormerImportField.ADDRESS),
            exitYear = year,
            lastClassLabel = cls,
            lastRollNo = extractor.valueFor(row, FormerImportField.LAST_ROLL),
            currentStatusNote = extractor.valueFor(row, FormerImportField.NOTE)
        )
    }

    private fun mergeFormerStudentRecord(
        parsed: ParsedFormerRowData,
        existing: SurveyFormerStudent?,
        idAllocator: ChildSurveyEngine.FormerStudentIdAllocator
    ): SurveyFormerStudent {
        return SurveyFormerStudent(
            id = existing?.id ?: idAllocator.nextId(),
            name = parsed.name.ifBlank { existing?.name.orEmpty() },
            nameEn = parsed.nameEn.ifBlank { existing?.nameEn.orEmpty() },
            fatherName = parsed.fatherName.ifBlank { existing?.fatherName.orEmpty() },
            fatherEn = parsed.fatherEn.ifBlank { existing?.fatherEn.orEmpty() },
            motherName = parsed.motherName.ifBlank { existing?.motherName.orEmpty() },
            motherEn = parsed.motherEn.ifBlank { existing?.motherEn.orEmpty() },
            dob = parsed.dob.ifBlank { existing?.dob.orEmpty() },
            birthRegNo = parsed.birthRegNo.ifBlank { existing?.birthRegNo.orEmpty() },
            gender = if (parsed.gender != SurveyGender.UNKNOWN) parsed.gender else (existing?.gender ?: SurveyGender.UNKNOWN),
            specialNeeds = if (parsed.specialNeeds != SurveySpecialNeedsType.NONE) parsed.specialNeeds else (existing?.specialNeeds ?: SurveySpecialNeedsType.NONE),
            religion = parsed.religion.ifBlank { existing?.religion.orEmpty() }.ifBlank { "ইসলাম" },
            village = parsed.village.ifBlank { existing?.village.orEmpty() },
            post = parsed.post.ifBlank { existing?.post.orEmpty() },
            union = parsed.union.ifBlank { existing?.union.orEmpty() },
            upazila = parsed.upazila.ifBlank { existing?.upazila.orEmpty() },
            district = parsed.district.ifBlank { existing?.district.orEmpty() },
            birthPlace = parsed.birthPlace.ifBlank { existing?.birthPlace.orEmpty() },
            mobile = parsed.mobile.ifBlank { existing?.mobile.orEmpty() },
            addressNote = parsed.addressNote.ifBlank { existing?.addressNote.orEmpty() },
            exitYear = parsed.exitYear.ifBlank { existing?.exitYear.orEmpty() },
            lastClassLabel = parsed.lastClassLabel.ifBlank { existing?.lastClassLabel.orEmpty() },
            lastRollNo = parsed.lastRollNo.ifBlank { existing?.lastRollNo.orEmpty() },
            currentStatusNote = parsed.currentStatusNote.ifBlank { existing?.currentStatusNote.orEmpty() },
            linkedStudentId = existing?.linkedStudentId.orEmpty(),
            updatedAtMs = System.currentTimeMillis()
        )
    }

    private data class FormerImportExecutionResult(
        val outcome: SurveyFormerImportOutcome,
        val preview: FormerImportPlanPreview
    )

    private fun parsedRowAsTempFormer(parsed: ParsedFormerRowData, tempId: String): SurveyFormerStudent =
        SurveyFormerStudent(
            id = tempId,
            name = parsed.name,
            nameEn = parsed.nameEn,
            fatherName = parsed.fatherName,
            fatherEn = parsed.fatherEn,
            motherName = parsed.motherName,
            motherEn = parsed.motherEn,
            dob = parsed.dob,
            birthRegNo = parsed.birthRegNo,
            gender = parsed.gender,
            specialNeeds = parsed.specialNeeds,
            religion = parsed.religion.ifBlank { "ইসলাম" },
            village = parsed.village,
            post = parsed.post,
            union = parsed.union,
            upazila = parsed.upazila,
            district = parsed.district,
            birthPlace = parsed.birthPlace,
            mobile = parsed.mobile,
            addressNote = parsed.addressNote,
            exitYear = parsed.exitYear,
            lastClassLabel = parsed.lastClassLabel,
            lastRollNo = parsed.lastRollNo,
            currentStatusNote = parsed.currentStatusNote
        )

    private class FormerImportPlanSession(
        private val db: ChildSurveyDatabase,
        rows: List<List<String>>,
        private val hasHeaderRow: Boolean,
        headerRowIndex: Int,
        columnMappings: List<FormerImportField>,
        defaultExitYear: String,
        defaultClassLabel: String,
        targetSurveyYear: Int,
        students: List<Student>,
        settings: Settings,
        private val skipWithinFileDuplicates: Boolean,
        private val skipExistingFormerDuplicates: Boolean,
        private val skipCurrentActiveDuplicates: Boolean,
        private val excludedRowNumbers: Set<Int>,
        private val overrideExitYear: Boolean,
        private val sampleLimit: Int,
        private val collectPreview: Boolean
    ) {
        val safeHeaderIdx = if (hasHeaderRow && rows.isNotEmpty()) headerRowIndex.coerceIn(0, rows.lastIndex) else 0
        val dataRows: List<List<String>> = if (rows.isEmpty()) emptyList()
        else if (hasHeaderRow) rows.subList(safeHeaderIdx + 1, rows.size) else rows
        val totalRows: Int get() = dataRows.size

        private val extractor = FormerColumnExtractor(columnMappings)
        private val chosenDefaultSession = fromBn(defaultExitYear).trim().ifBlank { defaultExitYear.trim() }
        private val cleanDefaultClass = defaultClassLabel.trim()
        private val preferMonthFirst: Boolean
        private val working = db.formerStudents.toMutableList()
        private val workingPosById = HashMap<String, Int>(working.size * 2 + 16).apply {
            working.forEachIndexed { idx, r -> put(r.id, idx) }
        }
        private val idAllocator = ChildSurveyEngine.FormerStudentIdAllocator(working)
        private val withinFileIndex = if (skipWithinFileDuplicates) {
            ChildSurveyEngine.FormerStudentMatchIndex(emptyList())
        } else null
        private val currentActiveIndex = if (skipCurrentActiveDuplicates) {
            ChildSurveyEngine.CurrentActiveMatchIndex(
                db = db,
                targetSurveyYear = targetSurveyYear,
                students = students,
                settings = settings
            )
        } else null
        private val existingFormerIndex = ChildSurveyEngine.FormerStudentMatchIndex(working)

        private var importedCount = 0
        private var updatedCount = 0
        private var skippedBlankCount = 0
        private var partialCount = 0
        private var skippedWithinFileCount = 0
        private var skippedExistingFormerCount = 0
        private var skippedCurrentActiveCount = 0
        private var excludedCount = 0
        private val allReadyRows = if (collectPreview) ArrayList<FormerImportPreviewRow>(totalRows) else mutableListOf()
        private val allSkippedRows = if (collectPreview) ArrayList<FormerImportPreviewRow>() else mutableListOf()
        private val allExcludedRows = if (collectPreview) ArrayList<FormerImportPreviewRow>() else mutableListOf()

        init {
            val dobCol = columnMappings.indexOfFirst { it == FormerImportField.DOB }.takeIf { it >= 0 }
            preferMonthFirst = if (dobCol == null) false else dataRows.any { r ->
                val rawDob = r.getOrNull(dobCol).orEmpty()
                if (rawDob.isBlank()) return@any false
                val parts = fromBn(rawDob).trim().split('/', '-', '.')
                parts.size == 3 && (parts[1].toIntOrNull() ?: 0) > 12 && (parts[0].toIntOrNull() ?: 0) in 1..12
            }
        }

        fun processRange(startIdx: Int, endExclusive: Int) {
            val rowOffset = if (hasHeaderRow) safeHeaderIdx + 2 else 1
            for (idx in startIdx until endExclusive) {
                val row = dataRows[idx]
                val sourceRowNo = rowOffset + idx
                val parsed = parseMappedFormerRow(
                    row = row,
                    extractor = extractor,
                    preferMonthFirst = preferMonthFirst,
                    chosenDefaultSession = chosenDefaultSession,
                    defaultClassLabel = cleanDefaultClass,
                    overrideExitYear = overrideExitYear
                )
                if (parsed == null) {
                    skippedBlankCount++
                    continue
                }

                val batchSnapshot = parsedRowAsTempFormer(parsed, "BATCH_$idx")
                if (sourceRowNo in excludedRowNumbers) {
                    excludedCount++
                    if (collectPreview) {
                        val missing = ChildSurveyEngine.missingFormerStudentFieldLabels(batchSnapshot)
                        allExcludedRows += FormerImportPreviewRow(
                            sourceRowNumber = sourceRowNo,
                            record = batchSnapshot,
                            isUpdate = false,
                            isPartial = missing.isNotEmpty(),
                            missingSummary = missing,
                            status = FormerImportRowStatus.EXCLUDED_BY_USER,
                            duplicateReasonBn = "ব্যবহারকারী কর্তৃক বাদ দেওয়া হয়েছে"
                        )
                    }
                    continue
                }

                // Stage 1: Within-file duplicate check (O(1) hash lookup)
                if (withinFileIndex != null) {
                    val withinHit = withinFileIndex.findMatch(
                        name = parsed.name,
                        nameEn = parsed.nameEn,
                        fatherName = parsed.fatherName,
                        fatherEn = parsed.fatherEn,
                        motherName = parsed.motherName,
                        motherEn = parsed.motherEn,
                        birthRegNo = parsed.birthRegNo,
                        mobile = parsed.mobile,
                        dob = parsed.dob,
                        village = parsed.village,
                        exitYear = parsed.exitYear,
                        lastClassLabel = parsed.lastClassLabel,
                        lastRollNo = parsed.lastRollNo
                    )
                    if (withinHit != null) {
                        skippedWithinFileCount++
                        if (collectPreview) {
                            val missing = ChildSurveyEngine.missingFormerStudentFieldLabels(batchSnapshot)
                            allSkippedRows += FormerImportPreviewRow(
                                sourceRowNumber = sourceRowNo,
                                record = batchSnapshot,
                                isUpdate = false,
                                isPartial = missing.isNotEmpty(),
                                missingSummary = missing,
                                status = FormerImportRowStatus.SKIP_WITHIN_FILE_DUPLICATE,
                                duplicateReasonBn = "ফাইলের ভেতরে একই শিক্ষার্থী আগেই পাওয়া গেছে"
                            )
                        }
                        continue
                    }
                    withinFileIndex.addOrUpdate(batchSnapshot)
                }

                // Stage 2: Duplicate against current enrolled school students or active survey children (O(1) hash lookup)
                if (currentActiveIndex != null) {
                    val currentHit = currentActiveIndex.findMatch(
                        name = parsed.name,
                        nameEn = parsed.nameEn,
                        fatherName = parsed.fatherName,
                        fatherEn = parsed.fatherEn,
                        motherName = parsed.motherName,
                        motherEn = parsed.motherEn,
                        dob = parsed.dob,
                        birthRegNo = parsed.birthRegNo,
                        mobile = parsed.mobile,
                        village = parsed.village
                    )
                    if (currentHit != null) {
                        skippedCurrentActiveCount++
                        if (collectPreview) {
                            val missing = ChildSurveyEngine.missingFormerStudentFieldLabels(batchSnapshot)
                            allSkippedRows += FormerImportPreviewRow(
                                sourceRowNumber = sourceRowNo,
                                record = batchSnapshot,
                                isUpdate = false,
                                isPartial = missing.isNotEmpty(),
                                missingSummary = missing,
                                status = FormerImportRowStatus.SKIP_CURRENT_ACTIVE_DUPLICATE,
                                duplicateReasonBn = "${currentHit.sourceLabelBn} — ${currentHit.reasonBn}"
                            )
                        }
                        continue
                    }
                }

                // Stage 3: Duplicate against existing former students database (O(1) hash lookup)
                val existing = existingFormerIndex.findMatch(
                    name = parsed.name,
                    nameEn = parsed.nameEn,
                    fatherName = parsed.fatherName,
                    fatherEn = parsed.fatherEn,
                    motherName = parsed.motherName,
                    motherEn = parsed.motherEn,
                    birthRegNo = parsed.birthRegNo,
                    mobile = parsed.mobile,
                    dob = parsed.dob,
                    village = parsed.village,
                    exitYear = parsed.exitYear,
                    lastClassLabel = parsed.lastClassLabel,
                    lastRollNo = parsed.lastRollNo
                )

                if (existing != null && skipExistingFormerDuplicates) {
                    skippedExistingFormerCount++
                    if (collectPreview) {
                        val missing = ChildSurveyEngine.missingFormerStudentFieldLabels(batchSnapshot)
                        val yearNote = existing.exitYear.trim().takeIf { it.isNotEmpty() }?.let { " (${bn(it)})" }.orEmpty()
                        allSkippedRows += FormerImportPreviewRow(
                            sourceRowNumber = sourceRowNo,
                            record = batchSnapshot,
                            isUpdate = false,
                            isPartial = missing.isNotEmpty(),
                            missingSummary = missing,
                            status = FormerImportRowStatus.SKIP_EXISTING_FORMER_DUPLICATE,
                            duplicateReasonBn = "আগেই প্রাক্তন তালিকায় আছে$yearNote"
                        )
                    }
                    continue
                }

                val nextRecord = mergeFormerStudentRecord(parsed, existing, idAllocator)
                val missing = ChildSurveyEngine.missingFormerStudentFieldLabels(nextRecord)
                val isPartial = missing.isNotEmpty()
                if (isPartial) partialCount++
                if (existing == null) {
                    workingPosById[nextRecord.id] = working.size
                    working += nextRecord
                    importedCount++
                } else {
                    val existIdx = workingPosById[existing.id] ?: -1
                    if (existIdx >= 0) {
                        working[existIdx] = nextRecord
                    } else {
                        workingPosById[nextRecord.id] = working.size
                        working += nextRecord
                    }
                    updatedCount++
                }
                existingFormerIndex.addOrUpdate(nextRecord)

                if (collectPreview) {
                    allReadyRows += FormerImportPreviewRow(
                        sourceRowNumber = sourceRowNo,
                        record = nextRecord,
                        isUpdate = existing != null,
                        isPartial = isPartial,
                        missingSummary = missing,
                        status = if (existing != null) FormerImportRowStatus.UPDATE_EXISTING_FORMER else FormerImportRowStatus.NEW_RECORD
                    )
                }
            }
        }

        fun buildResult(): FormerImportExecutionResult {
            val updatedDb = if (importedCount > 0 || updatedCount > 0) {
                db.copy(
                    formerStudents = working,
                    updatedAtMs = System.currentTimeMillis()
                )
            } else {
                db
            }
            val cappedSamples = if (sampleLimit > 0) allReadyRows.take(sampleLimit) else emptyList()
            val cappedSkippedSamples = if (sampleLimit > 0) allSkippedRows.take(sampleLimit) else emptyList()

            return FormerImportExecutionResult(
                outcome = SurveyFormerImportOutcome(
                    updatedDb = updatedDb,
                    importedCount = importedCount,
                    updatedCount = updatedCount,
                    skippedWithinFileDuplicateCount = skippedWithinFileCount,
                    skippedExistingFormerDuplicateCount = skippedExistingFormerCount,
                    skippedCurrentActiveDuplicateCount = skippedCurrentActiveCount
                ),
                preview = FormerImportPlanPreview(
                    totalDataRows = dataRows.size,
                    readyNewCount = importedCount,
                    readyUpdateCount = updatedCount,
                    skippedBlankNameCount = skippedBlankCount,
                    partialCount = partialCount,
                    sampleRows = cappedSamples,
                    skippedWithinFileDuplicateCount = skippedWithinFileCount,
                    skippedExistingFormerDuplicateCount = skippedExistingFormerCount,
                    skippedCurrentActiveDuplicateCount = skippedCurrentActiveCount,
                    skippedSampleRows = cappedSkippedSamples,
                    readyRows = allReadyRows,
                    skippedRows = allSkippedRows,
                    excludedRows = allExcludedRows,
                    skippedExcludedCount = excludedCount
                )
            )
        }
    }

    private fun executeFormerStudentsImportPlan(
        db: ChildSurveyDatabase,
        rows: List<List<String>>,
        hasHeaderRow: Boolean,
        headerRowIndex: Int,
        columnMappings: List<FormerImportField>,
        defaultExitYear: String,
        defaultClassLabel: String,
        targetSurveyYear: Int,
        students: List<Student>,
        settings: Settings,
        skipWithinFileDuplicates: Boolean,
        skipExistingFormerDuplicates: Boolean,
        skipCurrentActiveDuplicates: Boolean,
        excludedRowNumbers: Set<Int> = emptySet(),
        overrideExitYear: Boolean = false,
        sampleLimit: Int,
        collectPreview: Boolean
    ): FormerImportExecutionResult {
        if (rows.isEmpty()) {
            return FormerImportExecutionResult(
                outcome = SurveyFormerImportOutcome(db, 0, 0),
                preview = FormerImportPlanPreview(0, 0, 0, 0, 0, emptyList())
            )
        }
        val session = FormerImportPlanSession(
            db = db,
            rows = rows,
            hasHeaderRow = hasHeaderRow,
            headerRowIndex = headerRowIndex,
            columnMappings = columnMappings,
            defaultExitYear = defaultExitYear,
            defaultClassLabel = defaultClassLabel,
            targetSurveyYear = targetSurveyYear,
            students = students,
            settings = settings,
            skipWithinFileDuplicates = skipWithinFileDuplicates,
            skipExistingFormerDuplicates = skipExistingFormerDuplicates,
            skipCurrentActiveDuplicates = skipCurrentActiveDuplicates,
            excludedRowNumbers = excludedRowNumbers,
            overrideExitYear = overrideExitYear,
            sampleLimit = sampleLimit,
            collectPreview = collectPreview
        )
        if (session.totalRows > 0) {
            session.processRange(0, session.totalRows)
        }
        return session.buildResult()
    }

    private suspend fun executeFormerStudentsImportPlanAsync(
        db: ChildSurveyDatabase,
        rows: List<List<String>>,
        hasHeaderRow: Boolean,
        headerRowIndex: Int,
        columnMappings: List<FormerImportField>,
        defaultExitYear: String,
        defaultClassLabel: String,
        targetSurveyYear: Int,
        students: List<Student>,
        settings: Settings,
        skipWithinFileDuplicates: Boolean,
        skipExistingFormerDuplicates: Boolean,
        skipCurrentActiveDuplicates: Boolean,
        excludedRowNumbers: Set<Int> = emptySet(),
        overrideExitYear: Boolean = false,
        sampleLimit: Int,
        collectPreview: Boolean,
        chunkSize: Int = 60,
        onProgress: ((processed: Int, total: Int, phaseBn: String) -> Unit)? = null
    ): FormerImportExecutionResult {
        if (rows.isEmpty()) {
            return FormerImportExecutionResult(
                outcome = SurveyFormerImportOutcome(db, 0, 0),
                preview = FormerImportPlanPreview(0, 0, 0, 0, 0, emptyList())
            )
        }
        onProgress?.invoke(0, rows.size, "ইনডেক্স প্রস্তুত হচ্ছে...")
        yield()
        val session = FormerImportPlanSession(
            db = db,
            rows = rows,
            hasHeaderRow = hasHeaderRow,
            headerRowIndex = headerRowIndex,
            columnMappings = columnMappings,
            defaultExitYear = defaultExitYear,
            defaultClassLabel = defaultClassLabel,
            targetSurveyYear = targetSurveyYear,
            students = students,
            settings = settings,
            skipWithinFileDuplicates = skipWithinFileDuplicates,
            skipExistingFormerDuplicates = skipExistingFormerDuplicates,
            skipCurrentActiveDuplicates = skipCurrentActiveDuplicates,
            excludedRowNumbers = excludedRowNumbers,
            overrideExitYear = overrideExitYear,
            sampleLimit = sampleLimit,
            collectPreview = collectPreview
        )
        val total = session.totalRows
        if (total == 0) return session.buildResult()

        var start = 0
        val step = chunkSize.coerceAtLeast(10)
        while (start < total) {
            val end = minOf(start + step, total)
            session.processRange(start, end)
            start = end
            onProgress?.invoke(
                end,
                total,
                "ধাপে ধাপে প্রসেস হচ্ছে: ${bn(end.toString())}/${bn(total.toString())} জন"
            )
            if (start < total) {
                yield()
            }
        }
        return session.buildResult()
    }

    fun importFormerStudentsWithMapping(
        db: ChildSurveyDatabase,
        rows: List<List<String>>,
        hasHeaderRow: Boolean,
        headerRowIndex: Int,
        columnMappings: List<FormerImportField>,
        defaultExitYear: String = "",
        defaultClassLabel: String = "",
        targetSurveyYear: Int = db.activeYear,
        students: List<Student> = emptyList(),
        settings: Settings = DEFAULT_SETTINGS,
        skipWithinFileDuplicates: Boolean = true,
        skipExistingFormerDuplicates: Boolean = false,
        skipCurrentActiveDuplicates: Boolean = true,
        excludedRowNumbers: Set<Int> = emptySet(),
        overrideExitYear: Boolean = false
    ): SurveyFormerImportOutcome {
        return executeFormerStudentsImportPlan(
            db = db,
            rows = rows,
            hasHeaderRow = hasHeaderRow,
            headerRowIndex = headerRowIndex,
            columnMappings = columnMappings,
            defaultExitYear = defaultExitYear,
            defaultClassLabel = defaultClassLabel,
            targetSurveyYear = targetSurveyYear,
            students = students,
            settings = settings,
            skipWithinFileDuplicates = skipWithinFileDuplicates,
            skipExistingFormerDuplicates = skipExistingFormerDuplicates,
            skipCurrentActiveDuplicates = skipCurrentActiveDuplicates,
            excludedRowNumbers = excludedRowNumbers,
            overrideExitYear = overrideExitYear,
            sampleLimit = 0,
            collectPreview = false
        ).outcome
    }

    suspend fun importFormerStudentsWithMappingAsync(
        db: ChildSurveyDatabase,
        rows: List<List<String>>,
        hasHeaderRow: Boolean,
        headerRowIndex: Int,
        columnMappings: List<FormerImportField>,
        defaultExitYear: String = "",
        defaultClassLabel: String = "",
        targetSurveyYear: Int = db.activeYear,
        students: List<Student> = emptyList(),
        settings: Settings = DEFAULT_SETTINGS,
        skipWithinFileDuplicates: Boolean = true,
        skipExistingFormerDuplicates: Boolean = false,
        skipCurrentActiveDuplicates: Boolean = true,
        excludedRowNumbers: Set<Int> = emptySet(),
        overrideExitYear: Boolean = false,
        onProgress: ((processed: Int, total: Int, phaseBn: String) -> Unit)? = null
    ): SurveyFormerImportOutcome = withContext(Dispatchers.Default) {
        executeFormerStudentsImportPlanAsync(
            db = db,
            rows = rows,
            hasHeaderRow = hasHeaderRow,
            headerRowIndex = headerRowIndex,
            columnMappings = columnMappings,
            defaultExitYear = defaultExitYear,
            defaultClassLabel = defaultClassLabel,
            targetSurveyYear = targetSurveyYear,
            students = students,
            settings = settings,
            skipWithinFileDuplicates = skipWithinFileDuplicates,
            skipExistingFormerDuplicates = skipExistingFormerDuplicates,
            skipCurrentActiveDuplicates = skipCurrentActiveDuplicates,
            excludedRowNumbers = excludedRowNumbers,
            overrideExitYear = overrideExitYear,
            sampleLimit = 0,
            collectPreview = false,
            onProgress = onProgress
        ).outcome
    }

    fun importFormerStudentsDelimitedText(
        db: ChildSurveyDatabase,
        rawText: String,
        defaultExitYear: String = "",
        defaultClassLabel: String = "",
        targetSurveyYear: Int = db.activeYear,
        students: List<Student> = emptyList(),
        settings: Settings = DEFAULT_SETTINGS,
        skipWithinFileDuplicates: Boolean = true,
        skipExistingFormerDuplicates: Boolean = false,
        skipCurrentActiveDuplicates: Boolean = true
    ): SurveyFormerImportOutcome {
        val analysis = analyzeFormerStudentDelimitedText(rawText)
        if (analysis.rows.isEmpty()) {
            return SurveyFormerImportOutcome(db, 0, 0)
        }
        return importFormerStudentsWithMapping(
            db = db,
            rows = analysis.rows,
            hasHeaderRow = analysis.hasHeaderRow,
            headerRowIndex = analysis.headerRowIndex,
            columnMappings = analysis.columns.map { it.detectedField },
            defaultExitYear = defaultExitYear,
            defaultClassLabel = defaultClassLabel,
            targetSurveyYear = targetSurveyYear,
            students = students,
            settings = settings,
            skipWithinFileDuplicates = skipWithinFileDuplicates,
            skipExistingFormerDuplicates = skipExistingFormerDuplicates,
            skipCurrentActiveDuplicates = skipCurrentActiveDuplicates
        )
    }

    fun exportFormerStudentsCsv(formerStudents: List<SurveyFormerStudent>): String {
        fun esc(v: String): String {
            val clean = v.replace("\r", " ").replace("\n", " ")
            return if (clean.contains(',') || clean.contains('"')) "\"${clean.replace("\"", "\"\"")}\"" else clean
        }
        val headers = listOf(
            "নাম", "পিতার নাম", "মাতার নাম", "জন্মতারিখ", "জন্মনিবন্ধন নম্বর",
            "মোবাইল নম্বর", "গ্রাম", "শেষ শ্রেণি", "রোল", "সেশন",
            "লিঙ্গ", "বিশেষ চাহিদা", "ধর্ম", "ডাকঘর", "ইউনিয়ন", "উপজেলা", "জেলা", "মন্তব্য"
        )
        return buildString {
            appendLine(headers.joinToString(",") { esc(it) })
            formerStudents.forEach { f ->
                val cells = listOf(
                    f.name,
                    f.fatherName,
                    f.motherName,
                    f.dob,
                    f.birthRegNo,
                    f.mobile,
                    f.village,
                    f.lastClassLabel,
                    f.lastRollNo,
                    f.exitYear,
                    f.gender.labelBn,
                    f.specialNeeds.shortBn,
                    f.religion,
                    f.post,
                    f.union,
                    f.upazila,
                    f.district,
                    f.currentStatusNote
                )
                appendLine(cells.joinToString(",") { esc(it) })
            }
        }.trim()
    }
}

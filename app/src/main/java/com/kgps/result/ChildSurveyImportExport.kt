package com.kgps.result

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
    val updatedCount: Int
)

object ChildSurveyImportExport {

    fun parseDelimitedRows(rawText: String): List<List<String>> {
        val lines = rawText.replace("\r\n", "\n").replace("\r", "\n")
            .split('\n')
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val firstLine = lines.first()
        val tabCount = firstLine.count { it == '\t' }
        val commaCount = firstLine.count { it == ',' }
        val delimiter = if (tabCount >= commaCount && tabCount > 0) '\t' else ','

        return lines.map { line -> splitDelimitedLine(line, delimiter) }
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

        val firstRow = rows.first()
        val hasHeader = firstRow.any { cell ->
            val low = cell.lowercase(Locale.ROOT)
            low.contains("unique") || low.contains("নাম") || low.contains("পিতা") ||
                low.contains("জন্ম") || low.contains("শ্রেণি") || low.contains("survey")
        }
        val header = if (hasHeader) firstRow else emptyList()
        val dataRows = if (hasHeader) rows.drop(1) else rows

        fun colIdx(vararg keywords: String, fallback: Int? = null): Int? {
            if (header.isNotEmpty()) {
                val idx = header.indexOfFirst { h ->
                    val low = h.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
                    keywords.any { kw -> low.contains(kw) }
                }
                if (idx >= 0) return idx
            }
            return fallback
        }

        val idxId = colIdx("unique", "surveyid", "studentid", "id", fallback = 0)
        val idxClass = colIdx("শ্রেণি", "শ্রেণী", "class", fallback = 1)
        val idxRoll = colIdx("রোল", "roll", fallback = 2)
        val idxName = colIdx("শিক্ষার্থীর নাম", "নাম", "name", fallback = 3)
        val idxFather = colIdx("পিতা", "father", fallback = 4)
        val idxMother = colIdx("মাতা", "mother", fallback = 5)
        val idxDob = colIdx("জন্মতারিখ", "জন্ম তারিখ", "dob", "birth date", fallback = 6)
        val idxAge = colIdx("বয়স", "বয়স", "age", fallback = 7)
        val idxMobile = colIdx("মোবাইল", "mobile", "phone", fallback = 8)
        val idxVillage = colIdx("গ্রাম", "village", fallback = 9)
        val idxYear = colIdx("শিক্ষাবর্ষ", "survey year", "সাল", "year", fallback = 10)
        val idxAddress = colIdx("ঠিকানা", "address", fallback = 11)
        val idxBrn = colIdx("জন্মনিবন্ধন", "জন্ম নিবন্ধন", "brn", fallback = 12)
        val idxGender = colIdx("লিঙ্গ", "gender", fallback = 13)
        val idxSpecial = colIdx("বিশেষ চাহিদা", "special", fallback = 14)
        val idxStatus = colIdx("শিক্ষা অবস্থা", "অবস্থা", "status", fallback = null)
        val idxInstitution = colIdx("প্রতিষ্ঠান", "বিদ্যালয়", "বিদ্যালয়", "institution", "school", fallback = null)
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

        val newlyCreatedHhIds = hashSetOf<String>()
        dataRows.forEach { row ->
            fun cell(idx: Int?): String = idx?.let { row.getOrNull(it) }?.trim().orEmpty()
            val name = cell(idxName)
            if (name.isBlank()) return@forEach

            val rawId = cell(idxId)
            val childId = rawId.ifBlank { ChildSurveyEngine.generateSurveyId(childrenById.values.toList()) }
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
            val special = SurveySpecialNeedsType.fromIdOrLabel(cell(idxSpecial))
            val rawStatus = cell(idxStatus)
            val rawInstitution = cell(idxInstitution)
            val rawAttends = cell(idxAttends)
            val rawDropoutReason = cell(idxDropoutReason)
            val rawEntryDate = cell(idxEntryDate)
            val rawRemarks = cell(idxRemarks)

            val resolvedStatus = when {
                rawStatus.contains("অন্য") -> SurveyEducationStatus.OTHER_SCHOOL
                rawStatus.contains("অভর্তি") -> SurveyEducationStatus.NOT_ENROLLED
                rawStatus.contains("ঝরে") -> SurveyEducationStatus.DROPOUT
                rawStatus.contains("প্রাক্তন") || rawStatus.equals("hold", ignoreCase = true) ||
                    rawClass.equals("hold", ignoreCase = true) -> SurveyEducationStatus.HOLD_OR_COMPLETED
                rawClass.contains("অভর্তি") -> SurveyEducationStatus.NOT_ENROLLED
                rawInstitution.isNotBlank() && rawInstitution != ownSchoolName -> SurveyEducationStatus.OTHER_SCHOOL
                else -> SurveyEducationStatus.OWN_SCHOOL
            }

            val resolvedInst = when {
                rawInstitution.isNotBlank() -> rawInstitution
                resolvedStatus == SurveyEducationStatus.OWN_SCHOOL -> ownSchoolName
                else -> ""
            }

            val existingChild = childrenById[childId]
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

            val nextChild = SurveyChildRecord(
                id = childId,
                householdId = hhId,
                name = name,
                fatherName = father.ifBlank { existingChild?.fatherName.orEmpty() },
                motherName = mother.ifBlank { existingChild?.motherName.orEmpty() },
                dob = cleanDob.ifBlank { existingChild?.dob.orEmpty() },
                birthRegNo = brn.ifBlank { existingChild?.birthRegNo.orEmpty() },
                gender = if (gender != SurveyGender.UNKNOWN) gender else (existingChild?.gender ?: SurveyGender.UNKNOWN),
                specialNeeds = if (special != SurveySpecialNeedsType.NONE) special else (existingChild?.specialNeeds ?: SurveySpecialNeedsType.NONE),
                religion = existingChild?.religion ?: "ইসলাম",
                village = village.ifBlank { existingChild?.village.orEmpty() },
                mobile = mobile.ifBlank { existingChild?.mobile.orEmpty() },
                addressNote = addr.ifBlank { existingChild?.addressNote.orEmpty() },
                linkedStudentId = existingChild?.linkedStudentId.orEmpty(),
                createdYear = existingChild?.createdYear ?: rowYear
            )
            if (existingChild == null) importedCount++ else updatedCount++
            childrenById[childId] = nextChild

            val snapKey = "${rowYear}_$childId"
            val existingSnap = snapshotsByKey[snapKey]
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
                classLabel = rawClass,
                rollNo = roll,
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

    fun importFormerStudentsDelimitedText(
        db: ChildSurveyDatabase,
        rawText: String,
        defaultExitYear: String = ""
    ): SurveyFormerImportOutcome {
        val rows = parseDelimitedRows(rawText)
        if (rows.isEmpty()) {
            return SurveyFormerImportOutcome(db, 0, 0)
        }

        val firstRow = rows.first()
        val hasHeader = firstRow.any { cell ->
            val low = cell.lowercase(Locale.ROOT)
            low.contains("নাম") || low.contains("name") || low.contains("পিতা") ||
                low.contains("father") || low.contains("মাতা") || low.contains("mother") ||
                low.contains("জন্ম") || low.contains("শ্রেণি") || low.contains("সাল") || low.contains("year")
        }
        val header = if (hasHeader) firstRow else emptyList()
        val dataRows = if (hasHeader) rows.drop(1) else rows

        fun colIdx(vararg keywords: String, fallback: Int? = null): Int? {
            if (header.isNotEmpty()) {
                val idx = header.indexOfFirst { h ->
                    val low = h.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
                    keywords.any { kw -> low.contains(kw) }
                }
                if (idx >= 0) return idx
            }
            return fallback
        }

        // Standard 10-column fallback: নাম, পিতা, মাতা, জন্মতারিখ, জন্মনিবন্ধন, মোবাইল, গ্রাম, শেষ শ্রেণি, রোল, বিদায়ের সাল
        val idxName = colIdx("শিক্ষার্থীর নাম", "নাম", "name", fallback = 0)
        val idxFather = colIdx("পিতা", "father", fallback = 1)
        val idxMother = colIdx("মাতা", "mother", fallback = 2)
        val idxDob = colIdx("জন্মতারিখ", "জন্ম তারিখ", "dob", "birth date", fallback = 3)
        val idxBrn = colIdx("জন্মনিবন্ধন", "জন্ম নিবন্ধন", "brn", fallback = 4)
        val idxMobile = colIdx("মোবাইল", "mobile", "phone", fallback = 5)
        val idxVillage = colIdx("গ্রাম", "village", fallback = 6)
        val idxClass = colIdx("শেষ শ্রেণি", "শ্রেণি", "শ্রেণী", "class", fallback = 7)
        val idxRoll = colIdx("রোল", "roll", fallback = 8)
        val idxYear = colIdx("বিদায়", "পাস", "সাল", "শিক্ষাবর্ষ", "year", fallback = 9)
        val idxGender = colIdx("লিঙ্গ", "gender", fallback = null)
        val idxReligion = colIdx("ধর্ম", "religion", fallback = null)
        val idxPost = colIdx("ডাকঘর", "post", fallback = null)
        val idxUnion = colIdx("ইউনিয়ন", "ইউনিয়ন", "union", fallback = null)
        val idxUpazila = colIdx("উপজেলা", "upazila", fallback = null)
        val idxDistrict = colIdx("জেলা", "district", fallback = null)
        val idxAddress = colIdx("ঠিকানা", "address", fallback = null)
        val idxNote = colIdx("মন্তব্য", "অবস্থান", "note", "status", "remark", fallback = null)

        val preferMonthFirst = dataRows.any { r ->
            val rawDob = idxDob?.let { r.getOrNull(it) }.orEmpty()
            val parts = fromBn(rawDob).trim().split('/', '-', '.')
            parts.size == 3 && (parts[1].toIntOrNull() ?: 0) > 12 && (parts[0].toIntOrNull() ?: 0) in 1..12
        }

        val working = db.formerStudents.toMutableList()
        var importedCount = 0
        var updatedCount = 0

        dataRows.forEach { row ->
            fun cell(idx: Int?): String = idx?.let { row.getOrNull(it) }?.trim().orEmpty()
            val name = cell(idxName)
            if (name.isBlank()) return@forEach

            val father = cell(idxFather)
            val mother = cell(idxMother)
            val rawDob = cell(idxDob)
            val parsedDob = ChildSurveyEngine.parseSurveyDate(rawDob, preferMonthFirst = preferMonthFirst)
            val cleanDob = parsedDob?.toAsciiDdMmYyyy() ?: rawDob
            val brn = cell(idxBrn).takeUnless { it == "0" || it.equals("H", ignoreCase = true) }.orEmpty()
            val mobile = cell(idxMobile)
            val village = cell(idxVillage)
            val cls = cell(idxClass).ifBlank { "৫ম" }
            val roll = cell(idxRoll)
            val year = cell(idxYear).ifBlank { defaultExitYear.trim() }
            val gender = SurveyGender.fromIdOrLabel(cell(idxGender))
            val religion = cell(idxReligion)
            val post = cell(idxPost)
            val union = cell(idxUnion)
            val upazila = cell(idxUpazila)
            val district = cell(idxDistrict)
            val addr = cell(idxAddress)
            val note = cell(idxNote)

            val existing = ChildSurveyEngine.findMatchingFormerStudent(
                existing = working,
                name = name,
                fatherName = father,
                birthRegNo = brn
            )
            val nextRecord = SurveyFormerStudent(
                id = existing?.id ?: ChildSurveyEngine.generateFormerStudentId(working),
                name = name,
                nameEn = existing?.nameEn.orEmpty(),
                fatherName = father.ifBlank { existing?.fatherName.orEmpty() },
                fatherEn = existing?.fatherEn.orEmpty(),
                motherName = mother.ifBlank { existing?.motherName.orEmpty() },
                motherEn = existing?.motherEn.orEmpty(),
                dob = cleanDob.ifBlank { existing?.dob.orEmpty() },
                birthRegNo = brn.ifBlank { existing?.birthRegNo.orEmpty() },
                gender = if (gender != SurveyGender.UNKNOWN) gender else (existing?.gender ?: SurveyGender.UNKNOWN),
                specialNeeds = existing?.specialNeeds ?: SurveySpecialNeedsType.NONE,
                religion = religion.ifBlank { existing?.religion.orEmpty() }.ifBlank { "ইসলাম" },
                village = village.ifBlank { existing?.village.orEmpty() },
                post = post.ifBlank { existing?.post.orEmpty() },
                union = union.ifBlank { existing?.union.orEmpty() },
                upazila = upazila.ifBlank { existing?.upazila.orEmpty() },
                district = district.ifBlank { existing?.district.orEmpty() },
                birthPlace = existing?.birthPlace.orEmpty(),
                mobile = mobile.ifBlank { existing?.mobile.orEmpty() },
                addressNote = addr.ifBlank { existing?.addressNote.orEmpty() },
                exitYear = year.ifBlank { existing?.exitYear.orEmpty() },
                lastClassLabel = cls.ifBlank { existing?.lastClassLabel.orEmpty() }.ifBlank { "৫ম" },
                lastRollNo = roll.ifBlank { existing?.lastRollNo.orEmpty() },
                currentStatusNote = note.ifBlank { existing?.currentStatusNote.orEmpty() },
                linkedStudentId = existing?.linkedStudentId.orEmpty(),
                updatedAtMs = System.currentTimeMillis()
            )
            if (existing == null) {
                working += nextRecord
                importedCount++
            } else {
                val idx = working.indexOfFirst { it.id == existing.id }
                if (idx >= 0) working[idx] = nextRecord else working += nextRecord
                updatedCount++
            }
        }

        return SurveyFormerImportOutcome(
            updatedDb = db.copy(
                formerStudents = working,
                updatedAtMs = System.currentTimeMillis()
            ),
            importedCount = importedCount,
            updatedCount = updatedCount
        )
    }

    fun exportFormerStudentsCsv(formerStudents: List<SurveyFormerStudent>): String {
        fun esc(v: String): String {
            val clean = v.replace("\r", " ").replace("\n", " ")
            return if (clean.contains(',') || clean.contains('"')) "\"${clean.replace("\"", "\"\"")}\"" else clean
        }
        val headers = listOf(
            "নাম", "পিতার নাম", "মাতার নাম", "জন্মতারিখ", "জন্মনিবন্ধন নম্বর",
            "মোবাইল নম্বর", "গ্রাম", "শেষ শ্রেণি", "রোল", "বিদায়ের সাল",
            "লিঙ্গ", "ধর্ম", "ডাকঘর", "ইউনিয়ন", "উপজেলা", "জেলা", "মন্তব্য"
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

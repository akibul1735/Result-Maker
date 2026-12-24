package com.kgps.result.ai

import android.content.Context
import com.kgps.result.AcademicYearSession
import com.kgps.result.ArchivedStudentRecord
import com.kgps.result.AttendanceEngine
import com.kgps.result.AttendanceLocalStore
import com.kgps.result.AttendanceMonthReportSummary
import com.kgps.result.ChildSurveyDatabase
import com.kgps.result.ChildSurveyEngine
import com.kgps.result.ChildSurveyLocalStore
import com.kgps.result.LedgerDatabase
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerLocalStore
import com.kgps.result.MonthlyAttendanceFile
import com.kgps.result.MonthlyReturnLocalStore
import com.kgps.result.MonthlyReturnReport
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentGender
import com.kgps.result.StudentProfileHelper
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.fmtEn
import com.kgps.result.fromBn
import com.kgps.result.hasName
import com.kgps.result.isSpecialNeeds
import com.kgps.result.returnMonthNameBn
import com.kgps.result.sortClassIds
import kotlin.math.roundToInt

data class SmartAiDataSnapshot(
    val students: List<Student>,
    val settings: Settings,
    val selectedYearLeavers: List<ArchivedStudentRecord> = emptyList(),
    val allLeaversAcrossYears: List<ArchivedStudentRecord> = emptyList(),
    val academicSessions: List<AcademicYearSession> = emptyList(),
    val attendanceMonths: List<MonthlyAttendanceFile> = emptyList(),
    val surveyDb: ChildSurveyDatabase? = null,
    val ledgerDb: LedgerDatabase? = null,
    val monthlyReturns: List<MonthlyReturnReport> = emptyList(),
    val permissions: TeacherPermissions = TeacherPermissions.fullAccess(),
    val focusedStudentId: String? = null,
    val selectedAcademicYear: String = ""
)

object SmartAiDataBuilder {

    fun buildPacket(
        ctx: Context,
        ownerId: String,
        plan: AiQueryPlan,
        students: List<Student>,
        settings: Settings,
        selectedYearLeavers: List<ArchivedStudentRecord>,
        allLeaversAcrossYears: List<ArchivedStudentRecord>,
        academicSessions: List<AcademicYearSession>,
        permissions: TeacherPermissions,
        focusedStudentId: String?,
        selectedAcademicYear: String
    ): AiContextPacket {
        val attMonths = if (AiDataModule.ATTENDANCE in plan.modules) {
            runCatching { AttendanceLocalStore.loadAllSavedMonths(ctx) }.getOrDefault(emptyList())
        } else emptyList()
        val surveyDb = if (AiDataModule.CHILD_SURVEY in plan.modules) {
            runCatching { ChildSurveyLocalStore.load(ctx, settings) }.getOrNull()
        } else null
        val ledgerDb = if (AiDataModule.LEDGER in plan.modules) {
            runCatching { LedgerLocalStore.load(ctx, ownerId) }.getOrNull()
        } else null
        val returns = if (AiDataModule.MONTHLY_RETURN in plan.modules) {
            runCatching { MonthlyReturnLocalStore.loadAllSavedReports(ctx) }.getOrDefault(emptyList())
        } else emptyList()

        return buildPacketFromSnapshot(
            plan = plan,
            snapshot = SmartAiDataSnapshot(
                students = students,
                settings = settings,
                selectedYearLeavers = selectedYearLeavers,
                allLeaversAcrossYears = allLeaversAcrossYears,
                academicSessions = academicSessions,
                attendanceMonths = attMonths,
                surveyDb = surveyDb,
                ledgerDb = ledgerDb,
                monthlyReturns = returns,
                permissions = permissions,
                focusedStudentId = focusedStudentId,
                selectedAcademicYear = selectedAcademicYear
            )
        )
    }

    fun buildPacketFromSnapshot(
        plan: AiQueryPlan,
        snapshot: SmartAiDataSnapshot
    ): AiContextPacket {
        val sb = StringBuilder()
        val sources = mutableListOf<AiSourceBadge>()
        var totalScanned = 0

        val offlineKpis = mutableListOf<AiKpiCard>()
        val offlineTables = mutableListOf<AiTableBlock>()
        val offlineCharts = mutableListOf<AiChartBlock>()
        val offlineSummaryLines = mutableListOf<String>()

        val perms = snapshot.permissions
        val settings = snapshot.settings
        val accessibleStudents = snapshot.students.filter {
            it.hasName && perms.canAccessClass(it.cls)
        }

        if (plan.isPureKnowledgeQuery) {
            sb.appendLine("মডিউল: সাধারণ শিক্ষাগত প্রশ্ন (ব্যক্তিগত ডেটা পাঠানো হয়নি)।")
            sb.appendLine("NCTB কাঠামো: ১ম–২য় (ধারাবাহিক ৫০ + সামষ্টিক ৫০), ৩য়–৫ম (ধারাবাহিক ৩০ + সামষ্টিক ৭০)।")
            return AiContextPacket(
                plan = plan,
                contextText = sb.toString().trim(),
                usedSources = emptyList(),
                totalRecordsScanned = 0,
                offlineFallback = StructuredAiResponse(
                    summaryText = "অফলাইন মোডে এই প্রশ্নের পূর্ণ উত্তর তৈরি করতে Gemini API Key প্রয়োজন। সেটিংস থেকে API Key যুক্ত করুন।",
                    followUpSuggestions = listOf("সকল শ্রেণির ফলাফল সারসংক্ষেপ", "মাসিক হাজিরার তুলনা")
                )
            )
        }

        sb.appendLine("গোপনীয়তা নীতি: মোবাইল ও ঠিকানা পাঠানো ${if (plan.includeContactInfo) "অনুমোদিত (প্রশ্নে চাওয়া হয়েছে)" else "নিষিদ্ধ (গোপন রাখা হয়েছে)"}।")
        if (snapshot.selectedAcademicYear.isNotBlank()) {
            sb.appendLine("সক্রিয় শিক্ষাবর্ষ: ${snapshot.selectedAcademicYear}")
        }

        // ১) বিদ্যালয় সেটিংস
        if (AiDataModule.SCHOOL_SETTINGS in plan.modules) {
            sb.appendLine("\n[বিদ্যালয় তথ্য ও সেটিংস]")
            sb.appendLine("বিদ্যালয়ের নাম: ${settings.school.ifBlank { "অনির্ধারিত" }}")
            if (settings.schoolAddress.isNotBlank()) sb.appendLine("বিদ্যালয়ের ঠিকানা: ${settings.schoolAddress}")
            sb.appendLine("শিক্ষাবর্ষ: ${settings.year}")
            sb.appendLine("সাধারণ পাস শতাংশ: ${fmtEn(settings.resultRules.regularPassPct)}%, বিশেষ চাহিদাসম্পন্ন: ${fmtEn(settings.resultRules.specialNeedsPassPct)}%")
            if (settings.teachers.isNotEmpty()) {
                val teacherLines = settings.teachers.entries.sortedBy { it.key }.joinToString("; ") { (cls, name) ->
                    val mob = if (plan.includeContactInfo) settings.teacherMobiles[cls]?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: "" else ""
                    "${classShortBn(cls)}: $name$mob"
                }
                sb.appendLine("শ্রেণি শিক্ষক: $teacherLines")
            }
            sources.add(AiSourceBadge(AiDataModule.SCHOOL_SETTINGS, "সেটিংস", 1))
        }

        // ২) শিক্ষার্থী ও ফলাফল
        if (AiDataModule.STUDENTS_RESULTS in plan.modules) {
            val rules = settings.resultRules
            val byClassAll = accessibleStudents.groupBy { it.cls }
            val activeTermsByClass = byClassAll.mapValues { (_, list) ->
                if (plan.termFilter != null) listOf(plan.termFilter)
                else ResultRulesEngine.activeTermsForClass(list, rules, settings)
            }

            val canViewMarks = perms.allSubjects || perms.canViewOtherSubjects
            val evalMap = if (canViewMarks) {
                accessibleStudents.associate { s ->
                    s.id to ResultRulesEngine.evaluateStudent(
                        s,
                        rules,
                        activeTermsByClass[s.cls].orEmpty(),
                        settings = settings
                    )
                }
            } else emptyMap()

            // ফিল্টার প্রয়োগ
            val filtered = accessibleStudents.filter { s ->
                val matchFocused = snapshot.focusedStudentId == null || s.id == snapshot.focusedStudentId || plan.classIds.isNotEmpty() || plan.roll != null || plan.onlyFailed || plan.onlyMerit
                val matchClass = plan.classIds.isEmpty() || s.cls in plan.classIds
                val matchRoll = plan.roll == null || s.roll == plan.roll
                val matchGender = plan.genderFilter == null || StudentProfileHelper.resolveGender(s, settings) == plan.genderFilter
                val matchReligion = plan.religionFilter == null || s.religion.contains(plan.religionFilter, ignoreCase = true)
                val matchSpecial = !plan.onlySpecialNeeds || s.isSpecialNeeds
                val ev = evalMap[s.id]
                val matchFailed = !plan.onlyFailed || (ev != null && ev.hasAnyData && !ev.isPromoted)
                val matchZero = !plan.onlyZeroMarks || (ev == null || !ev.hasAnyData)
                matchFocused && matchClass && matchRoll && matchGender && matchReligion && matchSpecial && matchFailed && matchZero
            }

            totalScanned += accessibleStudents.size
            val boyCount = filtered.count { StudentProfileHelper.resolveGender(it, settings) == StudentGender.BOY }
            val girlCount = filtered.count { StudentProfileHelper.resolveGender(it, settings) == StudentGender.GIRL }
            val specialCount = filtered.count { it.isSpecialNeeds }
            val evaluated = if (canViewMarks) filtered.mapNotNull { evalMap[it.id]?.takeIf { e -> e.hasAnyData } } else emptyList()
            val passedCount = evaluated.count { it.isPromoted }
            val failedCount = evaluated.count { !it.isPromoted }
            val passRate = if (evaluated.isNotEmpty()) (passedCount * 100.0) / evaluated.size else 0.0
            val avgPct = if (evaluated.isNotEmpty()) evaluated.map { it.pct }.average() else 0.0

            sb.appendLine("\n[শিক্ষার্থী ও ফলাফল]")
            sb.appendLine("অনুমোদিত মোট শিক্ষার্থী: ${accessibleStudents.size}, ফিল্টারকৃত: ${filtered.size} (ছাত্র: $boyCount, ছাত্রী: $girlCount, বিশেষ চাহিদা: $specialCount)")
            if (!canViewMarks) {
                sb.appendLine("নোট: শিক্ষকের পারমিশন অনুযায়ী অন্য বিষয়ের নম্বর সীমাবদ্ধ।")
            } else {
                sb.appendLine("মূল্যায়িত: ${evaluated.size}, উত্তীর্ণ: $passedCount (${fmtEn(passRate)}%), অনুত্তীর্ণ: $failedCount, গড় নম্বর: ${fmtEn(avgPct)}%")
            }

            // ধর্মভিত্তিক বিভাজন
            val religionCounts = filtered.groupingBy { it.religion.ifBlank { "অনির্ধারিত" } }.eachCount()
            if (religionCounts.isNotEmpty()) {
                sb.appendLine("ধর্মভিত্তিক: ${religionCounts.entries.joinToString(", ") { "${it.key}: ${it.value}" }}")
            }

            // শ্রেণিভিত্তিক সঠিক গণনা
            val sortedClasses = sortClassIds(filtered.map { it.cls }, settings)
            val classSummaryRows = mutableListOf<List<String>>()
            val classPassPoints = mutableListOf<AiChartPoint>()
            val classCountPoints = mutableListOf<AiChartPoint>()
            val toneCycle = listOf("teal", "indigo", "emerald", "amber", "sky", "rose")

            if (sortedClasses.isNotEmpty()) {
                sb.appendLine("শ্রেণিভিত্তিক সারসংক্ষেপ:")
                sortedClasses.forEachIndexed { idx, cls ->
                    val clsList = filtered.filter { it.cls == cls }
                    val cBoys = clsList.count { StudentProfileHelper.resolveGender(it, settings) == StudentGender.BOY }
                    val cGirls = clsList.count { StudentProfileHelper.resolveGender(it, settings) == StudentGender.GIRL }
                    val cEval = if (canViewMarks) clsList.mapNotNull { evalMap[it.id]?.takeIf { e -> e.hasAnyData } } else emptyList()
                    val cPass = cEval.count { it.isPromoted }
                    val cFail = cEval.count { !it.isPromoted }
                    val cRate = if (cEval.isNotEmpty()) (cPass * 100.0) / cEval.size else 0.0
                    val cAvg = if (cEval.isNotEmpty()) cEval.map { it.pct }.average() else 0.0
                    val clsLabel = classShortBn(cls, settings)
                    sb.appendLine("- ${classNameBn(cls, settings)}: মোট=${clsList.size} (ছাত্র=$cBoys, ছাত্রী=$cGirls), মূল্যায়িত=${cEval.size}, পাস=$cPass, ফেল=$cFail, পাসের হার=${fmtEn(cRate)}%, গড়=${fmtEn(cAvg)}%")

                    classSummaryRows.add(
                        listOf(
                            clsLabel,
                            bn(clsList.size.toString()),
                            bn(cPass.toString()),
                            bn(cFail.toString()),
                            if (cEval.isNotEmpty()) "${bn(fmtEn(cRate))}%" else "—"
                        )
                    )
                    classCountPoints.add(AiChartPoint(clsLabel, clsList.size.toDouble(), toneCycle[idx % toneCycle.size]))
                    if (cEval.isNotEmpty()) {
                        classPassPoints.add(AiChartPoint(clsLabel, (cRate * 10.0).roundToInt() / 10.0, toneCycle[idx % toneCycle.size]))
                    }
                }
            }

            // গ্রেড বণ্টন
            val gradeOrder = listOf("A+", "A", "A-", "B", "C", "D", "F")
            val gradeCounts = evaluated.groupingBy { it.grade }.eachCount()
            if (gradeCounts.isNotEmpty()) {
                val gradeText = gradeOrder.filter { (gradeCounts[it] ?: 0) > 0 }.joinToString(", ") { "$it: ${gradeCounts[it]}" }
                sb.appendLine("গ্রেড বণ্টন: $gradeText")
            }

            // নির্বাচিত শিক্ষার্থী তালিকা (কমপ্যাক্ট সীমা)
            val orderedRows = when {
                plan.onlyMerit && canViewMarks -> filtered.sortedByDescending { evalMap[it.id]?.pct ?: -1.0 }
                plan.onlyFailed && canViewMarks -> filtered.sortedBy { evalMap[it.id]?.pct ?: 999.0 }
                else -> filtered.sortedWith(compareBy({ it.cls }, { it.roll }))
            }
            val rowLimit = when {
                plan.wantsTopAttendance || plan.wantsLowAttendance -> 0
                plan.wantsAllRows -> 60
                plan.roll != null || snapshot.focusedStudentId != null -> 15
                else -> 35
            }
            if (orderedRows.isNotEmpty() && rowLimit > 0) {
                sb.appendLine("নির্বাচিত শিক্ষার্থী নমুনা (${minOf(orderedRows.size, rowLimit)}/${orderedRows.size}):")
                orderedRows.take(rowLimit).forEach { s ->
                    val ev = evalMap[s.id]
                    val genderLbl = StudentProfileHelper.resolveGender(s, settings)?.labelBn ?: ""
                    val contactPart = if (plan.includeContactInfo) {
                        val addr = listOf(s.village, s.union, s.post, s.upazila, s.district).filter { it.isNotBlank() }.joinToString(", ")
                        val mob = s.mobile.ifBlank { "নেই" }
                        val email = s.x["EMAIL"].orEmpty()
                        " | মোবাইল:$mob" + (if (addr.isNotBlank()) " | ঠিকানা:$addr" else "") + (if (email.isNotBlank()) " | ইমেইল:$email" else "")
                    } else ""
                    val attPart = ev?.attendancePct?.let { " | উপস্থিতি:${fmtEn(it)}%" } ?: ""
                    val evalPart = if (canViewMarks && ev != null && ev.hasAnyData) {
                        " | গড়:${fmtEn(ev.pct)}% (${ev.grade}) | ${if (ev.isPromoted) "উত্তীর্ণ" else "অনুত্তীর্ণ"}" +
                            (if (ev.failedSubjectKeys.isNotEmpty()) " [ফেল:${ev.failedSubjectKeys.joinToString("/")}]" else "")
                    } else ""
                    sb.appendLine("• ${classShortBn(s.cls, settings)} রোল ${s.roll}: ${s.name} ($genderLbl, ${s.religion})$evalPart$attPart$contactPart")
                }
            }

            sources.add(
                AiSourceBadge(
                    module = AiDataModule.STUDENTS_RESULTS,
                    labelBn = "শিক্ষার্থী ও ফলাফল",
                    recordCount = filtered.size,
                    note = if (plan.includeContactInfo) "মোবাইল/ঠিকানাসহ" else "যোগাযোগ গোপন"
                )
            )

            // অফলাইন ভিজ্যুয়াল তৈরি
            offlineKpis.add(AiKpiCard("মোট শিক্ষার্থী", bn(filtered.size.toString()), "ছাত্র ${bn(boyCount.toString())} · ছাত্রী ${bn(girlCount.toString())}", AiTone.TEAL))
            if (evaluated.isNotEmpty()) {
                offlineKpis.add(AiKpiCard("পাসের হার", "${bn(fmtEn(passRate))}%", "উত্তীর্ণ ${bn(passedCount.toString())} জন", AiTone.EMERALD))
                offlineKpis.add(AiKpiCard("অনুত্তীর্ণ", bn(failedCount.toString()), "গড় ${bn(fmtEn(avgPct))}%", if (failedCount > 0) AiTone.ROSE else AiTone.SKY))
            }
            if (classSummaryRows.isNotEmpty()) {
                offlineTables.add(
                    AiTableBlock(
                        title = "শ্রেণিভিত্তিক শিক্ষার্থী ও ফলাফল",
                        headers = listOf("শ্রেণি", "মোট", "পাস", "ফেল", "পাসের হার"),
                        rows = classSummaryRows,
                        tone = AiTone.TEAL
                    )
                )
            }
            val preferred = plan.preferredChart
            if (preferred == AiChartType.PIE || preferred == AiChartType.DONUT) {
                if (evaluated.isNotEmpty()) {
                    offlineCharts.add(
                        AiChartBlock(
                            title = "পাস বনাম ফেলের হার",
                            type = preferred,
                            unit = "জন",
                            centerLabel = "${bn(fmtEn(passRate))}%",
                            points = listOf(
                                AiChartPoint("উত্তীর্ণ", passedCount.toDouble(), "emerald"),
                                AiChartPoint("অনুত্তীর্ণ", failedCount.toDouble(), "rose")
                            )
                        )
                    )
                } else if (filtered.isNotEmpty()) {
                    offlineCharts.add(
                        AiChartBlock(
                            title = "ছাত্র বনাম ছাত্রী অনুপাত",
                            type = preferred,
                            unit = "জন",
                            centerLabel = "${bn(filtered.size.toString())} জন",
                            points = listOf(
                                AiChartPoint("ছাত্র", boyCount.toDouble(), "indigo"),
                                AiChartPoint("ছাত্রী", girlCount.toDouble(), "rose")
                            )
                        )
                    )
                }
            } else if (classPassPoints.isNotEmpty()) {
                offlineCharts.add(
                    AiChartBlock(
                        title = "শ্রেণিভিত্তিক পাসের হার",
                        type = AiChartType.BAR,
                        unit = "%",
                        points = classPassPoints
                    )
                )
            } else if (classCountPoints.isNotEmpty()) {
                offlineCharts.add(
                    AiChartBlock(
                        title = "শ্রেণিভিত্তিক শিক্ষার্থী সংখ্যা",
                        type = AiChartType.BAR,
                        unit = "জন",
                        points = classCountPoints
                    )
                )
            }
            offlineSummaryLines.add("মোট ${bn(filtered.size.toString())} জন শিক্ষার্থীর (ছাত্র ${bn(boyCount.toString())}, ছাত্রী ${bn(girlCount.toString())}) তথ্য বিশ্লেষণ করা হয়েছে।")
        }

        // ৩) হাজিরা
        if (AiDataModule.ATTENDANCE in plan.modules) {
            val months = snapshot.attendanceMonths.filter { mf ->
                (plan.yearFilter == null || mf.year == plan.yearFilter) &&
                    (plan.monthFilter == null || mf.month == plan.monthFilter)
            }.ifEmpty { snapshot.attendanceMonths.takeLast(6) }

            val summaries: List<AttendanceMonthReportSummary> = months.takeLast(6).map { mf ->
                AttendanceEngine.resolveMonthlySummary(mf.year, mf.month, mf, accessibleStudents, settings)
            }
            val attRecordsCount = months.sumOf { mf -> mf.records.values.sumOf { it.size } }
            totalScanned += attRecordsCount

            sb.appendLine("\n[মাসিক ও দৈনিক হাজিরা]")
            if (summaries.isEmpty() || attRecordsCount == 0) {
                sb.appendLine("সংরক্ষিত কোনো হাজিরা রেকর্ড পাওয়া যায়নি।")
            } else {
                summaries.forEach { sum ->
                    sb.appendLine("- ${sum.monthTitleBn}: কার্যদিবস=${sum.workingDays}, মোট তালিকাভুক্ত=${sum.totalEnrolled.total}, গড় উপস্থিতি=${fmtEn(sum.avgPresent.total)} (ছাত্র ${fmtEn(sum.avgPresent.boys)}, ছাত্রী ${fmtEn(sum.avgPresent.girls)}), হার=${fmtEn(sum.avgRatePct.totalPct)}%")
                }
                val latest = summaries.last()
                val accessibleRows = latest.classRows.filter { perms.canAccessClass(it.bucket.classId) }
                if (accessibleRows.isNotEmpty()) {
                    sb.appendLine("সর্বশেষ মাস (${latest.monthTitleBn}) শ্রেণিভিত্তিক:")
                    accessibleRows.forEach { cr ->
                        sb.appendLine("  • ${cr.bucket.shortBn}: দিন=${cr.workingDays}, গড় উপস্থিতি=${fmtEn(cr.avgPresent.total)}, হার=${fmtEn(cr.ratePct.totalPct)}%")
                    }
                    offlineKpis.add(AiKpiCard("হাজিরার হার", "${bn(fmtEn(latest.avgRatePct.totalPct))}%", latest.monthTitleBn, AiTone.SKY))
                    offlineKpis.add(AiKpiCard("কার্যদিবস", bn(latest.workingDays.toString()), "গড় ${bn(fmtEn(latest.avgPresent.total))} জন", AiTone.INDIGO))
                    if (!plan.wantsTopAttendance && !plan.wantsLowAttendance) {
                        offlineTables.add(
                            AiTableBlock(
                                title = "হাজিরা সারসংক্ষেপ (${latest.monthTitleBn})",
                                headers = listOf("শ্রেণি", "দিন", "গড় উপস্থিত", "হার"),
                                rows = accessibleRows.map { cr ->
                                    listOf(cr.bucket.shortBn, bn(cr.workingDays.toString()), bn(fmtEn(cr.avgPresent.total)), "${bn(fmtEn(cr.ratePct.totalPct))}%")
                                },
                                tone = AiTone.SKY
                            )
                        )
                    }
                }

                // শিক্ষার্থীভিত্তিক প্রকৃত হাজিরা হিসাব (দৈনিক হাজিরা রেজিস্টার + রেজাল্ট কার্ডের DAYS/PRES)
                val studentAttRows = computeStudentAttendanceStats(
                    students = accessibleStudents.filter { plan.classIds.isEmpty() || it.cls in plan.classIds },
                    attendanceMonths = months,
                    settings = settings,
                    termFilter = plan.termFilter
                )
                if (studentAttRows.isNotEmpty() && (plan.wantsTopAttendance || plan.wantsLowAttendance || plan.wantsPerClassBreakdown || plan.roll != null || snapshot.focusedStudentId != null)) {
                    val sourceLabel = if (studentAttRows.any { it.source == "দৈনিক হাজিরা" }) "দৈনিক হাজিরা / ফলাফল কার্ড" else "ফলাফল কার্ড (প্রান্তিক)"
                    sb.appendLine("\n[শিক্ষার্থীভিত্তিক হাজিরা র‍্যাংকিং ($sourceLabel)]")
                    val groupedByClass = studentAttRows.groupBy { it.student.cls }
                    val clsIds = sortClassIds(groupedByClass.keys, settings)
                    val rankingOfflineRows = mutableListOf<List<String>>()
                    clsIds.forEach { cls ->
                        val list = groupedByClass[cls].orEmpty()
                        if (list.isEmpty()) return@forEach
                        val clsLabel = classShortBn(cls, settings)
                        val ranked = if (plan.wantsLowAttendance) {
                            list.sortedWith(compareBy<StudentAttendanceStat> { it.pct }.thenBy { it.presentDays }.thenBy { it.student.roll })
                        } else {
                            list.sortedWith(compareByDescending<StudentAttendanceStat> { it.pct }.thenByDescending { it.presentDays }.thenBy { it.student.roll })
                        }
                        val bestVal = ranked.first()
                        val picks = if (plan.wantsLowAttendance) {
                            ranked.filter { it.pct == bestVal.pct || it.absentDays == bestVal.absentDays }.ifEmpty { ranked }.take(4)
                        } else {
                            val tiedTop = ranked.filter { it.presentDays == bestVal.presentDays && it.pct == bestVal.pct }
                            if (tiedTop.size >= 3) tiedTop.take(6) else ranked.take(3)
                        }
                        val heading = if (plan.wantsLowAttendance) "সর্বনিম্ন হাজিরা" else "সর্বোচ্চ হাজিরা"
                        sb.appendLine("- $clsLabel ($heading, মোট রেকর্ডযুক্ত=${list.size} জন):")
                        picks.forEach { st ->
                            val contact = if (plan.includeContactInfo && st.student.mobile.isNotBlank()) " | মোবাইল:${st.student.mobile}" else ""
                            sb.appendLine("  • রোল ${st.student.roll}: ${st.student.name} — উপস্থিত ${st.presentDays}/${st.totalDays} দিন (${fmtEn(st.pct)}%, অনুপস্থিত ${st.absentDays} দিন) [${st.source}]$contact")
                        }
                        val topForOffline = picks.take(3)
                        topForOffline.forEach { st ->
                            rankingOfflineRows.add(
                                listOf(
                                    clsLabel,
                                    bn(st.student.roll.toString()),
                                    st.student.name,
                                    "${bn(st.presentDays.toString())}/${bn(st.totalDays.toString())}",
                                    "${bn(fmtEn(st.pct))}%"
                                )
                            )
                        }
                    }
                    if (rankingOfflineRows.isNotEmpty() && (plan.wantsTopAttendance || plan.wantsLowAttendance)) {
                        offlineTables.add(
                            AiTableBlock(
                                title = if (plan.wantsLowAttendance) "শ্রেণিভিত্তিক কম হাজিরার শিক্ষার্থী" else "শ্রেণিভিত্তিক সর্বোচ্চ হাজিরার শিক্ষার্থী",
                                headers = listOf("শ্রেণি", "রোল", "নাম", "উপস্থিত", "হার"),
                                rows = rankingOfflineRows,
                                footnote = "উৎস: $sourceLabel",
                                tone = if (plan.wantsLowAttendance) AiTone.ROSE else AiTone.EMERALD
                            )
                        )
                        val leadTitle = if (plan.wantsLowAttendance) "সবচেয়ে কম হাজিরার" else "সবচেয়ে বেশি হাজিরার"
                        offlineSummaryLines.clear()
                        offlineSummaryLines.add("প্রতি শ্রেণির $leadTitle শিক্ষার্থীদের প্রকৃত তালিকা ($sourceLabel) নিচে ছক আকারে দেওয়া হলো।")
                    }
                } else if (studentAttRows.isEmpty() && (plan.wantsTopAttendance || plan.wantsLowAttendance)) {
                    sb.appendLine("নোট: শিক্ষার্থীভিত্তিক দৈনিক হাজিরা বা ফলাফল কার্ডের DAYS/PRES ডেটা পাওয়া যায়নি। সম্ভবত হাজিরা শুধু মোট সংখ্যা (SUMMARY_TOTAL) হিসেবে সংরক্ষিত।")
                }
                if (summaries.size >= 2) {
                    offlineCharts.add(
                        AiChartBlock(
                            title = "মাসিক হাজিরা হারের ধারা",
                            type = AiChartType.LINE,
                            unit = "%",
                            labels = summaries.map { returnMonthNameBn(it.month).take(4) },
                            series = listOf(
                                AiChartSeries(
                                    name = "উপস্থিতি %",
                                    tone = AiTone.SKY,
                                    values = summaries.map { (it.avgRatePct.totalPct * 10.0).roundToInt() / 10.0 }
                                )
                            )
                        )
                    )
                } else if (accessibleRows.isNotEmpty()) {
                    offlineCharts.add(
                        AiChartBlock(
                            title = "শ্রেণিভিত্তিক হাজিরার হার",
                            type = AiChartType.BAR,
                            unit = "%",
                            points = accessibleRows.mapIndexed { idx, cr ->
                                val palette = listOf("sky", "teal", "indigo", "emerald", "amber", "rose")
                                AiChartPoint(cr.bucket.shortBn, (cr.ratePct.totalPct * 10.0).roundToInt() / 10.0, palette[idx % palette.size])
                            }
                        )
                    )
                }
                offlineSummaryLines.add("সর্বশেষ মাস ${latest.monthTitleBn}-এ গড় উপস্থিতির হার ${bn(fmtEn(latest.avgRatePct.totalPct))}%।")
            }
            sources.add(AiSourceBadge(AiDataModule.ATTENDANCE, "হাজিরা", attRecordsCount))
        }

        // ৪) শিশু জরিপ
        if (AiDataModule.CHILD_SURVEY in plan.modules) {
            val db = snapshot.surveyDb
            sb.appendLine("\n[শিশু জরিপ]")
            if (db == null || (db.children.isEmpty() && db.households.isEmpty())) {
                sb.appendLine("সংরক্ষিত কোনো শিশু জরিপ তথ্য নেই।")
                sources.add(AiSourceBadge(AiDataModule.CHILD_SURVEY, "শিশু জরিপ", 0))
            } else {
                val yr = plan.yearFilter ?: db.activeYear
                val tables = ChildSurveyEngine.computeSurveyTables(db, yr, accessibleStudents, settings, snapshot.academicSessions)
                val t1 = tables.table1Total
                val mv = tables.movementTotal
                val dp = tables.dropoutSummary
                totalScanned += db.children.size
                sb.appendLine("জরিপ বর্ষ: $yr, মোট খানা: ${db.households.size}, মোট শিশু রেকর্ড: ${db.children.size}")
                sb.appendLine("সাধারণ শিশু (৪+ থেকে ১৫+): জরিপকৃত=${t1.surveyedGeneral.total} (বালক ${t1.surveyedGeneral.boys}, বালিকা ${t1.surveyedGeneral.girls}), নিজ বিদ্যালয়ে=${mv.ownSchool.total}, অন্য বিদ্যালয়ে=${mv.otherSchool.total}, অভর্তি=${mv.notEnrolled.total}, ঝরে পড়া=${mv.dropoutThisYear.total}")
                dp.dropoutRateTotalPct?.let { sb.appendLine("৫ বছরের কোহর্ট ঝরে পড়ার হার: ${fmtEn(it)}%") }

                offlineKpis.add(AiKpiCard("মোট খানা", bn(db.households.size.toString()), "বর্ষ ${bn(yr.toString())}", AiTone.INDIGO))
                offlineKpis.add(AiKpiCard("জরিপকৃত শিশু", bn(t1.surveyedGeneral.total.toString()), "ঝরে পড়া ${bn(mv.dropoutThisYear.total.toString())}", AiTone.TEAL))
                offlineCharts.add(
                    AiChartBlock(
                        title = "শিশু জরিপ অবস্থান বিভাজন",
                        type = AiChartType.DONUT,
                        unit = "জন",
                        centerLabel = "${bn(mv.surveyed.total.toString())} জন",
                        points = listOf(
                            AiChartPoint("নিজ বিদ্যালয়", mv.ownSchool.total.toDouble(), "emerald"),
                            AiChartPoint("অন্য বিদ্যালয়", mv.otherSchool.total.toDouble(), "sky"),
                            AiChartPoint("অভর্তি", mv.notEnrolled.total.toDouble(), "amber"),
                            AiChartPoint("ঝরে পড়া", mv.dropoutThisYear.total.toDouble(), "rose")
                        ).filter { it.value > 0 }
                    )
                )
                offlineSummaryLines.add("${bn(yr.toString())} সালের শিশু জরিপে মোট ${bn(db.households.size.toString())} টি খানা ও ${bn(db.children.size.toString())} জন শিশুর রেকর্ড রয়েছে।")
                sources.add(AiSourceBadge(AiDataModule.CHILD_SURVEY, "শিশু জরিপ", db.children.size))
            }
        }

        // ৫) হিসাব খাতা
        if (AiDataModule.LEDGER in plan.modules) {
            val ldb = snapshot.ledgerDb
            sb.appendLine("\n[হিসাব খাতা]")
            val activeBooks = ldb?.books?.filter { !it.archived }.orEmpty()
            if (activeBooks.isEmpty()) {
                sb.appendLine("সংরক্ষিত কোনো হিসাব খাতা নেই।")
                sources.add(AiSourceBadge(AiDataModule.LEDGER, "হিসাব খাতা", 0))
            } else {
                var totalInc = 0L
                var totalExp = 0L
                var totalBal = 0L
                val rows = mutableListOf<List<String>>()
                val expPoints = mutableListOf<AiChartPoint>()
                var totalEntries = 0
                activeBooks.take(12).forEachIndexed { idx, book ->
                    val sum = LedgerEngine.summarizeBook(book)
                    totalEntries += sum.entryCount
                    totalInc += sum.totalIncomeMinor
                    totalExp += sum.totalExpenseMinor
                    totalBal += sum.closingBalanceMinor
                    sb.appendLine("- ${book.title} (${book.templateKind.shortTitleBn}): এন্ট্রি=${sum.entryCount}, আয়=${LedgerEngine.formatMoneyBn(sum.totalIncomeMinor, book.unitLabel)}, ব্যয়=${LedgerEngine.formatMoneyBn(sum.totalExpenseMinor, book.unitLabel)}, জের=${LedgerEngine.formatMoneyBn(sum.closingBalanceMinor, book.unitLabel)}, বাকি=${LedgerEngine.formatMoneyBn(sum.totalDueMinor, book.unitLabel)}")
                    rows.add(
                        listOf(
                            book.title.take(18),
                            LedgerEngine.formatMoneyBn(sum.totalIncomeMinor, book.unitLabel),
                            LedgerEngine.formatMoneyBn(sum.totalExpenseMinor, book.unitLabel),
                            LedgerEngine.formatMoneyBn(sum.closingBalanceMinor, book.unitLabel)
                        )
                    )
                    if (sum.totalExpenseMinor > 0L) {
                        val pal = listOf("amber", "rose", "indigo", "teal", "sky", "emerald")
                        expPoints.add(AiChartPoint(book.title.take(12), sum.totalExpenseMinor / 100.0, pal[idx % pal.size]))
                    }
                    if (sum.categoryBreakdown.isNotEmpty()) {
                        val catLine = sum.categoryBreakdown.take(5).joinToString(", ") {
                            "${it.category}: ${LedgerEngine.formatMoneyBn(it.totalMinor, book.unitLabel)}"
                        }
                        sb.appendLine("  খাত: $catLine")
                    }
                }
                totalScanned += totalEntries
                offlineKpis.add(AiKpiCard("মোট আয়", LedgerEngine.formatMoneyBn(totalInc), "${bn(activeBooks.size.toString())} টি খাতা", AiTone.EMERALD))
                offlineKpis.add(AiKpiCard("মোট ব্যয়", LedgerEngine.formatMoneyBn(totalExp), "মোট জের ${LedgerEngine.formatMoneyBn(totalBal)}", AiTone.AMBER))
                offlineTables.add(
                    AiTableBlock(
                        title = "হিসাব খাতার সারসংক্ষেপ",
                        headers = listOf("খাতা", "আয়", "ব্যয়", "জের"),
                        rows = rows,
                        tone = AiTone.AMBER
                    )
                )
                if (expPoints.isNotEmpty()) {
                    offlineCharts.add(
                        AiChartBlock(
                            title = "খাতাভিত্তিক ব্যয়ের তুলনা",
                            type = AiChartType.BAR,
                            unit = "৳",
                            points = expPoints
                        )
                    )
                }
                offlineSummaryLines.add("মোট ${bn(activeBooks.size.toString())} টি সক্রিয় হিসাব খাতায় আয় ${LedgerEngine.formatMoneyBn(totalInc)} ও ব্যয় ${LedgerEngine.formatMoneyBn(totalExp)}।")
                sources.add(AiSourceBadge(AiDataModule.LEDGER, "হিসাব খাতা", totalEntries))
            }
        }

        // ৬) চলে যাওয়া শিক্ষার্থী / আর্কাইভ
        if (AiDataModule.ARCHIVED_LEAVERS in plan.modules) {
            val leavers = snapshot.allLeaversAcrossYears.filter { perms.canAccessClass(it.sourceCls) }
            totalScanned += leavers.size
            sb.appendLine("\n[চলে যাওয়া শিক্ষার্থী / আর্কাইভ]")
            if (leavers.isEmpty()) {
                sb.appendLine("আর্কাইভে কোনো চলে যাওয়া শিক্ষার্থী নেই।")
            } else {
                val byCat = leavers.groupingBy { it.category.labelBn }.eachCount()
                sb.appendLine("মোট আর্কাইভকৃত: ${leavers.size} জন (${byCat.entries.joinToString(", ") { "${it.key}: ${it.value}" }})")
                leavers.take(20).forEach { rec ->
                    val contact = if (plan.includeContactInfo && rec.student.mobile.isNotBlank()) " | মোবাইল:${rec.student.mobile}" else ""
                    sb.appendLine("• ${rec.student.name} (${classShortBn(rec.sourceCls, settings)}, রোল ${rec.finalRoll}, সাল ${rec.exitYear}, ${rec.category.labelBn})$contact")
                }
                offlineKpis.add(AiKpiCard("চলে যাওয়া শিক্ষার্থী", bn(leavers.size.toString()), "আর্কাইভকৃত রেকর্ড", AiTone.SLATE))
                offlineSummaryLines.add("আর্কাইভে মোট ${bn(leavers.size.toString())} জন চলে যাওয়া শিক্ষার্থীর রেকর্ড রয়েছে।")
            }
            sources.add(AiSourceBadge(AiDataModule.ARCHIVED_LEAVERS, "আর্কাইভ", leavers.size))
        }

        // ৭) মাসিক রিটার্ন
        if (AiDataModule.MONTHLY_RETURN in plan.modules) {
            val returns = snapshot.monthlyReturns
            totalScanned += returns.size
            sb.appendLine("\n[মাসিক রিটার্ন ও শিক্ষক তথ্য]")
            if (returns.isEmpty()) {
                sb.appendLine("সংরক্ষিত কোনো মাসিক রিটার্ন নেই।")
            } else {
                val latest = returns.last()
                sb.appendLine("মোট সংরক্ষিত রিটার্ন: ${returns.size} মাস। সর্বশেষ: ${latest.monthTitleBn}")
                sb.appendLine("শিক্ষক সংখ্যা: ${latest.teachers.size}")
                latest.teachers.take(15).forEach { t ->
                    val (nm, mob) = t.splitLinesNameAndMobile()
                    val mobPart = if (plan.includeContactInfo && mob.isNotBlank()) " | মোবাইল:$mob" else ""
                    sb.appendLine("• $nm (${t.designation})$mobPart")
                }
                val totalStuRow = latest.studentRows.sumOf { it.totalStudents }
                if (totalStuRow > 0) sb.appendLine("রিটার্নভুক্ত মোট শিক্ষার্থী: $totalStuRow জন")
                offlineKpis.add(AiKpiCard("মাসিক রিটার্ন", "${bn(returns.size.toString())} মাস", "সর্বশেষ ${latest.monthTitleBn}", AiTone.INDIGO))
                offlineKpis.add(AiKpiCard("শিক্ষক সংখ্যা", bn(latest.teachers.size.toString()), latest.monthTitleBn, AiTone.TEAL))
            }
            sources.add(AiSourceBadge(AiDataModule.MONTHLY_RETURN, "মাসিক রিটার্ন", returns.size))
        }

        val fallbackText = if (offlineSummaryLines.isNotEmpty()) {
            offlineSummaryLines.joinToString("\n") + "\n\n(অফলাইন/লোকাল বিশ্লেষণ — বিস্তারিত AI ব্যাখ্যার জন্য সেটিংস থেকে Gemini API Key চালু রাখুন।)"
        } else {
            "নির্বাচিত প্রশ্নের জন্য পর্যাপ্ত তথ্য পাওয়া যায়নি।"
        }

        return AiContextPacket(
            plan = plan,
            contextText = sb.toString().trim(),
            usedSources = sources,
            totalRecordsScanned = totalScanned,
            offlineFallback = StructuredAiResponse(
                summaryText = fallbackText,
                kpis = offlineKpis.take(6),
                tables = offlineTables.take(3),
                charts = offlineCharts.take(3),
                followUpSuggestions = listOf(
                    "শ্রেণিভিত্তিক পাসের হার বার চার্টে দেখাও",
                    "মাসিক হাজিরার ধারা লাইন চার্টে দেখাও",
                    "শিশু জরিপের ডোনাট চার্ট দাও"
                ),
                usedSources = sources,
                includeContactInfoUsed = plan.includeContactInfo
            )
        )
    }

    private data class StudentAttendanceStat(
        val student: Student,
        val presentDays: Int,
        val totalDays: Int,
        val absentDays: Int,
        val pct: Double,
        val source: String
    )

    private fun computeStudentAttendanceStats(
        students: List<Student>,
        attendanceMonths: List<MonthlyAttendanceFile>,
        settings: Settings,
        termFilter: Int?
    ): List<StudentAttendanceStat> {
        val allBuckets = AttendanceEngine.bucketsFor(settings)
        val bucketById = allBuckets.associateBy { it.id }
        val dailyPresent = mutableMapOf<String, Int>()
        val dailyTotal = mutableMapOf<String, Int>()
        val dailyAbsent = mutableMapOf<String, Int>()

        attendanceMonths.forEach { mf ->
            mf.records.values.forEach { dayMap ->
                dayMap.forEach { (bucketId, rec) ->
                    if (!rec.hasStudentWiseData) return@forEach
                    val hasIds = rec.presentStudentIds.isNotEmpty() || rec.absentStudentIds.isNotEmpty()
                    if (!hasIds) return@forEach
                    val bucket = bucketById[bucketId] ?: return@forEach
                    val bucketStudents = AttendanceEngine.studentsForBucket(bucket, students, settings)
                        .filter { it.hasName }
                    bucketStudents.forEach { st ->
                        val sid = st.id
                        val isPres = sid in rec.presentStudentIds
                        val isAbs = sid in rec.absentStudentIds
                        // দৈনিক হাজিরায় প্রায়ই শুধু presentStudentIds সেভ থাকে; বাকিরা অনুপস্থিত ধরা হয়।
                        if (isPres || isAbs || rec.presentStudentIds.isNotEmpty()) {
                            dailyTotal[sid] = (dailyTotal[sid] ?: 0) + 1
                            if (isPres) dailyPresent[sid] = (dailyPresent[sid] ?: 0) + 1
                            else dailyAbsent[sid] = (dailyAbsent[sid] ?: 0) + 1
                        }
                    }
                }
            }
        }

        val terms = if (termFilter != null) listOf(termFilter) else listOf(1, 2, 3)

        return students.mapNotNull { st ->
            val dTot = dailyTotal[st.id] ?: 0
            if (dTot > 0) {
                val dPres = dailyPresent[st.id] ?: 0
                val dAbs = dailyAbsent[st.id] ?: (dTot - dPres).coerceAtLeast(0)
                val pct = ((dPres * 100.0) / dTot).coerceIn(0.0, 100.0)
                return@mapNotNull StudentAttendanceStat(
                    student = st,
                    presentDays = dPres,
                    totalDays = dTot,
                    absentDays = dAbs,
                    pct = pct,
                    source = "দৈনিক হাজিরা"
                )
            }

            // ফলব্যাক: রেজাল্ট কার্ডের DAYS_t ও PRES_t
            var cardDays = 0.0
            var cardPres = 0.0
            terms.forEach { t ->
                val d = fromBn(st.x["DAYS_$t"].orEmpty()).toDoubleOrNull()?.takeIf { it > 0.0 }
                val p = fromBn(st.x["PRES_$t"].orEmpty()).toDoubleOrNull()?.coerceAtLeast(0.0)
                if (d != null && p != null) {
                    cardDays += d
                    cardPres += p.coerceAtMost(d)
                }
            }
            if (cardDays > 0.0) {
                val pInt = cardPres.roundToInt()
                val dInt = cardDays.roundToInt().coerceAtLeast(1)
                val pct = ((cardPres * 100.0) / cardDays).coerceIn(0.0, 100.0)
                StudentAttendanceStat(
                    student = st,
                    presentDays = pInt,
                    totalDays = dInt,
                    absentDays = (dInt - pInt).coerceAtLeast(0),
                    pct = pct,
                    source = "ফলাফল কার্ড"
                )
            } else null
        }
    }
}

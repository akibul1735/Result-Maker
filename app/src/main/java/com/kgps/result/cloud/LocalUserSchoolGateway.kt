package com.kgps.result.cloud

import android.content.Context
import com.google.firebase.Timestamp
import com.kgps.result.AcademicYearEngine
import com.kgps.result.AcademicYearSession
import com.kgps.result.ArchivedStudentRecord
import com.kgps.result.BlankSheetQrMeta
import com.kgps.result.DEFAULT_DISTRICT
import com.kgps.result.DEFAULT_SETTINGS
import com.kgps.result.DEFAULT_UPAZILA
import com.kgps.result.MultiYearWorkspaceState
import com.kgps.result.Repo
import com.kgps.result.ResultEvaluationRules
import com.kgps.result.SAMPLE_STUDENTS
import com.kgps.result.Settings
import com.kgps.result.SheetQrCodec
import com.kgps.result.Student
import com.kgps.result.X_KEY_ADMISSION_AT
import com.kgps.result.X_KEY_EDITED_AT
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID

/**
 * Local-first [SchoolDataGateway] for Google-signed-in users when Firestore is limited (0 Firestore operations).
 * Persists school workspace, settings, and student roster per-UID inside app-private storage + [Repo],
 * while Google Drive handles modular sync + primary/secondary full backups.
 */
class LocalUserSchoolGateway(
    private val appContext: Context,
    private val userId: String,
    userDisplayName: String,
    userEmail: String
) : SchoolDataGateway {

    private val safeUid = userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "user" }
    private val displayName = userDisplayName.trim().ifBlank {
        userEmail.substringBefore('@').ifBlank { "শিক্ষক" }
    }
    private val email = userEmail.trim()
    private val defaultSchoolId = "local_school_$safeUid"

    private val mutex = Mutex()
    private val persistMutex = Mutex()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val snapshotLock = Any()
    @Volatile
    private var pendingSnapshot: PendingPersistSnapshot? = null
    private var persistJob: Job? = null

    private data class PendingPersistSnapshot(
        val activeSchoolId: String,
        val activeStudents: List<Student>,
        val activeSettings: Settings,
        val schools: List<SchoolWorkspace>,
        val studentsBySchool: Map<String, List<Student>>,
        val multiYearBySchool: Map<String, MultiYearWorkspaceState>,
        val markInitialized: Boolean
    )

    private val templateCache = SheetTemplateCache(appContext)
    private val prefs = appContext.getSharedPreferences("rm_user_gateway_$safeUid", Context.MODE_PRIVATE)
    private val workspaceFile = File(appContext.filesDir, "user_workspace_$safeUid.json")

    val isBlankSeedInstall: Boolean

    private val profileFlow = MutableStateFlow<UserCloudProfile?>(null)
    private val schoolsFlow = MutableStateFlow<List<SchoolWorkspace>>(emptyList())
    private val studentsBySchoolFlow = MutableStateFlow<Map<String, List<Student>>>(emptyMap())
    private val metaByStudentFlow = MutableStateFlow<Map<String, StudentSyncMeta>>(emptyMap())
    private val multiYearBySchoolFlow = MutableStateFlow<Map<String, MultiYearWorkspaceState>>(emptyMap())

    init {
        val loadedFromWorkspace = loadWorkspaceFileLocked()
        if (loadedFromWorkspace != null) {
            isBlankSeedInstall = false
            val (activeId, schools, studentsMap, multiYearMap) = loadedFromWorkspace
            schoolsFlow.value = schools
            studentsBySchoolFlow.value = studentsMap
            multiYearBySchoolFlow.value = multiYearMap
            profileFlow.value = UserCloudProfile(
                id = userId,
                uid = userId,
                displayName = displayName,
                email = email,
                activeSchoolId = activeId
            )
            rebuildMetaFromStudents(studentsMap[activeId].orEmpty())
            val activeSettings = schools.find { it.id == activeId }?.settings ?: DEFAULT_SETTINGS
            val activeStudents = studentsMap[activeId].orEmpty()
            val activeMulti = multiYearMap[activeId]
            ioScope.launch {
                persistMutex.withLock {
                    Repo.save(
                        appContext,
                        activeStudents,
                        activeSettings,
                        activeMulti?.currentAcademicYear.orEmpty(),
                        activeMulti?.sessions.orEmpty()
                    )
                }
            }
        } else {
            val dataFileExists = File(appContext.filesDir, "data.json").exists()
            val legacyBundle = if (dataFileExists) Repo.loadBundle(appContext) else null
            val hasCustomLegacyData = legacyBundle != null &&
                !(legacyBundle.students == SAMPLE_STUDENTS && legacyBundle.settings == DEFAULT_SETTINGS)
            val alreadyInitialized = prefs.getBoolean(KEY_USER_INITIALIZED, false)

            isBlankSeedInstall = !alreadyInitialized && !hasCustomLegacyData

            val seedStudents: List<Student>
            val seedSettings: Settings
            if (legacyBundle != null && (legacyBundle.students.isNotEmpty() || legacyBundle.settings != DEFAULT_SETTINGS)) {
                seedStudents = legacyBundle.students
                seedSettings = legacyBundle.settings
            } else {
                seedStudents = SAMPLE_STUDENTS
                seedSettings = DEFAULT_SETTINGS
            }

            val workspace = makeWorkspace(
                schoolId = defaultSchoolId,
                joinCode = "LOCAL",
                approvalRequired = false,
                settings = seedSettings
            )
            val sorted = seedStudents.sortedWith(compareBy({ it.cls }, { it.roll }))
            val (curYear, normSessions) = AcademicYearEngine.normalizeSessions(
                sessions = legacyBundle?.academicSessions.orEmpty(),
                fallbackStudents = sorted,
                fallbackSettings = seedSettings,
                preferredCurrentYear = legacyBundle?.currentAcademicYear.orEmpty()
            )
            multiYearBySchoolFlow.value = mapOf(
                defaultSchoolId to MultiYearWorkspaceState(
                    currentAcademicYear = curYear,
                    selectedAcademicYear = curYear,
                    sessions = normSessions
                )
            )
            schoolsFlow.value = listOf(workspace)
            studentsBySchoolFlow.value = mapOf(defaultSchoolId to sorted)
            profileFlow.value = UserCloudProfile(
                id = userId,
                uid = userId,
                displayName = displayName,
                email = email,
                activeSchoolId = defaultSchoolId
            )
            rebuildMetaFromStudents(sorted)
            enqueuePersistLocked(defaultSchoolId, markInitialized = hasCustomLegacyData, debounceMs = 0L)
        }
    }

    fun markUserInitialized() {
        prefs.edit().putBoolean(KEY_USER_INITIALIZED, true).apply()
    }

    private fun makeWorkspace(
        schoolId: String,
        joinCode: String,
        approvalRequired: Boolean,
        settings: Settings
    ): SchoolWorkspace {
        return SchoolWorkspace(
            id = schoolId,
            ownerUid = userId,
            joinCode = joinCode.ifBlank { "LOCAL" },
            approvalRequired = approvalRequired,
            memberUids = listOf(userId),
            adminUids = listOf(userId),
            members = listOf(
                SchoolMemberProfile(
                    uid = userId,
                    name = displayName,
                    email = email,
                    role = MemberRole.ADMIN,
                    permissions = TeacherPermissions.fullAccess()
                )
            ),
            settings = settings
        )
    }

    private fun rebuildMetaFromStudents(list: List<Student>) {
        metaByStudentFlow.value = list.associate { st ->
            val createdMs = st.x[X_KEY_ADMISSION_AT]?.toLongOrNull()
            val updatedMs = st.x[X_KEY_EDITED_AT]?.toLongOrNull() ?: createdMs
            st.id to StudentSyncMeta(
                updatedByUid = userId,
                updatedByName = displayName,
                createdAt = createdMs?.let { Timestamp(Date(it)) },
                updatedAt = updatedMs?.let { Timestamp(Date(it)) }
            )
        }
    }

    private data class LoadedWorkspaceData(
        val activeId: String,
        val schools: List<SchoolWorkspace>,
        val studentsMap: Map<String, List<Student>>,
        val multiYearMap: Map<String, MultiYearWorkspaceState>
    )

    private fun loadWorkspaceFileLocked(): LoadedWorkspaceData? {
        if (!workspaceFile.exists()) return null
        return try {
            val root = JSONObject(workspaceFile.readText(Charsets.UTF_8))
            val arr = root.optJSONArray("schools") ?: return null
            if (arr.length() == 0) return null
            val schools = mutableListOf<SchoolWorkspace>()
            val studentsMap = linkedMapOf<String, List<Student>>()
            val multiYearMap = linkedMapOf<String, MultiYearWorkspaceState>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val sid = item.optString("id").trim()
                if (sid.isBlank()) continue
                val joinCode = item.optString("joinCode", "LOCAL")
                val approvalRequired = item.optBoolean("approvalRequired", false)
                val payloadRaw = item.optString("payloadJson")
                val bundle = if (payloadRaw.isNotBlank()) Repo.fromBackupJson(payloadRaw) else null
                val settings = bundle?.settings ?: DEFAULT_SETTINGS
                val students = (bundle?.students ?: emptyList()).sortedWith(compareBy({ it.cls }, { it.roll }))
                val (curYear, normSessions) = AcademicYearEngine.normalizeSessions(
                    sessions = bundle?.academicSessions.orEmpty(),
                    fallbackStudents = students,
                    fallbackSettings = settings,
                    preferredCurrentYear = bundle?.currentAcademicYear.orEmpty()
                )
                val activeSess = normSessions.firstOrNull {
                    AcademicYearEngine.isSameYear(it.year, curYear)
                } ?: normSessions.first()
                schools += makeWorkspace(sid, joinCode, approvalRequired, activeSess.settings)
                studentsMap[sid] = activeSess.students.sortedWith(compareBy({ it.cls }, { it.roll }))
                multiYearMap[sid] = MultiYearWorkspaceState(
                    currentAcademicYear = curYear,
                    selectedAcademicYear = curYear,
                    sessions = normSessions
                )
            }
            if (schools.isEmpty()) return null
            val rawActive = root.optString("activeSchoolId")
            val activeId = schools.find { it.id == rawActive }?.id ?: schools.first().id
            LoadedWorkspaceData(activeId, schools, studentsMap, multiYearMap)
        } catch (_: Exception) {
            null
        }
    }

    private fun syncActiveSessionSnapshotLocked(schoolId: String) {
        val activeSettings = schoolsFlow.value.find { it.id == schoolId }?.settings ?: DEFAULT_SETTINGS
        val activeStudents = studentsBySchoolFlow.value[schoolId].orEmpty()
        val prevMulti = multiYearBySchoolFlow.value[schoolId] ?: MultiYearWorkspaceState(
            currentAcademicYear = activeSettings.year.ifBlank { "২০২৬" },
            selectedAcademicYear = activeSettings.year.ifBlank { "২০২৬" }
        )
        val synced = AcademicYearEngine.syncSelectedSessionSnapshot(prevMulti, activeStudents, activeSettings)
        multiYearBySchoolFlow.value = multiYearBySchoolFlow.value + (schoolId to synced)
    }

    private fun enqueuePersistLocked(
        activeSchoolId: String,
        markInitialized: Boolean = true,
        debounceMs: Long = 350L,
        syncCurrentSession: Boolean = true
    ) {
        if (syncCurrentSession) {
            syncActiveSessionSnapshotLocked(activeSchoolId)
        }
        val activeSettings = schoolsFlow.value.find { it.id == activeSchoolId }?.settings ?: DEFAULT_SETTINGS
        val activeStudents = studentsBySchoolFlow.value[activeSchoolId].orEmpty()
        val schoolsSnapshot = schoolsFlow.value
        val studentsBySchoolSnapshot = studentsBySchoolFlow.value
        val multiYearSnapshot = multiYearBySchoolFlow.value
        synchronized(snapshotLock) {
            val carryInit = pendingSnapshot?.markInitialized == true
            pendingSnapshot = PendingPersistSnapshot(
                activeSchoolId = activeSchoolId,
                activeStudents = activeStudents,
                activeSettings = activeSettings,
                schools = schoolsSnapshot,
                studentsBySchool = studentsBySchoolSnapshot,
                multiYearBySchool = multiYearSnapshot,
                markInitialized = markInitialized || carryInit
            )
        }
        persistJob?.cancel()
        persistJob = ioScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            flushPendingSaves()
        }
    }

    override suspend fun flushPendingSaves() {
        withContext(Dispatchers.IO + NonCancellable) {
            persistMutex.withLock {
                while (true) {
                    val snap = synchronized(snapshotLock) {
                        pendingSnapshot.also { pendingSnapshot = null }
                    } ?: break
                    writeSnapshotLocked(snap)
                }
            }
        }
    }

    private fun writeSnapshotLocked(snap: PendingPersistSnapshot) {
        if (snap.markInitialized) {
            markUserInitialized()
        }
        val activeMulti = snap.multiYearBySchool[snap.activeSchoolId]
        val activeCurSession = activeMulti?.sessions?.firstOrNull {
            AcademicYearEngine.isSameYear(it.year, activeMulti.currentAcademicYear)
        }
        Repo.save(
            ctx = appContext,
            list = activeCurSession?.students ?: snap.activeStudents,
            st = activeCurSession?.settings ?: snap.activeSettings,
            currentAcademicYear = activeMulti?.currentAcademicYear.orEmpty(),
            academicSessions = activeMulti?.sessions.orEmpty()
        )

        val arr = JSONArray()
        snap.schools.forEach { school ->
            val multi = snap.multiYearBySchool[school.id]
            val curSession = multi?.sessions?.firstOrNull {
                AcademicYearEngine.isSameYear(it.year, multi.currentAcademicYear)
            }
            val stu = curSession?.students ?: snap.studentsBySchool[school.id].orEmpty()
            val settingsForRoot = curSession?.settings ?: school.settings
            val payloadJson = Repo.toJson(
                list = stu,
                st = settingsForRoot,
                currentAcademicYear = multi?.currentAcademicYear.orEmpty(),
                academicSessions = multi?.sessions.orEmpty()
            )
            arr.put(JSONObject().apply {
                put("id", school.id)
                put("joinCode", school.joinCode)
                put("approvalRequired", school.approvalRequired)
                put("payloadJson", payloadJson)
            })
        }
        val root = JSONObject().apply {
            put("schemaVersion", 1)
            put("activeSchoolId", snap.activeSchoolId)
            put("schools", arr)
        }.toString()

        val parent = workspaceFile.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val tmp = File(workspaceFile.parentFile, "${workspaceFile.name}.tmp")
        tmp.writeText(root, Charsets.UTF_8)
        if (!tmp.renameTo(workspaceFile)) {
            tmp.copyTo(workspaceFile, overwrite = true)
            tmp.delete()
        }
    }

    override suspend fun ensureUserProfile(): Result<UserCloudProfile> =
        Result.success(profileFlow.value!!)

    override fun observeUserProfile(): Flow<UserCloudProfile?> = profileFlow

    override suspend fun setActiveSchoolId(schoolId: String): Result<Unit> = mutex.withLock {
        val current = profileFlow.value ?: return@withLock Result.success(Unit)
        profileFlow.value = current.copy(
            activeSchoolId = schoolId,
            pendingSchoolId = "",
            pendingSchoolName = ""
        )
        enqueuePersistLocked(schoolId, markInitialized = false, debounceMs = 0L)
        Result.success(Unit)
    }

    override suspend fun cancelPendingJoinRequest(schoolId: String): Result<Unit> = mutex.withLock {
        val current = profileFlow.value ?: return@withLock Result.success(Unit)
        profileFlow.value = current.copy(pendingSchoolId = "", pendingSchoolName = "")
        Result.success(Unit)
    }

    override fun observeMySchools(): Flow<List<SchoolWorkspace>> = schoolsFlow

    override fun observeJoinRequests(schoolId: String, adminUid: String): Flow<List<JoinRequestItem>> =
        flowOf(emptyList())

    override suspend fun createSchool(
        schoolName: String,
        schoolAddress: String,
        year: String,
        baseSettings: Settings,
        initialStudents: List<Student>
    ): Result<SchoolWorkspace> = mutex.withLock {
        val cleanName = schoolName.trim().ifBlank { "প্রাথমিক বিদ্যালয়" }.take(160)
        val cleanAddr = schoolAddress.trim().take(240)
        val cleanYear = year.trim().ifBlank { "২০২৬" }.take(40)
        val schoolId = "sch_" + UUID.randomUUID().toString().replace("-", "").take(12)
        val nextSettings = baseSettings.copy(
            school = cleanName,
            schoolAddress = cleanAddr,
            year = cleanYear
        )
        val workspace = makeWorkspace(schoolId, "LOCAL", false, nextSettings)
        val sortedStudents = initialStudents.sortedWith(compareBy({ it.cls }, { it.roll }))
        val (curYear, normSessions) = AcademicYearEngine.normalizeSessions(
            sessions = listOf(AcademicYearSession(year = cleanYear, students = sortedStudents, settings = nextSettings)),
            fallbackStudents = sortedStudents,
            fallbackSettings = nextSettings,
            preferredCurrentYear = cleanYear
        )
        multiYearBySchoolFlow.value = mapOf(
            schoolId to MultiYearWorkspaceState(
                currentAcademicYear = curYear,
                selectedAcademicYear = curYear,
                sessions = normSessions
            )
        )
        schoolsFlow.value = listOf(workspace)
        studentsBySchoolFlow.value = mapOf(schoolId to sortedStudents)
        profileFlow.value = profileFlow.value?.copy(activeSchoolId = schoolId)
        rebuildMetaFromStudents(sortedStudents)
        enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 0L, syncCurrentSession = false)
        Result.success(workspace)
    }

    override suspend fun lookupSchoolCode(rawCode: String): Result<SchoolCodePreview?> =
        Result.failure(IllegalStateException("এই অ্যাপটি লোকাল + Google Drive মোডে চলছে (Firestore সীমিত করা হয়েছে)।"))

    override suspend fun joinSchoolWithCode(preview: SchoolCodePreview): Result<Boolean> =
        Result.failure(IllegalStateException("এই অ্যাপটি লোকাল + Google Drive মোডে চলছে (Firestore সীমিত করা হয়েছে)।"))

    override suspend fun approveJoinRequest(
        schoolId: String,
        req: JoinRequestItem,
        permissions: TeacherPermissions
    ): Result<Unit> = Result.success(Unit)

    override suspend fun rejectJoinRequest(schoolId: String, requestUid: String): Result<Unit> =
        Result.success(Unit)

    override suspend fun regenerateJoinCode(school: SchoolWorkspace): Result<String> =
        Result.success(school.joinCode.ifBlank { "LOCAL" })

    override suspend fun setApprovalRequired(school: SchoolWorkspace, required: Boolean): Result<Unit> =
        mutex.withLock {
            schoolsFlow.value = schoolsFlow.value.map {
                if (it.id == school.id) it.copy(approvalRequired = required) else it
            }
            enqueuePersistLocked(school.id, markInitialized = false, debounceMs = 0L)
            Result.success(Unit)
        }

    override suspend fun updateMemberPermissions(
        school: SchoolWorkspace,
        targetUid: String,
        permissions: TeacherPermissions
    ): Result<Unit> = Result.success(Unit)

    override suspend fun updateMemberRole(
        school: SchoolWorkspace,
        targetUid: String,
        role: MemberRole
    ): Result<Unit> = Result.success(Unit)

    override suspend fun removeMember(school: SchoolWorkspace, targetUid: String): Result<Unit> =
        Result.success(Unit)

    override suspend fun leaveSchool(school: SchoolWorkspace): Result<Unit> =
        Result.failure(IllegalStateException("লোকাল + Google Drive মোডে বিদ্যালয় ত্যাগ করার প্রয়োজন নেই।"))

    override suspend fun updateSchoolSettings(
        school: SchoolWorkspace,
        nextSettings: Settings
    ): Result<Unit> = mutex.withLock {
        schoolsFlow.value = schoolsFlow.value.map {
            if (it.id == school.id) it.copy(settings = nextSettings) else it
        }
        enqueuePersistLocked(school.id, markInitialized = true, debounceMs = 200L)
        Result.success(Unit)
    }

    override suspend fun updateSchoolResultRules(
        school: SchoolWorkspace,
        nextRules: ResultEvaluationRules
    ): Result<Unit> = mutex.withLock {
        schoolsFlow.value = schoolsFlow.value.map {
            if (it.id == school.id) it.copy(settings = it.settings.copy(resultRules = nextRules)) else it
        }
        enqueuePersistLocked(school.id, markInitialized = true, debounceMs = 200L)
        Result.success(Unit)
    }

    override fun observeSchoolStudents(
        schoolId: String
    ): Flow<Pair<List<Student>, Map<String, StudentSyncMeta>>> =
        combine(studentsBySchoolFlow, metaByStudentFlow) { bySchool, meta ->
            bySchool[schoolId].orEmpty() to meta
        }

    override suspend fun upsertStudent(
        schoolId: String,
        student: Student,
        existing: Student?
    ): Result<Unit> = mutex.withLock {
        val current = studentsBySchoolFlow.value[schoolId].orEmpty()
        val prev = existing ?: current.find { it.id == student.id }
        val nowTs = Timestamp(Date())
        val prevMeta = metaByStudentFlow.value[student.id]
        val createdAt = prevMeta?.createdAt
            ?: student.x[X_KEY_ADMISSION_AT]?.toLongOrNull()?.let { Timestamp(Date(it)) }
            ?: if (prev == null) nowTs else null
        val updatedAt = if (prev == null || prev != student) nowTs else prevMeta?.updatedAt
        metaByStudentFlow.value = metaByStudentFlow.value + (
            student.id to StudentSyncMeta(
                updatedByUid = userId,
                updatedByName = displayName,
                createdAt = createdAt,
                updatedAt = updatedAt
            )
            )
        val updated = (current.filterNot { it.id == student.id } + student)
            .sortedWith(compareBy({ it.cls }, { it.roll }))
        studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to updated)
        enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 200L)
        Result.success(Unit)
    }

    override suspend fun patchStudentField(
        schoolId: String,
        studentId: String,
        fieldPath: String,
        value: Any?
    ): Result<Unit> = mutex.withLock {
        val current = studentsBySchoolFlow.value[schoolId].orEmpty()
        val nowTs = Timestamp(Date())
        val updated = current.map { st ->
            if (st.id != studentId) st else applyFieldPatch(st, fieldPath, value)
        }
        val prevMeta = metaByStudentFlow.value[studentId]
        metaByStudentFlow.value = metaByStudentFlow.value + (
            studentId to StudentSyncMeta(
                updatedByUid = userId,
                updatedByName = displayName,
                createdAt = prevMeta?.createdAt,
                updatedAt = nowTs
            )
            )
        studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to updated)
        enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 350L)
        Result.success(Unit)
    }

    private fun applyFieldPatch(st: Student, fieldPath: String, value: Any?): Student {
        if (fieldPath.startsWith("m.")) {
            val key = fieldPath.removePrefix("m.")
            val nextM = st.m.toMutableMap()
            val num = (value as? Number)?.toDouble()
            if (num == null) nextM.remove(key) else nextM[key] = num
            return st.copy(m = nextM)
        }
        if (fieldPath.startsWith("x.")) {
            val key = fieldPath.removePrefix("x.")
            val text = (value as? String)?.trim()
            if (key == "UNION") {
                return st.copy(union = text.orEmpty())
            }
            val nextX = st.x.toMutableMap()
            if (text.isNullOrBlank()) nextX.remove(key) else nextX[key] = text
            return st.copy(x = nextX)
        }
        val text = (value as? String).orEmpty()
        return when (fieldPath) {
            "cls" -> {
                val nextCls = (value as? Number)?.toInt()?.coerceIn(0, 20) ?: st.cls
                st.copy(cls = nextCls, roll = if (nextCls == 0) 0 else st.roll)
            }
            "roll" -> {
                val rawRoll = (value as? Number)?.toInt()?.coerceIn(0, 9999) ?: st.roll
                st.copy(roll = if (st.cls <= 0) 0 else rawRoll)
            }
            "name" -> st.copy(name = text)
            "guardian" -> st.copy(guardian = text)
            "village" -> st.copy(village = text)
            "union" -> st.copy(union = text)
            "post" -> st.copy(post = text)
            "upazila" -> st.copy(upazila = text.ifBlank { DEFAULT_UPAZILA })
            "district" -> st.copy(district = text.ifBlank { DEFAULT_DISTRICT })
            "mobile" -> st.copy(mobile = text)
            "religion" -> st.copy(religion = text.ifBlank { "ইসলাম" })
            else -> st
        }
    }

    override suspend fun patchBatchXFields(
        schoolId: String,
        studentIds: Collection<String>,
        xUpdates: Map<String, String?>
    ): Result<Unit> = mutex.withLock {
        if (studentIds.isEmpty() || xUpdates.isEmpty()) return@withLock Result.success(Unit)
        val idSet = studentIds.toSet()
        val current = studentsBySchoolFlow.value[schoolId].orEmpty()
        val updated = current.map { st ->
            if (st.id !in idSet) st
            else {
                val nextX = st.x.toMutableMap()
                xUpdates.forEach { (k, v) ->
                    val cleanKey = k.trim()
                    if (cleanKey.isNotEmpty()) {
                        if (v.isNullOrBlank()) nextX.remove(cleanKey) else nextX[cleanKey] = v.trim().take(240)
                    }
                }
                st.copy(x = nextX)
            }
        }
        val nowTs = Timestamp(Date())
        val nextMeta = metaByStudentFlow.value.toMutableMap()
        idSet.forEach { sid ->
            val prevMeta = nextMeta[sid]
            nextMeta[sid] = StudentSyncMeta(
                updatedByUid = userId,
                updatedByName = displayName,
                createdAt = prevMeta?.createdAt,
                updatedAt = nowTs
            )
        }
        metaByStudentFlow.value = nextMeta
        studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to updated)
        enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 150L)
        Result.success(Unit)
    }

    override suspend fun patchBatchPerStudentXField(
        schoolId: String,
        xKey: String,
        valuesByStudentId: Map<String, String?>
    ): Result<Unit> = mutex.withLock {
        val cleanKey = xKey.trim()
        if (cleanKey.isEmpty() || valuesByStudentId.isEmpty()) return@withLock Result.success(Unit)
        val current = studentsBySchoolFlow.value[schoolId].orEmpty()
        val updated = current.map { st ->
            if (!valuesByStudentId.containsKey(st.id)) st
            else {
                val nextX = st.x.toMutableMap()
                val rawVal = valuesByStudentId[st.id]
                if (rawVal.isNullOrBlank()) nextX.remove(cleanKey) else nextX[cleanKey] = rawVal.trim().take(240)
                st.copy(x = nextX)
            }
        }
        val nowTs = Timestamp(Date())
        val nextMeta = metaByStudentFlow.value.toMutableMap()
        valuesByStudentId.keys.forEach { sid ->
            val prevMeta = nextMeta[sid]
            nextMeta[sid] = StudentSyncMeta(
                updatedByUid = userId,
                updatedByName = displayName,
                createdAt = prevMeta?.createdAt,
                updatedAt = nowTs
            )
        }
        metaByStudentFlow.value = nextMeta
        studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to updated)
        enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 150L)
        Result.success(Unit)
    }

    override suspend fun deleteStudent(schoolId: String, studentId: String): Result<Unit> = mutex.withLock {
        val current = studentsBySchoolFlow.value[schoolId].orEmpty()
        val updated = current.filterNot { it.id == studentId }
        metaByStudentFlow.value = metaByStudentFlow.value - studentId
        studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to updated)
        enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 0L)
        Result.success(Unit)
    }

    override suspend fun deleteAllSchoolStudents(
        schoolId: String,
        studentIds: List<String>
    ): Result<Unit> = mutex.withLock {
        val removeSet = studentIds.toSet()
        val current = studentsBySchoolFlow.value[schoolId].orEmpty()
        val updated = if (removeSet.isEmpty()) emptyList() else current.filterNot { it.id in removeSet }
        metaByStudentFlow.value = if (removeSet.isEmpty()) emptyMap() else metaByStudentFlow.value - removeSet
        studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to updated)
        enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 0L)
        Result.success(Unit)
    }

    override suspend fun syncBatchStudents(
        schoolId: String,
        previousList: List<Student>,
        nextList: List<Student>,
        deleteRemoved: Boolean
    ): Result<Unit> = mutex.withLock {
        val prevById = previousList.associateBy { it.id }
        val nowTs = Timestamp(Date())
        val nextMeta = metaByStudentFlow.value.toMutableMap()
        nextList.forEach { st ->
            val prev = prevById[st.id]
            val existingMeta = nextMeta[st.id]
            if (prev == null) {
                val createdAt = st.x[X_KEY_ADMISSION_AT]?.toLongOrNull()?.let { Timestamp(Date(it)) } ?: nowTs
                nextMeta[st.id] = StudentSyncMeta(
                    updatedByUid = userId,
                    updatedByName = displayName,
                    createdAt = existingMeta?.createdAt ?: createdAt,
                    updatedAt = existingMeta?.updatedAt ?: nowTs
                )
            } else if (prev != st) {
                nextMeta[st.id] = StudentSyncMeta(
                    updatedByUid = userId,
                    updatedByName = displayName,
                    createdAt = existingMeta?.createdAt ?: st.x[X_KEY_ADMISSION_AT]?.toLongOrNull()?.let { Timestamp(Date(it)) },
                    updatedAt = nowTs
                )
            }
        }
        val merged = if (deleteRemoved) {
            nextList
        } else {
            val nextById = nextList.associateBy { it.id }
            val current = studentsBySchoolFlow.value[schoolId].orEmpty()
            val kept = current.filterNot { nextById.containsKey(it.id) }
            kept + nextList
        }
        val sorted = merged.sortedWith(compareBy({ it.cls }, { it.roll }))
        metaByStudentFlow.value = nextMeta
        studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to sorted)
        enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 0L)
        Result.success(Unit)
    }

    override suspend fun saveSheetTemplate(schoolId: String, meta: BlankSheetQrMeta): Result<String> {
        val tid = meta.templateId.trim().uppercase().ifBlank { SheetQrCodec.computeTemplateId(meta) }.take(24)
        templateCache.put(meta.copy(templateId = tid))
        return Result.success(tid)
    }

    override suspend fun fetchSheetTemplate(schoolId: String, templateId: String): Result<BlankSheetQrMeta?> =
        Result.success(templateCache.get(templateId))

    override suspend fun fetchAllSheetTemplates(
        schoolId: String,
        limitCount: Long
    ): Result<List<BlankSheetQrMeta>> =
        Result.success(templateCache.getAll())

    override fun observeAcademicSessions(schoolId: String): Flow<MultiYearWorkspaceState> =
        multiYearBySchoolFlow.map { it[schoolId] ?: MultiYearWorkspaceState() }

    override suspend fun selectAcademicYear(schoolId: String, year: String): Result<Unit> = mutex.withLock {
        syncActiveSessionSnapshotLocked(schoolId)
        val currentState = multiYearBySchoolFlow.value[schoolId] ?: return@withLock Result.success(Unit)
        val selectedPair = AcademicYearEngine.selectSessionForView(currentState, year)
            ?: return@withLock Result.failure(IllegalArgumentException("শিক্ষাবর্ষ ($year) খুঁজে পাওয়া যায়নি"))
        val (nextState, targetSession) = selectedPair
        val sortedStudents = targetSession.students.sortedWith(compareBy({ it.cls }, { it.roll }))
        multiYearBySchoolFlow.value = multiYearBySchoolFlow.value + (schoolId to nextState)
        schoolsFlow.value = schoolsFlow.value.map {
            if (it.id == schoolId) it.copy(settings = targetSession.settings) else it
        }
        studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to sortedStudents)
        rebuildMetaFromStudents(sortedStudents)
        Result.success(Unit)
    }

    override suspend fun switchOrCreateActiveYear(
        schoolId: String,
        nextYear: String,
        carryStudents: Boolean,
        settings: Settings
    ): Result<Unit> = mutex.withLock {
        val currentStudents = studentsBySchoolFlow.value[schoolId].orEmpty()
        val currentSettings = schoolsFlow.value.find { it.id == schoolId }?.settings ?: settings
        val currentState = multiYearBySchoolFlow.value[schoolId] ?: MultiYearWorkspaceState(
            currentAcademicYear = currentSettings.year,
            selectedAcademicYear = currentSettings.year
        )
        val (nextState, targetSession) = AcademicYearEngine.switchOrCreateActiveYearState(
            state = currentState,
            currentStudents = currentStudents,
            currentSettings = currentSettings,
            nextYearRaw = nextYear,
            carryStudents = carryStudents
        )
        val sortedStudents = targetSession.students.sortedWith(compareBy({ it.cls }, { it.roll }))
        multiYearBySchoolFlow.value = multiYearBySchoolFlow.value + (schoolId to nextState)
        schoolsFlow.value = schoolsFlow.value.map {
            if (it.id == schoolId) it.copy(settings = targetSession.settings) else it
        }
        studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to sortedStudents)
        rebuildMetaFromStudents(sortedStudents)
        enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 0L, syncCurrentSession = false)
        Result.success(Unit)
    }

    override suspend fun commitPromotionToNewYear(
        schoolId: String,
        archivedSourceSession: AcademicYearSession,
        newActiveSession: AcademicYearSession
    ): Result<Unit> = mutex.withLock {
        val currentState = multiYearBySchoolFlow.value[schoolId] ?: MultiYearWorkspaceState(
            currentAcademicYear = archivedSourceSession.year,
            selectedAcademicYear = archivedSourceSession.year
        )
        val nextState = AcademicYearEngine.applyPromotionCommit(
            state = currentState,
            archivedSourceSession = archivedSourceSession,
            newActiveSession = newActiveSession
        )
        val sortedStudents = newActiveSession.students.sortedWith(compareBy({ it.cls }, { it.roll }))
        multiYearBySchoolFlow.value = multiYearBySchoolFlow.value + (schoolId to nextState)
        schoolsFlow.value = schoolsFlow.value.map {
            if (it.id == schoolId) it.copy(settings = newActiveSession.settings) else it
        }
        studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to sortedStudents)
        rebuildMetaFromStudents(sortedStudents)
        enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 0L, syncCurrentSession = false)
        Result.success(Unit)
    }

    override suspend fun recordStudentLeaver(
        schoolId: String,
        year: String,
        leaver: ArchivedStudentRecord,
        removeFromActive: Boolean
    ): Result<Unit> = mutex.withLock {
        syncActiveSessionSnapshotLocked(schoolId)
        val currentState = multiYearBySchoolFlow.value[schoolId] ?: return@withLock Result.success(Unit)
        val (nextState, updatedSess) = AcademicYearEngine.recordLeaverInState(
            state = currentState,
            year = year,
            leaver = leaver,
            removeFromActive = removeFromActive
        )
        if (updatedSess != null) {
            multiYearBySchoolFlow.value = multiYearBySchoolFlow.value + (schoolId to nextState)
            if (AcademicYearEngine.isSameYear(nextState.selectedAcademicYear, updatedSess.year)) {
                val sortedStudents = updatedSess.students.sortedWith(compareBy({ it.cls }, { it.roll }))
                studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to sortedStudents)
                rebuildMetaFromStudents(sortedStudents)
            }
            enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 0L, syncCurrentSession = false)
        }
        Result.success(Unit)
    }

    override suspend fun restoreLeaverToActiveClass(
        schoolId: String,
        exitYear: String,
        studentId: String,
        targetCls: Int,
        targetRoll: Int
    ): Result<Unit> = mutex.withLock {
        syncActiveSessionSnapshotLocked(schoolId)
        val currentState = multiYearBySchoolFlow.value[schoolId] ?: return@withLock Result.success(Unit)
        val (nextState, restored) = AcademicYearEngine.restoreLeaverInState(
            state = currentState,
            exitYear = exitYear,
            studentId = studentId,
            targetCls = targetCls,
            targetRoll = targetRoll
        )
        if (restored != null) {
            multiYearBySchoolFlow.value = multiYearBySchoolFlow.value + (schoolId to nextState)
            val viewedSess = nextState.sessions.firstOrNull {
                AcademicYearEngine.isSameYear(it.year, nextState.selectedAcademicYear)
            }
            if (viewedSess != null) {
                val sortedStudents = viewedSess.students.sortedWith(compareBy({ it.cls }, { it.roll }))
                studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to sortedStudents)
                rebuildMetaFromStudents(sortedStudents)
            }
            enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 0L, syncCurrentSession = false)
        }
        Result.success(Unit)
    }

    override suspend fun restoreMultiYearSessions(
        schoolId: String,
        currentAcademicYear: String,
        sessions: List<AcademicYearSession>
    ): Result<Unit> = mutex.withLock {
        val currentSettings = schoolsFlow.value.find { it.id == schoolId }?.settings ?: DEFAULT_SETTINGS
        val currentStudents = studentsBySchoolFlow.value[schoolId].orEmpty()
        val (curYear, normSessions) = AcademicYearEngine.normalizeSessions(
            sessions = sessions,
            fallbackStudents = currentStudents,
            fallbackSettings = currentSettings,
            preferredCurrentYear = currentAcademicYear
        )
        val activeSess = normSessions.firstOrNull { AcademicYearEngine.isSameYear(it.year, curYear) } ?: normSessions.first()
        val nextState = MultiYearWorkspaceState(
            currentAcademicYear = curYear,
            selectedAcademicYear = curYear,
            sessions = normSessions
        )
        val sortedStudents = activeSess.students.sortedWith(compareBy({ it.cls }, { it.roll }))
        multiYearBySchoolFlow.value = multiYearBySchoolFlow.value + (schoolId to nextState)
        schoolsFlow.value = schoolsFlow.value.map {
            if (it.id == schoolId) it.copy(settings = activeSess.settings) else it
        }
        studentsBySchoolFlow.value = studentsBySchoolFlow.value + (schoolId to sortedStudents)
        rebuildMetaFromStudents(sortedStudents)
        enqueuePersistLocked(schoolId, markInitialized = true, debounceMs = 0L, syncCurrentSession = false)
        Result.success(Unit)
    }

    companion object {
        private const val KEY_USER_INITIALIZED = "has_user_initialized"
    }
}

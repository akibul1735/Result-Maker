package com.kgps.result.backup

import android.content.Context
import com.kgps.result.DEFAULT_SETTINGS
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentPhotoStore
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.fromBn
import org.json.JSONArray
import org.json.JSONObject

data class PhotoAppearance(
    val yearKey: String,
    val yearLabel: String,
    val cls: Int,
    val classLabel: String,
    val roll: Int,
    val studentName: String,
    val sha256: String,
    val recordedAtMs: Long
)

data class DrivePhotoAsset(
    val sha256: String,
    val driveFileId: String,
    val fileName: String,
    val folderYear: String,
    val folderClass: String,
    val sizeBytes: Long,
    val uploadedAtMs: Long
) {
    val driveFolderLocationLabel: String
        get() = listOf(folderYear, folderClass).filter { it.isNotBlank() }.joinToString(" / ")
}

data class StudentPhotoIndexEntry(
    val studentId: String,
    val latestName: String,
    val latestGuardian: String = "",
    val currentSha256: String = "",
    val lastKnownCls: Int = 1,
    val lastKnownYearKey: String = "",
    val lastKnownYearLabel: String = "",
    val lastKnownRoll: Int = 0,
    val archived: Boolean = false,
    val updatedAtMs: Long = 0L,
    val appearances: List<PhotoAppearance> = emptyList()
)

data class PhotoDriveIndex(
    val schemaVersion: Int = 1,
    val schoolCode: String = "",
    val schoolName: String = "",
    val updatedAtMs: Long = 0L,
    val assetsByHash: Map<String, DrivePhotoAsset> = emptyMap(),
    val students: Map<String, StudentPhotoIndexEntry> = emptyMap()
)

enum class PhotoArchiveFilter(val labelBn: String) {
    ALL("সবাই"),
    ACTIVE_ONLY("বর্তমান"),
    ARCHIVED_ONLY("প্রাক্তন / পাস করা")
}

data class PhotoArchiveItem(
    val studentId: String,
    val displayName: String,
    val guardian: String,
    val yearKey: String,
    val yearLabel: String,
    val cls: Int,
    val classLabel: String,
    val roll: Int,
    val archived: Boolean,
    val sha256: String,
    val asset: DrivePhotoAsset,
    val historySummary: String,
    val totalAppearances: Int
)

data class PhotoUploadPlanItem(
    val student: Student,
    val sha256: String,
    val yearFolder: String,
    val classFolder: String,
    val fileName: String
)

data class PhotoSyncOutcome(
    val uploadedCount: Int,
    val linkedCount: Int,
    val totalTrackedStudents: Int,
    val totalUniqueAssets: Int,
    val summaryBn: String
)

data class PhotoImportOutcome(
    val downloadedCount: Int,
    val skippedAlreadyMatched: Int,
    val totalIndexEntries: Int
)

/**
 * শিক্ষার্থীর ছবির আলাদা Google Drive সাব-ব্যাকআপ ও ইনক্রিমেন্টাল সিঙ্ক ম্যানেজার:
 * - Drive ফোল্ডার: `Result Maker Backups/student_photos/<শিক্ষাবর্ষ>/<শ্রেণি>/<ফাইল>.jpg`
 * - পয়েন্টার ও হ্যাশ ডিডুপ্লিকেশন: একই ছবি (SHA-256) একাধিক বছর/শ্রেণিতে প্রমোশন হলেও
 *   Drive-এ কখনোই ডুপ্লিকেট আপলোড/কপি হয় না; কেবল `photo_index.json`-এ বছর/শ্রেণি লিঙ্ক যুক্ত হয়।
 * - কেবল একটি ছবি যোগ বা পরিবর্তন হলে কেবল সেই একটি ছবিই আপলোড হয়।
 * - শিক্ষার্থী পাস করে চলে গেলে/তালিকা থেকে বাদ গেলেও Drive-এ ছবি ও ইতিহাস আর্কাইভ থাকে।
 */
object StudentPhotoDriveSyncManager {

    const val PHOTO_INDEX_FILE = "photo_index.json"
    private const val PREFS_PHOTO_SYNC_PREFIX = "rm_photo_drive_sync_"
    private const val KEY_SYNCED_SIGNATURES = "synced_signatures_json"
    private const val KEY_LAST_INDEX_HASH = "last_index_hash"
    private const val KEY_PENDING_CLEARED_IDS = "pending_cleared_student_ids"

    fun normalizeYearKey(rawYear: String): String {
        val ascii = fromBn(rawYear).trim()
        val fourDigit = Regex("(19|20)\\d{2}").find(ascii)?.value
        if (fourDigit != null) return fourDigit
        val digitsOnly = ascii.filter { it.isDigit() }
        if (digitsOnly.length >= 4) return digitsOnly.take(4)
        return ascii.ifBlank { "2026" }
    }

    fun formatYearFolderName(settings: Settings): String {
        val raw = settings.year.trim().ifBlank { "২০২৬" }
        return sanitizeFolderName(raw, "২০২৬")
    }

    fun sanitizeFolderName(raw: String, fallback: String): String {
        val clean = raw.trim()
            .replace(Regex("[/\\\\:*?\"<>|]+"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(48)
        return clean.ifBlank { fallback }
    }

    fun buildPhotoFileName(roll: Int, name: String, studentId: String): String {
        val rollTag = roll.coerceIn(0, 9999).toString().padStart(2, '0')
        val cleanName = name.trim()
            .replace(Regex("[/\\\\:*?\"<>|]+"), "")
            .replace(Regex("\\s+"), "_")
            .take(24)
            .ifBlank { "student" }
        val shortId = studentId.trim()
            .replace(Regex("[^A-Za-z0-9_-]"), "")
            .take(8)
            .ifBlank { "id" }
        return "${rollTag}_${cleanName}_${shortId}.jpg"
    }

    internal fun buildStudentSyncSignature(
        sha256: String,
        yearKey: String,
        cls: Int,
        roll: Int,
        name: String
    ): String = "$sha256|$yearKey|$cls|$roll|${name.trim()}"

    fun encodeIndex(index: PhotoDriveIndex): String {
        val assetsObj = JSONObject()
        index.assetsByHash.toSortedMap().forEach { (hash, asset) ->
            assetsObj.put(hash, JSONObject().apply {
                put("sha256", asset.sha256)
                put("driveFileId", asset.driveFileId)
                put("fileName", asset.fileName)
                put("folderYear", asset.folderYear)
                put("folderClass", asset.folderClass)
                put("sizeBytes", asset.sizeBytes)
                put("uploadedAtMs", asset.uploadedAtMs)
            })
        }
        val studentsObj = JSONObject()
        index.students.toSortedMap().forEach { (sid, entry) ->
            studentsObj.put(sid, JSONObject().apply {
                put("studentId", entry.studentId)
                put("latestName", entry.latestName)
                if (entry.latestGuardian.isNotBlank()) put("latestGuardian", entry.latestGuardian)
                put("currentSha256", entry.currentSha256)
                put("lastKnownCls", entry.lastKnownCls)
                put("lastKnownYearKey", entry.lastKnownYearKey)
                put("lastKnownYearLabel", entry.lastKnownYearLabel)
                put("lastKnownRoll", entry.lastKnownRoll)
                put("archived", entry.archived)
                put("updatedAtMs", entry.updatedAtMs)
                put("appearances", JSONArray().apply {
                    entry.appearances.forEach { ap ->
                        put(JSONObject().apply {
                            put("yearKey", ap.yearKey)
                            put("yearLabel", ap.yearLabel)
                            put("cls", ap.cls)
                            put("classLabel", ap.classLabel)
                            put("roll", ap.roll)
                            put("studentName", ap.studentName)
                            put("sha256", ap.sha256)
                            put("recordedAtMs", ap.recordedAtMs)
                        })
                    }
                })
            })
        }
        return JSONObject().apply {
            put("schemaVersion", index.schemaVersion)
            put("schoolCode", index.schoolCode)
            put("schoolName", index.schoolName)
            put("updatedAtMs", index.updatedAtMs)
            put("assetsByHash", assetsObj)
            put("students", studentsObj)
        }.toString()
    }

    fun decodeIndex(raw: String): PhotoDriveIndex? = runCatching {
        val obj = JSONObject(raw)
        val assetsObj = obj.optJSONObject("assetsByHash") ?: JSONObject()
        val assets = linkedMapOf<String, DrivePhotoAsset>()
        val aKeys = assetsObj.keys()
        while (aKeys.hasNext()) {
            val k = aKeys.next()
            val item = assetsObj.optJSONObject(k) ?: continue
            val sha = item.optString("sha256", k).ifBlank { k }
            val fid = item.optString("driveFileId")
            if (sha.isBlank() || fid.isBlank()) continue
            assets[sha] = DrivePhotoAsset(
                sha256 = sha,
                driveFileId = fid,
                fileName = item.optString("fileName"),
                folderYear = item.optString("folderYear"),
                folderClass = item.optString("folderClass"),
                sizeBytes = item.optLong("sizeBytes", 0L),
                uploadedAtMs = item.optLong("uploadedAtMs", 0L)
            )
        }

        val studentsObj = obj.optJSONObject("students") ?: JSONObject()
        val students = linkedMapOf<String, StudentPhotoIndexEntry>()
        val sKeys = studentsObj.keys()
        while (sKeys.hasNext()) {
            val k = sKeys.next()
            val sObj = studentsObj.optJSONObject(k) ?: continue
            val sid = sObj.optString("studentId", k).ifBlank { k }
            if (sid.isBlank()) continue
            val apArr = sObj.optJSONArray("appearances") ?: JSONArray()
            val appearances = (0 until apArr.length()).mapNotNull { idx ->
                val aObj = apArr.optJSONObject(idx) ?: return@mapNotNull null
                val sha = aObj.optString("sha256")
                val yk = aObj.optString("yearKey")
                if (sha.isBlank() || yk.isBlank()) return@mapNotNull null
                PhotoAppearance(
                    yearKey = yk,
                    yearLabel = aObj.optString("yearLabel", yk).ifBlank { yk },
                    cls = aObj.optInt("cls", 1),
                    classLabel = aObj.optString("classLabel"),
                    roll = aObj.optInt("roll", 0),
                    studentName = aObj.optString("studentName"),
                    sha256 = sha,
                    recordedAtMs = aObj.optLong("recordedAtMs", 0L)
                )
            }
            students[sid] = StudentPhotoIndexEntry(
                studentId = sid,
                latestName = sObj.optString("latestName"),
                latestGuardian = sObj.optString("latestGuardian"),
                currentSha256 = sObj.optString("currentSha256"),
                lastKnownCls = sObj.optInt("lastKnownCls", 1),
                lastKnownYearKey = sObj.optString("lastKnownYearKey"),
                lastKnownYearLabel = sObj.optString("lastKnownYearLabel"),
                lastKnownRoll = sObj.optInt("lastKnownRoll", 0),
                archived = sObj.optBoolean("archived", false),
                updatedAtMs = sObj.optLong("updatedAtMs", 0L),
                appearances = appearances
            )
        }

        PhotoDriveIndex(
            schemaVersion = obj.optInt("schemaVersion", 1),
            schoolCode = obj.optString("schoolCode"),
            schoolName = obj.optString("schoolName"),
            updatedAtMs = obj.optLong("updatedAtMs", 0L),
            assetsByHash = assets,
            students = students
        )
    }.getOrNull()

    /**
     * কোন কোন ছবির বাইনারি ফাইল আসলেই Drive-এ আপলোড করতে হবে তা নির্ণয় করে।
     * যে ছবির SHA-256 ইতোমধ্যে remoteIndex.assetsByHash-এ আছে, তা পুনরায় আপলোড হবে না।
     */
    fun planMissingBinaryUploads(
        remoteIndex: PhotoDriveIndex?,
        settings: Settings,
        targetStudents: List<Student>,
        localPhotoHashes: Map<String, String>
    ): List<PhotoUploadPlanItem> {
        val existingHashes = remoteIndex?.assetsByHash.orEmpty()
        val yearFolder = formatYearFolderName(settings)
        val seenHashesInPlan = mutableSetOf<String>()
        val plan = mutableListOf<PhotoUploadPlanItem>()
        targetStudents.forEach { student ->
            val sha = localPhotoHashes[student.id]?.trim().orEmpty()
            if (sha.isBlank()) return@forEach
            if (existingHashes.containsKey(sha)) return@forEach
            if (!seenHashesInPlan.add(sha)) return@forEach
            val classFolder = sanitizeFolderName(classNameBn(student.cls, settings), "শ্রেণি_${student.cls}")
            val fileName = buildPhotoFileName(student.roll, student.name, student.id)
            plan += PhotoUploadPlanItem(
                student = student,
                sha256 = sha,
                yearFolder = yearFolder,
                classFolder = classFolder,
                fileName = fileName
            )
        }
        return plan
    }

    /**
     * রিমোট সূচি, সক্রিয় শিক্ষার্থী, নতুন আপলোড হওয়া অ্যাসেট ও মুছে ফেলা/প্রাক্তন অবস্থা মিলিয়ে
     * নতুন `PhotoDriveIndex` তৈরি করে (একই ছবি কখনোই ডুপ্লিকেট হয় না, প্রমোশন/পুরোনো ইতিহাস অক্ষত থাকে)।
     */
    fun reconcilePhotoIndex(
        remoteIndex: PhotoDriveIndex?,
        schoolCode: String,
        settings: Settings,
        allActiveStudents: List<Student>,
        syncedLocalHashes: Map<String, String>,
        newlyUploadedAssets: Map<String, DrivePhotoAsset>,
        targetStudentId: String? = null,
        explicitlyClearedStudentId: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): PhotoDriveIndex {
        val mergedAssets = linkedMapOf<String, DrivePhotoAsset>()
        remoteIndex?.assetsByHash?.let { mergedAssets.putAll(it) }
        mergedAssets.putAll(newlyUploadedAssets)

        val mergedStudents = linkedMapOf<String, StudentPhotoIndexEntry>()
        remoteIndex?.students?.let { mergedStudents.putAll(it) }

        val yearKey = normalizeYearKey(settings.year)
        val yearLabel = settings.year.trim().ifBlank { "২০২৬" }
        val activeIds = allActiveStudents.map { it.id }.toSet()

        // Mark students who passed out or were removed from roster as archived (never delete Drive photo)
        if (targetStudentId == null && explicitlyClearedStudentId == null && allActiveStudents.isNotEmpty()) {
            mergedStudents.keys.toList().forEach { sid ->
                if (sid !in activeIds) {
                    val prev = mergedStudents[sid] ?: return@forEach
                    if (!prev.archived) {
                        mergedStudents[sid] = prev.copy(archived = true, updatedAtMs = nowMs)
                    }
                }
            }
        }

        // Update active student(s) that have local photos (either target single student or full roster)
        val studentsToProcess = if (targetStudentId != null) {
            allActiveStudents.filter { it.id == targetStudentId }
        } else {
            allActiveStudents
        }

        studentsToProcess.forEach { st ->
            val sha = syncedLocalHashes[st.id]?.trim().orEmpty()
            if (sha.isBlank() || !mergedAssets.containsKey(sha)) return@forEach
            val prev = mergedStudents[st.id]
            val clsLabel = classNameBn(st.cls, settings)
            val prevAppearances = prev?.appearances.orEmpty().toMutableList()

            val existingIdx = prevAppearances.indexOfFirst { it.yearKey == yearKey && it.cls == st.cls }
            val nextAppearance = PhotoAppearance(
                yearKey = yearKey,
                yearLabel = yearLabel,
                cls = st.cls,
                classLabel = clsLabel,
                roll = st.roll,
                studentName = st.name,
                sha256 = sha,
                recordedAtMs = nowMs
            )
            if (existingIdx >= 0) {
                val curAp = prevAppearances[existingIdx]
                if (curAp.sha256 != sha || curAp.roll != st.roll || curAp.studentName != st.name || curAp.classLabel != clsLabel) {
                    prevAppearances[existingIdx] = nextAppearance
                }
            } else {
                prevAppearances += nextAppearance
            }

            val sortedAppearances = prevAppearances.sortedWith(
                compareBy<PhotoAppearance> { it.yearKey }.thenBy { it.cls }.thenBy { it.recordedAtMs }
            )

            mergedStudents[st.id] = StudentPhotoIndexEntry(
                studentId = st.id,
                latestName = st.name.ifBlank { prev?.latestName.orEmpty() },
                latestGuardian = st.guardian.ifBlank { prev?.latestGuardian.orEmpty() },
                currentSha256 = sha,
                lastKnownCls = st.cls,
                lastKnownYearKey = yearKey,
                lastKnownYearLabel = yearLabel,
                lastKnownRoll = st.roll,
                archived = false,
                updatedAtMs = nowMs,
                appearances = sortedAppearances
            )
        }

        // If user explicitly clicked "ছবি সরান" on an active student card, clear active pointer
        // and mark as archived in the photo index so it no longer appears as a current active photo
        if (!explicitlyClearedStudentId.isNullOrBlank()) {
            val prev = mergedStudents[explicitlyClearedStudentId]
            if (prev != null && (prev.currentSha256.isNotBlank() || !prev.archived)) {
                mergedStudents[explicitlyClearedStudentId] = prev.copy(
                    currentSha256 = "",
                    archived = true,
                    updatedAtMs = nowMs
                )
            }
        }

        val changedFromRemote = remoteIndex == null ||
            remoteIndex.assetsByHash != mergedAssets ||
            remoteIndex.students != mergedStudents ||
            remoteIndex.schoolCode != schoolCode ||
            remoteIndex.schoolName != settings.school

        return PhotoDriveIndex(
            schemaVersion = 1,
            schoolCode = schoolCode,
            schoolName = settings.school,
            updatedAtMs = if (changedFromRemote) nowMs else remoteIndex!!.updatedAtMs,
            assetsByHash = mergedAssets,
            students = mergedStudents
        )
    }

    // ---------- Archive Query Helpers (Pure Kotlin / JVM Testable) ----------

    fun buildArchiveYears(index: PhotoDriveIndex): List<Pair<String, String>> {
        val map = linkedMapOf<String, String>()
        index.students.values.forEach { entry ->
            entry.appearances.forEach { ap ->
                if (ap.yearKey.isNotBlank() && !map.containsKey(ap.yearKey)) {
                    map[ap.yearKey] = ap.yearLabel.ifBlank { ap.yearKey }
                }
            }
        }
        return map.entries
            .sortedByDescending { it.key }
            .map { it.key to it.value }
    }

    fun buildArchiveClasses(index: PhotoDriveIndex, yearKey: String? = null): List<Pair<Int, String>> {
        val map = linkedMapOf<Int, String>()
        index.students.values.forEach { entry ->
            entry.appearances.forEach { ap ->
                if (yearKey == null || ap.yearKey == yearKey) {
                    if (!map.containsKey(ap.cls)) {
                        map[ap.cls] = ap.classLabel.ifBlank { classNameBn(ap.cls, DEFAULT_SETTINGS) }
                    }
                }
            }
        }
        return map.entries
            .sortedBy { it.key }
            .map { it.key to it.value }
    }

    fun filterArchiveItems(
        index: PhotoDriveIndex,
        yearKey: String? = null,
        cls: Int? = null,
        filter: PhotoArchiveFilter = PhotoArchiveFilter.ALL,
        query: String = ""
    ): List<PhotoArchiveItem> {
        val normQuery = query.trim().lowercase()
        val out = mutableListOf<PhotoArchiveItem>()

        index.students.values.forEach { entry ->
            val isActivePhoto = !entry.archived && entry.currentSha256.isNotBlank()
            when (filter) {
                PhotoArchiveFilter.ACTIVE_ONLY -> if (!isActivePhoto) return@forEach
                PhotoArchiveFilter.ARCHIVED_ONLY -> if (isActivePhoto) return@forEach
                PhotoArchiveFilter.ALL -> Unit
            }

            val historySummary = entry.appearances
                .sortedWith(compareBy<PhotoAppearance> { it.yearKey }.thenBy { it.cls })
                .joinToString(" → ") { ap ->
                    val yLbl = ap.yearLabel.ifBlank { ap.yearKey }
                    val cLbl = ap.classLabel.ifBlank { bn(ap.cls.toString()) }
                    "$yLbl ($cLbl)"
                }

            val matchingAppearances = when {
                yearKey != null && cls != null -> entry.appearances.filter { it.yearKey == yearKey && it.cls == cls }
                yearKey != null -> entry.appearances.filter { it.yearKey == yearKey }
                cls != null -> entry.appearances.filter { it.cls == cls }.sortedByDescending { it.yearKey }.take(1)
                else -> {
                    val preferred = entry.appearances
                        .sortedWith(compareByDescending<PhotoAppearance> { it.yearKey }.thenByDescending { it.recordedAtMs })
                        .firstOrNull { ap -> entry.currentSha256.isBlank() || ap.sha256 == entry.currentSha256 }
                        ?: entry.appearances.lastOrNull()
                    listOfNotNull(preferred)
                }
            }

            matchingAppearances.forEach { ap ->
                val asset = index.assetsByHash[ap.sha256] ?: return@forEach
                val displayName = ap.studentName.ifBlank { entry.latestName }.ifBlank { "রোল ${bn(ap.roll.toString())}" }
                if (normQuery.isNotBlank()) {
                    val rollAscii = ap.roll.toString()
                    val rollBn = bn(rollAscii)
                    val matched = displayName.lowercase().contains(normQuery) ||
                        entry.latestGuardian.lowercase().contains(normQuery) ||
                        rollAscii == normQuery ||
                        rollBn == normQuery
                    if (!matched) return@forEach
                }
                out += PhotoArchiveItem(
                    studentId = entry.studentId,
                    displayName = displayName,
                    guardian = entry.latestGuardian,
                    yearKey = ap.yearKey,
                    yearLabel = ap.yearLabel.ifBlank { ap.yearKey },
                    cls = ap.cls,
                    classLabel = ap.classLabel.ifBlank { classNameBn(ap.cls, DEFAULT_SETTINGS) },
                    roll = ap.roll,
                    archived = !isActivePhoto,
                    sha256 = ap.sha256,
                    asset = asset,
                    historySummary = historySummary,
                    totalAppearances = entry.appearances.size
                )
            }
        }

        return out.sortedWith(
            compareByDescending<PhotoArchiveItem> { it.yearKey }
                .thenBy { it.cls }
                .thenBy { it.roll }
                .thenBy { it.displayName }
        )
    }

    // ---------- Network / Drive Sync Operations ----------

    suspend fun syncPhotos(
        ctx: Context,
        userId: String,
        accessToken: String,
        schoolCode: String,
        students: List<Student>,
        settings: Settings,
        targetStudentId: String? = null,
        explicitlyClearedStudentId: String? = null,
        forceFullScan: Boolean = false
    ): Result<PhotoSyncOutcome> = runCatching {
        val yearKey = normalizeYearKey(settings.year)
        val localState = loadSyncedSignatures(ctx, userId).toMutableMap()

        // Ultra-fast skip check for single-student photo events
        if (!forceFullScan && targetStudentId != null && explicitlyClearedStudentId == null) {
            val targetStudent = students.firstOrNull { it.id == targetStudentId }
            val localHash = StudentPhotoStore.computeLocalPhotoHash(ctx, targetStudentId)
            if (targetStudent != null && localHash != null) {
                val sig = buildStudentSyncSignature(
                    sha256 = localHash,
                    yearKey = yearKey,
                    cls = targetStudent.cls,
                    roll = targetStudent.roll,
                    name = targetStudent.name
                )
                if (localState[targetStudentId] == sig) {
                    return@runCatching PhotoSyncOutcome(
                        uploadedCount = 0,
                        linkedCount = 0,
                        totalTrackedStudents = localState.size,
                        totalUniqueAssets = localState.size,
                        summaryBn = "ছবি ইতিমধ্যেই Drive-এ সিঙ্ক অবস্থায় আছে"
                    )
                }
            }
        }

        val photosRootId = GoogleDriveBackupClient.ensureStudentPhotosFolder(accessToken).getOrThrow()
        val remoteIndexRaw = GoogleDriveBackupClient.downloadFileByNameInFolder(
            accessToken,
            photosRootId,
            PHOTO_INDEX_FILE
        ).getOrNull()
        val remoteIndex = remoteIndexRaw?.let(::decodeIndex)

        val candidates = when {
            targetStudentId != null -> students.filter { it.id == targetStudentId }
            else -> students
        }

        val localHashes = linkedMapOf<String, String>()
        candidates.forEach { st ->
            StudentPhotoStore.computeLocalPhotoHash(ctx, st.id)?.let { sha ->
                localHashes[st.id] = sha
            }
        }

        val uploadPlan = planMissingBinaryUploads(
            remoteIndex = remoteIndex,
            settings = settings,
            targetStudents = candidates,
            localPhotoHashes = localHashes
        )

        val folderCache = mutableMapOf<Pair<String, String>, String>()
        val yearFolderIdCache = mutableMapOf<String, String>()
        val newlyUploadedAssets = linkedMapOf<String, DrivePhotoAsset>()
        val nowMs = System.currentTimeMillis()

        uploadPlan.forEach { item ->
            val bytes = StudentPhotoStore.readPhotoBytes(ctx, item.student.id) ?: return@forEach
            val targetFolderId = folderCache.getOrPut(item.yearFolder to item.classFolder) {
                val yId = yearFolderIdCache.getOrPut(item.yearFolder) {
                    GoogleDriveBackupClient.ensureSubfolder(accessToken, photosRootId, item.yearFolder).getOrThrow()
                }
                GoogleDriveBackupClient.ensureSubfolder(accessToken, yId, item.classFolder).getOrThrow()
            }
            val uploaded = GoogleDriveBackupClient.uploadBinaryFileToFolder(
                accessToken = accessToken,
                folderId = targetFolderId,
                fileName = item.fileName,
                mimeType = "image/jpeg",
                bytes = bytes
            ).getOrThrow()

            newlyUploadedAssets[item.sha256] = DrivePhotoAsset(
                sha256 = item.sha256,
                driveFileId = uploaded.id,
                fileName = uploaded.name.ifBlank { item.fileName },
                folderYear = item.yearFolder,
                folderClass = item.classFolder,
                sizeBytes = uploaded.sizeBytes.takeIf { it > 0L } ?: bytes.size.toLong(),
                uploadedAtMs = nowMs
            )
        }

        val pendingCleared = loadPendingClearedIds(ctx, userId).toMutableSet()
        if (!explicitlyClearedStudentId.isNullOrBlank()) {
            pendingCleared += explicitlyClearedStudentId
        }
        // Remove any student who now has a new local photo from pending cleared set
        localHashes.keys.forEach { sid -> pendingCleared.remove(sid) }

        var nextIndex = reconcilePhotoIndex(
            remoteIndex = remoteIndex,
            schoolCode = schoolCode,
            settings = settings,
            allActiveStudents = students,
            syncedLocalHashes = localHashes,
            newlyUploadedAssets = newlyUploadedAssets,
            targetStudentId = targetStudentId,
            explicitlyClearedStudentId = explicitlyClearedStudentId,
            nowMs = nowMs
        )
        // Flush any previously queued offline deletions against the reconciled index
        pendingCleared.forEach { clearedId ->
            if (clearedId != explicitlyClearedStudentId) {
                nextIndex = reconcilePhotoIndex(
                    remoteIndex = nextIndex,
                    schoolCode = schoolCode,
                    settings = settings,
                    allActiveStudents = students,
                    syncedLocalHashes = localHashes,
                    newlyUploadedAssets = emptyMap(),
                    targetStudentId = targetStudentId,
                    explicitlyClearedStudentId = clearedId,
                    nowMs = nowMs
                )
            }
        }

        val encodedNext = encodeIndex(nextIndex)
        val encodedHash = StudentPhotoStore.computeSha256(encodedNext.toByteArray(Charsets.UTF_8))
        val prevIndexHash = loadLastIndexHash(ctx, userId)
        val indexChanged = remoteIndex == null ||
            remoteIndex != nextIndex ||
            prevIndexHash != encodedHash ||
            newlyUploadedAssets.isNotEmpty()

        if (indexChanged) {
            GoogleDriveBackupClient.uploadJsonToFolder(
                accessToken = accessToken,
                folderId = photosRootId,
                fileName = PHOTO_INDEX_FILE,
                jsonContent = encodedNext
            ).getOrThrow()
            saveLastIndexHash(ctx, userId, encodedHash)
        }

        // Update local synced state for processed students
        candidates.forEach { st ->
            val sha = localHashes[st.id]
            if (sha != null && nextIndex.assetsByHash.containsKey(sha)) {
                localState[st.id] = buildStudentSyncSignature(sha, yearKey, st.cls, st.roll, st.name)
            }
        }
        pendingCleared.forEach { localState.remove(it) }
        saveSyncedSignatures(ctx, userId, localState)
        savePendingClearedIds(ctx, userId, emptySet())

        val linkedCount = localHashes.count { (sid, sha) ->
            remoteIndex?.assetsByHash?.containsKey(sha) == true &&
                remoteIndex.students[sid]?.let { prev ->
                    prev.lastKnownYearKey != yearKey || prev.lastKnownCls != stClsOf(students, sid)
                } == true
        }

        val summary = when {
            newlyUploadedAssets.size == 1 -> {
                val firstAsset = newlyUploadedAssets.values.first()
                "১টি ছবি আপলোড হয়েছে (${firstAsset.folderYear} · ${firstAsset.folderClass})"
            }
            newlyUploadedAssets.size > 1 ->
                "${bn(newlyUploadedAssets.size.toString())}টি নতুন ছবি আপলোড হয়েছে"
            linkedCount > 0 ->
                "${bn(linkedCount.toString())}টি ছবি নতুন শ্রেণিতে লিঙ্ক হয়েছে (০ ডুপ্লিকেট)"
            else ->
                "সব ছবি সিঙ্ক অবস্থায় আছে (${bn(nextIndex.assetsByHash.size.toString())}টি)"
        }

        PhotoSyncOutcome(
            uploadedCount = newlyUploadedAssets.size,
            linkedCount = linkedCount,
            totalTrackedStudents = nextIndex.students.size,
            totalUniqueAssets = nextIndex.assetsByHash.size,
            summaryBn = summary
        )
    }

    private fun stClsOf(students: List<Student>, sid: String): Int =
        students.firstOrNull { it.id == sid }?.cls ?: -1

    /**
     * নতুন ডিভাইসে বা রিস্টোর করার সময় সক্রিয় শিক্ষার্থীদের ছবিগুলো `photo_index.json` দেখে
     * (যে বছর/শ্রেণির ফোল্ডারেই মূল ফাইলটি থাকুক না কেন) ডাউনলোড করে লোকাল স্টোরেজে বসায়।
     */
    suspend fun importActiveStudentPhotosFromDrive(
        ctx: Context,
        userId: String,
        accessToken: String,
        students: List<Student>,
        settings: Settings,
        forceOverwrite: Boolean = false
    ): Result<PhotoImportOutcome> = runCatching {
        val photosRootId = GoogleDriveBackupClient.findStudentPhotosFolder(accessToken).getOrNull()
            ?: return@runCatching PhotoImportOutcome(0, 0, 0)
        val rawIndex = GoogleDriveBackupClient.downloadFileByNameInFolder(
            accessToken,
            photosRootId,
            PHOTO_INDEX_FILE
        ).getOrNull() ?: return@runCatching PhotoImportOutcome(0, 0, 0)
        val index = decodeIndex(rawIndex) ?: return@runCatching PhotoImportOutcome(0, 0, 0)

        val yearKey = normalizeYearKey(settings.year)
        val localState = loadSyncedSignatures(ctx, userId).toMutableMap()
        val batchCacheByHash = mutableMapOf<String, ByteArray>()
        var downloaded = 0
        var matched = 0

        students.forEach { st ->
            val entry = index.students[st.id] ?: return@forEach
            val targetHash = entry.currentSha256.trim()
            if (targetHash.isBlank()) return@forEach
            val asset = index.assetsByHash[targetHash] ?: return@forEach

            val currentLocalHash = StudentPhotoStore.computeLocalPhotoHash(ctx, st.id)
            if (!forceOverwrite && currentLocalHash == targetHash) {
                matched++
                localState[st.id] = buildStudentSyncSignature(targetHash, yearKey, st.cls, st.roll, st.name)
                return@forEach
            }

            val bytes = batchCacheByHash[targetHash]
                ?: StudentPhotoStore.readArchiveCachedBytes(ctx, targetHash)
                ?: GoogleDriveBackupClient.downloadBinaryFile(accessToken, asset.driveFileId).getOrNull()?.also { dl ->
                    batchCacheByHash[targetHash] = dl
                    StudentPhotoStore.writeArchiveCachedBytes(ctx, targetHash, dl)
                }
                ?: return@forEach

            if (StudentPhotoStore.writePhotoBytes(ctx, st.id, bytes)) {
                downloaded++
                localState[st.id] = buildStudentSyncSignature(targetHash, yearKey, st.cls, st.roll, st.name)
            }
        }

        saveSyncedSignatures(ctx, userId, localState)
        PhotoImportOutcome(
            downloadedCount = downloaded,
            skippedAlreadyMatched = matched,
            totalIndexEntries = index.students.size
        )
    }

    suspend fun fetchDrivePhotoArchiveIndex(accessToken: String): Result<PhotoDriveIndex?> = runCatching {
        val photosRootId = GoogleDriveBackupClient.findStudentPhotosFolder(accessToken).getOrNull()
            ?: return@runCatching null
        val raw = GoogleDriveBackupClient.downloadFileByNameInFolder(
            accessToken,
            photosRootId,
            PHOTO_INDEX_FILE
        ).getOrNull() ?: return@runCatching null
        decodeIndex(raw)
    }

    suspend fun loadArchiveThumbnailBytes(
        ctx: Context,
        accessToken: String,
        item: PhotoArchiveItem
    ): Result<ByteArray> = runCatching {
        val localHash = StudentPhotoStore.computeLocalPhotoHash(ctx, item.studentId)
        if (localHash == item.sha256) {
            StudentPhotoStore.readPhotoBytes(ctx, item.studentId)?.let { return@runCatching it }
        }
        StudentPhotoStore.readArchiveCachedBytes(ctx, item.sha256)?.let { return@runCatching it }
        val bytes = GoogleDriveBackupClient.downloadBinaryFile(accessToken, item.asset.driveFileId).getOrThrow()
        StudentPhotoStore.writeArchiveCachedBytes(ctx, item.sha256, bytes)
        bytes
    }

    /**
     * Pure testable helper: removes the targeted appearance from `index` and returns the updated
     * index along with whether the underlying SHA-256 asset is now completely unreferenced.
     */
    internal fun removeAppearanceFromIndex(
        index: PhotoDriveIndex,
        studentId: String,
        yearKey: String,
        cls: Int,
        sha256: String,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<PhotoDriveIndex, Boolean> {
        val nextStudents = linkedMapOf<String, StudentPhotoIndexEntry>()
        nextStudents.putAll(index.students)
        val entry = nextStudents[studentId]
        if (entry != null) {
            val remaining = entry.appearances.filterNot {
                it.yearKey == yearKey && it.cls == cls && it.sha256 == sha256
            }
            if (remaining.isEmpty()) {
                nextStudents.remove(studentId)
            } else {
                val clearingCurrent = entry.currentSha256 == sha256
                nextStudents[studentId] = entry.copy(
                    currentSha256 = if (clearingCurrent) "" else entry.currentSha256,
                    archived = if (clearingCurrent) true else entry.archived,
                    appearances = remaining,
                    updatedAtMs = nowMs
                )
            }
        }

        val stillReferenced = nextStudents.values.any { st ->
            st.currentSha256 == sha256 || st.appearances.any { it.sha256 == sha256 }
        }
        val nextAssets = linkedMapOf<String, DrivePhotoAsset>()
        nextAssets.putAll(index.assetsByHash)
        if (!stillReferenced) {
            nextAssets.remove(sha256)
        }

        return index.copy(
            updatedAtMs = nowMs,
            assetsByHash = nextAssets,
            students = nextStudents
        ) to !stillReferenced
    }

    suspend fun deletePhotoFromDrive(
        ctx: Context,
        userId: String,
        accessToken: String,
        item: PhotoArchiveItem
    ): Result<PhotoDriveIndex?> = runCatching {
        val photosRootId = GoogleDriveBackupClient.findStudentPhotosFolder(accessToken).getOrNull()
            ?: return@runCatching null
        val rawIndex = GoogleDriveBackupClient.downloadFileByNameInFolder(
            accessToken,
            photosRootId,
            PHOTO_INDEX_FILE
        ).getOrNull() ?: return@runCatching null
        val remoteIndex = decodeIndex(rawIndex) ?: return@runCatching null

        val (nextIndex, shouldDeleteBinary) = removeAppearanceFromIndex(
            index = remoteIndex,
            studentId = item.studentId,
            yearKey = item.yearKey,
            cls = item.cls,
            sha256 = item.sha256
        )

        if (shouldDeleteBinary) {
            val fileId = remoteIndex.assetsByHash[item.sha256]?.driveFileId ?: item.asset.driveFileId
            if (fileId.isNotBlank()) {
                GoogleDriveBackupClient.deleteDriveFile(accessToken, fileId).getOrThrow()
            }
            val cleanSha = item.sha256.trim().lowercase().replace(Regex("[^a-f0-9]"), "")
            if (cleanSha.isNotBlank()) {
                runCatching {
                    java.io.File(StudentPhotoStore.archiveCacheDir(ctx), "$cleanSha.jpg").delete()
                }
            }
        }

        val encodedNext = encodeIndex(nextIndex)
        val encodedHash = StudentPhotoStore.computeSha256(encodedNext.toByteArray(Charsets.UTF_8))
        GoogleDriveBackupClient.uploadJsonToFolder(
            accessToken = accessToken,
            folderId = photosRootId,
            fileName = PHOTO_INDEX_FILE,
            jsonContent = encodedNext
        ).getOrThrow()
        saveLastIndexHash(ctx, userId, encodedHash)

        // Update local synced signature map so deleted photo won't claim synced
        val localState = loadSyncedSignatures(ctx, userId).toMutableMap()
        if (localState[item.studentId]?.startsWith("${item.sha256}|") == true) {
            localState.remove(item.studentId)
            saveSyncedSignatures(ctx, userId, localState)
        }
        nextIndex
    }

    private fun loadSyncedSignatures(ctx: Context, userId: String): Map<String, String> {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_PHOTO_SYNC_PREFIX + userId, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SYNCED_SIGNATURES, null) ?: return emptyMap()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val out = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = obj.optString(k)
        }
        return out
    }

    private fun saveSyncedSignatures(ctx: Context, userId: String, map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        ctx.applicationContext.getSharedPreferences(PREFS_PHOTO_SYNC_PREFIX + userId, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SYNCED_SIGNATURES, obj.toString())
            .apply()
    }

    private fun loadLastIndexHash(ctx: Context, userId: String): String {
        return ctx.applicationContext.getSharedPreferences(PREFS_PHOTO_SYNC_PREFIX + userId, Context.MODE_PRIVATE)
            .getString(KEY_LAST_INDEX_HASH, "")
            .orEmpty()
    }

    private fun saveLastIndexHash(ctx: Context, userId: String, hash: String) {
        ctx.applicationContext.getSharedPreferences(PREFS_PHOTO_SYNC_PREFIX + userId, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_INDEX_HASH, hash)
            .apply()
    }

    fun markPendingCleared(ctx: Context, userId: String, studentId: String) {
        if (studentId.isBlank()) return
        val next = loadPendingClearedIds(ctx, userId).toMutableSet()
        next += studentId
        savePendingClearedIds(ctx, userId, next)
    }

    private fun loadPendingClearedIds(ctx: Context, userId: String): Set<String> {
        return ctx.applicationContext.getSharedPreferences(PREFS_PHOTO_SYNC_PREFIX + userId, Context.MODE_PRIVATE)
            .getStringSet(KEY_PENDING_CLEARED_IDS, emptySet())
            ?.filter { it.isNotBlank() }
            ?.toSet()
            .orEmpty()
    }

    private fun savePendingClearedIds(ctx: Context, userId: String, ids: Set<String>) {
        ctx.applicationContext.getSharedPreferences(PREFS_PHOTO_SYNC_PREFIX + userId, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_PENDING_CLEARED_IDS, ids)
            .apply()
    }
}

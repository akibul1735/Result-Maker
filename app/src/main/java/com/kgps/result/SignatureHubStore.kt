package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class SignatureHubPrefs(
    val headTeacherName: String = "",
    val headTeacherTitle: String = "প্রধান শিক্ষক",
    val classTeacherTitle: String = "শ্রেণি শিক্ষক",
    val updatedAtMs: Long = 0L
)

data class TeacherProfile(
    val id: String,
    val name: String = "",
    val mobile: String = "",
    val designation: String = "সহকারী শিক্ষক",
    val assignedClassIds: List<Int> = emptyList(),
    val updatedAtMs: Long = 0L
)

/**
 * কেন্দ্রীয় স্বাক্ষর ও কাস্টম জলছাপ স্টোর:
 * - প্রধান শিক্ষকের স্বাক্ষরের ছবি `AdmitCardLocalStore` (admit_head_signature.png)-এর সাথেই একীভূত,
 *   যাতে প্রবেশপত্র, প্রশংসাপত্র, একক প্রান্তিক এবং বুকলেট রিপোর্ট কার্ডে একই স্বাক্ষর কাজ করে।
 * - প্রতিটি শ্রেণির (১..২০) শ্রেণি শিক্ষকের স্বাক্ষর আলাদা PNG হিসেবে সংরক্ষিত হয়।
 * - একক প্রান্তিক রিপোর্ট কার্ডের কাস্টম জলছাপ লোগোও এখানে সংরক্ষিত ও ব্যাকআপযোগ্য।
 */
object SignatureHubStore {
    private const val PREFS_NAME = "kgps_signature_hub_prefs"
    private const val KEY_HEAD_TEACHER_NAME = "head_teacher_name"
    private const val KEY_HEAD_TEACHER_TITLE = "head_teacher_title"
    private const val KEY_CLASS_TEACHER_TITLE = "class_teacher_title"
    private const val KEY_UPDATED_AT_MS = "hub_updated_at_ms"
    private const val KEY_TEACHER_PROFILES_JSON = "teacher_profiles_json"
    private const val KEY_TEACHER_PROFILES_MIGRATED = "teacher_profiles_migrated"

    private const val CLASS_SIG_PREFIX = "class_teacher_sig_"
    private const val CLASS_SIG_SUFFIX = ".png"
    private const val TEACHER_SIG_PREFIX = "teacher_profile_sig_"
    private const val TEACHER_SIG_SUFFIX = ".png"
    private const val SINGLE_TERM_WATERMARK_FILE = "single_term_custom_watermark.png"
    private const val MAX_ASSET_BYTES = 768_000L

    fun loadHubPrefs(ctx: Context): SignatureHubPrefs {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return SignatureHubPrefs(
            headTeacherName = prefs.getString(KEY_HEAD_TEACHER_NAME, "").orEmpty(),
            headTeacherTitle = prefs.getString(KEY_HEAD_TEACHER_TITLE, "প্রধান শিক্ষক")
                ?.takeIf { it.isNotBlank() } ?: "প্রধান শিক্ষক",
            classTeacherTitle = prefs.getString(KEY_CLASS_TEACHER_TITLE, "শ্রেণি শিক্ষক")
                ?.takeIf { it.isNotBlank() } ?: "শ্রেণি শিক্ষক",
            updatedAtMs = prefs.getLong(KEY_UPDATED_AT_MS, 0L)
        )
    }

    fun saveHubPrefs(
        ctx: Context,
        prefs: SignatureHubPrefs,
        updatedAtMs: Long = System.currentTimeMillis()
    ) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HEAD_TEACHER_NAME, prefs.headTeacherName.trim())
            .putString(
                KEY_HEAD_TEACHER_TITLE,
                prefs.headTeacherTitle.trim().ifBlank { "প্রধান শিক্ষক" }
            )
            .putString(
                KEY_CLASS_TEACHER_TITLE,
                prefs.classTeacherTitle.trim().ifBlank { "শ্রেণি শিক্ষক" }
            )
            .putLong(KEY_UPDATED_AT_MS, updatedAtMs)
            .apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
    }

    fun updateMeta(
        ctx: Context,
        headTeacherName: String,
        headTeacherTitle: String,
        classTeacherTitle: String
    ): SignatureHubPrefs {
        val next = SignatureHubPrefs(
            headTeacherName = headTeacherName.trim(),
            headTeacherTitle = headTeacherTitle.trim().ifBlank { "প্রধান শিক্ষক" },
            classTeacherTitle = classTeacherTitle.trim().ifBlank { "শ্রেণি শিক্ষক" },
            updatedAtMs = System.currentTimeMillis()
        )
        saveHubPrefs(ctx, next, next.updatedAtMs)
        return loadHubPrefs(ctx)
    }

    // ---------- Headmaster Signature (shared with AdmitCardLocalStore) ----------

    fun hasHeadmasterSignature(ctx: Context): Boolean =
        AdmitCardLocalStore.hasSignatureFile(ctx)

    fun loadHeadmasterSignatureBitmap(ctx: Context): Bitmap? =
        AdmitCardLocalStore.loadSignatureBitmap(ctx)

    fun saveHeadmasterSignatureFromUri(ctx: Context, uri: Uri): Bitmap? {
        val bmp = AdmitCardLocalStore.saveSignatureFromUri(ctx, uri)
        if (bmp != null) touchUpdatedAt(ctx)
        return bmp
    }

    fun saveHeadmasterSignatureBitmap(ctx: Context, rawBmp: Bitmap): Bitmap? {
        val bmp = AdmitCardLocalStore.saveSignatureBitmap(ctx, rawBmp)
        if (bmp != null) touchUpdatedAt(ctx)
        return bmp
    }

    fun clearHeadmasterSignature(ctx: Context) {
        AdmitCardLocalStore.clearSignature(ctx)
        touchUpdatedAt(ctx)
    }

    // ---------- Class Teacher Signatures (per class ID 1..20) ----------

    fun classTeacherSignatureFile(ctx: Context, cls: Int): File =
        File(ctx.filesDir, "$CLASS_SIG_PREFIX${cls.coerceIn(0, 20)}$CLASS_SIG_SUFFIX")

    fun hasClassTeacherSignature(ctx: Context, cls: Int): Boolean {
        val assigned = resolvedTeacherForClass(ctx, cls)
        if (assigned != null) {
            return hasTeacherProfileSignature(ctx, assigned.id)
        }
        val f = classTeacherSignatureFile(ctx, cls)
        return f.exists() && f.length() in 1L..MAX_ASSET_BYTES
    }

    fun loadClassTeacherSignatureBitmap(ctx: Context, cls: Int): Bitmap? {
        val assigned = resolvedTeacherForClass(ctx, cls)
        if (assigned != null) {
            return loadTeacherProfileSignatureBitmap(ctx, assigned.id)
        }
        val f = classTeacherSignatureFile(ctx, cls)
        if (!f.exists() || f.length() <= 0L) return null
        return try {
            BitmapFactory.decodeFile(f.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    fun saveClassTeacherSignatureFromUri(ctx: Context, cls: Int, uri: Uri): Bitmap? {
        return try {
            val cleaned = AdmitCardLocalStore.decodeAndCleanSignatureFromUri(ctx, uri) ?: return null
            persistClassTeacherSignatureBitmap(ctx, cls, cleaned)
        } catch (_: Exception) {
            null
        }
    }

    fun saveClassTeacherSignatureBitmap(ctx: Context, cls: Int, rawBmp: Bitmap): Bitmap? {
        return try {
            val cleaned = AdmitCardLocalStore.cleanSignatureBitmap(rawBmp) ?: return null
            persistClassTeacherSignatureBitmap(ctx, cls, cleaned)
        } catch (_: Exception) {
            null
        }
    }

    private fun persistClassTeacherSignatureBitmap(ctx: Context, cls: Int, cleaned: Bitmap): Bitmap {
        FileOutputStream(classTeacherSignatureFile(ctx, cls)).use { out ->
            cleaned.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        touchUpdatedAt(ctx)
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
        return cleaned
    }

    fun clearClassTeacherSignature(ctx: Context, cls: Int) {
        val deleted = runCatching {
            val f = classTeacherSignatureFile(ctx, cls)
            if (f.exists()) f.delete() else false
        }.getOrDefault(false)
        if (deleted) {
            touchUpdatedAt(ctx)
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
        }
    }

    private fun legacyConfiguredClassSignatureIds(ctx: Context): Set<Int> {
        val dir = ctx.filesDir ?: return emptySet()
        val files = dir.listFiles() ?: return emptySet()
        return files.mapNotNull { file ->
            val name = file.name
            if (name.startsWith(CLASS_SIG_PREFIX) &&
                name.endsWith(CLASS_SIG_SUFFIX) &&
                file.length() in 1L..MAX_ASSET_BYTES
            ) {
                name.removePrefix(CLASS_SIG_PREFIX).removeSuffix(CLASS_SIG_SUFFIX).toIntOrNull()
            } else {
                null
            }
        }.toSet()
    }

    fun configuredClassSignatureIds(ctx: Context): Set<Int> {
        val profiles = loadTeacherProfiles(ctx)
        val assignedClasses = mutableSetOf<Int>()
        val result = mutableSetOf<Int>()
        profiles.forEach { profile ->
            assignedClasses.addAll(profile.assignedClassIds)
            if (hasTeacherProfileSignature(ctx, profile.id)) {
                result.addAll(profile.assignedClassIds)
            }
        }
        legacyConfiguredClassSignatureIds(ctx).forEach { cls ->
            if (cls !in assignedClasses) {
                result.add(cls)
            }
        }
        return result
    }

    // ---------- Teacher Directory Profiles & Multi-Class Assignments ----------

    fun newTeacherProfileId(): String =
        "t_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private fun sanitizeTeacherId(id: String): String =
        id.replace(Regex("[^A-Za-z0-9_-]"), "").take(48).ifBlank { "teacher" }

    fun teacherProfileSignatureFile(ctx: Context, teacherId: String): File =
        File(ctx.filesDir, "$TEACHER_SIG_PREFIX${sanitizeTeacherId(teacherId)}$TEACHER_SIG_SUFFIX")

    fun hasTeacherProfileSignature(ctx: Context, teacherId: String): Boolean {
        val f = teacherProfileSignatureFile(ctx, teacherId)
        return f.exists() && f.length() in 1L..MAX_ASSET_BYTES
    }

    fun loadTeacherProfileSignatureBitmap(ctx: Context, teacherId: String): Bitmap? {
        val f = teacherProfileSignatureFile(ctx, teacherId)
        if (!f.exists() || f.length() <= 0L) return null
        return try {
            BitmapFactory.decodeFile(f.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    fun saveTeacherProfileSignatureBitmap(ctx: Context, teacherId: String, rawBmp: Bitmap): Bitmap? {
        return try {
            val cleaned = AdmitCardLocalStore.cleanSignatureBitmap(rawBmp) ?: return null
            FileOutputStream(teacherProfileSignatureFile(ctx, teacherId)).use { out ->
                cleaned.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            touchUpdatedAt(ctx)
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
            cleaned
        } catch (_: Exception) {
            null
        }
    }

    fun clearTeacherProfileSignature(ctx: Context, teacherId: String) {
        val deleted = runCatching {
            val f = teacherProfileSignatureFile(ctx, teacherId)
            if (f.exists()) f.delete() else false
        }.getOrDefault(false)
        if (deleted) {
            touchUpdatedAt(ctx)
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
        }
    }

    private fun parseTeacherProfilesJson(raw: String?): List<TeacherProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val seenIds = mutableSetOf<String>()
            val claimedClasses = mutableSetOf<Int>()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = sanitizeTeacherId(o.optString("id", ""))
                    if (id.isBlank() || !seenIds.add(id)) continue
                    val clsArr = o.optJSONArray("assignedClassIds")
                    val classes = mutableListOf<Int>()
                    if (clsArr != null) {
                        for (j in 0 until clsArr.length()) {
                            val cid = clsArr.optInt(j, -1)
                            if (cid in 0..20 && claimedClasses.add(cid)) {
                                classes.add(cid)
                            }
                        }
                    }
                    add(
                        TeacherProfile(
                            id = id,
                            name = o.optString("name", "").trim(),
                            mobile = o.optString("mobile", "").trim(),
                            designation = o.optString("designation", "সহকারী শিক্ষক")
                                .trim()
                                .ifBlank { "সহকারী শিক্ষক" },
                            assignedClassIds = classes.sorted(),
                            updatedAtMs = o.optLong("updatedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeTeacherProfilesJson(profiles: List<TeacherProfile>): JSONArray {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", sanitizeTeacherId(p.id))
                    put("name", p.name.trim())
                    put("mobile", p.mobile.trim())
                    put("designation", p.designation.trim().ifBlank { "সহকারী শিক্ষক" })
                    put("assignedClassIds", JSONArray(p.assignedClassIds.filter { it in 0..20 }.distinct().sorted()))
                    put("updatedAtMs", p.updatedAtMs)
                }
            )
        }
        return arr
    }

    fun loadTeacherProfiles(ctx: Context): List<TeacherProfile> {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return parseTeacherProfilesJson(prefs.getString(KEY_TEACHER_PROFILES_JSON, null))
    }

    fun saveTeacherProfiles(
        ctx: Context,
        profiles: List<TeacherProfile>,
        updatedAtMs: Long = System.currentTimeMillis()
    ): List<TeacherProfile> {
        val cleaned = parseTeacherProfilesJson(serializeTeacherProfilesJson(profiles).toString())
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TEACHER_PROFILES_JSON, serializeTeacherProfilesJson(cleaned).toString())
            .putBoolean(KEY_TEACHER_PROFILES_MIGRATED, true)
            .putLong(KEY_UPDATED_AT_MS, updatedAtMs)
            .apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
        return cleaned
    }

    private fun deleteLegacyClassSigQuietly(ctx: Context, cls: Int) {
        runCatching {
            val f = classTeacherSignatureFile(ctx, cls)
            if (f.exists()) f.delete()
        }
    }

    fun upsertTeacherProfile(ctx: Context, profile: TeacherProfile): List<TeacherProfile> {
        val now = System.currentTimeMillis()
        val cleanId = sanitizeTeacherId(profile.id)
        val desiredClasses = profile.assignedClassIds.filter { it in 0..20 }.distinct().sorted()
        val desiredSet = desiredClasses.toSet()
        val existing = loadTeacherProfiles(ctx)
        val previousClasses = existing.find { it.id == cleanId }?.assignedClassIds.orEmpty().toSet()
        val normalized = TeacherProfile(
            id = cleanId,
            name = profile.name.trim(),
            mobile = profile.mobile.trim(),
            designation = profile.designation.trim().ifBlank { "সহকারী শিক্ষক" },
            assignedClassIds = desiredClasses,
            updatedAtMs = now
        )
        var found = false
        val next = existing.map { current ->
            if (current.id == cleanId) {
                found = true
                normalized
            } else {
                val remaining = current.assignedClassIds.filter { it !in desiredSet }
                if (remaining.size == current.assignedClassIds.size) current else current.copy(assignedClassIds = remaining, updatedAtMs = now)
            }
        } + if (found) emptyList() else listOf(normalized)
        (previousClasses + desiredSet).forEach { deleteLegacyClassSigQuietly(ctx, it) }
        return saveTeacherProfiles(ctx, next, now)
    }

    fun assignClassesToTeacher(ctx: Context, teacherId: String, classIds: Set<Int>): List<TeacherProfile> {
        val existing = loadTeacherProfiles(ctx)
        val target = existing.find { it.id == sanitizeTeacherId(teacherId) } ?: return existing
        return upsertTeacherProfile(ctx, target.copy(assignedClassIds = classIds.filter { it in 0..20 }.sorted()))
    }

    fun assignTeacherToClass(ctx: Context, cls: Int, teacherId: String?): List<TeacherProfile> {
        if (cls !in 0..20) return loadTeacherProfiles(ctx)
        val now = System.currentTimeMillis()
        val targetId = teacherId?.let { sanitizeTeacherId(it) }
        val existing = loadTeacherProfiles(ctx)
        val next = existing.map { current ->
            val withoutCls = current.assignedClassIds.filter { it != cls }
            val updated = if (targetId != null && current.id == targetId) {
                (withoutCls + cls).distinct().sorted()
            } else {
                withoutCls
            }
            if (updated == current.assignedClassIds) current else current.copy(assignedClassIds = updated, updatedAtMs = now)
        }
        deleteLegacyClassSigQuietly(ctx, cls)
        return saveTeacherProfiles(ctx, next, now)
    }

    fun clearAllClassAssignments(ctx: Context): List<TeacherProfile> {
        val now = System.currentTimeMillis()
        val existing = loadTeacherProfiles(ctx)
        existing.forEach { p -> p.assignedClassIds.forEach { deleteLegacyClassSigQuietly(ctx, it) } }
        val next = existing.map { it.copy(assignedClassIds = emptyList(), updatedAtMs = now) }
        return saveTeacherProfiles(ctx, next, now)
    }

    fun deleteTeacherProfile(ctx: Context, teacherId: String): List<TeacherProfile> {
        val now = System.currentTimeMillis()
        val cleanId = sanitizeTeacherId(teacherId)
        val existing = loadTeacherProfiles(ctx)
        existing.find { it.id == cleanId }?.assignedClassIds?.forEach { deleteLegacyClassSigQuietly(ctx, it) }
        runCatching {
            val f = teacherProfileSignatureFile(ctx, cleanId)
            if (f.exists()) f.delete()
        }
        val next = existing.filterNot { it.id == cleanId }
        return saveTeacherProfiles(ctx, next, now)
    }

    fun resolvedTeacherForClass(ctx: Context, cls: Int): TeacherProfile? =
        loadTeacherProfiles(ctx).firstOrNull { cls in it.assignedClassIds }

    fun resolveClassTeacherTitle(ctx: Context, cls: Int): String {
        val assignedTitle = resolvedTeacherForClass(ctx, cls)?.designation?.trim()
        if (!assignedTitle.isNullOrBlank()) return assignedTitle
        return loadHubPrefs(ctx).classTeacherTitle
    }

    fun migrateLegacyClassTeachersIfNeeded(ctx: Context, settings: Settings): List<TeacherProfile> {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = loadTeacherProfiles(ctx)
        if (current.isNotEmpty() || prefs.getBoolean(KEY_TEACHER_PROFILES_MIGRATED, false)) {
            return current
        }
        val legacySigIds = legacyConfiguredClassSignatureIds(ctx)
        val candidateClassIds = (
            activeSchoolClasses(settings).map { it.id } +
                settings.teachers.keys +
                settings.teacherMobiles.keys +
                legacySigIds
            ).filter { it in 0..20 }.distinct().sorted()

        data class SeedGroup(
            val id: String,
            val name: String,
            val mobile: String,
            val classIds: MutableList<Int>,
            var sourceSigCls: Int?
        )

        val defaultTitle = loadHubPrefs(ctx).classTeacherTitle
            .trim()
            .takeIf { it.isNotBlank() && it != "শ্রেণি শিক্ষক" }
            ?: "সহকারী শিক্ষক"

        val groups = linkedMapOf<String, SeedGroup>()
        candidateClassIds.forEach { cls ->
            val name = settings.teachers[cls]?.trim().orEmpty()
            val mobile = settings.teacherMobiles[cls]?.trim().orEmpty()
            val hasSig = cls in legacySigIds
            if (name.isBlank() && mobile.isBlank() && !hasSig) return@forEach
            val key = if (name.isNotBlank()) {
                "name:${name.lowercase()}|mob:$mobile"
            } else {
                "cls:$cls"
            }
            val displayName = name.ifBlank { "${classNameBn(cls, settings)} শ্রেণির শিক্ষক" }
            val existingGroup = groups[key]
            if (existingGroup != null) {
                existingGroup.classIds.add(cls)
                if (existingGroup.sourceSigCls == null && hasSig) {
                    existingGroup.sourceSigCls = cls
                }
            } else {
                groups[key] = SeedGroup(
                    id = newTeacherProfileId(),
                    name = displayName,
                    mobile = mobile,
                    classIds = mutableListOf(cls),
                    sourceSigCls = if (hasSig) cls else null
                )
            }
        }

        if (groups.isEmpty()) {
            prefs.edit().putBoolean(KEY_TEACHER_PROFILES_MIGRATED, true).apply()
            return emptyList()
        }

        val now = System.currentTimeMillis()
        val migrated = groups.values.map { g ->
            g.sourceSigCls?.let { srcCls ->
                runCatching {
                    val srcFile = classTeacherSignatureFile(ctx, srcCls)
                    if (srcFile.exists() && srcFile.length() in 1L..MAX_ASSET_BYTES) {
                        teacherProfileSignatureFile(ctx, g.id).writeBytes(srcFile.readBytes())
                    }
                }
            }
            TeacherProfile(
                id = g.id,
                name = g.name,
                mobile = g.mobile,
                designation = defaultTitle,
                assignedClassIds = g.classIds.distinct().sorted(),
                updatedAtMs = now
            )
        }
        return LocalDataChangeBus.runWithoutEmitting {
            saveTeacherProfiles(ctx, migrated, now)
        }
    }

    fun syncAssignmentsToSettings(
        settings: Settings,
        profiles: List<TeacherProfile>,
        managedClassIds: Set<Int>
    ): Settings {
        val nextTeachers = settings.teachers.toMutableMap()
        val nextMobiles = settings.teacherMobiles.toMutableMap()
        val allIds = managedClassIds + profiles.flatMap { it.assignedClassIds }
        allIds.forEach { cls ->
            val assigned = profiles.firstOrNull { cls in it.assignedClassIds }
            if (assigned != null) {
                val trimmedName = assigned.name.trim()
                val trimmedMobile = assigned.mobile.trim()
                if (trimmedName.isNotBlank()) nextTeachers[cls] = trimmedName else nextTeachers.remove(cls)
                if (trimmedMobile.isNotBlank()) nextMobiles[cls] = trimmedMobile else nextMobiles.remove(cls)
            } else {
                nextTeachers.remove(cls)
                nextMobiles.remove(cls)
            }
        }
        return settings.copy(teachers = nextTeachers, teacherMobiles = nextMobiles)
    }

    // ---------- Single-Term Custom Watermark Image ----------

    fun singleTermWatermarkFile(ctx: Context): File =
        File(ctx.filesDir, SINGLE_TERM_WATERMARK_FILE)

    fun hasSingleTermWatermark(ctx: Context): Boolean {
        val f = singleTermWatermarkFile(ctx)
        return f.exists() && f.length() in 1L..MAX_ASSET_BYTES
    }

    fun loadSingleTermWatermarkBitmap(ctx: Context): Bitmap? {
        val f = singleTermWatermarkFile(ctx)
        if (!f.exists() || f.length() <= 0L) return null
        return try {
            BitmapFactory.decodeFile(f.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    fun saveSingleTermWatermarkFromUri(ctx: Context, uri: Uri): Bitmap? {
        return try {
            val cleaned = AdmitCardLocalStore.decodeAndCleanSignatureFromUri(
                ctx = ctx,
                uri = uri,
                maxW = 640,
                maxH = 640
            ) ?: return null
            persistSingleTermWatermarkBitmap(ctx, cleaned)
        } catch (_: Exception) {
            null
        }
    }

    fun saveSingleTermWatermarkBitmap(ctx: Context, rawBmp: Bitmap): Bitmap? {
        return try {
            val cleaned = AdmitCardLocalStore.cleanSignatureBitmap(
                rawBmp = rawBmp,
                maxW = 640,
                maxH = 640
            ) ?: return null
            persistSingleTermWatermarkBitmap(ctx, cleaned)
        } catch (_: Exception) {
            null
        }
    }

    private fun persistSingleTermWatermarkBitmap(ctx: Context, cleaned: Bitmap): Bitmap {
        FileOutputStream(singleTermWatermarkFile(ctx)).use { out ->
            cleaned.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        touchUpdatedAt(ctx)
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
        return cleaned
    }

    fun clearSingleTermWatermark(ctx: Context) {
        val deleted = runCatching {
            val f = singleTermWatermarkFile(ctx)
            if (f.exists()) f.delete() else false
        }.getOrDefault(false)
        if (deleted) {
            touchUpdatedAt(ctx)
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
        }
    }

    private fun touchUpdatedAt(ctx: Context, atMs: Long = System.currentTimeMillis()) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_UPDATED_AT_MS, atMs)
            .apply()
    }

    // ---------- Backup & Modular Sync Serialization ----------

    fun exportHubJson(ctx: Context, includeBinaryAssets: Boolean = true): JSONObject {
        val hubPrefs = loadHubPrefs(ctx)
        val profiles = loadTeacherProfiles(ctx)
        return JSONObject().apply {
            put("headTeacherName", hubPrefs.headTeacherName)
            put("headTeacherTitle", hubPrefs.headTeacherTitle)
            put("classTeacherTitle", hubPrefs.classTeacherTitle)
            put("updatedAtMs", hubPrefs.updatedAtMs)
            if (profiles.isNotEmpty()) {
                put("teacherProfiles", serializeTeacherProfilesJson(profiles))
            }
            if (includeBinaryAssets) {
                val hmFile = AdmitCardLocalStore.signatureFile(ctx)
                if (hmFile.exists() && hmFile.length() in 1L..MAX_ASSET_BYTES) {
                    runCatching {
                        put("headmasterSignaturePngBase64", FirestoreNativeCodec.encodeBase64(hmFile.readBytes()))
                    }
                }
                val classSigs = JSONObject()
                legacyConfiguredClassSignatureIds(ctx).sorted().forEach { cls ->
                    val f = classTeacherSignatureFile(ctx, cls)
                    if (f.exists() && f.length() in 1L..MAX_ASSET_BYTES) {
                        runCatching {
                            classSigs.put(cls.toString(), FirestoreNativeCodec.encodeBase64(f.readBytes()))
                        }
                    }
                }
                if (classSigs.length() > 0) {
                    put("classTeacherSignatures", classSigs)
                }
                val teacherSigs = JSONObject()
                profiles.forEach { p ->
                    val f = teacherProfileSignatureFile(ctx, p.id)
                    if (f.exists() && f.length() in 1L..MAX_ASSET_BYTES) {
                        runCatching {
                            teacherSigs.put(p.id, FirestoreNativeCodec.encodeBase64(f.readBytes()))
                        }
                    }
                }
                if (teacherSigs.length() > 0) {
                    put("teacherProfileSignatures", teacherSigs)
                }
                val wmFile = singleTermWatermarkFile(ctx)
                if (wmFile.exists() && wmFile.length() in 1L..MAX_ASSET_BYTES) {
                    runCatching {
                        put("singleTermWatermarkPngBase64", FirestoreNativeCodec.encodeBase64(wmFile.readBytes()))
                    }
                }
            }
        }
    }

    fun importHubJson(
        ctx: Context,
        obj: JSONObject?,
        onlyIfNewer: Boolean = false
    ) {
        if (obj == null) return
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val localUpdated = prefs.getLong(KEY_UPDATED_AT_MS, 0L)
        val remoteUpdated = obj.optLong("updatedAtMs", 0L)
        if (onlyIfNewer && localUpdated > 0L && remoteUpdated in 1L until localUpdated) return

        LocalDataChangeBus.runWithoutEmitting {
            val nextPrefs = SignatureHubPrefs(
                headTeacherName = obj.optString("headTeacherName", ""),
                headTeacherTitle = obj.optString("headTeacherTitle", "প্রধান শিক্ষক").ifBlank { "প্রধান শিক্ষক" },
                classTeacherTitle = obj.optString("classTeacherTitle", "শ্রেণি শিক্ষক").ifBlank { "শ্রেণি শিক্ষক" },
                updatedAtMs = if (remoteUpdated > 0L) remoteUpdated else System.currentTimeMillis()
            )
            saveHubPrefs(ctx, nextPrefs, nextPrefs.updatedAtMs)

            obj.optString("headmasterSignaturePngBase64").takeIf { it.isNotBlank() }?.let { b64 ->
                val decoded = FirestoreNativeCodec.decodeBase64(b64)
                if (decoded != null && decoded.isNotEmpty() && decoded.size <= MAX_ASSET_BYTES) {
                    runCatching { AdmitCardLocalStore.signatureFile(ctx).writeBytes(decoded) }
                }
            }

            obj.optJSONObject("classTeacherSignatures")?.let { classObj ->
                val keys = classObj.keys()
                while (keys.hasNext()) {
                    val clsKey = keys.next()
                    val clsId = clsKey.toIntOrNull()?.takeIf { it in 0..20 } ?: continue
                    val b64 = classObj.optString(clsKey)
                    if (b64.isBlank()) continue
                    val decoded = FirestoreNativeCodec.decodeBase64(b64) ?: continue
                    if (decoded.isNotEmpty() && decoded.size <= MAX_ASSET_BYTES) {
                        runCatching { classTeacherSignatureFile(ctx, clsId).writeBytes(decoded) }
                    }
                }
            }

            obj.optJSONArray("teacherProfiles")?.let { arr ->
                val parsed = parseTeacherProfilesJson(arr.toString())
                saveTeacherProfiles(ctx, parsed, nextPrefs.updatedAtMs)
            }

            obj.optJSONObject("teacherProfileSignatures")?.let { sigObj ->
                val keys = sigObj.keys()
                while (keys.hasNext()) {
                    val teacherId = keys.next()
                    val b64 = sigObj.optString(teacherId)
                    if (b64.isBlank()) continue
                    val decoded = FirestoreNativeCodec.decodeBase64(b64) ?: continue
                    if (decoded.isNotEmpty() && decoded.size <= MAX_ASSET_BYTES) {
                        runCatching { teacherProfileSignatureFile(ctx, teacherId).writeBytes(decoded) }
                    }
                }
            }

            obj.optString("singleTermWatermarkPngBase64").takeIf { it.isNotBlank() }?.let { b64 ->
                val decoded = FirestoreNativeCodec.decodeBase64(b64)
                if (decoded != null && decoded.isNotEmpty() && decoded.size <= MAX_ASSET_BYTES) {
                    runCatching { singleTermWatermarkFile(ctx).writeBytes(decoded) }
                }
            }
        }
    }

    /**
     * Modular Drive sync chunk payload (excluding headmaster PNG which stays in `asset_signature.json`).
     */
    fun exportModularAssetsJson(ctx: Context): JSONObject? {
        val hubPrefs = loadHubPrefs(ctx)
        val profiles = loadTeacherProfiles(ctx)
        val classIds = legacyConfiguredClassSignatureIds(ctx).sorted()
        val hasWm = hasSingleTermWatermark(ctx)
        val hasMeta = hubPrefs.headTeacherName.isNotBlank() ||
            hubPrefs.headTeacherTitle != "প্রধান শিক্ষক" ||
            hubPrefs.classTeacherTitle != "শ্রেণি শিক্ষক"
        if (!hasMeta && profiles.isEmpty() && classIds.isEmpty() && !hasWm) return null

        return JSONObject().apply {
            put("headTeacherName", hubPrefs.headTeacherName)
            put("headTeacherTitle", hubPrefs.headTeacherTitle)
            put("classTeacherTitle", hubPrefs.classTeacherTitle)
            put("updatedAtMs", hubPrefs.updatedAtMs)
            if (profiles.isNotEmpty()) {
                put("teacherProfiles", serializeTeacherProfilesJson(profiles))
            }
            val classSigs = JSONObject()
            classIds.forEach { cls ->
                val f = classTeacherSignatureFile(ctx, cls)
                if (f.exists() && f.length() in 1L..MAX_ASSET_BYTES) {
                    runCatching {
                        classSigs.put(cls.toString(), FirestoreNativeCodec.encodeBase64(f.readBytes()))
                    }
                }
            }
            if (classSigs.length() > 0) {
                put("classTeacherSignatures", classSigs)
            }
            val teacherSigs = JSONObject()
            profiles.forEach { p ->
                val f = teacherProfileSignatureFile(ctx, p.id)
                if (f.exists() && f.length() in 1L..MAX_ASSET_BYTES) {
                    runCatching {
                        teacherSigs.put(p.id, FirestoreNativeCodec.encodeBase64(f.readBytes()))
                    }
                }
            }
            if (teacherSigs.length() > 0) {
                put("teacherProfileSignatures", teacherSigs)
            }
            if (hasWm) {
                val wmFile = singleTermWatermarkFile(ctx)
                runCatching {
                    put("singleTermWatermarkPngBase64", FirestoreNativeCodec.encodeBase64(wmFile.readBytes()))
                }
            }
        }
    }
}

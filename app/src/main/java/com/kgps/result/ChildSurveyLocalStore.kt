package com.kgps.result

import android.content.Context
import org.json.JSONObject
import java.io.File

object ChildSurveyLocalStore {
    private const val DIR_NAME = "child_survey"
    private const val DB_FILE_NAME = "survey_db_v1.json"
    private const val PREFS_NAME = "child_survey_prefs_v1"
    private const val KEY_UPDATED_AT_MS = "updated_at_ms"

    private fun dbFile(ctx: Context): File {
        val dir = File(ctx.applicationContext.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
        return File(dir, DB_FILE_NAME)
    }

    fun load(ctx: Context, settings: Settings? = null): ChildSurveyDatabase {
        val appCtx = ctx.applicationContext
        val file = dbFile(appCtx)
        if (!file.exists()) {
            val defaultYear = settings?.let {
                StudentProfileHelper.resolveAcademicYearNumber(it)
            } ?: 2026
            return ChildSurveyDatabase(activeYear = defaultYear)
        }
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            ChildSurveyEngine.pruneEmptyHouseholds(ChildSurveyDatabase.fromJsonObject(JSONObject(raw)))
        }.getOrElse {
            val defaultYear = settings?.let {
                StudentProfileHelper.resolveAcademicYearNumber(it)
            } ?: 2026
            ChildSurveyDatabase(activeYear = defaultYear)
        }
    }

    fun save(ctx: Context, db: ChildSurveyDatabase, emitSignal: Boolean = true): ChildSurveyDatabase {
        val appCtx = ctx.applicationContext
        val nowMs = System.currentTimeMillis()
        val normalized = ChildSurveyEngine.pruneEmptyHouseholds(db).copy(updatedAtMs = nowMs)
        val encoded = normalized.toJsonObject().toString()
        val file = dbFile(appCtx)
        val tmp = File(file.parentFile, "$DB_FILE_NAME.tmp")
        tmp.writeText(encoded, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(encoded, Charsets.UTF_8)
            runCatching { tmp.delete() }
        }
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_UPDATED_AT_MS, nowMs)
            .apply()
        if (emitSignal) {
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.CHILD_SURVEY)
        }
        return normalized
    }

    fun exportBackupJson(ctx: Context): JSONObject {
        val db = load(ctx)
        return db.toJsonObject()
    }

    fun restoreFromBackupJson(
        ctx: Context,
        obj: JSONObject?,
        onlyIfNewer: Boolean = false
    ): ChildSurveyDatabase? {
        if (obj == null) return null
        val parsed = ChildSurveyDatabase.fromJsonObject(obj)
        if (parsed.children.isEmpty() &&
            parsed.households.isEmpty() &&
            parsed.snapshots.isEmpty() &&
            parsed.yearConfigs.isEmpty() &&
            parsed.formerStudents.isEmpty()
        ) {
            if (!onlyIfNewer && obj.optJSONArray("children") != null) {
                return LocalDataChangeBus.runWithoutEmitting {
                    save(ctx, parsed, emitSignal = false)
                }
            }
            return null
        }
        if (onlyIfNewer) {
            val current = load(ctx)
            if (current.updatedAtMs > 0L && parsed.updatedAtMs > 0L && parsed.updatedAtMs <= current.updatedAtMs) {
                return current
            }
        }
        return LocalDataChangeBus.runWithoutEmitting {
            save(ctx, parsed, emitSignal = false)
        }
    }

    fun clearAll(ctx: Context) {
        val appCtx = ctx.applicationContext
        val file = dbFile(appCtx)
        if (file.exists()) runCatching { file.delete() }
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.CHILD_SURVEY)
    }
}

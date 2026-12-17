package com.kgps.result

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONArray
import org.json.JSONObject

enum class LocalDataArea {
    MONTHLY_RETURN,
    ADMIT_CARD,
    SEAT_PLAN,
    TESTIMONIAL,
    BLANK_SHEET,
    REPORT_PREFS,
    APP_UI_PREFS,
    TOOL_USAGE,
    SIGNATURES,
    CUSTOM_FORMS,
    CHILD_SURVEY,
    ATTENDANCE,
    STUDENT_PHOTOS;

    val triggersAutoSync: Boolean
        get() = when (this) {
            MONTHLY_RETURN, SIGNATURES, TESTIMONIAL, ADMIT_CARD, CUSTOM_FORMS, CHILD_SURVEY, ATTENDANCE -> true
            SEAT_PLAN, BLANK_SHEET, REPORT_PREFS, APP_UI_PREFS, TOOL_USAGE, STUDENT_PHOTOS -> false
        }
}

sealed class LocalDataEvent {
    data class AreaChanged(val area: LocalDataArea) : LocalDataEvent()
    data class MonthlyReturnDeleted(val monthKey: String) : LocalDataEvent()
    data object MonthlyReturnResetAll : LocalDataEvent()
    data class StudentPhotoChanged(val studentId: String, val deleted: Boolean = false) : LocalDataEvent()
}

/**
 * Broadcasts local preference/tool mutations to ViewModel & AutoBackupManager
 * while allowing remote cloud/JSON restores to run silently without feedback loops.
 */
object LocalDataChangeBus {
    private val _events = MutableSharedFlow<LocalDataEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<LocalDataEvent> = _events.asSharedFlow()

    private val suppressDepth = ThreadLocal<Int>()

    fun <T> runWithoutEmitting(block: () -> T): T {
        val prev = suppressDepth.get() ?: 0
        suppressDepth.set(prev + 1)
        return try {
            block()
        } finally {
            if (prev <= 0) suppressDepth.remove() else suppressDepth.set(prev)
        }
    }

    private fun isSuppressed(): Boolean = (suppressDepth.get() ?: 0) > 0

    fun emitAreaChanged(area: LocalDataArea) {
        if (!isSuppressed()) {
            _events.tryEmit(LocalDataEvent.AreaChanged(area))
        }
    }

    fun emitMonthlyReturnDeleted(monthKey: String) {
        if (!isSuppressed()) {
            _events.tryEmit(LocalDataEvent.MonthlyReturnDeleted(monthKey))
        }
    }

    fun emitMonthlyReturnResetAll() {
        if (!isSuppressed()) {
            _events.tryEmit(LocalDataEvent.MonthlyReturnResetAll)
        }
    }

    fun emitStudentPhotoChanged(studentId: String, deleted: Boolean = false) {
        if (!isSuppressed() && studentId.isNotBlank()) {
            _events.tryEmit(LocalDataEvent.StudentPhotoChanged(studentId = studentId, deleted = deleted))
        }
    }
}

/**
 * Converts JSONObject/JSONArray <-> native Firestore Map/List structures (stripping nulls
 * so Cloud Firestore never rejects null entries) plus pure-Kotlin Base64 helpers (API 24+ & JVM safe).
 */
object FirestoreNativeCodec {

    fun jsonObjectToMap(obj: JSONObject): Map<String, Any> {
        val out = linkedMapOf<String, Any>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.opt(k)
            if (v == null || v === JSONObject.NULL) continue
            convertJsonValue(v)?.let { out[k] = it }
        }
        return out
    }

    fun jsonArrayToList(arr: JSONArray): List<Any> {
        val out = mutableListOf<Any>()
        for (i in 0 until arr.length()) {
            val v = arr.opt(i)
            if (v == null || v === JSONObject.NULL) continue
            convertJsonValue(v)?.let { out.add(it) }
        }
        return out
    }

    private fun convertJsonValue(v: Any?): Any? = when (v) {
        null, JSONObject.NULL -> null
        is JSONObject -> jsonObjectToMap(v)
        is JSONArray -> jsonArrayToList(v)
        is Boolean, is String -> v
        is Int, is Long -> (v as Number).toLong()
        is Number -> {
            val d = v.toDouble()
            if (d.isFinite()) d else null
        }
        else -> v.toString()
    }

    fun mapToJsonObject(map: Map<*, *>): JSONObject {
        val out = JSONObject()
        map.forEach { (rawK, rawV) ->
            val k = rawK as? String ?: return@forEach
            if (rawV == null) return@forEach
            convertNativeToJson(rawV)?.let { out.put(k, it) }
        }
        return out
    }

    fun listToJsonArray(list: List<*>): JSONArray {
        val out = JSONArray()
        list.forEach { rawV ->
            if (rawV != null) {
                convertNativeToJson(rawV)?.let { out.put(it) }
            }
        }
        return out
    }

    private fun convertNativeToJson(v: Any?): Any? = when (v) {
        null -> null
        is Map<*, *> -> mapToJsonObject(v)
        is List<*> -> listToJsonArray(v)
        is Boolean, is String -> v
        is Int, is Long -> v
        is Number -> {
            val d = v.toDouble()
            if (d.isFinite()) d else null
        }
        else -> v.toString()
    }

    private const val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun encodeBase64(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2

            sb.append(B64_ALPHABET[(triple ushr 18) and 0x3F])
            sb.append(B64_ALPHABET[(triple ushr 12) and 0x3F])
            sb.append(if (hasB1) B64_ALPHABET[(triple ushr 6) and 0x3F] else '=')
            sb.append(if (hasB2) B64_ALPHABET[triple and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    fun decodeBase64(input: String): ByteArray? {
        val clean = input.filter { !it.isWhitespace() }
        if (clean.isEmpty()) return ByteArray(0)
        if (clean.length % 4 != 0) return null
        val lookup = IntArray(128) { -1 }.apply {
            for (idx in B64_ALPHABET.indices) this[B64_ALPHABET[idx].code] = idx
        }
        val padding = clean.count { it == '=' }
        if (padding > 2) return null
        val outLen = (clean.length / 4) * 3 - padding
        if (outLen < 0) return null
        val out = ByteArray(outLen)
        var outIdx = 0
        var i = 0
        while (i < clean.length) {
            val c0 = clean[i]
            val c1 = clean[i + 1]
            val c2 = clean[i + 2]
            val c3 = clean[i + 3]
            if (c0.code >= 128 || c1.code >= 128 || c2.code >= 128 || c3.code >= 128) return null
            val v0 = lookup[c0.code]
            val v1 = lookup[c1.code]
            val v2 = if (c2 == '=') 0 else lookup[c2.code]
            val v3 = if (c3 == '=') 0 else lookup[c3.code]
            if (v0 < 0 || v1 < 0 || v2 < 0 || v3 < 0) return null
            val triple = (v0 shl 18) or (v1 shl 12) or (v2 shl 6) or v3
            if (outIdx < outLen) out[outIdx++] = ((triple ushr 16) and 0xFF).toByte()
            if (c2 != '=' && outIdx < outLen) out[outIdx++] = ((triple ushr 8) and 0xFF).toByte()
            if (c3 != '=' && outIdx < outLen) out[outIdx++] = (triple and 0xFF).toByte()
            i += 4
        }
        return out
    }
}

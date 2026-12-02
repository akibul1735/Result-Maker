package com.kgps.result

import com.kgps.result.cloud.StudentSyncMeta
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val X_KEY_ADMISSION_DATE = "ADM_DATE"
const val X_KEY_ADMISSION_AT = "ADM_AT"
const val X_KEY_EDITED_AT = "EDIT_AT"

fun isSystemAuditXKey(key: String): Boolean =
    key == X_KEY_ADMISSION_DATE ||
        key == X_KEY_ADMISSION_AT ||
        key == X_KEY_EDITED_AT

data class StudentAuditDisplay(
    val admissionDateBn: String = "",
    val admissionTimestampBn: String = "",
    val editTimestampBn: String = "",
    val lastEditorName: String = "",
    val admissionMillis: Long? = null,
    val editMillis: Long? = null
) {
    val hasAnyInfo: Boolean
        get() = admissionDateBn.isNotBlank() ||
            admissionTimestampBn.isNotBlank() ||
            editTimestampBn.isNotBlank() ||
            lastEditorName.isNotBlank()
}

object StudentAuditHelper {

    fun formatDateBn(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
        return bn(sdf.format(Date(millis)))
    }

    fun formatDateTimeBn(millis: Long): String {
        val datePart = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(Date(millis))
        val timePart = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date(millis))
        return "${bn(datePart)} · ${bn(timePart)}"
    }

    fun hasMeaningfulStudentChange(prev: Student, next: Student): Boolean {
        val normPrev = prev.copy(x = prev.x - X_KEY_EDITED_AT)
        val normNext = next.copy(x = next.x - X_KEY_EDITED_AT)
        return normPrev != normNext
    }

    fun stampForCreate(
        student: Student,
        nowMillis: Long = System.currentTimeMillis()
    ): Student {
        val nextX = student.x.toMutableMap()
        val existingAdmMillis = nextX[X_KEY_ADMISSION_AT]?.trim()?.toLongOrNull()
        val resolvedAdmMillis = existingAdmMillis ?: nowMillis
        if (existingAdmMillis == null) {
            nextX[X_KEY_ADMISSION_AT] = resolvedAdmMillis.toString()
        }
        if (nextX[X_KEY_ADMISSION_DATE].isNullOrBlank()) {
            nextX[X_KEY_ADMISSION_DATE] = formatDateBn(resolvedAdmMillis)
        }
        return student.copy(x = nextX)
    }

    fun stampForSave(
        candidate: Student,
        existing: Student?,
        canManageStudents: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Student {
        if (existing == null) {
            return if (canManageStudents) stampForCreate(candidate, nowMillis) else candidate
        }
        if (!canManageStudents) {
            return candidate
        }
        val nextX = candidate.x.toMutableMap()
        if (nextX[X_KEY_ADMISSION_AT].isNullOrBlank()) {
            existing.x[X_KEY_ADMISSION_AT]?.takeIf { it.isNotBlank() }?.let {
                nextX[X_KEY_ADMISSION_AT] = it
            }
        }
        if (nextX[X_KEY_ADMISSION_DATE].isNullOrBlank()) {
            existing.x[X_KEY_ADMISSION_DATE]?.takeIf { it.isNotBlank() }?.let {
                nextX[X_KEY_ADMISSION_DATE] = it
            }
        }
        if (hasMeaningfulStudentChange(existing, candidate)) {
            nextX[X_KEY_EDITED_AT] = nowMillis.toString()
        }
        return candidate.copy(x = nextX)
    }

    fun resolveDisplay(
        student: Student,
        syncMeta: StudentSyncMeta? = null
    ): StudentAuditDisplay {
        val xAdmMillis = student.x[X_KEY_ADMISSION_AT]?.trim()?.toLongOrNull()
        val metaCreatedMillis = syncMeta?.createdAt?.toDate()?.time
        val admMillis = xAdmMillis ?: metaCreatedMillis

        val admDate = student.x[X_KEY_ADMISSION_DATE]?.trim()?.takeIf { it.isNotEmpty() }
            ?: admMillis?.let { formatDateBn(it) }.orEmpty()
        val admTs = admMillis?.let { formatDateTimeBn(it) }.orEmpty()

        val xEditMillis = student.x[X_KEY_EDITED_AT]?.trim()?.toLongOrNull()
        val metaEditMillis = syncMeta?.updatedAt?.toDate()?.time?.takeIf { upMs ->
            admMillis == null || kotlin.math.abs(upMs - admMillis) > 3000L
        }
        val editMillis = listOfNotNull(xEditMillis, metaEditMillis).maxOrNull()
        val editTs = editMillis?.let { formatDateTimeBn(it) }.orEmpty()
        val editorName = syncMeta?.updatedByName?.trim().orEmpty()

        return StudentAuditDisplay(
            admissionDateBn = admDate,
            admissionTimestampBn = admTs,
            editTimestampBn = editTs,
            lastEditorName = editorName,
            admissionMillis = admMillis,
            editMillis = editMillis
        )
    }
}

package com.kgps.result

import com.kgps.result.cloud.StudentSyncMeta

object RollAssignmentPlanner {

    fun maxExistingRoll(classStudents: List<Student>): Int =
        classStudents.maxOfOrNull { it.roll } ?: 0

    fun sortForRollManager(
        classStudents: List<Student>,
        syncMeta: Map<String, StudentSyncMeta> = emptyMap()
    ): List<Student> =
        classStudents.sortedWith(
            compareBy<Student> { it.roll <= 0 }
                .thenBy { if (it.roll > 0) it.roll else Int.MAX_VALUE }
                .thenBy { st ->
                    StudentAuditHelper.resolveDisplay(st, syncMeta[st.id]).admissionMillis ?: Long.MAX_VALUE
                }
                .thenBy { it.name.trim() }
        )

    fun autoAssignAfterMax(
        classStudents: List<Student>,
        currentRolls: Map<String, Int>,
        syncMeta: Map<String, StudentSyncMeta> = emptyMap()
    ): Map<String, Int> {
        val nextMap = LinkedHashMap<String, Int>(classStudents.size)
        var maxRoll = 0
        classStudents.forEach { st ->
            val r = (currentRolls[st.id] ?: st.roll).coerceIn(0, 9999)
            nextMap[st.id] = r
            if (r > maxRoll) maxRoll = r
        }

        val rolllessOrdered = classStudents
            .filter { (nextMap[it.id] ?: 0) <= 0 }
            .sortedWith(
                compareBy<Student> { st ->
                    StudentAuditHelper.resolveDisplay(st, syncMeta[st.id]).admissionMillis ?: Long.MAX_VALUE
                }.thenBy { it.name.trim() }
            )

        var cursor = maxRoll + 1
        rolllessOrdered.forEach { st ->
            nextMap[st.id] = cursor.coerceAtMost(9999)
            cursor++
        }
        return nextMap
    }

    fun autoAssignAlphabeticalFromOne(classStudents: List<Student>): Map<String, Int> {
        val sorted = classStudents.sortedWith(
            compareBy<Student> { it.name.trim().ifBlank { "\uFFFF" } }
                .thenBy { if (it.roll > 0) it.roll else Int.MAX_VALUE }
                .thenBy { it.id }
        )
        val out = LinkedHashMap<String, Int>(sorted.size)
        sorted.forEachIndexed { idx, st ->
            out[st.id] = (idx + 1).coerceAtMost(9999)
        }
        return out
    }

    fun findDuplicateRolls(
        classStudents: List<Student>,
        draftRolls: Map<String, Int>
    ): Map<Int, List<Student>> {
        val byRoll = LinkedHashMap<Int, MutableList<Student>>()
        classStudents.forEach { st ->
            val roll = (draftRolls[st.id] ?: st.roll).coerceIn(0, 9999)
            if (roll > 0) {
                byRoll.getOrPut(roll) { mutableListOf() }.add(st)
            }
        }
        return byRoll.filterValues { it.size > 1 }
    }

    fun applyRollUpdates(
        allStudents: List<Student>,
        cls: Int,
        draftRolls: Map<String, Int>,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<List<Student>, Int> {
        var changedCount = 0
        val updated = allStudents.map { st ->
            if (st.cls != cls) {
                st
            } else {
                val targetRoll = if (cls <= 0) 0 else (draftRolls[st.id] ?: st.roll).coerceIn(0, 9999)
                if (targetRoll == st.roll) {
                    st
                } else {
                    changedCount++
                    val candidate = st.copy(roll = targetRoll)
                    StudentAuditHelper.stampForSave(
                        candidate = candidate,
                        existing = st,
                        canManageStudents = true,
                        nowMillis = nowMillis
                    )
                }
            }
        }
        return updated to changedCount
    }
}

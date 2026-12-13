package com.kgps.result

enum class BatchPdfStepMarkerMode(
    val id: String,
    val labelBn: String,
    val shortBn: String
) {
    NONE("none", "চিহ্ন ছাড়া", "চিহ্ন ছাড়া"),
    SEPARATOR_PAGE("separator", "বিভাজক পাতা (ডুপ্লেক্স)", "বিভাজক পাতা"),
    COLOR_INITIAL("initial", "রঙের অক্ষর (Y, G, B...)", "অক্ষর (Y,G...)");

    companion object {
        fun fromId(raw: String?): BatchPdfStepMarkerMode =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: NONE
    }
}

data class BatchPdfStepGroupInfo(
    val stepNumber: Int,
    val totalSteps: Int,
    val stepTitleBn: String,
    val conditionSummaryBn: String,
    val colorLabelBn: String,
    val colorInitial: String,
    val studentIds: List<String>,
    val classBreakdownBn: String = ""
)

data class BatchPdfStepOptions(
    val markerMode: BatchPdfStepMarkerMode = BatchPdfStepMarkerMode.NONE,
    val groups: List<BatchPdfStepGroupInfo> = emptyList(),
    val studentInitialById: Map<String, String> = emptyMap()
) {
    fun initialFor(studentId: String): String {
        if (markerMode != BatchPdfStepMarkerMode.COLOR_INITIAL) return ""
        return studentInitialById[studentId]?.trim().orEmpty()
    }

    fun activeSeparatorGroups(students: List<Student>): List<Pair<BatchPdfStepGroupInfo, List<Student>>> {
        if (markerMode != BatchPdfStepMarkerMode.SEPARATOR_PAGE || groups.isEmpty() || students.isEmpty()) {
            return emptyList()
        }
        val byId = students.associateBy { it.id }
        val consumedIds = LinkedHashSet<String>()
        val result = mutableListOf<Pair<BatchPdfStepGroupInfo, List<Student>>>()
        for (group in groups) {
            val matched = group.studentIds.mapNotNull { id ->
                if (consumedIds.contains(id)) null else byId[id]
            }
            if (matched.isNotEmpty()) {
                matched.forEach { consumedIds.add(it.id) }
                result.add(group to matched)
            }
        }
        return result
    }

    fun remainingStudentsWithoutGroup(students: List<Student>): List<Student> {
        val grouped = activeSeparatorGroups(students)
        if (grouped.isEmpty()) return students
        val used = grouped.flatMapTo(HashSet()) { pair -> pair.second.map { it.id } }
        return students.filter { it.id !in used }
    }

    fun bookletPageCount(students: List<Student>): Int {
        if (students.isEmpty()) return 0
        val sepGroups = activeSeparatorGroups(students)
        // ডুপ্লেক্স মুডের জন্য প্রতিটি বিভাজক ২ পাতা (সামনে বিভাজক + পেছনে খালি পাতা),
        // যাতে প্রতিটি শিক্ষার্থীর ২-পাতার বুকলেট শীটের জোড় (odd/even) অক্ষুণ্ণ থাকে।
        return students.size * 2 + sepGroups.size * 2
    }

    fun singleTermPageCount(students: List<Student>): Int {
        if (students.isEmpty()) return 0
        val sepGroups = activeSeparatorGroups(students)
        return students.size + sepGroups.size
    }
}

package com.kgps.result

enum class TemplateDataMode(val labelBn: String, val shortBn: String) {
    SCHOOL("নিজের স্কুলের তথ্য", "নিজের তথ্য"),
    TEMPLATE("টেমপ্লেটের তথ্য", "টেমপ্লেট"),
    MIXED("মিশ্র (বাছাই করা)", "মিশ্র")
}

object TemplateMakerDataModeHelper {

    fun relevantGroups(
        template: SavedTemplate,
        usedTokens: Set<String> = TemplateMakerDataBindings.extractTokensInTemplate(template)
    ): List<TemplateFetchGroup> {
        val active = linkedSetOf<TemplateFetchGroup>()
        usedTokens.forEach { key ->
            TemplateFieldCatalog.tokenGroup(key)?.let(active::add)
        }
        template.detectedSamples.keys.forEach { rawKey ->
            val canon = TemplateMakerDataBindings.canonicalTokenKey(rawKey)
            TemplateFieldCatalog.tokenGroup(canon)?.let(active::add)
        }
        template.fetchedFieldOverrides.keys.forEach { rawKey ->
            TemplateFieldCatalog.tokenGroup(rawKey)?.let(active::add)
        }
        // Keep school info accessible on all templates
        active.add(TemplateFetchGroup.SCHOOL)
        if (!template.showTable || template.selectedStudentId.isNotBlank()) {
            active.add(TemplateFetchGroup.STUDENT)
        }
        if (template.dataSource == TemplateDataSource.CHILD_SURVEY || template.selectedSurveyChildId.isNotBlank()) {
            active.add(TemplateFetchGroup.SURVEY)
        }
        if (template.dataSource == TemplateDataSource.ATTENDANCE_CLASS) {
            active.add(TemplateFetchGroup.ATTENDANCE)
        }
        if (template.dataSource == TemplateDataSource.STUDENTS || template.dataSource == TemplateDataSource.CLASS_SUMMARY) {
            active.add(TemplateFetchGroup.CLASS_RESULT)
        }
        return TemplateFetchGroup.entries.filter { it in active }
    }

    fun overallMode(
        template: SavedTemplate,
        groups: List<TemplateFetchGroup> = relevantGroups(template)
    ): TemplateDataMode {
        val target = groups.ifEmpty { TemplateFetchGroup.entries }
        val enabledCount = target.count { template.isFetchGroupEnabled(it) }
        return when (enabledCount) {
            target.size -> TemplateDataMode.SCHOOL
            0 -> TemplateDataMode.TEMPLATE
            else -> TemplateDataMode.MIXED
        }
    }

    fun keysForGroup(
        template: SavedTemplate,
        usedTokens: Set<String>,
        group: TemplateFetchGroup,
        includeCatalogDefaults: Boolean = false
    ): List<String> {
        val present = linkedSetOf<String>()
        usedTokens.forEach { key ->
            if (TemplateFieldCatalog.tokenGroup(key) == group) present.add(key)
        }
        template.detectedSamples.keys.forEach { raw ->
            val canon = TemplateMakerDataBindings.canonicalTokenKey(raw)
            if (TemplateFieldCatalog.tokenGroup(canon) == group) present.add(canon)
        }
        template.fetchedFieldOverrides.keys.forEach { key ->
            if (TemplateFieldCatalog.tokenGroup(key) == group) present.add(key)
        }
        if (includeCatalogDefaults || present.isEmpty()) {
            TemplateFieldCatalog.ALL_TOKENS.forEach { info ->
                if (info.group == group) present.add(info.key)
            }
        }
        val catalogOrder = TemplateFieldCatalog.ALL_TOKENS
            .withIndex()
            .associate { it.value.key to it.index }
        return present.sortedBy { catalogOrder[it] ?: Int.MAX_VALUE }
    }

    fun overrideKeysForGroup(
        template: SavedTemplate,
        group: TemplateFetchGroup
    ): List<String> = template.fetchedFieldOverrides.keys.filter {
        TemplateFieldCatalog.tokenGroup(it) == group
    }

    fun groupOverrideCount(
        template: SavedTemplate,
        group: TemplateFetchGroup
    ): Int = overrideKeysForGroup(template, group).size

    fun groupMissingCount(
        docSpec: TemplateDocumentSpec,
        group: TemplateFetchGroup
    ): Int = docSpec.missingTokens.count {
        TemplateFieldCatalog.tokenGroup(it) == group
    }

    fun unlinkedSampleHitCount(
        template: SavedTemplate,
        groups: Set<TemplateFetchGroup>
    ): Int {
        if (groups.isEmpty()) return 0
        return TemplateMakerDataBindings.applySmartSampleReplacement(template, groups).second
    }

    fun applyGroupMode(
        template: SavedTemplate,
        group: TemplateFetchGroup,
        useSchoolData: Boolean
    ): Pair<SavedTemplate, Int> {
        return if (useSchoolData) {
            val enabled = template.copy(disabledFetchGroups = template.disabledFetchGroups - group.name)
            TemplateMakerDataBindings.applySmartSampleReplacement(enabled, setOf(group))
        } else {
            template.copy(disabledFetchGroups = template.disabledFetchGroups + group.name) to 0
        }
    }

    fun applyGlobalMode(
        template: SavedTemplate,
        groups: List<TemplateFetchGroup>,
        useSchoolData: Boolean
    ): Pair<SavedTemplate, Int> {
        val targetGroups = groups.ifEmpty { TemplateFetchGroup.entries }
        val names = targetGroups.map { it.name }.toSet()
        return if (useSchoolData) {
            val enabled = template.copy(disabledFetchGroups = template.disabledFetchGroups - names)
            TemplateMakerDataBindings.applySmartSampleReplacement(enabled, targetGroups.toSet())
        } else {
            template.copy(disabledFetchGroups = template.disabledFetchGroups + names) to 0
        }
    }

    fun clearGroupOverrides(
        template: SavedTemplate,
        group: TemplateFetchGroup
    ): SavedTemplate = template.copy(
        fetchedFieldOverrides = template.fetchedFieldOverrides.filterKeys {
            TemplateFieldCatalog.tokenGroup(it) != group
        }
    )

    fun groupSummaryPreview(
        template: SavedTemplate,
        docSpec: TemplateDocumentSpec,
        group: TemplateFetchGroup,
        keys: List<String>
    ): String {
        val preferred = when (group) {
            TemplateFetchGroup.SCHOOL -> listOf("school_name", "school_address")
            TemplateFetchGroup.HEAD -> listOf("head_name", "head_title")
            TemplateFetchGroup.STUDENT -> listOf("student_name", "student_class", "student_roll")
            TemplateFetchGroup.CLASS_RESULT -> listOf("class_name", "exam_name", "year")
            TemplateFetchGroup.ATTENDANCE -> listOf("month_name", "working_days")
            TemplateFetchGroup.SURVEY -> listOf("survey_name", "survey_house_no")
            TemplateFetchGroup.DATE -> listOf("today")
        }
        val pickKeys = (preferred + keys).distinct()
        val firstNonBlank = pickKeys.firstNotNullOfOrNull { k ->
            val v = if (template.fetchedFieldOverrides.containsKey(k)) {
                template.fetchedFieldOverrides[k].orEmpty()
            } else {
                docSpec.resolvedPlaceholders[k].orEmpty()
            }
            v.trim().takeIf { it.isNotEmpty() }
        }
        return firstNonBlank ?: if (template.isFetchGroupEnabled(group)) "এখনো তথ্য নেই" else "টেমপ্লেটে নমুনা নেই"
    }
}

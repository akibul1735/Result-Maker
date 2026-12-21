package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.SavedTemplate
import com.kgps.result.Settings
import com.kgps.result.TemplateDataMode
import com.kgps.result.TemplateDocumentSpec
import com.kgps.result.TemplateFetchGroup
import com.kgps.result.TemplateFieldCatalog
import com.kgps.result.TemplateMakerDataModeHelper
import com.kgps.result.bn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

internal fun tmGroupIcon(group: TemplateFetchGroup): ImageVector = when (group) {
    TemplateFetchGroup.SCHOOL -> Icons.Rounded.School
    TemplateFetchGroup.HEAD -> Icons.Rounded.Badge
    TemplateFetchGroup.STUDENT -> Icons.Rounded.Person
    TemplateFetchGroup.CLASS_RESULT -> Icons.Rounded.Assessment
    TemplateFetchGroup.ATTENDANCE -> Icons.Rounded.EventAvailable
    TemplateFetchGroup.SURVEY -> Icons.Rounded.FamilyRestroom
    TemplateFetchGroup.DATE -> Icons.Rounded.CalendarToday
}

@Composable
internal fun TmDataModeHeroCard(
    mode: TemplateDataMode,
    unlinkedSampleCount: Int,
    onSelectSchoolMode: () -> Unit,
    onSelectTemplateMode: () -> Unit
) {
    val badgeColors = when (mode) {
        TemplateDataMode.SCHOOL -> EmeraldSoft to EmeraldGrade
        TemplateDataMode.TEMPLATE -> IndigoSoft to IndigoOffice
        TemplateDataMode.MIXED -> AmberBg to AmberNotice
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = when (mode) {
                TemplateDataMode.SCHOOL -> TealPrimary.copy(alpha = 0.45f)
                TemplateDataMode.TEMPLATE -> IndigoOffice.copy(alpha = 0.45f)
                TemplateDataMode.MIXED -> AmberBorder
            }
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("template_maker_data_mode_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "কোন তথ্য দেখাবেন?",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText
                    )
                    Text(
                        text = when (mode) {
                            TemplateDataMode.SCHOOL -> "সব অংশে আপনার স্কুলের তথ্য বসানো আছে"
                            TemplateDataMode.TEMPLATE -> "সব অংশে টেমপ্লেটের আগের তথ্য রাখা আছে"
                            TemplateDataMode.MIXED -> "কিছু অংশ স্কুলের, কিছু টেমপ্লেটের তথ্য"
                        },
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(color = badgeColors.first, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = mode.shortBn,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColors.second,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TmModeChoiceButton(
                    label = "নিজের স্কুলের তথ্য",
                    icon = Icons.Rounded.School,
                    selected = mode == TemplateDataMode.SCHOOL,
                    selectedBg = TealPrimary,
                    unselectedFg = TealDark,
                    testTag = "template_maker_mode_school_btn",
                    modifier = Modifier.weight(1f),
                    onClick = onSelectSchoolMode
                )
                TmModeChoiceButton(
                    label = "টেমপ্লেটের তথ্য",
                    icon = Icons.Rounded.Description,
                    selected = mode == TemplateDataMode.TEMPLATE,
                    selectedBg = IndigoOffice,
                    unselectedFg = IndigoOffice,
                    testTag = "template_maker_mode_template_btn",
                    modifier = Modifier.weight(1f),
                    onClick = onSelectTemplateMode
                )
            }

            if (mode == TemplateDataMode.SCHOOL && unlinkedSampleCount > 0) {
                Surface(
                    color = IndigoSoft.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "লেখায় এখনো ${bn(unlinkedSampleCount.toString())}টি আগের নমুনা আছে",
                            fontSize = 11.sp,
                            color = IndigoOffice,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onSelectSchoolMode,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("বদলান", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = IndigoOffice)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TmModeChoiceButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    selectedBg: Color,
    unselectedFg: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) selectedBg else SlateBg,
        border = BorderStroke(1.dp, if (selected) selectedBg else SlateOutline),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.heightIn(min = 48.dp).testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (selected) Color.White else unselectedFg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun TmGroupedFieldCard(
    group: TemplateFetchGroup,
    template: SavedTemplate,
    docSpec: TemplateDocumentSpec,
    settings: Settings,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val isSchoolMode = template.isFetchGroupEnabled(group)
    val usedKeys = remember(template, docSpec.usedTokens, group) {
        TemplateMakerDataModeHelper.keysForGroup(template, docSpec.usedTokens, group)
    }
    var showAllGroupFields by remember(group, template.id) { mutableStateOf(false) }
    val displayKeys = remember(template, docSpec.usedTokens, group, showAllGroupFields) {
        TemplateMakerDataModeHelper.keysForGroup(template, docSpec.usedTokens, group, includeCatalogDefaults = showAllGroupFields)
    }
    val overrideCount = remember(template.fetchedFieldOverrides, group) {
        TemplateMakerDataModeHelper.groupOverrideCount(template, group)
    }
    val missingCount = remember(docSpec.missingTokens, group) {
        TemplateMakerDataModeHelper.groupMissingCount(docSpec, group)
    }
    val previewSummary = remember(template, docSpec, group, usedKeys) {
        TemplateMakerDataModeHelper.groupSummaryPreview(template, docSpec, group, usedKeys)
    }

    val badgeText: String
    val badgeBg: Color
    val badgeFg: Color
    when {
        missingCount > 0 && overrideCount == 0 -> {
            badgeText = "${bn(missingCount.toString())} ফাঁকা"
            badgeBg = AmberBg
            badgeFg = AmberNotice
        }
        overrideCount > 0 -> {
            badgeText = "বদলানো ${bn(overrideCount.toString())}"
            badgeBg = TealSoft
            badgeFg = TealDark
        }
        isSchoolMode -> {
            badgeText = "নিজের তথ্য"
            badgeBg = EmeraldSoft
            badgeFg = EmeraldGrade
        }
        else -> {
            badgeText = "টেমপ্লেট"
            badgeBg = IndigoSoft
            badgeFg = IndigoOffice
        }
    }

    TmCollapsibleGroupCard(
        title = group.labelBn,
        summary = previewSummary,
        icon = tmGroupIcon(group),
        iconTint = if (isSchoolMode) TealPrimary else IndigoOffice,
        iconBg = if (isSchoolMode) TealSoft else IndigoSoft,
        badgeText = badgeText,
        badgeBg = badgeBg,
        badgeFg = badgeFg,
        expanded = expanded,
        onToggle = onToggleExpand,
        testTag = "template_maker_data_group_${group.name.lowercase()}"
    ) {
        Text(
            text = "এই অংশে কোন তথ্য থাকবে:",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateMuted
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TmSmallModePill(
                label = "নিজের স্কুলের তথ্য",
                selected = isSchoolMode,
                selectedColor = TealPrimary,
                testTag = "template_maker_group_${group.name.lowercase()}_school",
                modifier = Modifier.weight(1f),
                onClick = {
                    val (updated, hits) = TemplateMakerDataModeHelper.applyGroupMode(template, group, useSchoolData = true)
                    onUpdateTemplate(updated)
                    if (hits > 0) {
                        onShowMessage("${group.labelBn}: ${bn(hits.toString())}টি জায়গায় নিজের তথ্য বসানো হয়েছে")
                    } else if (!isSchoolMode) {
                        onShowMessage("${group.labelBn}: নিজের স্কুলের তথ্য চালু হয়েছে")
                    }
                }
            )
            TmSmallModePill(
                label = "টেমপ্লেটের তথ্য",
                selected = !isSchoolMode,
                selectedColor = IndigoOffice,
                testTag = "template_maker_group_${group.name.lowercase()}_template",
                modifier = Modifier.weight(1f),
                onClick = {
                    if (isSchoolMode) {
                        val (updated, _) = TemplateMakerDataModeHelper.applyGroupMode(template, group, useSchoolData = false)
                        onUpdateTemplate(updated)
                        onShowMessage("${group.labelBn}: টেমপ্লেটের তথ্য দেখানো হচ্ছে")
                    }
                }
            )
        }

        val totalCatalogCount = remember(group) {
            TemplateFieldCatalog.ALL_TOKENS.count { it.group == group }
        }
        if (displayKeys.isEmpty()) {
            Text(
                text = "এই অংশে এখনো কোনো ঘর নেই। নিচের ঘরগুলো বদলাতে চাইলে দেখুন।",
                fontSize = 11.sp,
                color = SlateMuted
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                displayKeys.forEach { key ->
                    val isEdited = template.fetchedFieldOverrides.containsKey(key)
                    val isMissing = key in docSpec.missingTokens
                    val currentVal = if (isEdited) {
                        template.fetchedFieldOverrides[key].orEmpty()
                    } else {
                        docSpec.resolvedPlaceholders[key].orEmpty()
                    }
                    val sourceLabel = when {
                        isEdited -> "হাতে লেখা"
                        isMissing || currentVal.isBlank() -> "ফাঁকা"
                        isSchoolMode -> "অ্যাপ থেকে"
                        else -> "টেমপ্লেট"
                    }
                    val labelText = "${TemplateFieldCatalog.tokenLabel(key, settings)} · $sourceLabel"
                    OutlinedTextField(
                        value = currentVal,
                        onValueChange = { txt ->
                            onUpdateTemplate(
                                template.copy(
                                    fetchedFieldOverrides = template.fetchedFieldOverrides + (key to txt)
                                )
                            )
                        },
                        label = {
                            Text(
                                text = labelText,
                                fontSize = 10.5.sp,
                                color = when {
                                    isEdited -> TealDark
                                    isMissing || currentVal.isBlank() -> AmberNotice
                                    !isSchoolMode -> IndigoOffice
                                    else -> SlateMuted
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = if (isEdited) {
                            {
                                IconButton(
                                    onClick = {
                                        val revertTo = if (isSchoolMode) "অ্যাপের আসল তথ্য" else "টেমপ্লেটের আগের তথ্য"
                                        onRequestConfirm(
                                            TmConfirmAction(
                                                title = "আগের তথ্যে ফিরবেন?",
                                                message = "\"${TemplateFieldCatalog.tokenLabel(key, settings)}\" এর হাতে লেখা পরিবর্তন মুছে $revertTo বসবে।",
                                                confirmLabel = "ফেরান",
                                                isDestructive = true,
                                                onConfirm = {
                                                    onUpdateTemplate(
                                                        template.copy(
                                                            fetchedFieldOverrides = template.fetchedFieldOverrides - key
                                                        )
                                                    )
                                                }
                                            )
                                        )
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.RestartAlt,
                                        contentDescription = "আগের তথ্য ফেরান",
                                        tint = TealPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (totalCatalogCount > usedKeys.size) {
            TextButton(
                onClick = { showAllGroupFields = !showAllGroupFields },
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = if (showAllGroupFields) "শুধু ব্যবহৃত ঘর দেখুন" else "এই গ্রুপের সব ঘর দেখুন (${bn(totalCatalogCount.toString())})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealPrimary
                )
            }
        }

        if (overrideCount > 0) {
            OutlinedButton(
                onClick = {
                    val revertTo = if (isSchoolMode) "অ্যাপের আসল তথ্য" else "টেমপ্লেটের আগের তথ্য"
                    onRequestConfirm(
                        TmConfirmAction(
                            title = "${group.labelBn}: পরিবর্তন মুছবেন?",
                            message = "এই গ্রুপের ${bn(overrideCount.toString())}টি ঘরের হাতে লেখা পরিবর্তন মুছে $revertTo বসবে।",
                            confirmLabel = "মুছে ফেরান",
                            isDestructive = true,
                            onConfirm = {
                                onUpdateTemplate(TemplateMakerDataModeHelper.clearGroupOverrides(template, group))
                                onShowMessage("${group.labelBn}: আগের তথ্য ফেরানো হয়েছে")
                            }
                        )
                    )
                },
                border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "এই গ্রুপের পরিবর্তন মুছুন (${bn(overrideCount.toString())})",
                    color = RoseDanger,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TmSmallModePill(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) selectedColor else SlateBg,
        border = BorderStroke(1.dp, if (selected) selectedColor else SlateOutline),
        shape = RoundedCornerShape(9.dp),
        modifier = modifier.heightIn(min = 48.dp).testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

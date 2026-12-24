package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

/**
 * Slightly tinted Light canvas (`#F1F5F9`) so borderless pure-white (`#FFFFFF`) M3 groups
 * stay clearly separated in Light mode, while Dark mode uses the standard deep backdrop.
 */
@Composable
internal fun chromeSettingsCanvasColor(): Color =
    if (AppThemeState.isDark) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surfaceVariant

@Composable
private fun chromeSearchPillColor(): Color =
    if (AppThemeState.isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface

/**
 * Android Chrome–style hierarchical drill-down destinations for [SettingsScreen].
 *
 * Leaf pages with a non-null [groupKey] display the exact existing content block
 * inside [SettingsScreen] without altering features, permissions, or dialogs.
 */
internal enum class SettingsChromePage(
    val titleBn: String,
    val groupKey: String? = null,
    val ruleGroupKey: String? = null
) {
    ROOT("সেটিংস"),
    SCHOOL("বিদ্যালয় ও শিক্ষাবর্ষ", "school"),
    COLLAB("আমন্ত্রণ কোড ও যোগদান অনুরোধ", "collab"),
    MEMBERS("সদস্য তালিকা ও অনুমতি", "members"),
    SIGNATURES("শ্রেণি, শিক্ষক ও স্বাক্ষর হাব", "signatures"),
    RULES("ফলাফল ও পাস-ফেল শর্তাবলী"),
    RULES_PASS("পাশ নম্বর ও অনুপস্থিতি", ruleGroupKey = "pass"),
    RULES_CORE_SUBJECTS("মূল বিষয়ভিত্তিক ফলাফল", ruleGroupKey = "core_subjects"),
    RULES_MERIT("উত্তীর্ণ ও মেধাক্রম বিন্যাস", ruleGroupKey = "merit"),
    RULES_ATTENDANCE_TERM("উপস্থিতি, প্রান্তিক গড় ও দশমিক", ruleGroupKey = "attendance_term"),
    RULES_GUIDELINES("সরকারি মূল্যায়ন নির্দেশিকা", ruleGroupKey = "guidelines"),
    THEME("অ্যাপের থিম"),
    FONTS_MENU("ফন্ট ব্যবস্থাপনা"),
    APP_FONT_BN("অ্যাপের বাংলা ফন্ট"),
    APP_FONT_EN("অ্যাপের ইংরেজি ফন্ট"),
    PDF_FONT_BN("PDF বাংলা ফন্ট"),
    PDF_FONT_EN("PDF ইংরেজি ফন্ট"),
    REPORTS_MENU("রিপোর্ট, প্রিন্ট ও ফর্ম"),
    MARK_PRECISION("নম্বর ও ফলাফলের দশমিক ঘর", "mark_precision"),
    PASSPORT_PHOTO_SIZE("পাসপোর্ট ছবির সাইজ", "passport_photo_size"),
    STUDENT_ID_FORMAT("শিক্ষার্থী আইডি কম্বিনেশন", "student_id_format"),
    LOGO("প্রাথমিক শিক্ষা অধিদপ্তর লোগো", "logo"),
    CUSTOM_FIELDS("কাস্টম ডাটাবেস ফিল্ড", "custom_fields"),
    BACKUP("অটো ব্যাকআপ ও সিঙ্ক", "backup"),
    CSV_JSON("PDF, CSV ও JSON ডাটা", "csv_json"),
    DANGER("ডাটা রিসেট ও মুছে ফেলা", "danger"),
    AI_MODELS("Gemini AI ও মডেল", "aiproxy"),
    ACCOUNT("অ্যাকাউন্ট ও অ্যাপ তথ্য", "account")
}

internal fun chromePageForRuleGroup(ruleGroupKey: String): SettingsChromePage = when (ruleGroupKey) {
    "pass" -> SettingsChromePage.RULES_PASS
    "core_subjects" -> SettingsChromePage.RULES_CORE_SUBJECTS
    "merit" -> SettingsChromePage.RULES_MERIT
    "attendance_term" -> SettingsChromePage.RULES_ATTENDANCE_TERM
    "guidelines" -> SettingsChromePage.RULES_GUIDELINES
    else -> SettingsChromePage.RULES
}

internal fun chromePageStackForFocus(
    tabIndex: Int,
    groupKey: String
): List<SettingsChromePage> {
    if (tabIndex == 1) {
        val normalized = groupKey.trim().lowercase().removePrefix("rules_")
        val sub = chromePageForRuleGroup(normalized)
        return if (sub == SettingsChromePage.RULES) {
            listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES)
        } else {
            listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, sub)
        }
    }
    return when (groupKey.trim().lowercase()) {
        "school" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.SCHOOL)
        "collab" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.COLLAB)
        "members" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.MEMBERS)
        "classes", "teachers", "signatures" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.SIGNATURES)
        "rules" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES)
        "theme" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.THEME)
        "fonts", "fonts_menu" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU)
        "app_font", "app_font_bn" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.APP_FONT_BN)
        "app_font_en" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.APP_FONT_EN)
        "font", "pdf_font", "pdf_font_bn" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.PDF_FONT_BN)
        "pdf_font_en" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.PDF_FONT_EN)
        "reports", "reports_menu" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.REPORTS_MENU)
        "mark_precision" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.REPORTS_MENU, SettingsChromePage.MARK_PRECISION)
        "passport_photo_size" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.REPORTS_MENU, SettingsChromePage.PASSPORT_PHOTO_SIZE)
        "student_id_format" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.REPORTS_MENU, SettingsChromePage.STUDENT_ID_FORMAT)
        "logo" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.REPORTS_MENU, SettingsChromePage.LOGO)
        "custom_fields" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.REPORTS_MENU, SettingsChromePage.CUSTOM_FIELDS)
        "backup" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.BACKUP)
        "csv_json" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.CSV_JSON)
        "danger" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.DANGER)
        "aiproxy", "ai" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.AI_MODELS)
        "account" -> listOf(SettingsChromePage.ROOT, SettingsChromePage.ACCOUNT)
        else -> listOf(SettingsChromePage.ROOT)
    }
}

internal data class ChromeSettingsSearchItem(
    val pageStack: List<SettingsChromePage>,
    val titleBn: String,
    val subtitleBn: String,
    val sectionLabelBn: String,
    val keywords: String,
    val icon: ImageVector,
    val iconTint: Color? = null,
    val titleColor: Color = SlateText,
    val badgeText: String? = null,
    val badgeColor: Color = TealDark,
    val badgeContainerColor: Color = TealSoft,
    val testTag: String,
    val visible: Boolean = true
)

internal fun filterChromeSettingsItems(
    items: List<ChromeSettingsSearchItem>,
    rawQuery: String
): List<ChromeSettingsSearchItem> {
    val q = rawQuery.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    return items.filter { item ->
        item.visible && (
            item.titleBn.lowercase().contains(q) ||
                item.subtitleBn.lowercase().contains(q) ||
                item.sectionLabelBn.lowercase().contains(q) ||
                item.keywords.lowercase().contains(q)
            )
    }
}

@Composable
internal fun ChromeSettingsTopBar(
    title: String,
    parentBreadcrumb: String?,
    canNavigateBack: Boolean,
    searchOpen: Boolean,
    searchQuery: String,
    onNavigateUp: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            focusRequester.requestFocus()
        }
    }

    Surface(
        color = chromeSettingsCanvasColor(),
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxWidth()
                    .heightIn(min = if (canNavigateBack) 56.dp else 64.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (searchOpen) {
                    IconButton(
                        onClick = {
                            onSearchQueryChange("")
                            onToggleSearch(false)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_chrome_search_close")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "খোঁজা বন্ধ করুন",
                            tint = SlateText
                        )
                    }
                    Surface(
                        color = chromeSearchPillColor(),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .padding(end = 6.dp)
                    ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "সেটিংস খুঁজুন (যেমন: ফন্ট, ব্যাকআপ, থিম)...",
                                            color = SlateMuted,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = onSearchQueryChange,
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = SlateText,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Normal
                                        ),
                                        cursorBrush = SolidColor(TealPrimary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                            .testTag("settings_chrome_search_input")
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "মুছুন",
                                        tint = SlateMuted,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable { onSearchQueryChange("") }
                                            .testTag("settings_chrome_search_clear")
                                    )
                                }
                            }
                        }
                    } else {
                        IconButton(
                            onClick = onNavigateUp,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag(if (canNavigateBack) "settings_chrome_back_btn" else "settings_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (canNavigateBack) "আগের সেটিংসে ফিরুন" else "ফিরে যান",
                                tint = SlateText
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (!parentBreadcrumb.isNullOrBlank()) {
                                Text(
                                    text = parentBreadcrumb,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TealDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = title,
                                fontSize = if (canNavigateBack) 20.sp else 24.sp,
                                fontWeight = if (canNavigateBack) FontWeight.Medium else FontWeight.SemiBold,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("settings_chrome_title")
                            )
                        }

                        if (!canNavigateBack) {
                            IconButton(
                                onClick = { onToggleSearch(true) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("settings_chrome_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "সেটিংস খুঁজুন",
                                    tint = SlateText
                                )
                            }
                        } else {
                            Spacer(Modifier.width(8.dp))
                        }
                    }
            }
        }
    }
}

/**
 * Android Chrome "You & Google"–inspired top school identity row.
 */
@Composable
internal fun ChromeSchoolHeroCard(
    schoolName: String,
    subtitle: String,
    roleBadge: String?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = TealContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_chrome_school_hero")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = TealPrimary,
                shape = CircleShape,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = "বিদ্যালয়ের তথ্য",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = schoolName.ifBlank { "বিদ্যালয়ের নাম সেট করুন" },
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    color = SlateMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.5.sp
                )
            }
            if (!roleBadge.isNullOrBlank()) {
                Surface(
                    color = TealSoft,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.5.dp, TealPrimary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = roleBadge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ChromeSectionTitle(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = TealDark,
        letterSpacing = 0.15.sp,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 8.dp)
    )
}

/**
 * Modern Android Chrome Material 3 Expressive rounded surface group for preference rows.
 */
@Composable
internal fun ChromePreferenceGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val groupShape = RoundedCornerShape(26.dp)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = groupShape,
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(groupShape),
            content = content
        )
    }
}

@Composable
internal fun ChromeRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp, end = 20.dp),
        thickness = 0.5.dp,
        color = SlateOutline.copy(alpha = 0.45f)
    )
}

/**
 * Authentic Android Chrome / M3 preference list row:
 * circular tinted leading icon container, title, live value subtitle, optional compact pill —
 * intentionally without trailing `>` chevrons.
 */
@Composable
internal fun ChromePreferenceRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    iconTint: Color? = null,
    titleColor: Color = SlateText,
    badgeText: String? = null,
    badgeColor: Color = TealDark,
    badgeContainerColor: Color = TealSoft,
    testTag: String,
    onClick: () -> Unit
) {
    val resolvedContainerColor = iconTint?.copy(alpha = 0.12f) ?: TealSoft
    val resolvedIconTint = iconTint ?: TealDark
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = resolvedContainerColor,
            shape = CircleShape,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedIconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 21.sp
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    color = SlateMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.5.sp
                )
            }
        }
        if (!badgeText.isNullOrBlank()) {
            Spacer(Modifier.width(10.dp))
            Surface(
                color = badgeContainerColor,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
internal fun ChromeRadioDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 46.dp, end = 20.dp),
        thickness = 0.5.dp,
        color = SlateOutline.copy(alpha = 0.45f)
    )
}

/**
 * Compact pill search field shown automatically inside Chrome single-choice picker
 * pages that contain many options (e.g., 6+ fonts).
 */
@Composable
internal fun ChromeInlineFilterBar(
    query: String,
    placeholder: String,
    testTag: String,
    onQueryChange: (String) -> Unit
) {
    Surface(
        color = chromeSearchPillColor(),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = SlateMuted,
                modifier = Modifier.size(19.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = SlateMuted,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = SlateText,
                        fontSize = 14.sp
                    ),
                    cursorBrush = SolidColor(TealPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag)
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "মুছুন",
                    tint = SlateMuted,
                    modifier = Modifier
                        .size(19.dp)
                        .clickable { onQueryChange("") }
                )
            }
        }
    }
}

/**
 * Android Chrome–style single-choice radio row used for Theme, Decimal Precision,
 * Logo, and searchable Font picker sub-screens.
 */
@Composable
internal fun ChromeRadioOptionRow(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    enabled: Boolean = true,
    testTag: String,
    leadingContent: (@Composable () -> Unit)? = null,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(
                selectedColor = TealPrimary,
                unselectedColor = SlateMuted
            )
        )
        if (leadingContent != null) {
            Spacer(Modifier.width(10.dp))
            leadingContent()
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = when {
                    !enabled -> SlateMuted
                    selected -> TealDark
                    else -> SlateText
                }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = SlateMuted,
                    lineHeight = 16.5.sp
                )
            }
            if (extraContent != null) {
                extraContent()
            }
        }
    }
}

@Composable
internal fun ChromeSubpageFooterNote(
    text: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = text.isNotBlank(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = SlateMuted,
            lineHeight = 17.sp,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
internal fun ChromeSettingsThemedColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val canvasColor = chromeSettingsCanvasColor()
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = MaterialTheme.typography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(12.dp),
            small = RoundedCornerShape(16.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(28.dp)
        )
    ) {
        Column(
            modifier = modifier.background(canvasColor),
            content = content
        )
    }
}

@Composable
internal fun ChromeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            disabledContainerColor = containerColor.copy(alpha = 0.5f),
            errorContainerColor = containerColor,
            focusedBorderColor = TealPrimary,
            unfocusedBorderColor = Color.Transparent,
            disabledBorderColor = Color.Transparent,
            errorBorderColor = MaterialTheme.colorScheme.error
        )
    )
}

package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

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
    val iconTint: Color = SlateMuted,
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
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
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
                            color = SlateBg,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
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
                                fontSize = if (canNavigateBack) 17.5.sp else 19.sp,
                                fontWeight = FontWeight.SemiBold,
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
            HorizontalDivider(
                thickness = 0.75.dp,
                color = SlateOutline.copy(alpha = 0.55f)
            )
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
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.75.dp, SlateOutline.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_chrome_school_hero")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = TealContainer,
                shape = CircleShape,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = "বিদ্যালয়ের তথ্য",
                        tint = TealDark,
                        modifier = Modifier.size(24.dp)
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
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = TealDark,
        letterSpacing = 0.15.sp,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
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
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.75.dp, SlateOutline.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
internal fun ChromeRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp, end = 14.dp),
        thickness = 0.6.dp,
        color = SlateOutline.copy(alpha = 0.45f)
    )
}

/**
 * Authentic Android Chrome preference list row:
 * leading icon, title, live value subtitle, optional compact status pill —
 * intentionally without trailing `>` chevrons.
 */
@Composable
internal fun ChromePreferenceRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    iconTint: Color = SlateMuted,
    titleColor: Color = SlateText,
    badgeText: String? = null,
    badgeColor: Color = TealDark,
    badgeContainerColor: Color = TealSoft,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(18.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 20.sp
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
        modifier = Modifier.padding(start = 52.dp, end = 14.dp),
        thickness = 0.6.dp,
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
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(0.9.dp, SlateOutline.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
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

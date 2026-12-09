@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AdmitCardConfig
import com.kgps.result.AdmitCardPlanner
import com.kgps.result.SeatPlanRollOrder
import com.kgps.result.Settings
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.fromBn
import com.kgps.result.termNameBn
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

internal val ADMIT_MARGIN_INCH_OPTIONS = listOf(0.08f, 0.12f, 0.15f, 0.20f, 0.25f, 0.28f, 0.35f, 0.45f, 0.60f, 0.75f, 1.00f, 1.25f)
internal val ADMIT_GAP_PT_OPTIONS = listOf(0f, 2f, 4f, 6f, 8f, 10f, 12f, 16f, 20f, 24f, 28f, 32f, 40f, 48f, 56f, 64f)
internal val ADMIT_HEADER_INFO_GAP_OPTIONS = listOf(0f, 4f, 8f, 12f, 15.5f, 20f, 24f, 30f, 36f, 44f, 52f, 64f)
internal val ADMIT_CORNER_RADIUS_OPTIONS = listOf(0f, 2f, 4f, 5f, 6f, 8f, 10f, 12f, 16f, 20f, 24f, 28f, 32f, 36f)
internal val ADMIT_SIG_SCALE_OPTIONS = listOf(0.4f, 0.55f, 0.7f, 0.85f, 1.0f, 1.2f, 1.4f, 1.65f, 1.9f, 2.2f, 2.5f)
internal val ADMIT_WORD_PT_OPTIONS = listOf(5f, 5.5f, 6f, 6.5f, 7f, 7.5f, 8f, 8.5f, 9f, 9.5f, 10f, 10.5f, 11f, 11.5f, 12f, 13f, 14f, 15f, 16f, 18f, 20f, 22f, 24f)

internal fun formatAdmitInchesBn(inches: Float): String =
    bn(String.format(Locale.US, "%.2f", inches)) + "\""

internal fun formatAdmitPtBn(value: Float): String {
    val roundedHalf = (value * 2f).roundToInt() / 2f
    val raw = if (abs(roundedHalf - roundedHalf.toInt()) < 0.05f) {
        roundedHalf.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", roundedHalf)
    }
    return "${bn(raw)} pt"
}

@Composable
internal fun AdmitSectionGroupCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = SlateBg.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = TealDark
            )
            content()
        }
    }
}

@Composable
internal fun AdmitCollapsibleGroupCard(
    title: String,
    summary: String = "",
    icon: ImageVector? = null,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
    testTag: String = "",
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "admit_grp_chevron"
    )
    Surface(
        color = if (expanded) SlateBg.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (expanded) TealPrimary.copy(alpha = 0.35f) else SlateOutline.copy(alpha = 0.85f)
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clickable { expanded = !expanded }
                    .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                if (icon != null) {
                    Surface(
                        color = if (expanded) TealPrimary.copy(alpha = 0.14f) else TealSoft.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = TealDark,
                            modifier = Modifier.padding(5.dp).size(14.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (summary.isNotBlank()) {
                        Text(
                            text = summary,
                            fontSize = 9.2.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "সঙ্কুচিত করুন" else "বিস্তারিত দেখুন",
                    tint = if (expanded) TealDark else SlateMuted,
                    modifier = Modifier.size(18.dp).rotate(chevronRotation)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.45f))
                    content()
                }
            }
        }
    }
}

@Composable
internal fun AdmitCompactSliderControl(
    label: String,
    value: Float,
    defaultValue: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    sliderTestTag: String = "",
    resetTestTag: String = "",
    resetLabel: String = "ডিফল্ট",
    snapStep: Float? = 0.5f,
    resetThreshold: Float = 0.4f,
    valueFormatter: (Float) -> String = { formatAdmitPtBn(it) }
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$label: ${valueFormatter(value)}",
                fontSize = 9.8.sp,
                fontWeight = FontWeight.SemiBold,
                color = SlateMuted
            )
            if (abs(value - defaultValue) >= resetThreshold) {
                Surface(
                    onClick = { onValueChange(defaultValue) },
                    color = TealSoft,
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(6.dp),
                    modifier = if (resetTestTag.isNotEmpty()) Modifier.testTag(resetTestTag) else Modifier
                ) {
                    Text(
                        text = resetLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = { raw ->
                val next = if (snapStep != null && snapStep > 0f) {
                    (raw / snapStep).roundToInt() * snapStep
                } else {
                    raw
                }
                onValueChange(next.coerceIn(valueRange.start, valueRange.endInclusive))
            },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = TealPrimary,
                activeTrackColor = TealPrimary,
                inactiveTrackColor = SlateOutline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .let { if (sliderTestTag.isNotEmpty()) it.testTag(sliderTestTag) else it }
        )
    }
}

@Composable
internal fun <T> AdmitSegmentedOptionBar(
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    useLightActivePill: Boolean = false,
    tagPrefix: String = "admit_seg"
) {
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items.forEachIndexed { idx, (value, label) ->
                val isSel = value == selected
                val bg = when {
                    isSel && useLightActivePill -> MaterialTheme.colorScheme.surface
                    isSel -> TealPrimary
                    else -> Color.Transparent
                }
                val fg = when {
                    isSel && useLightActivePill -> TealDark
                    isSel -> Color.White
                    else -> SlateMuted
                }
                val border = if (isSel && useLightActivePill) {
                    BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f))
                } else null
                Surface(
                    onClick = { onSelect(value) },
                    color = bg,
                    border = border,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 32.dp)
                        .testTag("${tagPrefix}_$idx")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Text(
                            label,
                            fontSize = 10.5.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdmitCompactTogglePill(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        color = if (checked) TealPrimary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (checked) TealPrimary else SlateOutline),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .heightIn(min = 36.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        ) {
            if (checked) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(3.dp))
            }
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                color = if (checked) Color.White else SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun <T> AdmitCompactPickerBox(
    label: String,
    valueText: String,
    options: List<T>,
    selectedValue: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isFontDropdown: Boolean = false,
    testTag: String = "",
    optionFontFamily: ((T) -> FontFamily?)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            onClick = { if (enabled) expanded = true },
            enabled = enabled,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (enabled) SlateOutline else SlateOutline.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp)
                .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        label,
                        fontSize = 9.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        valueText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) SlateText else SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (isFontDropdown) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.UnfoldMore,
                    contentDescription = label,
                    tint = SlateMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { item ->
                val isSel = item == selectedValue
                val family = optionFontFamily?.invoke(item)
                DropdownMenuItem(
                    text = {
                        Text(
                            optionLabel(item),
                            fontFamily = family,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) TealPrimary else SlateText
                        )
                    },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
internal fun AdmitCompactTextInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String = ""
) {
    Surface(
        color = if (enabled) MaterialTheme.colorScheme.surface else SlateBg,
        border = BorderStroke(1.dp, if (enabled) SlateOutline else SlateOutline.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                fontSize = 9.sp,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 11.5.sp,
                        color = SlateMuted.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    textStyle = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (enabled) SlateText else SlateMuted
                    ),
                    cursorBrush = SolidColor(TealPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
                )
            }
        }
    }
}

@Composable
internal fun AdmitCompactSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 2.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = SlateText,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = TealPrimary,
                uncheckedTrackColor = SlateSurfaceVariant
            ),
            modifier = Modifier.scale(0.8f).testTag(testTag)
        )
    }
}

@Composable
internal fun AdmitClassAndRollTab(
    config: AdmitCardConfig,
    settings: Settings,
    allowedClasses: List<Int>,
    countByClass: Map<Int, Int>,
    rollFromText: String,
    rollToText: String,
    onSelectClasses: (selectedClasses: List<Int>, primaryClass: Int) -> Unit,
    onUpdateConfig: (AdmitCardConfig) -> Unit,
    onRollFromChange: (String) -> Unit,
    onRollToChange: (String) -> Unit
) {
    val selectedList = remember(config.selectedClass, config.selectedClasses, allowedClasses) {
        val valid = config.resolvedSelectedClasses.filter { it in allowedClasses }
        if (valid.isNotEmpty()) valid else listOfNotNull(allowedClasses.firstOrNull())
    }
    val allSelected = allowedClasses.isNotEmpty() && allowedClasses.all { it in selectedList }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AdmitSectionGroupCard(title = "শ্রেণি নির্বাচন (একাধিক বাছাই করা যাবে)") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (allowedClasses.size > 1) {
                    Surface(
                        onClick = {
                            if (allSelected) {
                                val keep = config.selectedClass.takeIf { it in allowedClasses } ?: allowedClasses.first()
                                onSelectClasses(listOf(keep), keep)
                            } else {
                                val primary = config.selectedClass.takeIf { it in allowedClasses } ?: allowedClasses.first()
                                onSelectClasses(allowedClasses, primary)
                            }
                        },
                        color = if (allSelected) TealPrimary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (allSelected) TealPrimary else SlateOutline),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.heightIn(min = 30.dp).testTag("admit_card_cls_all")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "সব",
                                fontSize = 11.sp,
                                fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (allSelected) Color.White else SlateText
                            )
                        }
                    }
                }
                allowedClasses.forEach { c ->
                    val isSel = c in selectedList
                    val cnt = countByClass[c] ?: 0
                    Surface(
                        onClick = {
                            if (isSel) {
                                if (selectedList.size > 1) {
                                    val reduced = selectedList - c
                                    val nextPrimary = if (config.selectedClass in reduced) config.selectedClass else reduced.first()
                                    onSelectClasses(reduced, nextPrimary)
                                } else {
                                    onSelectClasses(listOf(c), c)
                                }
                            } else {
                                val next = (selectedList + c).distinct().sortedBy { allowedClasses.indexOf(it) }
                                onSelectClasses(next, c)
                            }
                        },
                        color = if (isSel) TealPrimary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.heightIn(min = 30.dp).testTag("admit_card_cls_$c")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "${classShortBn(c, settings)} (${bn(cnt.toString())})",
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) Color.White else SlateText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            if (selectedList.size > 1) {
                Text(
                    text = "${bn(selectedList.size.toString())}টি শ্রেণি নির্বাচিত · প্রিভিউ ও PDF-এ একসাথে থাকবে",
                    fontSize = 9.5.sp,
                    color = TealDark,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        AdmitSectionGroupCard(title = "রোল ক্রম ও পরিসর") {
            AdmitSegmentedOptionBar(
                items = SeatPlanRollOrder.entries.map { it to it.labelBn },
                selected = config.rollOrder,
                onSelect = { onUpdateConfig(config.copy(rollOrder = it)) },
                tagPrefix = "admit_card_order"
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AdmitCompactTextInput(
                    label = "রোল থেকে",
                    value = rollFromText,
                    onValueChange = { raw ->
                        onRollFromChange(fromBn(raw).filter { it.isDigit() }.take(4))
                    },
                    placeholder = "সব",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    testTag = "admit_card_roll_from"
                )
                AdmitCompactTextInput(
                    label = "রোল পর্যন্ত",
                    value = rollToText,
                    onValueChange = { raw ->
                        onRollToChange(fromBn(raw).filter { it.isDigit() }.take(4))
                    },
                    placeholder = "সব",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    testTag = "admit_card_roll_to"
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        "অতিরিক্ত ফাঁকা প্রবেশপত্র",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (config.extraBlankCards > 0) {
                                onUpdateConfig(config.copy(extraBlankCards = config.extraBlankCards - 1))
                            }
                        },
                        enabled = config.extraBlankCards > 0,
                        modifier = Modifier.size(34.dp).testTag("admit_card_blank_minus")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "ফাঁকা প্রবেশপত্র কমান", modifier = Modifier.size(15.dp))
                    }
                    Text(
                        bn(config.extraBlankCards.toString()),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    IconButton(
                        onClick = {
                            if (config.extraBlankCards < 100) {
                                onUpdateConfig(config.copy(extraBlankCards = config.extraBlankCards + 1))
                            }
                        },
                        enabled = config.extraBlankCards < 100,
                        modifier = Modifier.size(34.dp).testTag("admit_card_blank_plus")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "ফাঁকা প্রবেশপত্র বাড়ান", modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdmitSignatureAndInfoTab(
    config: AdmitCardConfig,
    settings: Settings,
    signatureBitmap: Bitmap?,
    onUpdateConfig: (AdmitCardConfig) -> Unit,
    onCaptureFromCamera: () -> Unit = {},
    onPickFromGallery: () -> Unit,
    onPickFromFileManager: () -> Unit,
    onClearSignatureImage: () -> Unit,
    onOpenSignatureHub: () -> Unit = {}
) {
    var showClearSigConfirm by remember { mutableStateOf(false) }

    val sigSummary = buildString {
        append(if (signatureBitmap != null) "স্বাক্ষর যুক্ত" else "ফাঁকা স্বাক্ষর")
        append(" · ")
        append(if (config.showSignatureLine) "লাইন চালু" else "লাইন বন্ধ")
    }
    val titleSummary = "${termNameBn(config.term)} · ${config.badgeLabel.trim().ifBlank { "প্রবেশপত্র" }}"
    val schoolSummary = AdmitCardPlanner.resolvedSchoolName(config, settings)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // 1. Signature Image, Line, Manual Gaps & Signatory Title
        AdmitCollapsibleGroupCard(
            title = "প্রধান শিক্ষকের স্বাক্ষর ও গ্যাপ",
            summary = sigSummary,
            icon = Icons.Rounded.Draw,
            initiallyExpanded = true,
            testTag = "admit_grp_signature"
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (signatureBitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .background(Color.White, RoundedCornerShape(6.dp))
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = signatureBitmap.asImageBitmap(),
                                contentDescription = "প্রধান শিক্ষকের স্বাক্ষরের ছবি",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                            )
                        }
                    } else {
                        Text(
                            "স্বাক্ষরের ছবি যুক্ত নেই (ফাঁকা ঘর থাকবে)",
                            fontSize = 10.5.sp,
                            color = SlateMuted
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onCaptureFromCamera,
                            shape = RoundedCornerShape(7.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("admit_card_camera_btn")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("ক্যামেরা", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onPickFromGallery,
                            shape = RoundedCornerShape(7.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("admit_card_pick_gallery_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("গ্যালারি", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onPickFromFileManager,
                            shape = RoundedCornerShape(7.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("admit_card_pick_file_btn")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("ফাইল", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (signatureBitmap != null) {
                            OutlinedButton(
                                onClick = { showClearSigConfirm = true },
                                shape = RoundedCornerShape(7.dp),
                                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
                                modifier = Modifier.heightIn(min = 38.dp).testTag("admit_card_clear_sig_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "স্বাক্ষর মুছুন", tint = RoseDanger, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AdmitCompactTogglePill(
                    label = "স্বাক্ষরের উপরে লাইন",
                    checked = config.showSignatureLine,
                    onCheckedChange = { onUpdateConfig(config.copy(showSignatureLine = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "admit_card_sig_line_toggle"
                )
                if (signatureBitmap != null) {
                    AdmitCompactTogglePill(
                        label = "ছবি দেখাও",
                        checked = config.showSignatureImage,
                        onCheckedChange = { onUpdateConfig(config.copy(showSignatureImage = it)) },
                        modifier = Modifier.weight(0.85f),
                        testTag = "admit_card_show_sig_img_switch"
                    )
                    AdmitCompactPickerBox(
                        label = "ছবির সাইজ",
                        valueText = "${bn(String.format(Locale.US, "%.2g", config.safeSignatureScale))}×",
                        options = ADMIT_SIG_SCALE_OPTIONS,
                        selectedValue = config.safeSignatureScale,
                        optionLabel = { "${bn(String.format(Locale.US, "%.2g", it))}×" },
                        onSelect = { onUpdateConfig(config.copy(signatureScale = it)) },
                        modifier = Modifier.weight(0.85f),
                        testTag = "admit_card_sig_scale_picker"
                    )
                }
            }

            if (config.showSignatureLine || signatureBitmap != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (config.showSignatureLine) {
                            AdmitCompactSliderControl(
                                label = "লেখা → লাইন গ্যাপ",
                                value = config.safeSignatureLabelToLineGapPt,
                                defaultValue = 4.2f,
                                valueRange = 0f..24f,
                                onValueChange = { onUpdateConfig(config.copy(signatureLabelToLineGapPt = it)) },
                                sliderTestTag = "admit_sig_label_line_gap_slider",
                                resetTestTag = "admit_sig_label_line_gap_reset"
                            )
                        }
                        if (config.showSignatureLine && signatureBitmap != null) {
                            HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                        }
                        if (signatureBitmap != null || config.showSignatureLine) {
                            AdmitCompactSliderControl(
                                label = if (config.showSignatureLine) "লাইন → স্বাক্ষর গ্যাপ" else "লেখা → স্বাক্ষর গ্যাপ",
                                value = config.safeSignatureLineToImageGapPt,
                                defaultValue = 4.8f,
                                valueRange = 0f..24f,
                                onValueChange = { onUpdateConfig(config.copy(signatureLineToImageGapPt = it)) },
                                sliderTestTag = "admit_sig_line_img_gap_slider",
                                resetTestTag = "admit_sig_line_img_gap_reset"
                            )
                        }
                    }
                }
            }

            AdmitCompactTextInput(
                label = "স্বাক্ষর পদের নাম",
                value = config.headTeacherTitle,
                onValueChange = { onUpdateConfig(config.copy(headTeacherTitle = it)) },
                placeholder = "প্রধান শিক্ষকের স্বাক্ষর",
                testTag = "admit_card_sig_title_input"
            )
            OutlinedButton(
                onClick = onOpenSignatureHub,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admit_open_sig_hub_btn")
            ) {
                Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp), tint = TealPrimary)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "মূল সেটিংস (স্বাক্ষর হাব)-এ পরিবর্তন করুন",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 2. Term & Card/Exam Titles
        AdmitCollapsibleGroupCard(
            title = "মূল্যায়ন ও কার্ড শিরোনাম",
            summary = titleSummary,
            icon = Icons.Rounded.Badge,
            initiallyExpanded = false,
            testTag = "admit_grp_titles"
        ) {
            Text(
                "প্রান্তিক মূল্যায়ন",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = SlateMuted
            )
            AdmitSegmentedOptionBar(
                items = (1..3).map { it to termNameBn(it) },
                selected = config.term,
                onSelect = { onUpdateConfig(config.copy(term = it)) },
                tagPrefix = "admit_card_term"
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AdmitCompactTextInput(
                    label = "কার্ড শিরোনাম",
                    value = config.badgeLabel,
                    onValueChange = { onUpdateConfig(config.copy(badgeLabel = it)) },
                    placeholder = "প্রবেশপত্র",
                    modifier = Modifier.weight(0.85f),
                    testTag = "admit_card_badge_label_input"
                )
                AdmitCompactTextInput(
                    label = "পরীক্ষার শিরোনাম",
                    value = config.customExamTitle,
                    onValueChange = { onUpdateConfig(config.copy(customExamTitle = it)) },
                    placeholder = AdmitCardPlanner.resolvedExamTitle(config.copy(customExamTitle = ""), settings),
                    modifier = Modifier.weight(1.15f),
                    testTag = "admit_card_exam_title_input"
                )
            }
        }

        // 3. School Name & Address
        AdmitCollapsibleGroupCard(
            title = "বিদ্যালয়ের নাম ও ঠিকানা",
            summary = schoolSummary,
            icon = Icons.Rounded.School,
            initiallyExpanded = false,
            testTag = "admit_grp_school"
        ) {
            AdmitCompactSwitchRow(
                label = "বিদ্যালয়ের ঠিকানা দেখাও",
                checked = config.showSchoolAddress,
                onCheckedChange = { onUpdateConfig(config.copy(showSchoolAddress = it)) },
                testTag = "admit_card_opt_show_address"
            )
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.4f))
            AdmitCompactTextInput(
                label = "বিদ্যালয়ের নাম (ঐচ্ছিক)",
                value = config.customSchoolName,
                onValueChange = { onUpdateConfig(config.copy(customSchoolName = it)) },
                placeholder = settings.school.ifBlank { "বিদ্যালয়ের নাম" },
                testTag = "admit_card_school_name_input"
            )
            AdmitCompactTextInput(
                label = "বিদ্যালয়ের ঠিকানা (ঐচ্ছিক)",
                value = config.customSchoolAddress,
                onValueChange = { onUpdateConfig(config.copy(customSchoolAddress = it)) },
                enabled = config.showSchoolAddress,
                placeholder = settings.schoolAddress.ifBlank { "ঠিকানা" },
                testTag = "admit_card_school_addr_input"
            )
        }
    }

    if (showClearSigConfirm) {
        AlertDialog(
            onDismissRequest = { showClearSigConfirm = false },
            title = { Text("স্বাক্ষর মুছে ফেলবেন?", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
            text = {
                Text(
                    "সংরক্ষিত প্রধান শিক্ষকের স্বাক্ষরের ছবি মুছে ফেলা হবে। পরে আবার গ্যালারি বা ফাইল থেকে যুক্ত করতে পারবেন।",
                    fontSize = 13.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearSigConfirm = false
                        onClearSignatureImage()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_clear_sig_btn")
                ) {
                    Text("মুছে ফেলুন", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearSigConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        )
    }
}

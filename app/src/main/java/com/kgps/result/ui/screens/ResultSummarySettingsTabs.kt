package com.kgps.result.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BENGALI_PDF_FONT_LIST
import com.kgps.result.ENGLISH_PDF_FONT_LIST
import com.kgps.result.ResultSummaryColorMode
import com.kgps.result.ResultSummaryConfig
import com.kgps.result.ResultSummaryHeaderAsset
import com.kgps.result.ResultSummaryLogoColorMode
import com.kgps.result.ResultSummaryPadLineStyle
import com.kgps.result.ResultSummaryRateBase
import com.kgps.result.ResultSummaryRatePrecision
import com.kgps.result.ResultSummaryRemarkAlign
import com.kgps.result.TabulationNumeralMode
import com.kgps.result.bn
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MARGIN_MIN_IN = 0.20f
private const val MARGIN_MAX_IN = 1.60f
private const val MARGIN_STEP_IN = 0.05f

private val MARGIN_PRESETS = listOf(
    "কম ০.৩৫″" to 0.35f,
    "মাঝারি ০.৫৫″" to 0.55f,
    "বেশি ০.৮০″" to 0.80f
)

private fun stepMargin(current: Float, delta: Float): Float =
    (((current.coerceIn(MARGIN_MIN_IN, MARGIN_MAX_IN) + delta) * 100f).roundToInt() / 100f)
        .coerceIn(MARGIN_MIN_IN, MARGIN_MAX_IN)

private fun formatMarginInches(value: Float): String =
    "${bn(String.format(Locale.US, "%.2f", value.coerceIn(MARGIN_MIN_IN, MARGIN_MAX_IN)))}″"

@Composable
internal fun ResultSummaryFormatTab(
    config: ResultSummaryConfig,
    hasCustomSeal: Boolean,
    customSealPreview: Bitmap?,
    hasHubWatermark: Boolean,
    activeBnFontName: String,
    activeEnFontName: String,
    onUpdateConfig: (ResultSummaryConfig) -> Unit,
    onPickCustomSeal: () -> Unit,
    onClearCustomSeal: () -> Unit,
    onOpenSignatureHub: () -> Unit,
    onRequestReset: () -> Unit
) {
    val usesCustomSeal =
        (config.showLeftLogo && config.leftLogoAsset == ResultSummaryHeaderAsset.CUSTOM_SEAL) ||
            (config.showRightLogo && config.rightLogoAsset == ResultSummaryHeaderAsset.CUSTOM_SEAL)
    val usesHubWatermark =
        (config.showLeftLogo && config.leftLogoAsset == ResultSummaryHeaderAsset.HUB_WATERMARK) ||
            (config.showRightLogo && config.rightLogoAsset == ResultSummaryHeaderAsset.HUB_WATERMARK)
    val anyLogoVisible = config.showLeftLogo || config.showRightLogo

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Pad Header: Left Seal & Right Logo
        SummarySectionCard(
            title = "প্যাড হেডার: সিল ও লোগো",
            subtitle = "বামে সরকারি সিল ও ডানে DPE লোগো সম্পূর্ণ অফলাইনে সংযুক্ত আছে।"
        ) {
            SummarySegmentedRow(
                label = "সিল/লোগোর রঙ",
                options = ResultSummaryLogoColorMode.entries,
                selected = config.logoColorMode,
                optionLabel = { it.labelBn },
                onSelect = { onUpdateConfig(config.copy(logoColorMode = it)) },
                optionTestTag = { "result_summary_logo_color_${it.name.lowercase(Locale.US)}" }
            )

            SummarySwitchRow(
                title = "বামে সিল / লোগো দেখান",
                subtitle = if (config.showLeftLogo) config.leftLogoAsset.labelBn else "ডিফল্ট: সরকারি সিল",
                checked = config.showLeftLogo,
                onCheckedChange = { onUpdateConfig(config.copy(showLeftLogo = it)) },
                testTag = "result_summary_left_logo_switch"
            )
            if (config.showLeftLogo) {
                CompactOptionDropdown(
                    label = "বাম পাশের সিল / লোগো",
                    valueText = config.leftLogoAsset.labelBn,
                    options = ResultSummaryHeaderAsset.entries,
                    isSelected = { it == config.leftLogoAsset },
                    optionLabel = { it.labelBn },
                    onSelect = { onUpdateConfig(config.copy(leftLogoAsset = it)) },
                    testTag = "result_summary_left_logo_dropdown"
                )
            }

            SummarySwitchRow(
                title = "ডানে সিল / লোগো দেখান",
                subtitle = if (config.showRightLogo) config.rightLogoAsset.labelBn else "ডিফল্ট: DPE লোগো",
                checked = config.showRightLogo,
                onCheckedChange = { onUpdateConfig(config.copy(showRightLogo = it)) },
                testTag = "result_summary_right_logo_switch"
            )
            if (config.showRightLogo) {
                CompactOptionDropdown(
                    label = "ডান পাশের সিল / লোগো",
                    valueText = config.rightLogoAsset.labelBn,
                    options = ResultSummaryHeaderAsset.entries,
                    isSelected = { it == config.rightLogoAsset },
                    optionLabel = { it.labelBn },
                    onSelect = { onUpdateConfig(config.copy(rightLogoAsset = it)) },
                    testTag = "result_summary_right_logo_dropdown"
                )
            }

            if (usesCustomSeal) {
                CustomSealPickerCard(
                    hasCustomSeal = hasCustomSeal,
                    customSealPreview = customSealPreview,
                    onPickCustomSeal = onPickCustomSeal,
                    onClearCustomSeal = onClearCustomSeal
                )
            }

            if (usesHubWatermark && !hasHubWatermark) {
                Surface(
                    color = AmberBg,
                    border = BorderStroke(1.dp, AmberBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "স্বাক্ষর হাবে কোনো কাস্টম লোগো/জলছাপ সংরক্ষিত নেই।",
                            fontSize = 11.5.sp,
                            color = SlateText
                        )
                        OutlinedButton(
                            onClick = onOpenSignatureHub,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("স্বাক্ষর হাব খুলুন", fontSize = 12.sp)
                        }
                    }
                }
            }

            if (anyLogoVisible) {
                SummaryStepperRow(
                    label = "সিল / লোগোর আকার",
                    valueText = "${bn(config.safeLogoSizePt.roundToInt().toString())} pt",
                    onDecrement = { onUpdateConfig(config.copy(logoSizePt = (config.safeLogoSizePt - 4f).coerceAtLeast(32f))) },
                    onIncrement = { onUpdateConfig(config.copy(logoSizePt = (config.safeLogoSizePt + 4f).coerceAtMost(92f))) },
                    canDecrement = config.safeLogoSizePt > 32.5f,
                    canIncrement = config.safeLogoSizePt < 91.5f
                )
            }
        }

        // 2. Pad Black Divider & Gap
        SummarySectionCard(title = "প্যাডের নিচের কালো দাগ ও স্পেস") {
            SummarySwitchRow(
                title = "নাম ও ঠিকানার নিচে কালো দাগ",
                subtitle = "সরকারি প্যাডের মতো পূর্ণ-প্রস্থ কালো রেখা",
                checked = config.showPadDivider,
                onCheckedChange = { onUpdateConfig(config.copy(showPadDivider = it)) },
                testTag = "result_summary_pad_divider_switch"
            )
            if (config.showPadDivider) {
                CompactOptionDropdown(
                    label = "দাগের ধরন",
                    valueText = config.padDividerStyle.labelBn,
                    options = ResultSummaryPadLineStyle.entries,
                    isSelected = { it == config.padDividerStyle },
                    optionLabel = { it.labelBn },
                    onSelect = { onUpdateConfig(config.copy(padDividerStyle = it)) },
                    testTag = "result_summary_pad_style_dropdown"
                )
            }
            SummaryStepperRow(
                label = "দাগের পরের স্পেস (শিরোনামের আগে)",
                valueText = "${bn(config.safePadDividerGapBelowPt.roundToInt().toString())} pt",
                onDecrement = { onUpdateConfig(config.copy(padDividerGapBelowPt = (config.safePadDividerGapBelowPt - 4f).coerceAtLeast(4f))) },
                onIncrement = { onUpdateConfig(config.copy(padDividerGapBelowPt = (config.safePadDividerGapBelowPt + 4f).coerceAtMost(100f))) },
                canDecrement = config.safePadDividerGapBelowPt > 4.5f,
                canIncrement = config.safePadDividerGapBelowPt < 99.5f
            )
            SummarySwitchRow(
                title = "পরীক্ষার শিরোনামের নিচে অতিরিক্ত রেখা",
                checked = config.showTitleRule,
                onCheckedChange = { onUpdateConfig(config.copy(showTitleRule = it)) }
            )
        }

        // 3. Page Margins
        SummarySectionCard(title = "পৃষ্ঠার মার্জিন") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MARGIN_PRESETS.forEach { (label, preset) ->
                    val active =
                        abs(config.marginTopInches - preset) < 0.01f &&
                            abs(config.marginBottomInches - preset) < 0.01f &&
                            abs(config.marginLeftInches - preset) < 0.01f &&
                            abs(config.marginRightInches - preset) < 0.01f
                    Surface(
                        onClick = {
                            onUpdateConfig(
                                config.copy(
                                    linkMargins = true,
                                    marginTopInches = preset,
                                    marginBottomInches = preset,
                                    marginLeftInches = preset,
                                    marginRightInches = preset
                                )
                            )
                        },
                        color = if (active) TealPrimary else TealSoft.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, if (active) TealPrimary else SlateOutline),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else TealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            SummarySwitchRow(
                title = "সব দিকে সমান মার্জিন",
                checked = config.linkMargins,
                onCheckedChange = { linked ->
                    if (linked) {
                        val base = config.marginLeftInches.coerceIn(MARGIN_MIN_IN, MARGIN_MAX_IN)
                        onUpdateConfig(
                            config.copy(
                                linkMargins = true,
                                marginTopInches = base,
                                marginBottomInches = base,
                                marginLeftInches = base,
                                marginRightInches = base
                            )
                        )
                    } else {
                        onUpdateConfig(config.copy(linkMargins = false))
                    }
                },
                testTag = "result_summary_link_margins_switch"
            )

            if (config.linkMargins) {
                val base = config.marginLeftInches.coerceIn(MARGIN_MIN_IN, MARGIN_MAX_IN)
                SummaryStepperRow(
                    label = "সমান মার্জিন (সব দিক)",
                    valueText = formatMarginInches(base),
                    onDecrement = {
                        val next = stepMargin(base, -MARGIN_STEP_IN)
                        onUpdateConfig(
                            config.copy(
                                marginTopInches = next,
                                marginBottomInches = next,
                                marginLeftInches = next,
                                marginRightInches = next
                            )
                        )
                    },
                    onIncrement = {
                        val next = stepMargin(base, MARGIN_STEP_IN)
                        onUpdateConfig(
                            config.copy(
                                marginTopInches = next,
                                marginBottomInches = next,
                                marginLeftInches = next,
                                marginRightInches = next
                            )
                        )
                    },
                    canDecrement = base > MARGIN_MIN_IN + 0.005f,
                    canIncrement = base < MARGIN_MAX_IN - 0.005f
                )
            } else {
                MarginStepper("উপরের মার্জিন", config.marginTopInches) {
                    onUpdateConfig(config.copy(marginTopInches = it))
                }
                MarginStepper("নিচের মার্জিন", config.marginBottomInches) {
                    onUpdateConfig(config.copy(marginBottomInches = it))
                }
                MarginStepper("বাম মার্জিন", config.marginLeftInches) {
                    onUpdateConfig(config.copy(marginLeftInches = it))
                }
                MarginStepper("ডান মার্জিন", config.marginRightInches) {
                    onUpdateConfig(config.copy(marginRightInches = it))
                }
            }
        }

        // 4. Numerals, Rate Formula & Alignment
        SummarySectionCard(title = "সংখ্যা, হার ও অ্যালাইনমেন্ট") {
            CompactOptionDropdown(
                label = "সংখ্যার ধরন",
                valueText = config.numeralMode.labelBn,
                options = TabulationNumeralMode.entries,
                isSelected = { it == config.numeralMode },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateConfig(config.copy(numeralMode = it)) }
            )
            CompactOptionDropdown(
                label = "কৃতকার্যের হারের ভিত্তি",
                valueText = config.rateBase.labelBn,
                options = ResultSummaryRateBase.entries,
                isSelected = { it == config.rateBase },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateConfig(config.copy(rateBase = it)) }
            )
            CompactOptionDropdown(
                label = "শতাংশের দশমিক",
                valueText = config.ratePrecision.labelBn,
                options = ResultSummaryRatePrecision.entries,
                isSelected = { it == config.ratePrecision },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateConfig(config.copy(ratePrecision = it)) }
            )
            CompactOptionDropdown(
                label = "মন্তব্য কলাম অ্যালাইনমেন্ট",
                valueText = config.remarkAlign.labelBn,
                options = ResultSummaryRemarkAlign.entries,
                isSelected = { it == config.remarkAlign },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateConfig(config.copy(remarkAlign = it)) }
            )
            SummarySwitchRow(
                title = "এক অঙ্কে সামনে শূন্য (০৫, ০০)",
                subtitle = "চালু করলে ০–৯ সংখ্যা দুই অঙ্কে দেখাবে",
                checked = config.zeroPadTwoDigits,
                onCheckedChange = { onUpdateConfig(config.copy(zeroPadTwoDigits = it)) },
                testTag = "result_summary_zeropad_switch"
            )
            SummarySwitchRow(
                title = "মোট সারিতে কৃতকার্যের হার দেখান",
                checked = config.showTotalPassRate,
                onCheckedChange = { onUpdateConfig(config.copy(showTotalPassRate = it)) }
            )
        }

        // 5. Table, Color & Typography
        SummarySectionCard(title = "টেবিল, রঙ ও ফন্ট") {
            CompactOptionDropdown(
                label = "বাংলা ফন্ট",
                valueText = activeBnFontName,
                options = BENGALI_PDF_FONT_LIST,
                isSelected = { it.id == config.bnFontId || (config.bnFontId.isBlank() && it.labelBn.startsWith(activeBnFontName)) },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateConfig(config.copy(bnFontId = it.id)) }
            )
            CompactOptionDropdown(
                label = "ইংরেজি ফন্ট",
                valueText = activeEnFontName,
                options = ENGLISH_PDF_FONT_LIST,
                isSelected = { it.id == config.enFontId || (config.enFontId.isBlank() && it.labelBn.startsWith(activeEnFontName)) },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateConfig(config.copy(enFontId = it.id)) }
            )
            SummarySegmentedRow(
                label = "টেবিল ও লেখার রঙ",
                options = ResultSummaryColorMode.entries,
                selected = config.colorMode,
                optionLabel = { if (it == ResultSummaryColorMode.COLOR) "রঙিন" else "সাদা-কালো" },
                onSelect = { onUpdateConfig(config.copy(colorMode = it)) },
                optionTestTag = { "result_summary_page_color_${it.name.lowercase(Locale.US)}" }
            )
            SummaryStepperRow(
                label = "উপরের ফাঁকা জায়গা",
                valueText = "${bn(config.safeHeaderTopGapPt.roundToInt().toString())} pt",
                onDecrement = { onUpdateConfig(config.copy(headerTopGapPt = (config.safeHeaderTopGapPt - 6f).coerceAtLeast(0f))) },
                onIncrement = { onUpdateConfig(config.copy(headerTopGapPt = (config.safeHeaderTopGapPt + 6f).coerceAtMost(80f))) },
                canDecrement = config.safeHeaderTopGapPt > 0.5f,
                canIncrement = config.safeHeaderTopGapPt < 79.5f
            )
            SummaryStepperRow(
                label = "টেবিলের ফন্ট সাইজ",
                valueText = "${bn(String.format(Locale.US, "%.1f", config.safeTableFontPt))} pt",
                onDecrement = { onUpdateConfig(config.copy(tableFontPt = (config.safeTableFontPt - 0.5f).coerceAtLeast(8.0f))) },
                onIncrement = { onUpdateConfig(config.copy(tableFontPt = (config.safeTableFontPt + 0.5f).coerceAtMost(15.0f))) },
                canDecrement = config.safeTableFontPt > 8.1f,
                canIncrement = config.safeTableFontPt < 14.9f
            )
            SummaryStepperRow(
                label = "সারির উচ্চতা",
                valueText = "${bn(config.safeRowHeightPt.roundToInt().toString())} pt",
                onDecrement = { onUpdateConfig(config.copy(rowHeightPt = (config.safeRowHeightPt - 2f).coerceAtLeast(22f))) },
                onIncrement = { onUpdateConfig(config.copy(rowHeightPt = (config.safeRowHeightPt + 2f).coerceAtMost(64f))) },
                canDecrement = config.safeRowHeightPt > 22.5f,
                canIncrement = config.safeRowHeightPt < 63.5f
            )
            SummarySwitchRow(
                title = "হেডার ও মোট ঘরে হালকা শেড",
                checked = config.headerShading,
                onCheckedChange = { onUpdateConfig(config.copy(headerShading = it)) }
            )
            SummarySwitchRow(
                title = "সারিতে হালকা জেব্রা রঙ",
                checked = config.zebraStriping,
                onCheckedChange = { onUpdateConfig(config.copy(zebraStriping = it)) }
            )
        }

        OutlinedButton(
            onClick = onRequestReset,
            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("result_summary_reset_all_btn")
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("ডিফল্ট ফরমেট রিসেট করুন", color = RoseDanger, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
        }
    }
}

@Composable
private fun MarginStepper(label: String, value: Float, onChange: (Float) -> Unit) {
    val safe = value.coerceIn(MARGIN_MIN_IN, MARGIN_MAX_IN)
    SummaryStepperRow(
        label = label,
        valueText = formatMarginInches(safe),
        onDecrement = { onChange(stepMargin(safe, -MARGIN_STEP_IN)) },
        onIncrement = { onChange(stepMargin(safe, MARGIN_STEP_IN)) },
        canDecrement = safe > MARGIN_MIN_IN + 0.005f,
        canIncrement = safe < MARGIN_MAX_IN - 0.005f
    )
}

@Composable
private fun CustomSealPickerCard(
    hasCustomSeal: Boolean,
    customSealPreview: Bitmap?,
    onPickCustomSeal: () -> Unit,
    onClearCustomSeal: () -> Unit
) {
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(Color.White, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (customSealPreview != null && !customSealPreview.isRecycled) {
                        Image(
                            bitmap = customSealPreview.asImageBitmap(),
                            contentDescription = "বিদ্যালয়ের সিল প্রিভিউ",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(50.dp)
                        )
                    } else {
                        Icon(
                            Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = SlateMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (hasCustomSeal) "নিজস্ব সিল সংরক্ষিত আছে" else "কোনো সিল যোগ করা হয়নি",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = if (hasCustomSeal) EmeraldGrade else SlateText
                    )
                    Text(
                        text = "সাদা ব্যাকগ্রাউন্ডের ছবি দিলে স্বয়ংক্রিয়ভাবে পরিষ্কার হয়ে অফলাইনে সেভ হবে।",
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPickCustomSeal,
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("result_summary_pick_seal_btn")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (hasCustomSeal) "সিল পরিবর্তন করুন" else "গ্যালারি থেকে সিল নিন",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasCustomSeal) {
                    OutlinedButton(
                        onClick = onClearCustomSeal,
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("result_summary_clear_seal_btn")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "সিল মুছুন",
                            tint = RoseDanger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SummarySectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TealDark
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                }
            }
            content()
        }
    }
}

@Composable
internal fun <T> SummarySegmentedRow(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    optionTestTag: (T) -> String? = { null }
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = SlateText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val tag = optionTestTag(option)
                Surface(
                    onClick = { onSelect(option) },
                    color = if (isSelected) TealPrimary else TealSoft.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, if (isSelected) TealPrimary else SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .let { mod -> if (!tag.isNullOrBlank()) mod.testTag(tag) else mod }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = optionLabel(option),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TealDark,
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
internal fun SummarySwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .let { mod -> if (!testTag.isNullOrBlank()) mod.testTag(testTag) else mod }
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = SlateText
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    color = SlateMuted
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
internal fun SummaryStepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean,
    canIncrement: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = SlateText,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            color = TealSoft.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDecrement,
                    enabled = canDecrement
                ) {
                    Icon(
                        Icons.Rounded.Remove,
                        contentDescription = "$label কমান",
                        tint = if (canDecrement) TealDark else SlateMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = valueText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(
                    onClick = onIncrement,
                    enabled = canIncrement
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "$label বাড়ান",
                        tint = if (canIncrement) TealDark else SlateMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

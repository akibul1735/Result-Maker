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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.kgps.result.ResultSummaryLogoMode
import com.kgps.result.ResultSummaryLogoPosition
import com.kgps.result.ResultSummaryPlanner
import com.kgps.result.ResultSummaryRateBase
import com.kgps.result.ResultSummaryRatePrecision
import com.kgps.result.ResultSummaryRemarkAlign
import com.kgps.result.ResultSummarySignatureMode
import com.kgps.result.TabulationNumeralMode
import com.kgps.result.bn
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Offline School Seal / Logo
        SummarySectionCard(
            title = "বিদ্যালয় সিল / লোগো (অফলাইন)",
            subtitle = "সব ছবি ও সিল সম্পূর্ণ অফলাইনে ডিভাইসে সংরক্ষিত থাকে।"
        ) {
            CompactOptionDropdown(
                label = "সিল / লোগো ধরন",
                valueText = config.logoMode.labelBn,
                options = ResultSummaryLogoMode.entries,
                isSelected = { it == config.logoMode },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateConfig(config.copy(logoMode = it)) },
                testTag = "result_summary_logo_mode_dropdown"
            )

            if (config.logoMode == ResultSummaryLogoMode.CUSTOM_SEAL) {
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

            if (config.logoMode == ResultSummaryLogoMode.HUB_WATERMARK && !hasHubWatermark) {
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

            if (config.logoMode != ResultSummaryLogoMode.NONE) {
                CompactOptionDropdown(
                    label = "সিল / লোগোর অবস্থান",
                    valueText = config.logoPosition.labelBn,
                    options = ResultSummaryLogoPosition.entries,
                    isSelected = { it == config.logoPosition },
                    optionLabel = { it.labelBn },
                    onSelect = { onUpdateConfig(config.copy(logoPosition = it)) },
                    testTag = "result_summary_logo_pos_dropdown"
                )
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

        // 2. Numerals, Rate Formula & Alignment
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

        // 3. Page, Table & Typography
        SummarySectionCard(title = "পৃষ্ঠা, টেবিল ও ফন্ট") {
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
            CompactOptionDropdown(
                label = "প্রিন্ট রঙের ধরন",
                valueText = config.colorMode.labelBn,
                options = ResultSummaryColorMode.entries,
                isSelected = { it == config.colorMode },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateConfig(config.copy(colorMode = it)) }
            )

            SummaryStepperRow(
                label = "পৃষ্ঠার মার্জিন",
                valueText = "${bn(String.format(Locale.US, "%.2f", config.marginInches.coerceIn(0.25f, 1.0f)))}″",
                onDecrement = { onUpdateConfig(config.copy(marginInches = (config.marginInches - 0.05f).coerceAtLeast(0.25f))) },
                onIncrement = { onUpdateConfig(config.copy(marginInches = (config.marginInches + 0.05f).coerceAtMost(1.0f))) },
                canDecrement = config.marginInches > 0.26f,
                canIncrement = config.marginInches < 0.99f
            )
            SummaryStepperRow(
                label = "উপরের ফাঁকা জায়গা",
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
            SummarySwitchRow(
                title = "শিরোনামের নিচে দ্বৈত রেখা",
                checked = config.showTitleRule,
                onCheckedChange = { onUpdateConfig(config.copy(showTitleRule = it)) }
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
internal fun ResultSummarySignatureTab(
    config: ResultSummaryConfig,
    hasHeadSignature: Boolean,
    headSignaturePreview: Bitmap?,
    defaultStampText: String,
    onUpdateConfig: (ResultSummaryConfig) -> Unit,
    onOpenSignatureHub: () -> Unit
) {
    val todayFormatted = remember(config.numeralMode) {
        val raw = SimpleDateFormat("dd/MM/yy", Locale.US).format(Date())
        ResultSummaryPlanner.formatDigits(raw, config.numeralMode)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SummarySectionCard(title = "স্বাক্ষর সেটিংস") {
            SummarySwitchRow(
                title = "স্বাক্ষর অংশ দেখান",
                subtitle = "বন্ধ করলে পুরো স্বাক্ষর ও সিল-লেখা ব্লক লুকানো থাকবে",
                checked = config.showSignatureBlock,
                onCheckedChange = { onUpdateConfig(config.copy(showSignatureBlock = it)) },
                testTag = "result_summary_sig_toggle"
            )

            if (config.showSignatureBlock) {
                CompactOptionDropdown(
                    label = "স্বাক্ষরের ধরন",
                    valueText = config.signatureMode.labelBn,
                    options = ResultSummarySignatureMode.entries,
                    isSelected = { it == config.signatureMode },
                    optionLabel = { it.labelBn },
                    onSelect = { onUpdateConfig(config.copy(signatureMode = it)) },
                    testTag = "result_summary_sig_mode_dropdown"
                )

                if (config.signatureMode == ResultSummarySignatureMode.IMAGE_AND_TITLE) {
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
                                        .size(width = 86.dp, height = 40.dp)
                                        .background(Color.White, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (headSignaturePreview != null && !headSignaturePreview.isRecycled) {
                                        Image(
                                            bitmap = headSignaturePreview.asImageBitmap(),
                                            contentDescription = "প্রধান শিক্ষকের স্বাক্ষর",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(34.dp)
                                                .padding(horizontal = 4.dp)
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Draw, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Surface(
                                        color = if (hasHeadSignature) EmeraldSoft else AmberBg,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = if (hasHeadSignature) "স্বাক্ষর প্রস্তুত" else "স্বাক্ষর যোগ নেই",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (hasHeadSignature) EmeraldGrade else AmberNotice,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "কেন্দ্রীয় স্বাক্ষর হাব থেকে স্বাক্ষর নেওয়া হচ্ছে।",
                                        fontSize = 10.5.sp,
                                        color = SlateMuted
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenSignatureHub,
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("result_summary_open_sig_hub_btn")
                            ) {
                                Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (hasHeadSignature) "স্বাক্ষর হাব থেকে পরিবর্তন করুন" else "স্বাক্ষর হাব থেকে স্বাক্ষর যোগ করুন",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    SummaryStepperRow(
                        label = "স্বাক্ষরের আকার",
                        valueText = "${bn((config.safeSignatureScale * 100f).roundToInt().toString())}%",
                        onDecrement = { onUpdateConfig(config.copy(signatureScale = (config.safeSignatureScale - 0.10f).coerceAtLeast(0.55f))) },
                        onIncrement = { onUpdateConfig(config.copy(signatureScale = (config.safeSignatureScale + 0.10f).coerceAtMost(1.80f))) },
                        canDecrement = config.safeSignatureScale > 0.58f,
                        canIncrement = config.safeSignatureScale < 1.78f
                    )
                }

                OutlinedTextField(
                    value = config.signatureTitle,
                    onValueChange = { onUpdateConfig(config.copy(signatureTitle = it)) },
                    label = { Text("স্বাক্ষর শিরোনাম", fontSize = 11.5.sp) },
                    placeholder = { Text("প্রধান শিক্ষকের স্বাক্ষর", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("result_summary_sig_title_input")
                )

                SummarySwitchRow(
                    title = "স্বাক্ষরের উপরে রেখা দেখান",
                    checked = config.showSignatureLine,
                    onCheckedChange = { onUpdateConfig(config.copy(showSignatureLine = it)) }
                )

                SummarySwitchRow(
                    title = "স্বাক্ষরের সাথে তারিখ দেখান",
                    checked = config.showSignatureDate,
                    onCheckedChange = { checked ->
                        val nextDate = if (checked && config.signatureDateText.isBlank()) todayFormatted else config.signatureDateText
                        onUpdateConfig(config.copy(showSignatureDate = checked, signatureDateText = nextDate))
                    },
                    testTag = "result_summary_sig_date_switch"
                )

                if (config.showSignatureDate) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = config.signatureDateText,
                            onValueChange = { onUpdateConfig(config.copy(signatureDateText = it)) },
                            label = { Text("তারিখ (যেমন: ২৮/১২/২৫)", fontSize = 11.5.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("result_summary_sig_date_input")
                        )
                        OutlinedButton(
                            onClick = { onUpdateConfig(config.copy(signatureDateText = todayFormatted)) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("আজ", fontSize = 12.sp)
                        }
                    }
                }

                SummaryStepperRow(
                    label = "টেবিল থেকে নিচের দূরত্ব",
                    valueText = "${bn(config.safeSignatureTopGapPt.roundToInt().toString())} pt",
                    onDecrement = { onUpdateConfig(config.copy(signatureTopGapPt = (config.safeSignatureTopGapPt - 8f).coerceAtLeast(28f))) },
                    onIncrement = { onUpdateConfig(config.copy(signatureTopGapPt = (config.safeSignatureTopGapPt + 8f).coerceAtMost(220f))) },
                    canDecrement = config.safeSignatureTopGapPt > 30f,
                    canIncrement = config.safeSignatureTopGapPt < 218f
                )
            }
        }

        if (config.showSignatureBlock) {
            SummarySectionCard(
                title = "নিচের নাম ও পদবি সিল-ব্লক",
                subtitle = "শিরোনামের নিচে প্রধান শিক্ষকের নাম, পদবি ও বিদ্যালয়ের ঠিকানা (প্রতি লাইনে একটি)।"
            ) {
                SummarySwitchRow(
                    title = "নাম ও পদবি ব্লক দেখান",
                    checked = config.showStampBlock,
                    onCheckedChange = { onUpdateConfig(config.copy(showStampBlock = it)) },
                    testTag = "result_summary_stamp_switch"
                )
                if (config.showStampBlock) {
                    OutlinedTextField(
                        value = config.stampLinesText,
                        onValueChange = { onUpdateConfig(config.copy(stampLinesText = it)) },
                        label = { Text("সিল-ব্লকের লেখা (ফাঁকা = অটো)", fontSize = 11.5.sp) },
                        placeholder = { Text(defaultStampText, fontSize = 11.5.sp) },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("result_summary_stamp_input")
                    )
                    if (config.stampLinesText.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onUpdateConfig(config.copy(stampLinesText = "")) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("অটো নাম ও ঠিকানা ব্যবহার করুন", fontSize = 12.sp)
                        }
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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

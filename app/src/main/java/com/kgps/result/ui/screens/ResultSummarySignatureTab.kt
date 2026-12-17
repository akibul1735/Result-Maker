package com.kgps.result.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ResultSummaryConfig
import com.kgps.result.ResultSummaryPlanner
import com.kgps.result.bn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun ResultSummarySignatureTab(
    config: ResultSummaryConfig,
    hasHeadSignature: Boolean,
    headSignaturePreview: Bitmap?,
    defaultHeadName: String,
    defaultHeadTitle: String,
    defaultSchoolName: String,
    defaultSchoolAddress: String,
    onUpdateConfig: (ResultSummaryConfig) -> Unit,
    onOpenSignatureHub: () -> Unit
) {
    val todayFormatted = remember(config.numeralMode) {
        val raw = SimpleDateFormat("dd/MM/yy", Locale.US).format(Date())
        ResultSummaryPlanner.formatDigits(raw, config.numeralMode)
    }
    val hasAnyStampOverride = config.stampNameOverride.isNotBlank() ||
        config.stampDesignationOverride.isNotBlank() ||
        config.stampSchoolOverride.isNotBlank() ||
        config.stampAddressOverride.isNotBlank()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SummarySectionCard(title = "স্বাক্ষর অংশ (প্রতিটি অংশ অন/অফ)") {
            SummarySwitchRow(
                title = "পুরো স্বাক্ষর অংশ দেখান",
                subtitle = "বন্ধ করলে নিচের পুরো স্বাক্ষর ও সিল-ব্লক লুকানো থাকবে",
                checked = config.showSignatureBlock,
                onCheckedChange = { onUpdateConfig(config.copy(showSignatureBlock = it)) },
                testTag = "result_summary_sig_toggle"
            )

            if (config.showSignatureBlock) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))

                SummarySwitchRow(
                    title = "স্বাক্ষরের ছবি দেখান",
                    subtitle = if (hasHeadSignature) "স্বাক্ষর হাব থেকে যুক্ত আছে" else "স্বাক্ষর হাব থেকে ছবি যোগ করুন",
                    checked = config.showSignatureImage,
                    onCheckedChange = { onUpdateConfig(config.copy(showSignatureImage = it)) },
                    testTag = "result_summary_sig_image_switch"
                )
                if (config.showSignatureImage) {
                    SignatureHubPreviewCard(
                        hasHeadSignature = hasHeadSignature,
                        headSignaturePreview = headSignaturePreview,
                        onOpenSignatureHub = onOpenSignatureHub
                    )
                    SummaryStepperRow(
                        label = "স্বাক্ষরের আকার",
                        valueText = "${bn((config.safeSignatureScale * 100f).roundToInt().toString())}%",
                        onDecrement = { onUpdateConfig(config.copy(signatureScale = (config.safeSignatureScale - 0.10f).coerceAtLeast(0.55f))) },
                        onIncrement = { onUpdateConfig(config.copy(signatureScale = (config.safeSignatureScale + 0.10f).coerceAtMost(1.80f))) },
                        canDecrement = config.safeSignatureScale > 0.58f,
                        canIncrement = config.safeSignatureScale < 1.78f
                    )
                }

                SummarySwitchRow(
                    title = "তারিখ দেখান",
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
                            modifier = Modifier
                                .weight(1f)
                                .testTag("result_summary_sig_date_input")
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

                SummarySwitchRow(
                    title = "স্বাক্ষরের রেখা দেখান",
                    checked = config.showSignatureLine,
                    onCheckedChange = { onUpdateConfig(config.copy(showSignatureLine = it)) },
                    testTag = "result_summary_sig_line_switch"
                )

                SummarySwitchRow(
                    title = "স্বাক্ষর শিরোনাম দেখান",
                    checked = config.showSignatureTitle,
                    onCheckedChange = { onUpdateConfig(config.copy(showSignatureTitle = it)) },
                    testTag = "result_summary_sig_title_switch"
                )
                if (config.showSignatureTitle) {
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
                }

                SummaryStepperRow(
                    label = "টেবিল থেকে নিচের দূরত্ব",
                    valueText = "${bn(config.safeSignatureTopGapPt.roundToInt().toString())} pt",
                    onDecrement = { onUpdateConfig(config.copy(signatureTopGapPt = (config.safeSignatureTopGapPt - 8f).coerceAtLeast(24f))) },
                    onIncrement = { onUpdateConfig(config.copy(signatureTopGapPt = (config.safeSignatureTopGapPt + 8f).coerceAtMost(220f))) },
                    canDecrement = config.safeSignatureTopGapPt > 26f,
                    canIncrement = config.safeSignatureTopGapPt < 218f
                )
            }
        }

        if (config.showSignatureBlock) {
            SummarySectionCard(
                title = "নিচের নাম ও পদবি সিল-ব্লক",
                subtitle = "প্রতিটি লাইন আলাদাভাবে চালু/বন্ধ করা যাবে; ফাঁকা রাখলে অটো মান বসবে।"
            ) {
                SummarySwitchRow(
                    title = "নাম ও পদবি ব্লক দেখান",
                    checked = config.showStampBlock,
                    onCheckedChange = { onUpdateConfig(config.copy(showStampBlock = it)) },
                    testTag = "result_summary_stamp_switch"
                )

                if (config.showStampBlock) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))

                    StampLineToggleField(
                        title = "নাম",
                        checked = config.showStampName,
                        overrideText = config.stampNameOverride,
                        defaultText = defaultHeadName,
                        placeholder = defaultHeadName.ifBlank { "যেমন: শাহনাজ পারভীন" },
                        switchTag = "result_summary_stamp_name_switch",
                        inputTag = "result_summary_stamp_name_input",
                        onCheckedChange = { onUpdateConfig(config.copy(showStampName = it)) },
                        onOverrideChange = { onUpdateConfig(config.copy(stampNameOverride = it)) }
                    )
                    StampLineToggleField(
                        title = "পদবি",
                        checked = config.showStampDesignation,
                        overrideText = config.stampDesignationOverride,
                        defaultText = defaultHeadTitle.ifBlank { "প্রধান শিক্ষক" },
                        placeholder = defaultHeadTitle.ifBlank { "প্রধান শিক্ষক" },
                        switchTag = "result_summary_stamp_desig_switch",
                        inputTag = "result_summary_stamp_desig_input",
                        onCheckedChange = { onUpdateConfig(config.copy(showStampDesignation = it)) },
                        onOverrideChange = { onUpdateConfig(config.copy(stampDesignationOverride = it)) }
                    )
                    StampLineToggleField(
                        title = "বিদ্যালয়ের নাম",
                        checked = config.showStampSchool,
                        overrideText = config.stampSchoolOverride,
                        defaultText = defaultSchoolName,
                        placeholder = defaultSchoolName.ifBlank { "বিদ্যালয়ের নাম লিখুন" },
                        switchTag = "result_summary_stamp_school_switch",
                        inputTag = "result_summary_stamp_school_input",
                        onCheckedChange = { onUpdateConfig(config.copy(showStampSchool = it)) },
                        onOverrideChange = { onUpdateConfig(config.copy(stampSchoolOverride = it)) }
                    )
                    StampLineToggleField(
                        title = "ঠিকানা",
                        checked = config.showStampAddress,
                        overrideText = config.stampAddressOverride,
                        defaultText = defaultSchoolAddress,
                        placeholder = defaultSchoolAddress.ifBlank { "বিদ্যালয়ের ঠিকানা লিখুন" },
                        switchTag = "result_summary_stamp_addr_switch",
                        inputTag = "result_summary_stamp_addr_input",
                        onCheckedChange = { onUpdateConfig(config.copy(showStampAddress = it)) },
                        onOverrideChange = { onUpdateConfig(config.copy(stampAddressOverride = it)) }
                    )

                    if (hasAnyStampOverride) {
                        OutlinedButton(
                            onClick = {
                                onUpdateConfig(
                                    config.copy(
                                        stampNameOverride = "",
                                        stampDesignationOverride = "",
                                        stampSchoolOverride = "",
                                        stampAddressOverride = ""
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("result_summary_stamp_reset_btn")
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
private fun StampLineToggleField(
    title: String,
    checked: Boolean,
    overrideText: String,
    defaultText: String,
    placeholder: String,
    switchTag: String,
    inputTag: String,
    onCheckedChange: (Boolean) -> Unit,
    onOverrideChange: (String) -> Unit
) {
    val subtitle = when {
        !checked -> "লুকানো আছে"
        overrideText.isNotBlank() -> overrideText.trim()
        defaultText.isNotBlank() -> "অটো: ${defaultText.trim()}"
        else -> "অটো মান নেই — চাইলে নিচে লিখুন"
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SummarySwitchRow(
            title = title,
            subtitle = subtitle,
            checked = checked,
            onCheckedChange = onCheckedChange,
            testTag = switchTag
        )
        if (checked) {
            OutlinedTextField(
                value = overrideText,
                onValueChange = onOverrideChange,
                label = { Text("$title (ফাঁকা = অটো)", fontSize = 11.5.sp) },
                placeholder = { Text(placeholder, fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(inputTag)
            )
        }
    }
}

@Composable
private fun SignatureHubPreviewCard(
    hasHeadSignature: Boolean,
    headSignaturePreview: Bitmap?,
    onOpenSignatureHub: () -> Unit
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
}

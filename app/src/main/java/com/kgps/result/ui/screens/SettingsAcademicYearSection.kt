@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AcademicYearEngine
import com.kgps.result.MultiYearWorkspaceState
import com.kgps.result.bn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

@Composable
fun SettingsAcademicYearCard(
    viewedYear: String,
    multiYearState: MultiYearWorkspaceState,
    isAdmin: Boolean,
    isViewingArchivedYear: Boolean,
    isYearEditLocked: Boolean,
    onSelectAcademicYear: (String) -> Unit,
    onRequestUnlockYear: () -> Unit,
    onRelockYear: () -> Unit,
    onOpenSwitchYearSetup: () -> Unit,
    onOpenPromotionWizard: () -> Unit
) {
    val activeYearLabel = remember(multiYearState.currentAcademicYear, viewedYear) {
        multiYearState.currentAcademicYear.ifBlank { viewedYear }.ifBlank { "২০২৬" }
    }
    val availableYears = remember(multiYearState, activeYearLabel, viewedYear) {
        val ordered = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        fun addUnique(raw: String) {
            val clean = raw.trim()
            if (clean.isEmpty()) return
            val key = AcademicYearEngine.canonicalYearKey(clean).lowercase()
            if (key.isNotEmpty() && seen.add(key)) ordered.add(clean)
        }
        addUnique(activeYearLabel)
        multiYearState.sessions
            .sortedByDescending {
                AcademicYearEngine.canonicalYearKey(it.year).filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0
            }
            .forEach { addUnique(it.year) }
        addUnique(viewedYear)
        ordered
    }

    Surface(
        color = if (isViewingArchivedYear) AmberBg else TealSoft,
        border = BorderStroke(
            1.dp,
            if (isViewingArchivedYear) AmberBorder else TealPrimary.copy(alpha = 0.28f)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_academic_year_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isViewingArchivedYear) {
                        if (isYearEditLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen
                    } else Icons.Rounded.History,
                    contentDescription = null,
                    tint = if (isViewingArchivedYear) AmberNotice else TealDark,
                    modifier = Modifier.size(18.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "শিক্ষাবর্ষ ব্যবস্থাপনা ও প্রমোশন",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isViewingArchivedYear) AmberNotice else TealDark
                    )
                    Text(
                        text = "বর্তমান সক্রিয়: ${bn(activeYearLabel)} · এখন দেখছেন: ${bn(viewedYear)}",
                        fontSize = 11.sp,
                        color = SlateText
                    )
                }
                Surface(
                    color = when {
                        !isViewingArchivedYear -> EmeraldSoft
                        isYearEditLocked -> AmberBg
                        else -> RoseBg
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            !isViewingArchivedYear -> EmeraldGrade.copy(alpha = 0.4f)
                            isYearEditLocked -> AmberBorder
                            else -> RoseDanger.copy(alpha = 0.45f)
                        }
                    ),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = when {
                            !isViewingArchivedYear -> "সক্রিয়"
                            isYearEditLocked -> "আর্কাইভ (লকড)"
                            else -> "সাময়িক আনলক"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            !isViewingArchivedYear -> EmeraldGrade
                            isYearEditLocked -> AmberNotice
                            else -> RoseDanger
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "পুরোনো শিক্ষাবর্ষ দেখতে নিচের বছরে ট্যাপ করুন (নিরাপত্তার জন্য আর্কাইভ বছর লকড থাকে)।",
                fontSize = 10.5.sp,
                color = SlateMuted
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                availableYears.forEach { yr ->
                    val selected = AcademicYearEngine.isSameYear(yr, viewedYear)
                    val isCur = AcademicYearEngine.isSameYear(yr, activeYearLabel)
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectAcademicYear(yr) },
                        label = {
                            Text(
                                text = if (isCur) "${bn(yr)} (চলমান)" else bn(yr),
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(selected),
                        modifier = Modifier.testTag("settings_year_chip_${AcademicYearEngine.canonicalYearKey(yr)}")
                    )
                }
            }

            if (isViewingArchivedYear) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isYearEditLocked) {
                        Button(
                            onClick = onRequestUnlockYear,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberNotice,
                                contentColor = com.kgps.result.ui.theme.OnSoftAccentContent
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_unlock_archived_year_btn")
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(5.dp))
                            Text("২-স্তরের আনলক", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onRelockYear,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, AmberNotice),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_relock_archived_year_btn")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(5.dp))
                            Text("আবার লক করুন", fontSize = 11.5.sp, color = AmberNotice, fontWeight = FontWeight.Bold)
                        }
                    }
                    FilledTonalButton(
                        onClick = { onSelectAcademicYear(activeYearLabel) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_back_to_active_year_btn")
                    ) {
                        Text("চলমান বছরে ফিরুন", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else if (isAdmin) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenSwitchYearSetup,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_switch_archive_year_btn")
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("বছর পরিবর্তন", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                    }
                    Button(
                        onClick = onOpenPromotionWizard,
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_promotion_wizard_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("১-ক্লিক প্রমোশন", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SwitchActiveAcademicYearSetupDialog(
    sourceActiveYear: String,
    multiYearState: MultiYearWorkspaceState,
    onDismiss: () -> Unit,
    onProceedToConfirmArchive: (targetNewYear: String, carryStudents: Boolean) -> Unit
) {
    var targetYearInput by remember(sourceActiveYear) {
        mutableStateOf(AcademicYearEngine.suggestNextAcademicYear(sourceActiveYear))
    }
    var carryStudentsChecked by remember { mutableStateOf(false) }
    val isSameAsCurrent = AcademicYearEngine.isSameYear(targetYearInput, sourceActiveYear)
    val canProceedSwitch = targetYearInput.trim().isNotBlank() && !isSameAsCurrent
    val otherExistingYears = remember(multiYearState.sessions, sourceActiveYear) {
        multiYearState.sessions
            .map { it.year }
            .filter { !AcademicYearEngine.isSameYear(it, sourceActiveYear) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "সক্রিয় শিক্ষাবর্ষ পরিবর্তন ও আর্কাইভ",
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "বর্তমান শিক্ষাবর্ষ (${bn(sourceActiveYear)}) আর্কাইভ করে নতুন কোন শিক্ষাবর্ষ সক্রিয় করতে চান তা লিখুন বা নির্বাচন করুন:",
                    fontSize = 12.sp,
                    color = SlateText
                )
                if (otherExistingYears.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        otherExistingYears.forEach { yr ->
                            val selected = AcademicYearEngine.isSameYear(targetYearInput, yr)
                            FilterChip(
                                selected = selected,
                                onClick = { targetYearInput = yr },
                                label = { Text(bn(yr), fontSize = 11.sp) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected)
                            )
                        }
                    }
                }
                ChromeTextField(
                    value = targetYearInput,
                    onValueChange = { targetYearInput = it },
                    label = { Text("নতুন সক্রিয় শিক্ষাবর্ষ (যেমন: ২০২৭)") },
                    singleLine = true,
                    isError = isSameAsCurrent || targetYearInput.isBlank(),
                    supportingText = if (isSameAsCurrent) {
                        { Text("বর্তমান সক্রিয় শিক্ষাবর্ষ থেকে ভিন্ন বছর দিন", color = RoseDanger) }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_switch_target_year_input")
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { carryStudentsChecked = !carryStudentsChecked }
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Checkbox(
                            checked = carryStudentsChecked,
                            onCheckedChange = { carryStudentsChecked = it }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                "বর্তমান শিক্ষার্থী তালিকা সাথে নিন",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText
                            )
                            Text(
                                "শ্রেণি ও রোল অপরিবর্তিত থাকবে, তবে নম্বর/উপস্থিতি পরিষ্কার থাকবে (শ্রেণি উন্নীতের জন্য ১-ক্লিক প্রমোশন ব্যবহার করুন)।",
                                fontSize = 10.5.sp,
                                color = SlateMuted
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onProceedToConfirmArchive(targetYearInput.trim(), carryStudentsChecked) },
                enabled = canProceedSwitch,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("settings_switch_year_next_btn")
            ) {
                Text("পরবর্তী ধাপ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

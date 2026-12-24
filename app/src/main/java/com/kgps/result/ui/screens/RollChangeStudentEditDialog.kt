package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.RollAssignmentPlanner
import com.kgps.result.RollChangeDraftRow
import com.kgps.result.RollChangeStatus
import com.kgps.result.Settings
import com.kgps.result.activeClassIds
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.fromBn
import com.kgps.result.ui.components.BengaliDateTextField
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RollChangeStudentEditDialog(
    row: RollChangeDraftRow,
    settings: Settings,
    onDismiss: () -> Unit,
    onApply: (
        status: RollChangeStatus,
        targetCls: Int?,
        manualRoll: Int?,
        repeaterSerial: Int,
        admissionDate: String,
        note: String
    ) -> Unit
) {
    val activeClasses = remember(settings.customClasses) { activeClassIds(settings) }
    var status by remember(row.student.id) { mutableStateOf(row.status) }
    var targetCls by remember(row.student.id) { mutableStateOf(row.targetCls) }
    var rollText by remember(row.student.id) {
        mutableStateOf(
            if (row.status.assignsNewActiveRoll && row.effectiveRoll > 0) row.effectiveRoll.toString()
            else ""
        )
    }
    var serialText by remember(row.student.id) {
        mutableStateOf(if (row.repeaterSerial in 1..9998) row.repeaterSerial.toString() else "")
    }
    var admDate by remember(row.student.id) { mutableStateOf(row.admissionDate) }
    var note by remember(row.student.id) { mutableStateOf(row.note) }
    var classDropdownOpen by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 460.dp)
                .testTag("roll_student_edit_dialog"),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(color = TealSoft, shape = RoundedCornerShape(9.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.padding(7.dp).size(18.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = row.student.name.ifBlank { "শিক্ষার্থী" },
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "বর্তমান: ${if (row.sourceCls > 0) classNameBn(row.sourceCls, settings) else "অনির্ধারিত"} · রোল ${if (row.student.roll > 0) bn(row.student.roll.toString()) else "—"}",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                    }
                }

                HorizontalDivider(color = SlateOutline)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "অবস্থা নির্বাচন করুন",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RollChangeStatus.entries.forEach { stOption ->
                            val selected = status == stOption
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    status = stOption
                                    targetCls = RollAssignmentPlanner.defaultTargetClassForStatus(
                                        row.sourceCls,
                                        stOption,
                                        settings
                                    )
                                },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("roll_edit_status_${stOption.code}"),
                                label = {
                                    Text(
                                        text = stOption.labelBn,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }

                    if (status.assignsNewActiveRoll) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val targetLabel = when {
                                targetCls == null && status == RollChangeStatus.PROMOTED && row.sourceCls == 5 ->
                                    "প্রাক্তন (৫ম শ্রেণি সমাপ্ত)"
                                targetCls != null && targetCls!! > 0 ->
                                    "${classNameBn(targetCls!!, settings)} শ্রেণি"
                                else -> "শ্রেণি নির্বাচন করুন"
                            }
                            OutlinedButton(
                                onClick = { classDropdownOpen = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SlateOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("roll_edit_target_class_btn")
                            ) {
                                Text(
                                    text = "পরবর্তী শ্রেণি: $targetLabel",
                                    color = SlateText,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = SlateMuted)
                            }
                            DropdownMenu(
                                expanded = classDropdownOpen,
                                onDismissRequest = { classDropdownOpen = false }
                            ) {
                                activeClasses.forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text("${classNameBn(c, settings)} শ্রেণি") },
                                        onClick = {
                                            targetCls = c
                                            classDropdownOpen = false
                                        }
                                    )
                                }
                                if (status == RollChangeStatus.PROMOTED && row.sourceCls == 5) {
                                    DropdownMenuItem(
                                        text = { Text("প্রাক্তন (৫ম সমাপ্ত)") },
                                        onClick = {
                                            targetCls = null
                                            classDropdownOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        if (targetCls != null && targetCls!! > 0) {
                            OutlinedTextField(
                                value = rollText,
                                onValueChange = { raw ->
                                    rollText = fromBn(raw).filter { it.isDigit() }.take(4)
                                },
                                singleLine = true,
                                label = { Text("নতুন রোল (ফাঁকা রাখলে নিয়ম অনুযায়ী)") },
                                placeholder = {
                                    Text(row.suggestedRoll?.let { bn(it.toString()) } ?: "অটো")
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("roll_edit_number_input"),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }

                        if (status == RollChangeStatus.REPEATER) {
                            OutlinedTextField(
                                value = serialText,
                                onValueChange = { raw ->
                                    serialText = fromBn(raw).filter { it.isDigit() }.take(4)
                                },
                                singleLine = true,
                                label = { Text("রিপিটার সিরিয়াল (প্রমোশনকৃতদের পরে ক্রম)") },
                                placeholder = { Text("যেমন: ১, ২, ৩") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("roll_edit_serial_input"),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    if (status == RollChangeStatus.NEW || admDate.isNotBlank()) {
                        BengaliDateTextField(
                            label = "ভর্তির তারিখ (আগে আসলে আগে রোল)",
                            value = admDate,
                            enabled = true,
                            placeholder = "০১/০১/২০২৬",
                            pickerTitle = "ভর্তির তারিখ নির্বাচন করুন",
                            yearRange = 2015..2035,
                            testTag = "roll_edit_admission_date_input",
                            calendarButtonTestTag = "roll_edit_admission_date_calendar_btn",
                            onValueChange = { admDate = it }
                        )
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("ছোট নোট / মন্তব্য (ঐচ্ছিক)") },
                        placeholder = { Text("যেমন: অভিভাবকের সাথে আলোচনা বাকি") },
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("roll_edit_note_input"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Surface(
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "কোনো রোল বা শিক্ষার্থীর তথ্য মুছে ফেলা হবে না। অন্যত্র বা Hold করলে পূর্বের রোল ও রেকর্ড নিরাপদে সংরক্ষিত থাকবে।",
                            fontSize = 11.sp,
                            color = SlateMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                HorizontalDivider(color = SlateOutline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("বাতিল", fontSize = 12.5.sp)
                    }
                    Button(
                        onClick = {
                            val parsedRoll = rollText.toIntOrNull()?.takeIf { it > 0 }
                            val parsedSerial = serialText.toIntOrNull()?.takeIf { it > 0 } ?: 9999
                            onApply(
                                status,
                                targetCls,
                                if (status.assignsNewActiveRoll) parsedRoll else null,
                                parsedSerial,
                                admDate.trim(),
                                note.trim()
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("roll_edit_apply_btn")
                    ) {
                        Text("আপডেট করুন", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

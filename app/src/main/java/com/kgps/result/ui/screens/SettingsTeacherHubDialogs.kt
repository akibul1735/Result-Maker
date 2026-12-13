package com.kgps.result.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.SchoolClassDef
import com.kgps.result.TeacherProfile
import com.kgps.result.bn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

internal val DEFAULT_TEACHER_DESIGNATIONS = listOf(
    "সহকারী শিক্ষক",
    "সিনিয়র শিক্ষক",
    "প্রধান শিক্ষক",
    "প্রধান শিক্ষক (ভারপ্রাপ্ত)",
    "খণ্ডকালীন শিক্ষক"
)

internal data class TeacherEditorDraft(
    val teacherId: String,
    val isNew: Boolean,
    val name: String = "",
    val designation: String = "সহকারী শিক্ষক",
    val mobile: String = "",
    val assignedClassIds: Set<Int> = emptySet(),
    val signatureBitmap: Bitmap? = null,
    val signatureModified: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TeacherProfileEditorDialog(
    draft: TeacherEditorDraft,
    allClasses: List<SchoolClassDef>,
    allTeachers: List<TeacherProfile>,
    onDraftChange: (TeacherEditorDraft) -> Unit,
    onCaptureSignature: () -> Unit,
    onPickGallerySignature: () -> Unit,
    onPickFileSignature: () -> Unit,
    onClearSignature: () -> Unit,
    onSave: (TeacherEditorDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val ownerByClass = remember(allTeachers, draft.teacherId) {
        buildMap<Int, TeacherProfile> {
            allTeachers.forEach { t ->
                if (t.id != draft.teacherId) {
                    t.assignedClassIds.forEach { cid -> put(cid, t) }
                }
            }
        }
    }
    val reassignedNotes = remember(draft.assignedClassIds, ownerByClass, allClasses) {
        allClasses.filter { it.id in draft.assignedClassIds && ownerByClass.containsKey(it.id) }
            .map { c -> "${c.nameBn} (${ownerByClass[c.id]?.name.orEmpty()})" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.96f)
            .widthIn(max = 780.dp),
        title = {
            Text(
                text = if (draft.isNew) "নতুন শিক্ষক যোগ করুন" else "শিক্ষকের তথ্য সম্পাদনা",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = SlateText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChromeTextField(
                    value = draft.name,
                    onValueChange = { onDraftChange(draft.copy(name = it)) },
                    label = { Text("শিক্ষকের নাম *", fontSize = 11.5.sp) },
                    placeholder = { Text("যেমন: মোসাঃ রহিমা খাতুন", fontSize = 11.5.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_teacher_editor_name")
                )

                ChromeTextField(
                    value = draft.designation,
                    onValueChange = { onDraftChange(draft.copy(designation = it)) },
                    label = { Text("পদবি", fontSize = 11.5.sp) },
                    placeholder = { Text("সহকারী শিক্ষক", fontSize = 11.5.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_teacher_editor_designation")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DEFAULT_TEACHER_DESIGNATIONS.forEach { preset ->
                        val selected = draft.designation.trim() == preset
                        FilterChip(
                            selected = selected,
                            onClick = { onDraftChange(draft.copy(designation = preset)) },
                            label = { Text(preset, fontSize = 10.5.sp) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TealSoft,
                                selectedLabelColor = TealDark
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SlateOutline.copy(alpha = 0.55f),
                                selectedBorderColor = TealPrimary.copy(alpha = 0.6f)
                            )
                        )
                    }
                }

                ChromeTextField(
                    value = draft.mobile,
                    onValueChange = { onDraftChange(draft.copy(mobile = it)) },
                    label = { Text("মোবাইল নম্বর", fontSize = 11.5.sp) },
                    placeholder = { Text("01XXXXXXXXX", fontSize = 11.5.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_teacher_editor_mobile")
                )

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))

                Text(
                    text = "ডিজিটাল স্বাক্ষর",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealDark
                )
                SignaturePreviewBox(
                    bitmap = draft.signatureBitmap,
                    emptyText = "স্বাক্ষরের ছবি যুক্ত নেই (সাদা কাগজের ছবি স্বয়ংক্রিয়ভাবে স্বচ্ছ হবে)",
                    contentDescription = "শিক্ষকের স্বাক্ষর প্রিভিউ",
                    onCaptureCamera = onCaptureSignature,
                    onPickGallery = onPickGallerySignature,
                    onPickFile = onPickFileSignature,
                    onDelete = if (draft.signatureBitmap != null) onClearSignature else null,
                    tagPrefix = "settings_teacher_editor_sig"
                )

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))

                Text(
                    text = "শ্রেণি শিক্ষক হিসেবে অ্যাসাইন করুন (একাধিক বাছা যাবে)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealDark
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    allClasses.forEach { cDef ->
                        val selected = cDef.id in draft.assignedClassIds
                        val otherOwner = ownerByClass[cDef.id]
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val nextSet = if (selected) {
                                    draft.assignedClassIds - cDef.id
                                } else {
                                    draft.assignedClassIds + cDef.id
                                }
                                onDraftChange(draft.copy(assignedClassIds = nextSet))
                            },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else null,
                            label = {
                                Text(
                                    text = if (!selected && otherOwner != null) "${cDef.nameBn} •" else cDef.nameBn,
                                    fontSize = 11.sp
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TealPrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = if (otherOwner != null) AmberBorder else SlateOutline.copy(alpha = 0.55f),
                                selectedBorderColor = TealPrimary
                            ),
                            modifier = Modifier.testTag("settings_teacher_editor_cls_${cDef.id}")
                        )
                    }
                }

                if (reassignedNotes.isNotEmpty()) {
                    Surface(
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "নোট: ${reassignedNotes.joinToString(", ")} আগে অন্য শিক্ষকের দায়িত্বে ছিল — সংরক্ষণ করলে এই শিক্ষকের নামে স্থানান্তর হবে।",
                            fontSize = 10.5.sp,
                            color = AmberNotice,
                            lineHeight = 14.5.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                enabled = draft.name.trim().isNotEmpty(),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("settings_teacher_editor_save")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("সংরক্ষণ করুন", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
internal fun AssignClassesToTeacherDialog(
    teacher: TeacherProfile,
    allClasses: List<SchoolClassDef>,
    allTeachers: List<TeacherProfile>,
    onSave: (Set<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedIds by remember(teacher.id, teacher.assignedClassIds) {
        mutableStateOf(teacher.assignedClassIds.toSet())
    }
    val ownerByClass = remember(allTeachers, teacher.id) {
        buildMap<Int, TeacherProfile> {
            allTeachers.forEach { t ->
                if (t.id != teacher.id) {
                    t.assignedClassIds.forEach { cid -> put(cid, t) }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.96f)
            .widthIn(max = 760.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "শ্রেণি অ্যাসাইন করুন",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = SlateText
                )
                Text(
                    text = "${teacher.name} · ${teacher.designation}",
                    fontSize = 12.sp,
                    color = TealDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "নির্বাচিত: ${bn(selectedIds.size.toString())}টি শ্রেণি",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateMuted
                    )
                    if (selectedIds.isNotEmpty()) {
                        TextButton(
                            onClick = { selectedIds = emptySet() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Text("সব বাদ দিন", fontSize = 11.sp, color = AmberNotice)
                        }
                    }
                }

                allClasses.forEach { cDef ->
                    val checked = cDef.id in selectedIds
                    val otherOwner = ownerByClass[cDef.id]
                    Surface(
                        color = if (checked) TealSoft.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (checked) 1.25.dp else 0.75.dp,
                            color = if (checked) TealPrimary.copy(alpha = 0.55f) else SlateOutline.copy(alpha = 0.35f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedIds = if (checked) selectedIds - cDef.id else selectedIds + cDef.id
                            }
                            .testTag("settings_assign_cls_row_${cDef.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(checkedColor = TealPrimary)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${cDef.nameBn} শ্রেণি",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (checked) TealDark else SlateText
                                )
                                if (otherOwner != null) {
                                    Text(
                                        text = if (checked) {
                                            "আগে ছিলেন: ${otherOwner.name} (এখানে স্থানান্তর হবে)"
                                        } else {
                                            "বর্তমানে: ${otherOwner.name}"
                                        },
                                        fontSize = 10.5.sp,
                                        color = AmberNotice,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = if (checked) "এই শিক্ষকের দায়িত্বে থাকবে" else "খালি (কোনো শিক্ষক নেই)",
                                        fontSize = 10.5.sp,
                                        color = SlateMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedIds) },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("settings_assign_classes_save_btn")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("সংরক্ষণ করুন", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
internal fun PickClassTeacherDialog(
    classDef: SchoolClassDef,
    allTeachers: List<TeacherProfile>,
    currentTeacherId: String?,
    hasSignatureByTeacherId: Map<String, Boolean>,
    classNameById: Map<Int, String>,
    onSelectTeacher: (String?) -> Unit,
    onAddNewTeacherForClass: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.96f)
            .widthIn(max = 760.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${classDef.nameBn} শ্রেণির শিক্ষক বাছুন",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = SlateText
                )
                Text(
                    text = "একজন শিক্ষককে একাধিক শ্রেণির দায়িত্ব দেওয়া যাবে",
                    fontSize = 11.sp,
                    color = SlateMuted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = if (currentTeacherId == null) TealSoft.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(
                        width = if (currentTeacherId == null) 1.25.dp else 0.75.dp,
                        color = if (currentTeacherId == null) TealPrimary.copy(alpha = 0.55f) else SlateOutline.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTeacher(null) }
                        .testTag("settings_pick_teacher_none")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RadioButton(
                            selected = currentTeacherId == null,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = TealPrimary)
                        )
                        Text(
                            text = "কোনো শিক্ষক নয় (খালি রাখুন)",
                            fontSize = 12.5.sp,
                            color = SlateMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                allTeachers.forEach { teacher ->
                    val selected = currentTeacherId == teacher.id
                    val hasSig = hasSignatureByTeacherId[teacher.id] == true
                    val otherClassLabels = teacher.assignedClassIds
                        .filter { it != classDef.id }
                        .mapNotNull { classNameById[it] }
                    val initial = teacher.name.trim().firstOrNull()?.toString() ?: "শি"
                    Surface(
                        color = if (selected) TealSoft.copy(alpha = 0.75f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (selected) 1.25.dp else 0.75.dp,
                            color = if (selected) TealPrimary.copy(alpha = 0.55f) else SlateOutline.copy(alpha = 0.35f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectTeacher(teacher.id) }
                            .testTag("settings_pick_teacher_${teacher.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = TealPrimary)
                            )
                            Surface(
                                color = if (selected) TealContainer else TealSoft,
                                shape = CircleShape,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = initial,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = teacher.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) TealDark else SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(teacher.designation)
                                        if (teacher.mobile.isNotBlank()) append(" · ").append(teacher.mobile)
                                    },
                                    fontSize = 10.5.sp,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (otherClassLabels.isNotEmpty()) {
                                    Text(
                                        text = "আরও দায়িত্ব: ${otherClassLabels.joinToString(", ")}",
                                        fontSize = 10.sp,
                                        color = TealDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                color = if (hasSig) TealSoft else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (hasSig) "স্বাক্ষর ✓" else "খালি",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasSig) TealDark else SlateMuted,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.size(2.dp))
                FilledTonalButton(
                    onClick = onAddNewTeacherForClass,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_pick_teacher_add_new")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("নতুন শিক্ষক যোগ করে অ্যাসাইন করুন", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("বন্ধ করুন")
            }
        }
    )
}

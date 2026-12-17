package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.SurveyChildRecord
import com.kgps.result.SurveyHousehold
import com.kgps.result.TemplateFetchGroup
import com.kgps.result.TemplateFieldCatalog
import com.kgps.result.X_KEY_FATHER
import com.kgps.result.X_KEY_MOTHER
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.fromBn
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

@Composable
internal fun TmStudentPickerDialog(
    students: List<Student>,
    settings: Settings,
    availableClassIds: List<Int>,
    selectedStudentId: String,
    initialClassFilter: Int?,
    onSelect: (Student) -> Unit,
    onClear: () -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var classFilter by remember { mutableStateOf(initialClassFilter) }

    val filtered = remember(students, query, classFilter) {
        val q = query.trim()
        val qEn = fromBn(q)
        students.filter { s ->
            if (classFilter != null && s.cls != classFilter) return@filter false
            if (q.isEmpty()) return@filter true
            val rollStr = s.roll.toString()
            s.name.contains(q, true) ||
                rollStr.contains(qEn) ||
                bn(rollStr).contains(q) ||
                s.x[X_KEY_FATHER].orEmpty().contains(q, true) ||
                s.x[X_KEY_MOTHER].orEmpty().contains(q, true) ||
                s.mobile.contains(qEn) ||
                bn(s.mobile).contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("template_maker_student_picker_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PersonSearch, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(21.dp))
                Text("শিক্ষার্থী বাছাই করুন", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateText)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("নাম, রোল, পিতা বা মোবাইল", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "খোঁজা মুছুন", modifier = Modifier.size(17.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("template_maker_student_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TmFilterChipPill(
                        label = "সব (${bn(students.size.toString())})",
                        selected = classFilter == null,
                        onClick = { classFilter = null }
                    )
                    availableClassIds.forEach { cls ->
                        TmFilterChipPill(
                            label = classShortBn(cls, settings),
                            selected = classFilter == cls,
                            onClick = { classFilter = cls }
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = if (students.isEmpty()) "এই শিক্ষাবর্ষে কোনো শিক্ষার্থী নেই।" else "কোনো শিক্ষার্থী খুঁজে পাওয়া যায়নি।",
                        fontSize = 12.sp,
                        color = SlateMuted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(filtered, key = { it.id }) { student ->
                            val isSelected = student.id == selectedStudentId
                            val father = student.x[X_KEY_FATHER].orEmpty().trim()
                            val clsLabel = classShortBn(student.cls, settings)
                            val sub = buildList {
                                add("রোল ${bn(student.roll.toString())}")
                                add(clsLabel)
                                if (father.isNotBlank()) add("পিতা: $father")
                            }.joinToString(" · ")
                            Surface(
                                color = if (isSelected) TealSoft else SlateBg,
                                border = BorderStroke(1.dp, if (isSelected) TealPrimary else SlateOutline),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelect(student)
                                        onDismiss()
                                    }
                                    .testTag("template_maker_pick_student_${student.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isSelected) TealPrimary else SlateMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = student.name.ifBlank { "নামহীন" },
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) TealDark else SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = sub,
                                            fontSize = 10.5.sp,
                                            color = SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("বন্ধ")
            }
        },
        dismissButton = {
            if (selectedStudentId.isNotBlank()) {
                TextButton(
                    onClick = {
                        onRequestConfirm(
                            TmConfirmAction(
                                title = "শিক্ষার্থী নির্বাচন বাতিল করবেন?",
                                message = "নির্বাচিত শিক্ষার্থী সরিয়ে দিলে তার নাম ও তথ্য ফাঁকা বা আগের মতো হয়ে যাবে।",
                                confirmLabel = "বাতিল করুন",
                                isDestructive = true,
                                onConfirm = {
                                    onClear()
                                    onDismiss()
                                }
                            )
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("নির্বাচন বাতিল", color = RoseDanger)
                }
            }
        }
    )
}

@Composable
internal fun TmSurveyChildPickerDialog(
    children: List<SurveyChildRecord>,
    households: List<SurveyHousehold>,
    selectedChildId: String,
    onSelect: (SurveyChildRecord) -> Unit,
    onClear: () -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val hhById = remember(households) { households.associateBy { it.id } }

    val filtered = remember(children, hhById, query) {
        val q = query.trim()
        val qEn = fromBn(q)
        val sorted = children.sortedWith(compareBy({ hhById[it.householdId]?.houseNo.orEmpty() }, { it.name }))
        if (q.isEmpty()) sorted
        else sorted.filter { c ->
            val hh = hhById[c.householdId]
            val house = hh?.houseNo.orEmpty()
            val mob = c.mobile.ifBlank { hh?.mobile.orEmpty() }
            c.name.contains(q, true) ||
                c.fatherName.contains(q, true) ||
                house.contains(q, true) ||
                fromBn(house).contains(qEn) ||
                c.dob.contains(q) ||
                fromBn(c.dob).contains(qEn) ||
                mob.contains(qEn) ||
                bn(mob).contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("template_maker_survey_picker_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.ChildCare, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(21.dp))
                Text("জরিপ শিশু বাছাই করুন", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateText)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("নাম, পিতা, খানা নং বা জন্মতারিখ", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "খোঁজা মুছুন", modifier = Modifier.size(17.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (filtered.isEmpty()) {
                    Text(
                        text = if (children.isEmpty()) "শিশু জরিপে এখনো কোনো তথ্য যোগ করা হয়নি।" else "কোনো শিশুর তথ্য পাওয়া যায়নি।",
                        fontSize = 12.sp,
                        color = SlateMuted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(filtered, key = { it.id }) { child ->
                            val isSelected = child.id == selectedChildId
                            val house = hhById[child.householdId]?.houseNo.orEmpty().trim()
                            val sub = buildList {
                                if (house.isNotBlank()) add("খানা ${bn(house)}")
                                if (child.fatherName.isNotBlank()) add("পিতা: ${child.fatherName}")
                                if (child.dob.isNotBlank()) add("জন্ম: ${bn(child.dob)}")
                            }.joinToString(" · ")
                            Surface(
                                color = if (isSelected) TealSoft else SlateBg,
                                border = BorderStroke(1.dp, if (isSelected) TealPrimary else SlateOutline),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelect(child)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isSelected) TealPrimary else SlateMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = child.name.ifBlank { "নামহীন" },
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) TealDark else SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (sub.isNotBlank()) {
                                            Text(sub, fontSize = 10.5.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("বন্ধ")
            }
        },
        dismissButton = {
            if (selectedChildId.isNotBlank()) {
                TextButton(
                    onClick = {
                        onRequestConfirm(
                            TmConfirmAction(
                                title = "শিশু নির্বাচন বাতিল করবেন?",
                                message = "নির্বাচিত শিশু সরিয়ে দিলে তার তথ্য ফাঁকা বা আগের মতো হয়ে যাবে।",
                                confirmLabel = "বাতিল করুন",
                                isDestructive = true,
                                onConfirm = {
                                    onClear()
                                    onDismiss()
                                }
                            )
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("নির্বাচন বাতিল", color = RoseDanger)
                }
            }
        }
    )
}

private const val TOKEN_FILTER_ALL = "__ALL__"
private const val TOKEN_FILTER_PAGE = "__PAGE__"

@Composable
internal fun TmTokenPickerDialog(
    settings: Settings,
    onPickToken: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var groupFilter by remember { mutableStateOf(TOKEN_FILTER_ALL) }
    val allTokens = remember(settings) { TemplateFieldCatalog.tokensForPicker(settings) }

    val filtered = remember(allTokens, query, groupFilter) {
        val q = query.trim()
        allTokens.filter { info ->
            val matchGroup = when (groupFilter) {
                TOKEN_FILTER_ALL -> true
                TOKEN_FILTER_PAGE -> info.group == null
                else -> info.group?.name == groupFilter
            }
            if (!matchGroup) return@filter false
            if (q.isEmpty()) return@filter true
            info.labelBn.contains(q, true) || info.key.contains(q, true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("template_maker_token_picker_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(21.dp))
                Text("স্বয়ংক্রিয় তথ্য যোগ করুন", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = SlateText)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "যেকোনো একটি বেছে নিলে প্রিন্টের সময় অ্যাপ থেকে আসল তথ্য নিজেই বসে যাবে।",
                    fontSize = 11.5.sp,
                    color = SlateMuted
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("তথ্য খুঁজুন (যেমন: পিতার নাম, রোল)", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    TmFilterChipPill(
                        label = "সব",
                        selected = groupFilter == TOKEN_FILTER_ALL,
                        accent = IndigoOffice,
                        onClick = { groupFilter = TOKEN_FILTER_ALL }
                    )
                    TemplateFetchGroup.entries.forEach { grp ->
                        TmFilterChipPill(
                            label = grp.labelBn,
                            selected = groupFilter == grp.name,
                            accent = IndigoOffice,
                            onClick = { groupFilter = grp.name }
                        )
                    }
                    TmFilterChipPill(
                        label = "পৃষ্ঠা",
                        selected = groupFilter == TOKEN_FILTER_PAGE,
                        accent = IndigoOffice,
                        onClick = { groupFilter = TOKEN_FILTER_PAGE }
                    )
                }
                if (filtered.isEmpty()) {
                    Text("কোনো তথ্য পাওয়া যায়নি।", fontSize = 12.sp, color = SlateMuted, modifier = Modifier.padding(vertical = 10.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 290.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(filtered, key = { it.key }) { info ->
                            val tokenText = "{{${info.key}}}"
                            Surface(
                                color = IndigoSoft.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, SlateOutline),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onPickToken(tokenText)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(info.labelBn, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                        Text(info.group?.labelBn ?: "পৃষ্ঠা নম্বর", fontSize = 10.sp, color = SlateMuted)
                                    }
                                    Text(
                                        text = "যোগ করুন",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IndigoOffice,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("বন্ধ")
            }
        }
    )
}

@Composable
internal fun TmFilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accent: Color = TealPrimary
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent else SlateBg,
        border = BorderStroke(1.dp, if (selected) accent else SlateOutline),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else SlateText,
                maxLines = 1
            )
        }
    }
}

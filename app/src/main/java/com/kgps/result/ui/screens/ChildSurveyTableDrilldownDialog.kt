@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.SurveyEducationStatus
import com.kgps.result.SurveyEnrollmentSource
import com.kgps.result.SurveyGender
import com.kgps.result.SurveyResolvedItem
import com.kgps.result.SurveySpecialNeedsType
import com.kgps.result.SurveyTableDrilldownKind
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SkySoft
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

internal data class SurveyTableCellSelection(
    val sheetKind: SurveyTableSheetKind,
    val drilldownKind: SurveyTableDrilldownKind,
    val ageYears: Int,
    val ageLabel: String,
    val columnIndex: Int,
    val columnTitleBn: String,
    val subColKind: SurveySubColKind
)

private fun drilldownStatusColor(status: SurveyEducationStatus): Color = when (status) {
    SurveyEducationStatus.OWN_SCHOOL -> EmeraldGrade
    SurveyEducationStatus.OTHER_SCHOOL -> IndigoOffice
    SurveyEducationStatus.NOT_ENROLLED -> AmberNotice
    SurveyEducationStatus.DROPOUT -> RoseDanger
    SurveyEducationStatus.HOLD_OR_COMPLETED -> SlateMuted
}

@Composable
internal fun ChildSurveyTableDrilldownDialog(
    surveyYear: Int,
    selection: SurveyTableCellSelection,
    items: List<SurveyResolvedItem>,
    onDismiss: () -> Unit,
    onEditChild: (SurveyResolvedItem) -> Unit
) {
    var searchQuery by remember(selection) { mutableStateOf("") }
    val filtered = remember(items, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val qAscii = fromBn(q)
        if (q.isEmpty()) {
            items
        } else {
            items.filter { item ->
                item.child.name.lowercase().contains(q) ||
                    item.child.fatherName.lowercase().contains(q) ||
                    item.child.motherName.lowercase().contains(q) ||
                    item.child.village.lowercase().contains(q) ||
                    item.snapshot.classLabel.lowercase().contains(q) ||
                    item.snapshot.institutionName.lowercase().contains(q) ||
                    fromBn(item.snapshot.rollNo).lowercase().contains(qAscii) ||
                    fromBn(item.child.mobile).lowercase().contains(qAscii)
            }
        }
    }

    val boysCount = remember(items) { items.count { it.child.gender == SurveyGender.BOY } }
    val girlsCount = remember(items) { items.count { it.child.gender == SurveyGender.GIRL } }
    val ageDesc = if (selection.ageYears < 0) "সর্বমোট (সব বয়স)" else "${selection.ageLabel} বছর"
    val subColAccent = when (selection.subColKind) {
        SurveySubColKind.BOYS -> SkyInfo
        SurveySubColKind.GIRLS -> RoseDanger
        SurveySubColKind.TOTAL -> TealPrimary
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 720.dp)
                .heightIn(max = 780.dp)
                .imePadding()
                .testTag("survey_table_cell_drilldown_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = SurveyThemeTokens.cardTonalSurface(),
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Surface(
                    color = SurveyThemeTokens.headerSurface(),
                    border = BorderStroke(0.5.dp, SurveyThemeTokens.cardBorder())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = subColAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, subColAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.GridView,
                                        contentDescription = null,
                                        tint = subColAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${selection.sheetKind.labelBn} • $ageDesc • ${selection.columnTitleBn}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = SlateText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${selection.subColKind.labelBn}: ${bn(items.size.toString())} জন • জরিপ ${bn(surveyYear.toString())}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subColAccent
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("survey_cell_drilldown_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Quick counts strip
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = "মোট ${bn(items.size.toString())} জন",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (boysCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SkySoft,
                                border = BorderStroke(1.dp, SkyInfo.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "বালক ${bn(boysCount.toString())}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SkyInfo,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (girlsCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = RoseBg,
                                border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "বালিকা ${bn(girlsCount.toString())}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RoseDanger,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (items.size > 5 || searchQuery.isNotEmpty()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("শিক্ষার্থী খুঁজুন (নাম, পিতা, শ্রেণি, রোল, গ্রাম)") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "খোঁজা মুছুন")
                                    }
                                }
                            } else null,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("survey_cell_drilldown_search_input")
                        )
                    }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.People,
                                    contentDescription = null,
                                    tint = SlateMuted,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = if (items.isEmpty()) {
                                        "এই ঘরে বর্তমানে কোনো শিক্ষার্থী নেই"
                                    } else {
                                        "খোঁজার সাথে কোনো শিক্ষার্থী মেলেনি"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SlateMuted
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .testTag("survey_cell_drilldown_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(filtered, key = { _, it -> it.child.id }) { idx, item ->
                                val genderColor = when (item.child.gender) {
                                    SurveyGender.BOY -> SkyInfo
                                    SurveyGender.GIRL -> RoseDanger
                                    else -> SlateMuted
                                }
                                val statusColor = drilldownStatusColor(item.snapshot.educationStatus)

                                val line1Meta = buildList {
                                    item.resolvedAgeYears?.let { add("বয়স ${bn(it.toString())}+") }
                                    if (item.snapshot.classLabel.isNotBlank()) add("শ্রেণি: ${item.snapshot.classLabel}")
                                    if (item.snapshot.rollNo.isNotBlank()) add("রোল: ${bn(item.snapshot.rollNo)}")
                                }.joinToString(" • ")

                                val line2Meta = buildList {
                                    if (item.child.fatherName.isNotBlank()) add("পিতা: ${item.child.fatherName}")
                                    if (item.child.village.isNotBlank()) add("গ্রাম: ${item.child.village}")
                                    if (item.snapshot.educationStatus == SurveyEducationStatus.OTHER_SCHOOL &&
                                        item.snapshot.institutionName.isNotBlank()
                                    ) {
                                        add(item.snapshot.institutionName)
                                    }
                                    if (item.child.specialNeeds != SurveySpecialNeedsType.NONE) {
                                        add(item.child.specialNeeds.labelBn)
                                    }
                                    if (item.snapshot.enrollmentSource == SurveyEnrollmentSource.OUTSIDE_SURVEY) {
                                        add("বাহির থেকে")
                                    }
                                }.joinToString(" • ")

                                Card(
                                    onClick = { onEditChild(item) },
                                    colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
                                    border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                                    shape = RoundedCornerShape(11.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("survey_cell_drilldown_child_${item.child.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(genderColor)
                                            )
                                            Text(
                                                text = "${bn((idx + 1).toString())}. ${item.child.name}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = SlateText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = statusColor.copy(alpha = 0.13f),
                                                border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.35f))
                                            ) {
                                                Text(
                                                    text = item.snapshot.educationStatus.shortBn,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = statusColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "তথ্য সম্পাদনা করুন",
                                                tint = TealPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        if (line1Meta.isNotBlank()) {
                                            Text(
                                                text = line1Meta,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = IndigoOffice,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (line2Meta.isNotBlank()) {
                                            Text(
                                                text = line2Meta,
                                                fontSize = 11.sp,
                                                color = SlateMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SurveyThemeTokens.cardBorder())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "শিক্ষার্থীর নামে ট্যাপ করলে সরাসরি এডিট খুলবে",
                        fontSize = 11.sp,
                        color = SlateMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("survey_cell_drilldown_dismiss_btn")
                    ) {
                        Text("বন্ধ করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

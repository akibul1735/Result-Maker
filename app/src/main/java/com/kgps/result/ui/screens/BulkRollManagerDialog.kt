@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.RollAssignmentPlanner
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.cloud.StudentSyncMeta
import com.kgps.result.fromBn
import com.kgps.result.security.BiometricAvailability
import com.kgps.result.security.BiometricResetAuthenticator
import com.kgps.result.security.BiometricVerificationResult
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

@Composable
fun BulkRollManagerDialog(
    cls: Int,
    classStudents: List<Student>,
    settings: Settings,
    syncMeta: Map<String, StudentSyncMeta>,
    requireFingerprintConfirmation: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (Map<String, Int>, () -> Unit) -> Unit
) {
    val ctx = LocalContext.current
    val orderedStudents = remember(classStudents, syncMeta) {
        RollAssignmentPlanner.sortForRollManager(classStudents, syncMeta)
    }
    val initialRollMap = remember(orderedStudents) {
        orderedStudents.associate { it.id to it.roll }
    }
    val draftTextMap = remember(orderedStudents) {
        mutableStateMapOf<String, String>().apply {
            orderedStudents.forEach { st ->
                put(st.id, if (st.roll > 0) st.roll.toString() else "")
            }
        }
    }

    val initialRolllessCount = remember(orderedStudents) { orderedStudents.count { it.roll <= 0 } }
    var onlyRollless by remember(cls) { mutableStateOf(initialRolllessCount > 0) }
    var saving by remember { mutableStateOf(false) }
    var fingerprintError by remember { mutableStateOf<String?>(null) }

    val draftRollMap: Map<String, Int> = orderedStudents.associate { st ->
        val raw = fromBn(draftTextMap[st.id].orEmpty()).filter { it.isDigit() }
        val parsed = (raw.toIntOrNull() ?: 0).coerceIn(0, 9999)
        st.id to parsed
    }

    val duplicateRolls = remember(orderedStudents, draftRollMap) {
        RollAssignmentPlanner.findDuplicateRolls(orderedStudents, draftRollMap)
    }
    val changedCount = orderedStudents.count { st ->
        (draftRollMap[st.id] ?: 0) != st.roll
    }
    val currentMaxRoll = draftRollMap.values.maxOrNull() ?: 0
    val currentRolllessCount = orderedStudents.count { (draftRollMap[it.id] ?: 0) <= 0 }

    val displayedStudents = if (onlyRollless) {
        orderedStudents.filter { it.roll <= 0 || (draftRollMap[it.id] ?: 0) != it.roll }
    } else {
        orderedStudents
    }

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .heightIn(max = 700.dp)
                .imePadding(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, SlateOutline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = TealSoft,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatListNumbered,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.padding(8.dp).size(22.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "${classNameBn(cls, settings)} শ্রেণির রোল নির্ধারণ ও পরিবর্তন",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "মোট ${bn(orderedStudents.size.toString())} জন · রোলহীন ${bn(currentRolllessCount.toString())} জন · সর্বোচ্চ রোল: ${if (currentMaxRoll > 0) bn(currentMaxRoll.toString()) else "—"}",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                    IconButton(
                        onClick = { if (!saving) onDismiss() },
                        modifier = Modifier.size(48.dp).testTag("roll_manager_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                    }
                }

                // Mode filter chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = onlyRollless,
                        onClick = { onlyRollless = true },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(onlyRollless),
                        modifier = Modifier.heightIn(min = 40.dp).testTag("roll_filter_rollless_chip"),
                        label = {
                            Text(
                                text = "শুধু রোলহীন (${bn(initialRolllessCount.toString())})",
                                fontSize = 11.5.sp,
                                fontWeight = if (onlyRollless) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                    FilterChip(
                        selected = !onlyRollless,
                        onClick = { onlyRollless = false },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(!onlyRollless),
                        modifier = Modifier.heightIn(min = 40.dp).testTag("roll_filter_all_chip"),
                        label = {
                            Text(
                                text = "সকল শিক্ষার্থী (${bn(orderedStudents.size.toString())})",
                                fontSize = 11.5.sp,
                                fontWeight = if (!onlyRollless) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }

                // Quick Auto-Roll Action Bar
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (currentRolllessCount > 0) {
                        OutlinedButton(
                            onClick = {
                                val nextRolls = RollAssignmentPlanner.autoAssignAfterMax(
                                    classStudents = orderedStudents,
                                    currentRolls = draftRollMap,
                                    syncMeta = syncMeta
                                )
                                nextRolls.forEach { (id, r) ->
                                    draftTextMap[id] = if (r > 0) r.toString() else ""
                                }
                            },
                            enabled = !saving,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 40.dp).testTag("roll_auto_after_max_btn")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "শেষ রোলের পর থেকে অটো (${bn((currentMaxRoll + 1).toString())}+)",
                                fontSize = 11.5.sp,
                                color = TealDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onlyRollless = false
                            val nextRolls = RollAssignmentPlanner.autoAssignAlphabeticalFromOne(orderedStudents)
                            nextRolls.forEach { (id, r) ->
                                draftTextMap[id] = if (r > 0) r.toString() else ""
                            }
                        },
                        enabled = !saving && orderedStudents.isNotEmpty(),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, SlateOutline),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 40.dp).testTag("roll_auto_alpha_btn")
                    ) {
                        Icon(Icons.Rounded.SortByAlpha, contentDescription = null, tint = SlateText, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("নাম অনুযায়ী ১ থেকে সাজান", fontSize = 11.5.sp, color = SlateText, fontWeight = FontWeight.Medium)
                    }

                    if (changedCount > 0) {
                        TextButton(
                            onClick = {
                                orderedStudents.forEach { st ->
                                    val orig = initialRollMap[st.id] ?: 0
                                    draftTextMap[st.id] = if (orig > 0) orig.toString() else ""
                                }
                            },
                            enabled = !saving,
                            modifier = Modifier.heightIn(min = 40.dp).testTag("roll_reset_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("আগের অবস্থায়", fontSize = 11.5.sp, color = AmberNotice)
                        }
                    }
                }

                // Duplicate Roll Alert
                if (duplicateRolls.isNotEmpty()) {
                    val dupList = duplicateRolls.keys.sorted().joinToString(", ") { bn(it.toString()) }
                    Surface(
                        color = RoseBg,
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(18.dp))
                            Text(
                                text = "ডুপ্লিকেট রোল: $dupList — একই শ্রেণিতে দুজনের রোল এক হতে পারবে না।",
                                fontSize = 11.5.sp,
                                color = RoseDanger,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                // Student Roll List
                if (displayedStudents.isEmpty()) {
                    Surface(
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "এই শ্রেণিতে এখন কোনো রোলহীন শিক্ষার্থী নেই",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText
                            )
                            Text(
                                text = "বিদ্যমান শিক্ষার্থীদের রোল পরিবর্তন করতে 'সকল শিক্ষার্থী' ট্যাবে যান।",
                                fontSize = 11.5.sp,
                                color = SlateMuted
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(displayedStudents, key = { it.id }) { st ->
                            val newRoll = draftRollMap[st.id] ?: 0
                            val isDup = newRoll > 0 && duplicateRolls.containsKey(newRoll)
                            val isChanged = newRoll != st.roll
                            val rowBg = when {
                                isDup -> RoseBg
                                isChanged -> TealSoft.copy(alpha = 0.55f)
                                else -> SlateBg
                            }
                            val rowBorder = when {
                                isDup -> RoseDanger.copy(alpha = 0.6f)
                                isChanged -> TealPrimary.copy(alpha = 0.55f)
                                else -> SlateOutline
                            }

                            Surface(
                                color = rowBg,
                                border = BorderStroke(1.dp, rowBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = st.name.ifBlank { "(নাম নেই)" },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Surface(
                                                color = if (st.roll <= 0) AmberBg else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(
                                                    0.8.dp,
                                                    if (st.roll <= 0) AmberNotice.copy(alpha = 0.45f) else SlateOutline
                                                ),
                                                shape = RoundedCornerShape(5.dp)
                                            ) {
                                                Text(
                                                    text = if (st.roll <= 0) "আগে: রোলহীন" else "আগে: রোল ${bn(st.roll.toString())}",
                                                    fontSize = 9.5.sp,
                                                    color = if (st.roll <= 0) AmberNotice else SlateMuted,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                            if (st.guardian.isNotBlank()) {
                                                Text(
                                                    text = st.guardian,
                                                    fontSize = 10.5.sp,
                                                    color = SlateMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (isDup) {
                                            Text(
                                                text = "রোল ${bn(newRoll.toString())} ডুপ্লিকেট হয়েছে",
                                                fontSize = 10.sp,
                                                color = RoseDanger,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = draftTextMap[st.id].orEmpty(),
                                        onValueChange = { raw ->
                                            val digits = fromBn(raw).filter { it.isDigit() }.take(4)
                                            draftTextMap[st.id] = digits
                                        },
                                        singleLine = true,
                                        enabled = !saving,
                                        label = { Text("রোল", fontSize = 10.sp) },
                                        placeholder = { Text("—", fontSize = 12.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        trailingIcon = if (!draftTextMap[st.id].isNullOrEmpty()) {
                                            {
                                                IconButton(
                                                    onClick = { draftTextMap[st.id] = "" },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Close,
                                                        contentDescription = "রোল ফাঁকা করুন",
                                                        modifier = Modifier.size(14.dp),
                                                        tint = SlateMuted
                                                    )
                                                }
                                            }
                                        } else null,
                                        modifier = Modifier
                                            .width(102.dp)
                                            .testTag("roll_input_${st.id}"),
                                        shape = RoundedCornerShape(9.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (requireFingerprintConfirmation) {
                    Surface(
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = AmberNotice,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "প্রমোশন-পরবর্তী রোল পরিবর্তনে সংরক্ষণের সময় ফিঙ্গারপ্রিন্ট যাচাই লাগবে।",
                                fontSize = 11.sp,
                                color = AmberNotice,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                fingerprintError?.let { err ->
                    Text(
                        text = err,
                        fontSize = 11.sp,
                        color = RoseDanger,
                        fontWeight = FontWeight.Medium
                    )
                }

                HorizontalDivider(color = SlateOutline)

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (changedCount > 0) "${bn(changedCount.toString())} জনের রোল পরিবর্তিত" else "কোনো পরিবর্তন নেই",
                        fontSize = 11.5.sp,
                        color = if (changedCount > 0) TealDark else SlateMuted,
                        fontWeight = if (changedCount > 0) FontWeight.SemiBold else FontWeight.Normal
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !saving,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("বাতিল", fontSize = 12.5.sp)
                        }
                        Button(
                            onClick = {
                                if (changedCount > 0 && duplicateRolls.isEmpty() && !saving) {
                                    if (!requireFingerprintConfirmation) {
                                        saving = true
                                        onSave(draftRollMap) {
                                            saving = false
                                            onDismiss()
                                        }
                                    } else {
                                        fingerprintError = null
                                        val avail = BiometricResetAuthenticator.checkFingerprintAvailability(ctx)
                                        val hasFallback = BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx)
                                        if (avail != BiometricAvailability.READY && !hasFallback) {
                                            saving = true
                                            onSave(draftRollMap) {
                                                saving = false
                                                onDismiss()
                                            }
                                        } else {
                                            val useFallback = avail != BiometricAvailability.READY && hasFallback
                                            BiometricResetAuthenticator.authenticateWithFingerprint(
                                                context = ctx,
                                                titleBn = "রোল পরিবর্তন নিশ্চিত করুন",
                                                subtitleBn = "${classNameBn(cls, settings)} শ্রেণির রোল আপডেট",
                                                warningDescriptionBn = "প্রমোশনকৃত শ্রেণির রোল পরিবর্তন করতে ফিঙ্গারপ্রিন্ট দিয়ে নিশ্চিত করুন।",
                                                useDeviceCredentialFallback = useFallback
                                            ) { res ->
                                                when (res) {
                                                    BiometricVerificationResult.Verified -> {
                                                        saving = true
                                                        onSave(draftRollMap) {
                                                            saving = false
                                                            onDismiss()
                                                        }
                                                    }
                                                    BiometricVerificationResult.Cancelled -> {
                                                        fingerprintError = "ফিঙ্গারপ্রিন্ট বাতিল করা হয়েছে — রোল সংরক্ষণ হয়নি।"
                                                    }
                                                    is BiometricVerificationResult.FailedAttempt -> fingerprintError = res.messageBn
                                                    is BiometricVerificationResult.Error -> fingerprintError = res.messageBn
                                                    is BiometricVerificationResult.Unavailable -> fingerprintError = res.messageBn
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = changedCount > 0 && duplicateRolls.isEmpty() && !saving,
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("roll_manager_save_btn")
                        ) {
                            if (saving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                            } else if (requireFingerprintConfirmation) {
                                Icon(
                                    Icons.Rounded.Fingerprint,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                            }
                            Text(
                                text = if (changedCount > 0) "সংরক্ষণ (${bn(changedCount.toString())})" else "সংরক্ষণ",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

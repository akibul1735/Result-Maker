package com.kgps.result.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.StudentAuditHelper
import com.kgps.result.backup.RawImportBackupStore
import com.kgps.result.backup.RawImportDriveStatus
import com.kgps.result.backup.RawImportRecord
import com.kgps.result.backup.RawImportSource
import com.kgps.result.bn
import com.kgps.result.security.BiometricAvailability
import com.kgps.result.security.BiometricResetAuthenticator
import com.kgps.result.security.BiometricVerificationResult
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

@Composable
internal fun RawImportArchiveBody(
    records: List<RawImportRecord>,
    status: RawImportDriveStatus,
    onSyncNow: () -> Unit,
    onDeleteRecord: (String) -> Unit,
    onAuthError: (String) -> Unit,
    onAuthUnavailable: (BiometricAvailability, String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var viewingRecord by remember { mutableStateOf<RawImportRecord?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = SkyInfo.copy(alpha = 0.08f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SkyInfo.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SkyInfo.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = "কাঁচা ইমপোর্ট কপি",
                            tint = SkyInfo,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "কাঁচা স্ক্যান ও CSV কপি (${bn(records.size.toString())}টি)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText
                        )
                        val syncLine = buildString {
                            append("মেয়াদ ${bn(status.retentionDays.toString())} দিন")
                            if (status.lastSyncedMs > 0L) {
                                append(" · সিঙ্ক: ${StudentAuditHelper.formatDateTimeBn(status.lastSyncedMs)}")
                            }
                        }
                        Text(text = syncLine, fontSize = 11.sp, color = SlateMuted)
                    }
                    FilledTonalButton(
                        onClick = onSyncNow,
                        enabled = !status.syncing,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = TealSoft,
                            contentColor = TealDark
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("history_raw_sync_button")
                    ) {
                        if (status.syncing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = TealDark,
                                modifier = Modifier.size(15.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = "Google Drive-এ সিঙ্ক করুন",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(5.dp))
                        Text("সিঙ্ক", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (status.lastFileName.isNotBlank()) {
                    Text(
                        text = "Drive ফাইল: ${status.lastFileName}",
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!status.lastError.isNullOrBlank()) {
                    Text(
                        text = status.lastError,
                        fontSize = 11.sp,
                        color = AmberNotice
                    )
                }
            }
        }

        if (records.isEmpty()) {
            Surface(
                color = SlateSurfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = SlateMuted,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "কোনো কাঁচা ইমপোর্ট কপি সংরক্ষিত নেই",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText
                    )
                    Text(
                        text = "AI নম্বরপত্র স্ক্যান বা স্মার্ট CSV ইমপোর্ট করলেই শুধু কাঁচা টেক্সট কপি এখানে ও আলাদা Google Drive ফাইলে ${bn(status.retentionDays.toString())} দিনের জন্য জমা হবে।",
                        fontSize = 11.5.sp,
                        color = SlateMuted
                    )
                }
            }
        } else {
            records.forEach { rec ->
                val accent = if (rec.source == RawImportSource.AI_SCAN) IndigoOffice else SkyInfo
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.72f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rec.labelBn.ifBlank { rec.source.labelBn },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = accent.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = rec.source.labelBn,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = StudentAuditHelper.formatDateTimeBn(rec.createdAtMs),
                            fontSize = 10.5.sp,
                            color = SlateMuted
                        )

                        Surface(
                            color = SlateSurfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = rec.rawText.trim(),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = SlateText,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { viewingRecord = rec },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("raw_import_view_${rec.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = "কাঁচা টেক্সট দেখুন",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("সম্পূর্ণ দেখুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            FilledTonalButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(rec.rawText))
                                    Toast.makeText(context, "কাঁচা টেক্সট কপি হয়েছে", Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = TealSoft,
                                    contentColor = TealDark
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("raw_import_copy_${rec.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "কাঁচা টেক্সট কপি করুন",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("কপি", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            IconButton(
                                onClick = {
                                    BiometricResetAuthenticator.authenticateWithFingerprint(
                                        context = context,
                                        titleBn = "কাঁচা কপি মুছতে যাচাই করুন",
                                        subtitleBn = rec.labelBn.ifBlank { rec.source.labelBn },
                                        warningDescriptionBn = "এই কাঁচা ইমপোর্ট কপিটি ফোন ও Drive ফাইল থেকে মুছে ফেলতে ফিঙ্গারপ্রিন্ট বা ডিভাইস লক নিশ্চিত করুন।",
                                        useDeviceCredentialFallback = true
                                    ) { result ->
                                        when (result) {
                                            BiometricVerificationResult.Verified -> onDeleteRecord(rec.id)
                                            BiometricVerificationResult.Cancelled -> Unit
                                            is BiometricVerificationResult.FailedAttempt -> onAuthError(result.messageBn)
                                            is BiometricVerificationResult.Error -> onAuthError(result.messageBn)
                                            is BiometricVerificationResult.Unavailable -> onAuthUnavailable(result.availability, result.messageBn)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("raw_import_delete_${rec.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "কাঁচা কপি মুছুন",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val active = viewingRecord
    if (active != null) {
        AlertDialog(
            onDismissRequest = { viewingRecord = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = active.labelBn.ifBlank { active.source.labelBn },
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${active.source.labelBn} · ${StudentAuditHelper.formatDateTimeBn(active.createdAtMs)}",
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                }
            },
            text = {
                Surface(
                    color = SlateSurfaceVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 360.dp)
                ) {
                    Text(
                        text = active.rawText,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = SlateText,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(active.rawText))
                        Toast.makeText(context, "কাঁচা টেক্সট কপি হয়েছে", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("কপি")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, active.labelBn.ifBlank { active.source.labelBn })
                                putExtra(Intent.EXTRA_TEXT, active.rawText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "কাঁচা টেক্সট শেয়ার করুন"))
                        }
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("শেয়ার")
                    }
                    TextButton(onClick = { viewingRecord = null }) {
                        Text("বন্ধ")
                    }
                }
            }
        )
    }
}

@Composable
internal fun SettingsRawImportBackupCard(
    status: RawImportDriveStatus,
    onSelectRetentionDays: (Int) -> Unit,
    onSyncNow: () -> Unit,
    formatTime: (Long) -> String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SlateOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SkyInfo.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = "কাঁচা স্ক্যান ব্যাকআপ",
                        tint = SkyInfo,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "কাঁচা স্ক্যান / CSV ব্যাকআপ ফাইল (Drive)",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText
                    )
                    Text(
                        text = "শুধু কাঁচা স্ক্যান/CSV টেক্সট ১টি আলাদা Google Drive ফাইলে জমা থাকবে (ছবি ছাড়া); মেয়াদ শেষে স্বয়ংক্রিয়ভাবে মুছবে।",
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                }
            }

            Text(
                text = "কতদিন সংরক্ষণ করবেন (ডিফল্ট ৩০ দিন):",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TealDark
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RawImportBackupStore.RETENTION_OPTIONS_DAYS.forEach { days ->
                    val selected = status.retentionDays == days
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectRetentionDays(days) },
                        label = {
                            Text(
                                text = "${bn(days.toString())} দিন",
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TealSoft,
                            selectedLabelColor = TealDark
                        ),
                        modifier = Modifier.testTag("settings_raw_retention_$days")
                    )
                }
            }

            val metaLine = buildString {
                append("সংরক্ষিত কপি: ${bn(status.recordCount.toString())}টি")
                if (status.lastSyncedMs > 0L) {
                    append(" · শেষ সিঙ্ক: ${formatTime(status.lastSyncedMs)}")
                }
            }
            Text(text = metaLine, fontSize = 11.sp, color = SlateMuted)

            if (status.lastFileName.isNotBlank()) {
                Text(
                    text = "ফাইল: ${status.lastFileName}",
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!status.lastError.isNullOrBlank()) {
                Text(text = status.lastError, fontSize = 11.sp, color = AmberNotice)
            }

            OutlinedButton(
                onClick = onSyncNow,
                enabled = !status.syncing,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("settings_raw_import_sync_btn")
            ) {
                if (status.syncing) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (status.syncing) "ড্রাইভে সিঙ্ক হচ্ছে..." else "এখনই কাঁচা ইমপোর্ট ফাইল সিঙ্ক করুন",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

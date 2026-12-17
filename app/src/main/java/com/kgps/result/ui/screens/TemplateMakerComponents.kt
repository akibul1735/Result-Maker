package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.TemplateAlign
import com.kgps.result.TemplateDataSource
import com.kgps.result.TemplateFetchGroup
import com.kgps.result.ai.DirectGeminiAiRepository
import com.kgps.result.ai.GeminiApiConfig
import com.kgps.result.bn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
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
import kotlinx.coroutines.launch

@Composable
internal fun TmCollapsibleGroupCard(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String = "",
    badgeText: String? = null,
    badgeBg: Color = TealSoft,
    badgeFg: Color = TealDark,
    iconTint: Color = TealPrimary,
    iconBg: Color = TealSoft,
    testTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (expanded) TealPrimary.copy(alpha = 0.4f) else SlateOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth().let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(iconBg, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (summary.isNotBlank()) {
                        Text(
                            text = summary,
                            fontSize = 10.5.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!badgeText.isNullOrBlank()) {
                    Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = badgeText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeFg,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "সংকুচিত করুন" else "বিস্তারিত দেখুন",
                    tint = if (expanded) TealPrimary else SlateMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
internal fun TmTabExpandBar(
    hint: String,
    allExpanded: Boolean,
    onToggleAll: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = hint,
            fontSize = 10.5.sp,
            color = SlateMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 2.dp)
        )
        TextButton(
            onClick = onToggleAll,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(
                text = if (allExpanded) "সব গুটিয়ে রাখুন" else "সব খুলুন",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TealPrimary
            )
        }
    }
}

private data class TmModelChoice(
    val id: String,
    val subtitle: String,
    val isCustom: Boolean
)

@Composable
internal fun TmAiModelPickerDialog(
    isApiKeyConfigured: Boolean,
    preferredModelId: String,
    globalSelectedModel: String,
    onSelectModel: (modelId: String, alsoSaveAsAppDefault: Boolean) -> Unit,
    onOpenAiSettings: () -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var orderedModels by remember { mutableStateOf(GeminiApiConfig.getOrderedModels(ctx)) }
    var cachedModels by remember { mutableStateOf(GeminiApiConfig.getCachedModels(ctx)) }
    var customModels by remember { mutableStateOf(GeminiApiConfig.getCustomModels(ctx)) }
    var customInput by remember { mutableStateOf(preferredModelId.ifBlank { globalSelectedModel }) }
    var searchQuery by remember { mutableStateOf("") }
    var saveAsGlobalDefault by remember { mutableStateOf(false) }
    var isFetching by remember { mutableStateOf(false) }
    var fetchStatus by remember { mutableStateOf<String?>(null) }

    val allChoices = remember(orderedModels, cachedModels, customModels, preferredModelId) {
        val seen = linkedSetOf<String>()
        val out = mutableListOf<TmModelChoice>()
        val cachedMap = cachedModels.associateBy { it.id }
        val customSet = customModels.toSet()

        fun addIfNew(id: String, tag: String) {
            val clean = id.trim().removePrefix("models/").trim()
            if (clean.isBlank() || !seen.add(clean)) return
            val label = cachedMap[clean]?.displayName?.takeIf { it.isNotBlank() && !it.equals(clean, true) }
            val sub = listOfNotNull(tag.takeIf { it.isNotBlank() }, label).joinToString(" · ")
            out.add(TmModelChoice(clean, sub, isCustom = clean in customSet))
        }

        if (preferredModelId.isNotBlank()) addIfNew(preferredModelId, "নির্বাচিত")
        orderedModels.forEachIndexed { idx, id -> addIfNew(id, if (idx == 0) "অ্যাপের ১ম মডেল" else "অ্যাপের বিকল্প") }
        customModels.forEach { addIfNew(it, "কাস্টম") }
        cachedModels.forEach { addIfNew(it.id, if (it.id.contains("flash", true)) "দ্রুত · লাইভ" else "লাইভ") }
        out
    }

    val filteredChoices = remember(allChoices, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) allChoices
        else allChoices.filter { it.id.contains(q, true) || it.subtitle.contains(q, true) }
    }

    fun applyAndClose(rawId: String) {
        val clean = rawId.trim().removePrefix("models/").trim()
        if (clean.isNotEmpty() && clean !in cachedModels.map { it.id }.toSet()) {
            customModels = GeminiApiConfig.rememberCustomModel(ctx, clean)
        }
        onSelectModel(clean, saveAsGlobalDefault)
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("template_maker_model_picker_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(20.dp))
                Text("AI মডেল নির্বাচন ও এডিট", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateText)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isApiKeyConfigured) {
                    Surface(
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "আগে আপনার Gemini API Key সেট করুন, তারপর মডেল ফেচ বা নির্বাচন করতে পারবেন।",
                                fontSize = 11.5.sp,
                                color = SlateText
                            )
                            Button(
                                onClick = { onDismiss(); onOpenAiSettings() },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberNotice),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("API Key সেট করুন", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                            }
                        }
                    }
                } else {
                    Button(
                        enabled = !isFetching,
                        onClick = {
                            val key = GeminiApiConfig.getApiKey(ctx)
                            isFetching = true
                            fetchStatus = null
                            scope.launch {
                                val res = DirectGeminiAiRepository.fetchModelsOnly(key)
                                res.onSuccess { list ->
                                    GeminiApiConfig.saveCachedModels(ctx, list)
                                    cachedModels = list
                                    orderedModels = GeminiApiConfig.getOrderedModels(ctx)
                                    val msg = "${bn(list.size.toString())}টি লাইভ মডেল পাওয়া গেছে"
                                    fetchStatus = msg
                                    onShowMessage(msg)
                                }.onFailure { err ->
                                    fetchStatus = err.message ?: "মডেল আনা যায়নি"
                                }
                                isFetching = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_fetch_models_btn")
                    ) {
                        if (isFetching) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("মডেল আনা হচ্ছে...", fontSize = 12.sp, color = Color.White)
                        } else {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("লাইভ মডেল আনুন (Fetch)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                        }
                    }
                    if (!fetchStatus.isNullOrBlank()) {
                        Text(fetchStatus.orEmpty(), fontSize = 11.sp, color = IndigoOffice)
                    }
                }

                // Edit / custom model ID row
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { customInput = it },
                    label = { Text("মডেল ID লিখুন বা এডিট করুন", fontSize = 11.sp) },
                    placeholder = { Text("যেমন: gemini-2.5-flash", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("template_maker_custom_model_input")
                )
                OutlinedButton(
                    enabled = customInput.trim().isNotEmpty(),
                    onClick = { applyAndClose(customInput) },
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_apply_custom_model_btn")
                ) {
                    Text("এই মডেলটি ব্যবহার করুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice)
                }

                SummarySwitchRow(
                    title = "অ্যাপের মূল মডেল হিসেবেও সেট করুন",
                    subtitle = "বন্ধ থাকলে শুধু টেমপ্লেট মেকারেই কাজ করবে",
                    checked = saveAsGlobalDefault,
                    onCheckedChange = { saveAsGlobalDefault = it }
                )

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))

                // Default app model option
                val isDefaultSelected = preferredModelId.isBlank()
                ModelOptionRow(
                    title = "অ্যাপের ডিফল্ট মডেল",
                    subtitle = globalSelectedModel.ifBlank { "সেটিংসে কোনো মডেল নির্বাচন করা নেই" },
                    selected = isDefaultSelected,
                    canDelete = false,
                    onClick = { onSelectModel("", false); onDismiss() },
                    onEdit = if (globalSelectedModel.isNotBlank()) ({ customInput = globalSelectedModel }) else null,
                    onDelete = null
                )

                if (allChoices.size > 6) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("মডেল খুঁজুন", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (filteredChoices.isEmpty()) {
                    Text(
                        "তালিকায় কোনো মডেল নেই। উপরে 'লাইভ মডেল আনুন' চাপুন অথবা সরাসরি মডেল ID লিখুন।",
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        filteredChoices.take(30).forEach { choice ->
                            ModelOptionRow(
                                title = choice.id,
                                subtitle = choice.subtitle,
                                selected = preferredModelId.equals(choice.id, ignoreCase = true),
                                canDelete = choice.isCustom,
                                onClick = { applyAndClose(choice.id) },
                                onEdit = { customInput = choice.id },
                                onDelete = {
                                    onRequestConfirm(
                                        TmConfirmAction(
                                            title = "কাস্টম মডেল মুছবেন?",
                                            message = "\"${choice.id}\" তালিকা থেকে মুছে ফেলা হবে।",
                                            confirmLabel = "মুছুন",
                                            isDestructive = true,
                                            onConfirm = {
                                                customModels = GeminiApiConfig.removeCustomModel(ctx, choice.id)
                                                if (preferredModelId.equals(choice.id, true)) {
                                                    onSelectModel("", false)
                                                }
                                                onShowMessage("কাস্টম মডেল মুছে ফেলা হয়েছে")
                                            }
                                        )
                                    )
                                }
                            )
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
            TextButton(
                onClick = { onDismiss(); onOpenAiSettings() },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("AI সেটিংস")
            }
        }
    )
}

@Composable
private fun ModelOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    canDelete: Boolean,
    onClick: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    Surface(
        color = if (selected) IndigoSoft else SlateBg,
        border = BorderStroke(1.dp, if (selected) IndigoOffice else SlateOutline),
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 8.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) IndigoOffice else SlateMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                Text(
                    text = title,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) IndigoOffice else SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 9.5.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "মডেল ID এডিট করুন", tint = SlateMuted, modifier = Modifier.size(16.dp))
                }
            }
            if (canDelete && onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "কাস্টম মডেল মুছুন", tint = RoseDanger, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TmFetchDataDialog(
    dataSource: TemplateDataSource,
    overrideCount: Int,
    fieldOverrideCount: Int,
    excludedRowCount: Int,
    customRowCount: Int,
    hiddenColumnCount: Int,
    detectedSampleCount: Int,
    enabledGroups: Set<TemplateFetchGroup>,
    onToggleGroup: (TemplateFetchGroup, Boolean) -> Unit,
    onReplaceSamplesWithOwn: () -> Unit,
    onOpenSourceTab: () -> Unit,
    onRefreshKeepEdits: () -> Unit,
    onResetAndFetch: () -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit,
    onDismiss: () -> Unit
) {
    val hasManualChanges = overrideCount > 0 || fieldOverrideCount > 0 ||
        excludedRowCount > 0 || customRowCount > 0 || hiddenColumnCount > 0
    val detailParts = buildList {
        if (fieldOverrideCount > 0) add("${bn(fieldOverrideCount.toString())}টি তথ্য এডিট")
        if (overrideCount > 0) add("${bn(overrideCount.toString())}টি ঘর এডিট")
        if (customRowCount > 0) add("${bn(customRowCount.toString())}টি নতুন সারি")
        if (excludedRowCount > 0) add("${bn(excludedRowCount.toString())}টি বাদ দেওয়া সারি")
        if (hiddenColumnCount > 0) add("${bn(hiddenColumnCount.toString())}টি লুকানো কলাম")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("template_maker_fetch_dialog"),
        title = { Text("অ্যাপের ডেটা ফেচ ও বাছাই", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateText) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "উৎস: ${dataSource.labelBn}। নিচ থেকে কোন কোন অংশ অ্যাপ থেকে অটো-ফেচ হবে তা চালু বা বন্ধ করতে পারবেন।",
                    fontSize = 12.sp,
                    color = SlateText
                )

                Text(
                    text = "যে অংশগুলো অ্যাপ থেকে ফেচ হবে:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealDark
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TemplateFetchGroup.entries.forEach { group ->
                        val active = group in enabledGroups
                        Surface(
                            onClick = { onToggleGroup(group, !active) },
                            color = if (active) TealSoft else SlateBg,
                            border = BorderStroke(1.dp, if (active) TealPrimary else SlateOutline),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (active) TealPrimary else SlateMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = group.labelBn,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) TealDark else SlateMuted
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    enabled = enabledGroups.isNotEmpty(),
                    onClick = {
                        onDismiss()
                        onRequestConfirm(
                            TmConfirmAction(
                                title = "অন্য স্কুলের তথ্য বদলাবেন?",
                                message = if (detectedSampleCount > 0) {
                                    "শনাক্তকৃত ${bn(detectedSampleCount.toString())}টি নমুনা তথ্য ও পরিচিত ঘর চালু থাকা গ্রুপের নিজস্ব ডেটা টোকেনে বদলে যাবে।"
                                } else {
                                    "টেমপ্লেটে থাকা পরিচিত স্কুলের নাম ও তথ্য-লাইনের মান চালু থাকা গ্রুপের নিজস্ব ডেটা টোকেনে বদলে যাবে।"
                                },
                                confirmLabel = "বদলান",
                                isDestructive = false,
                                onConfirm = onReplaceSamplesWithOwn
                            )
                        )
                    },
                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_fetch_replace_samples_btn")
                ) {
                    Icon(Icons.Rounded.FindReplace, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("নমুনা তথ্য নিজের ডেটায় বদলান", color = IndigoOffice, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                }

                OutlinedButton(
                    onClick = { onDismiss(); onOpenSourceTab() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_fetch_open_source_btn")
                ) {
                    Icon(Icons.Rounded.PersonSearch, contentDescription = null, tint = TealDark, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("শিক্ষার্থী / উৎস বাছুন ও এডিট", color = TealDark, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                }

                if (hasManualChanges) {
                    Surface(
                        color = EmeraldSoft.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "বর্তমানে রয়েছে: ${detailParts.joinToString(", ")}। চাইলে এগুলো রেখেই রিফ্রেশ করতে পারেন বা সব রিসেট করতে পারেন।",
                            fontSize = 11.sp,
                            color = EmeraldGrade,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onRequestConfirm(
                                TmConfirmAction(
                                    title = "সব রিসেট ও নতুন করে ফেচ করবেন?",
                                    message = "আপনার সব ম্যানুয়াল ঘর এডিট, তথ্য এডিট, কাস্টম সারি, বাদ দেওয়া সারি ও লুকানো কলাম মুছে গিয়ে অ্যাপের মূল ডেটা বসবে।",
                                    confirmLabel = "রিসেট করুন",
                                    isDestructive = true,
                                    onConfirm = onResetAndFetch
                                )
                            )
                        },
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_fetch_reset_btn")
                    ) {
                        Text("সব রিসেট ও নতুন করে ফেচ করুন", color = RoseDanger, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDismiss(); onRefreshKeepEdits() },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier.heightIn(min = 48.dp).testTag("template_maker_fetch_keep_btn")
            ) {
                Text(
                    text = if (hasManualChanges) "রিফ্রেশ (এডিট রাখুন)" else "ফেচ করুন",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("বাতিল")
            }
        }
    )
}

internal data class TmConfirmAction(
    val title: String,
    val message: String,
    val confirmLabel: String = "নিশ্চিত করুন",
    val isDestructive: Boolean = true,
    val onConfirm: () -> Unit
)

@Composable
internal fun TmConfirmDialog(
    action: TmConfirmAction,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("template_maker_confirm_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = if (action.isDestructive) RoseDanger else TealPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Text(action.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateText)
            }
        },
        text = {
            Text(action.message, fontSize = 12.5.sp, color = SlateText, lineHeight = 18.sp)
        },
        confirmButton = {
            Button(
                onClick = {
                    val run = action.onConfirm
                    onDismiss()
                    run()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (action.isDestructive) RoseDanger else TealPrimary
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("template_maker_confirm_ok_btn")
            ) {
                Text(action.confirmLabel, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("বাতিল", fontSize = 12.5.sp)
            }
        }
    )
}

internal fun tmAlignShortBn(align: TemplateAlign): String = when (align) {
    TemplateAlign.LEFT -> "বাম"
    TemplateAlign.CENTER -> "মাঝ"
    TemplateAlign.RIGHT -> "ডান"
    TemplateAlign.JUSTIFY -> "দুই পাশে"
}

internal fun tmAlignNextBasic(align: TemplateAlign): TemplateAlign = when (align) {
    TemplateAlign.LEFT -> TemplateAlign.CENTER
    TemplateAlign.CENTER -> TemplateAlign.RIGHT
    TemplateAlign.RIGHT, TemplateAlign.JUSTIFY -> TemplateAlign.LEFT
}

internal fun tmShortModelLabel(modelId: String): String {
    val clean = modelId.trim().removePrefix("models/").trim()
    return if (clean.isEmpty()) "মডেল বাছুন" else clean.removePrefix("gemini-").ifBlank { clean }
}

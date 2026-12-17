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
import java.util.Locale
import kotlin.math.roundToInt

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
        border = BorderStroke(1.dp, if (expanded) TealPrimary.copy(alpha = 0.35f) else SlateOutline),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth().let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(iconBg, RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (summary.isNotBlank()) {
                        Text(
                            text = summary,
                            fontSize = 11.sp,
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "বন্ধ করুন" else "খুলুন",
                    tint = if (expanded) TealPrimary else SlateMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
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
            fontSize = 11.sp,
            color = SlateMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 2.dp)
        )
        TextButton(
            onClick = onToggleAll,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(
                text = if (allExpanded) "সব বন্ধ" else "সব খুলুন",
                fontSize = 11.5.sp,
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
    var showAdvanced by remember { mutableStateOf(false) }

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
        orderedModels.forEachIndexed { idx, id -> addIfNew(id, if (idx == 0) "প্রধান মডেল" else "বিকল্প") }
        customModels.forEach { addIfNew(it, "নিজের যোগ করা") }
        cachedModels.forEach { addIfNew(it.id, if (it.id.contains("flash", true)) "দ্রুত" else "সাধারণ") }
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
                Icon(Icons.Rounded.Key, contentDescription = null, tint = if (isApiKeyConfigured) TealPrimary else AmberNotice, modifier = Modifier.size(20.dp))
                Text("API ও AI সেটিংস", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = SlateText)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Compact API status row
                Surface(
                    color = if (isApiKeyConfigured) EmeraldSoft.copy(alpha = 0.7f) else AmberBg,
                    border = BorderStroke(1.dp, if (isApiKeyConfigured) EmeraldGrade.copy(alpha = 0.35f) else AmberBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isApiKeyConfigured) Icons.Rounded.CheckCircle else Icons.Rounded.Key,
                            contentDescription = null,
                            tint = if (isApiKeyConfigured) EmeraldGrade else AmberNotice,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isApiKeyConfigured) "API সংযোগ চালু আছে" else "API Key সেট করা নেই",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isApiKeyConfigured) EmeraldGrade else SlateText
                            )
                            Text(
                                text = if (isApiKeyConfigured) "ছবি দেখে ফরমেট তৈরি করা যাবে" else "ছবি স্ক্যান করতে API Key দিন",
                                fontSize = 10.5.sp,
                                color = SlateMuted
                            )
                        }
                        if (isApiKeyConfigured) {
                            TextButton(
                                onClick = { onDismiss(); onOpenAiSettings() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("বদলান", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                            }
                        } else {
                            Button(
                                onClick = { onDismiss(); onOpenAiSettings() },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberNotice),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("সেট করুন", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color.White)
                            }
                        }
                    }
                }

                // AI model header + refresh button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp))
                        Text("AI মডেল বাছুন", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = SlateText)
                    }
                    if (isApiKeyConfigured) {
                        TextButton(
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
                                        val msg = "${bn(list.size.toString())}টি মডেল পাওয়া গেছে"
                                        fetchStatus = msg
                                        onShowMessage(msg)
                                    }.onFailure { err ->
                                        fetchStatus = err.message ?: "মডেলের তালিকা আনা যায়নি"
                                    }
                                    isFetching = false
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("template_maker_fetch_models_btn")
                        ) {
                            if (isFetching) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = IndigoOffice)
                                Spacer(Modifier.width(6.dp))
                                Text("আনা হচ্ছে...", fontSize = 11.sp, color = IndigoOffice)
                            } else {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("তালিকা আনুন", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IndigoOffice)
                            }
                        }
                    }
                }
                if (!fetchStatus.isNullOrBlank()) {
                    Text(fetchStatus.orEmpty(), fontSize = 11.sp, color = IndigoOffice)
                }

                // Default app model option
                val isDefaultSelected = preferredModelId.isBlank()
                ModelOptionRow(
                    title = "অ্যাপের সাধারণ মডেল",
                    subtitle = globalSelectedModel.ifBlank { "মূল সেটিংসে এখনো কোনো মডেল নেই" },
                    selected = isDefaultSelected,
                    canDelete = false,
                    onClick = { onSelectModel("", false); onDismiss() },
                    onEdit = if (globalSelectedModel.isNotBlank()) ({ customInput = globalSelectedModel; showAdvanced = true }) else null,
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
                        if (isApiKeyConfigured) "কোনো মডেল নেই। উপরে 'তালিকা আনুন' ট্যাপ করুন অথবা নিচে নিজে নাম লিখুন।"
                        else "API Key চালু করলে এখান থেকে মডেল বেছে নিতে পারবেন।",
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
                                onEdit = { customInput = choice.id; showAdvanced = true },
                                onDelete = {
                                    onRequestConfirm(
                                        TmConfirmAction(
                                            title = "যোগ করা মডেল মুছবেন?",
                                            message = "\"${choice.id}\" তালিকা থেকে মুছে ফেলা হবে।",
                                            confirmLabel = "মুছুন",
                                            isDestructive = true,
                                            onConfirm = {
                                                customModels = GeminiApiConfig.removeCustomModel(ctx, choice.id)
                                                if (preferredModelId.equals(choice.id, true)) {
                                                    onSelectModel("", false)
                                                }
                                                onShowMessage("মডেলটি মুছে ফেলা হয়েছে")
                                            }
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))

                // Collapsible manual model entry & global default switch
                Surface(
                    onClick = { showAdvanced = !showAdvanced },
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "নিজে মডেলের নাম লিখুন (বাড়তি)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateText
                        )
                        Icon(
                            imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showAdvanced) "বন্ধ করুন" else "খুলুন",
                            tint = SlateMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = customInput,
                            onValueChange = { customInput = it },
                            label = { Text("মডেলের নাম লিখুন", fontSize = 11.sp) },
                            placeholder = { Text("যেমন: gemini-2.5-flash", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("template_maker_custom_model_input")
                        )
                        SummarySwitchRow(
                            title = "পুরো অ্যাপের জন্যই এই মডেল রাখুন",
                            subtitle = "বন্ধ থাকলে শুধু টেমপ্লেট মেকারে কাজ করবে",
                            checked = saveAsGlobalDefault,
                            onCheckedChange = { saveAsGlobalDefault = it }
                        )
                        OutlinedButton(
                            enabled = customInput.trim().isNotEmpty(),
                            onClick = { applyAndClose(customInput) },
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_apply_custom_model_btn")
                        ) {
                            Text("এই মডেল ব্যবহার করুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice)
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
                Text("পূর্ণ সেটিংস")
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
                    Icon(Icons.Rounded.Edit, contentDescription = "মডেলের নাম এডিট করুন", tint = SlateMuted, modifier = Modifier.size(16.dp))
                }
            }
            if (canDelete && onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "মডেল মুছুন", tint = RoseDanger, modifier = Modifier.size(16.dp))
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
        if (fieldOverrideCount > 0) add("${bn(fieldOverrideCount.toString())}টি তথ্য বদলানো")
        if (overrideCount > 0) add("${bn(overrideCount.toString())}টি ঘর বদলানো")
        if (customRowCount > 0) add("${bn(customRowCount.toString())}টি নতুন সারি")
        if (excludedRowCount > 0) add("${bn(excludedRowCount.toString())}টি বাদ দেওয়া সারি")
        if (hiddenColumnCount > 0) add("${bn(hiddenColumnCount.toString())}টি বাদ দেওয়া কলাম")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("template_maker_fetch_dialog"),
        title = { Text("নতুন করে তথ্য আনুন", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = SlateText) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    text = "বর্তমান তালিকা: ${dataSource.labelBn}। কোন কোন তথ্য অ্যাপ থেকে নিজে থেকেই বসবে, নিচে চালু বা বন্ধ রাখুন।",
                    fontSize = 12.sp,
                    color = SlateText
                )

                Text(
                    text = "যে তথ্যগুলো নিজে থেকেই বসবে:",
                    fontSize = 11.5.sp,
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
                                    "টেমপ্লেটে পাওয়া ${bn(detectedSampleCount.toString())}টি নমুনা লেখা ও পরিচিত ঘর বদলে আপনার আসল তথ্য বসবে।"
                                } else {
                                    "টেমপ্লেটে থাকা স্কুলের নাম ও পরিচিত লেখাগুলো বদলে আপনার আসল তথ্য বসবে।"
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
                    Text("নমুনা লেখা বদলে নিজের তথ্য বসান", color = IndigoOffice, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                }

                OutlinedButton(
                    onClick = { onDismiss(); onOpenSourceTab() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_fetch_open_source_btn")
                ) {
                    Icon(Icons.Rounded.PersonSearch, contentDescription = null, tint = TealDark, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("শিক্ষার্থী বা তথ্যের তালিকা বাছুন", color = TealDark, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                }

                if (hasManualChanges) {
                    Surface(
                        color = EmeraldSoft.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "আপনার পরিবর্তন রয়েছে: ${detailParts.joinToString(", ")}। চাইলে এগুলো রেখেই তথ্য হালনাগাদ করতে পারেন বা সব মুছে আগের তথ্য আনতে পারেন।",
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
                                    title = "সব পরিবর্তন মুছে নতুন তথ্য আনবেন?",
                                    message = "আপনার হাতে লেখা সব পরিবর্তন, নতুন যোগ করা সারি এবং বাদ দেওয়া সারি ও কলাম মুছে অ্যাপের আসল তথ্য বসবে।",
                                    confirmLabel = "হ্যাঁ, মুছে আনুন",
                                    isDestructive = true,
                                    onConfirm = onResetAndFetch
                                )
                            )
                        },
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_fetch_reset_btn")
                    ) {
                        Text("সব পরিবর্তন মুছে নতুন তথ্য আনুন", color = RoseDanger, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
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
                    text = if (hasManualChanges) "হালনাগাদ (লেখা রাখুন)" else "তথ্য আনুন",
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
    TemplateAlign.LEFT -> "বামে"
    TemplateAlign.CENTER -> "মাঝে"
    TemplateAlign.RIGHT -> "ডানে"
    TemplateAlign.JUSTIFY -> "সমান"
}

internal fun tmAlignNextBasic(align: TemplateAlign): TemplateAlign = when (align) {
    TemplateAlign.LEFT -> TemplateAlign.CENTER
    TemplateAlign.CENTER -> TemplateAlign.RIGHT
    TemplateAlign.RIGHT, TemplateAlign.JUSTIFY -> TemplateAlign.LEFT
}

internal fun tmShortModelLabel(modelId: String): String {
    val clean = modelId.trim().removePrefix("models/").trim()
    return if (clean.isEmpty()) "মডেল দিন" else clean.removePrefix("gemini-").ifBlank { clean }
}

internal fun tmNum(value: Float, decimals: Int = 0): String = when {
    decimals <= 0 -> bn(value.roundToInt().toString())
    else -> bn(String.format(Locale.US, "%.${decimals}f", value))
}

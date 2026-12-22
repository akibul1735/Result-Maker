package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ResultSummaryLogoColorMode
import com.kgps.result.SavedTemplate
import com.kgps.result.TemplateLogoPosition
import com.kgps.result.TemplateLogoSlot
import com.kgps.result.TemplateLogoSource
import com.kgps.result.TemplateLogoVAlign
import com.kgps.result.TemplateMakerPdfGen
import com.kgps.result.bn
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToInt

private const val MAX_TEMPLATE_LOGOS = 6

internal fun nextAvailableLogoPosition(existing: List<TemplateLogoSlot>): TemplateLogoPosition {
    val used = existing.map { it.position }.toSet()
    val preferred = listOf(
        TemplateLogoPosition.TOP_LEFT,
        TemplateLogoPosition.TOP_RIGHT,
        TemplateLogoPosition.TOP_CENTER,
        TemplateLogoPosition.BOTTOM_LEFT,
        TemplateLogoPosition.BOTTOM_RIGHT,
        TemplateLogoPosition.BOTTOM_CENTER
    )
    return preferred.firstOrNull { it !in used } ?: TemplateLogoPosition.TOP_CENTER
}

internal fun scaleLogoProportionally(slot: TemplateLogoSlot, widthDelta: Float): TemplateLogoSlot {
    val curW = slot.safeWidthPt
    val curH = slot.safeHeightPt
    val ratio = if (curW > 1f) curH / curW else 1f
    val candW = (curW + widthDelta).coerceIn(18f, 360f)
    val candH = (candW * ratio).coerceIn(18f, 360f)
    val finalW = if (ratio > 0.01f) (candH / ratio).coerceIn(18f, 360f) else candW
    return slot.copy(
        widthPt = finalW.roundToInt().toFloat().coerceIn(18f, 360f),
        heightPt = candH.roundToInt().toFloat().coerceIn(18f, 360f)
    )
}

@Composable
internal fun TemplateMakerLogosSection(
    template: SavedTemplate,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onPickLogoForSlot: (slotId: String?) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit
) {
    val slots = remember(template.useCustomLogoSlots, template.logoSlots, template.showLeftLogo, template.showRightLogo, template.leftLogoAsset, template.rightLogoAsset, template.logoSizePt) {
        template.resolvedLogoSlots()
    }
    val hasAnyRenderable = slots.any { it.hasRenderableSource }

    fun updateSlots(next: List<TemplateLogoSlot>, ensureHeaderVisible: Boolean = false) {
        val updated = template.withLogoSlots(next)
        onUpdateTemplate(if (ensureHeaderVisible && !updated.showHeader) updated.copy(showHeader = true) else updated)
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hasAnyRenderable) {
            SummarySegmentedRow(
                label = "সিল ও লোগোর রঙ",
                options = ResultSummaryLogoColorMode.entries,
                selected = template.logoColorMode,
                optionLabel = { it.labelBn },
                onSelect = { onUpdateTemplate(template.copy(logoColorMode = it)) }
            )
        }

        if (slots.isEmpty()) {
            Surface(
                color = SlateBg,
                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "কোনো সিল বা লোগো যোগ করা নেই। চাইলে নিচ থেকে যুক্ত করুন।",
                    fontSize = 11.5.sp,
                    color = SlateMuted,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }
        } else {
            slots.forEach { slot ->
                TmLogoSlotCard(
                    slot = slot,
                    showHeader = template.showHeader,
                    onChange = { nextSlot ->
                        updateSlots(slots.map { if (it.id == slot.id) nextSlot else it })
                    },
                    onPickImage = { onPickLogoForSlot(slot.id) },
                    onRequestDelete = {
                        val titleText = if (slot.isPendingNew) {
                            slot.detectedLabel.ifBlank { "নতুন লোগোর জায়গা" }
                        } else {
                            slot.source.shortBn
                        }
                        onRequestConfirm(
                            TmConfirmAction(
                                title = "লোগো বাদ দেবেন?",
                                message = "\"$titleText\" (${slot.position.shortBn}) এই টেমপ্লেট থেকে বাদ দেওয়া হবে।",
                                confirmLabel = "বাদ দিন",
                                isDestructive = true,
                                onConfirm = {
                                    updateSlots(slots.filterNot { it.id == slot.id })
                                }
                            )
                        )
                    }
                )
            }
        }

        if (slots.size < MAX_TEMPLATE_LOGOS) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onPickLogoForSlot(null) },
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 48.dp)
                        .testTag("template_maker_attach_new_logo_btn")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("নতুন লোগো দিন", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        val pos = nextAvailableLogoPosition(slots)
                        val defaultSource = if (slots.none { it.source == TemplateLogoSource.GOVT_SEAL }) {
                            TemplateLogoSource.GOVT_SEAL
                        } else {
                            TemplateLogoSource.DPE_LOGO
                        }
                        val added = TemplateLogoSlot(
                            id = "lg_${UUID.randomUUID().toString().take(6)}",
                            enabled = true,
                            source = defaultSource,
                            position = pos,
                            widthPt = 48f,
                            heightPt = 48f
                        )
                        updateSlots(slots + added, ensureHeaderVisible = pos.isHeaderPosition)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("template_maker_add_builtin_logo_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("সিল / লোগো", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun TmLogoSlotCard(
    slot: TemplateLogoSlot,
    showHeader: Boolean,
    onChange: (TemplateLogoSlot) -> Unit,
    onPickImage: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val ctx = LocalContext.current
    var expanded by remember(slot.id) { mutableStateOf(false) }
    val thumb by produceState<ImageBitmap?>(initialValue = null, slot.source, slot.localFileName) {
        value = withContext(Dispatchers.IO) {
            TemplateMakerPdfGen.loadSlotThumbnailBitmap(ctx.applicationContext, slot)?.asImageBitmap()
        }
    }

    val isPending = slot.isPendingNew
    val hiddenByHeader = slot.position.isHeaderPosition && !showHeader
    val cardBg = if (isPending) AmberBg else SlateBg
    val cardBorder = when {
        isPending -> AmberBorder
        expanded -> TealPrimary.copy(alpha = 0.5f)
        else -> SlateOutline
    }

    Surface(
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("template_maker_logo_card_${slot.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clickable { expanded = !expanded }
                    .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color.White,
                    border = BorderStroke(1.dp, if (isPending) AmberBorder else SlateOutline.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(3.dp)) {
                        when {
                            thumb != null -> Image(
                                bitmap = thumb!!,
                                contentDescription = slot.source.shortBn,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp))
                            )
                            isPending -> Icon(
                                Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "নতুন লোগো",
                                tint = AmberNotice,
                                modifier = Modifier.size(22.dp)
                            )
                            slot.source == TemplateLogoSource.ATTACHED_IMAGE -> Icon(
                                Icons.Rounded.Image,
                                contentDescription = "ছবি দেওয়া হয়নি",
                                tint = SlateMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            else -> Icon(
                                Icons.Rounded.Verified,
                                contentDescription = slot.source.shortBn,
                                tint = TealPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    val title = if (isPending) {
                        slot.detectedLabel.takeIf { it.isNotBlank() }?.let { "নতুন লোগো: $it" } ?: "নতুন লোগো (ফাঁকা)"
                    } else {
                        slot.source.shortBn
                    }
                    Text(
                        text = title,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPending) AmberNotice else if (slot.enabled) SlateText else SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val sizeText = "${tmNum(slot.safeWidthPt)}×${tmNum(slot.safeHeightPt)}"
                    val statusSuffix = when {
                        isPending -> "না দিলে ফাঁকা থাকবে"
                        slot.source == TemplateLogoSource.ATTACHED_IMAGE && slot.localFileName.isBlank() -> "ছবি বাছুন"
                        hiddenByHeader -> "প্যাড বন্ধ আছে"
                        !slot.enabled -> "বন্ধ"
                        else -> ""
                    }
                    val sub = buildString {
                        append("${slot.position.shortBn} · মাপ $sizeText")
                        if (slot.behindText) append(" · জলছাপ")
                        if (slot.safeOpacity < 0.99f) append(" · ${bn((slot.safeOpacity * 100f).roundToInt().toString())}%")
                        if (statusSuffix.isNotEmpty()) append(" · $statusSuffix")
                    }
                    Text(
                        text = sub,
                        fontSize = 10.5.sp,
                        color = if (isPending) AmberNotice.copy(alpha = 0.85f) else SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isPending) {
                    Surface(
                        onClick = onPickImage,
                        color = AmberNotice,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("template_maker_attach_logo_${slot.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text("ছবি দিন", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                } else {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "বন্ধ করুন" else "খুলুন",
                        tint = SlateMuted,
                        modifier = Modifier.padding(end = 4.dp).size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = if (isPending) AmberBorder.copy(alpha = 0.6f) else SlateOutline.copy(alpha = 0.6f))
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isPending) {
                            Text(
                                text = "ছবিতে এই জায়গায় একটি নতুন লোগো পাওয়া গেছে। না দিলে কাগজে কিছু বসবে না; চাইলে গ্যালারি থেকে ছবি সংযুক্ত করুন।",
                                fontSize = 11.sp,
                                color = SlateText,
                                lineHeight = 15.sp
                            )
                            Button(
                                onClick = onPickImage,
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("গ্যালারি থেকে লোগো সংযুক্ত করুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            CompactOptionDropdown(
                                label = "অথবা অ্যাপের লোগো বসান",
                                valueText = "বাছাই করুন",
                                options = TemplateLogoSource.PICKABLE,
                                isSelected = { false },
                                optionLabel = { it.labelBn },
                                onSelect = { chosen ->
                                    if (chosen == TemplateLogoSource.ATTACHED_IMAGE) {
                                        onPickImage()
                                    } else {
                                        onChange(slot.copy(source = chosen, enabled = true, detectedLabel = ""))
                                    }
                                }
                            )
                        } else {
                            if (hiddenByHeader) {
                                Text(
                                    text = "উপরের প্যাড বন্ধ আছে। এটি দেখাতে উপরে \"উপরের স্কুলের নাম ও সিল দেখান\" চালু করুন বা নিচে অবস্থান বদলান।",
                                    fontSize = 10.5.sp,
                                    color = AmberNotice,
                                    lineHeight = 14.sp
                                )
                            }
                            SummarySwitchRow(
                                title = "এই লোগো দেখান",
                                checked = slot.enabled,
                                onCheckedChange = { onChange(slot.copy(enabled = it)) }
                            )
                            CompactOptionDropdown(
                                label = "কোন লোগো বসবে",
                                valueText = slot.source.labelBn,
                                options = TemplateLogoSource.PICKABLE,
                                isSelected = { it == slot.source },
                                optionLabel = { it.labelBn },
                                onSelect = { chosen ->
                                    if (chosen == TemplateLogoSource.ATTACHED_IMAGE && slot.localFileName.isBlank()) {
                                        onPickImage()
                                    } else {
                                        onChange(slot.copy(source = chosen, enabled = true))
                                    }
                                }
                            )
                            if (slot.source == TemplateLogoSource.ATTACHED_IMAGE) {
                                OutlinedButton(
                                    onClick = onPickImage,
                                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("template_maker_replace_logo_${slot.id}")
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (slot.localFileName.isBlank()) "গ্যালারি থেকে ছবি দিন" else "অন্য ছবি বদলান",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TealDark
                                    )
                                }
                            }
                        }

                        CompactOptionDropdown(
                            label = "অবস্থান",
                            valueText = slot.position.labelBn,
                            options = TemplateLogoPosition.entries,
                            isSelected = { it == slot.position },
                            optionLabel = { it.labelBn },
                            onSelect = { pos ->
                                val resetX = if (pos == TemplateLogoPosition.CUSTOM) 0f else slot.offsetXPt
                                onChange(slot.copy(position = pos, offsetXPt = if (pos.isHeaderPosition == slot.position.isHeaderPosition) resetX else 0f, offsetYPt = 0f))
                            }
                        )

                        SummarySwitchRow(
                            title = "চওড়া-উচ্চতা একসাথে বদলান",
                            checked = slot.lockAspect,
                            onCheckedChange = { onChange(slot.copy(lockAspect = it)) }
                        )

                        if (slot.lockAspect) {
                            val step = if (slot.behindText) 12f else 4f
                            SummaryStepperRow(
                                label = "আকার",
                                valueText = tmNum(maxOf(slot.safeWidthPt, slot.safeHeightPt)),
                                onDecrement = { onChange(scaleLogoProportionally(slot, -step)) },
                                onIncrement = { onChange(scaleLogoProportionally(slot, step)) },
                                canDecrement = slot.safeWidthPt > 18.5f && slot.safeHeightPt > 18.5f,
                                canIncrement = slot.safeWidthPt < 359.5f && slot.safeHeightPt < 359.5f
                            )
                        } else {
                            val step = if (slot.behindText) 12f else 4f
                            SummaryStepperRow(
                                label = "চওড়া",
                                valueText = tmNum(slot.safeWidthPt),
                                onDecrement = { onChange(slot.copy(widthPt = (slot.safeWidthPt - step).coerceAtLeast(18f))) },
                                onIncrement = { onChange(slot.copy(widthPt = (slot.safeWidthPt + step).coerceAtMost(360f))) },
                                canDecrement = slot.safeWidthPt > 18.5f,
                                canIncrement = slot.safeWidthPt < 359.5f
                            )
                            SummaryStepperRow(
                                label = "উচ্চতা",
                                valueText = tmNum(slot.safeHeightPt),
                                onDecrement = { onChange(slot.copy(heightPt = (slot.safeHeightPt - step).coerceAtLeast(18f))) },
                                onIncrement = { onChange(slot.copy(heightPt = (slot.safeHeightPt + step).coerceAtMost(360f))) },
                                canDecrement = slot.safeHeightPt > 18.5f,
                                canIncrement = slot.safeHeightPt < 359.5f
                            )
                        }

                        SummarySwitchRow(
                            title = "পেছনে জলছাপ (Watermark)",
                            checked = slot.behindText,
                            onCheckedChange = { isWm ->
                                val nextOpacity = if (isWm && slot.opacity >= 0.99f) 0.18f else slot.opacity
                                val nextPos = if (isWm && slot.position.isHeaderPosition) TemplateLogoPosition.CUSTOM else slot.position
                                onChange(
                                    slot.copy(
                                        behindText = isWm,
                                        opacity = nextOpacity,
                                        position = nextPos,
                                        freeXFrac = if (isWm && slot.position.isHeaderPosition) 0.25f else slot.freeXFrac,
                                        freeYFrac = if (isWm && slot.position.isHeaderPosition) 0.30f else slot.freeYFrac
                                    )
                                )
                            }
                        )

                        Column(modifier = Modifier.fillMaxWidth()) {
                            val pct = (slot.safeOpacity.coerceIn(0.10f, 1f) * 100f).roundToInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "স্বচ্ছতা (অপাসিটি)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SlateText
                                )
                                Text(
                                    text = "${bn(pct.toString())}%",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark
                                )
                            }
                            Slider(
                                value = slot.safeOpacity.coerceIn(0.10f, 1f),
                                onValueChange = { v ->
                                    val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(0.10f, 1f)
                                    onChange(slot.copy(opacity = snapped))
                                },
                                valueRange = 0.10f..1f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("template_maker_logo_opacity_${slot.id}")
                            )
                        }

                        when (slot.position) {
                            TemplateLogoPosition.TOP_LEFT, TemplateLogoPosition.TOP_RIGHT -> {
                                SummarySegmentedRow(
                                    label = "উপর-নিচ সাজ",
                                    options = TemplateLogoVAlign.entries,
                                    selected = slot.verticalAlign,
                                    optionLabel = { it.labelBn },
                                    onSelect = { onChange(slot.copy(verticalAlign = it)) }
                                )
                                val inset = slot.offsetXPt.coerceIn(0f, 140f)
                                SummaryStepperRow(
                                    label = "ভেতরের দিকে দূরত্ব",
                                    valueText = tmNum(inset),
                                    onDecrement = { onChange(slot.copy(offsetXPt = (inset - 4f).coerceAtLeast(0f))) },
                                    onIncrement = { onChange(slot.copy(offsetXPt = (inset + 4f).coerceAtMost(140f))) },
                                    canDecrement = inset > 0.5f,
                                    canIncrement = inset < 139.5f
                                )
                                val oy = slot.offsetYPt.coerceIn(-40f, 40f)
                                SummaryStepperRow(
                                    label = "উপর-নিচে সরান",
                                    valueText = tmNum(oy),
                                    onDecrement = { onChange(slot.copy(offsetYPt = (oy - 2f).coerceAtLeast(-40f))) },
                                    onIncrement = { onChange(slot.copy(offsetYPt = (oy + 2f).coerceAtMost(40f))) },
                                    canDecrement = oy > -39.5f,
                                    canIncrement = oy < 39.5f
                                )
                            }

                            TemplateLogoPosition.TOP_CENTER -> {
                                val ox = slot.offsetXPt.coerceIn(-120f, 120f)
                                SummaryStepperRow(
                                    label = "ডানে-বামে সরান",
                                    valueText = tmNum(ox),
                                    onDecrement = { onChange(slot.copy(offsetXPt = (ox - 4f).coerceAtLeast(-120f))) },
                                    onIncrement = { onChange(slot.copy(offsetXPt = (ox + 4f).coerceAtMost(120f))) },
                                    canDecrement = ox > -119.5f,
                                    canIncrement = ox < 119.5f
                                )
                                val oy = slot.offsetYPt.coerceIn(-20f, 40f)
                                SummaryStepperRow(
                                    label = "উপর-নিচে সরান",
                                    valueText = tmNum(oy),
                                    onDecrement = { onChange(slot.copy(offsetYPt = (oy - 2f).coerceAtLeast(-20f))) },
                                    onIncrement = { onChange(slot.copy(offsetYPt = (oy + 2f).coerceAtMost(40f))) },
                                    canDecrement = oy > -19.5f,
                                    canIncrement = oy < 39.5f
                                )
                            }

                            TemplateLogoPosition.BOTTOM_LEFT, TemplateLogoPosition.BOTTOM_RIGHT -> {
                                val inset = slot.offsetXPt.coerceIn(0f, 140f)
                                SummaryStepperRow(
                                    label = "ভেতরের দিকে দূরত্ব",
                                    valueText = tmNum(inset),
                                    onDecrement = { onChange(slot.copy(offsetXPt = (inset - 4f).coerceAtLeast(0f))) },
                                    onIncrement = { onChange(slot.copy(offsetXPt = (inset + 4f).coerceAtMost(140f))) },
                                    canDecrement = inset > 0.5f,
                                    canIncrement = inset < 139.5f
                                )
                                val oy = slot.offsetYPt.coerceIn(-80f, 20f)
                                SummaryStepperRow(
                                    label = "উপর-নিচে সরান",
                                    valueText = tmNum(oy),
                                    onDecrement = { onChange(slot.copy(offsetYPt = (oy - 4f).coerceAtLeast(-80f))) },
                                    onIncrement = { onChange(slot.copy(offsetYPt = (oy + 4f).coerceAtMost(20f))) },
                                    canDecrement = oy > -79.5f,
                                    canIncrement = oy < 19.5f
                                )
                            }

                            TemplateLogoPosition.BOTTOM_CENTER -> {
                                val ox = slot.offsetXPt.coerceIn(-120f, 120f)
                                SummaryStepperRow(
                                    label = "ডানে-বামে সরান",
                                    valueText = tmNum(ox),
                                    onDecrement = { onChange(slot.copy(offsetXPt = (ox - 4f).coerceAtLeast(-120f))) },
                                    onIncrement = { onChange(slot.copy(offsetXPt = (ox + 4f).coerceAtMost(120f))) },
                                    canDecrement = ox > -119.5f,
                                    canIncrement = ox < 119.5f
                                )
                                val oy = slot.offsetYPt.coerceIn(-80f, 20f)
                                SummaryStepperRow(
                                    label = "উপর-নিচে সরান",
                                    valueText = tmNum(oy),
                                    onDecrement = { onChange(slot.copy(offsetYPt = (oy - 4f).coerceAtLeast(-80f))) },
                                    onIncrement = { onChange(slot.copy(offsetYPt = (oy + 4f).coerceAtMost(20f))) },
                                    canDecrement = oy > -79.5f,
                                    canIncrement = oy < 19.5f
                                )
                            }

                            TemplateLogoPosition.CUSTOM -> {
                                val fx = slot.freeXFrac.coerceIn(0f, 0.94f)
                                val fy = slot.freeYFrac.coerceIn(0f, 0.94f)
                                SummaryStepperRow(
                                    label = "বাম থেকে (%)",
                                    valueText = "${bn((fx * 100f).roundToInt().toString())}%",
                                    onDecrement = { onChange(slot.copy(freeXFrac = (fx - 0.02f).coerceAtLeast(0f))) },
                                    onIncrement = { onChange(slot.copy(freeXFrac = (fx + 0.02f).coerceAtMost(0.94f))) },
                                    canDecrement = fx > 0.005f,
                                    canIncrement = fx < 0.935f
                                )
                                SummaryStepperRow(
                                    label = "উপর থেকে (%)",
                                    valueText = "${bn((fy * 100f).roundToInt().toString())}%",
                                    onDecrement = { onChange(slot.copy(freeYFrac = (fy - 0.02f).coerceAtLeast(0f))) },
                                    onIncrement = { onChange(slot.copy(freeYFrac = (fy + 0.02f).coerceAtMost(0.94f))) },
                                    canDecrement = fy > 0.005f,
                                    canIncrement = fy < 0.935f
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onRequestDelete,
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("template_maker_delete_logo_${slot.id}")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isPending) "এই নতুন লোগোর জায়গা বাদ দিন" else "এই লোগো বাদ দিন",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RoseDanger
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.kgps.result.ui.screens

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

private const val ACCORDION_TAP_DEBOUNCE_MS = 280L

/**
 * Modern elevated segmented pill tab switcher ("সাধারণ" / "শর্তাবলী").
 * Tap-only (no horizontal fling hijack) so horizontal filter rows inside cards
 * can never trigger accidental tab jumps.
 */
@Composable
internal fun SettingsSegmentedTabBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val trackColor = if (AppThemeState.isDark) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(chromeSettingsCanvasColor())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = trackColor,
            shape = RoundedCornerShape(50),
            border = BorderStroke(
                width = 0.75.dp,
                color = SlateOutline.copy(alpha = if (AppThemeState.isDark) 0.45f else 0.55f)
            ),
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SegmentedTabPill(
                    label = "সাধারণ",
                    icon = Icons.Rounded.Tune,
                    selected = selectedTab == 0,
                    testTag = "settings_tab_general",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (selectedTab != 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(0)
                        }
                    }
                )
                SegmentedTabPill(
                    label = "শর্তাবলী",
                    icon = Icons.Rounded.Gavel,
                    selected = selectedTab == 1,
                    testTag = "settings_tab_rules",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (selectedTab != 1) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(1)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SegmentedTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) TealPrimary else Color.Transparent,
        animationSpec = tween(180),
        label = "settings_tab_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else SlateText,
        animationSpec = tween(180),
        label = "settings_tab_fg"
    )
    val elevation by animateDpAsState(
        targetValue = if (selected) 2.dp else 0.dp,
        animationSpec = tween(180),
        label = "settings_tab_elev"
    )

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = elevation,
        shape = RoundedCornerShape(50),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(
                role = Role.Tab,
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact utility strip giving teachers a one-tap Read-Only Browse Lock ("ভুল চাপ লক")
 * so scrolling through open cards cannot accidentally flip switches or trigger actions,
 * alongside a quick collapse pill when an accordion card is expanded.
 */
@Composable
internal fun SettingsBrowseSafetyBar(
    browseLockEnabled: Boolean,
    hasExpandedCard: Boolean,
    onToggleBrowseLock: () -> Unit,
    onCollapseAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val bgColor by animateColorAsState(
        targetValue = if (browseLockEnabled) AmberBg else MaterialTheme.colorScheme.surface,
        animationSpec = tween(180),
        label = "browse_lock_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (browseLockEnabled) AmberBorder else SlateOutline.copy(alpha = 0.32f),
        animationSpec = tween(180),
        label = "browse_lock_border"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleBrowseLock()
                }
                .testTag("settings_accidental_touch_lock")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (browseLockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = null,
                    tint = if (browseLockEnabled) AmberNotice else TealDark,
                    modifier = Modifier.size(17.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (browseLockEnabled) "ভুল চাপ লক চালু (শুধু দেখুন)" else "ভুল চাপ লক বন্ধ",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (browseLockEnabled) AmberNotice else SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (browseLockEnabled) {
                            "পরিবর্তন করতে এখানে ট্যাপ করে আনলক করুন"
                        } else {
                            "নিরাপদে ঘুরে দেখতে চাইলে লক চালু করুন"
                        },
                        fontSize = 10.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = hasExpandedCard,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(130))
        ) {
            Surface(
                color = TealSoft,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCollapseAll()
                    }
                    .testTag("settings_collapse_open_card_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UnfoldLess,
                        contentDescription = "সব কার্ড বন্ধ করুন",
                        tint = TealDark,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "বন্ধ",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Clean spacious category divider header between grouped accordion cards.
 */
@Composable
internal fun SettingsModernCategoryHeader(
    title: String,
    icon: ImageVector,
    accentColor: Color = TealDark,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            letterSpacing = 0.15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 0.75.dp,
            color = SlateOutline.copy(alpha = 0.45f)
        )
    }
}

/**
 * Modern Material 3 categorized accordion card designed to prevent accidental clicks:
 * - Ignores stray header taps while the parent scroll list is actively flinging/scrolling.
 * - Debounces accidental double-taps within 280ms.
 * - Generous 68dp+ tap header with a soft circular icon badge and rotating chevron indicator.
 * - Elevated accent outline and subtle tinted header wash when expanded so the active card
 *   clearly separates itself from safely folded neighbors.
 */
@Composable
internal fun ModernAccordionCard(
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeColor: Color = TealDark,
    badgeContainerColor: Color = TealSoft,
    icon: ImageVector,
    iconTint: Color? = null,
    iconContainerColor: Color? = null,
    isDanger: Boolean = false,
    expanded: Boolean,
    isScrolling: () -> Boolean = { false },
    headerTestTag: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var lastToggleElapsedMs by remember { mutableLongStateOf(0L) }
    val cardShape = RoundedCornerShape(22.dp)

    val resolvedIconBg = iconContainerColor ?: if (isDanger) RoseBg else TealSoft
    val resolvedIconTint = iconTint ?: if (isDanger) RoseDanger else TealDark

    val borderColor by animateColorAsState(
        targetValue = when {
            expanded && isDanger -> RoseDanger.copy(alpha = 0.55f)
            expanded -> TealPrimary.copy(alpha = 0.48f)
            isDanger -> RoseDanger.copy(alpha = 0.24f)
            else -> Color.Transparent
        },
        animationSpec = tween(200),
        label = "accordion_border"
    )
    val headerWash by animateColorAsState(
        targetValue = when {
            expanded && isDanger -> RoseBg.copy(alpha = 0.42f)
            expanded -> TealSoft.copy(alpha = 0.36f)
            else -> Color.Transparent
        },
        animationSpec = tween(200),
        label = "accordion_header_wash"
    )
    val shadowElev by animateDpAsState(
        targetValue = if (expanded) 2.dp else 0.dp,
        animationSpec = tween(200),
        label = "accordion_shadow"
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "accordion_chevron"
    )
    val chevronBg by animateColorAsState(
        targetValue = when {
            expanded && isDanger -> RoseDanger.copy(alpha = 0.14f)
            expanded -> TealContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(180),
        label = "accordion_chevron_bg"
    )

    val safeToggle: () -> Unit = {
        val now = SystemClock.elapsedRealtime()
        if (!isScrolling() && now - lastToggleElapsedMs >= ACCORDION_TAP_DEBOUNCE_MS) {
            lastToggleElapsedMs = now
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onToggle()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = cardShape,
        tonalElevation = 0.dp,
        shadowElevation = shadowElev,
        border = if (borderColor == Color.Transparent) null else BorderStroke(if (expanded) 1.5.dp else 1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerWash)
                    .heightIn(min = 68.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = safeToggle
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag(headerTestTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = resolvedIconBg,
                    shape = CircleShape,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = resolvedIconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDanger) RoseDanger else SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 15.sp
                        )
                    }
                }

                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = badgeContainerColor,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Surface(
                    color = chevronBg,
                    shape = CircleShape,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "$title সংকুচিত করুন" else "$title খুলুন",
                            tint = when {
                                expanded && isDanger -> RoseDanger
                                expanded -> TealDark
                                else -> SlateMuted
                            },
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(chevronRotation)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                    fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                    fadeOut(animationSpec = tween(130))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = if (isDanger) RoseDanger.copy(alpha = 0.22f) else TealPrimary.copy(alpha = 0.16f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )
                }
            }
        }
    }
}

/**
 * Intercepts single taps while Read-Only Browse Lock is active without blocking vertical scrolling
 * or dimming/rasterizing the text (avoiding Modifier.alpha keeps text crisp at full contrast).
 */
@Composable
internal fun BrowseLockShield(
    locked: Boolean,
    onBlockedTap: () -> Unit,
    onUnlock: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!locked) {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
        return
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = AmberBg,
            border = BorderStroke(1.dp, AmberBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = AmberNotice,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "ভুল চাপ লক চালু · শুধু দেখার মোড",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AmberNotice,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onUnlock != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, AmberBorder),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onUnlock)
                            .testTag("settings_inline_unlock_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "আনলক",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberNotice
                            )
                        }
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            content()
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .semantics {
                        contentDescription = "ভুল চাপ লক চালু আছে। পরিবর্তন করতে আনলক বোতামে ট্যাপ করুন।"
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onBlockedTap
                    )
            )
        }
    }
}

/**
 * Two-step intentional reveal gate inside the Danger Zone card so casually opening
 * the accordion can never immediately expose destructive reset buttons under a thumb.
 */
@Composable
internal fun DangerZoneRevealGuard(
    unlocked: Boolean,
    onUnlock: () -> Unit,
    onLock: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    if (!unlocked) {
        Surface(
            color = RoseBg.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.30f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = RoseDanger,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "ভুল চাপ এড়াতে রিসেট বোতামগুলো নিরাপদে লুকানো আছে। শুধুমাত্র ডাটা মুছতে চাইলে নিচের বোতামে ট্যাপ করুন।",
                    fontSize = 12.sp,
                    color = SlateText,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(2.dp))
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUnlock()
                    },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_danger_unlock_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = RoseDanger,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "রিসেট অপশন দেখুন",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RoseDanger
                    )
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            content()
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onLock()
                },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.6f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_danger_relock_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = SlateMuted,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "রিসেট অপশন আবার লুকান",
                    fontSize = 11.5.sp,
                    color = SlateMuted
                )
            }
        }
    }
}

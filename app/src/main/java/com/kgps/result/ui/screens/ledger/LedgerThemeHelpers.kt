package com.kgps.result.ui.screens.ledger

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.kgps.result.LedgerTemplateKind
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SkySoft
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

internal data class LedgerAccentPalette(
    val accent: Color,
    val softBg: Color,
    val border: Color
)

@Composable
internal fun ledgerAccentFor(key: String): LedgerAccentPalette = when (key) {
    "indigo" -> LedgerAccentPalette(IndigoOffice, IndigoSoft, IndigoOffice.copy(alpha = 0.28f))
    "amber" -> LedgerAccentPalette(AmberNotice, AmberBg, AmberBorder)
    "emerald" -> LedgerAccentPalette(EmeraldGrade, EmeraldSoft, EmeraldGrade.copy(alpha = 0.30f))
    "sky" -> LedgerAccentPalette(SkyInfo, SkySoft, SkyInfo.copy(alpha = 0.30f))
    "slate" -> LedgerAccentPalette(SlateText, SlateSurfaceVariant, SlateOutline)
    else -> LedgerAccentPalette(TealPrimary, TealSoft, TealPrimary.copy(alpha = 0.30f))
}

internal fun ledgerIconFor(kind: LedgerTemplateKind): ImageVector = when (kind) {
    LedgerTemplateKind.SLIP_CASHBOOK -> Icons.Rounded.AccountBalanceWallet
    LedgerTemplateKind.STUDENT_FEE -> Icons.Rounded.School
    LedgerTemplateKind.BUDGET_ACTUAL -> Icons.Rounded.Assessment
    LedgerTemplateKind.INVENTORY_STOCK -> Icons.Rounded.Inventory2
    LedgerTemplateKind.HONORARIUM_BILL -> Icons.Rounded.ReceiptLong
    LedgerTemplateKind.CUSTOM_BLANK -> Icons.Rounded.TableChart
}

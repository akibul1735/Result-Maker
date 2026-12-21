package com.kgps.result.ui.screens.ledger

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.kgps.result.LedgerStaffMember
import com.kgps.result.LedgerTemplateKind
import com.kgps.result.LinkedTeacherOption
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import com.kgps.result.classNameBn
import com.kgps.result.cloud.SchoolWorkspace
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
    LedgerTemplateKind.SHARED_BILL -> Icons.Rounded.Groups
    LedgerTemplateKind.ITEMIZED_TOTAL -> Icons.Rounded.PlaylistAddCheck
    LedgerTemplateKind.CUSTOM_BLANK -> Icons.Rounded.TableChart
}

/**
 * SignatureHubStore + settings.teachers + activeSchool.members + ব্যক্তিগত কর্মচারী/কর্মকর্তা তালিকা
 * সবগুলোকে একত্রিত ও ডি-ডুপ্লিকেট করে শিক্ষক/কর্মচারী লিংকের জন্য প্রস্তুত তালিকা তৈরি করে।
 */
internal fun buildUnifiedTeachersAndStaff(
    ctx: Context,
    settings: Settings,
    activeSchool: SchoolWorkspace?,
    staffMembers: List<LedgerStaffMember>
): List<LinkedTeacherOption> {
    val result = linkedMapOf<String, LinkedTeacherOption>()
    val seenNames = mutableSetOf<String>()

    // ১) SignatureHub প্রোফাইল (সবচেয়ে সমৃদ্ধ)
    val profiles = runCatching { SignatureHubStore.loadTeacherProfiles(ctx) }.getOrDefault(emptyList())
    for (p in profiles) {
        val nm = p.name.trim()
        if (nm.isBlank()) continue
        val clsSummary = p.assignedClassIds.joinToString(", ") { classNameBn(it, settings) }
        result["t_${p.id}"] = LinkedTeacherOption(
            id = "t_${p.id}",
            name = nm,
            designation = p.designation.ifBlank { "সহকারী শিক্ষক" },
            mobile = p.mobile.trim(),
            classSummary = clsSummary,
            isStaffOrOfficial = false
        )
        seenNames.add(nm.lowercase())
    }

    // ২) প্রধান শিক্ষক (SignatureHub মেটা থেকে)
    val hubPrefs = runCatching { SignatureHubStore.loadHubPrefs(ctx) }.getOrNull()
    if (hubPrefs != null && hubPrefs.headTeacherName.isNotBlank()) {
        val nm = hubPrefs.headTeacherName.trim()
        if (seenNames.add(nm.lowercase())) {
            result["t_head"] = LinkedTeacherOption(
                id = "t_head",
                name = nm,
                designation = hubPrefs.headTeacherTitle.ifBlank { "প্রধান শিক্ষক" },
                isStaffOrOfficial = false
            )
        }
    }

    // ৩) settings.teachers (শ্রেণি ভিত্তিক নাম ও মোবাইল)
    settings.teachers.forEach { (cls, rawName) ->
        val nm = rawName.trim()
        if (nm.isBlank() || !seenNames.add(nm.lowercase())) return@forEach
        result["t_cls_$cls"] = LinkedTeacherOption(
            id = "t_cls_$cls",
            name = nm,
            designation = "শ্রেণি শিক্ষক",
            mobile = settings.teacherMobiles[cls].orEmpty().trim(),
            classSummary = classNameBn(cls, settings),
            isStaffOrOfficial = false
        )
    }

    // ৪) activeSchool.members (যদি ক্লাউড স্কুল থাকে)
    activeSchool?.members?.forEach { m ->
        val nm = m.name.trim()
        if (nm.isBlank() || !seenNames.add(nm.lowercase())) return@forEach
        result["t_mem_${m.uid}"] = LinkedTeacherOption(
            id = "t_mem_${m.uid}",
            name = nm,
            designation = if (m.uid in activeSchool.adminUids || m.uid == activeSchool.ownerUid) "প্রধান শিক্ষক / অ্যাডমিন" else "শিক্ষক",
            isStaffOrOfficial = false
        )
    }

    // ৫) ব্যক্তিগত কর্মচারী ও কর্মকর্তা তালিকা (দপ্তরি, আয়া, নৈশপ্রহরী, সভাপতি, ইত্যাদি)
    staffMembers.filter { it.active }.forEach { s ->
        result[s.id] = LinkedTeacherOption(
            id = s.id,
            name = s.name.trim(),
            designation = s.designation.ifBlank { "কর্মচারী / কর্মকর্তা" },
            mobile = s.mobile.trim(),
            classSummary = s.note.trim(),
            isStaffOrOfficial = true
        )
    }

    return result.values.toList()
}

internal fun normalizeBdPhone(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
        digits.startsWith("880") && digits.length >= 13 -> digits
        digits.startsWith("01") && digits.length == 11 -> "88$digits"
        else -> digits
    }
}

internal fun openDialer(ctx: Context, mobile: String) {
    val clean = mobile.filter { it.isDigit() || it == '+' }
    if (clean.isBlank()) return
    runCatching {
        ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
    }
}

internal fun openSmsComposer(ctx: Context, mobile: String, message: String) {
    val clean = mobile.filter { it.isDigit() || it == '+' }
    runCatching {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")).apply {
            putExtra("sms_body", message)
        }
        ctx.startActivity(intent)
    }
}

internal fun openWhatsAppOrShare(ctx: Context, mobile: String, message: String) {
    val phone = normalizeBdPhone(mobile)
    if (phone.length >= 10) {
        val url = "https://wa.me/$phone?text=${Uri.encode(message)}"
        val opened = runCatching {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.isSuccess
        if (opened) return
    }
    runCatching {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        ctx.startActivity(Intent.createChooser(send, "বার্তা পাঠান"))
    }
}

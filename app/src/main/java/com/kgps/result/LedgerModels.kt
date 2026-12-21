package com.kgps.result

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * ইউনিভার্সাল হিসাব খাতা — ডাইনামিক কলামের ধরন।
 * টাকা সংক্রান্ত হিসাব সর্বদা Long (পয়সা/minor unit) এ প্রক্রিয়া করা হয় যাতে দশমিক ভুল না হয়।
 */
enum class LedgerFieldType(
    val id: String,
    val labelBn: String,
    val hintBn: String
) {
    TEXT("text", "টেক্সট", "বিবরণ, নাম, ভাউচার নং"),
    DATE("date", "তারিখ", "YYYY-MM-DD"),
    NUMBER("number", "সংখ্যা", "পরিমাণ, দিন, ঘণ্টা"),
    MONEY("money", "টাকা (৳)", "নির্ধারিত ফি, বরাদ্দ, দর"),
    INCOME("income", "জমা / আয় (+)", "ব্যালেন্সে যোগ হবে"),
    EXPENSE("expense", "খরচ / ব্যয় (−)", "ব্যালেন্স থেকে বিয়োগ হবে"),
    CATEGORY("category", "খাত (ড্রপডাউন)", "বইয়ের খাত তালিকা থেকে নির্বাচন"),
    BOOLEAN("boolean", "হ্যাঁ / না", "পরিশোধিত / সম্পন্ন টগল"),
    STUDENT("student", "শিক্ষার্থী লিংক", "অ্যাপের শিক্ষার্থী তালিকা থেকে নির্বাচন"),
    FORMULA("formula", "স্বয়ংক্রিয় ফর্মুলা", "অন্য কলাম থেকে নিজেই হিসাব হবে");

    val isNumericForFormula: Boolean
        get() = this == NUMBER || this == MONEY || this == INCOME || this == EXPENSE || this == FORMULA

    val isMoneyLike: Boolean
        get() = this == MONEY || this == INCOME || this == EXPENSE

    companion object {
        fun fromId(raw: String?): LedgerFieldType =
            entries.firstOrNull { it.id == raw } ?: TEXT
    }
}

enum class LedgerSummaryMode(val id: String, val labelBn: String) {
    NONE("none", "মোট নয়"),
    SUM("sum", "যোগফল"),
    AVG("avg", "গড়"),
    COUNT_TRUE("count_true", "হ্যাঁ গণনা");

    companion object {
        fun fromId(raw: String?): LedgerSummaryMode =
            entries.firstOrNull { it.id == raw } ?: NONE
    }
}

enum class LedgerBalanceMode(val id: String, val labelBn: String) {
    NONE("none", "চলমান জের নেই"),
    MONEY_FLOW("money_flow", "চলমান জের (+জমা −খরচ)"),
    STOCK_FLOW("stock_flow", "চলমান স্টক (+গ্রহণ −বিতরণ)");

    companion object {
        fun fromId(raw: String?): LedgerBalanceMode =
            entries.firstOrNull { it.id == raw } ?: NONE
    }
}

enum class LedgerTemplateKind(
    val id: String,
    val titleBn: String,
    val shortTitleBn: String,
    val subtitleBn: String,
    val badgeBn: String,
    val accentKey: String
) {
    SLIP_CASHBOOK(
        id = "slip_cashbook",
        titleBn = "স্লিপ / সাধারণ ক্যাশবুক",
        shortTitleBn = "ক্যাশবুক",
        subtitleBn = "প্রারম্ভিক জের, প্রাপ্তি, ভাউচার, প্রদান ও চলমান জের (বাংলাদেশ প্রাথমিক স্কুল ছক)",
        badgeBn = "সবচেয়ে জনপ্রিয়",
        accentKey = "teal"
    ),
    STUDENT_FEE(
        id = "student_fee",
        titleBn = "শিক্ষার্থী ফি / চাঁদা আদায়",
        shortTitleBn = "ফি আদায়",
        subtitleBn = "অ্যাপের শিক্ষার্থী তালিকা থেকে নাম-রোল এনে জমা, ছাড় ও বাকি হিসাব",
        badgeBn = "শিক্ষার্থী লিংক",
        accentKey = "indigo"
    ),
    BUDGET_ACTUAL(
        id = "budget_actual",
        titleBn = "বাজেট বনাম প্রকৃত খরচ",
        shortTitleBn = "বাজেট",
        subtitleBn = "বার্ষিক ক্রীড়া, বই উৎসব বা প্রকল্পের বরাদ্দ বনাম ব্যয়, পার্থক্য ও হার (%)",
        badgeBn = "পরিকল্পনা",
        accentKey = "amber"
    ),
    INVENTORY_STOCK(
        id = "inventory_stock",
        titleBn = "বই ও স্টক/বিতরণ রেজিস্টার",
        shortTitleBn = "স্টক",
        subtitleBn = "বই, খাতা, ড্রেস বা টিফিন গ্রহণ (+), বিতরণ (−), চলমান স্টক ও সতর্কতা সীমা",
        badgeBn = "মজুদ",
        accentKey = "emerald"
    ),
    HONORARIUM_BILL(
        id = "honorarium_bill",
        titleBn = "সম্মানী / ভাতা / বিল শিট",
        shortTitleBn = "বিল/ভাতা",
        subtitleBn = "পরীক্ষার ডিউটি, খাতা দেখা বা কাজের দিন/সংখ্যা × হার − কর্তন = নিট প্রাপ্য",
        badgeBn = "অটো বিল",
        accentKey = "sky"
    ),
    CUSTOM_BLANK(
        id = "custom_blank",
        titleBn = "কাস্টম হিসাব-বই (খালি)",
        shortTitleBn = "কাস্টম",
        subtitleBn = "শূন্য থেকে নিজের প্রয়োজনমতো কলাম, একক ও ফর্মুলা বানান",
        badgeBn = "স্বাধীন",
        accentKey = "slate"
    );

    companion object {
        fun fromId(raw: String?): LedgerTemplateKind =
            entries.firstOrNull { it.id == raw } ?: CUSTOM_BLANK
    }
}

data class LedgerFieldDef(
    val id: String,
    val label: String,
    val type: LedgerFieldType,
    val formulaExpr: String = "",
    val summaryMode: LedgerSummaryMode = LedgerSummaryMode.NONE,
    val isMoneyFormatted: Boolean = false,
    val suffix: String = "",
    val required: Boolean = false,
    val hidden: Boolean = false,
    val showInCard: Boolean = true
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("label", label)
        put("type", type.id)
        put("formulaExpr", formulaExpr)
        put("summaryMode", summaryMode.id)
        put("isMoneyFormatted", isMoneyFormatted)
        put("suffix", suffix)
        put("required", required)
        put("hidden", hidden)
        put("showInCard", showInCard)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LedgerFieldDef = LedgerFieldDef(
            id = obj.optString("id").ifBlank { "f_${UUID.randomUUID().toString().take(6)}" },
            label = obj.optString("label").ifBlank { "কলাম" },
            type = LedgerFieldType.fromId(obj.optString("type")),
            formulaExpr = obj.optString("formulaExpr"),
            summaryMode = LedgerSummaryMode.fromId(obj.optString("summaryMode")),
            isMoneyFormatted = obj.optBoolean("isMoneyFormatted", false),
            suffix = obj.optString("suffix"),
            required = obj.optBoolean("required", false),
            hidden = obj.optBoolean("hidden", false),
            showInCard = obj.optBoolean("showInCard", true)
        )
    }
}

data class LedgerEntry(
    val id: String = "ent_${UUID.randomUUID().toString().replace("-", "").take(10)}",
    val values: Map<String, String> = emptyMap(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("createdAtMs", createdAtMs)
        put("updatedAtMs", updatedAtMs)
        val valsObj = JSONObject()
        values.forEach { (k, v) -> valsObj.put(k, v) }
        put("values", valsObj)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LedgerEntry {
            val map = linkedMapOf<String, String>()
            val vals = obj.optJSONObject("values")
            if (vals != null) {
                val keys = vals.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = vals.optString(k, "")
                }
            }
            return LedgerEntry(
                id = obj.optString("id").ifBlank { "ent_${UUID.randomUUID().toString().take(10)}" },
                values = map,
                createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
            )
        }
    }
}

data class LedgerBook(
    val id: String = "bk_${UUID.randomUUID().toString().replace("-", "").take(10)}",
    val title: String,
    val subtitle: String = "",
    val templateKind: LedgerTemplateKind = LedgerTemplateKind.CUSTOM_BLANK,
    val academicYear: String = "২০২৬",
    val unitLabel: String = "৳",
    val openingBalanceMinor: Long = 0L,
    val balanceMode: LedgerBalanceMode = LedgerBalanceMode.MONEY_FLOW,
    val incomeFieldId: String = "",
    val expenseFieldId: String = "",
    val primaryTitleFieldId: String = "",
    val categoryFieldId: String = "",
    val dateFieldId: String = "",
    val paidFieldId: String = "",
    val studentFieldId: String = "",
    val dueFormulaFieldId: String = "",
    val reorderFieldId: String = "",
    val accentKey: String = "teal",
    val categories: List<String> = emptyList(),
    val fields: List<LedgerFieldDef> = emptyList(),
    val entries: List<LedgerEntry> = emptyList(),
    val locked: Boolean = false,
    val archived: Boolean = false,
    val schemaVersion: Int = 1,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val visibleFields: List<LedgerFieldDef>
        get() = fields.filter { !it.hidden }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("subtitle", subtitle)
        put("templateKind", templateKind.id)
        put("academicYear", academicYear)
        put("unitLabel", unitLabel)
        put("openingBalanceMinor", openingBalanceMinor)
        put("balanceMode", balanceMode.id)
        put("incomeFieldId", incomeFieldId)
        put("expenseFieldId", expenseFieldId)
        put("primaryTitleFieldId", primaryTitleFieldId)
        put("categoryFieldId", categoryFieldId)
        put("dateFieldId", dateFieldId)
        put("paidFieldId", paidFieldId)
        put("studentFieldId", studentFieldId)
        put("dueFormulaFieldId", dueFormulaFieldId)
        put("reorderFieldId", reorderFieldId)
        put("accentKey", accentKey)
        put("categories", JSONArray(categories))
        put("fields", JSONArray().apply { fields.forEach { put(it.toJsonObject()) } })
        put("entries", JSONArray().apply { entries.forEach { put(it.toJsonObject()) } })
        put("locked", locked)
        put("archived", archived)
        put("schemaVersion", schemaVersion)
        put("createdAtMs", createdAtMs)
        put("updatedAtMs", updatedAtMs)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LedgerBook {
            val cats = mutableListOf<String>()
            obj.optJSONArray("categories")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotBlank()) cats.add(s)
                }
            }
            val fieldList = mutableListOf<LedgerFieldDef>()
            obj.optJSONArray("fields")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { fieldList.add(LedgerFieldDef.fromJsonObject(it)) }
                }
            }
            val entryList = mutableListOf<LedgerEntry>()
            obj.optJSONArray("entries")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { entryList.add(LedgerEntry.fromJsonObject(it)) }
                }
            }
            return LedgerBook(
                id = obj.optString("id").ifBlank { "bk_${UUID.randomUUID().toString().take(10)}" },
                title = obj.optString("title").ifBlank { "হিসাব-বই" },
                subtitle = obj.optString("subtitle"),
                templateKind = LedgerTemplateKind.fromId(obj.optString("templateKind")),
                academicYear = obj.optString("academicYear", "২০২৬"),
                unitLabel = obj.optString("unitLabel", "৳"),
                openingBalanceMinor = obj.optLong("openingBalanceMinor", 0L),
                balanceMode = LedgerBalanceMode.fromId(obj.optString("balanceMode")),
                incomeFieldId = obj.optString("incomeFieldId"),
                expenseFieldId = obj.optString("expenseFieldId"),
                primaryTitleFieldId = obj.optString("primaryTitleFieldId"),
                categoryFieldId = obj.optString("categoryFieldId"),
                dateFieldId = obj.optString("dateFieldId"),
                paidFieldId = obj.optString("paidFieldId"),
                studentFieldId = obj.optString("studentFieldId"),
                dueFormulaFieldId = obj.optString("dueFormulaFieldId"),
                reorderFieldId = obj.optString("reorderFieldId"),
                accentKey = obj.optString("accentKey", "teal"),
                categories = cats,
                fields = fieldList,
                entries = entryList,
                locked = obj.optBoolean("locked", false),
                archived = obj.optBoolean("archived", false),
                schemaVersion = obj.optInt("schemaVersion", 1),
                createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
            )
        }
    }
}

data class LedgerDatabase(
    val books: List<LedgerBook> = emptyList(),
    val updatedAtMs: Long = 0L,
    val schemaVersion: Int = 1
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("schemaVersion", schemaVersion)
        put("updatedAtMs", updatedAtMs)
        put("books", JSONArray().apply { books.forEach { put(it.toJsonObject()) } })
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LedgerDatabase {
            val list = mutableListOf<LedgerBook>()
            obj.optJSONArray("books")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { list.add(LedgerBook.fromJsonObject(it)) }
                }
            }
            return LedgerDatabase(
                books = list,
                updatedAtMs = obj.optLong("updatedAtMs", 0L),
                schemaVersion = obj.optInt("schemaVersion", 1)
            )
        }
    }
}

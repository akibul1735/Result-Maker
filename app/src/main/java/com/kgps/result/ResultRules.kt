package com.kgps.result

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToLong

enum class FailIndicatorStyle(
    val id: String,
    val symbol: String,
    val labelBn: String,
    val sampleBn: String
) {
    ASTERISK("ASTERISK", "*", "তারকা চিহ্ন (*)", "৩৪*"),
    CROSS("CROSS", "×", "ক্রস চিহ্ন (×)", "৩৪×"),
    LETTER_F("LETTER_F", "F", "F চিহ্ন (F)", "৩৪ F"),
    EXCLAMATION("EXCLAMATION", "!", "সতর্ক চিহ্ন (!)", "৩৪!"),
    FAIL_BN("FAIL_BN", "ফেল", "বাংলা লেখা (ফেল)", "৩৪ ফেল"),
    RED_ONLY("RED_ONLY", "", "শুধু লাল রঙ", "৩৪ (লাল)");

    companion object {
        fun fromId(raw: String?): FailIndicatorStyle =
            entries.firstOrNull { it.id == raw } ?: ASTERISK
    }
}

enum class RollOrderSequence(
    val id: String,
    val labelBn: String,
    val shortLabelBn: String,
    val descriptionBn: String
) {
    MERIT_REPEATER_NEW(
        id = "MERIT_REPEATER_NEW",
        labelBn = "নতুন মেধাক্রম → রিপিটার → নতুন ভর্তি",
        shortLabelBn = "মেধাক্রম → রিপিটার → নতুন",
        descriptionBn = "প্রথমে পূর্বের শ্রেণি থেকে উত্তীর্ণরা নতুন মেধাক্রম অনুযায়ী রোল পাবে, এরপর রিপিটার ও শেষে নতুন ভর্তি।"
    ),
    REPEATER_MERIT_NEW(
        id = "REPEATER_MERIT_NEW",
        labelBn = "রিপিটার → নতুন মেধাক্রম → নতুন ভর্তি",
        shortLabelBn = "রিপিটার → মেধাক্রম → নতুন",
        descriptionBn = "প্রথমে রিপিটাররা আগের রোল অনুযায়ী শুরুতে থাকবে, এরপর উত্তীর্ণদের মেধাক্রম ও শেষে নতুন ভর্তি।"
    ),
    PREV_ROLL_REPEATER_NEW(
        id = "PREV_ROLL_REPEATER_NEW",
        labelBn = "আগের রোল → রিপিটার → নতুন ভর্তি",
        shortLabelBn = "আগের রোল → রিপিটার → নতুন",
        descriptionBn = "প্রথমে উত্তীর্ণরা আগের রোল অনুযায়ী বসবে, এরপর রিপিটার ও শেষে নতুন ভর্তি যুক্ত হবে।"
    ),
    REPEATER_PREV_ROLL_NEW(
        id = "REPEATER_PREV_ROLL_NEW",
        labelBn = "রিপিটার → আগের রোল → নতুন ভর্তি",
        shortLabelBn = "রিপিটার → আগের রোল → নতুন",
        descriptionBn = "প্রথমে রিপিটাররা আগের রোল অনুযায়ী, এরপর উত্তীর্ণরা আগের রোল অনুযায়ী ও শেষে নতুন ভর্তি।"
    );

    companion object {
        fun fromId(raw: String?): RollOrderSequence =
            entries.firstOrNull { it.id == raw?.trim() } ?: MERIT_REPEATER_NEW
    }
}

enum class MarkDecimalPrecision(
    val id: String,
    val decimals: Int,
    val labelBn: String,
    val shortLabelBn: String,
    val descriptionBn: String
) {
    INTEGER(
        id = "INTEGER",
        decimals = 0,
        labelBn = "পূর্ণসংখ্যা (দশমিক ছাড়া)",
        shortLabelBn = "পূর্ণসংখ্যা (৮৪)",
        descriptionBn = "ধারাবাহিক ও সামষ্টিক পূর্ণসংখ্যায় রাউন্ড হবে (যেমন: ৪৫.৫ → ৪৬, ৩৯.১৬ → ৩৯) এবং মোট হুবহু সেই দুইয়ের যোগফল হবে"
    ),
    ONE_DECIMAL(
        id = "ONE_DECIMAL",
        decimals = 1,
        labelBn = "১ ঘর দশমিক (প্রয়োজনে .৮)",
        shortLabelBn = "১ ঘর (৮৪.৮)",
        descriptionBn = "১ ঘর পর্যন্ত রাউন্ড হবে; দশমিক না থাকলে শুধু পূর্ণসংখ্যা দেখাবে (যেমন: ৮৪.৮০ → ৮৪.৮, ৮৪.০০ → ৮৪)"
    ),
    TWO_DECIMALS(
        id = "TWO_DECIMALS",
        decimals = 2,
        labelBn = "২ ঘর দশমিক (সর্বোচ্চ নিখুঁত)",
        shortLabelBn = "২ ঘর (৮৪.৮৫)",
        descriptionBn = "২ ঘর পর্যন্ত নিখুঁত রাখবে; অপ্রয়োজনীয় শেষ শূন্য দেখাবে না (যেমন: ৩৯.১৬, ৮৪.৮, ৮৪)"
    );

    companion object {
        fun fromId(raw: String?): MarkDecimalPrecision =
            entries.firstOrNull { it.id == raw?.trim() } ?: TWO_DECIMALS
    }
}

enum class SubjectComponentPassMode(
    val id: String,
    val labelBn: String,
    val shortLabelBn: String,
    val descriptionBn: String
) {
    COMBINED(
        id = "COMBINED",
        labelBn = "মিলিত মোট (ধারাবাহিক + সামষ্টিক ৪০%)",
        shortLabelBn = "মিলিত ৪০%",
        descriptionBn = "ধারাবাহিক ও সামষ্টিক যোগ করে বিষয়ের পূর্ণমানের ন্যূনতম পাশ শতাংশ পেলে পাস"
    ),
    BOTH_SEPARATE(
        id = "BOTH_SEPARATE",
        labelBn = "উভয় অংশে আলাদা ৪০% (ধারাবাহিক + সামষ্টিক)",
        shortLabelBn = "উভয় অংশ আলাদা",
        descriptionBn = "ধারাবাহিক ও সামষ্টিক প্রতিটি অংশে আলাদাভাবে পাশ শতাংশ পেতে হবে (লিখিতবিহীন বিষয়ে শুধু ধারাবাহিক)"
    ),
    WRITTEN_AND_COMBINED(
        id = "WRITTEN_AND_COMBINED",
        labelBn = "সামষ্টিক ৪০% + মিলিত মোট ৪০%",
        shortLabelBn = "সামষ্টিক + মিলিত",
        descriptionBn = "সামষ্টিক (লিখিত) অংশে আলাদা পাশ শতাংশ ও সম্মিলিত মোট নম্বরে পাশ শতাংশ পেতে হবে"
    );

    companion object {
        fun fromId(raw: String?): SubjectComponentPassMode =
            entries.firstOrNull { it.id == raw?.trim() } ?: COMBINED
    }
}

enum class AnnualPassAggregationMode(
    val id: String,
    val labelBn: String,
    val shortLabelBn: String,
    val descriptionBn: String
) {
    ANNUAL_AVG_TOTAL(
        id = "ANNUAL_AVG_TOTAL",
        labelBn = "৩ প্রান্তিকের গড়/মোট ৪০% (বর্তমান)",
        shortLabelBn = "৩ প্রান্তিকের গড়",
        descriptionBn = "সক্রিয় প্রান্তিকগুলোর মোট গড় নম্বর পাশ শতাংশ পেলেই বার্ষিক পাস"
    ),
    ANNUAL_AVG_COMPONENTS(
        id = "ANNUAL_AVG_COMPONENTS",
        labelBn = "৩ প্রান্তিকের গড়ে অংশভিত্তিক আলাদা ৪০%",
        shortLabelBn = "গড় অংশভিত্তিক",
        descriptionBn = "সক্রিয় প্রান্তিকগুলোর ধারাবাহিকের গড় এবং সামষ্টিকের গড় আলাদাভাবে পাশ শতাংশ পেতে হবে"
    ),
    EVERY_TERM_MUST_PASS(
        id = "EVERY_TERM_MUST_PASS",
        labelBn = "প্রতি প্রান্তিকে আলাদাভাবে পাস বাধ্যতামূলক",
        shortLabelBn = "সব প্রান্তিকে পাস",
        descriptionBn = "প্রবেশকৃত প্রতিটি প্রান্তিকেই বিষয়টি পাস করতে হবে; ১টি প্রান্তিকে ফেল করলেও বার্ষিকে ফেল"
    );

    companion object {
        fun fromId(raw: String?): AnnualPassAggregationMode =
            entries.firstOrNull { it.id == raw?.trim() } ?: ANNUAL_AVG_TOTAL
    }
}

enum class AbsentFailPolicy(
    val id: String,
    val labelBn: String,
    val shortLabelBn: String,
    val descriptionBn: String
) {
    ANY_ABSENT_IS_FAIL(
        id = "ANY_ABSENT_IS_FAIL",
        labelBn = "যেকোনো অংশে অনুপস্থিত (A) থাকলেই ফেল (বর্তমান)",
        shortLabelBn = "A থাকলেই ফেল",
        descriptionBn = "কোনো প্রান্তিকের ধারাবাহিক বা সামষ্টিকে 'A' থাকলে ওই প্রান্তিক এবং বার্ষিকে বিষয়টি অকৃতকার্য হবে"
    ),
    PASS_IF_AVG_OR_TOTAL_PASSES(
        id = "PASS_IF_AVG_OR_TOTAL_PASSES",
        labelBn = "A-কে ০ ধরে মোট/গড় ৪০% হলে পাস (নমনীয়)",
        shortLabelBn = "A = ০ (গড়ে পাস)",
        descriptionBn = "ধারাবাহিক (০/A/নম্বর) + সামষ্টিক >= ৪০% হলে প্রান্তিকে পাস, এবং ৩ প্রান্তিকের গড় >= ৪০% হলে ফেল কাউন্ট হবে না"
    ),
    WRITTEN_ABSENT_ONLY_FAIL(
        id = "WRITTEN_ABSENT_ONLY_FAIL",
        labelBn = "শুধু সামষ্টিক (WR)-এ অনুপস্থিত (A) থাকলে ফেল",
        shortLabelBn = "শুধু লিখিত A = ফেল",
        descriptionBn = "সামষ্টিক পরীক্ষায় 'A' থাকলে ফেল; ধারাবাহিকে 'A' থাকলেও মোট/গড় ৪০%+ হলে পাস"
    );

    companion object {
        fun fromId(raw: String?): AbsentFailPolicy =
            entries.firstOrNull { it.id == raw?.trim() } ?: ANY_ABSENT_IS_FAIL
    }
}

enum class TermPassFailFormat(
    val id: String,
    val labelBn: String,
    val exampleBn: String
) {
    PASS_AND_FAIL("pass_fail", "পাশ ও ফেল", "৬ পাশ / ২ ফেল"),
    PASS_OF_TOTAL("pass_total", "পাশ / মোট", "৬/৮ পাশ"),
    COMPACT_DASH("compact", "সংক্ষিপ্ত (৬-২)", "৬-২"),
    FAIL_ONLY("fail_only", "শুধু ফেল", "২ ফেল");

    companion object {
        fun fromId(raw: String?): TermPassFailFormat =
            entries.firstOrNull { it.id == raw?.trim() } ?: PASS_AND_FAIL
    }
}

data class OfficialGuidelineItem(
    val id: String,
    val sectionLabelBn: String,
    val shortTitleBn: String,
    val summaryBn: String,
    val fullDetailsBn: String,
    val linkedRuleHintBn: String
)

val OFFICIAL_EVAL_GUIDELINES: List<OfficialGuidelineItem> = listOf(
    OfficialGuidelineItem(
        id = "GOVT_2_1_PERCENT",
        sectionLabelBn = "ধারা ২.১",
        shortTitleBn = "শ্রেণিভিত্তিক মূল্যায়নের শতকরা হার",
        summaryBn = "১ম–২য় শ্রেণি: ৫০% ধারাবাহিক + ৫০% সামষ্টিক; ৩য়–৫ম: ৩০% ধারাবাহিক + ৭০% সামষ্টিক",
        fullDetailsBn = "• প্রথম ও দ্বিতীয় শ্রেণি (পাঠ্যপুস্তকযুক্ত বিষয়): ধারাবাহিক মূল্যায়ন ৫০% এবং সামষ্টিক মূল্যায়ন ৫০%।\n" +
            "• তৃতীয়, চতুর্থ ও পঞ্চম শ্রেণি (পাঠ্যপুস্তকযুক্ত বিষয়): ধারাবাহিক মূল্যায়ন ৩০% এবং সামষ্টিক মূল্যায়ন ৭০%।\n" +
            "• পাঠ্যপুস্তকবিহীন বিষয় (১ম–৫ম): শুধুমাত্র শিক্ষক সহায়িকার ভিত্তিতে ১০০% ধারাবাহিক মূল্যায়ন (প্রতি প্রান্তিকে ৫০ নম্বর)।",
        linkedRuleHintBn = "অ্যাপের ডিফল্ট বিষয়-কাঠামো এই হার অনুসারেই সেট করা আছে; চাইলে এই নীতি প্রযোজ্য নয় চিহ্নিত করতে পারেন।"
    ),
    OfficialGuidelineItem(
        id = "GOVT_2_2_MARKS",
        sectionLabelBn = "ধারা ২.২",
        shortTitleBn = "বিষয়ভিত্তিক নম্বর বণ্টন",
        summaryBn = "১ম–২য় শ্রেণি সর্বমোট ৫০০ নম্বর; ৩য়–৫ম শ্রেণি সর্বমোট ৭০০ নম্বর (প্রতি প্রান্তিক)",
        fullDetailsBn = "• প্রথম ও দ্বিতীয় শ্রেণি (সর্বমোট ৫০০): বাংলা ১০০ (৫০+৫০), ইংরেজি ১০০ (৫০+৫০), গণিত ১০০ (৫০+৫০), সামাজিক বিজ্ঞান ও বিজ্ঞান (সমন্বিত) ৫০, ধর্মশিক্ষা ৫০, শিল্পকলা ৫০, শারীরিক ও মানসিক স্বাস্থ্য শিক্ষা ৫০।\n" +
            "• তৃতীয়, চতুর্থ ও পঞ্চম শ্রেণি (সর্বমোট ৭০০): বাংলা ১০০ (৩০+৭০), ইংরেজি ১০০ (৩০+৭০), গণিত ১০০ (৩০+৭০), বাংলাদেশ ও বিশ্বপরিচয় ১০০ (৩০+৭০), বিজ্ঞান ১০০ (৩০+৭০), ধর্মশিক্ষা ১০০ (৩০+৭০), শিল্পকলা ৫০, শারীরিক ও মানসিক স্বাস্থ্য শিক্ষা ৫০।",
        linkedRuleHintBn = "প্রতিটি শ্রেণির পূর্ণমান ও নম্বর বণ্টন এই সরকারি ছক অনুসরণ করে।"
    ),
    OfficialGuidelineItem(
        id = "GOVT_2_3_CONTINUOUS",
        sectionLabelBn = "ধারা ২.৩",
        shortTitleBn = "ধারাবাহিক মূল্যায়নের ৪টি ক্ষেত্র",
        summaryBn = "পাঠ্যপুস্তক/সহায়িকার কাজ, শ্রেণিকাজে সক্রিয়তা, ভাষা/বোধগম্যতা ও ক্লাস টেস্ট",
        fullDetailsBn = "প্রতি প্রান্তিকে ধারাবাহিক মূল্যায়নের ৪টি ক্ষেত্র:\n" +
            "• ১.১ পাঠ্যপুস্তক/শিক্ষক সহায়িকার কাজ সম্পন্ন করা (১ম–২য়: ২০, ৩য়–৫ম মূল: ১০)\n" +
            "• ১.২ শ্রেণিকাজে সক্রিয়তা (৫ নম্বর)\n" +
            "• ১.৩ ভাষা দক্ষতা/বিষয়বস্তুর বোধগম্যতা (৫ নম্বর)\n" +
            "• ১.৪ ক্লাস টেস্ট / শ্রেণি অভীক্ষা (১ম–২য়: ২০, ৩য়–৫ম মূল: ১০, ৫০ নম্বরের বিষয়: ২০)",
        linkedRuleHintBn = "নম্বর এডিটর ও বাল্ক শিটে এই ৪টি ক্ষেত্র স্বয়ংক্রিয়ভাবে যোগ হয়ে ধারাবাহিক নম্বর হিসাব হয়।"
    ),
    OfficialGuidelineItem(
        id = "GOVT_3_1_ATTENDANCE",
        sectionLabelBn = "ধারা ৩ (উপস্থিতি)",
        shortTitleBn = "ন্যূনতম ৮৫% শ্রেণি উপস্থিতি",
        summaryBn = "পরবর্তী শ্রেণিতে উত্তীর্ণ হতে প্রতি প্রান্তিকে মোট কার্যদিবসের ন্যূনতম ৮৫% উপস্থিতি",
        fullDetailsBn = "সরকারি নির্দেশনা ধারা ৩ অনুযায়ী পরবর্তী শ্রেণিতে উত্তীর্ণ হতে হলে শিক্ষার্থীকে প্রতি প্রান্তিকে মোট কার্যদিবসের ন্যূনতম ৮৫% শ্রেণিতে উপস্থিত থাকতে হবে। বিদ্যালয়ের প্রয়োজনে নিচে এই হার পরিবর্তন বা শর্তটি বন্ধ রাখা যাবে।",
        linkedRuleHintBn = "শর্ত ১ ও ৪-এর সাথে যুক্ত (ডিফল্ট অফ; প্রয়োজনে অন ও হার পরিবর্তনযোগ্য)।"
    ),
    OfficialGuidelineItem(
        id = "GOVT_3_2_PASS",
        sectionLabelBn = "ধারা ৩ (পাশ নম্বর)",
        shortTitleBn = "বিষয়ভিত্তিক ৪০% ও বিশেষ শিক্ষার্থীর ৩৩% পাশ",
        summaryBn = "সাধারণ শিক্ষার্থী ৪০% ও বিশেষ চাহিদাসম্পন্ন শিক্ষার্থী ৩৩% পেলে পাশ",
        fullDetailsBn = "• সাধারণ শিক্ষার্থীর বিষয়ভিত্তিক পাশ নম্বর ৪০%।\n" +
            "• বিশেষ চাহিদাসম্পন্ন শিক্ষার্থীর ক্ষেত্রে পাশ নম্বর ৩৩%।\n" +
            "• গড় পাস: পরবর্তী শ্রেণিতে উত্তীর্ণ হতে তিন প্রান্তিকে মোট নম্বরের গড় ৪০% (বা বিশেষ ক্ষেত্রে ৩৩%) নম্বর পেতে হবে।",
        linkedRuleHintBn = "শর্ত ২, ৩, ৪ ও ৫-এর মাধ্যমে নিয়ন্ত্রিত।"
    ),
    OfficialGuidelineItem(
        id = "GOVT_3_4_ABSENT",
        sectionLabelBn = "ধারা ৩ (অনুপস্থিতি ও বিকল্প পরীক্ষা)",
        shortTitleBn = "সামষ্টিক পরীক্ষায় উপস্থিতি ও অনুপস্থিত 'A'",
        summaryBn = "অনিবার্য কারণে অনুপস্থিত থাকলে ১০ কর্মদিবসের মধ্যে বিকল্প পরীক্ষার বিধান",
        fullDetailsBn = "প্রতি প্রান্তিকের সামষ্টিক পরীক্ষায় শিক্ষার্থীকে উপস্থিত থাকতে হবে। অসুস্থতাজনিত বা অনিবার্য কারণে কোনো পরীক্ষায় অংশগ্রহণ করতে না পারলে শিক্ষার্থীর আবেদনের পরিপ্রেক্ষিতে বিদ্যালয় কর্তৃপক্ষ পরবর্তী ১০ কর্মদিবসের মধ্যে নতুন প্রশ্নপত্রে বিকল্প পরীক্ষা গ্রহণ করবেন। বিকল্প পরীক্ষার আগে পর্যন্ত অনুপস্থিত ঘরে 'A' ব্যবহার করা যাবে।",
        linkedRuleHintBn = "শর্ত ৭ অনুযায়ী অনুপস্থিত 'A' এবং প্রাপ্ত '0' আলাদাভাবে সংরক্ষিত হয়; শর্ত ৭ থেকে অনুপস্থিতিকে অকৃতকার্য ধরা অন/অফ করা যাবে।"
    ),
    OfficialGuidelineItem(
        id = "GOVT_4_2_PROGRESS",
        sectionLabelBn = "ধারা ৪.২",
        shortTitleBn = "গ্রেডিং, প্রান্তিক গড় ও গুণাবলি",
        summaryBn = "A (৮০–১০০%), B (৬০–৭৯%), C (৪০–৫৯%), D (০–৩৯%) ও গুণাবলি 'ক'/'খ'/'গ'",
        fullDetailsBn = "• প্রতি প্রান্তিকে প্রতি বিষয়ে ধারাবাহিক ও সামষ্টিক নম্বরের সমষ্টি করে মোট নম্বর হিসাব হবে।\n" +
            "• ৩য় প্রান্তিক শেষে ৩ প্রান্তিকের গড় নম্বর (এবং চলমান ১ বা ২ প্রান্তিক থাকলে প্রাপ্ত প্রান্তিক অনুযায়ী গড়) ও মোট নম্বরের শতকরা হার অনুসারে সমন্বিত গ্রেড প্রদান করতে হবে:\n" +
            "  A: ৮০%-১০০% (অতি উত্তম), B: ৬০%-৭৯% (উত্তম), C: ৪০%-৫৯% (সন্তোষজনক), D: ০%-৩৯% (সহায়তা প্রয়োজন)।\n" +
            "• ব্যক্তিগত ও সামাজিক গুণাবলি ('সক্রিয়তা', 'শৃঙ্খলা' ও 'আচরণ'): ক / খ / গ।",
        linkedRuleHintBn = "শর্ত ৬ ও ৮-এ প্রান্তিক গড় ও গুণাবলি-ভিত্তিক টাই-ব্রেকার সংযুক্ত।"
    )
)

val DEFAULT_CORE_LOWER_SUBJECTS: Set<String> = setOf("BAN", "ENG", "MATH")
val DEFAULT_CORE_UPPER_SUBJECTS: Set<String> = setOf("BAN", "ENG", "MATH", "BGW", "SCI", "REL")

data class ResultEvaluationRules(
    // Rule 1: ন্যূনতম উপস্থিতির শর্ত (Default OFF)
    val attendanceRuleEnabled: Boolean = false,
    val minAttendancePct: Double = 85.0,

    // Rule 2: বিষয়ভিত্তিক পাশ নম্বর ও ফেইল নির্দেশক
    val subjectPassRuleEnabled: Boolean = true,
    val regularPassPct: Double = 40.0,
    val showFailIndicator: Boolean = true,
    val failIndicatorStyle: FailIndicatorStyle = FailIndicatorStyle.ASTERISK,

    // Rule 3: বিশেষ চাহিদাসম্পন্ন শিক্ষার্থীর ৩৩%
    val specialNeedsRuleEnabled: Boolean = true,
    val specialNeedsPassPct: Double = 33.0,

    // Rule 4: পরবর্তী শ্রেণিতে উত্তীর্ণ হওয়ার শর্ত (Default গড়ে ৪০% পাস ON)
    val promotionCheckAvgPass: Boolean = true,
    val promotionCheckAttendance: Boolean = false,
    val promotionCheckAllSubjects: Boolean = false,

    // Rule 5: অনুত্তীর্ণ শিক্ষার্থীর মেধাক্রম শ্রেণিবিন্যাস
    val meritTierAllSubPassFirst: Boolean = true,
    val meritTierAvgPassEnabled: Boolean = true,
    val meritFailSubCountPriority: Boolean = true,
    val meritRankForFailedStudents: Boolean = true,
    val meritMaxFailSubCount: Int = -1,

    // Rule 6: প্রান্তিকভিত্তিক গড় (১/২/৩ প্রান্তিক অনুযায়ী গড়)
    val dynamicTermAveraging: Boolean = true,

    // Rule 7: অনুপস্থিত 'A' থাকলে সেই বিষয় অকৃতকার্য গণ্য হবে কি না
    val absentCountsAsFail: Boolean = true,

    // Rule 8: মেধাক্রম যৌথ ও টাই-ব্রেকার
    val jointMeritEnabled: Boolean = false,
    val tieBreakAttendance: Boolean = false,
    val tieBreakTraits: Boolean = false,
    val tieBreakPrevRoll: Boolean = true,

    // Rule 9: শুধু মূল বিষয়ভিত্তিক ফলাফল ও মোট গণনা (১ম–২য়: ৩০০, ৩য়–৫ম: ৬০০)
    val coreSubjectsOnlyEnabled: Boolean = false,
    val excludedSubjectsShowFailIndicator: Boolean = false,
    val useCustomSubjectSelection: Boolean = false,
    val customLowerCoreKeys: Set<String> = DEFAULT_CORE_LOWER_SUBJECTS,
    val customUpperCoreKeys: Set<String> = DEFAULT_CORE_UPPER_SUBJECTS,

    // বয়স গণনার বেস তারিখ (খালি থাকলে সংশ্লিষ্ট শিক্ষাবর্ষের ১ জানুয়ারি ব্যবহৃত হবে; ফরম্যাট dd/MM/yyyy)
    val ageBaseDate: String = "",

    // কোন সরকারি নির্দেশনা কার্ডে "এই শর্ত এপ্লাই হবে না" টিক দেওয়া আছে
    val ignoredGuidelineIds: Set<String> = emptySet(),

    // প্রমোশন ও ভর্তির সময় নতুন শ্রেণিতে রোল সাজানোর ক্রম
    val rollOrderSequence: RollOrderSequence = RollOrderSequence.MERIT_REPEATER_NEW,

    // নম্বর, গড় ও শতাংশ প্রদর্শনে দশমিক ঘরের সংখ্যা (০ = পূর্ণসংখ্যা, ১ = ১ ঘর, ২ = ২ ঘর)
    val markDecimalPrecision: MarkDecimalPrecision = MarkDecimalPrecision.TWO_DECIMALS,

    // বিষয়ের ভেতরের অংশভিত্তিক পাস ধরন, বার্ষিক গড়/প্রতি প্রান্তিক হিসাব এবং অনুপস্থিত (A) নীতি
    val subjectComponentPassMode: SubjectComponentPassMode = SubjectComponentPassMode.COMBINED,
    val annualPassAggregationMode: AnnualPassAggregationMode = AnnualPassAggregationMode.ANNUAL_AVG_TOTAL,
    val absentFailPolicy: AbsentFailPolicy =
        if (absentCountsAsFail) AbsentFailPolicy.ANY_ABSENT_IS_FAIL else AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES,

    // প্রান্তিক-ভেদে বিষয়ভিত্তিক পাশ/ফেল সংখ্যা দেখানোর ঐচ্ছিক সেটিংস (ডিফল্ট সব অফ — বর্তমান নিয়ম অক্ষুণ্ন)
    val showTermPassFailInEditor: Boolean = false,
    val showTermPassFailInDashboard: Boolean = false,
    val showTermPassFailInTabulation: Boolean = false,
    val showTermPassFailInReportCard: Boolean = false,
    val termPassFailFormat: TermPassFailFormat = TermPassFailFormat.PASS_AND_FAIL
) {
    fun isGuidelineIgnored(id: String): Boolean = id in ignoredGuidelineIds

    fun anyTermPassFailDisplayEnabled(): Boolean =
        showTermPassFailInEditor ||
            showTermPassFailInDashboard ||
            showTermPassFailInTabulation ||
            showTermPassFailInReportCard

    fun enabledTermPassFailPlaceCount(): Int = listOf(
        showTermPassFailInEditor,
        showTermPassFailInDashboard,
        showTermPassFailInTabulation,
        showTermPassFailInReportCard
    ).count { it }

    fun effectiveAbsentFailPolicy(): AbsentFailPolicy =
        if (!absentCountsAsFail) AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES else absentFailPolicy

    fun isEligibleForMeritRank(eval: StudentEvalSummary): Boolean {
        if (!eval.hasAnyData) return false
        if (!meritRankForFailedStudents && !eval.isPromoted) return false
        val limit = meritMaxFailSubCount.coerceIn(-1, 12)
        if (limit >= 0 && eval.failedSubjectKeys.size > limit) return false
        return true
    }

    fun effectiveLowerCoreKeys(): Set<String> =
        if (useCustomSubjectSelection) {
            customLowerCoreKeys.ifEmpty { DEFAULT_CORE_LOWER_SUBJECTS }
        } else {
            DEFAULT_CORE_LOWER_SUBJECTS
        }

    fun effectiveUpperCoreKeys(): Set<String> =
        if (useCustomSubjectSelection) {
            customUpperCoreKeys.ifEmpty { DEFAULT_CORE_UPPER_SUBJECTS }
        } else {
            DEFAULT_CORE_UPPER_SUBJECTS
        }

    fun toFirestoreMap(): Map<String, Any> {
        val map = linkedMapOf<String, Any>(
            "attendanceRuleEnabled" to attendanceRuleEnabled,
            "minAttendancePct" to minAttendancePct.coerceIn(1.0, 100.0),
            "subjectPassRuleEnabled" to subjectPassRuleEnabled,
            "regularPassPct" to regularPassPct.coerceIn(1.0, 100.0),
            "showFailIndicator" to showFailIndicator,
            "failIndicatorStyle" to failIndicatorStyle.id,
            "specialNeedsRuleEnabled" to specialNeedsRuleEnabled,
            "specialNeedsPassPct" to specialNeedsPassPct.coerceIn(1.0, 100.0),
            "promotionCheckAvgPass" to promotionCheckAvgPass,
            "promotionCheckAttendance" to promotionCheckAttendance,
            "promotionCheckAllSubjects" to promotionCheckAllSubjects,
            "meritTierAllSubPassFirst" to meritTierAllSubPassFirst,
            "meritTierAvgPassEnabled" to meritTierAvgPassEnabled,
            "meritFailSubCountPriority" to meritFailSubCountPriority,
            "meritRankForFailedStudents" to meritRankForFailedStudents,
            "dynamicTermAveraging" to dynamicTermAveraging,
            "absentCountsAsFail" to absentCountsAsFail,
            "jointMeritEnabled" to jointMeritEnabled,
            "tieBreakAttendance" to tieBreakAttendance,
            "tieBreakTraits" to tieBreakTraits,
            "tieBreakPrevRoll" to tieBreakPrevRoll,
            "coreSubjectsOnlyEnabled" to coreSubjectsOnlyEnabled,
            "excludedSubjectsShowFailIndicator" to excludedSubjectsShowFailIndicator,
            "useCustomSubjectSelection" to useCustomSubjectSelection,
            "rollOrderSequence" to rollOrderSequence.id,
            "markDecimalPrecision" to markDecimalPrecision.id
        )
        if (useCustomSubjectSelection || customLowerCoreKeys != DEFAULT_CORE_LOWER_SUBJECTS) {
            map["customLowerCoreKeys"] = customLowerCoreKeys.sorted()
        }
        if (useCustomSubjectSelection || customUpperCoreKeys != DEFAULT_CORE_UPPER_SUBJECTS) {
            map["customUpperCoreKeys"] = customUpperCoreKeys.sorted()
        }
        val cleanAgeBaseDate = ageBaseDate.trim()
        if (cleanAgeBaseDate.isNotEmpty()) {
            map["ageBaseDate"] = cleanAgeBaseDate
        }
        if (ignoredGuidelineIds.isNotEmpty()) {
            map["ignoredGuidelineIds"] = ignoredGuidelineIds.sorted()
        }
        val safeMaxFailSub = meritMaxFailSubCount.coerceIn(-1, 12)
        val effAbsentPolicy = effectiveAbsentFailPolicy()
        val hasCustomTermPf = showTermPassFailInEditor ||
            showTermPassFailInDashboard ||
            showTermPassFailInTabulation ||
            showTermPassFailInReportCard ||
            termPassFailFormat != TermPassFailFormat.PASS_AND_FAIL
        val hasCustomPassModes = subjectComponentPassMode != SubjectComponentPassMode.COMBINED ||
            annualPassAggregationMode != AnnualPassAggregationMode.ANNUAL_AVG_TOTAL ||
            effAbsentPolicy == AbsentFailPolicy.WRITTEN_ABSENT_ONLY_FAIL ||
            safeMaxFailSub >= 0 ||
            hasCustomTermPf
        if (hasCustomPassModes) {
            val baseModes = "${subjectComponentPassMode.id}|${annualPassAggregationMode.id}|${effAbsentPolicy.id}|$safeMaxFailSub"
            map["passEvalModes"] = if (hasCustomTermPf) {
                val flags = "${if (showTermPassFailInEditor) 1 else 0}${if (showTermPassFailInDashboard) 1 else 0}${if (showTermPassFailInTabulation) 1 else 0}${if (showTermPassFailInReportCard) 1 else 0}"
                "$baseModes|$flags:${termPassFailFormat.id}"
            } else if (safeMaxFailSub >= 0) {
                baseModes
            } else {
                "${subjectComponentPassMode.id}|${annualPassAggregationMode.id}|${effAbsentPolicy.id}"
            }
        }
        if (map.size > 30) {
            val defaultRemovable = listOf<Pair<String, Any>>(
                "excludedSubjectsShowFailIndicator" to false,
                "useCustomSubjectSelection" to false,
                "jointMeritEnabled" to false,
                "tieBreakAttendance" to false,
                "tieBreakTraits" to false,
                "attendanceRuleEnabled" to false,
                "promotionCheckAttendance" to false,
                "promotionCheckAllSubjects" to false,
                "coreSubjectsOnlyEnabled" to false,
                "failIndicatorStyle" to FailIndicatorStyle.ASTERISK.id,
                "rollOrderSequence" to RollOrderSequence.MERIT_REPEATER_NEW.id,
                "markDecimalPrecision" to MarkDecimalPrecision.TWO_DECIMALS.id,
                "regularPassPct" to 40.0,
                "specialNeedsPassPct" to 33.0,
                "minAttendancePct" to 85.0
            )
            for ((k, defVal) in defaultRemovable) {
                if (map.size <= 30) break
                if (map[k] == defVal) map.remove(k)
            }
            if (map.size > 30 && map.containsKey("passEvalModes")) {
                map.remove("absentCountsAsFail")
            }
        }
        return map
    }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("attendanceRuleEnabled", attendanceRuleEnabled)
        put("minAttendancePct", minAttendancePct)
        put("subjectPassRuleEnabled", subjectPassRuleEnabled)
        put("regularPassPct", regularPassPct)
        put("showFailIndicator", showFailIndicator)
        put("failIndicatorStyle", failIndicatorStyle.id)
        put("specialNeedsRuleEnabled", specialNeedsRuleEnabled)
        put("specialNeedsPassPct", specialNeedsPassPct)
        put("promotionCheckAvgPass", promotionCheckAvgPass)
        put("promotionCheckAttendance", promotionCheckAttendance)
        put("promotionCheckAllSubjects", promotionCheckAllSubjects)
        put("meritTierAllSubPassFirst", meritTierAllSubPassFirst)
        put("meritTierAvgPassEnabled", meritTierAvgPassEnabled)
        put("meritFailSubCountPriority", meritFailSubCountPriority)
        put("meritRankForFailedStudents", meritRankForFailedStudents)
        put("dynamicTermAveraging", dynamicTermAveraging)
        put("absentCountsAsFail", absentCountsAsFail)
        put("jointMeritEnabled", jointMeritEnabled)
        put("tieBreakAttendance", tieBreakAttendance)
        put("tieBreakTraits", tieBreakTraits)
        put("tieBreakPrevRoll", tieBreakPrevRoll)
        put("coreSubjectsOnlyEnabled", coreSubjectsOnlyEnabled)
        put("excludedSubjectsShowFailIndicator", excludedSubjectsShowFailIndicator)
        put("useCustomSubjectSelection", useCustomSubjectSelection)
        put("customLowerCoreKeys", JSONArray(customLowerCoreKeys.sorted()))
        put("customUpperCoreKeys", JSONArray(customUpperCoreKeys.sorted()))
        put("ageBaseDate", ageBaseDate.trim())
        put("ignoredGuidelineIds", JSONArray(ignoredGuidelineIds.sorted()))
        put("rollOrderSequence", rollOrderSequence.id)
        put("markDecimalPrecision", markDecimalPrecision.id)
        put("subjectComponentPassMode", subjectComponentPassMode.id)
        put("annualPassAggregationMode", annualPassAggregationMode.id)
        put("absentFailPolicy", effectiveAbsentFailPolicy().id)
        put("meritMaxFailSubCount", meritMaxFailSubCount.coerceIn(-1, 12))
        put("showTermPassFailInEditor", showTermPassFailInEditor)
        put("showTermPassFailInDashboard", showTermPassFailInDashboard)
        put("showTermPassFailInTabulation", showTermPassFailInTabulation)
        put("showTermPassFailInReportCard", showTermPassFailInReportCard)
        put("termPassFailFormat", termPassFailFormat.id)
    }

    companion object {
        fun fromMap(map: Map<*, *>?): ResultEvaluationRules {
            if (map == null) return ResultEvaluationRules()
            fun bool(key: String, def: Boolean): Boolean = (map[key] as? Boolean) ?: def
            fun dbl(key: String, def: Double): Double =
                (map[key] as? Number)?.toDouble()?.takeIf { it.isFinite() }?.coerceIn(1.0, 100.0) ?: def
            fun keySet(key: String, def: Set<String>): Set<String> {
                val parsed = (map[key] as? List<*>)
                    ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                    ?.toSet()
                return if (parsed.isNullOrEmpty()) def else parsed
            }

            val ignored = (map["ignoredGuidelineIds"] as? List<*>)
                ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                ?.toSet()
                ?: emptySet()

            val packedParts = (map["passEvalModes"] as? String)?.split('|')
            val compModeRaw = (map["subjectComponentPassMode"] as? String) ?: packedParts?.getOrNull(0)
            val annualModeRaw = (map["annualPassAggregationMode"] as? String) ?: packedParts?.getOrNull(1)
            val absPolicyRaw = (map["absentFailPolicy"] as? String) ?: packedParts?.getOrNull(2)
            val rawMaxFailSub = (map["meritMaxFailSubCount"] as? Number)?.toInt()
                ?: packedParts?.getOrNull(3)?.toIntOrNull()
                ?: -1
            val resolvedMaxFailSub = rawMaxFailSub.coerceIn(-1, 12)
            val packedTermPf = packedParts?.getOrNull(4)?.split(':')
            val packedTermFlags = packedTermPf?.getOrNull(0).orEmpty()
            val showPfEditor = (map["showTermPassFailInEditor"] as? Boolean) ?: (packedTermFlags.getOrNull(0) == '1')
            val showPfDashboard = (map["showTermPassFailInDashboard"] as? Boolean) ?: (packedTermFlags.getOrNull(1) == '1')
            val showPfTabulation = (map["showTermPassFailInTabulation"] as? Boolean) ?: (packedTermFlags.getOrNull(2) == '1')
            val showPfReport = (map["showTermPassFailInReportCard"] as? Boolean) ?: (packedTermFlags.getOrNull(3) == '1')
            val pfFormatRaw = (map["termPassFailFormat"] as? String) ?: packedTermPf?.getOrNull(1)
            val rawAbsentBool = bool("absentCountsAsFail", true)
            val resolvedAbsPolicy = if (absPolicyRaw != null) {
                AbsentFailPolicy.fromId(absPolicyRaw)
            } else if (rawAbsentBool) {
                AbsentFailPolicy.ANY_ABSENT_IS_FAIL
            } else {
                AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES
            }
            val resolvedAbsentBool = resolvedAbsPolicy != AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES

            return ResultEvaluationRules(
                attendanceRuleEnabled = bool("attendanceRuleEnabled", false),
                minAttendancePct = dbl("minAttendancePct", 85.0),
                subjectPassRuleEnabled = bool("subjectPassRuleEnabled", true),
                regularPassPct = dbl("regularPassPct", 40.0),
                showFailIndicator = bool("showFailIndicator", true),
                failIndicatorStyle = FailIndicatorStyle.fromId(map["failIndicatorStyle"] as? String),
                specialNeedsRuleEnabled = bool("specialNeedsRuleEnabled", true),
                specialNeedsPassPct = dbl("specialNeedsPassPct", 33.0),
                promotionCheckAvgPass = bool("promotionCheckAvgPass", true),
                promotionCheckAttendance = bool("promotionCheckAttendance", false),
                promotionCheckAllSubjects = bool("promotionCheckAllSubjects", false),
                meritTierAllSubPassFirst = bool("meritTierAllSubPassFirst", true),
                meritTierAvgPassEnabled = bool("meritTierAvgPassEnabled", true),
                meritFailSubCountPriority = bool("meritFailSubCountPriority", true),
                meritRankForFailedStudents = bool("meritRankForFailedStudents", true),
                meritMaxFailSubCount = resolvedMaxFailSub,
                dynamicTermAveraging = bool("dynamicTermAveraging", true),
                absentCountsAsFail = resolvedAbsentBool,
                jointMeritEnabled = bool("jointMeritEnabled", false),
                tieBreakAttendance = bool("tieBreakAttendance", false),
                tieBreakTraits = bool("tieBreakTraits", false),
                tieBreakPrevRoll = bool("tieBreakPrevRoll", true),
                coreSubjectsOnlyEnabled = bool("coreSubjectsOnlyEnabled", false),
                excludedSubjectsShowFailIndicator = bool("excludedSubjectsShowFailIndicator", false),
                useCustomSubjectSelection = bool("useCustomSubjectSelection", false),
                customLowerCoreKeys = keySet("customLowerCoreKeys", DEFAULT_CORE_LOWER_SUBJECTS),
                customUpperCoreKeys = keySet("customUpperCoreKeys", DEFAULT_CORE_UPPER_SUBJECTS),
                ageBaseDate = (map["ageBaseDate"] as? String)?.trim().orEmpty(),
                ignoredGuidelineIds = ignored,
                rollOrderSequence = RollOrderSequence.fromId(map["rollOrderSequence"] as? String),
                markDecimalPrecision = MarkDecimalPrecision.fromId(map["markDecimalPrecision"] as? String),
                subjectComponentPassMode = SubjectComponentPassMode.fromId(compModeRaw),
                annualPassAggregationMode = AnnualPassAggregationMode.fromId(annualModeRaw),
                absentFailPolicy = resolvedAbsPolicy,
                showTermPassFailInEditor = showPfEditor,
                showTermPassFailInDashboard = showPfDashboard,
                showTermPassFailInTabulation = showPfTabulation,
                showTermPassFailInReportCard = showPfReport,
                termPassFailFormat = TermPassFailFormat.fromId(pfFormatRaw)
            )
        }

        fun fromJsonObject(obj: JSONObject?): ResultEvaluationRules {
            if (obj == null) return ResultEvaluationRules()
            fun readSet(key: String, def: Set<String>): Set<String> {
                val arr = obj.optJSONArray(key) ?: return def
                val parsed = buildSet {
                    for (i in 0 until arr.length()) {
                        arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
                    }
                }
                return parsed.ifEmpty { def }
            }
            val arr = obj.optJSONArray("ignoredGuidelineIds")
            val ignored = buildSet {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
                    }
                }
            }
            val rawAbsentBool = obj.optBoolean("absentCountsAsFail", true)
            val resolvedAbsPolicy = if (obj.has("absentFailPolicy")) {
                AbsentFailPolicy.fromId(obj.optString("absentFailPolicy", ""))
            } else if (rawAbsentBool) {
                AbsentFailPolicy.ANY_ABSENT_IS_FAIL
            } else {
                AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES
            }
            val resolvedAbsentBool = resolvedAbsPolicy != AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES

            return ResultEvaluationRules(
                attendanceRuleEnabled = obj.optBoolean("attendanceRuleEnabled", false),
                minAttendancePct = obj.optDouble("minAttendancePct", 85.0).takeIf { it.isFinite() }?.coerceIn(1.0, 100.0) ?: 85.0,
                subjectPassRuleEnabled = obj.optBoolean("subjectPassRuleEnabled", true),
                regularPassPct = obj.optDouble("regularPassPct", 40.0).takeIf { it.isFinite() }?.coerceIn(1.0, 100.0) ?: 40.0,
                showFailIndicator = obj.optBoolean("showFailIndicator", true),
                failIndicatorStyle = FailIndicatorStyle.fromId(obj.optString("failIndicatorStyle", FailIndicatorStyle.ASTERISK.id)),
                specialNeedsRuleEnabled = obj.optBoolean("specialNeedsRuleEnabled", true),
                specialNeedsPassPct = obj.optDouble("specialNeedsPassPct", 33.0).takeIf { it.isFinite() }?.coerceIn(1.0, 100.0) ?: 33.0,
                promotionCheckAvgPass = obj.optBoolean("promotionCheckAvgPass", true),
                promotionCheckAttendance = obj.optBoolean("promotionCheckAttendance", false),
                promotionCheckAllSubjects = obj.optBoolean("promotionCheckAllSubjects", false),
                meritTierAllSubPassFirst = obj.optBoolean("meritTierAllSubPassFirst", true),
                meritTierAvgPassEnabled = obj.optBoolean("meritTierAvgPassEnabled", true),
                meritFailSubCountPriority = obj.optBoolean("meritFailSubCountPriority", true),
                meritRankForFailedStudents = obj.optBoolean("meritRankForFailedStudents", true),
                meritMaxFailSubCount = obj.optInt("meritMaxFailSubCount", -1).coerceIn(-1, 12),
                dynamicTermAveraging = obj.optBoolean("dynamicTermAveraging", true),
                absentCountsAsFail = resolvedAbsentBool,
                jointMeritEnabled = obj.optBoolean("jointMeritEnabled", false),
                tieBreakAttendance = obj.optBoolean("tieBreakAttendance", false),
                tieBreakTraits = obj.optBoolean("tieBreakTraits", false),
                tieBreakPrevRoll = obj.optBoolean("tieBreakPrevRoll", true),
                coreSubjectsOnlyEnabled = obj.optBoolean("coreSubjectsOnlyEnabled", false),
                excludedSubjectsShowFailIndicator = obj.optBoolean("excludedSubjectsShowFailIndicator", false),
                useCustomSubjectSelection = obj.optBoolean("useCustomSubjectSelection", false),
                customLowerCoreKeys = readSet("customLowerCoreKeys", DEFAULT_CORE_LOWER_SUBJECTS),
                customUpperCoreKeys = readSet("customUpperCoreKeys", DEFAULT_CORE_UPPER_SUBJECTS),
                ageBaseDate = obj.optString("ageBaseDate", "").trim(),
                ignoredGuidelineIds = ignored,
                rollOrderSequence = RollOrderSequence.fromId(obj.optString("rollOrderSequence", "")),
                markDecimalPrecision = MarkDecimalPrecision.fromId(obj.optString("markDecimalPrecision", "")),
                subjectComponentPassMode = SubjectComponentPassMode.fromId(obj.optString("subjectComponentPassMode", "")),
                annualPassAggregationMode = AnnualPassAggregationMode.fromId(obj.optString("annualPassAggregationMode", "")),
                absentFailPolicy = resolvedAbsPolicy,
                showTermPassFailInEditor = obj.optBoolean("showTermPassFailInEditor", false),
                showTermPassFailInDashboard = obj.optBoolean("showTermPassFailInDashboard", false),
                showTermPassFailInTabulation = obj.optBoolean("showTermPassFailInTabulation", false),
                showTermPassFailInReportCard = obj.optBoolean("showTermPassFailInReportCard", false),
                termPassFailFormat = TermPassFailFormat.fromId(obj.optString("termPassFailFormat", ""))
            )
        }
    }
}

// ---------- বিশেষ চাহিদা ও অনুপস্থিত (A) হেল্পার ----------

const val X_KEY_SPECIAL_NEEDS = "SPECIAL_NEEDS"

fun absKey(subKey: String, term: Int, comp: String): String =
    "ABS_${subKey}_${term}_$comp"

fun isAbsentXKey(xKey: String): Boolean {
    if (!xKey.startsWith("ABS_")) return false
    val parts = xKey.split('_')
    return parts.size == 4 &&
        parts[2].toIntOrNull() in 1..3 &&
        (parts[3] == "WR" || parts[3] == "CONT")
}

fun absentSubjectFromXKey(xKey: String): String? =
    if (isAbsentXKey(xKey)) xKey.split('_')[1] else null

fun isAbsentToken(raw: String): Boolean {
    val clean = raw.trim().lowercase().trimEnd('.')
    return clean in setOf("a", "ab", "abs", "absent", "অনু", "অনুঃ", "অনুপস্থিত", "অনুপস্থিতি")
}

val Student.isSpecialNeeds: Boolean
    get() {
        val raw = x[X_KEY_SPECIAL_NEEDS]?.trim()?.lowercase().orEmpty()
        return raw == "1" || raw == "true" || raw == "yes" || raw == "হ্যাঁ"
    }

fun Student.withSpecialNeeds(enabled: Boolean): Student {
    val nextX = x.toMutableMap()
    if (enabled) nextX[X_KEY_SPECIAL_NEEDS] = "1" else nextX.remove(X_KEY_SPECIAL_NEEDS)
    return copy(x = nextX)
}

fun Student.isCompAbsent(subKey: String, term: Int, comp: String): Boolean {
    val key = absKey(subKey, term, comp)
    val raw = x[key]?.trim().orEmpty()
    return raw == "1" || raw.equals("true", ignoreCase = true) || raw.equals("A", ignoreCase = true)
}

fun Student.isSubTermAbsent(sub: Sub, term: Int): Boolean {
    val wrAbs = sub.written > 0 && isCompAbsent(sub.key, term, "WR")
    val contAbs = isCompAbsent(sub.key, term, "CONT")
    return wrAbs || contAbs
}

fun Student.isSubFullyAbsent(sub: Sub, term: Int): Boolean {
    val contAbs = isCompAbsent(sub.key, term, "CONT")
    return if (sub.written > 0) {
        val wrAbs = isCompAbsent(sub.key, term, "WR")
        val hasAnyNumericMark = m.keys.any { k ->
            k.startsWith("${sub.key}_${term}_")
        }
        (wrAbs && contAbs) || ((wrAbs || contAbs) && !hasAnyNumericMark)
    } else {
        contAbs
    }
}

fun Student.hasSubAbsent(sub: Sub, term: Int): Boolean =
    isCompAbsent(sub.key, term, "WR") || isCompAbsent(sub.key, term, "CONT")

fun Student.hasTermAbsent(term: Int): Boolean =
    x.entries.any { (k, v) ->
        v.isNotBlank() && isAbsentXKey(k) && k.split('_').getOrNull(2)?.toIntOrNull() == term
    }

fun Student.withCompAbsent(sub: Sub, term: Int, comp: String, absent: Boolean): Student {
    val nextX = x.toMutableMap()
    val nextM = m.toMutableMap()
    val key = absKey(sub.key, term, comp)
    if (absent) {
        nextX[key] = "1"
        if (comp == "WR") {
            nextM.remove(mk(sub.key, term, "WR"))
        } else if (comp == "CONT") {
            listOf("TB", "ACT", "LANG", "CT", "CONT", "TOTAL").forEach { c ->
                nextM.remove(mk(sub.key, term, c))
            }
        }
    } else {
        nextX.remove(key)
    }
    return copy(m = nextM, x = nextX)
}

// ---------- মূল্যায়ন ও মেধাক্রম ইঞ্জিন ----------

data class StudentEvalSummary(
    val hasAnyData: Boolean,
    val activeTerms: List<Int>,
    val obtainedAvgTotal: Double,
    val maxTotal: Double,
    val pct: Double,
    val grade: String,
    val passPctUsed: Double,
    val allSubjectsPassed: Boolean,
    val failedSubjectKeys: Set<String>,
    val absentSubjectKeys: Set<String>,
    val attendancePct: Double?,
    val attendancePassed: Boolean,
    val traitScore: Double,
    val traitCount: Int,
    val isPromoted: Boolean,
    val promotionFailureReasons: List<String>,
    val meritTier: Int
)

data class TermPassFailSummary(
    val term: Int,
    val evaluatedCount: Int,
    val passedCount: Int,
    val failedCount: Int
)

data class RankedStudentResult(
    val student: Student,
    val eval: StudentEvalSummary,
    val rank: Int,
    val isJointRank: Boolean
)

object ResultRulesEngine {

    fun coreSubjectKeysFor(
        cls: Int,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): Set<String> = if (syllabusTierForClass(cls, settings) <= 2) {
        rules.effectiveLowerCoreKeys()
    } else {
        rules.effectiveUpperCoreKeys()
    }

    fun evaluatedSubjectKeysFor(
        cls: Int,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): Set<String>? {
        if (!rules.coreSubjectsOnlyEnabled) return null
        return coreSubjectKeysFor(cls, rules, settings)
    }

    fun isSubjectEvaluated(
        cls: Int,
        subKey: String,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): Boolean {
        val allowed = evaluatedSubjectKeysFor(cls, rules, settings) ?: return true
        return subKey in allowed
    }

    fun evaluatedSubjectsForClass(
        cls: Int,
        religion: String,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): List<Sub> {
        val all = subjectsFor(cls, religion, settings)
        val allowed = evaluatedSubjectKeysFor(cls, rules, settings) ?: return all
        return all.filter { it.key in allowed }.ifEmpty { all }
    }

    fun evaluatedSubjectsFor(
        student: Student,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): List<Sub> = evaluatedSubjectsForClass(student.cls, student.religion, rules, settings)

    fun coreSubjectsSummaryNote(
        student: Student,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): String? {
        if (!rules.coreSubjectsOnlyEnabled) return null
        val allSubs = subjectsFor(student.cls, student.religion, settings)
        val evalSubs = evaluatedSubjectsFor(student, rules, settings)
        val evalKeys = evalSubs.map { it.key }.toSet()
        val excludedSubs = allSubs.filter { it.key !in evalKeys }
        if (excludedSubs.isEmpty()) return null

        val evalMax = evalSubs.sumOf { it.max }
        val evalCountBn = bn(evalSubs.size.toString())
        val evalMaxBn = bn(evalMax.toString())
        val prefix = if (rules.useCustomSubjectSelection) "নির্বাচিত" else "মূল"

        fun shortSubName(sub: Sub): String = when (sub.key) {
            "SOC" -> "সম. বিজ্ঞান ও বিজ্ঞান"
            "BGW" -> "বাওবি"
            "REL" -> "ধর্মশিক্ষা"
            "PE" -> "স্বাস্থ্য শিক্ষা"
            else -> sub.bn
        }

        val countPart = if (evalSubs.size <= 3) {
            val includedNames = evalSubs.joinToString(", ") { shortSubName(it) }
            "শুধু $prefix ${evalCountBn}টি বিষয়ে ($includedNames — পূর্ণমান $evalMaxBn) মোট ও ফলাফল গণনা হয়েছে"
        } else {
            "শুধু $prefix ${evalCountBn}টি বিষয়ে (পূর্ণমান $evalMaxBn) মোট ও ফলাফল গণনা হয়েছে"
        }

        val excludedPart = if (excludedSubs.size <= 2) {
            val excludedNames = excludedSubs.joinToString(" ও ") { shortSubName(it) }
            "$excludedNames বিষয়ের নম্বর মোটে যোগ হয়নি।"
        } else {
            "অন্যান্য বিষয়ের নম্বর মোটে যোগ হয়নি।"
        }

        return "নোট: $countPart; $excludedPart"
    }

    fun hasEvaluatedTerm(
        student: Student,
        term: Int,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): Boolean = evaluatedSubjectsFor(student, rules, settings).any { student.hasSub(it, term) }

    fun activeTermsForClass(
        classStudents: List<Student>,
        dynamicTermAveraging: Boolean = true
    ): List<Int> {
        if (!dynamicTermAveraging) return listOf(1, 2, 3)
        val active = (1..3).filter { t ->
            classStudents.any { it.hasTerm(t) }
        }
        return active
    }

    fun activeTermsForClass(
        classStudents: List<Student>,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): List<Int> {
        if (!rules.dynamicTermAveraging) return listOf(1, 2, 3)
        if (!rules.coreSubjectsOnlyEnabled) return activeTermsForClass(classStudents, true)
        return (1..3).filter { t ->
            classStudents.any { hasEvaluatedTerm(it, t, rules, settings) }
        }
    }

    fun activeTermsForStudent(
        student: Student,
        dynamicTermAveraging: Boolean = true
    ): List<Int> {
        if (!dynamicTermAveraging) return listOf(1, 2, 3)
        return (1..3).filter { student.hasTerm(it) }
    }

    fun activeTermsForStudent(
        student: Student,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): List<Int> {
        if (!rules.dynamicTermAveraging) return listOf(1, 2, 3)
        if (!rules.coreSubjectsOnlyEnabled) return activeTermsForStudent(student, true)
        return (1..3).filter { hasEvaluatedTerm(student, it, rules, settings) }
    }

    fun effectivePassPct(student: Student, rules: ResultEvaluationRules): Double =
        if (rules.specialNeedsRuleEnabled && student.isSpecialNeeds) {
            rules.specialNeedsPassPct
        } else {
            rules.regularPassPct
        }

    @JvmOverloads
    fun subjectAvg(
        student: Student,
        sub: Sub,
        activeTerms: List<Int>,
        precision: MarkDecimalPrecision = MarkPrecisionRegistry.current()
    ): Double {
        if (activeTerms.isEmpty()) return 0.0
        val rawAvg = activeTerms.sumOf { student.total(sub, it, precision) } / activeTerms.size.toDouble()
        return roundMark(rawAvg, precision)
    }

    @JvmOverloads
    fun subjectContAvg(
        student: Student,
        sub: Sub,
        activeTerms: List<Int>,
        precision: MarkDecimalPrecision = MarkPrecisionRegistry.current()
    ): Double {
        if (activeTerms.isEmpty()) return 0.0
        val rawAvg = activeTerms.sumOf { student.cont(sub, it, precision) } / activeTerms.size.toDouble()
        return roundMark(rawAvg, precision)
    }

    @JvmOverloads
    fun subjectWrAvg(
        student: Student,
        sub: Sub,
        activeTerms: List<Int>,
        precision: MarkDecimalPrecision = MarkPrecisionRegistry.current()
    ): Double {
        if (activeTerms.isEmpty() || sub.written <= 0) return 0.0
        val rawAvg = activeTerms.sumOf { student.wr(sub, it, precision) } / activeTerms.size.toDouble()
        return roundMark(rawAvg, precision)
    }

    private fun Student.hasComponentBreakdownOrAbsence(sub: Sub, term: Int): Boolean =
        sub.comps.any { m.containsKey(mk(sub.key, term, it.key)) } ||
            m.containsKey(mk(sub.key, term, "CONT")) ||
            (sub.written > 0 && m.containsKey(mk(sub.key, term, "WR"))) ||
            isSubTermAbsent(sub, term)

    private fun isTermAbsentBlocking(
        student: Student,
        sub: Sub,
        term: Int,
        policy: AbsentFailPolicy
    ): Boolean = when (policy) {
        AbsentFailPolicy.ANY_ABSENT_IS_FAIL -> student.isSubTermAbsent(sub, term)
        AbsentFailPolicy.WRITTEN_ABSENT_ONLY_FAIL ->
            if (sub.written > 0) student.isCompAbsent(sub.key, term, "WR")
            else student.isCompAbsent(sub.key, term, "CONT")
        AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES -> false
    }

    fun isSubjectTermFailed(
        student: Student,
        sub: Sub,
        term: Int,
        rules: ResultEvaluationRules
    ): Boolean {
        if (!rules.subjectPassRuleEnabled) return false
        if (!student.hasSub(sub, term)) return false
        if (isTermAbsentBlocking(student, sub, term, rules.effectiveAbsentFailPolicy())) return true

        val passPct = effectivePassPct(student, rules)
        val precision = rules.markDecimalPrecision
        val totalVal = student.total(sub, term, precision)
        val totalThreshold = sub.max * (passPct / 100.0)
        if (sub.written <= 0 || !student.hasComponentBreakdownOrAbsence(sub, term)) {
            return totalVal + 1e-6 < totalThreshold
        }

        val wrMax = sub.written.toDouble()
        val contMax = (sub.max - sub.written).coerceAtLeast(0).toDouble()
        return when (rules.subjectComponentPassMode) {
            SubjectComponentPassMode.COMBINED -> totalVal + 1e-6 < totalThreshold
            SubjectComponentPassMode.BOTH_SEPARATE -> {
                val contFail = contMax > 0.0 && student.cont(sub, term, precision) + 1e-6 < contMax * (passPct / 100.0)
                val wrFail = student.wr(sub, term, precision) + 1e-6 < wrMax * (passPct / 100.0)
                contFail || wrFail
            }
            SubjectComponentPassMode.WRITTEN_AND_COMBINED -> {
                val wrFail = student.wr(sub, term, precision) + 1e-6 < wrMax * (passPct / 100.0)
                val totFail = totalVal + 1e-6 < totalThreshold
                wrFail || totFail
            }
        }
    }

    fun isSubjectAnnualFailed(
        student: Student,
        sub: Sub,
        activeTerms: List<Int>,
        rules: ResultEvaluationRules
    ): Boolean {
        if (!rules.subjectPassRuleEnabled || activeTerms.isEmpty()) return false
        val enteredTerms = activeTerms.filter { student.hasSub(sub, it) }
        if (enteredTerms.isEmpty()) return false

        val absPolicy = rules.effectiveAbsentFailPolicy()
        if (enteredTerms.any { isTermAbsentBlocking(student, sub, it, absPolicy) }) return true

        val passPct = effectivePassPct(student, rules)
        val precision = rules.markDecimalPrecision
        val avgVal = subjectAvg(student, sub, activeTerms, precision)
        val totalThreshold = sub.max * (passPct / 100.0)

        return when (rules.annualPassAggregationMode) {
            AnnualPassAggregationMode.EVERY_TERM_MUST_PASS -> {
                enteredTerms.any { isSubjectTermFailed(student, sub, it, rules) } || (avgVal + 1e-6 < totalThreshold)
            }
            AnnualPassAggregationMode.ANNUAL_AVG_COMPONENTS -> {
                if (sub.written <= 0 || enteredTerms.none { student.hasComponentBreakdownOrAbsence(sub, it) }) {
                    avgVal + 1e-6 < totalThreshold
                } else {
                    val wrMax = sub.written.toDouble()
                    val contMax = (sub.max - sub.written).coerceAtLeast(0).toDouble()
                    val wrFail = subjectWrAvg(student, sub, activeTerms, precision) + 1e-6 < wrMax * (passPct / 100.0)
                    when (rules.subjectComponentPassMode) {
                        SubjectComponentPassMode.WRITTEN_AND_COMBINED ->
                            wrFail || (avgVal + 1e-6 < totalThreshold)
                        else -> {
                            val contFail = contMax > 0.0 &&
                                subjectContAvg(student, sub, activeTerms, precision) + 1e-6 < contMax * (passPct / 100.0)
                            contFail || wrFail
                        }
                    }
                }
            }
            AnnualPassAggregationMode.ANNUAL_AVG_TOTAL -> {
                avgVal + 1e-6 < totalThreshold
            }
        }
    }

    fun shouldShowAbsentAsFail(
        cls: Int,
        subKey: String,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): Boolean = isSubjectEvaluated(cls, subKey, rules, settings) || rules.excludedSubjectsShowFailIndicator

    fun isSubjectTermDisplayFailed(
        student: Student,
        sub: Sub,
        term: Int,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): Boolean {
        if (!isSubjectEvaluated(student.cls, sub.key, rules, settings) &&
            !rules.excludedSubjectsShowFailIndicator
        ) {
            return false
        }
        return isSubjectTermFailed(student, sub, term, rules)
    }

    fun isSubjectAnnualDisplayFailed(
        student: Student,
        sub: Sub,
        activeTerms: List<Int>,
        rules: ResultEvaluationRules,
        settings: Settings? = null
    ): Boolean {
        if (!isSubjectEvaluated(student.cls, sub.key, rules, settings) &&
            !rules.excludedSubjectsShowFailIndicator
        ) {
            return false
        }
        return isSubjectAnnualFailed(student, sub, activeTerms, rules)
    }

    fun termPassFailBreakdown(
        student: Student,
        rules: ResultEvaluationRules,
        activeTerms: List<Int>,
        settings: Settings? = null
    ): List<TermPassFailSummary> {
        val candidateTerms = (if (activeTerms.isEmpty()) listOf(1, 2, 3) else activeTerms)
            .filter { it in 1..3 }
            .distinct()
            .sorted()
        if (candidateTerms.isEmpty()) return emptyList()
        val subs = evaluatedSubjectsFor(student, rules, settings)
        if (subs.isEmpty()) return emptyList()
        return candidateTerms.mapNotNull { term ->
            val hasTermData = subs.any { student.hasSub(it, term) }
            if (!hasTermData) return@mapNotNull null
            val failed = if (!rules.subjectPassRuleEnabled) {
                0
            } else {
                subs.count { isSubjectTermFailed(student, it, term, rules) }
            }
            val total = subs.size
            val passed = (total - failed).coerceAtLeast(0)
            TermPassFailSummary(
                term = term,
                evaluatedCount = total,
                passedCount = passed,
                failedCount = failed
            )
        }
    }

    fun formatTermPassFailItem(
        summary: TermPassFailSummary,
        format: TermPassFailFormat,
        useBengaliDigits: Boolean = true,
        compact: Boolean = false
    ): String {
        fun d(n: Int): String = if (useBengaliDigits) bn(n.toString()) else n.toString()
        val p = d(summary.passedCount)
        val f = d(summary.failedCount)
        val t = d(summary.evaluatedCount)
        return if (compact) {
            when (format) {
                TermPassFailFormat.PASS_AND_FAIL -> "${p}পা/${f}ফে"
                TermPassFailFormat.PASS_OF_TOTAL -> "$p/$t"
                TermPassFailFormat.COMPACT_DASH -> "$p-$f"
                TermPassFailFormat.FAIL_ONLY -> "${f}ফে"
            }
        } else {
            when (format) {
                TermPassFailFormat.PASS_AND_FAIL -> "$p পাশ / $f ফেল"
                TermPassFailFormat.PASS_OF_TOTAL -> "$p/$t পাশ"
                TermPassFailFormat.COMPACT_DASH -> "$p-$f"
                TermPassFailFormat.FAIL_ONLY -> if (summary.failedCount == 0) "সব পাশ" else "$f ফেল"
            }
        }
    }

    fun formatTermPassFailLine(
        breakdown: List<TermPassFailSummary>,
        format: TermPassFailFormat,
        useBengaliDigits: Boolean = true,
        compact: Boolean = false,
        includeTermPrefix: Boolean = true,
        separator: String = " · "
    ): String {
        if (breakdown.isEmpty()) return ""
        return breakdown.joinToString(separator) { item ->
            val body = formatTermPassFailItem(item, format, useBengaliDigits, compact)
            if (!includeTermPrefix) {
                body
            } else if (compact) {
                val tLbl = if (useBengaliDigits) "${bn(item.term.toString())}:" else "T${item.term}:"
                "$tLbl$body"
            } else {
                val tLbl = when (item.term) {
                    1 -> "১ম"
                    2 -> "২য়"
                    else -> "৩য়"
                }
                "$tLbl: $body"
            }
        }
    }

    fun formatTermTotalCell(
        rawValueText: String,
        failed: Boolean,
        rules: ResultEvaluationRules
    ): String {
        if (!failed || !rules.showFailIndicator) return rawValueText
        val sym = rules.failIndicatorStyle.symbol
        if (sym.isEmpty()) return rawValueText
        return if (rules.failIndicatorStyle == FailIndicatorStyle.LETTER_F ||
            rules.failIndicatorStyle == FailIndicatorStyle.FAIL_BN
        ) {
            "$rawValueText $sym"
        } else {
            "$rawValueText$sym"
        }
    }

    fun attendancePctFor(student: Student, terms: List<Int>): Double? {
        val checkTerms = if (terms.isEmpty()) listOf(1, 2, 3) else terms
        var totalDays = 0.0
        var totalPresent = 0.0
        checkTerms.forEach { t ->
            val days = fromBn(student.x["DAYS_$t"].orEmpty()).toDoubleOrNull()?.takeIf { it > 0.0 }
            val pres = fromBn(student.x["PRES_$t"].orEmpty()).toDoubleOrNull()?.coerceAtLeast(0.0)
            if (days != null && pres != null) {
                totalDays += days
                totalPresent += pres.coerceAtMost(days)
            }
        }
        if (totalDays <= 0.0) return null
        return (totalPresent / totalDays) * 100.0
    }

    fun traitScoreFor(student: Student, terms: List<Int>): Pair<Double, Int> {
        val checkTerms = if (terms.isEmpty()) listOf(1, 2, 3) else terms
        var totalPts = 0.0
        var count = 0
        checkTerms.forEach { t ->
            listOf("ACT_$t", "DISC_$t", "COND_$t").forEach { key ->
                val v = student.x[key]?.trim()
                val pts = when (v) {
                    "ক" -> 3.0
                    "খ" -> 2.0
                    "গ" -> 1.0
                    else -> null
                }
                if (pts != null) {
                    totalPts += pts
                    count++
                }
            }
        }
        val avgScore = if (count > 0) totalPts / count.toDouble() else 0.0
        return avgScore to count
    }

    fun evaluateStudent(
        student: Student,
        rules: ResultEvaluationRules,
        classActiveTerms: List<Int>,
        scopedTerm: Int = 0,
        settings: Settings? = null
    ): StudentEvalSummary {
        val terms = when {
            scopedTerm in 1..3 -> listOf(scopedTerm)
            classActiveTerms.isNotEmpty() -> classActiveTerms
            else -> activeTermsForStudent(student, rules, settings)
        }
        val subs = evaluatedSubjectsFor(student, rules, settings)
        val maxTotal = subs.sumOf { it.max }.toDouble()
        val hasAnyData = terms.isNotEmpty() && terms.any { t -> subs.any { student.hasSub(it, t) } }

        val precision = rules.markDecimalPrecision
        val obtainedAvgTotal = if (!hasAnyData || terms.isEmpty()) {
            0.0
        } else {
            roundMark(subs.sumOf { sub -> subjectAvg(student, sub, terms, precision) }, precision)
        }
        val pct = if (maxTotal > 0.0 && hasAnyData) (obtainedAvgTotal / maxTotal) * 100.0 else 0.0
        val grade = gradeOf(pct)
        val passPct = effectivePassPct(student, rules)

        val failedSubKeys = linkedSetOf<String>()
        val absentSubKeys = linkedSetOf<String>()
        if (hasAnyData) {
            subs.forEach { sub ->
                val enteredTerms = terms.filter { student.hasSub(sub, it) }
                if (enteredTerms.any { student.isSubTermAbsent(sub, it) }) {
                    absentSubKeys.add(sub.key)
                }
                val failed = if (scopedTerm in 1..3) {
                    isSubjectTermFailed(student, sub, scopedTerm, rules)
                } else {
                    isSubjectAnnualFailed(student, sub, terms, rules)
                }
                if (failed) {
                    failedSubKeys.add(sub.key)
                }
            }
        }
        val allSubjectsPassed = hasAnyData && failedSubKeys.isEmpty()

        val attPct = attendancePctFor(student, terms)
        val checkAttendanceNow = rules.attendanceRuleEnabled && rules.promotionCheckAttendance
        val attendancePassed = if (!checkAttendanceNow) {
            true
        } else {
            attPct != null && attPct + 1e-6 >= rules.minAttendancePct
        }

        val avgPassed = pct + 1e-6 >= passPct

        val failureReasons = buildList {
            if (!hasAnyData) {
                add("মূল্যায়ন নম্বর নেই")
            } else {
                if (rules.promotionCheckAvgPass && !avgPassed) {
                    add("গড় নম্বর ${fmt(passPct, precision)}%-এর নিচে (${fmt(pct, precision)}%)")
                }
                if (rules.promotionCheckAllSubjects && !allSubjectsPassed) {
                    add("${bn(failedSubKeys.size.toString())}টি বিষয়ে অকৃতকার্য")
                }
                if (checkAttendanceNow) {
                    if (attPct == null) {
                        add("উপস্থিতির তথ্য নেই (ন্যূনতম ${fmt(rules.minAttendancePct, precision)}%)")
                    } else if (attPct + 1e-6 < rules.minAttendancePct) {
                        add("উপস্থিতি ${fmt(rules.minAttendancePct, precision)}%-এর নিচে (${fmt(attPct, precision)}%)")
                    }
                }
            }
        }

        val isPromoted = hasAnyData &&
            (!rules.promotionCheckAvgPass || avgPassed) &&
            (!rules.promotionCheckAllSubjects || allSubjectsPassed) &&
            attendancePassed

        val meritTier = if (!hasAnyData) {
            99
        } else {
            when {
                rules.meritTierAllSubPassFirst && rules.meritTierAvgPassEnabled -> when {
                    allSubjectsPassed && avgPassed -> 0
                    avgPassed -> 1
                    else -> 2
                }
                rules.meritTierAllSubPassFirst && !rules.meritTierAvgPassEnabled -> when {
                    allSubjectsPassed -> 0
                    else -> 1
                }
                !rules.meritTierAllSubPassFirst && rules.meritTierAvgPassEnabled -> when {
                    avgPassed -> 0
                    else -> 1
                }
                else -> 0
            }
        }

        val (traitScore, traitCount) = traitScoreFor(student, terms)

        return StudentEvalSummary(
            hasAnyData = hasAnyData,
            activeTerms = terms,
            obtainedAvgTotal = obtainedAvgTotal,
            maxTotal = maxTotal,
            pct = pct,
            grade = grade,
            passPctUsed = passPct,
            allSubjectsPassed = allSubjectsPassed,
            failedSubjectKeys = failedSubKeys,
            absentSubjectKeys = absentSubKeys,
            attendancePct = attPct,
            attendancePassed = attendancePassed,
            traitScore = traitScore,
            traitCount = traitCount,
            isPromoted = isPromoted,
            promotionFailureReasons = failureReasons,
            meritTier = meritTier
        )
    }

    fun rankClassStudents(
        classStudents: List<Student>,
        rules: ResultEvaluationRules,
        scopedTerm: Int = 0,
        settings: Settings? = null
    ): List<RankedStudentResult> {
        if (classStudents.isEmpty()) return emptyList()
        val classActiveTerms = if (scopedTerm in 1..3) {
            listOf(scopedTerm)
        } else {
            activeTermsForClass(classStudents, rules, settings)
        }

        val evaluated = classStudents.map { st ->
            st to evaluateStudent(st, rules, classActiveTerms, scopedTerm, settings)
        }

        fun scoreKey(eval: StudentEvalSummary): Long =
            (eval.obtainedAvgTotal * 100.0).roundToLong()

        fun pctKey(eval: StudentEvalSummary): Long =
            (eval.pct * 100.0).roundToLong()

        fun attKey(eval: StudentEvalSummary): Long =
            ((eval.attendancePct ?: -1.0) * 100.0).roundToLong()

        fun traitKey(eval: StudentEvalSummary): Long =
            (eval.traitScore * 100.0).roundToLong()

        val sorted = evaluated.sortedWith { (sA, eA), (sB, eB) ->
            // ০. মেধাক্রমের যোগ্য শিক্ষার্থীরা (উত্তীর্ণ / অনুমোদিত সর্বোচ্চ ফেল সীমার মধ্যে) আগে থাকবে
            val eligA = rules.isEligibleForMeritRank(eA)
            val eligB = rules.isEligibleForMeritRank(eB)
            val eligCmp = eligB.compareTo(eligA)
            if (eligCmp != 0) return@sortedWith eligCmp

            // ১. মেধাক্রম শ্রেণি/স্তর (Tier)
            val tCmp = eA.meritTier.compareTo(eB.meritTier)
            if (tCmp != 0) return@sortedWith tCmp

            // ২. ৪০%-এর নিচে / অকৃতকার্য স্তরে কম বিষয়ে ফেল আগে (১ বিষয়ে ফেল → ২ বিষয়ে ফেল...)
            if (rules.meritFailSubCountPriority && eA.meritTier > 0) {
                val fCmp = eA.failedSubjectKeys.size.compareTo(eB.failedSubjectKeys.size)
                if (fCmp != 0) return@sortedWith fCmp
            }

            // ৩. শতাংশ এবং প্রাপ্ত মোট নম্বর (বেশি নম্বর আগে)
            val pCmp = pctKey(eB).compareTo(pctKey(eA))
            if (pCmp != 0) return@sortedWith pCmp
            val mCmp = scoreKey(eB).compareTo(scoreKey(eA))
            if (mCmp != 0) return@sortedWith mCmp

            // ৪. টাই-ব্রেকারসমূহ
            if (rules.tieBreakAttendance) {
                val aCmp = attKey(eB).compareTo(attKey(eA))
                if (aCmp != 0) return@sortedWith aCmp
            }
            if (rules.tieBreakTraits) {
                val trCmp = traitKey(eB).compareTo(traitKey(eA))
                if (trCmp != 0) return@sortedWith trCmp
            }
            if (rules.tieBreakPrevRoll) {
                val rCmp = sA.roll.compareTo(sB.roll)
                if (rCmp != 0) return@sortedWith rCmp
            }
            // স্থিতিশীল ফলব্যাক অর্ডার
            val rollFallback = sA.roll.compareTo(sB.roll)
            if (rollFallback != 0) rollFallback else sA.id.compareTo(sB.id)
        }

        fun isTied(a: Pair<Student, StudentEvalSummary>, b: Pair<Student, StudentEvalSummary>): Boolean {
            val (sA, eA) = a
            val (sB, eB) = b
            if (rules.isEligibleForMeritRank(eA) != rules.isEligibleForMeritRank(eB)) return false
            if (eA.meritTier != eB.meritTier) return false
            if (rules.meritFailSubCountPriority && eA.meritTier > 0 &&
                eA.failedSubjectKeys.size != eB.failedSubjectKeys.size
            ) return false
            if (pctKey(eA) != pctKey(eB) || scoreKey(eA) != scoreKey(eB)) return false
            if (rules.tieBreakAttendance && attKey(eA) != attKey(eB)) return false
            if (rules.tieBreakTraits && traitKey(eA) != traitKey(eB)) return false
            if (rules.tieBreakPrevRoll && sA.roll != sB.roll) return false
            return true
        }

        val withData = sorted.filter { it.second.hasAnyData }
        val withoutData = sorted.filter { !it.second.hasAnyData }

        val rankedWithData = mutableListOf<RankedStudentResult>()
        val eligibleIndices = withData.indices.filter { idx ->
            rules.isEligibleForMeritRank(withData[idx].second)
        }
        val rawRanks = IntArray(withData.size)
        for (pos in eligibleIndices.indices) {
            val idx = eligibleIndices[pos]
            rawRanks[idx] = if (!rules.jointMeritEnabled || pos == 0) {
                pos + 1
            } else {
                val prevIdx = eligibleIndices[pos - 1]
                if (isTied(withData[prevIdx], withData[idx])) rawRanks[prevIdx] else pos + 1
            }
        }
        val rankCounts = rawRanks.filter { it > 0 }.groupingBy { it }.eachCount()
        for (i in withData.indices) {
            val r = rawRanks[i]
            rankedWithData.add(
                RankedStudentResult(
                    student = withData[i].first,
                    eval = withData[i].second,
                    rank = r,
                    isJointRank = r > 0 && rules.jointMeritEnabled && (rankCounts[r] ?: 0) > 1
                )
            )
        }

        val unrankedTail = withoutData.map { (st, ev) ->
            RankedStudentResult(
                student = st,
                eval = ev,
                rank = 0,
                isJointRank = false
            )
        }
        return rankedWithData + unrankedTail
    }

    fun rankMapForClass(
        classStudents: List<Student>,
        rules: ResultEvaluationRules,
        scopedTerm: Int = 0,
        settings: Settings? = null
    ): Map<String, RankedStudentResult> =
        rankClassStudents(classStudents, rules, scopedTerm, settings).associateBy { it.student.id }

    fun doubleEquals(a: Double, b: Double): Boolean = abs(a - b) < 1e-6
}

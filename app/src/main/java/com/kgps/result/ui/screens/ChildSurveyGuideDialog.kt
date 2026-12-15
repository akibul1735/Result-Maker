@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.ChildSurveyGuidePdfGen
import com.kgps.result.ChildSurveyGuidePdfPayload
import com.kgps.result.bn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

@Composable
fun ChildSurveyGuideDialog(
    payload: ChildSurveyGuidePdfPayload,
    initialTab: Int = 0,
    canExportPdf: Boolean = true,
    onDismiss: () -> Unit,
    onPreviewPdf: () -> Unit,
    onDownloadPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onSharePdf: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .widthIn(max = 880.dp)
                .heightIn(max = 840.dp),
            shape = RoundedCornerShape(18.dp),
            color = SurveyThemeTokens.cardTonalSurface(),
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Surface(
                    color = SurveyThemeTokens.headerSurface(),
                    border = BorderStroke(0.5.dp, SurveyThemeTokens.cardBorder())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    "জরিপ পরবর্তী ধাপ ও স্কুল মিল গাইড",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = SlateText
                                )
                                Text(
                                    "চিত্রসহ নির্দেশিকা ও উদাহরণ • ${bn(payload.surveyYear.toString())} সাল",
                                    fontSize = 11.sp,
                                    color = TealPrimary
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                        }
                    }
                }

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("মাঠ জরিপের পর ৪ ধাপ", fontSize = 12.sp) },
                        modifier = Modifier.testTag("survey_guide_tab_workflow")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("স্কুল মিল ও বিশেষ অপশন", fontSize = 12.sp) },
                        modifier = Modifier.testTag("survey_guide_tab_match")
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectedTab == 0) {
                        GuideWorkflowTabContent()
                    } else {
                        GuideSchoolMatchTabContent()
                    }
                }

                HorizontalDivider(color = SurveyThemeTokens.cardBorder())
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onPreviewPdf,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("survey_guide_preview_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("PDF প্রিভিউ", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onPrintPdf,
                        enabled = canExportPdf,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("survey_guide_print_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("প্রিন্ট", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onSharePdf,
                        enabled = canExportPdf,
                        border = BorderStroke(1.dp, if (canExportPdf) IndigoOffice.copy(alpha = 0.5f) else SlateOutline),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("survey_guide_share_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("শেয়ার", fontSize = 12.sp, color = IndigoOffice)
                    }
                    Button(
                        onClick = onDownloadPdf,
                        enabled = canExportPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = Color.White),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("survey_guide_download_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("PDF ডাউনলোড", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideWorkflowTabContent() {
    // Visual 4-step connected flowchart
    Card(
        colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
        border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "এক নজরে জরিপের প্রবাহচিত্র",
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = SlateText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FlowNodeChip("১", "এন্ট্রি/\nইমপোর্ট", TealPrimary, TealSoft, Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(14.dp))
                FlowNodeChip("২", "স্কুল মিল\n(মিলাও)", IndigoOffice, IndigoSoft, Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(14.dp))
                FlowNodeChip("৩", "অডিট ও\nনিশ্চিত", AmberNotice, AmberBg, Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(14.dp))
                FlowNodeChip("৪", "ছক ও\nPDF", EmeraldGrade, EmeraldSoft, Modifier.weight(1f))
            }
        }
    }

    GuideStepDetailCard(
        stepNo = "ধাপ ১",
        title = "মাঠের তথ্য জরিপে তোলা (শিশু ও খানা)",
        accent = TealPrimary,
        softBg = TealSoft,
        whatToDo = "'শিশু' ট্যাবের '+' বাটন অথবা মেনু থেকে 'জন্ম সনদ স্ক্যান' / 'Excel-CSV আমদানি' দিয়ে সব শিশুর নাম, পিতা-মাতা, জন্মতারিখ/বয়স, লিঙ্গ, গ্রাম, বিশেষ চাহিদা (CWSN) ও পড়াশোনার অবস্থা দিন।",
        example = "উদাহরণ: 'রোহান' ও 'মীম'—দুইজনের পিতা মোঃ লিয়াকত শেখ, মাতা হীরা খাতুন ও গ্রাম হেলেঞ্চাহাটি হলে অ্যাপ নিজেই ১টি খানা তৈরি করে সদস্য সংখ্যা ৪ জন দেখিয়ে দেবে।"
    )
    GuideStepDetailCard(
        stepNo = "ধাপ ২",
        title = "স্কুল মিল / মিলাও দিয়ে নিজ বিদ্যালয় সমন্বয় করা",
        accent = IndigoOffice,
        softBg = IndigoSoft,
        whatToDo = "উপরের 'মিলাও' বাটনে চাপ দিয়ে নিজ বিদ্যালয়ের মূল শিক্ষার্থী তালিকার সাথে জরিপ মিলিয়ে নিন—যেসব শিশু জরিপে আছে তাদের 'বয়স ও শ্রেণি আপডেট' করুন, আর জরিপে বাদ পড়াদের 'জরিপে নেই' থেকে যোগ করুন।",
        example = "উদাহরণ: তানভীর জরিপে ৩য় শ্রেণিতে ছিল কিন্তু মূল স্কুলে ৪র্থ শ্রেণিতে পড়েছে—'মিলাও' করলে মূল স্কুলের ডেটা ঠিক রেখে শুধু জরিপে ৪র্থ শ্রেণি ও নতুন বয়স বসে যাবে।"
    )
    GuideStepDetailCard(
        stepNo = "ধাপ ৩",
        title = "অসম্পূর্ণ তথ্য, অডিট, হোল্ড ও নিশ্চিত",
        accent = AmberNotice,
        softBg = AmberBg,
        whatToDo = "উপরের 'তথ্য অসম্পূর্ণ' কার্ডে ক্লিক করে যাদের বয়স বা শ্রেণি ফাঁকা আছে সেগুলো পূরণ করুন। 'বিশ্লেষণ' ট্যাবে অডিট দেখুন। যাদের হদিস নেই তাদের 'ভাসমান (হোল্ড)' এ রাখুন এবং যাচাই শেষে টিক চিহ্নে 'নিশ্চিত' করুন।",
        example = "উদাহরণ: ২ জন শিশুর জন্মতারিখ না থাকায় অসম্পূর্ণ দেখাচ্ছিল; জন্মতারিখ বসাতেই অসম্পূর্ণ ০ হবে এবং তারা বয়সভিত্তিক ছকে সঠিক ঘরে চলে যাবে।"
    )
    GuideStepDetailCard(
        stepNo = "ধাপ ৪",
        title = "সরকারি ছক যাচাই, কোহর্ট ও PDF ডাউনলোড",
        accent = EmeraldGrade,
        softBg = EmeraldSoft,
        whatToDo = "'ছক' ট্যাবে ছক-১ (সাধারণ), ছক-২ (CWSN), গতিবিধি ছক এবং নিচে ঝরে পড়ার কোহর্ট তথ্য সংরক্ষণ করুন। এরপর 'PDF' ট্যাব থেকে বয়সভিত্তিক, খানা ছক, ১৩ কলাম ফর্ম ও সরকারি ছক বের করুন।",
        example = "উদাহরণ: 'PDF' ট্যাব থেকে জেলা/উপজেলা ও ক্লাস্টারের নামসহ সরকারি ছক ও খানা-ভিত্তিক রিপোর্ট সরাসরি প্রিন্ট বা শেয়ার করতে পারবেন।"
    )

    // Mandatory Checklist
    Card(
        colors = CardDefaults.cardColors(containerColor = RoseBg.copy(alpha = 0.65f)),
        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(18.dp))
                Text(
                    "যে কাজগুলো করতেই হবে (বাধ্যতামূলক চেকলিস্ট)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = RoseDanger
                )
            }
            Text("১. সবার বয়স/জন্মতারিখ, লিঙ্গ ও অবস্থা পূরণ করে 'তথ্য অসম্পূর্ণ' ০ করুন।", fontSize = 12.sp, color = SlateText)
            Text("২. 'মিলাও' থেকে নিজ বিদ্যালয়ের শিশুদের আপডেট ও বাদ পড়া ছাত্রদের যোগ করুন।", fontSize = 12.sp, color = SlateText)
            Text("৩. 'ছক' ট্যাবে কোহর্ট (৫ বছর আগে ভর্তি ও ঝরে পড়া) সংরক্ষণ করে তবেই চূড়ান্ত PDF বের করুন।", fontSize = 12.sp, color = SlateText)
        }
    }
}

@Composable
private fun GuideSchoolMatchTabContent() {
    // 1. Visual Mock of Match Tab 1
    Card(
        colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.School, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(20.dp))
                Text(
                    "ট্যাব-১: 'মিল পাওয়া গেছে' — কী চাপলে কী হবে?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = IndigoOffice
                )
            }
            Text(
                "বিদ্যালয়ের মূল তালিকা অপরিবর্তিত থাকে — শুধু জরিপের তথ্য আপডেট হয়। যেমন:",
                fontSize = 11.5.sp,
                color = SlateMuted
            )

            // Sample Replica Card
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = IndigoSoft.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("উদাহরণ: তানভীর শেখ", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = SlateText)
                        Surface(shape = RoundedCornerShape(5.dp), color = TealSoft) {
                            Text(
                                "নাম ও পিতা মিলেছে",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        "জরিপ: ৩য় (রোল ৩৩), বয়স ৭+  →  স্কুল: ৪র্থ (রোল ৭), বয়স ৮+",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IndigoOffice
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurveyThemeTokens.cardTonalSurface(),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("শুধু বয়স আপডেট", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = SlateText)
                        Text(
                            "• বয়স ৮+ ও জন্মনিবন্ধন/লিঙ্গ/CWSN নেবে ও 'নিশ্চিত' করবে।\n• শ্রেণি (৩য়) ও রোল (৩৩) বদলাবে না।",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldSoft.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("বয়স ও শ্রেণি আপডেট (প্রস্তাবিত)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = EmeraldGrade)
                        Text(
                            "• উপরের সব তথ্যের সাথে অবস্থা 'নিজ বিদ্যালয়', শ্রেণি ৪র্থ ও রোল ৭ হয়ে যাবে।\n• 'সবার বয়স ও শ্রেণি নিন' এক ক্লিকে সব ঠিক করে।",
                            fontSize = 11.sp,
                            color = SlateText
                        )
                    }
                }
            }
        }
    }

    // 2. Visual Mock of Match Tab 2
    Card(
        colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "ট্যাব-২: 'জরিপে নেই' — বাদ পড়া শিক্ষার্থী যোগ",
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = TealPrimary
            )
            Text(
                "উদাহরণ: 'নাবিলা আক্তার — ২য় (রোল ৫)' স্কুলে ভর্তি আছে, কিন্তু জরিপে ছিল না:",
                fontSize = 11.5.sp,
                color = SlateMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TealSoft.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("জরিপ এলাকায় যোগ", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TealPrimary)
                        Text(
                            "নিজ ক্যাচমেন্ট এলাকার শিশু হিসেবে খানা ও ছক-১/২-এ গণনা হবে।",
                            fontSize = 11.sp,
                            color = SlateText
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AmberBg.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, AmberBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("জরিপের বাহির থেকে আগত", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AmberNotice)
                        Text(
                            "অন্য গ্রাম/এলাকার শিশু; গতিবিধি ছকের 'বাহির থেকে' কলামে আলাদা থাকবে।",
                            fontSize = 11.sp,
                            color = SlateText
                        )
                    }
                }
            }
        }
    }

    // 3. Hold & Former Summary
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = AmberBg.copy(alpha = 0.7f)),
            border = BorderStroke(1.dp, AmberBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Archive, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(16.dp))
                    Text("ভাসমান (হোল্ড)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = AmberNotice)
                }
                Text(
                    "হদিস না পাওয়া শিশুদের শ্রেণি থেকে সরিয়ে ডেটা সংরক্ষণ করে; মেনু বা বিশ্লেষণ ট্যাবে পাবেন।",
                    fontSize = 11.sp,
                    color = SlateText
                )
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = IndigoSoft.copy(alpha = 0.7f)),
            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.HistoryEdu, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp))
                    Text("প্রাক্তন তথ্য", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = IndigoOffice)
                }
                Text(
                    "চলে যাওয়া শিক্ষার্থীর ডেটা সেশন ও শ্রেণিসহ ইমপোর্ট ও ভাই-বোন প্রি-ফিলের কাজে লাগে।",
                    fontSize = 11.sp,
                    color = SlateText
                )
            }
        }
    }
}

@Composable
private fun FlowNodeChip(
    stepNum: String,
    label: String,
    accent: Color,
    softBg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = softBg.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(stepNum, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                textAlign = TextAlign.Center,
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
private fun GuideStepDetailCard(
    stepNo: String,
    title: String,
    accent: Color,
    softBg: Color,
    whatToDo: String,
    example: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = softBg,
                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        stepNo,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = SlateText,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(whatToDo, fontSize = 12.sp, color = SlateText)
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = softBg.copy(alpha = 0.55f),
                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.25f))
            ) {
                Text(
                    example,
                    fontSize = 11.5.sp,
                    color = SlateText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun ChildSurveyGuidePdfPreviewDialog(
    payload: ChildSurveyGuidePdfPayload,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onEmailPdf: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val totalPages = remember(payload) { ChildSurveyGuidePdfGen.pageCount(payload) }
    val isDark = AppThemeState.isDark

    SurveyFullscreenPdfPreviewShell(
        titlePrefix = "জরিপ ব্যবহার নির্দেশিকা (${bn(payload.surveyYear.toString())})",
        totalPages = totalPages,
        pageWidthPt = ChildSurveyGuidePdfGen.PAGE_W.toFloat(),
        pageHeightPt = ChildSurveyGuidePdfGen.PAGE_H.toFloat(),
        renderKey = Triple(payload, isDark, totalPages),
        renderBasePage = { pageIdx, scale ->
            ChildSurveyGuidePdfGen.renderPageBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = pageIdx,
                scale = scale,
                darkPreview = isDark
            )
        },
        renderRegionPage = { pageIdx, u0, v0, u1, v1, scale ->
            ChildSurveyGuidePdfGen.renderPageRegionBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = pageIdx,
                srcLeftNorm = u0,
                srcTopNorm = v0,
                srcRightNorm = u1,
                srcBottomNorm = v1,
                scale = scale,
                darkPreview = isDark
            )
        },
        exportTag = "survey_guide_preview_export_btn",
        printTag = "survey_guide_preview_print_btn",
        emailTag = "survey_guide_preview_email_btn",
        onDismiss = onDismiss,
        onExportPdf = onExportPdf,
        onPrintPdf = onPrintPdf,
        onEmailPdf = onEmailPdf
    )
}

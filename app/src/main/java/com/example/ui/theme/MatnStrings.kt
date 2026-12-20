package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.MidadTab
import com.example.data.model.UiLanguage

data class MatnStrings(
    val language: UiLanguage,
    val appName: String,
    val appTagline: String,
    val developerCredit: String,
    val openMenuDesc: String,
    val openQuickDraftDesc: String,
    val closeDrawerDesc: String,
    val profileSettings: String,
    val notificationsTitle: String,
    val ecosystemHubTitle: String,
    val mainSectionsHeader: String,
    val extraEcosystemHeader: String,
    val quickDraftTitle: String,
    val quickDraftSubtitle: String,
    val readerNotebookMode: String,
    val writerIdeaBankMode: String,
    val aiRecapTitle: String,
    val aiAssistantTitle: String,
    val noNumericXpPolicyNote: String
)

val MatnArabicStrings = MatnStrings(
    language = UiLanguage.AR,
    appName = "متن",
    appTagline = "اقرأ. اكتب. شارك.",
    developerCredit = "برمجة وتطوير: كرم محمد الشيخ",
    openMenuDesc = "فتح القائمة الرئيسية",
    openQuickDraftDesc = "فتح المسودات السريعة",
    closeDrawerDesc = "إغلاق",
    profileSettings = "الملف الشخصي والإعدادات",
    notificationsTitle = "مركز الإشعارات",
    ecosystemHubTitle = "مساحات متن",
    mainSectionsHeader = "الأقسام",
    extraEcosystemHeader = "مساحات أخرى",
    quickDraftTitle = "المسودات السريعة",
    quickDraftSubtitle = "احفظ فكرة عابرة قبل أن تفلت.",
    readerNotebookMode = "دفتر القارئ",
    writerIdeaBankMode = "أفكار الكاتب",
    aiRecapTitle = "ملخص العودة إلى القراءة",
    aiAssistantTitle = "المساعد الأدبي (تدقيق لغوي لطيف)",
    noNumericXpPolicyNote = "يُحتسب التقدّم من النشاط الأدبي الفعلي: الإنجاز الجزئي يمنح حصة تحفيزية أقل من النسبة الكاملة، وإتمام المتبقي يمنح بقية الرصيد المخصّص للنشاط."
)

val MatnEnglishStrings = MatnStrings(
    language = UiLanguage.EN,
    appName = "Matn · متن",
    appTagline = "Read. Write. Share.",
    developerCredit = "برمجة وتطوير: كرم محمد الشيخ",
    openMenuDesc = "Open Main Menu",
    openQuickDraftDesc = "Open QuickDraft",
    closeDrawerDesc = "Close",
    profileSettings = "Profile & Private Settings",
    notificationsTitle = "Notification Center",
    ecosystemHubTitle = "Matn spaces",
    mainSectionsHeader = "Sections",
    extraEcosystemHeader = "More",
    quickDraftTitle = "QuickDraft",
    quickDraftSubtitle = "Save a passing thought before it slips away.",
    readerNotebookMode = "Reader Notebook",
    writerIdeaBankMode = "Writer Ideas",
    aiRecapTitle = "Recap on Return",
    aiAssistantTitle = "Literary Assistant (Gentle Proofread)",
    noNumericXpPolicyNote = "XP tracks genuine literary activity: partial completion awards an incentive share slightly below full proportional value, and completing the rest awards the remaining allocation."
)

fun MidadTab.localizedLabel(language: UiLanguage): String = when (language) {
    UiLanguage.AR -> labelAr
    UiLanguage.EN -> labelEn
}

val LocalMatnStrings = staticCompositionLocalOf { MatnArabicStrings }

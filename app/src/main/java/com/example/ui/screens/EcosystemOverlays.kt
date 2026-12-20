package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.NotificationSettings
import com.example.data.local.ThemeModePreference
import com.example.data.model.ActiveLiteraryContests
import com.example.data.model.NotificationItem
import com.example.data.model.ReaderNote
import com.example.data.model.UiLanguage
import com.example.data.model.UserProfile
import com.example.security.ContentCrypto
import com.example.ui.components.MatnArabesqueRule
import com.example.ui.components.MatnAtelierLattice
import com.example.ui.components.MatnEditorialEmptyState
import com.example.ui.components.MatnEditorialTabStrip
import com.example.ui.components.MatnIcons
import com.example.ui.theme.LocalMatnStrings
import java.util.Calendar

@Composable
fun ProfileSettingsOverlay(
    currentUserId: String,
    isGuestMode: Boolean,
    profile: UserProfile?,
    themeMode: ThemeModePreference,
    uiLanguage: UiLanguage,
    customBgUri: String?,
    exportedJsonPreview: String?,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeModePreference) -> Unit,
    onSetUiLanguage: (UiLanguage) -> Unit,
    onSetCustomBgUri: (String?) -> Unit,
    onSaveProfile: (
        penName: String,
        bio: String,
        specialties: String,
        role: String,
        publicVisible: Boolean,
        minorSafetyMode: Boolean,
        darkMode: Boolean,
        birthYear: Long
    ) -> Unit,
    onExportData: () -> Unit,
    onClearExportPreview: () -> Unit,
    onDeleteCloudData: () -> Unit,
    onSignOut: () -> Unit,
    onReverifyAge: () -> Unit = {},
    onOpenAchievements: () -> Unit = {}
) {
    val strings = LocalMatnStrings.current
    BackHandler(onBack = onBack)

    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var penName by remember(profile?.penName) { mutableStateOf(profile?.penName.orEmpty()) }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
    var specialties by remember(profile?.specialties) { mutableStateOf(profile?.specialties.orEmpty()) }
    var role by remember(profile?.role) { mutableStateOf(profile?.role ?: "both") }
    var birthYearInput by remember(profile?.birthYear) {
        mutableStateOf(if ((profile?.birthYear ?: 0L) > 1900L) profile?.birthYear.toString() else "")
    }
    var publicVisible by remember(profile?.publicVisible) { mutableStateOf(profile?.publicVisible ?: true) }
    var minorSafety by remember(profile?.minorSafetyMode) { mutableStateOf(profile?.minorSafetyMode ?: false) }
    var confirmDeleteDialog by remember { mutableStateOf(false) }

    val ageSource = com.example.ui.auth.AgeVerificationSource.fromKey(profile?.ageVerificationSource)
    val isAutoVerified = ageSource == com.example.ui.auth.AgeVerificationSource.PLAY_AGE_SIGNALS ||
        ageSource == com.example.ui.auth.AgeVerificationSource.GOOGLE_ACCOUNT
    val savedBirthYear = (profile?.birthYear ?: 0L).toInt()
    val isSavedMinor = savedBirthYear in 1920..currentYear && (currentYear - savedBirthYear) < 18
    val birthYearLocked = isAutoVerified || isSavedMinor

    val parsedYear = birthYearInput.toIntOrNull()
    val isUnder18 = isSavedMinor || (parsedYear != null && parsedYear in 1920..currentYear && (currentYear - parsedYear) < 18)

    val bgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSetCustomBgUri(uri.toString())
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_overlay_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(strings.profileSettings, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
                MatnArabesqueRule()
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("المظهر واللغة وخلفية التطبيق", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ThemeModePreference.entries) { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(if (uiLanguage == UiLanguage.EN) mode.labelEn else mode.labelAr) },
                            modifier = Modifier.testTag("settings_theme_${mode.key}")
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(UiLanguage.entries) { lang ->
                        FilterChip(
                            selected = uiLanguage == lang,
                            onClick = { onSetUiLanguage(lang) },
                            label = { Text(if (uiLanguage == UiLanguage.EN) lang.labelEn else lang.labelAr) },
                            modifier = Modifier.testTag("settings_lang_${lang.code}")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("خلفية من الجهاز")
                    }
                    if (!customBgUri.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onSetCustomBgUri(null) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("إزالة")
                        }
                    }
                }
                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("الهوية الأدبية وحماية العمر", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isAutoVerified) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surface,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "حالة العمر: ${ageSource.labelAr}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onReverifyAge) {
                        Text(if (isAutoVerified) "تحديث" else "توثيق تلقائي")
                    }
                }

                OutlinedTextField(value = penName, onValueChange = { penName = it }, label = { Text("الاسم أو القلم الأدبي") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("نبذة تعريفية") }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                OutlinedTextField(value = specialties, onValueChange = { specialties = it }, label = { Text("الاهتمامات والتخصصات") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                OutlinedTextField(
                    value = birthYearInput,
                    onValueChange = { if (!birthYearLocked && it.length <= 4) birthYearInput = it.filter { c -> c.isDigit() } },
                    enabled = !birthYearLocked,
                    readOnly = birthYearLocked,
                    label = { Text("سنة الميلاد (لتفعيل بوابة العمر)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                if (birthYearLocked) {
                    Text(
                        text = if (isAutoVerified) {
                            "سنة الميلاد موثّقة تلقائياً ولا يمكن تعديلها يدوياً لمنع التحايل."
                        } else {
                            "تعديل العمر مقفل لحماية القُصّر — يمكن التوثيق التلقائي عبر Google أو Google Play فقط."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        listOf(
                            "reader" to "قارئ",
                            "writer" to "كاتب",
                            "critic" to "ناقد",
                            "both" to "متعدد الأدوار"
                        )
                    ) { (key, lbl) ->
                        FilterChip(selected = role == key, onClick = { role = key }, label = { Text(lbl) })
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إظهار الحساب في قائمة الصدارة", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = publicVisible, onCheckedChange = { publicVisible = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("حماية القُصّر (حجب المحتوى +18)", style = MaterialTheme.typography.bodySmall)
                        if (isUnder18) {
                            Text("مفعّل تلقائياً وفق العمر المسجل ولا يمكن تعطيله", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    Switch(
                        checked = isUnder18 || minorSafety,
                        enabled = !isUnder18,
                        onCheckedChange = { if (!isUnder18) minorSafety = it }
                    )
                }

                Button(
                    onClick = {
                        onSaveProfile(
                            penName,
                            bio,
                            specialties,
                            role,
                            publicVisible,
                            isUnder18 || minorSafety,
                            themeMode == ThemeModePreference.DARK,
                            (parsedYear ?: 0).toLong()
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_save_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("حفظ إعدادات الحساب")
                }
                OutlinedButton(
                    onClick = onOpenAchievements,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إنجازاتي ونقاط الخبرة")
                }
                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("الأمان والبيانات (لا نبيع بياناتك)", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                if (isGuestMode) {
                    Text(
                        text = "وضع الضيف نشط: تُحفظ أعمالك وملاحظاتك وإعداداتك محلياً على جهازك فقط. يمكنك الخروج لتسجيل الدخول بحساب للمشاركة السحابية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    Text(
                        text = "بصمة التوثيق: ${ContentCrypto.sha256Signature(currentUserId)} • الإحصائيات: ${profile?.points ?: 0} XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onExportData,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تصدير نسخة بياناتي (JSON)")
                }
                if (!isGuestMode) {
                    OutlinedButton(
                        onClick = { confirmDeleteDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حذف بيانات حسابي السحابية")
                    }
                }
                Button(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_sign_out_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isGuestMode) "الخروج من وضع الضيف / تسجيل الدخول" else "تسجيل الخروج")
                }
                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(strings.developerCredit, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("حقوق الملكية الفكرية للأعمال المنشورة والخاصة تبقى كاملة لأصحابها ومؤلفيها.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (exportedJsonPreview != null) {
        AlertDialog(
            onDismissRequest = onClearExportPreview,
            title = { Text("تصدير بيانات الحساب (JSON)") },
            text = { Text(exportedJsonPreview, style = MaterialTheme.typography.bodySmall) },
            confirmButton = { TextButton(onClick = onClearExportPreview) { Text("إغلاق") } }
        )
    }

    if (confirmDeleteDialog) {
        AlertDialog(
            onDismissRequest = { confirmDeleteDialog = false },
            title = { Text("تأكيد حذف البيانات السحابية") },
            text = { Text("سيتم حذف ملفك الشخصي وملاحظاتك وأفكارك المرتبطة بالحساب السحابي نهائياً.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteDialog = false
                        onDeleteCloudData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("نعم، احذف") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun NotificationsOverlay(
    notifications: List<NotificationItem>,
    settings: NotificationSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((NotificationSettings) -> NotificationSettings) -> Unit
) {
    val strings = LocalMatnStrings.current
    BackHandler(onBack = onBack)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(strings.notificationsTitle, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
                MatnArabesqueRule()
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("إعدادات الإشعارات الذكية", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("ساعات الهدوء الليلية", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = settings.quietHoursEnabled, onCheckedChange = { v -> onUpdateSettings { it.copy(quietHoursEnabled = v) } })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("تجميع الإشعارات المتشابهة", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = settings.batchSimilar, onCheckedChange = { v -> onUpdateSettings { it.copy(batchSimilar = v) } })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("تذكيرات البث المباشر", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = settings.liveReminders, onCheckedChange = { v -> onUpdateSettings { it.copy(liveReminders = v) } })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("تنبيهات الفصول والأعمال الجديدة", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = settings.chaptersAndWorks, onCheckedChange = { v -> onUpdateSettings { it.copy(chaptersAndWorks = v) } })
                }
                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }
        }

        if (notifications.isEmpty()) {
            item {
                MatnEditorialEmptyState(
                    icon = Icons.Rounded.Notifications,
                    title = "صندوق التنبيهات هادئ",
                    subtitle = "لا توجد إشعارات جديدة حالياً — ستظهر هنا تذكيرات البث المباشر وردود القرّاء."
                )
            }
        } else {
            items(notifications, key = { it.id }) { item ->
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(item.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }
            }
        }
    }
}

@Composable
fun EcosystemHubOverlay(
    readerNotes: List<ReaderNote>,
    onBack: () -> Unit
) {
    val strings = LocalMatnStrings.current
    BackHandler(onBack = onBack)

    var hubTab by remember { mutableStateOf("المسابقات") }
    val tabs = remember { listOf("المسابقات", "التقويم الأدبي", "استوديو الاقتباسات", "المجلة الأدبية", "حقوق الملكية") }
    val quotes = remember(readerNotes) { readerNotes.filter { it.tag == "اقتباس" } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(strings.ecosystemHubTitle, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
                MatnArabesqueRule()
            }
        }

        item {
            MatnEditorialTabStrip(
                items = tabs,
                selectedItem = hubTab,
                labelProvider = { it },
                onSelect = { hubTab = it },
                horizontalPadding = 16.dp
            )
        }

        when (hubTab) {
            "المسابقات" -> {
                if (ActiveLiteraryContests.isEmpty()) {
                    item {
                        MatnEditorialEmptyState(
                            icon = MatnIcons.MinaretCrown,
                            title = "لا توجد مسابقات نشطة حالياً",
                            subtitle = "ستُعلن هنا المسابقات والتحديات الأدبية المعتمدة عند انطلاقها."
                        )
                    }
                } else {
                    items(ActiveLiteraryContests, key = { it.id }) { c ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(MatnIcons.MinaretCrown, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(c.title, style = MaterialTheme.typography.titleLarge)
                            }
                            Text("${c.category} • ${c.deadlineLabel} • ${c.juryLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            Text(c.rulesSummary, style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }
            }

            "التقويم الأدبي" -> {
                item {
                    MatnEditorialEmptyState(
                        icon = Icons.Rounded.CalendarToday,
                        title = "التقويم الأدبي فارغ حالياً",
                        subtitle = "لا توجد فعاليات مجدولة في التقويم الأدبي في الوقت الراهن."
                    )
                }
            }

            "استوديو الاقتباسات" -> {
                if (quotes.isEmpty()) {
                    item {
                        MatnEditorialEmptyState(
                            icon = Icons.Rounded.FormatQuote,
                            title = "استوديو الاقتباسات بانتظار سطورك",
                            subtitle = "احفظ اقتباسات من قسم اقرأ أو المسودة السريعة لتظهر هنا جاهزة للمشاركة."
                        )
                    }
                } else {
                    items(quotes, key = { it.id }) { q ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                                .border(0.85.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        ) {
                            MatnAtelierLattice(modifier = Modifier.matchParentSize())
                            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.FormatQuote, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Text(q.content, style = MaterialTheme.typography.headlineSmall)
                                MatnArabesqueRule()
                                Text("${q.novelTitle} • الفصل ${q.chapterNumber}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }

            "المجلة الأدبية" -> {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Newspaper, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("مجلة متن الثقافية", style = MaterialTheme.typography.titleLarge)
                        }
                        MatnArabesqueRule()
                        Text("مقالات نقدية، حوارات مع روائيين وشعراء صاعدين، واستعراض لأبرز الكتب الفكرية المتاحة مجاناً.")
                    }
                }
            }

            else -> {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Copyright, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("مركز حقوق الملكية الفكرية", style = MaterialTheme.typography.titleLarge)
                        }
                        MatnArabesqueRule()
                        Text("١. جميع الأعمال المنشورة والمحفوظة في متن ملكٌ كامل لمؤلفيها؛ لا تدّعي المنصة ولا المطوّر ملكية أي نص أدبي.")
                        Text("٢. يختار الكاتب سياسة التنزيل وتفعيل حماية الشاشة (FLAG_SECURE) بكل حرية.")
                        Text("٣. ${strings.developerCredit}")
                    }
                }
            }
        }
    }
}

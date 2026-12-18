package com.example.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.components.MatnArabesqueRule
import com.example.ui.components.MatnSignatureFooter
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingAuthScreen(
    initialPenName: String,
    initialBirthYear: Int,
    onSavePenName: suspend (String) -> Unit,
    onSaveBirthYear: suspend (Int) -> Unit,
    onAuthSuccess: () -> Unit,
    onEnterAsGuest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var penName by remember(initialPenName) { mutableStateOf(initialPenName) }
    var deferProfileLater by remember { mutableStateOf(false) }
    var showAgeModal by remember { mutableStateOf(false) }
    var birthYearInput by remember(initialBirthYear) {
        mutableStateOf(if (initialBirthYear in 1920..currentYear) initialBirthYear.toString() else "")
    }
    var ageInputError by remember { mutableStateOf<String?>(null) }
    var confirmedBirthYear by remember(initialBirthYear) { mutableStateOf(initialBirthYear) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { MatnSignatureFooter() }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Discrete top colophon strip — cleanly wraps on 360dp narrow screens
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "اتصال آمن",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "حفظ أوفلاين + مزامنة سحابية",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                width = 0.75.dp,
                                color = if (confirmedBirthYear in 1920..currentYear) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { showAgeModal = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("onboarding_age_chip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (confirmedBirthYear in 1920..currentYear) "الميلاد: $confirmedBirthYear" else "فحص العمر التلقائي",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Authentic Book Title-Page Header (zero bloated hero card)
                Image(
                    painter = painterResource(id = R.drawable.img_app_icon_matn),
                    contentDescription = "شعار متن",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.8f), CircleShape)
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "متن",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "دار الأدب والرواية والمجالس الحية",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(14.dp))
                MatnArabesqueRule(modifier = Modifier.width(190.dp))
                Spacer(Modifier.height(14.dp))

                Text(
                    text = "اقرأ، اكتب، سجّل بصوتك، وناقش في فضاءٍ مجانيّ الجوهر يحفظ حقوق كل مؤلف.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(Modifier.height(22.dp))

                // Manuscript Pen-Name Entry
                OutlinedTextField(
                    value = penName,
                    onValueChange = {
                        if (it.length <= 40) {
                            penName = it
                            errorMessage = null
                        }
                    },
                    label = { Text("الاسم أو المعرّف الأدبي") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Person, contentDescription = null)
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pen_name_input"),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { deferProfileLater = !deferProfileLater },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "إكمال تفاصيل الملف الشخصي لاحقاً",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Checkbox(
                        checked = deferProfileLater,
                        onCheckedChange = { deferProfileLater = it }
                    )
                }

                if (errorMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.09f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.border(
                            width = 0.75.dp,
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(8.dp)
                        )
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Primary Auth Action
                Button(
                    onClick = {
                        val trimmed = penName.trim()
                        if (!deferProfileLater && trimmed.length < 2) {
                            errorMessage = "أدخل اسماً من حرفين على الأقل أو اختر تأجيل الإعداد."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            if (trimmed.length >= 2) onSavePenName(trimmed)
                            if (confirmedBirthYear in 1920..currentYear) {
                                onSaveBirthYear(confirmedBirthYear)
                            }
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("جاري التوثيق السحابي...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(imageVector = Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("المتابعة عبر Google", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val trimmed = penName.trim()
                            if (trimmed.length >= 2) onSavePenName(trimmed)
                            if (confirmedBirthYear in 1920..currentYear) {
                                onSaveBirthYear(confirmedBirthYear)
                            }
                            onGitHubSignInClicked(
                                context = context,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope
                            )
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("github_sign_in_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("المتابعة عبر GitHub OAuth")
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Text(
                        text = "أو",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }
                Spacer(Modifier.height(6.dp))

                TextButton(
                    onClick = {
                        val trimmed = penName.trim()
                        if (trimmed.length < 2) {
                            errorMessage = "أدخل اسمك (حرفين على الأقل) للدخول كضيف."
                            return@TextButton
                        }
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            onSavePenName(trimmed)
                            if (confirmedBirthYear in 1920..currentYear) {
                                onSaveBirthYear(confirmedBirthYear)
                            }
                            isLoading = false
                            onEnterAsGuest()
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("guest_enter_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("الدخول كضيف (بالاسم فقط)")
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    text = "بريدك وسنة ميلادك التقريبية فقط لحماية الحساب والعمر • لا نبيع بيانات المستخدمين أبداً",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showAgeModal) {
        AgeGatePromptDialog(
            initialBirthYear = birthYearInput,
            errorText = ageInputError,
            onDismissAllowed = confirmedBirthYear in 1920..currentYear,
            onDismiss = { showAgeModal = false },
            onConfirmYear = { yearStr ->
                val yr = yearStr.trim().toIntOrNull()
                if (yr == null || yr !in 1920..currentYear) {
                    ageInputError = "أدخل سنة ميلاد صحيحة بين 1920 و $currentYear"
                } else {
                    confirmedBirthYear = yr
                    birthYearInput = yr.toString()
                    ageInputError = null
                    showAgeModal = false
                    scope.launch { onSaveBirthYear(yr) }
                }
            }
        )
    }
}

@Composable
fun AgeGatePromptDialog(
    initialBirthYear: String,
    errorText: String?,
    onDismissAllowed: Boolean,
    onDismiss: () -> Unit,
    onConfirmYear: (String) -> Unit,
    fallbackHint: String? = null,
    canRetryAutoVerify: Boolean = false,
    onRetryAutoVerify: () -> Unit = {}
) {
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var text by remember(initialBirthYear) { mutableStateOf(initialBirthYear) }

    AlertDialog(
        onDismissRequest = { if (onDismissAllowed) onDismiss() },
        icon = { Icon(Icons.Rounded.Cake, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("بوابة العمر (حل ثانوي)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "تعذر قراءة عمرك تلقائياً من حسابك أو من خدمات Google Play. كحل ثانوي، يرجى إدخال سنة الميلاد لتفعيل الحماية العمرية المناسبة.",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!fallbackHint.isNullOrBlank()) {
                    Text(
                        text = fallbackHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 4) text = it.filter { ch -> ch.isDigit() } },
                    label = { Text("سنة الميلاد") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("age_gate_birth_year_input")
                )
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else if (text.toIntOrNull()?.let { it in 1920..currentYear } == true) {
                    val approxAge = currentYear - text.toInt()
                    Text(
                        text = if (approxAge < 18) "سيتم تفعيل حماية القُصّر وإخفاء الأعمال +18 تلقائياً." else "حساب راشد — متاح التحكم اليدوي في الإعدادات.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                if (canRetryAutoVerify) {
                    TextButton(
                        onClick = onRetryAutoVerify,
                        modifier = Modifier.testTag("age_gate_retry_auto_btn")
                    ) {
                        Text("إعادة محاولة التحقق التلقائي عبر Google / Play")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmYear(text) },
                modifier = Modifier.testTag("age_gate_confirm_btn")
            ) {
                Text("تأكيد وحفظ")
            }
        },
        dismissButton = {
            if (onDismissAllowed) {
                TextButton(onClick = onDismiss) {
                    Text("إغلاق")
                }
            }
        }
    )
}

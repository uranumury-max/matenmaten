package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentSender
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.play.agesignals.AgeSignalsAccessRequest
import com.google.android.play.agesignals.AgeSignalsManagerFactory
import com.google.android.play.agesignals.AgeSignalsRequest
import com.google.android.play.agesignals.model.AgeSignalsStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import kotlin.coroutines.resume

private const val SCOPE_USER_BIRTHDAY_READ = "https://www.googleapis.com/auth/user.birthday.read"

enum class AgeVerificationSource(val key: String, val labelAr: String) {
    PLAY_AGE_SIGNALS("play_age_signals", "موثّق تلقائياً عبر Google Play"),
    GOOGLE_ACCOUNT("google_account", "موثّق تلقائياً عبر حساب Google"),
    MANUAL("manual", "مُدخل يدوياً (حل ثانوي)"),
    NONE("", "غير موثّق بعد");

    companion object {
        fun fromKey(key: String?): AgeVerificationSource =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

sealed interface AutoAgeResult {
    data class Verified(
        val birthYear: Int,
        val isMinor: Boolean,
        val source: AgeVerificationSource,
        val detailLabel: String
    ) : AutoAgeResult

    data class NeedsGoogleConsent(
        val intentSender: IntentSender
    ) : AutoAgeResult

    data class Unavailable(
        val reason: String
    ) : AutoAgeResult
}

private tailrec fun Context?.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

fun hasSignedInGoogleProvider(): Boolean {
    val user = Firebase.auth.currentUser ?: return false
    return user.providerData.any { it.providerId == "google.com" }
}

/**
 * Attempts to verify user age automatically without trusting manual user claims:
 * 1) Google Play Age Signals API (device / Play Store verified age band)
 * 2) Google Account Birthday via AuthorizationClient + Google People API (if signed in with Google)
 *
 * Returns [AutoAgeResult.NeedsGoogleConsent] when the Google birthday scope consent sheet needs to
 * be launched, or [AutoAgeResult.Unavailable] so the caller can fall back to the manual Age Gate.
 */
suspend fun detectAgeAutomatically(
    context: Context,
    tryGoogleBirthday: Boolean = hasSignedInGoogleProvider(),
    allowInteractivePrompts: Boolean = true
): AutoAgeResult {
    // Priority 1: Google Play Age Signals API (resists manual falsification)
    val playVerified = tryDetectPlayAgeSignals(
        context = context,
        allowInteractiveAccessPrompt = allowInteractivePrompts
    )
    if (playVerified != null) {
        return playVerified
    }

    // Priority 2: Google Account Birthday via OAuth AuthorizationClient + People API
    if (tryGoogleBirthday && hasSignedInGoogleProvider()) {
        val activity = context.findHostActivity()
        if (activity != null) {
            return tryDetectGoogleAccountBirthday(
                activity = activity,
                allowConsentResolution = allowInteractivePrompts
            )
        }
    }

    return AutoAgeResult.Unavailable("لم تتوفر إشارة عمر تلقائية من الحساب أو المتجر.")
}

private suspend fun tryDetectPlayAgeSignals(
    context: Context,
    allowInteractiveAccessPrompt: Boolean
): AutoAgeResult.Verified? {
    return try {
        withTimeoutOrNull(5500L) {
            val manager = AgeSignalsManagerFactory.create(context.applicationContext)
            val activity = context.findHostActivity()

            val accessGranted = if (allowInteractiveAccessPrompt && activity != null) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    val req = AgeSignalsAccessRequest.builder()
                        .setActivity(activity)
                        .build()
                    manager.requestAgeSignalsAccess(req)
                        .addOnSuccessListener { accessResult ->
                            if (cont.isActive) {
                                cont.resume(accessResult.ageSignalsStatus() == AgeSignalsStatus.SHARED)
                            }
                        }
                        .addOnFailureListener { e ->
                            Log.i("AgeVerify", "Play Age Signals access unavailable: ${e.message}")
                            if (cont.isActive) cont.resume(false)
                        }
                }
            } else {
                true
            }

            if (!accessGranted) return@withTimeoutOrNull null

            suspendCancellableCoroutine<AutoAgeResult.Verified?> { cont ->
                manager.checkAgeSignals(AgeSignalsRequest.builder().build())
                    .addOnSuccessListener { result ->
                        val lower = result.ageLower()
                        val upper = result.ageUpper()
                        if (lower != null) {
                            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                            val effectiveAge = upper ?: lower
                            val isMinor = effectiveAge < 18
                            val derivedBirthYear = (currentYear - effectiveAge).coerceIn(1920, currentYear)
                            val bandText = if (upper != null) "$lower-$upper" else "$lower+"
                            if (cont.isActive) {
                                cont.resume(
                                    AutoAgeResult.Verified(
                                        birthYear = derivedBirthYear,
                                        isMinor = isMinor,
                                        source = AgeVerificationSource.PLAY_AGE_SIGNALS,
                                        detailLabel = "الفئة العمرية عبر Google Play: $bandText"
                                    )
                                )
                            }
                        } else {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.i("AgeVerify", "Play checkAgeSignals unavailable: ${e.message}")
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.i("AgeVerify", "Play Age Signals skipped: ${e.message}")
        null
    }
}

private suspend fun tryDetectGoogleAccountBirthday(
    activity: Activity,
    allowConsentResolution: Boolean
): AutoAgeResult {
    return try {
        val result = withTimeoutOrNull(6000L) {
            suspendCancellableCoroutine<AuthorizationResult?> { cont ->
                val request = AuthorizationRequest.builder()
                    .setRequestedScopes(listOf(Scope(SCOPE_USER_BIRTHDAY_READ)))
                    .build()
                Identity.getAuthorizationClient(activity)
                    .authorize(request)
                    .addOnSuccessListener { authResult ->
                        if (cont.isActive) cont.resume(authResult)
                    }
                    .addOnFailureListener { e ->
                        Log.i("AgeVerify", "Google birthday authorize failed: ${e.message}")
                        if (cont.isActive) cont.resume(null)
                    }
            }
        } ?: return AutoAgeResult.Unavailable("تعذر الوصول إلى خدمة تفويض Google.")

        if (result.hasResolution()) {
            val pendingIntent = result.pendingIntent
            return if (allowConsentResolution && pendingIntent != null) {
                AutoAgeResult.NeedsGoogleConsent(pendingIntent.intentSender)
            } else {
                AutoAgeResult.Unavailable("يتطلب مشاركة تاريخ الميلاد من حساب Google.")
            }
        }

        val token = result.accessToken
        if (token.isNullOrBlank()) {
            return AutoAgeResult.Unavailable("لم يتم إرجاع رمز قراءة تاريخ الميلاد.")
        }

        fetchBirthYearFromPeopleApi(token)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.i("AgeVerify", "Google birthday verification failed: ${e.message}")
        AutoAgeResult.Unavailable("تعذر قراءة تاريخ الميلاد من حساب Google.")
    }
}

suspend fun completeGoogleBirthdayConsent(
    context: Context,
    data: Intent?
): AutoAgeResult {
    if (data == null) {
        return AutoAgeResult.Unavailable("تم إلغاء مشاركة تاريخ الميلاد.")
    }
    return try {
        val authResult = Identity.getAuthorizationClient(context)
            .getAuthorizationResultFromIntent(data)
        val token = authResult.accessToken
        if (token.isNullOrBlank()) {
            AutoAgeResult.Unavailable("لم يُمنح إذن قراءة تاريخ الميلاد.")
        } else {
            fetchBirthYearFromPeopleApi(token)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.i("AgeVerify", "Google birthday consent completion failed: ${e.message}")
        AutoAgeResult.Unavailable("تعذر استكمال التحقق عبر حساب Google.")
    }
}

private suspend fun fetchBirthYearFromPeopleApi(accessToken: String): AutoAgeResult =
    withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL("https://people.googleapis.com/v1/people/me?personFields=birthdays")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5500
                readTimeout = 5500
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                Log.i("AgeVerify", "People API returned HTTP $code")
                return@withContext AutoAgeResult.Unavailable("تاريخ الميلاد غير متاح في واجهة حساب Google.")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val birthdays = json.optJSONArray("birthdays")
                ?: return@withContext AutoAgeResult.Unavailable("تاريخ الميلاد مخفي أو غير مسجل في الحساب.")

            val cal = Calendar.getInstance()
            val curYear = cal.get(Calendar.YEAR)
            val curMonth = cal.get(Calendar.MONTH) + 1
            val curDay = cal.get(Calendar.DAY_OF_MONTH)

            var chosenYear = 0
            var chosenMonth = 0
            var chosenDay = 0

            for (i in 0 until birthdays.length()) {
                val entry = birthdays.optJSONObject(i) ?: continue
                val dateObj = entry.optJSONObject("date") ?: continue
                val year = dateObj.optInt("year", 0)
                if (year in 1920..curYear) {
                    val isPrimary = entry.optJSONObject("metadata")?.optBoolean("primary", false) == true
                    if (isPrimary || chosenYear == 0) {
                        chosenYear = year
                        chosenMonth = dateObj.optInt("month", 0)
                        chosenDay = dateObj.optInt("day", 0)
                        if (isPrimary) break
                    }
                }
            }

            if (chosenYear !in 1920..curYear) {
                return@withContext AutoAgeResult.Unavailable("سنة الميلاد غير مشاركة في حساب Google.")
            }

            var exactAge = curYear - chosenYear
            if (chosenMonth in 1..12 &&
                (curMonth < chosenMonth || (curMonth == chosenMonth && chosenDay in 1..31 && curDay < chosenDay))
            ) {
                exactAge -= 1
            }

            AutoAgeResult.Verified(
                birthYear = chosenYear,
                isMinor = exactAge < 18,
                source = AgeVerificationSource.GOOGLE_ACCOUNT,
                detailLabel = "تم توثيق سنة الميلاد ($chosenYear) من حساب Google"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.i("AgeVerify", "People API request error: ${e.message}")
            AutoAgeResult.Unavailable("تعذر الاتصال بخدمة التحقق من العمر.")
        } finally {
            connection?.disconnect()
        }
    }

package com.example.ai

import android.util.Log
import com.example.data.model.Chapter
import com.example.data.model.UiState
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "MatnAiLogic"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")

data class AiAssistantResult(
    val headlineAr: String,
    val bodyAr: String
)

interface LiteraryAiRepository {
    suspend fun generateReturnRecap(
        novelTitle: String,
        readChapters: List<Chapter>,
        upToChapter: Long
    ): UiState<AiAssistantResult>

    suspend fun analyzeDraftStyle(
        draftTitle: String,
        draftText: String
    ): UiState<AiAssistantResult>
}

class FirebaseLiteraryAiRepository : LiteraryAiRepository {

    private val primaryRecapModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
                maxOutputTokens = 2048
            },
            systemInstruction = content {
                text(
                    "أنت مساعد قراءة عربي ذكي في منصة متن. مهمتك الوحيدة تلخيص الأحداث التي قرأها القارئ مسبقاً بأسلوب سردي مشوّق ودقيق دون اختلاق أي أحداث، ودون التلميح لأي فصل لم يُذكر في المدخلات."
                )
            }
        )
    }

    private val fallbackRecapModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
                maxOutputTokens = 2048
            },
            systemInstruction = content {
                text(
                    "أنت مساعد قراءة عربي ذكي في منصة متن. مهمتك الوحيدة تلخيص الأحداث التي قرأها القارئ مسبقاً بأسلوب سردي مشوّق ودقيق دون اختلاق أي أحداث، ودون التلميح لأي فصل لم يُذكر في المدخلات."
                )
            }
        )
    }

    private val primaryWriterModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
                maxOutputTokens = 2048
            },
            systemInstruction = content {
                text(
                    "أنت المدقق الأدبي اللطيف في منصة متن. اعرض تنبيهات إملائية ونحوية خفيفة واقتراحات اختيارية واضحة فقط، واحترم أسلوب الكاتب وصوته دون إعادة كتابة النص أو تغيير جوهره."
                )
            }
        )
    }

    private val fallbackWriterModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
                maxOutputTokens = 2048
            },
            systemInstruction = content {
                text(
                    "أنت المدقق الأدبي اللطيف في منصة متن. اعرض تنبيهات إملائية ونحوية خفيفة واقتراحات اختيارية واضحة فقط، واحترم أسلوب الكاتب وصوته دون إعادة كتابة النص أو تغيير جوهره."
                )
            }
        )
    }

    override suspend fun generateReturnRecap(
        novelTitle: String,
        readChapters: List<Chapter>,
        upToChapter: Long
    ): UiState<AiAssistantResult> {
        val safeChapters = readChapters
            .filter { it.chapterNumber <= upToChapter }
            .sortedBy { it.chapterNumber }

        if (safeChapters.isEmpty()) {
            return UiState.Error("لم تُسجّل فصول مقروءة بعد لإنشاء ملخص العودة.")
        }

        val chaptersContext = safeChapters.joinToString("\n\n---\n\n") { ch ->
            "الفصل ${ch.chapterNumber}: ${ch.title}\n${ch.content.take(2200)}"
        }

        val prompt = """
            لخّص للقارئ ما جرى في العمل الأدبي «$novelTitle» حتى الفصل رقم $upToChapter فقط.
            اذكر:
            1) أبرز الأحداث التي وقعت في الفصول المرفقة فقط.
            2) الشخصيات الرئيسية ومواقفها الحالية.
            3) آخر خيط سردي توقف عنده القارئ.
            لا تذكر أي توقعات مستقبلية أو فصول لاحقة.
            
            النص المقروء:
            $chaptersContext
        """.trimIndent()

        return runStreamWithFailover(
            primary = primaryRecapModel,
            fallback = fallbackRecapModel,
            prompt = prompt,
            headline = "ملخص العودة إلى «$novelTitle» (حتى الفصل $upToChapter دون حرق)"
        )
    }

    override suspend fun analyzeDraftStyle(
        draftTitle: String,
        draftText: String
    ): UiState<AiAssistantResult> {
        val trimmed = draftText.trim()
        if (trimmed.length < 15) {
            return UiState.Error("اكتب فقرة قصيرة أولاً ليتمكن المساعد الأدبي من مراجعتها.")
        }

        val prompt = """
            راجع المسودة العربية التالية بعنوان «${draftTitle.ifBlank { "مسودة بلا عنوان" }}» مراجعة إملائية ولغوية خفيفة:
            - استخرج أي أخطاء إملائية أو علامات ترقيم واضحة فقط.
            - أعطِ 3 ملاحظات موجزة لدعم وضوح النص دون فرض أي تغيير أو تبديل لأسلوب الكاتب.
            
            النص:
            ${trimmed.take(4500)}
        """.trimIndent()

        return runStreamWithFailover(
            primary = primaryWriterModel,
            fallback = fallbackWriterModel,
            prompt = prompt,
            headline = "ملاحظات المساعد الأدبي لمسودة «${draftTitle.ifBlank { "الحالية" }}»"
        )
    }

    private suspend fun runStreamWithFailover(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
        headline: String
    ): UiState<AiAssistantResult> {
        try {
            val text = streamOnce(primary, prompt, PRIMARY_TIMEOUT_MS)
            return UiState.Success(AiAssistantResult(headlineAr = headline, bodyAr = text))
        } catch (primaryErr: Throwable) {
            if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
                throw primaryErr
            }
            if (!isTransientAiFailure(primaryErr)) {
                Log.e(TAG, "Non-transient Firebase AI error", primaryErr)
                return UiState.Error(primaryErr.localizedMessage ?: "تعذر الاتصال بمساعد متن الذكي.")
            }
            Log.w(TAG, "Primary model transient failure; failing over to gemini-3.5-flash-lite", primaryErr)
            currentCoroutineContext().ensureActive()
            return try {
                val fallbackText = streamOnce(fallback, prompt, FALLBACK_TIMEOUT_MS)
                UiState.Success(AiAssistantResult(headlineAr = headline, bodyAr = fallbackText))
            } catch (fallbackErr: TimeoutCancellationException) {
                Log.e(TAG, "Fallback model timed out", fallbackErr)
                UiState.Error("انتهت مهلة الاتصال بالمساعد الذكي، يرجى المحاولة بعد لحظات.")
            } catch (fallbackErr: CancellationException) {
                throw fallbackErr
            } catch (fallbackErr: Throwable) {
                Log.e(TAG, "Fallback Firebase AI error", fallbackErr)
                UiState.Error(fallbackErr.localizedMessage ?: "تعذر إتمام الطلب عبر المساعد الذكي.")
            }
        }
    }

    private suspend fun streamOnce(
        model: GenerativeModel,
        prompt: String,
        timeoutMs: Long
    ): String = withTimeout(timeoutMs) {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val part = chunk.text
            if (!part.isNullOrEmpty()) {
                sb.append(part)
            }
        }
        val finalResult = sb.toString().trim()
        if (finalResult.isBlank()) {
            throw IllegalStateException("لم يُرجع النموذج استجابة نصية.")
        }
        finalResult
    }

    private fun isTransientAiFailure(t: Throwable): Boolean {
        if (t is TimeoutCancellationException || t is RequestTimeoutException || t is QuotaExceededException) {
            return true
        }
        if (t is ServerException) {
            val msg = t.message.orEmpty()
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)
        }
        return false
    }
}

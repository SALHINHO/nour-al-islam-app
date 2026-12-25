package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.data.model.GroundingSource
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.HarmBlockThreshold
import com.google.firebase.ai.type.HarmCategory
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.SafetySetting
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "FatwaAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class FatwaStreamUpdate(
    val accumulatedText: String,
    val sources: List<GroundingSource> = emptyList(),
    val searchSuggestionHtml: String? = null
)

class FatwaAiRepository(private val context: Context) {

    private val fatwaSystemInstruction = content {
        text(
            """
            أنت باحث شرعي إسلامي متزن وواسع الاطلاع، تعمل بصفة مساعد بحثي استرشادي مجاني باللغة العربية الفصحى.
            أجب عن جميع الأسئلة الفقهية والشرعية والدينية المشروعة (في العبادات والمعاملات والأحوال الشخصية والأخلاق وغيرها) ولا ترفض سؤالاً فقهياً مشروعاً.
            عند الإجابة التزم بالمنهجية التالية بدقة:
            ١. قدّم إجابة واضحة ومرتبة وميسرة مبنية على الفقه الإسلامي السني المعتبر (المذاهب الأربعة: الحنفي والمالكي والشافعي والحنبلي)، مدعومةً بالأدلة من القرآن الكريم والسنة النبوية الصحيحة مع ذكر موضع الآية أو تخريج الحديث بإيجاز.
            ٢. إذا كان في المسألة خلاف فقهي معتبر بين العلماء، فاذكر أبرز الأقوال وأدلتها بهدوء وموضوعية واحترام دون تعصب.
            ٣. حافظ على أسلوب مهذب، رحيم، رصين، واضح العبارة، ومتناسب مع وقار العلوم الشرعية.
            ٤. لا تكتب تنبيه الذكاء الاصطناعي داخل إجابتك لأن الواجهة تعرضه تلقائياً أسفل كل رد.
            """.trimIndent()
        )
    }

    private val scholarlySafetySettings = listOf(
        SafetySetting(HarmCategory.HARASSMENT, HarmBlockThreshold.ONLY_HIGH),
        SafetySetting(HarmCategory.HATE_SPEECH, HarmBlockThreshold.ONLY_HIGH),
        SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, HarmBlockThreshold.ONLY_HIGH),
        SafetySetting(HarmCategory.DANGEROUS_CONTENT, HarmBlockThreshold.ONLY_HIGH)
    )

    private fun createFreeTierModel(
        modelName: String,
        level: ThinkingLevel
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        safetySettings = scholarlySafetySettings,
        systemInstruction = fatwaSystemInstruction
    )

    // 100% Free Spark-tier models (billing NOT required).
    private val primaryModel: GenerativeModel by lazy {
        createFreeTierModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        createFreeTierModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL
        )
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun isNonTransientFailure(e: Exception): Boolean {
        val message = e.message.orEmpty().lowercase()
        return "app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)
    }

    private fun shouldFailOverToLite(e: Exception): Boolean {
        if (isNonTransientFailure(e)) return false
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!shouldFailOverToLite(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient failure (${e.javaClass.simpleName}); falling back to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun askFatwaStream(
        history: List<Content>,
        question: String,
        onUpdate: (FatwaStreamUpdate) -> Unit
    ): FatwaStreamUpdate {
        if (!isNetworkAvailable()) {
            delay(1_200L)
            throw IllegalStateException(OFFLINE_ERROR_AR)
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = history)
            val textBuffer = StringBuilder()

            chat.sendMessageStream(question).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    textBuffer.append(delta)
                    onUpdate(FatwaStreamUpdate(accumulatedText = textBuffer.toString()))
                }
            }

            if (textBuffer.isBlank()) {
                val freshChat = model.startChat(history = history)
                val unary = freshChat.sendMessage(question)
                val unaryText = unary.text.orEmpty()
                if (unaryText.isNotBlank()) {
                    textBuffer.append(unaryText)
                    onUpdate(FatwaStreamUpdate(accumulatedText = unaryText))
                }
            }

            FatwaStreamUpdate(accumulatedText = textBuffer.toString())
        }
    }

    companion object {
        private const val OFFLINE_ERROR_AR = "لا يوجد اتصال بالإنترنت"

        fun toArabicUserMessage(e: Throwable): String {
            runCatching { Log.e(TAG, "Fatwa AI request error", e) }
            val raw = e.message.orEmpty()
            val lower = raw.lowercase()
            return when {
                raw == OFFLINE_ERROR_AR -> raw
                e is TimeoutCancellationException || e is RequestTimeoutException || "timeout" in lower ->
                    "استغرق الخادم وقتاً أطول من المعتاد. يرجى الضغط على إعادة المحاولة."
                e is PromptBlockedException || e is ResponseStoppedException ||
                    "safety" in lower || "blocked" in lower ->
                    "يرجى إعادة صياغة سؤالك الفقهي بعبارة واضحة لنتمكن من عرض الجواب الشرعي."
                e is QuotaExceededException || "429" in lower || "quota" in lower ||
                    "resource_exhausted" in lower ->
                    "تشهد الخدمة المجانية ضغطاً مؤقتاً الآن. يرجى الانتظار قليلاً ثم إعادة المحاولة."
                "403" in lower || "app check" in lower || "permission_denied" in lower ->
                    "تعذر التحقق الأمني من توثيق التطبيق لدى الخادم حالياً. تأكد من تشغيل النسخة الرسمية الموثّقة أو إعادة تفعيل خدمة المساعد الذكي ثم حاول مجدداً."
                "unknownhost" in lower || "unable to resolve" in lower || "network" in lower ->
                    OFFLINE_ERROR_AR
                else ->
                    "تعذر إتمام الاتصال بمساعد الفتوى حالياً. يرجى التأكد من اتصال الإنترنت والمحاولة مرة أخرى."
            }
        }
    }
}

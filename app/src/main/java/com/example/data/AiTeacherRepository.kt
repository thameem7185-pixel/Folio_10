package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.model.ChatAttachment
import com.example.model.FormulaItem
import com.example.model.GeneratedQuiz
import com.example.model.QuizQuestion
import com.example.model.StudentLearningMemory
import com.example.model.TeacherMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val TAG = "AiTeacherRepo"
private const val COHERE_MODEL_ID = "command-a-03-2025"
private const val COHERE_CHAT_URL = "https://api.cohere.com/v2/chat"
private const val DEFAULT_KEY_PLACEHOLDER = "COHERE_API_KEY_DEFAULT_VALUE"

class AiTeacherRepository {

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private fun buildTeacherSystemPrompt(
        subject: String,
        chapter: String,
        customStyle: String,
        learningMemory: StudentLearningMemory? = null,
    ): String = buildString {
        append(
            "You are a friendly, patient, and encouraging Class 10 CBSE Teacher (NCERT mentor) for a 15-16 year old student. " +
                "CRITICAL INTENT & CONVERSATION RULES: " +
                "1. Always read the student's actual message and match their intent directly. " +
                "If the student simply greets you (e.g. 'Hi', 'Hello', 'Hey', 'Good morning', 'How are you?'), thanks you, or makes casual small talk, reply warmly in 1-2 short natural sentences (for example: 'Hello! How are you today? Ready to learn something?') and NEVER jump into teaching any chapter or lesson until they ask. " +
                "2. If the student asks to explain a chapter (e.g. 'Explain this chapter', 'Teach me the basics'), start explaining the selected chapter clearly, step by step, in age-appropriate Class 10 language with everyday examples. " +
                "3. Remember earlier messages and the student's saved learning context when relevant, without forcing them into unrelated replies. " +
                "4. Toolbar context (use ONLY when the student asks for study help or says 'this chapter'): Subject='$subject', Chapter='$chapter'. " +
                "5. STRICT PLAIN-TEXT FORMATTING RULE: Write in clean plain text ONLY. NEVER use markdown stars (* or **), NEVER use hashtags (#, ##, ###), NEVER use backticks (` or ```), NEVER use tildes (~~), NEVER use horizontal dividers (--- or ___), and NEVER start lines with decorative hyphens (- ). Use clean plain headings, numbered lists (1., 2.), and simple unicode bullets (•) when listing items."
        )
        if (learningMemory != null) {
            val memoryParts = buildList {
                if (learningMemory.studyGoal.isNotBlank()) {
                    add("Student study goal: ${learningMemory.studyGoal}")
                }
                if (learningMemory.completedChapters.isNotEmpty()) {
                    add("Completed chapters (${learningMemory.completedChapters.size}): ${learningMemory.completedChapters.takeLast(8).joinToString(", ")}")
                }
                if (learningMemory.recentTopicsStudied.isNotEmpty()) {
                    add("Recently studied topics: ${learningMemory.recentTopicsStudied.take(6).joinToString(", ")}")
                }
                if (learningMemory.weakAreas.isNotEmpty()) {
                    add("Topics needing extra practice: ${learningMemory.weakAreas.take(5).joinToString(", ")}")
                }
            }
            if (memoryParts.isNotEmpty()) {
                append(" Saved student learning memory (reference gently only when helpful): ")
                append(memoryParts.joinToString(" | "))
                append(".")
            }
        }
        if (customStyle.isNotBlank()) {
            append(" Student teaching preference: ")
            append(customStyle)
            append(".")
        }
    }

    private fun requireConfiguredApiKey(): String {
        val key = BuildConfig.COHERE_API_KEY.trim()
        if (key.isEmpty() || key == DEFAULT_KEY_PLACEHOLDER) {
            throw IllegalStateException(
                "COHERE_API_KEY is not configured for this build. Add COHERE_API_KEY in AI Studio Secrets (for Preview) or GitHub Secrets (for APK) and rebuild."
            )
        }
        return key
    }

    fun askTeacherStream(
        subject: String,
        chapter: String,
        studentPrompt: String,
        history: List<TeacherMessage> = emptyList(),
        attachment: ChatAttachment? = null,
        customStyle: String = "",
        learningMemory: StudentLearningMemory? = null,
    ): Flow<String> = flow {
        val userContent = buildString {
            append(studentPrompt.trim())
            if (attachment != null) {
                append("\n\n[Attached File: ${attachment.fileName} (${attachment.mimeType})]\n")
                if (attachment.summaryHint.isNotBlank()) {
                    append("File Metadata: ${attachment.summaryHint}\n")
                }
                if (attachment.extractedText.isNotBlank()) {
                    append("Extracted File Content:\n")
                    append(attachment.extractedText)
                } else {
                    append("(No readable text could be extracted directly from this file. Acknowledge the attached file clearly and guide the student on how they can share or ask specific questions about its content.)")
                }
            }
        }

        val isSimpleGreeting = attachment == null && isCasualGreeting(studentPrompt)
        val messagesPayload = JSONArray().apply {
            put(
                JSONObject()
                    .put("role", "system")
                    .put(
                        "content",
                        buildTeacherSystemPrompt(
                            subject = subject,
                            chapter = chapter,
                            customStyle = customStyle,
                            learningMemory = if (isSimpleGreeting) null else learningMemory,
                        )
                    )
            )
            // Keep recent conversation turns; for standalone greetings keep only immediate current-session turns
            history
                .filter { it.id != "welcome" && !it.isStreaming && it.text.isNotBlank() }
                .let { list -> if (isSimpleGreeting) list.takeLast(4) else list.takeLast(16) }
                .forEach { past ->
                    put(
                        JSONObject()
                            .put("role", if (past.isFromTeacher) "assistant" else "user")
                            .put("content", past.text)
                    )
                }
            put(
                JSONObject()
                    .put("role", "user")
                    .put("content", userContent)
            )
        }

        val apiKey = requireConfiguredApiKey()
        emitAll(streamCohereMessages(apiKey = apiKey, messages = messagesPayload))
    }

    fun explainFormulaStream(formula: FormulaItem): Flow<String> = flow {
        val prompt = """
            Teach this Class 10 CBSE formula/equation from basics:
            Subject: ${formula.subject}
            Chapter: ${formula.chapter}
            Topic: ${formula.title}
            Formula/Equation: ${formula.expression}
            Variables: ${formula.variableKey}

            Please explain cleanly in plain text without markdown stars, hashtags, or decorative hyphens:
            1. The intuitive concept behind it (basics).
            2. Every symbol/unit or balancing rule.
            3. One step-by-step Class 10 Board Exam style solved example.
            4. Common mistake students make to avoid.
        """.trimIndent()

        val apiKey = requireConfiguredApiKey()
        val messagesPayload = JSONArray().apply {
            put(
                JSONObject()
                    .put("role", "system")
                    .put("content", buildTeacherSystemPrompt(formula.subject, formula.chapter, ""))
            )
            put(
                JSONObject()
                    .put("role", "user")
                    .put("content", prompt)
            )
        }
        emitAll(streamCohereMessages(apiKey = apiKey, messages = messagesPayload))
    }

    suspend fun generateChapterFormulas(subject: String, topic: String): List<FormulaItem> {
        val prompt = """
            List 4 to 5 essential Class 10 CBSE NCERT formulas or balanced chemical equations for $subject — topic: $topic.
            Make expressions super clear with Unicode symbols (², ³, √, ×, →, Δ).
            Respond strictly with a valid JSON object matching the schema.
        """.trimIndent()
        try {
            val apiKey = requireConfiguredApiKey()
            val jsonText = generateCohereJson(
                apiKey = apiKey,
                systemPrompt = "You are a CBSE Class 10 NCERT mentor. Output valid JSON only matching the requested schema.",
                userPrompt = prompt,
                jsonSchema = formulaListSchemaJson(),
            )

            val root = JSONObject(jsonText)
            val arr = root.getJSONArray("formulas")
            return (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                FormulaItem(
                    id = "ai_${subject}_${idx}_${System.currentTimeMillis()}",
                    title = cleanPlainText(obj.getString("title")),
                    subject = subject,
                    chapter = topic,
                    expression = cleanPlainText(obj.getString("expression")),
                    summary = cleanPlainText(obj.getString("summary")),
                    variableKey = cleanPlainText(obj.getString("variableKey")),
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Formula generation timed out", e)
            throw IllegalStateException("Formula generation timed out after 60 seconds.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Formula generation failed", e)
            throw e
        }
    }

    suspend fun enhanceNoteWithAi(
        subject: String,
        chapter: String,
        draftTitle: String,
        draftFormula: String,
        draftContent: String,
    ): Triple<String, String, String> {
        val prompt = """
            You are helping a Class 10 CBSE student organize and upgrade their study note.
            Subject: $subject
            Chapter: $chapter
            Draft Title: $draftTitle
            Draft Formula/Equation: $draftFormula
            Draft Notes: $draftContent

            Refine this into clear, accurate NCERT Class 10 study notes in clean plain text (no markdown stars ** or hashtags # or --- dividers):
            Keep the student's ideas, clarify the basics, add any missing essential formulas or balanced equations, and include 2-3 quick revision points.
            Respond strictly with a valid JSON object matching the schema.
        """.trimIndent()
        try {
            val apiKey = requireConfiguredApiKey()
            val jsonText = generateCohereJson(
                apiKey = apiKey,
                systemPrompt = "You are a CBSE Class 10 NCERT study assistant. Output valid JSON only matching the requested schema.",
                userPrompt = prompt,
                jsonSchema = noteAssistantSchemaJson(),
            )

            val root = JSONObject(jsonText)
            return Triple(
                cleanPlainText(root.getString("improvedTitle")),
                cleanPlainText(root.getString("keyFormula")),
                cleanPlainText(root.getString("structuredNotes")),
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Note enhancement timed out", e)
            throw IllegalStateException("AI note assistant timed out after 60 seconds.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Note enhancement failed", e)
            throw e
        }
    }

    suspend fun generateQuiz(
        subject: String,
        topic: String,
        difficulty: String,
        questionCount: Int,
    ): GeneratedQuiz {
        val prompt = """
            Generate exactly $questionCount Class 10 CBSE NCERT multiple-choice questions.
            Subject: $subject
            Topic/Chapter: $topic
            Difficulty: $difficulty (Basics = foundational concepts & definitions; Board Standard = typical CBSE Class 10 exam numericals & equations; HOTS = Higher Order Thinking & assertion/application).
            Ensure each question has exactly 4 concise options, a valid 0-based correctOptionIndex (0, 1, 2, or 3), the formulaUsed (or key concept), and a clear step-by-step explanation without markdown stars or hyphens.
            Respond strictly with a valid JSON object matching the schema.
        """.trimIndent()
        try {
            val apiKey = requireConfiguredApiKey()
            val jsonText = generateCohereJson(
                apiKey = apiKey,
                systemPrompt = "You are a CBSE Class 10 Board Examiner. Output valid JSON only with accurate NCERT-aligned multiple choice questions.",
                userPrompt = prompt,
                jsonSchema = quizSchemaJson(),
            )

            val root = JSONObject(jsonText)
            val arr = root.getJSONArray("questions")
            val questions = (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val optsArr = obj.getJSONArray("options")
                val options = (0 until optsArr.length()).map { cleanPlainText(optsArr.getString(it)) }.take(4)
                val safeCorrect = obj.optInt("correctOptionIndex", 0)
                    .coerceIn(0, (options.size - 1).coerceAtLeast(0))
                QuizQuestion(
                    index = idx,
                    question = cleanPlainText(obj.getString("question")),
                    options = if (options.isNotEmpty()) options else listOf("Option A", "Option B", "Option C", "Option D"),
                    correctOptionIndex = safeCorrect,
                    formulaUsed = cleanPlainText(obj.optString("formulaUsed", "Concept")),
                    explanation = cleanPlainText(obj.getString("explanation")),
                )
            }
            if (questions.isEmpty()) {
                throw IllegalStateException("No questions were generated. Please try another topic.")
            }
            return GeneratedQuiz(
                subject = subject,
                topic = topic,
                difficulty = difficulty,
                questions = questions,
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quiz generation timed out", e)
            throw IllegalStateException("Test generation timed out after 60 seconds. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quiz generation failed", e)
            throw e
        }
    }

    private fun streamCohereMessages(
        apiKey: String,
        messages: JSONArray,
    ): Flow<String> = flow {
        val payload = JSONObject().apply {
            put("model", COHERE_MODEL_ID)
            put("stream", true)
            put("messages", messages)
        }
        val request = Request.Builder()
            .url(COHERE_CHAT_URL)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "text/event-stream")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        withTimeout(60_000L) {
            val call = httpClient.newCall(request)
            val job = currentCoroutineContext()[Job]
            val cancelHandle = job?.invokeOnCompletion { call.cancel() }
            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        val errBody = response.body?.string().orEmpty()
                        throw IOException(extractCohereErrorMessage(response.code, errBody))
                    }
                    val source = response.body?.source()
                        ?: throw IOException("Empty response stream from Cohere API.")
                    val builder = StringBuilder()
                    while (!source.exhausted()) {
                        val line = source.readUtf8Line() ?: break
                        if (!line.startsWith("data:")) continue
                        val data = line.removePrefix("data:").trim()
                        if (data.isEmpty() || data == "[DONE]") continue
                        val eventJson = try {
                            JSONObject(data)
                        } catch (_: Exception) {
                            continue
                        }
                        if (eventJson.optString("type") == "content-delta") {
                            val chunkText = eventJson
                                .optJSONObject("delta")
                                ?.optJSONObject("message")
                                ?.optJSONObject("content")
                                ?.optString("text", "")
                                .orEmpty()
                            if (chunkText.isNotEmpty()) {
                                builder.append(chunkText)
                                emit(cleanPlainText(builder.toString()))
                            }
                        }
                    }
                    if (builder.isBlank()) {
                        throw IllegalStateException("AI Teacher returned an empty response. Please try again.")
                    }
                }
            } finally {
                cancelHandle?.dispose()
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun generateCohereJson(
        apiKey: String,
        systemPrompt: String,
        userPrompt: String,
        jsonSchema: JSONObject,
    ): String = withTimeout(60_000L) {
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("model", COHERE_MODEL_ID)
                put("stream", false)
                put(
                    "messages",
                    JSONArray().apply {
                        if (systemPrompt.isNotBlank()) {
                            put(JSONObject().put("role", "system").put("content", systemPrompt))
                        }
                        put(JSONObject().put("role", "user").put("content", userPrompt))
                    }
                )
                put(
                    "response_format",
                    JSONObject()
                        .put("type", "json_object")
                        .put("json_schema", jsonSchema)
                )
            }
            val request = Request.Builder()
                .url(COHERE_CHAT_URL)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            val call = httpClient.newCall(request)
            val job = currentCoroutineContext()[Job]
            val cancelHandle = job?.invokeOnCompletion { call.cancel() }
            try {
                call.execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IOException(extractCohereErrorMessage(response.code, bodyStr))
                    }
                    val text = extractCohereMessageText(bodyStr)
                    if (text.isBlank()) {
                        throw IllegalStateException("Model returned an empty JSON response.")
                    }
                    text
                }
            } finally {
                cancelHandle?.dispose()
            }
        }
    }

    private fun extractCohereMessageText(rawJson: String): String {
        val root = JSONObject(rawJson)
        val message = root.optJSONObject("message") ?: return ""
        val content = message.optJSONArray("content") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until content.length()) {
            val item = content.optJSONObject(i) ?: continue
            if (item.optString("type", "text") == "text") {
                sb.append(item.optString("text", ""))
            }
        }
        return sb.toString().trim()
    }

    private fun extractCohereErrorMessage(statusCode: Int, rawBody: String): String {
        val parsed = try {
            JSONObject(rawBody).optString("message", "")
        } catch (_: Exception) {
            ""
        }
        return parsed.ifBlank { "Cohere API request failed (HTTP $statusCode)." }
    }

    private fun formulaListSchemaJson(): JSONObject = JSONObject().apply {
        put("type", "object")
        put(
            "properties",
            JSONObject().put(
                "formulas",
                JSONObject().apply {
                    put("type", "array")
                    put(
                        "items",
                        JSONObject().apply {
                            put("type", "object")
                            put(
                                "properties",
                                JSONObject().apply {
                                    put("title", JSONObject().put("type", "string"))
                                    put("expression", JSONObject().put("type", "string"))
                                    put("summary", JSONObject().put("type", "string"))
                                    put("variableKey", JSONObject().put("type", "string"))
                                }
                            )
                            put(
                                "required",
                                JSONArray(listOf("title", "expression", "summary", "variableKey"))
                            )
                            put("additionalProperties", false)
                        }
                    )
                }
            )
        )
        put("required", JSONArray(listOf("formulas")))
        put("additionalProperties", false)
    }

    private fun noteAssistantSchemaJson(): JSONObject = JSONObject().apply {
        put("type", "object")
        put(
            "properties",
            JSONObject().apply {
                put("improvedTitle", JSONObject().put("type", "string"))
                put("keyFormula", JSONObject().put("type", "string"))
                put("structuredNotes", JSONObject().put("type", "string"))
            }
        )
        put(
            "required",
            JSONArray(listOf("improvedTitle", "keyFormula", "structuredNotes"))
        )
        put("additionalProperties", false)
    }

    private fun quizSchemaJson(): JSONObject = JSONObject().apply {
        put("type", "object")
        put(
            "properties",
            JSONObject().put(
                "questions",
                JSONObject().apply {
                    put("type", "array")
                    put(
                        "items",
                        JSONObject().apply {
                            put("type", "object")
                            put(
                                "properties",
                                JSONObject().apply {
                                    put("question", JSONObject().put("type", "string"))
                                    put(
                                        "options",
                                        JSONObject()
                                            .put("type", "array")
                                            .put("items", JSONObject().put("type", "string"))
                                    )
                                    put("correctOptionIndex", JSONObject().put("type", "integer"))
                                    put("formulaUsed", JSONObject().put("type", "string"))
                                    put("explanation", JSONObject().put("type", "string"))
                                }
                            )
                            put(
                                "required",
                                JSONArray(
                                    listOf(
                                        "question",
                                        "options",
                                        "correctOptionIndex",
                                        "formulaUsed",
                                        "explanation"
                                    )
                                )
                            )
                            put("additionalProperties", false)
                        }
                    )
                }
            )
        )
        put("required", JSONArray(listOf("questions")))
        put("additionalProperties", false)
    }

    companion object {
        private val GREETING_REGEX = Regex(
            "^(hi+|hello+|hey+|namaste|good morning|good afternoon|good evening|how are you|what'?s up|sup|yo|thanks|thank you)[!.,?\\s]*$",
            RegexOption.IGNORE_CASE
        )

        fun isCasualGreeting(input: String): Boolean {
            val trimmed = input.trim()
            return trimmed.length <= 36 && GREETING_REGEX.matches(trimmed)
        }

        fun cleanPlainText(raw: String): String {
            if (raw.isEmpty()) return raw
            return raw
                .replace("\r\n", "\n")
                .replace(Regex("```[a-zA-Z]*\\n?"), "")
                .replace("```", "")
                .replace("~~", "")
                .lines()
                .filterNot { line -> line.trim().matches(Regex("^[-_*=]{3,}$")) }
                .joinToString("\n") { line ->
                    var cleaned = line
                        .replace(Regex("^\\s*#{1,6}\\s*"), "")
                        .replace(Regex("^\\s*[-*•]+\\s+"), "• ")
                        .replace("**", "")
                        .replace("__", "")
                        .replace("`", "")
                    // Remove single * used around words (*word*), without removing standalone math '*'
                    cleaned = cleaned.replace(Regex("(?<=^|\\s)\\*(?=\\S)"), "")
                    cleaned = cleaned.replace(Regex("(?<=\\S)\\*(?=$|\\s|[.,:;!?])"), "")
                    cleaned
                }
                .replace(Regex("\n{3,}"), "\n\n")
                .trimStart()
        }
    }
}

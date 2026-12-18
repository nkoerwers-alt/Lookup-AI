
package com.lookupai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WebSource(
    val id: Int,
    val title: String,
    val url: String,
    val domain: String
)

data class AIReply(
    val answer: String,
    val conversationId: String,
    val sources: List<WebSource> = emptyList()
)

data class SavedConversation(
    val id: String,
    val title: String,
    val createdAt: String
)

data class LoadedConversation(
    val id: String,
    val messages: List<ChatMessage>
)

data class FennAccount(
    val email: String,
    val name: String,
    val picture: String
)

data class FennWebUsage(
    val dailyLimit: Int,
    val usedToday: Int,
    val remainingToday: Int
)

data class FennAiUsage(
    val dailyTokenLimit: Int,
    val usedToday: Int,
    val remainingToday: Int,
    val unlimited: Boolean
)

enum class FennThinkingMode(
    val label: String,
    val effort: String,
    val description: String
) {
    EASY("Easy", "low", "Quick answers"),
    MEDIUM("Medium", "medium", "Balanced thinking"),
    DEEP("Deep", "high", "Harder problems");

    companion object {
        fun fromStored(value: String?): FennThinkingMode =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

object AIClient {

    private const val API_URL =
        "https://lookup-ai-backend.nkoerwers.workers.dev"

    private const val PREFS = "fenn_session"
    private const val TOKEN_KEY = "google_session_token"
    private const val GUEST_KEY = "guest_mode"
    private const val EMAIL_KEY = "account_email"
    private const val NAME_KEY = "account_name"
    private const val PICTURE_KEY = "account_picture"
    private const val THINKING_KEY = "thinking_mode"
    private const val GUEST_MESSAGES_KEY = "guest_messages_remaining"
    private const val GUEST_MESSAGE_LIMIT = 10

    private lateinit var appContext: Context

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    private fun preferences() =
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isGuest(): Boolean =
        preferences().getBoolean(GUEST_KEY, false)

    fun getGuestMessagesRemaining(): Int =
        preferences().getInt(GUEST_MESSAGES_KEY, GUEST_MESSAGE_LIMIT).coerceIn(0, GUEST_MESSAGE_LIMIT)

    fun consumeGuestMessage(): Int {
        val prefs = preferences()
        val remaining = prefs.getInt(GUEST_MESSAGES_KEY, GUEST_MESSAGE_LIMIT)
            .coerceIn(0, GUEST_MESSAGE_LIMIT)
        if (remaining <= 0) return 0
        val updated = remaining - 1
        prefs.edit().putInt(GUEST_MESSAGES_KEY, updated).apply()
        return updated
    }

    fun isSignedIn(): Boolean =
        !preferences().getString(TOKEN_KEY, null).isNullOrBlank()

    fun getAccount(): FennAccount? {
        if (!isSignedIn()) return null

        val prefs = preferences()

        return FennAccount(
            email = prefs.getString(EMAIL_KEY, "") ?: "",
            name = prefs.getString(NAME_KEY, "") ?: "",
            picture = prefs.getString(PICTURE_KEY, "") ?: ""
        )
    }

    fun startGuestMode() {
        preferences().edit()
            .remove(TOKEN_KEY)
            .remove(EMAIL_KEY)
            .remove(NAME_KEY)
            .remove(PICTURE_KEY)
            .putBoolean(GUEST_KEY, true)
            .apply()
    }

    fun signOut() {
        preferences().edit()
            .clear()
            .apply()
    }

    fun getThinkingMode(): FennThinkingMode =
        FennThinkingMode.fromStored(preferences().getString(THINKING_KEY, null))

    fun saveThinkingMode(mode: FennThinkingMode) {
        preferences().edit()
            .putString(THINKING_KEY, mode.name)
            .apply()
    }

    private suspend fun request(
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        token: String? = null
    ): Pair<Int, String> = withContext(Dispatchers.IO) {

        val connection =
            URL("$API_URL$path").openConnection() as HttpURLConnection

        try {
            connection.requestMethod = method
            connection.connectTimeout = 20000
            connection.readTimeout = 120000

            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )

            if (token != null) {
                connection.setRequestProperty(
                    "Authorization",
                    "Bearer $token"
                )
            }

            if (body != null) {
                connection.doOutput = true
                connection.outputStream.use {
                    it.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }

            val code = connection.responseCode

            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val response = stream?.bufferedReader()?.use {
                it.readText()
            } ?: ""

            Pair(code, response)

        } finally {
            connection.disconnect()
        }
    }

    private fun errorMessage(
        response: String,
        fallback: String,
        statusCode: Int
    ): String {
        return try {
            JSONObject(response).optString(
                "error",
                "$fallback HTTP $statusCode"
            )
        } catch (_: Exception) {
            "$fallback HTTP $statusCode"
        }
    }

    private fun messagesToJson(
        messages: List<ChatMessage>,
        includeCurrentQuestion: String? = null
    ): JSONArray {
        val history = JSONArray()

        messages.takeLast(12).forEach { message ->
            history.put(JSONObject().apply {
                put(
                    "role",
                    if (message.isUser) "user" else "assistant"
                )
                put("content", message.text)
            })
        }

        if (!includeCurrentQuestion.isNullOrBlank()) {
            history.put(JSONObject().apply {
                put("role", "user")
                put("content", includeCurrentQuestion)
            })
        }

        return history
    }

    suspend fun signInWithGoogle(idToken: String): FennAccount {
        val body = JSONObject().apply {
            put("idToken", idToken)
        }

        val result = request(
            path = "/auth/google",
            method = "POST",
            body = body
        )

        if (result.first !in 200..299) {
            throw Exception(
                errorMessage(
                    result.second,
                    "Google sign-in failed.",
                    result.first
                )
            )
        }

        val data = JSONObject(result.second)
        val accountData = data.getJSONObject("account")
        val token = data.getString("token")

        val account = FennAccount(
            email = accountData.optString("email", ""),
            name = accountData.optString("name", ""),
            picture = accountData.optString("picture", "")
        )

        preferences().edit()
            .putString(TOKEN_KEY, token)
            .putString(EMAIL_KEY, account.email)
            .putString(NAME_KEY, account.name)
            .putString(PICTURE_KEY, account.picture)
            .putBoolean(GUEST_KEY, false)
            .apply()

        return account
    }

    private fun requireGoogleToken(): String {
        if (isGuest()) {
            throw Exception("This feature requires a Google account.")
        }

        return preferences().getString(TOKEN_KEY, null)
            ?.takeIf { it.isNotBlank() }
            ?: throw Exception("Please sign in with Google.")
    }

    // ---------------------------------------------------------
    // NORMAL FENN CHAT AND FENN WEB
    // ---------------------------------------------------------

    suspend fun ask(
        question: String,
        conversationId: String,
        previousMessages: List<ChatMessage> = emptyList(),
        webSearch: Boolean = false,
        thinkingMode: FennThinkingMode = getThinkingMode(),
        imageUri: Uri? = null
    ): AIReply {

        if (imageUri != null && (isGuest() || !isSignedIn())) {
            throw Exception("Photo recognition is available only with a Google account.")
        }

        val body = JSONObject().apply {
            put("question", question)
            put("conversationId", conversationId)
            put("webSearch", webSearch)
            put("thinkingMode", thinkingMode.effort)

            if (imageUri != null) {
                put("imageDataUrl", encodeImage(imageUri))
            }

            if (isGuest()) {
                put(
                    "messages",
                    messagesToJson(previousMessages, question)
                )
            }
        }

        val result = if (isGuest()) {
            request(
                path = "/guest/chat",
                method = "POST",
                body = body
            )
        } else {
            request(
                path = "/chat",
                method = "POST",
                body = body,
                token = requireGoogleToken()
            )
        }

        if (result.first !in 200..299) {
            throw Exception(
                errorMessage(
                    result.second,
                    "AI request failed.",
                    result.first
                )
            )
        }

        val data = JSONObject(result.second)

        return AIReply(
            answer = data.getString("answer"),
            conversationId = data.getString("conversationId"),
            sources = parseSources(data)
        )
    }

    private fun parseSources(data: JSONObject): List<WebSource> {
        val array = data.optJSONArray("sources") ?: return emptyList()

        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val url = item.optString("url", "").trim()

            if (url.isBlank()) return@mapNotNull null

            WebSource(
                id = item.optInt("id", index + 1),
                title = item.optString("title", "").trim().ifBlank { url },
                url = url,
                domain = item.optString("domain", "").trim().ifBlank {
                    runCatching {
                        URL(url).host.removePrefix("www.")
                    }.getOrDefault("")
                }
            )
        }
    }

    // ---------------------------------------------------------
    // FENN WEB USAGE
    // ---------------------------------------------------------

    suspend fun getWebUsage(): FennWebUsage {
        val result = request(
            path = "/usage",
            token = if (isGuest()) null else requireGoogleToken()
        )

        if (result.first !in 200..299) {
            throw Exception(
                errorMessage(
                    result.second,
                    "Could not load usage.",
                    result.first
                )
            )
        }

        val web = JSONObject(result.second).getJSONObject("webSearch")

        return FennWebUsage(
            dailyLimit = web.optInt("dailyLimit", 0).coerceAtLeast(0),
            usedToday = web.optInt("usedToday", 0).coerceAtLeast(0),
            remainingToday = web.optInt("remainingToday", 0).coerceAtLeast(0)
        )
    }

    suspend fun getAiUsage(): FennAiUsage {
        val result = request(
            path = "/ai-usage",
            token = requireGoogleToken()
        )

        if (result.first !in 200..299) {
            throw Exception(
                errorMessage(
                    result.second,
                    "Could not load AI usage.",
                    result.first
                )
            )
        }

        val ai = JSONObject(result.second).getJSONObject("ai")
        return FennAiUsage(
            dailyTokenLimit = ai.optInt("dailyTokenLimit", 0).coerceAtLeast(0),
            usedToday = ai.optInt("usedToday", 0).coerceAtLeast(0),
            remainingToday = ai.optInt("remainingToday", 0).coerceAtLeast(0),
            unlimited = ai.optBoolean("unlimited", false)
        )
    }

    private suspend fun encodeImage(uri: Uri): String = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver

        val original = resolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        } ?: throw Exception("Could not read this photo. Choose another one.")

        val maxSide = 1280
        val scale = minOf(
            1f,
            maxSide.toFloat() / maxOf(original.width, original.height)
        )

        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                original,
                (original.width * scale).toInt().coerceAtLeast(1),
                (original.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            original
        }

        val bytes = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, bytes)

        if (scaled !== original) scaled.recycle()
        original.recycle()

        val encoded = Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)

        if (encoded.length > 5_500_000) {
            throw Exception("This photo is too large. Choose a smaller one.")
        }

        "data:image/jpeg;base64,$encoded"
    }

    // ---------------------------------------------------------
    // FENN CODE
    // Separate endpoints and separate conversation history.
    // Guest requests do not save conversations to the database.
    // ---------------------------------------------------------

    suspend fun askCode(
        question: String,
        conversationId: String,
        previousMessages: List<ChatMessage> = emptyList()
    ): AIReply {

        val body = JSONObject().apply {
            put("question", question)
            put("conversationId", conversationId)

            if (isGuest()) {
                put(
                    "messages",
                    messagesToJson(previousMessages, question)
                )
            }
        }

        val result = if (isGuest()) {
            request(
                path = "/guest/code/chat",
                method = "POST",
                body = body
            )
        } else {
            request(
                path = "/code/chat",
                method = "POST",
                body = body,
                token = requireGoogleToken()
            )
        }

        if (result.first !in 200..299) {
            throw Exception(
                errorMessage(
                    result.second,
                    "Fenn Code request failed.",
                    result.first
                )
            )
        }

        val data = JSONObject(result.second)

        return AIReply(
            answer = data.getString("answer"),
            conversationId = data.getString("conversationId")
        )
    }

    suspend fun getCodeConversations(): List<SavedConversation> {
        if (isGuest()) return emptyList()

        val result = request(
            path = "/code/conversations",
            token = requireGoogleToken()
        )

        if (result.first !in 200..299) {
            throw Exception(
                errorMessage(
                    result.second,
                    "Could not load Fenn Code history.",
                    result.first
                )
            )
        }

        val array = JSONObject(result.second)
            .getJSONArray("conversations")

        return List(array.length()) { index ->
            val item = array.getJSONObject(index)

            SavedConversation(
                id = item.getString("id"),
                title = item.optString("title", "New code chat"),
                createdAt = item.optString("created_at", "")
            )
        }
    }

    suspend fun getCodeConversation(id: String): LoadedConversation {
        val encodedId = URLEncoder.encode(id, "UTF-8")

        val result = request(
            path = "/code/conversations/$encodedId",
            token = requireGoogleToken()
        )

        if (result.first !in 200..299) {
            throw Exception(
                errorMessage(
                    result.second,
                    "Could not open Fenn Code conversation.",
                    result.first
                )
            )
        }

        val data = JSONObject(result.second)
        val conversation = data.getJSONObject("conversation")
        val array = data.getJSONArray("messages")

        val messages = mutableListOf<ChatMessage>()

        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)

            messages.add(
                ChatMessage(
                    text = item.getString("content"),
                    isUser = item.getString("role") == "user"
                )
            )
        }

        return LoadedConversation(
            id = conversation.getString("id"),
            messages = messages
        )
    }

    suspend fun deleteCodeConversation(id: String) {
        val encodedId = URLEncoder.encode(id, "UTF-8")

        val result = request(
            path = "/code/conversations/$encodedId",
            method = "DELETE",
            token = requireGoogleToken()
        )

        if (result.first !in 200..299) {
            throw Exception(
                errorMessage(
                    result.second,
                    "Could not delete Fenn Code conversation.",
                    result.first
                )
            )
        }
    }

    // ---------------------------------------------------------
    // NORMAL CONVERSATION HISTORY
    // ---------------------------------------------------------

    suspend fun getConversations(): List<SavedConversation> {
        if (isGuest()) return emptyList()

        val result = request(
            path = "/conversations",
            token = requireGoogleToken()
        )

        if (result.first !in 200..299) {
            throw Exception(
                errorMessage(
                    result.second,
                    "Could not load chat history.",
                    result.first
                )
            )
        }

        val array = JSONObject(result.second)
            .getJSONArray("conversations")

        return List(array.length()) { index ->
            val item = array.getJSONObject(index)

            SavedConversation(
                id = item.getString("id"),
                title = item.optString("title", "New chat"),
                createdAt = item.optString("created_at", "")
            )
        }
    }

    suspend fun getConversation(id: String): LoadedConversation {
        val encodedId = URLEncoder.encode(id, "UTF-8")

        val result = request(
            path = "/conversations/$encodedId",
            token = requireGoogleToken()
        )

        if (result.first !in 200..299) {
            throw Exception(
                errorMessage(
                    result.second,
                    "Could not open conversation.",
                    result.first
                )
            )
        }

        val data = JSONObject(result.second)
        val conversation = data.getJSONObject("conversation")
        val array = data.getJSONArray("messages")

        val messages = mutableListOf<ChatMessage>()

        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)

            messages.add(
                ChatMessage(
                    text = item.getString("content"),
                    isUser = item.getString("role") == "user"
                )
            )
        }

        return LoadedConversation(
            id = conversation.getString("id"),
            messages = messages
        )
    }

    suspend fun deleteConversation(id: String) {
        val encodedId = URLEncoder.encode(id, "UTF-8")

        val result = request(
            path = "/conversations/$encodedId",
            method = "DELETE",
            token = requireGoogleToken()
        )

        if (result.first !in 200..299) {
            throw Exception(
                errorMessage(
                    result.second,
                    "Could not delete conversation.",
                    result.first
                )
            )
        }
    }

    // ---------------------------------------------------------
    // MEMORIES
    // ---------------------------------------------------------

    suspend fun getMemories(): List<String> {
        val result = request(
            path = "/memory",
            token = requireGoogleToken()
        )

        if (result.first !in 200..299) {
            throw Exception("Could not load memories.")
        }

        val array = JSONObject(result.second)
            .getJSONArray("memories")

        return List(array.length()) {
            array.getJSONObject(it).getString("content")
        }
    }

    suspend fun deleteMemories() {
        val result = request(
            path = "/memory",
            method = "DELETE",
            token = requireGoogleToken()
        )

        if (result.first !in 200..299) {
            throw Exception("Could not delete memories.")
        }
    }
}

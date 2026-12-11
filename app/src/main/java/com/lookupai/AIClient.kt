
package com.lookupai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

enum class LucidThinkingMode(
    val label: String,
    val symbol: String,
    val effort: String,
    val description: String
) {
    FAST("Fast", "ϟ", "low", "Quick responses"),
    MEDIUM("Medium", "◈", "medium", "Balanced reasoning"),
    HARD("Hard", "✧", "high", "Deeper reasoning");

    companion object {
        fun fromStored(value: String?): LucidThinkingMode =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

data class AIReply(
    val answer: String,
    val conversationId: String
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

data class LucidMemoryGraphNode(val id: String, val label: String, val category: String)
data class LucidMemoryGraphEdge(val source: String, val target: String, val relation: String)
data class LucidMemoryGraph(val nodes: List<LucidMemoryGraphNode>, val edges: List<LucidMemoryGraphEdge>)

data class LucidAccount(
    val email: String,
    val name: String,
    val picture: String
)



data class LucidRoomParticipant(val name: String, val online: Boolean, val me: Boolean)
data class LucidRoomMessage(
    val id: String,
    val sender: String,
    val content: String,
    val createdAt: Long,
    val type: String = "user",
    val replyToName: String? = null,
    val isMine: Boolean = false
)
data class LucidRoomSnapshot(val code: String, val expiresAt: Long, val participants: List<LucidRoomParticipant>, val messages: List<LucidRoomMessage>)
data class LucidRoomJoinResult(val participantKey: String, val snapshot: LucidRoomSnapshot)
data class LucidRoomSummary(val code: String, val createdAt: Long, val expiresAt: Long, val isCreator: Boolean)


object AIClient {

    private const val API_URL =
        "https://lookup-ai-backend.nkoerwers.workers.dev"

    private const val PREFS = "fenn_session"
    private const val TOKEN_KEY = "google_session_token"
    private const val GUEST_KEY = "guest_mode"
    private const val EMAIL_KEY = "account_email"
    private const val NAME_KEY = "account_name"
    private const val PICTURE_KEY = "account_picture"
    private const val THINKING_MODE_KEY = "thinking_mode"
    private const val WEB_SEARCH_KEY = "web_search_enabled"
    private const val MEMORY_ENABLED_KEY = "memory_enabled"
    private const val CUSTOM_INSTRUCTIONS_KEY = "custom_instructions"

    private lateinit var appContext: Context

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    private fun preferences() =
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isGuest(): Boolean =
        preferences().getBoolean(GUEST_KEY, false)

    fun getThinkingMode(): LucidThinkingMode =
        LucidThinkingMode.fromStored(preferences().getString(THINKING_MODE_KEY, LucidThinkingMode.MEDIUM.name))

    fun saveThinkingMode(mode: LucidThinkingMode) {
        preferences().edit().putString(THINKING_MODE_KEY, mode.name).apply()
    }

    fun getWebSearchEnabled(): Boolean = preferences().getBoolean(WEB_SEARCH_KEY, false)
    fun saveWebSearchEnabled(enabled: Boolean) {
        preferences().edit().putBoolean(WEB_SEARCH_KEY, enabled).apply()
    }

    fun isMemoryEnabled(): Boolean = preferences().getBoolean(MEMORY_ENABLED_KEY, true)
    fun setMemoryEnabled(enabled: Boolean) {
        preferences().edit().putBoolean(MEMORY_ENABLED_KEY, enabled).apply()
    }

    fun getCustomInstructions(): String = preferences().getString(CUSTOM_INSTRUCTIONS_KEY, "").orEmpty()
    fun saveCustomInstructions(value: String) {
        preferences().edit().putString(CUSTOM_INSTRUCTIONS_KEY, value.take(2000)).apply()
    }

    fun isSignedIn(): Boolean =
        !preferences().getString(TOKEN_KEY, null).isNullOrBlank()

    fun getAccount(): LucidAccount? {
        if (!isSignedIn()) return null

        val prefs = preferences()

        return LucidAccount(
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

    private suspend fun requestStream(
        path: String,
        body: JSONObject,
        token: String? = null,
        onDelta: (String) -> Unit
    ): JSONObject = withContext(Dispatchers.IO) {
        val connection = URL("$API_URL$path").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20000
            connection.readTimeout = 120000
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "text/event-stream")
            if (token != null) {
                connection.setRequestProperty("Authorization", "Bearer $token")
            }
            connection.doOutput = true
            connection.outputStream.use {
                it.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                val errorBody = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                throw Exception(errorMessage(errorBody, "AI request failed.", code))
            }

            var completed: JSONObject? = null
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.substringAfter("data:").trim()
                    if (payload.isBlank()) continue

                    val event = try {
                        JSONObject(payload)
                    } catch (_: Exception) {
                        continue
                    }

                    val error = event.optString("error")
                    if (error.isNotBlank()) throw Exception(error)

                    val delta = event.optString("delta")
                    if (delta.isNotEmpty()) onDelta(delta)

                    if (event.optBoolean("done")) {
                        completed = event
                        break
                    }
                }
            }

            completed ?: throw Exception("The response stream ended unexpectedly. Please try again.")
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

    suspend fun signInWithGoogle(idToken: String): LucidAccount {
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

        val account = LucidAccount(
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

    suspend fun generateImage(prompt: String): String {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) throw Exception("Describe the image you want Fenn to create.")
        if (cleanPrompt.length > 3000) throw Exception("Keep the image description under 3,000 characters.")

        val body = JSONObject().put("prompt", cleanPrompt)
        val result = request(
            path = "/images/generate",
            method = "POST",
            body = body,
            token = requireGoogleToken()
        )
        if (result.first !in 200..299) {
            throw Exception(errorMessage(result.second, "Image generation failed.", result.first))
        }
        val imageDataUrl = JSONObject(result.second).optString("imageDataUrl")
        if (!imageDataUrl.startsWith("data:image/")) {
            throw Exception("Fenn did not receive a valid generated image.")
        }
        return imageDataUrl
    }

    // ---------------------------------------------------------
    // NORMAL LUCID CHAT AND LUCID WEB
    // ---------------------------------------------------------

    private suspend fun encodeImage(uri: Uri): String = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver

        // Read once. Some photo-picker providers expose an asset descriptor
        // even when openInputStream() returns null.
        val photoBytes = try {
            resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: resolver.openAssetFileDescriptor(uri, "r")?.use { descriptor ->
                    descriptor.createInputStream().use { it.readBytes() }
                }
        } catch (error: SecurityException) {
            throw Exception("LUCID no longer has permission to read this photo. Please select it again.")
        } catch (error: Exception) {
            throw Exception("Could not read the selected photo. Please choose it again.")
        } ?: throw Exception("The photo picker did not provide readable image data. Please select the photo again.")

        if (photoBytes.isEmpty()) throw Exception("The selected photo is empty. Please choose another one.")
        if (photoBytes.size > 25 * 1024 * 1024) {
            throw Exception("This photo is too large to process. Choose a smaller image.")
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(photoBytes, 0, photoBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw Exception("This file is not a readable image. Choose a JPG, PNG, or WebP photo.")
        }

        val options = BitmapFactory.Options()
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 1440 || bounds.outHeight / sampleSize > 1440) {
            sampleSize *= 2
        }
        options.inSampleSize = sampleSize
        val bitmap = BitmapFactory.decodeByteArray(photoBytes, 0, photoBytes.size, options)
            ?: throw Exception("Android could not decode this photo. Please choose another image.")

        try {
            val output = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 78, output)
            if (output.size() > 4 * 1024 * 1024) {
                output.reset()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 60, output)
            }
            if (output.size() > 4 * 1024 * 1024) {
                throw Exception("This photo is too large after compression. Choose a smaller image.")
            }
            "data:image/jpeg;base64," + Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun ask(
        question: String,
        conversationId: String,
        previousMessages: List<ChatMessage> = emptyList(),
        webSearch: Boolean = false,
        thinkingMode: LucidThinkingMode = getThinkingMode(),
        imageUri: Uri? = null,
        onDelta: ((String) -> Unit)? = null
    ): AIReply {
        if (imageUri != null && (isGuest() || !isSignedIn())) {
            throw Exception("Photo recognition is available only with a Google account.")
        }

        val body = JSONObject().apply {
            put("question", question)
            put("conversationId", conversationId)
            put("webSearch", webSearch)
            put("thinkingMode", thinkingMode.effort)
            put("memoryEnabled", isMemoryEnabled())
            put("customInstructions", getCustomInstructions())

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

        if (onDelta != null) {
            body.put("stream", true)
            val streamed = if (isGuest()) {
                requestStream("/guest/chat", body, onDelta = onDelta)
            } else {
                requestStream("/chat", body, token = requireGoogleToken(), onDelta = onDelta)
            }
            return AIReply(
                answer = streamed.getString("answer"),
                conversationId = streamed.getString("conversationId")
            )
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
            conversationId = data.getString("conversationId")
        )
    }

    // ---------------------------------------------------------
    // LUCID CODE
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
                    "LUCID Code request failed.",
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
                    "Could not load LUCID Code history.",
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
                    "Could not open LUCID Code conversation.",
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
                    "Could not delete LUCID Code conversation.",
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
            throw Exception("Could not load chat history.")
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
            throw Exception("Could not open conversation.")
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
            throw Exception("Could not delete conversation.")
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

    suspend fun getMemoryGraph(): LucidMemoryGraph {
        val result = request("/memory/graph", token = requireGoogleToken())
        if (result.first !in 200..299) {
            throw Exception(errorMessage(result.second, "Could not load your private memory graph.", result.first))
        }
        val data = JSONObject(result.second)
        val nodeArray = data.optJSONArray("nodes") ?: JSONArray()
        val edgeArray = data.optJSONArray("edges") ?: JSONArray()
        val nodes = List(nodeArray.length()) { index ->
            val item = nodeArray.getJSONObject(index)
            LucidMemoryGraphNode(
                id = item.getString("id"),
                label = item.getString("label"),
                category = item.optString("category", "general")
            )
        }
        val edges = List(edgeArray.length()) { index ->
            val item = edgeArray.getJSONObject(index)
            LucidMemoryGraphEdge(
                source = item.getString("source"),
                target = item.getString("target"),
                relation = item.optString("relation", "related")
            )
        }
        return LucidMemoryGraph(nodes, edges)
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

    // LUCID ROOM API
    private const val ROOM_PARTICIPANT_KEY = "room_participant_key"
    private const val ACTIVE_ROOM_CODE_KEY = "active_room_code"

    fun saveActiveRoomCode(code: String) {
        preferences().edit().putString(ACTIVE_ROOM_CODE_KEY, code.uppercase()).apply()
    }

    fun getActiveRoomCode(): String? =
        preferences().getString(ACTIVE_ROOM_CODE_KEY, null)

    fun clearActiveRoomCode() {
        preferences().edit().remove(ACTIVE_ROOM_CODE_KEY).apply()
    }

    private fun roomParticipantKey(): String {
        val prefs = preferences()
        val existing = prefs.getString(ROOM_PARTICIPANT_KEY, null)
        if (!existing.isNullOrBlank()) return existing
        val created = java.util.UUID.randomUUID().toString()
        prefs.edit().putString(ROOM_PARTICIPANT_KEY, created).apply()
        return created
    }

    private fun roomDisplayName(): String =
        getAccount()?.name?.takeIf { it.isNotBlank() } ?: "Guest"

    private fun parseRoomSnapshot(value: JSONObject): LucidRoomSnapshot {
        val room = value.getJSONObject("room")
        val people = value.optJSONArray("participants") ?: JSONArray()
        val messages = value.optJSONArray("messages") ?: JSONArray()
        return LucidRoomSnapshot(
            code = room.getString("code"),
            expiresAt = room.optLong("expiresAt", 0L),
            participants = List(people.length()) { i ->
                val item = people.getJSONObject(i)
                LucidRoomParticipant(item.optString("name", "Guest"), item.optBoolean("online"), item.optBoolean("me"))
            },
            messages = List(messages.length()) { i ->
                val item = messages.getJSONObject(i)
                LucidRoomMessage(
                    id = item.optString("id", i.toString()),
                    sender = item.optString("sender", "Guest"),
                    content = item.optString("content", ""),
                    createdAt = item.optLong("createdAt"),
                    type = item.optString("type", "user"),
                    replyToName = item.optString("replyToName").takeIf { it.isNotBlank() && it != "null" },
                    isMine = item.optBoolean("isMine", false)
                )
            }
        )
    }

    suspend fun listRooms(): List<LucidRoomSummary> {
        val token = preferences().getString(TOKEN_KEY, null)
        val result = request(
            "/rooms?participantKey=" + roomParticipantKey(),
            token = token
        )
        if (result.first !in 200..299) {
            throw Exception(errorMessage(result.second, "Could not load rooms.", result.first))
        }

        val data = JSONObject(result.second)
        val rooms = data.optJSONArray("rooms") ?: JSONArray()
        return List(rooms.length()) { index ->
            val item = rooms.getJSONObject(index)
            LucidRoomSummary(
                code = item.optString("code"),
                createdAt = item.optLong("createdAt"),
                expiresAt = item.optLong("expiresAt"),
                isCreator = item.optBoolean("isCreator")
            )
        }
    }

    suspend fun createRoom(): LucidRoomJoinResult {
        val body = JSONObject().put("participantKey", roomParticipantKey()).put("displayName", roomDisplayName())
        val result = request("/rooms/create", "POST", body, requireGoogleToken())
        if (result.first !in 200..299) throw Exception(errorMessage(result.second, "Could not create room.", result.first))
        val data = JSONObject(result.second)
        return LucidRoomJoinResult(data.getString("participantKey"), parseRoomSnapshot(data.getJSONObject("snapshot")))
    }

    suspend fun joinRoom(code: String): LucidRoomJoinResult {
        val body = JSONObject().put("participantKey", roomParticipantKey()).put("displayName", roomDisplayName())
        val result = request("/rooms/" + code.uppercase() + "/join", "POST", body)
        if (result.first !in 200..299) throw Exception(errorMessage(result.second, "Could not join room.", result.first))
        val data = JSONObject(result.second)
        return LucidRoomJoinResult(data.getString("participantKey"), parseRoomSnapshot(data.getJSONObject("snapshot")))
    }

    suspend fun getRoom(code: String): LucidRoomSnapshot {
        val result = request("/rooms/" + code + "?participantKey=" + roomParticipantKey())
        if (result.first !in 200..299) throw Exception(errorMessage(result.second, "Could not refresh room.", result.first))
        return parseRoomSnapshot(JSONObject(result.second))
    }

    suspend fun sendRoomMessage(
        code: String,
        content: String,
        thinkingMode: LucidThinkingMode = getThinkingMode()
    ) {
        val body = JSONObject()
            .put("content", content)
            .put("thinkingMode", thinkingMode.effort)
        val result = request("/rooms/" + code + "/messages?participantKey=" + roomParticipantKey(), "POST", body)
        if (result.first !in 200..299) throw Exception(errorMessage(result.second, "Could not send message.", result.first))
    }

    suspend fun heartbeatRoom(code: String) {
        val result = request("/rooms/" + code + "/heartbeat?participantKey=" + roomParticipantKey(), "POST", JSONObject())
        if (result.first !in 200..299) throw Exception(errorMessage(result.second, "Room connection lost.", result.first))
    }

    suspend fun leaveRoom(code: String) {
        request("/rooms/" + code + "/leave?participantKey=" + roomParticipantKey(), "POST", JSONObject())
    }


}


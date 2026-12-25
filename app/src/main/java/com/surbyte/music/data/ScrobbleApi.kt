package com.surbyte.music.data

import com.surbyte.music.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Optional ListenBrainz scrobbling client (free & open source).
 */
object ScrobbleApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun submitNowPlaying(track: Track, token: String) = withContext(Dispatchers.IO) {
        if (token.isBlank()) return@withContext
        submitPayload(token.trim(), "playing_now", track, includeTimestamp = false)
    }

    suspend fun submitListen(track: Track, token: String) = withContext(Dispatchers.IO) {
        if (token.isBlank()) return@withContext
        submitPayload(token.trim(), "single", track, includeTimestamp = true)
    }

    private fun submitPayload(
        token: String,
        listenType: String,
        track: Track,
        includeTimestamp: Boolean,
    ) {
        try {
            val meta = JSONObject()
                .put("artist_name", track.artist)
                .put("track_name", track.title)
            val entry = JSONObject().put("track_metadata", meta)
            if (includeTimestamp) {
                entry.put("listened_at", System.currentTimeMillis() / 1000L)
            }
            val bodyJson = JSONObject()
                .put("listen_type", listenType)
                .put("payload", JSONArray().put(entry))
                .toString()

            val req = Request.Builder()
                .url("https://api.listenbrainz.org/1/submit-listens")
                .header("Authorization", "Token $token")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().close()
        } catch (_: Exception) {
        }
    }
}

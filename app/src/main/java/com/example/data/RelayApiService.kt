package com.example.data

import com.example.model.RelayHealth
import com.example.model.StreamPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URI

/**
 * Communicates with a user's free self-hosted FFmpeg Relay server (e.g., running on a local PC,
 * Raspberry Pi, or Oracle Cloud Always-Free ARM VM).
 * Never uses paid cloud infrastructure or logs RTMP stream keys.
 */
class RelayApiService {

    fun validateRelayUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a self-hosted FFmpeg relay URL first."))
        }
        val uri = runCatching { URI(trimmed) }.getOrElse {
            return Result.failure(IllegalArgumentException("Invalid relay URL format."))
        }
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase()
        if (scheme != "https" && scheme != "http") {
            return Result.failure(IllegalArgumentException("Relay URL must start with https:// or http://."))
        }
        if (host.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Relay URL is missing a hostname or IP."))
        }
        if (scheme == "http" && !isLoopbackHost(host)) {
            return Result.failure(
                IllegalArgumentException(
                    "Remote relays must use https:// (use Cloudflare Tunnel or Caddy). Plain http:// is restricted to localhost / 10.0.2.2."
                )
            )
        }
        return Result.success(trimmed)
    }

    private fun isLoopbackHost(host: String): Boolean {
        return host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
    }

    suspend fun checkHealth(rawUrl: String): RelayHealth = withContext(Dispatchers.IO) {
        val validated = validateRelayUrl(rawUrl).getOrElse { error ->
            return@withContext RelayHealth(
                isChecked = true,
                isReachable = false,
                ffmpegAvailable = false,
                statusMessage = error.message ?: "Invalid relay URL"
            )
        }

        runCatching {
            val request = Request.Builder()
                .url("$validated/health")
                .get()
                .build()
            NetworkClients.okHttpClient.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@runCatching RelayHealth(
                        isChecked = true,
                        isReachable = false,
                        ffmpegAvailable = false,
                        statusMessage = "Relay responded HTTP ${response.code}"
                    )
                }
                val json = runCatching { JSONObject(bodyText) }.getOrNull()
                val ffmpegOk = json?.optBoolean("ffmpeg", true) ?: true
                RelayHealth(
                    isChecked = true,
                    isReachable = true,
                    ffmpegAvailable = ffmpegOk,
                    statusMessage = if (ffmpegOk) {
                        "Relay online • FFmpeg ready for 24/7 loop"
                    } else {
                        "Relay reachable, but FFmpeg binary missing"
                    }
                )
            }
        }.getOrElse { err ->
            RelayHealth(
                isChecked = true,
                isReachable = false,
                ffmpegAvailable = false,
                statusMessage = "Unreachable: ${err.localizedMessage ?: "connection failed"}"
            )
        }
    }

    suspend fun startLoopStream(
        rawUrl: String,
        ingestionAddress: String,
        streamKey: String,
        videoName: String,
        autoLoop: Boolean,
        preset: StreamPreset
    ): Result<String> = withContext(Dispatchers.IO) {
        val validated = validateRelayUrl(rawUrl).getOrElse { return@withContext Result.failure(it) }
        val payload = JSONObject().apply {
            put("rtmpUrl", ingestionAddress)
            put("streamKey", streamKey)
            put("videoName", videoName)
            put("autoLoop", autoLoop)
            put("resolution", preset.resolution)
            put("bitrateKbps", preset.bitrateKbps)
            put("fps", preset.fps)
        }.toString()

        runCatching {
            val request = Request.Builder()
                .url("$validated/stream/start")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()
            NetworkClients.okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Relay failed to start FFmpeg loop (HTTP ${response.code})")
                }
                "FFmpeg loop stream started on relay"
            }
        }
    }

    suspend fun stopLoopStream(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        val validated = validateRelayUrl(rawUrl).getOrElse { return@withContext Result.failure(it) }
        runCatching {
            val request = Request.Builder()
                .url("$validated/stream/stop")
                .post("{}".toRequestBody("application/json".toMediaType()))
                .build()
            NetworkClients.okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Relay stop returned HTTP ${response.code}")
                }
                "FFmpeg relay stopped"
            }
        }
    }
}

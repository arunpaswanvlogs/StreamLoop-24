package com.example.model

import com.squareup.moshi.JsonClass

enum class StudioTab(val label: String) {
    DASHBOARD("Dashboard"),
    VIDEOS("Videos"),
    YOUTUBE("YouTube"),
    SETTINGS("Settings")
}

enum class StreamStatus(val label: String) {
    OFFLINE("OFFLINE"),
    LOCAL_LOOP_TEST("LOCAL TEST"),
    CONNECTING("CONNECTING"),
    LIVE_ON_YOUTUBE("LIVE")
}

enum class PrivacyStatus(val apiValue: String, val displayName: String) {
    PUBLIC("public", "Public"),
    UNLISTED("unlisted", "Unlisted"),
    PRIVATE("private", "Private")
}

enum class StreamPreset(val label: String, val resolution: String, val bitrateKbps: Int, val fps: Int) {
    FHD_60("1080p • 60 FPS", "1920x1080", 6000, 60),
    FHD_30("1080p • 30 FPS", "1920x1080", 4500, 30),
    HD_60("720p • 60 FPS", "1280x720", 3500, 60),
    HD_30("720p • 30 FPS", "1280x720", 2500, 30)
}

@JsonClass(generateAdapter = true)
data class VideoAsset(
    val id: String,
    val uriString: String,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val resolution: String,
    val mimeType: String,
    val addedAtEpochMs: Long
)

@JsonClass(generateAdapter = true)
data class YouTubeChannel(
    val id: String,
    val title: String,
    val customUrl: String,
    val thumbnailUrl: String,
    val subscriberCount: String
)

@JsonClass(generateAdapter = true)
data class StreamSettings(
    val title: String = "24/7 Chill Gaming Highlights & Loop",
    val description: String = "Continuous gaming gameplay stream powered by GameLoop Live.",
    val gameCategory: String = "Action & FPS",
    val privacyStatus: PrivacyStatus = PrivacyStatus.UNLISTED,
    val thumbnailUriString: String? = null,
    val autoLoop: Boolean = true,
    val preset: StreamPreset = StreamPreset.FHD_60
)

data class BroadcastSession(
    val broadcastId: String,
    val streamId: String,
    val ingestionAddress: String,
    val maskedStreamKey: String,
    val lifecycleStatus: String,
    val watchUrl: String
)

data class RelayHealth(
    val isChecked: Boolean = false,
    val isReachable: Boolean = false,
    val ffmpegAvailable: Boolean = false,
    val statusMessage: String = "No external FFmpeg relay configured"
)

data class GameLoopUiState(
    val currentTab: StudioTab = StudioTab.DASHBOARD,
    val streamStatus: StreamStatus = StreamStatus.OFFLINE,
    val videos: List<VideoAsset> = emptyList(),
    val selectedVideoId: String? = null,
    val isPreviewPlaying: Boolean = false,
    val loopCount: Int = 0,
    val uptimeSeconds: Long = 0L,
    val settings: StreamSettings = StreamSettings(),
    val oauthClientId: String = "",
    val isYouTubeConnected: Boolean = false,
    val channels: List<YouTubeChannel> = emptyList(),
    val selectedChannelId: String? = null,
    val relayServerUrl: String = "",
    val relayHealth: RelayHealth = RelayHealth(),
    val activeBroadcast: BroadcastSession? = null,
    val isBusy: Boolean = false,
    val statusBannerMessage: String? = null,
    val errorMessage: String? = null,
    val showHostingGuideDialog: Boolean = false,
    val showAuthCodeDialog: Boolean = false,
    val thumbnailUploadedForBroadcast: Boolean = false
) {
    val selectedVideo: VideoAsset?
        get() = videos.firstOrNull { it.id == selectedVideoId } ?: videos.firstOrNull()

    val selectedChannel: YouTubeChannel?
        get() = channels.firstOrNull { it.id == selectedChannelId } ?: channels.firstOrNull()
}

package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.BuildConfig
import com.example.data.BroadcastContentDetailsRequest
import com.example.data.BroadcastSnippetRequest
import com.example.data.BroadcastStatusRequest
import com.example.data.LiveBroadcastInsertRequest
import com.example.data.LiveStreamInsertRequest
import com.example.data.NetworkClients
import com.example.data.RelayApiService
import com.example.data.StreamCdnRequest
import com.example.data.StreamSnippetRequest
import com.example.data.StudioPreferencesRepository
import com.example.data.VideoMetadataExtractor
import com.example.data.VideoSnippetPayload
import com.example.data.VideoSnippetUpdateRequest
import com.example.data.YouTubeOAuthManager
import com.example.model.BroadcastSession
import com.example.model.GameLoopUiState
import com.example.model.PrivacyStatus
import com.example.model.StreamPreset
import com.example.model.StreamSettings
import com.example.model.StreamStatus
import com.example.model.StudioTab
import com.example.model.VideoAsset
import com.example.model.YouTubeChannel
import com.example.security.SecureTokenVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class GameLoopViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val tokenVault = SecureTokenVault(appContext)
    private val prefsRepo = StudioPreferencesRepository(appContext)
    private val relayApi = RelayApiService()
    private val oauthManager = YouTubeOAuthManager(appContext, tokenVault)

    private val _uiState = MutableStateFlow(GameLoopUiState())
    val uiState: StateFlow<GameLoopUiState> = _uiState.asStateFlow()

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext).build()
    private var loadedVideoUri: String? = null
    private var timerJob: Job? = null

    init {
        setupPlayerListener()
        observePersistedData()
        loadInitialAuthState()
    }

    private fun setupPlayerListener() {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPreviewPlaying = isPlaying) }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                    _uiState.update { state ->
                        state.copy(loopCount = state.loopCount + 1)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && _uiState.value.streamStatus == StreamStatus.LOCAL_LOOP_TEST) {
                    _uiState.update {
                        it.copy(
                            streamStatus = StreamStatus.OFFLINE,
                            statusBannerMessage = "Single-play preview completed (Auto Loop is OFF)."
                        )
                    }
                    stopUptimeTimer()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _uiState.update {
                    it.copy(
                        errorMessage = "Video preview error: ${error.localizedMessage ?: "unable to decode MP4"}",
                        isPreviewPlaying = false
                    )
                }
            }
        })
    }

    private fun observePersistedData() {
        viewModelScope.launch {
            prefsRepo.studioDataFlow.collect { persisted ->
                val resolvedSelectedId = persisted.selectedVideoId
                    ?.takeIf { id -> persisted.videos.any { it.id == id } }
                    ?: persisted.videos.firstOrNull()?.id

                val resolvedChannelId = persisted.selectedChannelId
                    ?.takeIf { id -> persisted.channels.any { it.id == id } }
                    ?: persisted.channels.firstOrNull()?.id

                _uiState.update { current ->
                    current.copy(
                        videos = persisted.videos,
                        selectedVideoId = resolvedSelectedId,
                        settings = persisted.settings,
                        channels = persisted.channels,
                        selectedChannelId = resolvedChannelId,
                        relayServerUrl = persisted.relayServerUrl
                    )
                }

                exoPlayer.repeatMode = if (persisted.settings.autoLoop) {
                    Player.REPEAT_MODE_ONE
                } else {
                    Player.REPEAT_MODE_OFF
                }

                val targetUri = persisted.videos.firstOrNull { it.id == resolvedSelectedId }?.uriString
                if (targetUri != null && targetUri != loadedVideoUri) {
                    loadVideoIntoPlayer(targetUri, autoPlay = false)
                }
            }
        }
    }

    private fun loadInitialAuthState() {
        val envClientId = runCatching {
            BuildConfig::class.java.getField("YOUTUBE_OAUTH_CLIENT_ID").get(null) as? String
        }.getOrNull().orEmpty()
        val savedClientId = tokenVault.getOAuthClientId()
            ?: envClientId.takeIf { it.isNotBlank() }
            ?: ""
        val hasToken = !tokenVault.getAccessToken().isNullOrBlank()
        _uiState.update {
            it.copy(
                oauthClientId = savedClientId,
                isYouTubeConnected = hasToken
            )
        }
        if (hasToken) {
            refreshChannels()
        }
    }

    private fun loadVideoIntoPlayer(uriString: String, autoPlay: Boolean) {
        loadedVideoUri = uriString
        exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
        exoPlayer.repeatMode = if (_uiState.value.settings.autoLoop) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_OFF
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = autoPlay
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun dismissMessages() {
        _uiState.update { it.copy(errorMessage = null, statusBannerMessage = null) }
    }

    fun setShowHostingGuide(show: Boolean) {
        _uiState.update { it.copy(showHostingGuideDialog = show) }
    }

    fun setShowAuthCodeDialog(show: Boolean) {
        _uiState.update { it.copy(showAuthCodeDialog = show) }
    }

    fun importVideoUri(uri: Uri, takePersistablePermission: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            if (takePersistablePermission) {
                runCatching {
                    appContext.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            VideoMetadataExtractor.extract(appContext, uri)
                .onSuccess { asset ->
                    val updated = listOf(asset) + _uiState.value.videos.filterNot { it.uriString == asset.uriString }
                    prefsRepo.saveVideos(updated, asset.id)
                    loadVideoIntoPlayer(asset.uriString, autoPlay = false)
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            loopCount = 0,
                            statusBannerMessage = "Loaded ${asset.displayName} (${VideoMetadataExtractor.formatDuration(asset.durationMs)})"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Could not read video metadata: ${err.localizedMessage ?: "unsupported file"}"
                        )
                    }
                }
        }
    }

    fun selectVideo(video: VideoAsset) {
        viewModelScope.launch {
            prefsRepo.saveSelectedVideoId(video.id)
            val shouldPlay = _uiState.value.streamStatus == StreamStatus.LOCAL_LOOP_TEST
            loadVideoIntoPlayer(video.uriString, autoPlay = shouldPlay)
            _uiState.update {
                it.copy(
                    loopCount = if (shouldPlay) 1 else 0,
                    statusBannerMessage = "Selected ${video.displayName} for loop playback."
                )
            }
        }
    }

    fun removeVideo(video: VideoAsset) {
        viewModelScope.launch {
            val remaining = _uiState.value.videos.filterNot { it.id == video.id }
            val nextSelected = if (_uiState.value.selectedVideoId == video.id) {
                remaining.firstOrNull()?.id
            } else {
                _uiState.value.selectedVideoId
            }
            prefsRepo.saveVideos(remaining, nextSelected)
            if (remaining.isEmpty()) {
                loadedVideoUri = null
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                if (_uiState.value.streamStatus == StreamStatus.LOCAL_LOOP_TEST) {
                    stopUptimeTimer()
                    _uiState.update { it.copy(streamStatus = StreamStatus.OFFLINE) }
                }
            }
        }
    }

    fun toggleAutoLoop(enabled: Boolean) {
        updateSettings { it.copy(autoLoop = enabled) }
        exoPlayer.repeatMode = if (enabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    fun togglePreviewPlayPause() {
        if (_uiState.value.selectedVideo == null) return
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.playbackState == Player.STATE_IDLE || exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.prepare()
            }
            exoPlayer.play()
        }
    }

    fun updateStreamTitle(title: String) {
        updateSettings { it.copy(title = title.take(100)) }
    }

    fun updateStreamDescription(description: String) {
        updateSettings { it.copy(description = description.take(2000)) }
    }

    fun updateGameCategory(category: String) {
        updateSettings { it.copy(gameCategory = category) }
    }

    fun updatePrivacyStatus(privacy: PrivacyStatus) {
        updateSettings { it.copy(privacyStatus = privacy) }
    }

    fun updateStreamPreset(preset: StreamPreset) {
        updateSettings { it.copy(preset = preset) }
    }

    fun setThumbnailUri(uri: Uri) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        updateSettings { it.copy(thumbnailUriString = uri.toString()) }
        _uiState.update {
            it.copy(
                thumbnailUploadedForBroadcast = false,
                statusBannerMessage = "Thumbnail selected. Ready to attach to your YouTube Live broadcast."
            )
        }
    }

    private fun updateSettings(transform: (StreamSettings) -> StreamSettings) {
        val next = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = next) }
        viewModelScope.launch {
            prefsRepo.saveSettings(next)
        }
    }

    fun updateOAuthClientId(clientId: String) {
        _uiState.update { it.copy(oauthClientId = clientId) }
        tokenVault.saveOAuthClientId(clientId)
    }

    fun launchGoogleOAuth() {
        val clientId = _uiState.value.oauthClientId
        oauthManager.launchOAuthConsent(clientId)
            .onSuccess {
                _uiState.update {
                    it.copy(
                        statusBannerMessage = "Complete Google consent in the browser. You will return here automatically."
                    )
                }
            }
            .onFailure { err ->
                _uiState.update {
                    it.copy(errorMessage = err.message ?: "Failed to launch Google OAuth.")
                }
            }
    }

    fun handleOAuthRedirect(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            oauthManager.handleRedirectUri(uri)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isYouTubeConnected = true,
                            isBusy = false,
                            statusBannerMessage = "Google OAuth connected. Fetching YouTube channels..."
                        )
                    }
                    refreshChannels()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "OAuth sign-in failed."
                        )
                    }
                }
        }
    }

    fun submitManualAuthCode(code: String) {
        if (code.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            oauthManager.exchangeCodeForTokens(code)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isYouTubeConnected = true,
                            isBusy = false,
                            showAuthCodeDialog = false,
                            statusBannerMessage = "Authorization code verified. Loading channels..."
                        )
                    }
                    refreshChannels()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Failed to exchange authorization code."
                        )
                    }
                }
        }
    }

    fun connectWithOAuthAccessToken(accessToken: String) {
        val clean = accessToken.trim()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Paste a valid OAuth access token.") }
            return
        }
        tokenVault.saveAccessToken(clean)
        _uiState.update {
            it.copy(
                isYouTubeConnected = true,
                showAuthCodeDialog = false,
                statusBannerMessage = "Access token encrypted in Android Keystore. Verifying channel..."
            )
        }
        refreshChannels()
    }

    fun disconnectYouTube() {
        viewModelScope.launch {
            tokenVault.clearAuthTokens()
            prefsRepo.saveChannels(emptyList(), null)
            _uiState.update {
                it.copy(
                    isYouTubeConnected = false,
                    channels = emptyList(),
                    selectedChannelId = null,
                    activeBroadcast = null,
                    statusBannerMessage = "Disconnected YouTube account and cleared encrypted tokens."
                )
            }
        }
    }

    fun refreshChannels() {
        val token = tokenVault.getAccessToken() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching {
                var response = NetworkClients.youTubeApi.getMyChannels("Bearer $token")
                if (response.code() == 401) {
                    val refreshed = oauthManager.refreshTokenIfPossible()
                    if (refreshed != null) {
                        response = NetworkClients.youTubeApi.getMyChannels("Bearer $refreshed")
                    }
                }
                if (!response.isSuccessful) {
                    val msg = response.errorBody()?.string().orEmpty()
                    error("YouTube API error (HTTP ${response.code()}): $msg")
                }
                val items = response.body()?.items.orEmpty()
                val mapped = items.map { item ->
                    val thumb = item.snippet?.thumbnails?.medium?.url
                        ?: item.snippet?.thumbnails?.default?.url
                        ?: ""
                    YouTubeChannel(
                        id = item.id,
                        title = item.snippet?.title?.ifBlank { "YouTube Channel" } ?: "YouTube Channel",
                        customUrl = item.snippet?.customUrl.orEmpty(),
                        thumbnailUrl = thumb,
                        subscriberCount = item.statistics?.subscriberCount ?: "Hidden"
                    )
                }
                val selectedId = _uiState.value.selectedChannelId
                    ?.takeIf { id -> mapped.any { it.id == id } }
                    ?: mapped.firstOrNull()?.id
                prefsRepo.saveChannels(mapped, selectedId)
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isYouTubeConnected = true,
                        statusBannerMessage = if (mapped.isEmpty()) {
                            "OAuth connected, but no YouTube channel was found on this account."
                        } else {
                            "Synced ${mapped.size} YouTube channel(s)."
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Failed to load YouTube channels."
                    )
                }
            }
        }
    }

    fun selectChannel(channel: YouTubeChannel) {
        viewModelScope.launch {
            prefsRepo.saveSelectedChannelId(channel.id)
            _uiState.update {
                it.copy(statusBannerMessage = "Active channel set to ${channel.title}.")
            }
        }
    }

    fun updateRelayServerUrl(url: String) {
        _uiState.update { it.copy(relayServerUrl = url) }
        viewModelScope.launch {
            prefsRepo.saveRelayServerUrl(url)
        }
    }

    fun checkRelayHealth() {
        val url = _uiState.value.relayServerUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val health = relayApi.checkHealth(url)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    relayHealth = health,
                    statusBannerMessage = if (health.isReachable) health.statusMessage else null,
                    errorMessage = if (!health.isReachable) health.statusMessage else null
                )
            }
        }
    }

    fun startLocalLoopTest() {
        val video = _uiState.value.selectedVideo
        if (video == null) {
            _uiState.update {
                it.copy(
                    errorMessage = "Upload or pick an MP4 gaming video first to test continuous loop playback.",
                    currentTab = StudioTab.VIDEOS
                )
            }
            return
        }
        if (_uiState.value.streamStatus == StreamStatus.LIVE_ON_YOUTUBE) {
            _uiState.update {
                it.copy(errorMessage = "Stop the active YouTube LIVE broadcast before switching to Local Test Mode.")
            }
            return
        }

        if (loadedVideoUri != video.uriString) {
            loadVideoIntoPlayer(video.uriString, autoPlay = true)
        } else {
            exoPlayer.repeatMode = if (_uiState.value.settings.autoLoop) {
                Player.REPEAT_MODE_ONE
            } else {
                Player.REPEAT_MODE_OFF
            }
            if (exoPlayer.playbackState == Player.STATE_IDLE || exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.prepare()
            }
            exoPlayer.play()
        }

        startUptimeTimer()
        _uiState.update {
            it.copy(
                streamStatus = StreamStatus.LOCAL_LOOP_TEST,
                loopCount = 1,
                uptimeSeconds = 0L,
                errorMessage = null,
                statusBannerMessage = "Local Mobile Testing Mode active — looping ${video.displayName} on-device."
            )
        }
    }

    fun startLiveStream() {
        val state = _uiState.value
        val video = state.selectedVideo
        if (video == null) {
            _uiState.update {
                it.copy(
                    errorMessage = "Select an MP4 gaming video in the Videos tab before going LIVE.",
                    currentTab = StudioTab.VIDEOS
                )
            }
            return
        }

        val token = tokenVault.getAccessToken()
        if (!state.isYouTubeConnected || token.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    errorMessage = "Connect your YouTube account with Google OAuth first, or use Local Loop Test Mode.",
                    currentTab = StudioTab.YOUTUBE
                )
            }
            return
        }

        val relayUrl = state.relayServerUrl.trim()
        if (relayUrl.isEmpty()) {
            _uiState.update {
                it.copy(
                    showHostingGuideDialog = true,
                    errorMessage = "No 24/7 FFmpeg RTMP relay is connected. Free cloud frontends cannot run persistent FFmpeg streaming — connect your free self-hosted relay or run Local Loop Test."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    streamStatus = StreamStatus.CONNECTING,
                    errorMessage = null
                )
            }

            val health = relayApi.checkHealth(relayUrl)
            _uiState.update { it.copy(relayHealth = health) }
            if (!health.isReachable || !health.ffmpegAvailable) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        streamStatus = StreamStatus.OFFLINE,
                        errorMessage = "${health.statusMessage}. Start your self-hosted FFmpeg relay or switch to Local Loop Test Mode."
                    )
                }
                return@launch
            }

            runCatching {
                val bearer = "Bearer $token"
                val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.format(Date(System.currentTimeMillis() + 5_000L))

                val settings = state.settings
                val fullDescription = buildString {
                    append(settings.description.trim())
                    append("\n\nCategory: ${settings.gameCategory}")
                    append("\nStreamed via GameLoop Live")
                }

                val broadcastResp = NetworkClients.youTubeApi.createBroadcast(
                    bearerToken = bearer,
                    body = LiveBroadcastInsertRequest(
                        snippet = BroadcastSnippetRequest(
                            title = settings.title.ifBlank { "GameLoop Live Gaming Stream" },
                            description = fullDescription,
                            scheduledStartTime = nowIso
                        ),
                        status = BroadcastStatusRequest(privacyStatus = settings.privacyStatus.apiValue)
                    )
                )
                if (!broadcastResp.isSuccessful || broadcastResp.body() == null) {
                    error("Broadcast creation failed (HTTP ${broadcastResp.code()}): ${broadcastResp.errorBody()?.string()}")
                }
                val broadcast = broadcastResp.body()!!

                val streamResp = NetworkClients.youTubeApi.createLiveStream(
                    bearerToken = bearer,
                    body = LiveStreamInsertRequest(
                        snippet = StreamSnippetRequest(title = "${settings.title.take(40)} RTMP"),
                        cdn = StreamCdnRequest(
                            frameRate = if (settings.preset.fps == 60) "60fps" else "30fps",
                            ingestionType = "rtmp",
                            resolution = if (settings.preset.resolution.startsWith("1920")) "1080p" else "720p"
                        )
                    )
                )
                if (!streamResp.isSuccessful || streamResp.body() == null) {
                    error("Live stream ingestion creation failed (HTTP ${streamResp.code()})")
                }
                val liveStream = streamResp.body()!!
                val ingestion = liveStream.cdn?.ingestionInfo
                val rtmpAddress = ingestion?.ingestionAddress ?: error("Missing YouTube RTMP ingestion URL")
                val streamKey = ingestion.streamName ?: error("Missing YouTube RTMP stream key")
                tokenVault.saveStreamKey(streamKey)

                val bindResp = NetworkClients.youTubeApi.bindBroadcast(
                    bearerToken = bearer,
                    broadcastId = broadcast.id,
                    streamId = liveStream.id
                )
                if (!bindResp.isSuccessful) {
                    error("Failed to bind broadcast to RTMP stream (HTTP ${bindResp.code()})")
                }

                // Tag Gaming Category (ID 20)
                NetworkClients.youTubeApi.updateVideoCategory(
                    bearerToken = bearer,
                    body = VideoSnippetUpdateRequest(
                        id = broadcast.id,
                        snippet = VideoSnippetPayload(
                            title = settings.title.ifBlank { "GameLoop Live Gaming Stream" },
                            description = fullDescription,
                            categoryId = "20"
                        )
                    )
                )

                // Upload thumbnail if selected
                settings.thumbnailUriString?.let { thumbUriStr ->
                    uploadThumbnailInternal(bearer, broadcast.id, Uri.parse(thumbUriStr))
                }

                val relayStart = relayApi.startLoopStream(
                    rawUrl = relayUrl,
                    ingestionAddress = rtmpAddress,
                    streamKey = streamKey,
                    videoName = video.displayName,
                    autoLoop = settings.autoLoop,
                    preset = settings.preset
                )
                if (relayStart.isFailure) {
                    error(relayStart.exceptionOrNull()?.message ?: "FFmpeg relay failed to start")
                }

                val session = BroadcastSession(
                    broadcastId = broadcast.id,
                    streamId = liveStream.id,
                    ingestionAddress = rtmpAddress,
                    maskedStreamKey = SecureTokenVault.maskSecret(streamKey),
                    lifecycleStatus = "live",
                    watchUrl = "https://youtube.com/watch?v=${broadcast.id}"
                )
                startUptimeTimer()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        streamStatus = StreamStatus.LIVE_ON_YOUTUBE,
                        activeBroadcast = session,
                        uptimeSeconds = 0L,
                        loopCount = 1,
                        statusBannerMessage = "YouTube Live Broadcast created & FFmpeg loop relay active!"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        streamStatus = StreamStatus.OFFLINE,
                        errorMessage = err.message ?: "Failed to start YouTube Live stream."
                    )
                }
            }
        }
    }

    fun stopStream() {
        val state = _uiState.value
        when (state.streamStatus) {
            StreamStatus.LOCAL_LOOP_TEST -> {
                exoPlayer.pause()
                stopUptimeTimer()
                _uiState.update {
                    it.copy(
                        streamStatus = StreamStatus.OFFLINE,
                        statusBannerMessage = "Local loop test stopped."
                    )
                }
            }

            StreamStatus.LIVE_ON_YOUTUBE, StreamStatus.CONNECTING -> {
                viewModelScope.launch {
                    _uiState.update { it.copy(isBusy = true) }
                    if (state.relayServerUrl.isNotBlank()) {
                        relayApi.stopLoopStream(state.relayServerUrl)
                    }
                    val token = tokenVault.getAccessToken()
                    val broadcastId = state.activeBroadcast?.broadcastId
                    if (!token.isNullOrBlank() && !broadcastId.isNullOrBlank()) {
                        runCatching {
                            NetworkClients.youTubeApi.transitionBroadcast(
                                bearerToken = "Bearer $token",
                                broadcastStatus = "complete",
                                broadcastId = broadcastId
                            )
                        }
                    }
                    stopUptimeTimer()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            streamStatus = StreamStatus.OFFLINE,
                            activeBroadcast = null,
                            statusBannerMessage = "Stream ended and YouTube broadcast transitioned to OFFLINE."
                        )
                    }
                }
            }

            StreamStatus.OFFLINE -> Unit
        }
    }

    fun uploadThumbnailToActiveBroadcast() {
        val state = _uiState.value
        val thumbStr = state.settings.thumbnailUriString
        val broadcastId = state.activeBroadcast?.broadcastId
        val token = tokenVault.getAccessToken()
        if (thumbStr.isNullOrBlank() || broadcastId.isNullOrBlank() || token.isNullOrBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Thumbnail will upload automatically when you start a YouTube LIVE broadcast.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = uploadThumbnailInternal("Bearer $token", broadcastId, Uri.parse(thumbStr))
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(
                        isBusy = false,
                        thumbnailUploadedForBroadcast = true,
                        statusBannerMessage = "Custom thumbnail uploaded to YouTube broadcast."
                    )
                } else {
                    it.copy(
                        isBusy = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Thumbnail upload failed."
                    )
                }
            }
        }
    }

    private suspend fun uploadThumbnailInternal(
        bearer: String,
        broadcastId: String,
        uri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val mimeType = appContext.contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Cannot read selected thumbnail image.")
            val body = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            val resp = NetworkClients.youTubeApi.uploadThumbnail(
                fullUploadUrl = "https://www.googleapis.com/upload/youtube/v3/thumbnails/set?videoId=$broadcastId",
                bearerToken = bearer,
                imageBody = body
            )
            if (!resp.isSuccessful) {
                error("Thumbnail upload HTTP ${resp.code()}")
            }
        }
    }

    private fun startUptimeTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(uptimeSeconds = it.uptimeSeconds + 1L) }
            }
        }
    }

    private fun stopUptimeTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopUptimeTimer()
        exoPlayer.release()
    }
}

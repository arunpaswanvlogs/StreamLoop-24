package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.StreamSettings
import com.example.model.VideoAsset
import com.example.model.YouTubeChannel
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore by preferencesDataStore(name = "gameloop_studio_prefs")

data class PersistedStudioData(
    val videos: List<VideoAsset> = emptyList(),
    val selectedVideoId: String? = null,
    val settings: StreamSettings = StreamSettings(),
    val channels: List<YouTubeChannel> = emptyList(),
    val selectedChannelId: String? = null,
    val relayServerUrl: String = ""
)

class StudioPreferencesRepository(private val context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val videoListType = Types.newParameterizedType(List::class.java, VideoAsset::class.java)
    private val videoListAdapter = moshi.adapter<List<VideoAsset>>(videoListType)

    private val channelListType = Types.newParameterizedType(List::class.java, YouTubeChannel::class.java)
    private val channelListAdapter = moshi.adapter<List<YouTubeChannel>>(channelListType)

    private val settingsAdapter = moshi.adapter(StreamSettings::class.java)

    val studioDataFlow: Flow<PersistedStudioData> = context.studioDataStore.data.map { prefs ->
        val videos = prefs[KEY_VIDEOS]?.let { runCatching { videoListAdapter.fromJson(it) }.getOrNull() }.orEmpty()
        val settings = prefs[KEY_SETTINGS]?.let { runCatching { settingsAdapter.fromJson(it) }.getOrNull() }
            ?: StreamSettings()
        val channels = prefs[KEY_CHANNELS]?.let { runCatching { channelListAdapter.fromJson(it) }.getOrNull() }.orEmpty()

        PersistedStudioData(
            videos = videos,
            selectedVideoId = prefs[KEY_SELECTED_VIDEO_ID],
            settings = settings,
            channels = channels,
            selectedChannelId = prefs[KEY_SELECTED_CHANNEL_ID],
            relayServerUrl = prefs[KEY_RELAY_URL].orEmpty()
        )
    }

    suspend fun saveVideos(videos: List<VideoAsset>, selectedVideoId: String?) {
        context.studioDataStore.edit { prefs ->
            prefs[KEY_VIDEOS] = videoListAdapter.toJson(videos)
            if (selectedVideoId != null) {
                prefs[KEY_SELECTED_VIDEO_ID] = selectedVideoId
            } else {
                prefs.remove(KEY_SELECTED_VIDEO_ID)
            }
        }
    }

    suspend fun saveSelectedVideoId(videoId: String?) {
        context.studioDataStore.edit { prefs ->
            if (videoId != null) {
                prefs[KEY_SELECTED_VIDEO_ID] = videoId
            } else {
                prefs.remove(KEY_SELECTED_VIDEO_ID)
            }
        }
    }

    suspend fun saveSettings(settings: StreamSettings) {
        context.studioDataStore.edit { prefs ->
            prefs[KEY_SETTINGS] = settingsAdapter.toJson(settings)
        }
    }

    suspend fun saveChannels(channels: List<YouTubeChannel>, selectedChannelId: String?) {
        context.studioDataStore.edit { prefs ->
            prefs[KEY_CHANNELS] = channelListAdapter.toJson(channels)
            if (selectedChannelId != null) {
                prefs[KEY_SELECTED_CHANNEL_ID] = selectedChannelId
            } else {
                prefs.remove(KEY_SELECTED_CHANNEL_ID)
            }
        }
    }

    suspend fun saveSelectedChannelId(channelId: String?) {
        context.studioDataStore.edit { prefs ->
            if (channelId != null) {
                prefs[KEY_SELECTED_CHANNEL_ID] = channelId
            } else {
                prefs.remove(KEY_SELECTED_CHANNEL_ID)
            }
        }
    }

    suspend fun saveRelayServerUrl(url: String) {
        context.studioDataStore.edit { prefs ->
            prefs[KEY_RELAY_URL] = url.trim()
        }
    }

    companion object {
        private val KEY_VIDEOS = stringPreferencesKey("videos_json")
        private val KEY_SELECTED_VIDEO_ID = stringPreferencesKey("selected_video_id")
        private val KEY_SETTINGS = stringPreferencesKey("stream_settings_json")
        private val KEY_CHANNELS = stringPreferencesKey("youtube_channels_json")
        private val KEY_SELECTED_CHANNEL_ID = stringPreferencesKey("selected_channel_id")
        private val KEY_RELAY_URL = stringPreferencesKey("relay_server_url")
    }
}

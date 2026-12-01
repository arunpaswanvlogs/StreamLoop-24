package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OAuthTokenResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "scope") val scope: String? = null,
    @Json(name = "token_type") val tokenType: String? = null
)

@JsonClass(generateAdapter = true)
data class ChannelListResponse(
    val items: List<ChannelItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChannelItem(
    val id: String,
    val snippet: ChannelSnippet? = null,
    val statistics: ChannelStatistics? = null
)

@JsonClass(generateAdapter = true)
data class ChannelSnippet(
    val title: String = "",
    val customUrl: String? = null,
    val thumbnails: ThumbnailSet? = null
)

@JsonClass(generateAdapter = true)
data class ThumbnailSet(
    val default: ThumbnailInfo? = null,
    val medium: ThumbnailInfo? = null,
    val high: ThumbnailInfo? = null
)

@JsonClass(generateAdapter = true)
data class ThumbnailInfo(
    val url: String = ""
)

@JsonClass(generateAdapter = true)
data class ChannelStatistics(
    val subscriberCount: String? = null
)

@JsonClass(generateAdapter = true)
data class LiveBroadcastInsertRequest(
    val snippet: BroadcastSnippetRequest,
    val status: BroadcastStatusRequest,
    val contentDetails: BroadcastContentDetailsRequest = BroadcastContentDetailsRequest()
)

@JsonClass(generateAdapter = true)
data class BroadcastSnippetRequest(
    val title: String,
    val description: String,
    val scheduledStartTime: String
)

@JsonClass(generateAdapter = true)
data class BroadcastStatusRequest(
    val privacyStatus: String,
    val selfDeclaredMadeForKids: Boolean = false
)

@JsonClass(generateAdapter = true)
data class BroadcastContentDetailsRequest(
    val enableAutoStart: Boolean = true,
    val enableAutoStop: Boolean = false,
    val enableDvr: Boolean = true
)

@JsonClass(generateAdapter = true)
data class LiveBroadcastResource(
    val id: String,
    val snippet: BroadcastSnippetResponse? = null,
    val status: BroadcastStatusResponse? = null
)

@JsonClass(generateAdapter = true)
data class BroadcastSnippetResponse(
    val title: String? = null,
    val description: String? = null
)

@JsonClass(generateAdapter = true)
data class BroadcastStatusResponse(
    val lifeCycleStatus: String? = null,
    val privacyStatus: String? = null
)

@JsonClass(generateAdapter = true)
data class LiveBroadcastListResponse(
    val items: List<LiveBroadcastResource> = emptyList()
)

@JsonClass(generateAdapter = true)
data class LiveStreamInsertRequest(
    val snippet: StreamSnippetRequest,
    val cdn: StreamCdnRequest
)

@JsonClass(generateAdapter = true)
data class StreamSnippetRequest(
    val title: String
)

@JsonClass(generateAdapter = true)
data class StreamCdnRequest(
    val frameRate: String = "60fps",
    val ingestionType: String = "rtmp",
    val resolution: String = "1080p"
)

@JsonClass(generateAdapter = true)
data class LiveStreamResource(
    val id: String,
    val cdn: StreamCdnResponse? = null
)

@JsonClass(generateAdapter = true)
data class StreamCdnResponse(
    val ingestionInfo: IngestionInfo? = null
)

@JsonClass(generateAdapter = true)
data class IngestionInfo(
    val streamName: String? = null,
    val ingestionAddress: String? = null
)

@JsonClass(generateAdapter = true)
data class VideoSnippetUpdateRequest(
    val id: String,
    val snippet: VideoSnippetPayload
)

@JsonClass(generateAdapter = true)
data class VideoSnippetPayload(
    val title: String,
    val description: String,
    val categoryId: String = "20" // YouTube category 20 = Gaming
)

interface GoogleOAuthApi {
    @FormUrlEncoded
    @POST("token")
    suspend fun exchangeAuthCode(
        @Field("client_id") clientId: String,
        @Field("code") code: String,
        @Field("code_verifier") codeVerifier: String,
        @Field("redirect_uri") redirectUri: String,
        @Field("grant_type") grantType: String = "authorization_code"
    ): Response<OAuthTokenResponse>

    @FormUrlEncoded
    @POST("token")
    suspend fun refreshAccessToken(
        @Field("client_id") clientId: String,
        @Field("refresh_token") refreshToken: String,
        @Field("grant_type") grantType: String = "refresh_token"
    ): Response<OAuthTokenResponse>
}

interface YouTubeApiService {
    @GET("youtube/v3/channels")
    suspend fun getMyChannels(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "snippet,statistics",
        @Query("mine") mine: Boolean = true
    ): Response<ChannelListResponse>

    @POST("youtube/v3/liveBroadcasts")
    suspend fun createBroadcast(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "snippet,status,contentDetails",
        @Body body: LiveBroadcastInsertRequest
    ): Response<LiveBroadcastResource>

    @POST("youtube/v3/liveStreams")
    suspend fun createLiveStream(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "snippet,cdn",
        @Body body: LiveStreamInsertRequest
    ): Response<LiveStreamResource>

    @POST("youtube/v3/liveBroadcasts/bind")
    suspend fun bindBroadcast(
        @Header("Authorization") bearerToken: String,
        @Query("id") broadcastId: String,
        @Query("streamId") streamId: String,
        @Query("part") part: String = "id,snippet,status"
    ): Response<LiveBroadcastResource>

    @POST("youtube/v3/liveBroadcasts/transition")
    suspend fun transitionBroadcast(
        @Header("Authorization") bearerToken: String,
        @Query("broadcastStatus") broadcastStatus: String,
        @Query("id") broadcastId: String,
        @Query("part") part: String = "id,status"
    ): Response<LiveBroadcastResource>

    @GET("youtube/v3/liveBroadcasts")
    suspend fun getBroadcastStatus(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "status,snippet",
        @Query("id") broadcastId: String
    ): Response<LiveBroadcastListResponse>

    @PUT("youtube/v3/videos")
    suspend fun updateVideoCategory(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "snippet",
        @Body body: VideoSnippetUpdateRequest
    ): Response<Unit>

    @POST
    suspend fun uploadThumbnail(
        @Url fullUploadUrl: String,
        @Header("Authorization") bearerToken: String,
        @Body imageBody: RequestBody
    ): Response<Unit>
}

object NetworkClients {
    val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
            redactHeader("Cookie")
        }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    val googleOAuthApi: GoogleOAuthApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://oauth2.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GoogleOAuthApi::class.java)
    }

    val youTubeApi: YouTubeApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(YouTubeApiService::class.java)
    }
}

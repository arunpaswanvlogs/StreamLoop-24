package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import com.example.R
import com.example.data.VideoMetadataExtractor
import com.example.model.GameLoopUiState
import com.example.model.StreamStatus
import com.example.model.StudioTab
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionCard
import com.example.ui.components.VideoPlayerStage
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DashboardScreen(
    state: GameLoopUiState,
    exoPlayer: ExoPlayer,
    onTogglePreviewPlayPause: () -> Unit,
    onToggleAutoLoop: (Boolean) -> Unit,
    onStartLive: () -> Unit,
    onStopStream: () -> Unit,
    onStartLocalTest: () -> Unit,
    onNavigateToTab: (StudioTab) -> Unit,
    onOpenHostingGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isStreamingOrTesting = state.streamStatus != StreamStatus.OFFLINE

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Broadcast Header Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(ElevatedCardSurface)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_studio_hero),
                contentDescription = "GameLoop Live studio backdrop",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ObsidianBlack.copy(alpha = 0.45f),
                                ObsidianBlack.copy(alpha = 0.90f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GAMELOOP LIVE",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = state.selectedChannel?.let { "Channel: ${it.title}" }
                                ?: "24/7 Gaming Loop Broadcast Deck",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        status = state.streamStatus,
                        modifier = Modifier.testTag("stream_status_pill")
                    )
                }

                Text(
                    text = state.settings.title.ifBlank { "Untitled Gaming Stream" },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Honest Free Hosting Limitation & Local Mobile Testing Notice
        if (state.relayServerUrl.isBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AmberNotice.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, AmberNotice.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Free hosting info",
                        tint = AmberNotice
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Free 24/7 Hosting Notice",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "No paid server is used. Use Local Loop Test on-device or link a free self-hosted FFmpeg relay for 24/7 YouTube RTMP.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    TextButton(
                        onClick = onOpenHostingGuide,
                        modifier = Modifier.testTag("dashboard_hosting_guide_button")
                    ) {
                        Text("Guide", color = ElectricBlue)
                    }
                }
            }
        }

        // Video Playback Preview Stage
        VideoPlayerStage(
            exoPlayer = exoPlayer,
            selectedVideo = state.selectedVideo,
            isPlaying = state.isPreviewPlaying,
            autoLoop = state.settings.autoLoop,
            loopCount = state.loopCount,
            onTogglePlayPause = onTogglePreviewPlayPause,
            onPickVideoClick = { onNavigateToTab(StudioTab.VIDEOS) }
        )

        // Primary Broadcast Controls Card
        StudioSectionCard(
            borderColor = if (state.streamStatus == StreamStatus.LIVE_ON_YOUTUBE) {
                LiveCrimson.copy(alpha = 0.7f)
            } else {
                BorderGlow
            }
        ) {
            Text(
                text = "Broadcast Controls",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeonGradientButton(
                    text = "Start LIVE",
                    icon = Icons.Filled.Sensors,
                    onClick = onStartLive,
                    enabled = !state.isBusy && state.streamStatus != StreamStatus.LIVE_ON_YOUTUBE,
                    testTag = "start_live_button",
                    modifier = Modifier.weight(1f)
                )

                NeonGradientButton(
                    text = "Stop LIVE",
                    icon = Icons.Filled.Stop,
                    onClick = onStopStream,
                    enabled = !state.isBusy && isStreamingOrTesting,
                    isDestructive = true,
                    testTag = "stop_live_button",
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedButton(
                onClick = {
                    if (state.streamStatus == StreamStatus.LOCAL_LOOP_TEST) {
                        onStopStream()
                    } else {
                        onStartLocalTest()
                    }
                },
                enabled = !state.isBusy && state.streamStatus != StreamStatus.LIVE_ON_YOUTUBE,
                border = BorderStroke(
                    1.dp,
                    if (state.streamStatus == StreamStatus.LOCAL_LOOP_TEST) ElectricBlue else NeonPurple.copy(alpha = 0.7f)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("local_test_button")
            ) {
                Icon(
                    imageVector = if (state.streamStatus == StreamStatus.LOCAL_LOOP_TEST) {
                        Icons.Filled.Stop
                    } else {
                        Icons.Filled.PlayArrow
                    },
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.streamStatus == StreamStatus.LOCAL_LOOP_TEST) {
                        "Stop Local Loop Test"
                    } else {
                        "Run Local Mobile Loop Test"
                    },
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // Auto Loop ON/OFF Toggle Row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ElevatedCardSurface,
                border = BorderStroke(1.dp, BorderGlow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Loop,
                            contentDescription = "Auto Loop",
                            tint = if (state.settings.autoLoop) NeonPurple else TextSecondary
                        )
                        Column {
                            Text(
                                text = "Auto Loop (24/7 Repeat)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (state.settings.autoLoop) {
                                    "ON • Video replays continuously without gaps"
                                } else {
                                    "OFF • Stops after single playback"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    Switch(
                        checked = state.settings.autoLoop,
                        onCheckedChange = onToggleAutoLoop,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TextPrimary,
                            checkedTrackColor = NeonPurple,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = ObsidianBlack
                        ),
                        modifier = Modifier.testTag("auto_loop_switch")
                    )
                }
            }
        }

        // Real-Time Session Telemetry
        StudioSectionCard {
            Text(
                text = "Live Telemetry",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryTile(
                    label = "UPTIME",
                    value = VideoMetadataExtractor.formatUptime(state.uptimeSeconds),
                    accent = ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                TelemetryTile(
                    label = "LOOP COUNT",
                    value = "#${state.loopCount}",
                    accent = NeonPurple,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryTile(
                    label = "YOUTUBE OAUTH",
                    value = if (state.isYouTubeConnected) "CONNECTED" else "NOT LINKED",
                    accent = if (state.isYouTubeConnected) EmeraldReady else TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                TelemetryTile(
                    label = "FFMPEG RELAY",
                    value = when {
                        state.relayHealth.isReachable && state.relayHealth.ffmpegAvailable -> "READY"
                        state.relayServerUrl.isNotBlank() -> "UNVERIFIED"
                        else -> "LOCAL ONLY"
                    },
                    accent = if (state.relayHealth.isReachable) EmeraldReady else AmberNotice,
                    modifier = Modifier.weight(1f)
                )
            }

            state.activeBroadcast?.let { session ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBlack,
                    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BroadcastOnHome,
                                contentDescription = null,
                                tint = LiveCrimson,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Active YouTube Broadcast: ${session.broadcastId}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "RTMP: ${session.ingestionAddress} • Key: ${session.maskedStreamKey}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCardSurface,
        border = BorderStroke(1.dp, BorderGlow)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

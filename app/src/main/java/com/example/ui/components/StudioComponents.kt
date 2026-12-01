package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.VideoMetadataExtractor
import com.example.model.StreamStatus
import com.example.model.VideoAsset
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StatusPill(
    status: StreamStatus,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "status_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val dotColor by animateColorAsState(
        targetValue = when (status) {
            StreamStatus.LIVE_ON_YOUTUBE -> LiveCrimson
            StreamStatus.LOCAL_LOOP_TEST -> ElectricBlue
            StreamStatus.CONNECTING -> AmberNotice
            StreamStatus.OFFLINE -> TextMuted
        },
        label = "dot_color"
    )

    val borderColor = when (status) {
        StreamStatus.LIVE_ON_YOUTUBE -> LiveCrimson.copy(alpha = 0.7f)
        StreamStatus.LOCAL_LOOP_TEST -> ElectricBlue.copy(alpha = 0.7f)
        StreamStatus.CONNECTING -> AmberNotice.copy(alpha = 0.65f)
        StreamStatus.OFFLINE -> BorderGlow
    }

    val labelText = when (status) {
        StreamStatus.LIVE_ON_YOUTUBE -> "LIVE ON YOUTUBE"
        StreamStatus.LOCAL_LOOP_TEST -> "LOCAL LOOP TEST"
        StreamStatus.CONNECTING -> "CONNECTING..."
        StreamStatus.OFFLINE -> "OFFLINE"
    }

    val effectiveAlpha = if (status == StreamStatus.OFFLINE) 1f else pulseAlpha

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = ObsidianBlack.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .alpha(effectiveAlpha)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelMedium,
                color = if (status == StreamStatus.OFFLINE) TextSecondary else TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StudioSectionCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderGlow,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun NeonGradientButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    testTag: String
) {
    val gradientColors = when {
        !enabled -> listOf(ElevatedCardSurface, ElevatedCardSurface)
        isDestructive -> listOf(LiveCrimson, Color(0xFFB91C1C))
        else -> listOf(NeonPurple, CobaltAccent)
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(52.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = TextPrimary,
            disabledContentColor = TextMuted
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.horizontalGradient(gradientColors),
                    shape = RoundedCornerShape(14.dp)
                )
                .border(
                    width = 1.dp,
                    color = if (enabled) {
                        if (isDestructive) LiveCrimson.copy(alpha = 0.7f) else ElectricBlue.copy(alpha = 0.55f)
                    } else {
                        BorderGlow
                    },
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerStage(
    exoPlayer: ExoPlayer,
    selectedVideo: VideoAsset?,
    isPlaying: Boolean,
    autoLoop: Boolean,
    loopCount: Int,
    onTogglePlayPause: () -> Unit,
    onPickVideoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderBrush = Brush.linearGradient(listOf(NeonPurple, ElectricBlue))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianBlack)
            .border(1.5.dp, borderBrush, RoundedCornerShape(20.dp))
    ) {
        if (selectedVideo != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onTogglePlayPause)
            )

            // Top overlay metadata chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .align(Alignment.TopStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBlack.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, BorderGlow)
                ) {
                    Text(
                        text = "${selectedVideo.resolution} • ${VideoMetadataExtractor.formatDuration(selectedVideo.durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBlack.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, if (autoLoop) NeonPurple.copy(alpha = 0.8f) else BorderGlow)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Loop,
                            contentDescription = "Loop indicator",
                            tint = if (autoLoop) NeonPurple else TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (autoLoop) "LOOP #$loopCount" else "SINGLE PLAY",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (autoLoop) TextPrimary else TextSecondary
                        )
                    }
                }
            }

            // Bottom playback bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.88f))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedVideo.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = VideoMetadataExtractor.formatFileSize(selectedVideo.sizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = DeepViolet.copy(alpha = 0.9f),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("preview_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                            tint = TextPrimary
                        )
                    }
                }
            }
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_empty_vault),
                contentDescription = "No gaming video selected",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.45f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.55f))
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.VideoLibrary,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No Gaming MP4 Loaded",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Import a prerecorded MP4 to preview and loop.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onPickVideoClick,
                    border = BorderStroke(1.dp, ElectricBlue),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("stage_pick_video_button")
                ) {
                    Text("Select MP4 Video", color = ElectricBlue)
                }
            }
        }
    }
}

@Composable
fun FreeHostingGuideDialog(
    onDismiss: () -> Unit,
    onStartLocalTest: () -> Unit
) {
    val context = LocalContext.current
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    val ffmpegCommand =
        "ffmpeg -re -stream_loop -1 -i gameplay.mp4 -c:v libx264 -preset veryfast -b:v 4500k -maxrate 4500k -bufsize 9000k -pix_fmt yuv420p -g 60 -c:a aac -b:a 128k -ar 44100 -f flv \"rtmp://a.rtmp.youtube.com/live2/YOUR_STREAM_KEY\""

    val nodeRelaySnippet = """
// Free Self-Hosted FFmpeg Relay (Node.js + Express)
// Run on your PC, Raspberry Pi, or Oracle Cloud Always-Free VM
import express from 'express';
import { spawn } from 'child_process';
const app = express();
app.use(express.json());
let proc = null;

app.get('/health', (_, res) => res.json({ ok: true, ffmpeg: true }));
app.post('/stream/start', (req, res) => {
  const { rtmpUrl, streamKey, videoName, autoLoop } = req.body;
  if (proc) proc.kill('SIGTERM');
  const args = [
    '-re', ...(autoLoop ? ['-stream_loop', '-1'] : []),
    '-i', `./videos/${'$'}{videoName}`,
    '-c:v', 'libx264', '-preset', 'veryfast',
    '-c:a', 'aac', '-f', 'flv', `${'$'}{rtmpUrl}/${'$'}{streamKey}`
  ];
  proc = spawn('ffmpeg', args);
  res.json({ started: true });
});
app.post('/stream/stop', (_, res) => {
  if (proc) { proc.kill('SIGTERM'); proc = null; }
  res.json({ stopped: true });
});
app.listen(8787);
    """.trimIndent()

    BackHandler { onDismiss() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MidnightCanvas,
            border = BorderStroke(1.dp, BorderGlow)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Terminal,
                            contentDescription = null,
                            tint = ElectricBlue
                        )
                        Text(
                            text = "Free 24/7 Hosting & Relay Guide",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close guide",
                            tint = TextSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberNotice.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AmberNotice.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Why a backend is needed: Free static hosts and serverless tiers sleep after a few minutes and cannot hold a 24/7 FFmpeg RTMP socket open. To stay 100% free with zero paid servers, either run Local Loop Test on your phone or self-host the open-source FFmpeg relay below on your PC, Raspberry Pi, or Oracle Always-Free VM.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                Text(
                    text = "1. Direct FFmpeg 24/7 Loop Command",
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricBlue
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBlack,
                    border = BorderStroke(1.dp, BorderGlow)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = ffmpegCommand,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                copyText(context, "FFmpeg Command", ffmpegCommand)
                                copiedLabel = "FFmpeg command copied"
                            }
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy FFmpeg Command")
                        }
                    }
                }

                Text(
                    text = "2. Open-Source Self-Hosted Relay Server",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonPurple
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBlack,
                    border = BorderStroke(1.dp, BorderGlow)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = nodeRelaySnippet,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                copyText(context, "Relay Server", nodeRelaySnippet)
                                copiedLabel = "Relay server snippet copied"
                            }
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Node.js Relay Code")
                        }
                    }
                }

                copiedLabel?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlue
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        border = BorderStroke(1.dp, BorderGlow)
                    ) {
                        Text("Close", color = TextSecondary)
                    }
                    NeonGradientButton(
                        text = "Local Loop Test",
                        icon = Icons.Filled.PlayArrow,
                        onClick = {
                            onDismiss()
                            onStartLocalTest()
                        },
                        testTag = "guide_local_test_button",
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}

@Composable
fun ManualAuthDialog(
    onDismiss: () -> Unit,
    onSubmitCode: (String) -> Unit,
    onSubmitAccessToken: (String) -> Unit
) {
    var codeOrToken by remember { mutableStateOf("") }
    var isAccessTokenMode by remember { mutableStateOf(false) }

    BackHandler { onDismiss() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MidnightCanvas,
            border = BorderStroke(1.dp, BorderGlow)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isAccessTokenMode) "Paste OAuth Access Token" else "Paste OAuth Auth Code",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = if (isAccessTokenMode) {
                        "Paste an OAuth 2.0 Bearer access token with youtube scope. It is encrypted immediately using Android Keystore."
                    } else {
                        "If Google returned an authorization code in your browser instead of redirecting back, paste the code below."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { isAccessTokenMode = false },
                        border = BorderStroke(1.dp, if (!isAccessTokenMode) ElectricBlue else BorderGlow)
                    ) {
                        Text("Auth Code", color = if (!isAccessTokenMode) ElectricBlue else TextSecondary)
                    }
                    OutlinedButton(
                        onClick = { isAccessTokenMode = true },
                        border = BorderStroke(1.dp, if (isAccessTokenMode) NeonPurple else BorderGlow)
                    ) {
                        Text("Access Token", color = if (isAccessTokenMode) NeonPurple else TextSecondary)
                    }
                }

                OutlinedTextField(
                    value = codeOrToken,
                    onValueChange = { codeOrToken = it },
                    label = { Text(if (isAccessTokenMode) "OAuth Access Token" else "Authorization Code") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_auth_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (isAccessTokenMode) {
                                onSubmitAccessToken(codeOrToken)
                            } else {
                                onSubmitCode(codeOrToken)
                            }
                        },
                        enabled = codeOrToken.isNotBlank(),
                        modifier = Modifier.testTag("submit_manual_auth_button")
                    ) {
                        Text("Verify & Connect")
                    }
                }
            }
        }
    }
}

private fun copyText(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

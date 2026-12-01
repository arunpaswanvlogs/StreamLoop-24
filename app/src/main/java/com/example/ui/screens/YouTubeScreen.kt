package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.YouTubeOAuthManager
import com.example.model.GameLoopUiState
import com.example.model.YouTubeChannel
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioSectionCard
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
fun YouTubeScreen(
    state: GameLoopUiState,
    onOAuthClientIdChange: (String) -> Unit,
    onLaunchOAuth: () -> Unit,
    onOpenManualAuth: () -> Unit,
    onRefreshChannels: () -> Unit,
    onSelectChannel: (YouTubeChannel) -> Unit,
    onDisconnectYouTube: () -> Unit,
    onRelayUrlChange: (String) -> Unit,
    onVerifyRelay: () -> Unit,
    onOpenHostingGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Google OAuth 2.0 PKCE Card
        StudioSectionCard(
            borderColor = if (state.isYouTubeConnected) EmeraldReady.copy(alpha = 0.6f) else BorderGlow
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = "OAuth Security",
                    tint = if (state.isYouTubeConnected) EmeraldReady else NeonPurple
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YouTube OAuth 2.0 Connection",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = if (state.isYouTubeConnected) {
                            "Connected • Tokens encrypted in Android Keystore"
                        } else {
                            "PKCE OAuth flow • Zero passwords or exposed API keys"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.isYouTubeConnected) EmeraldReady else TextSecondary
                    )
                }
            }

            OutlinedTextField(
                value = state.oauthClientId,
                onValueChange = onOAuthClientIdChange,
                label = { Text("Google Cloud OAuth Client ID (Free Tier)") },
                placeholder = { Text("xxxx.apps.googleusercontent.com") },
                supportingText = {
                    Text(
                        text = "Redirect URI: ${YouTubeOAuthManager.REDIRECT_URI}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("oauth_client_id_input")
            )

            NeonGradientButton(
                text = if (state.isYouTubeConnected) "Re-authorize Google OAuth" else "Connect YouTube with Google OAuth",
                icon = Icons.Filled.Key,
                onClick = onLaunchOAuth,
                enabled = !state.isBusy,
                testTag = "connect_youtube_button",
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenManualAuth,
                    border = BorderStroke(1.dp, BorderGlow),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("manual_auth_button")
                ) {
                    Text("Paste Code / Token", color = ElectricBlue, maxLines = 1)
                }

                if (state.isYouTubeConnected) {
                    OutlinedButton(
                        onClick = onDisconnectYouTube,
                        border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("disconnect_youtube_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LinkOff,
                            contentDescription = null,
                            tint = LiveCrimson,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Disconnect", color = LiveCrimson)
                    }
                }
            }
        }

        // YouTube Channel Selection Card
        StudioSectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select YouTube Channel",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                if (state.isYouTubeConnected) {
                    TextButton(
                        onClick = onRefreshChannels,
                        enabled = !state.isBusy,
                        modifier = Modifier.testTag("refresh_channels_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Refresh")
                    }
                }
            }

            if (!state.isYouTubeConnected) {
                Text(
                    text = "Connect your Google account above to load your real YouTube channels via the YouTube Live Streaming API.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            } else if (state.channels.isEmpty()) {
                Text(
                    text = "No YouTube channels loaded yet. Tap Refresh or ensure your Google account has an active YouTube channel with Live Streaming enabled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmberNotice
                )
            } else {
                state.channels.forEach { channel ->
                    val isSelected = state.selectedChannel?.id == channel.id
                    ChannelCard(
                        channel = channel,
                        isSelected = isSelected,
                        onClick = { onSelectChannel(channel) }
                    )
                }
            }
        }

        // Free Self-Hosted FFmpeg Relay Card
        StudioSectionCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Terminal,
                    contentDescription = "FFmpeg Relay",
                    tint = ElectricBlue
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Free 24/7 FFmpeg RTMP Relay",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Optional self-hosted open-source relay (no paid hosting)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            OutlinedTextField(
                value = state.relayServerUrl,
                onValueChange = onRelayUrlChange,
                label = { Text("Self-Hosted Relay URL (HTTPS or localhost)") },
                placeholder = { Text("https://relay.yourdomain.com or http://10.0.2.2:8787") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("relay_url_input")
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianBlack,
                border = BorderStroke(
                    1.dp,
                    when {
                        state.relayHealth.isReachable && state.relayHealth.ffmpegAvailable -> EmeraldReady.copy(alpha = 0.6f)
                        state.relayHealth.isChecked -> LiveCrimson.copy(alpha = 0.5f)
                        else -> BorderGlow
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = null,
                        tint = if (state.relayHealth.isReachable) EmeraldReady else TextSecondary
                    )
                    Text(
                        text = state.relayHealth.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onVerifyRelay,
                    enabled = !state.isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("verify_relay_button")
                ) {
                    Text("Verify Relay")
                }

                OutlinedButton(
                    onClick = onOpenHostingGuide,
                    border = BorderStroke(1.dp, NeonPurple),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hosting_guide_button")
                ) {
                    Text("FFmpeg Setup Guide", color = NeonPurple, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ChannelCard(
    channel: YouTubeChannel,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCardSurface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) EmeraldReady else BorderGlow
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("channel_item_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (channel.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = channel.thumbnailUrl,
                    contentDescription = "${channel.title} avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.AccountCircle,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(48.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    if (channel.customUrl.isNotBlank()) append("${channel.customUrl} • ")
                    append("${channel.subscriberCount} subscribers")
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Selected channel",
                    tint = EmeraldReady
                )
            }
        }
    }
}

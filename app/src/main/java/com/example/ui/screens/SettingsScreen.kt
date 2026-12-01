package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.GameLoopUiState
import com.example.model.PrivacyStatus
import com.example.model.StreamPreset
import com.example.model.StreamStatus
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioSectionCard
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val GAMING_CATEGORIES = listOf(
    "Action & FPS",
    "Battle Royale",
    "RPG & Adventure",
    "Esports Tournament",
    "Speedrun",
    "Sandbox & Survival",
    "Retro & Indie"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: GameLoopUiState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onPrivacySelect: (PrivacyStatus) -> Unit,
    onPresetSelect: (StreamPreset) -> Unit,
    onThumbnailPicked: (Uri) -> Unit,
    onUploadThumbnailToBroadcast: () -> Unit,
    onToggleAutoLoop: (Boolean) -> Unit,
    onStartLive: () -> Unit,
    onStopStream: () -> Unit,
    modifier: Modifier = Modifier
) {
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let(onThumbnailPicked)
    }

    val settings = state.settings
    val isLiveOrTesting = state.streamStatus != StreamStatus.OFFLINE

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Stream Title, Description & Gaming Category
        StudioSectionCard {
            Text(
                text = "Streaming Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )

            OutlinedTextField(
                value = settings.title,
                onValueChange = onTitleChange,
                label = { Text("Stream Title") },
                supportingText = { Text("${settings.title.length}/100 characters") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stream_title_input")
            )

            OutlinedTextField(
                value = settings.description,
                onValueChange = onDescriptionChange,
                label = { Text("Stream Description") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stream_description_input")
            )

            Text(
                text = "Gaming Category (YouTube Category ID: 20)",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GAMING_CATEGORIES.forEach { category ->
                    val selected = settings.gameCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { onCategorySelect(category) },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepViolet,
                            selectedLabelColor = TextPrimary,
                            containerColor = ElevatedCardSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = BorderGlow,
                            selectedBorderColor = NeonPurple
                        )
                    )
                }
            }

            Text(
                text = "Broadcast Privacy",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrivacyStatus.entries.forEach { privacy ->
                    val selected = settings.privacyStatus == privacy
                    OutlinedButton(
                        onClick = { onPrivacySelect(privacy) },
                        border = BorderStroke(1.dp, if (selected) ElectricBlue else BorderGlow),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("privacy_${privacy.apiValue}_button")
                    ) {
                        Text(
                            text = privacy.displayName,
                            color = if (selected) ElectricBlue else TextSecondary
                        )
                    }
                }
            }
        }

        // Thumbnail Upload Card
        StudioSectionCard {
            Text(
                text = "Stream Thumbnail",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Text(
                text = "Choose a 16:9 gaming thumbnail using Android Photo Picker. Attached automatically when starting YouTube LIVE.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            if (!settings.thumbnailUriString.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(settings.thumbnailUriString),
                    contentDescription = "Selected stream thumbnail preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            OutlinedButton(
                onClick = {
                    imagePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                border = BorderStroke(1.dp, ElectricBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pick_thumbnail_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (settings.thumbnailUriString == null) "Upload Thumbnail Image" else "Change Thumbnail Image",
                    color = ElectricBlue
                )
            }

            if (state.activeBroadcast != null && settings.thumbnailUriString != null) {
                Button(
                    onClick = onUploadThumbnailToBroadcast,
                    enabled = !state.isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.thumbnailUploadedForBroadcast) EmeraldReady else NeonPurple,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sync_thumbnail_button")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (state.thumbnailUploadedForBroadcast) "Thumbnail Synced" else "Sync Thumbnail to Active Broadcast"
                    )
                }
            }
        }

        // Loop & Encoder Controls Card
        StudioSectionCard {
            Text(
                text = "Loop & Stream Controls",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )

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
                            tint = NeonPurple
                        )
                        Column {
                            Text(
                                text = "Continuous Auto Loop",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (settings.autoLoop) "Loop ON (24/7 repeat)" else "Loop OFF (single run)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    Switch(
                        checked = settings.autoLoop,
                        onCheckedChange = onToggleAutoLoop,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TextPrimary,
                            checkedTrackColor = NeonPurple
                        ),
                        modifier = Modifier.testTag("settings_auto_loop_switch")
                    )
                }
            }

            Text(
                text = "FFmpeg Relay Encoder Preset",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StreamPreset.entries.forEach { preset ->
                    val selected = settings.preset == preset
                    FilterChip(
                        selected = selected,
                        onClick = { onPresetSelect(preset) },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = ElevatedCardSurface,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeonGradientButton(
                    text = "Start LIVE",
                    icon = Icons.Filled.Sensors,
                    onClick = onStartLive,
                    enabled = !state.isBusy && state.streamStatus != StreamStatus.LIVE_ON_YOUTUBE,
                    testTag = "settings_start_live_button",
                    modifier = Modifier.weight(1f)
                )

                NeonGradientButton(
                    text = "Stop LIVE",
                    icon = Icons.Filled.Stop,
                    onClick = onStopStream,
                    enabled = !state.isBusy && isLiveOrTesting,
                    isDestructive = true,
                    testTag = "settings_stop_live_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.CastConnected
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.YouTubeOAuthManager
import com.example.model.StudioTab
import com.example.ui.components.FreeHostingGuideDialog
import com.example.ui.components.ManualAuthDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.screens.YouTubeScreen
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.GameLoopLiveTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameLoopViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: GameLoopViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        handleOAuthIntent(intent)

        setContent {
            GameLoopLiveTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                GameLoopStudioRoot(
                    viewModel = viewModel,
                    state = state
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthIntent(intent)
    }

    private fun handleOAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.toString().startsWith(YouTubeOAuthManager.REDIRECT_URI)) {
            viewModel.handleOAuthRedirect(data)
        }
    }
}

private data class TabNavItem(
    val tab: StudioTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val STUDIO_NAV_ITEMS = listOf(
    TabNavItem(StudioTab.DASHBOARD, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    TabNavItem(StudioTab.VIDEOS, Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_videos"),
    TabNavItem(StudioTab.YOUTUBE, Icons.Filled.CastConnected, Icons.Outlined.CastConnected, "nav_youtube"),
    TabNavItem(StudioTab.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
private fun GameLoopStudioRoot(
    viewModel: GameLoopViewModel,
    state: com.example.model.GameLoopUiState
) {
    if (state.currentTab != StudioTab.DASHBOARD) {
        BackHandler {
            viewModel.selectTab(StudioTab.DASHBOARD)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MidnightCanvas,
                        tonalElevation = 0.dp
                    ) {
                        STUDIO_NAV_ITEMS.forEach { item ->
                            val selected = state.currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = { Text(item.tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricBlue,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = DeepViolet.copy(alpha = 0.45f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MidnightCanvas,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        STUDIO_NAV_ITEMS.forEach { item ->
                            val selected = state.currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = { Text(item.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricBlue,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = DeepViolet.copy(alpha = 0.45f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                    ) {
                        if (state.isBusy) {
                            LinearProgressIndicator(
                                color = NeonPurple,
                                trackColor = MidnightCanvas,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        AnimatedVisibility(visible = state.errorMessage != null || state.statusBannerMessage != null) {
                            val isError = state.errorMessage != null
                            val message = state.errorMessage ?: state.statusBannerMessage.orEmpty()
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isError) LiveCrimson.copy(alpha = 0.14f) else ElectricBlue.copy(alpha = 0.12f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isError) LiveCrimson.copy(alpha = 0.65f) else BorderGlow
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = viewModel::dismissMessages) {
                                        Text("Dismiss", color = ElectricBlue)
                                    }
                                }
                            }
                        }

                        when (state.currentTab) {
                            StudioTab.DASHBOARD -> DashboardScreen(
                                state = state,
                                exoPlayer = viewModel.exoPlayer,
                                onTogglePreviewPlayPause = viewModel::togglePreviewPlayPause,
                                onToggleAutoLoop = viewModel::toggleAutoLoop,
                                onStartLive = viewModel::startLiveStream,
                                onStopStream = viewModel::stopStream,
                                onStartLocalTest = viewModel::startLocalLoopTest,
                                onNavigateToTab = viewModel::selectTab,
                                onOpenHostingGuide = { viewModel.setShowHostingGuide(true) }
                            )

                            StudioTab.VIDEOS -> VideosScreen(
                                state = state,
                                onImportVideo = viewModel::importVideoUri,
                                onSelectVideo = viewModel::selectVideo,
                                onRemoveVideo = viewModel::removeVideo
                            )

                            StudioTab.YOUTUBE -> YouTubeScreen(
                                state = state,
                                onOAuthClientIdChange = viewModel::updateOAuthClientId,
                                onLaunchOAuth = viewModel::launchGoogleOAuth,
                                onOpenManualAuth = { viewModel.setShowAuthCodeDialog(true) },
                                onRefreshChannels = viewModel::refreshChannels,
                                onSelectChannel = viewModel::selectChannel,
                                onDisconnectYouTube = viewModel::disconnectYouTube,
                                onRelayUrlChange = viewModel::updateRelayServerUrl,
                                onVerifyRelay = viewModel::checkRelayHealth,
                                onOpenHostingGuide = { viewModel.setShowHostingGuide(true) }
                            )

                            StudioTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onTitleChange = viewModel::updateStreamTitle,
                                onDescriptionChange = viewModel::updateStreamDescription,
                                onCategorySelect = viewModel::updateGameCategory,
                                onPrivacySelect = viewModel::updatePrivacyStatus,
                                onPresetSelect = viewModel::updateStreamPreset,
                                onThumbnailPicked = viewModel::setThumbnailUri,
                                onUploadThumbnailToBroadcast = viewModel::uploadThumbnailToActiveBroadcast,
                                onToggleAutoLoop = viewModel::toggleAutoLoop,
                                onStartLive = viewModel::startLiveStream,
                                onStopStream = viewModel::stopStream
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showHostingGuideDialog) {
        FreeHostingGuideDialog(
            onDismiss = { viewModel.setShowHostingGuide(false) },
            onStartLocalTest = {
                viewModel.selectTab(StudioTab.DASHBOARD)
                viewModel.startLocalLoopTest()
            }
        )
    }

    if (state.showAuthCodeDialog) {
        ManualAuthDialog(
            onDismiss = { viewModel.setShowAuthCodeDialog(false) },
            onSubmitCode = viewModel::submitManualAuthCode,
            onSubmitAccessToken = viewModel::connectWithOAuthAccessToken
        )
    }
}

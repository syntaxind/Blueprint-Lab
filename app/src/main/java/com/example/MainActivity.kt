package com.example

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.BlueprintViewModel
import com.example.ui.LabTab
import com.example.ui.components.BlueprintGridBackdrop
import com.example.ui.components.CitySearchDialog
import com.example.ui.components.PinFallbackDialog
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HyperOsGuideScreen
import com.example.ui.screens.WidgetsCatalogScreen
import com.example.ui.theme.BlueprintWidgetLabTheme
import com.example.ui.theme.BpInkIce
import com.example.ui.theme.BpLineCyan
import com.example.ui.theme.BpLineSoft
import com.example.ui.theme.BpMutedBlue
import com.example.ui.theme.BpNavyBg
import com.example.ui.theme.BpNavyDeep
import com.example.ui.theme.BpNavySurface

class MainActivity : ComponentActivity() {

    private val viewModel: BlueprintViewModel by viewModels()
    private var launchedAsConfigure = false
    private var configureWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleWidgetConfigureIntent(intent)

        setContent {
            BlueprintWidgetLabTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(state.statusMessage) {
                    val msg = state.statusMessage
                    if (msg != null) {
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearStatusMessage()
                    }
                }

                // Return to Editor tab on back press from secondary tabs
                BackHandler(enabled = state.activeTab != LabTab.EDITOR) {
                    viewModel.selectTab(LabTab.EDITOR)
                }

                BlueprintGridBackdrop {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 700.dp

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = {
                                SnackbarHost(snackbarHostState) { data ->
                                    Snackbar(
                                        snackbarData = data,
                                        containerColor = BpNavySurface,
                                        contentColor = BpInkIce,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.border(1.dp, BpLineCyan, RoundedCornerShape(8.dp)),
                                    )
                                }
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = BpNavyDeep.copy(alpha = 0.96f),
                                        contentColor = BpInkIce,
                                    ) {
                                        LabTab.entries.forEach { tab ->
                                            val selected = state.activeTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(tab) },
                                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                                icon = {
                                                    Icon(
                                                        imageVector = tabIcon(tab, selected),
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = {
                                                    Text(tab.label, style = MaterialTheme.typography.labelSmall)
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = BpNavyDeep,
                                                    selectedTextColor = BpLineCyan,
                                                    indicatorColor = BpLineCyan,
                                                    unselectedIconColor = BpMutedBlue,
                                                    unselectedTextColor = BpMutedBlue,
                                                ),
                                            )
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            ) {
                                if (useRail) {
                                    NavigationRail(
                                        containerColor = BpNavyDeep.copy(alpha = 0.96f),
                                        contentColor = BpInkIce,
                                        modifier = Modifier.fillMaxHeight(),
                                    ) {
                                        Spacer(Modifier.size(16.dp))
                                        LabTab.entries.forEach { tab ->
                                            val selected = state.activeTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(tab) },
                                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                                                icon = {
                                                    Icon(
                                                        imageVector = tabIcon(tab, selected),
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = {
                                                    Text(tab.label, style = MaterialTheme.typography.labelSmall)
                                                },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = BpNavyDeep,
                                                    selectedTextColor = BpLineCyan,
                                                    indicatorColor = BpLineCyan,
                                                    unselectedIconColor = BpMutedBlue,
                                                    unselectedTextColor = BpMutedBlue,
                                                ),
                                            )
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    BlueprintHeaderBar(
                                        activeTab = state.activeTab,
                                        activeCount = state.activeWidgets.size,
                                    )
                                    AnimatedContent(
                                        targetState = state.activeTab,
                                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                                        label = "tab_content",
                                        modifier = Modifier.weight(1f),
                                    ) { tab ->
                                        when (tab) {
                                            LabTab.EDITOR -> EditorScreen(
                                                state = state,
                                                onSelectSize = viewModel::selectSize,
                                                onSelectType = viewModel::selectType,
                                                onSelectTheme = viewModel::selectTheme,
                                                onSelectFrameStyle = viewModel::selectFrameStyle,
                                                onBackgroundOpacityChange = viewModel::setBackgroundOpacity,
                                                onCornerRadiusChange = viewModel::setCornerRadius,
                                                onBorderThicknessChange = viewModel::setBorderThickness,
                                                onGridOpacityChange = viewModel::setGridOpacity,
                                                onShowCornerTicksChange = viewModel::setShowCornerTicks,
                                                onShowHeaderTagChange = viewModel::setShowHeaderTag,
                                                onOpenCityDialog = viewModel::openCityDialog,
                                                onRefreshWeather = { viewModel.refreshWeather() },
                                                onSaveConfig = {
                                                    viewModel.saveCurrentConfig { savedId ->
                                                        if (launchedAsConfigure && savedId != null && savedId > 0) {
                                                            val result = Intent().putExtra(
                                                                AppWidgetManager.EXTRA_APPWIDGET_ID,
                                                                savedId,
                                                            )
                                                            setResult(Activity.RESULT_OK, result)
                                                            finish()
                                                        }
                                                    }
                                                },
                                                onPinWidget = { viewModel.requestPinWidget() },
                                                onImportAssets = viewModel::importAssetUris,
                                                onImportSingleAsset = viewModel::importSingleAsset,
                                                onDeleteSingleAsset = viewModel::deleteSingleAsset,
                                                onClearAllAssets = viewModel::clearAllImportedAssets,
                                            )
                                            LabTab.WIDGETS -> WidgetsCatalogScreen(
                                                state = state,
                                                onEditActiveWidget = viewModel::editExistingWidget,
                                                onLoadSizeInEditor = { size ->
                                                    viewModel.selectSize(size)
                                                    viewModel.selectTab(LabTab.EDITOR)
                                                },
                                                onPinSize = { size -> viewModel.requestPinWidget(size) },
                                                onSetUpdateInterval = viewModel::setUpdateInterval,
                                                onTriggerSync = viewModel::triggerImmediateWorkerSync,
                                            )
                                            LabTab.HYPEROS -> HyperOsGuideScreen(
                                                state = state,
                                                onShowPinGuide = viewModel::showPinGuide,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.showCityDialog) {
                        CitySearchDialog(
                            query = state.citySearchQuery,
                            results = state.cityResults,
                            isSearching = state.isSearchingCity,
                            onQueryChange = viewModel::onCityQueryChange,
                            onSelectCity = viewModel::selectCity,
                            onDismiss = viewModel::dismissCityDialog,
                        )
                    }

                    if (state.showPinFallbackDialog) {
                        PinFallbackDialog(
                            selectedSize = state.config.size,
                            onDismiss = viewModel::dismissPinFallbackDialog,
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetConfigureIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshActiveWidgets()
        viewModel.refreshSystemTelemetry()
    }

    private fun handleWidgetConfigureIntent(intent: Intent?) {
        if (intent?.action == AppWidgetManager.ACTION_APPWIDGET_CONFIGURE) {
            val id = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID,
            )
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                launchedAsConfigure = true
                configureWidgetId = id
                // Cancel by default until user hits APPLY
                setResult(
                    Activity.RESULT_CANCELED,
                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, configureWidgetId),
                )
                viewModel.loadForConfigure(id, intent.getStringExtra("extra_widget_size"))
            }
        }
    }
}

@Composable
private fun BlueprintHeaderBar(
    activeTab: LabTab,
    activeCount: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BpNavyBg.copy(alpha = 0.85f))
            .border(width = 0.dp, color = Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = "BLUEPRINT WIDGET LAB",
                style = MaterialTheme.typography.titleLarge,
                color = BpInkIce,
            )
            Text(
                text = "SEC ${activeTab.code} // HYPEROS 3 & ANDROID 14–15",
                style = MaterialTheme.typography.labelSmall,
                color = BpLineCyan,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(BpNavySurface)
                .border(1.dp, BpLineSoft, RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                text = "$activeCount LIVE",
                style = MaterialTheme.typography.labelMedium,
                color = BpInkIce,
            )
        }
    }
}

private fun tabIcon(tab: LabTab, selected: Boolean) = when (tab) {
    LabTab.EDITOR -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
    LabTab.WIDGETS -> if (selected) Icons.Rounded.DashboardCustomize else Icons.Outlined.DashboardCustomize
    LabTab.HYPEROS -> if (selected) Icons.Rounded.VerifiedUser else Icons.Outlined.VerifiedUser
}

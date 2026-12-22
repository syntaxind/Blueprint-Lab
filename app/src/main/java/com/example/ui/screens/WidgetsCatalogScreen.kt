package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.WidgetSize
import com.example.ui.ActiveWidgetEntry
import com.example.ui.BlueprintUiState
import com.example.ui.components.BlueprintWireCard
import com.example.ui.theme.BpInkIce
import com.example.ui.theme.BpLineCyan
import com.example.ui.theme.BpLineSoft
import com.example.ui.theme.BpMutedBlue
import com.example.ui.theme.BpNavyBg
import com.example.ui.theme.BpNavyDeep
import com.example.ui.theme.BpNavySurfaceHigh
import com.example.ui.theme.BpStatusOk
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WidgetsCatalogScreen(
    state: BlueprintUiState,
    onEditActiveWidget: (ActiveWidgetEntry) -> Unit,
    onLoadSizeInEditor: (WidgetSize) -> Unit,
    onPinSize: (WidgetSize) -> Unit,
    onSetUpdateInterval: (Int) -> Unit,
    onTriggerSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lastSyncLabel = state.weather?.updatedAtMillis?.takeIf { it > 0L }?.let { millis ->
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
    } ?: "PENDING"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // WorkManager Sync Card
        BlueprintWireCard(
            headerTag = "WORKMANAGER // PERIODIC SYNC",
            headerTrail = "LAST: $lastSyncLabel",
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(30, 60).forEach { mins ->
                    val selected = state.updateIntervalMinutes == mins
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) BpLineCyan else BpNavyBg)
                            .border(1.dp, if (selected) BpLineCyan else BpLineSoft, RoundedCornerShape(8.dp))
                            .clickable { onSetUpdateInterval(mins) }
                            .testTag("interval_${mins}m")
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "EVERY $mins MIN",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) BpNavyDeep else BpInkIce,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onTriggerSync,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sync_all_widgets_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BpNavySurfaceHigh,
                    contentColor = BpInkIce,
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, BpLineCyan),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BpLineCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("REFRESH WEATHER & ALL WIDGETS", style = MaterialTheme.typography.labelMedium, color = BpInkIce)
            }
        }

        // Active Home Screen Instances
        BlueprintWireCard(
            headerTag = "ACTIVE INSTANCES",
            headerTrail = "${state.activeWidgets.size} PLACED",
        ) {
            if (state.activeWidgets.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Rounded.Widgets,
                        contentDescription = null,
                        tint = BpLineCyan.copy(alpha = 0.7f),
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        "No widgets pinned yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = BpInkIce,
                    )
                    Text(
                        "Pin any Blueprint size below or add directly from your HyperOS 3 Widget Picker.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.activeWidgets.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(BpNavyBg)
                                .border(1.dp, BpLineSoft, RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "ID #${entry.appWidgetId}  •  ${entry.config.size.label} ${entry.config.effectiveType().label}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BpInkIce,
                                )
                                Text(
                                    text = "${entry.config.theme.displayName}  •  ${entry.config.cityName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BpStatusOk,
                                )
                            }
                            IconButton(
                                onClick = { onEditActiveWidget(entry) },
                                modifier = Modifier.testTag("edit_widget_${entry.appWidgetId}"),
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.cd_edit_widget),
                                    tint = BpLineCyan,
                                )
                            }
                        }
                    }
                }
            }
        }

        // All 5 HyperOS 3 Compatible Sizes Catalog
        BlueprintWireCard(
            headerTag = "HYPEROS 3 SIZE CATALOG",
            headerTrail = "5 PROVIDERS",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WidgetSize.entries.forEach { size ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BpNavyBg)
                            .border(1.dp, BpLineSoft, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SizeSchematicBadge(cellsX = size.cellsX, cellsY = size.cellsY)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(size.infoLabelRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = BpInkIce,
                            )
                            Text(
                                text = "${size.minWidthDp}×${size.minHeightDp}dp  •  ${if (size.supportsCombo) "COMBO READY" else "CLK / WTH / SYS"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BpLineCyan,
                            )
                        }
                        OutlinedButton(
                            onClick = { onLoadSizeInEditor(size) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("catalog_edit_${size.id}"),
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BpLineSoft),
                        ) {
                            Text("EDIT", style = MaterialTheme.typography.labelSmall, color = BpInkIce)
                        }
                        IconButton(
                            onClick = { onPinSize(size) },
                            modifier = Modifier.testTag("catalog_pin_${size.id}"),
                        ) {
                            Icon(
                                Icons.Rounded.AddToHomeScreen,
                                contentDescription = stringResource(R.string.cd_pin_widget),
                                tint = BpLineCyan,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SizeSchematicBadge(cellsX: Int, cellsY: Int) {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(BpNavySurfaceHigh.copy(alpha = 0.6f))
            .border(1.dp, BpLineSoft, RoundedCornerShape(6.dp))
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 4
            val rows = 3
            val gap = 2.dp.toPx()
            val cellW = (size.width - gap * (cols - 1)) / cols
            val cellH = (size.height - gap * (rows - 1)) / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val active = c < cellsX && r < cellsY
                    drawRoundRect(
                        color = if (active) BpLineCyan else BpMutedBlue.copy(alpha = 0.18f),
                        topLeft = Offset(c * (cellW + gap), r * (cellH + gap)),
                        size = Size(cellW, cellH),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                        style = if (active) androidx.compose.ui.graphics.drawscope.Fill else Stroke(width = 1f),
                    )
                }
            }
        }
    }
}

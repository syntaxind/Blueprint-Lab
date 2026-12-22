package com.example.ui.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.BlueprintUiState
import com.example.ui.components.BlueprintWireCard
import com.example.ui.theme.BpInkIce
import com.example.ui.theme.BpLineCyan
import com.example.ui.theme.BpLineSoft
import com.example.ui.theme.BpMutedBlue
import com.example.ui.theme.BpNavyBg
import com.example.ui.theme.BpNavyDeep
import com.example.ui.theme.BpStatusOk
import kotlin.math.roundToInt

@Composable
fun HyperOsGuideScreen(
    state: BlueprintUiState,
    onShowPinGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val sys = state.system

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BlueprintWireCard(
            headerTag = "XIAOMI HYPEROS 3 // RELIABILITY",
            headerTrail = "ANDROID ${Build.VERSION.RELEASE}",
        ) {
            Text(
                "Blueprint Lab uses native RemoteViews XML layouts and TextClock so widgets never freeze. For uninterrupted WorkManager weather sync on HyperOS 3, apply these three toggles:",
                style = MaterialTheme.typography.bodyMedium,
                color = BpInkIce,
            )
            Spacer(Modifier.height(12.dp))

            GuideStepCard(
                icon = Icons.Rounded.PlayCircleOutline,
                step = "01",
                title = "Enable Autostart",
                desc = "Settings → Apps → Permissions → Background autostart → toggle Blueprint Lab ON.",
            )
            Spacer(Modifier.height(8.dp))
            GuideStepCard(
                icon = Icons.Rounded.BatteryChargingFull,
                step = "02",
                title = "Battery Saver: No restrictions",
                desc = "App Info → Battery → select \"No restrictions\" so periodic 30–60 min weather sync runs cleanly.",
            )
            Spacer(Modifier.height(8.dp))
            GuideStepCard(
                icon = Icons.Rounded.LockOpen,
                step = "03",
                title = "Lock in Recents (Optional)",
                desc = "Open Recents → long-press Blueprint Lab → tap the Lock icon to keep widget receivers warm.",
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { openAppInfoSettings(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_app_info_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BpLineCyan,
                        contentColor = BpNavyDeep,
                    ),
                ) {
                    Icon(Icons.Rounded.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("APP INFO", style = MaterialTheme.typography.labelLarge, color = BpNavyDeep)
                }
                OutlinedButton(
                    onClick = { openHyperOsAutostart(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_autostart_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BpLineCyan),
                ) {
                    Text("AUTOSTART", style = MaterialTheme.typography.labelLarge, color = BpInkIce)
                }
            }
        }

        BlueprintWireCard(
            headerTag = "MANUAL PICKER STEPS",
            headerTrail = "1×1 → 4×3",
        ) {
            Text(
                "All five sizes expose both legacy minWidth/minHeight and Android 12+ targetCellWidth/targetCellHeight with resizeMode=\"horizontal|vertical\" for clean display inside HyperOS 3.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onShowPinGuide,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("show_picker_guide_button"),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BpLineSoft),
            ) {
                Text("VIEW WIDGET PICKER INSTRUCTIONS", style = MaterialTheme.typography.labelMedium, color = BpInkIce)
            }
        }

        BlueprintWireCard(
            headerTag = "DEVICE TELEMETRY // ZERO PERMISSIONS",
            headerTrail = "LIVE READOUT",
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = BpStatusOk, modifier = Modifier.size(16.dp))
                Text(
                    "Only INTERNET, ACCESS_NETWORK_STATE, ACCESS_WIFI_STATE",
                    style = MaterialTheme.typography.labelSmall,
                    color = BpStatusOk,
                )
            }
            DiagRow("DEVICE", "${Build.MANUFACTURER.uppercase()} ${Build.MODEL}")
            DiagRow("ANDROID / API", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            DiagRow("BATTERY", sys?.let { "${it.batteryPercent}%${if (it.isCharging) " (CHARGING)" else ""}" } ?: "--")
            DiagRow("MEMORY (RAM)", sys?.let { "${String.format("%.1f", it.usedRamGb)} / ${it.totalRamGb.roundToInt()} GB USED" } ?: "--")
            DiagRow("INTERNAL STORAGE", sys?.let { "${it.freeStorageGb.roundToInt()} / ${it.totalStorageGb.roundToInt()} GB FREE" } ?: "--")
            DiagRow("NETWORK", sys?.networkLabel ?: "--")
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun GuideStepCard(
    icon: ImageVector,
    step: String,
    title: String,
    desc: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(BpNavyBg)
            .border(1.dp, BpLineSoft, RoundedCornerShape(8.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, contentDescription = null, tint = BpLineCyan, modifier = Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("$step // $title", style = MaterialTheme.typography.titleMedium, color = BpInkIce)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = BpMutedBlue)
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, style = MaterialTheme.typography.labelMedium, color = BpInkIce)
    }
}

private fun openAppInfoSettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

private fun openHyperOsAutostart(context: Context) {
    val candidates = listOf(
        ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        ComponentName("com.miui.securitycenter", "com.miui.powercenter.PowerSettings"),
    )
    for (component in candidates) {
        try {
            val intent = Intent().apply {
                this.component = component
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return
        } catch (_: Exception) {
        }
    }
    openAppInfoSettings(context)
}

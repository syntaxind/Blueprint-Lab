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
import androidx.compose.material.icons.rounded.Alarm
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.BlueprintUiState
import com.example.ui.components.BlueprintWireCard
import com.example.ui.theme.BpInkIce
import com.example.ui.theme.BpLineCyan
import com.example.ui.theme.BpLineSoft
import com.example.ui.theme.BpMutedBlue
import com.example.ui.theme.BpNavyBg
import com.example.ui.theme.BpNavyDeep
import com.example.ui.theme.BpStatusOk
import com.example.ui.theme.BpStatusWarn
import com.example.widget.ClockTickScheduler
import kotlin.math.roundToInt

@Composable
fun HyperOsGuideScreen(
    state: BlueprintUiState,
    onShowPinGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sys = state.system
    var exactAlarmAllowed by remember {
        mutableStateOf(ClockTickScheduler.canScheduleExactAlarms(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                exactAlarmAllowed = ClockTickScheduler.canScheduleExactAlarms(context)
                ClockTickScheduler.scheduleNextMinuteIfNeeded(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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
                "PNG clock widgets sync on exact minute boundaries while the screen is on (zero weather calls on minute ticks). For reliable live clock updates and WorkManager weather sync on HyperOS 3, apply these settings:",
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
            Spacer(Modifier.height(8.dp))
            ExactAlarmStatusCard(
                allowed = exactAlarmAllowed,
                onOpenSettings = { openExactAlarmSettings(context) },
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
                    "INTERNET, ACCESS_NETWORK_STATE, ACCESS_WIFI_STATE, SCHEDULE_EXACT_ALARM, RECEIVE_BOOT_COMPLETED",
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

@Composable
private fun ExactAlarmStatusCard(
    allowed: Boolean,
    onOpenSettings: () -> Unit,
) {
    val statusColor = if (allowed) BpStatusOk else BpStatusWarn
    val statusText = if (allowed) "EXACT (ON)" else "ACTION NEEDED"
    val buttonLabel = if (allowed) "EXACT ALARM SETTINGS" else "ALLOW EXACT ALARMS"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(BpNavyBg)
            .border(1.dp, if (allowed) BpLineSoft else BpStatusWarn.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = statusColor, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "04 // Exact Minute Clock Alarm",
                        style = MaterialTheme.typography.titleMedium,
                        color = BpInkIce,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                    )
                }
                Text(
                    if (allowed) {
                        "PNG clock digits update cleanly at :00s whenever the screen is on. Weather stays on WorkManager."
                    } else {
                        "Allow \"Alarms & reminders\" so imported PNG clock widgets change right at :00s without getting delayed."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = BpMutedBlue,
                )
            }
        }
        OutlinedButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("open_exact_alarm_button"),
            shape = RoundedCornerShape(8.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, statusColor),
        ) {
            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = statusColor, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(buttonLabel, style = MaterialTheme.typography.labelLarge, color = statusColor)
        }
    }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return
        } catch (_: Exception) {
        }
    }
    openAppInfoSettings(context)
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

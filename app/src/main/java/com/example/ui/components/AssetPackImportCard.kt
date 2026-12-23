package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BpInkIce
import com.example.ui.theme.BpLineCyan
import com.example.ui.theme.BpLineSoft
import com.example.ui.theme.BpMutedBlue
import com.example.ui.theme.BpNavyBg
import com.example.ui.theme.BpNavyDeep
import com.example.ui.theme.BpNavySurfaceHigh
import com.example.ui.theme.BpStatusOk
import com.example.widget.AssetPackStatus
import com.example.widget.AssetSlot

@Composable
fun AssetPackImportCard(
    status: AssetPackStatus,
    onImportMultiple: (List<Uri>) -> Unit,
    onImportSingle: (String, Uri) -> Unit,
    onDeleteSingle: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    var pendingSlotKey by remember { mutableStateOf<String?>(null) }
    var showSlots by remember { mutableStateOf(false) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) onImportMultiple(uris)
    }

    val singlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val slot = pendingSlotKey
        if (uri != null && slot != null) {
            onImportSingle(slot, uri)
        }
        pendingSlotKey = null
    }

    BlueprintWireCard(
        headerTag = "05 // MAML PNG IMPORTER (PHONE)",
        headerTrail = "${status.totalFound}/${status.expectedTotal} PNG",
    ) {
        Text(
            "Import PNG dari HP langsung ke aplikasi (tanpa rebuild APK). Pilih banyak file sekaligus atau ketuk slot satuan tanpa perlu rename:",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { multiPicker.launch(arrayOf("image/png", "image/*")) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("import_png_multi_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BpLineCyan,
                    contentColor = BpNavyDeep,
                ),
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("IMPORT PNGs", style = MaterialTheme.typography.labelLarge, color = BpNavyDeep)
            }

            if (status.importedCount > 0) {
                OutlinedButton(
                    onClick = onClearAll,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("clear_imported_png_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BpLineSoft),
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Clear imported PNGs",
                        tint = BpMutedBlue,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("CLEAR", style = MaterialTheme.typography.labelMedium, color = BpInkIce)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Summary counters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "DGT ${status.digitPngCount}/11 • WTH ${status.weatherPngCount}/6 • FRM ${status.framePngCount}/5",
                style = MaterialTheme.typography.labelSmall,
                color = if (status.totalFound > 0) BpStatusOk else BpLineCyan,
            )
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { showSlots = !showSlots }
                    .testTag("toggle_asset_slots_button")
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (showSlots) "HIDE SLOTS" else "ASSIGN SLOT",
                    style = MaterialTheme.typography.labelSmall,
                    color = BpLineCyan,
                )
                Icon(
                    if (showSlots) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = BpLineCyan,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        AnimatedVisibility(visible = showSlots) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val grouped = status.slots.groupBy { it.group }
                listOf("FRAMES", "WEATHER", "DIGITS").forEach { groupName ->
                    val items = grouped[groupName].orEmpty()
                    if (items.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "$groupName (tap to pick image${if (groupName == "FRAMES") " • e.g. frame_2x4.png" else ""})",
                                style = MaterialTheme.typography.labelSmall,
                                color = BpMutedBlue,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items.forEach { slot ->
                                    AssetSlotChip(
                                        slot = slot,
                                        onPick = {
                                            pendingSlotKey = slot.key
                                            singlePicker.launch(arrayOf("image/png", "image/*"))
                                        },
                                        onRemove = { onDeleteSingle(slot.key) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetSlotChip(
    slot: AssetSlot,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(if (slot.isImported) BpNavySurfaceHigh else BpNavyBg)
            .border(
                width = if (slot.isPresent) 1.2.dp else 1.dp,
                color = if (slot.isPresent) BpStatusOk else BpLineSoft,
                shape = RoundedCornerShape(6.dp),
            )
            .clickable { onPick() }
            .testTag("slot_chip_${slot.key}")
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (slot.isPresent) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(BpStatusOk)
            )
        }
        Text(
            text = slot.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (slot.isPresent) BpInkIce else BpMutedBlue,
        )
        if (slot.isImported) {
            Text(
                text = "×",
                style = MaterialTheme.typography.labelLarge,
                color = BpLineCyan,
                modifier = Modifier
                    .clickable { onRemove() }
                    .padding(start = 2.dp),
            )
        }
    }
}

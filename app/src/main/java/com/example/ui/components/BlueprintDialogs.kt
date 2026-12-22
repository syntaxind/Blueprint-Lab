package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CityResult
import com.example.data.WidgetSize
import com.example.ui.theme.BpInkIce
import com.example.ui.theme.BpLineCyan
import com.example.ui.theme.BpLineSoft
import com.example.ui.theme.BpMutedBlue
import com.example.ui.theme.BpNavyBg
import com.example.ui.theme.BpNavySurface

@Composable
fun CitySearchDialog(
    query: String,
    results: List<CityResult>,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectCity: (CityResult) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BpNavySurface,
        titleContentColor = BpInkIce,
        textContentColor = BpMutedBlue,
        shape = RoundedCornerShape(12.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("SET WEATHER CITY", style = MaterialTheme.typography.labelLarge, color = BpLineCyan)
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("city_dialog_close"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = BpMutedBlue)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    placeholder = { Text("Search city (e.g. Tokyo, Jakarta)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = BpLineCyan) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BpLineCyan,
                        unfocusedBorderColor = BpLineSoft,
                        focusedTextColor = BpInkIce,
                        unfocusedTextColor = BpInkIce,
                        cursorColor = BpLineCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_search_input"),
                )
                Spacer(Modifier.height(10.dp))
                when {
                    isSearching -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                color = BpLineCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                "  Querying Open-Meteo...",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                    results.isNotEmpty() -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(results) { city ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BpNavyBg)
                                        .border(1.dp, BpLineSoft, RoundedCornerShape(8.dp))
                                        .clickable { onSelectCity(city) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.LocationCity,
                                        contentDescription = null,
                                        tint = BpLineCyan,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            city.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = BpInkIce,
                                        )
                                        if (city.displaySubtitle.isNotBlank()) {
                                            Text(
                                                city.displaySubtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    query.trim().length >= 2 -> {
                        Text(
                            "No matching cities found. Check spelling or network.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    else -> {
                        Text(
                            "Powered by Open-Meteo Geocoding API — zero API key or GPS permission required.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = BpLineCyan, style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

@Composable
fun PinFallbackDialog(
    selectedSize: WidgetSize,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BpNavySurface,
        titleContentColor = BpInkIce,
        textContentColor = BpMutedBlue,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text("HYPEROS 3 WIDGET PICKER GUIDE", style = MaterialTheme.typography.labelLarge, color = BpLineCyan)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Your ${selectedSize.label} preset is saved! If Xiaomi HyperOS 3 did not show an automatic pin prompt, add it manually:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BpInkIce,
                )
                StepRow("01", "Pinch inward on an empty area of your HyperOS 3 Home Screen.")
                StepRow("02", "Tap Widgets → scroll to Android widgets (or \"All\").")
                StepRow("03", "Find Blueprint Lab and pick Blueprint ${selectedSize.label}.")
                StepRow("04", "Drag it onto your home screen. Your saved CAD preset loads automatically!")
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("pin_fallback_ok"),
            ) {
                Text("GOT IT", color = BpLineCyan, style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

@Composable
private fun StepRow(num: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Text(
            text = num,
            style = MaterialTheme.typography.labelMedium,
            color = BpLineCyan,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = BpMutedBlue,
        )
    }
}

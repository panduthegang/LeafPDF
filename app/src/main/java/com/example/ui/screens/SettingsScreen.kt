package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.data.PdfMargin
import com.example.data.PdfPageSize
import com.example.ui.LeafPdfUiState
import com.example.ui.components.EditorialCardShell
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.MintBadgeBg
import com.example.ui.theme.MintBadgeInk
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageGlowAccent
import com.example.ui.theme.SoftPillSurface
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: LeafPdfUiState,
    onSetDefaultPageSize: (PdfPageSize) -> Unit,
    onSetDefaultMargin: (PdfMargin) -> Unit,
    onSetDefaultQuality: (Int) -> Unit,
    onSetAutoExport: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_header") {
                Column {
                    Text(
                        text = "Preferences",
                        style = MaterialTheme.typography.headlineLarge,
                        color = CharcoalInk
                    )
                    Text(
                        text = "Defaults for your offline PDF & image workflow",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedGray
                    )
                }
            }

            item(key = "offline_badge_card") {
                EditorialCardShell(onClick = null, cornerRadius = 22.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MintBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = MintBadgeInk,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "100% On-Device Processing",
                                style = MaterialTheme.typography.titleMedium,
                                color = CharcoalInk
                            )
                            Text(
                                text = "Your photos and documents never leave your phone. Works completely offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                        }
                    }
                }
            }

            item(key = "auto_export_card") {
                EditorialCardShell(onClick = null, cornerRadius = 22.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SoftPillSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SaveAlt,
                                contentDescription = null,
                                tint = CharcoalInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Save Copies to Device Folders",
                                style = MaterialTheme.typography.titleSmall,
                                color = CharcoalInk
                            )
                            Text(
                                text = "Also export to Documents/LeafPDF & Pictures/LeafPDF",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = prefs.autoExportToDeviceFolders,
                            onCheckedChange = onSetAutoExport,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = CharcoalInk,
                                uncheckedThumbColor = CharcoalInk,
                                uncheckedTrackColor = SoftPillSurface,
                                uncheckedBorderColor = SageGlowAccent
                            )
                        )
                    }
                }
            }

            item(key = "pdf_defaults_card") {
                EditorialCardShell(onClick = null, cornerRadius = 22.dp) {
                    ChipGroupSection(
                        title = "Default PDF Page Size",
                        items = PdfPageSize.entries,
                        selected = prefs.defaultPageSize,
                        labelOf = { "${it.label} (${it.subtitle})" },
                        onSelect = onSetDefaultPageSize
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    ChipGroupSection(
                        title = "Default Page Margin",
                        items = PdfMargin.entries,
                        selected = prefs.defaultMargin,
                        labelOf = { it.label },
                        onSelect = onSetDefaultMargin
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Default PDF Image Quality",
                            style = MaterialTheme.typography.titleSmall,
                            color = CharcoalInk
                        )
                        Text(
                            text = "${prefs.defaultQuality}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = CharcoalInk
                        )
                    }
                    Slider(
                        value = prefs.defaultQuality.toFloat(),
                        onValueChange = { onSetDefaultQuality(it.roundToInt()) },
                        valueRange = 50f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = CharcoalInk,
                            activeTrackColor = CharcoalInk,
                            inactiveTrackColor = SoftPillSurface
                        )
                    )
                }
            }

            item(key = "settings_developer_pill") {
                DeveloperAttributionPill()
            }
        }
    }
}

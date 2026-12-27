package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.actions.InstalledAppInfo
import com.example.data.actions.PhoneCommand
import com.example.ui.theme.LocalNexisVisualExtras
import com.example.ui.theme.NexisCharcoal
import com.example.ui.theme.NexisOrange
import com.example.ui.theme.NexisOrangeBright
import com.example.ui.theme.NexisOrangeContainer
import com.example.ui.theme.NexisSurfaceElevated
import com.example.ui.theme.NexisSurfaceHigh
import com.example.ui.theme.NexisTextMuted
import com.example.ui.theme.NexisTextPrimary
import com.example.ui.theme.NexisTextSecondary

private data class QuickControlTile(
    val label: String,
    val icon: ImageVector,
    val active: Boolean = false,
    val command: PhoneCommand,
    val tag: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneActionsSheet(
    isFlashlightOn: Boolean,
    installedApps: List<InstalledAppInfo>,
    onExecuteCommand: (PhoneCommand) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val extras = LocalNexisVisualExtras.current

    val controls = listOf(
        QuickControlTile(
            label = if (isFlashlightOn) "Torch ON" else "Torch OFF",
            icon = if (isFlashlightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
            active = isFlashlightOn,
            command = PhoneCommand.Flashlight(null),
            tag = "action_torch",
        ),
        QuickControlTile(
            label = "Camera",
            icon = Icons.Filled.CameraAlt,
            command = PhoneCommand.OpenCamera,
            tag = "action_camera",
        ),
        QuickControlTile(
            label = "Wi-Fi",
            icon = Icons.Filled.Wifi,
            command = PhoneCommand.OpenSettings("wifi"),
            tag = "action_wifi",
        ),
        QuickControlTile(
            label = "Bluetooth",
            icon = Icons.Filled.Bluetooth,
            command = PhoneCommand.OpenSettings("bluetooth"),
            tag = "action_bluetooth",
        ),
        QuickControlTile(
            label = "Vol Up",
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            command = PhoneCommand.AdjustVolume("up"),
            tag = "action_vol_up",
        ),
        QuickControlTile(
            label = "Vol Down",
            icon = Icons.AutoMirrored.Filled.VolumeDown,
            command = PhoneCommand.AdjustVolume("down"),
            tag = "action_vol_down",
        ),
        QuickControlTile(
            label = "Mute",
            icon = Icons.AutoMirrored.Filled.VolumeOff,
            command = PhoneCommand.AdjustVolume("mute"),
            tag = "action_mute",
        ),
        QuickControlTile(
            label = "5m Timer",
            icon = Icons.Filled.Timer,
            command = PhoneCommand.SetTimer(300, "Lunar 5 min Timer"),
            tag = "action_timer",
        ),
        QuickControlTile(
            label = "Battery",
            icon = Icons.Filled.BatteryChargingFull,
            command = PhoneCommand.OpenSettings("battery"),
            tag = "action_battery",
        ),
        QuickControlTile(
            label = "Alarm 7AM",
            icon = Icons.Filled.Alarm,
            command = PhoneCommand.SetAlarm(7, 0, "Morning Alarm"),
            tag = "action_alarm",
        ),
        QuickControlTile(
            label = "Maps",
            icon = Icons.Filled.Map,
            command = PhoneCommand.OpenMaps("nearby"),
            tag = "action_maps",
        ),
        QuickControlTile(
            label = "Settings",
            icon = Icons.Filled.Settings,
            command = PhoneCommand.OpenSettings("main"),
            tag = "action_settings",
        ),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = NexisCharcoal,
        contentColor = NexisTextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Phone Controls",
                style = MaterialTheme.typography.headlineSmall,
                color = NexisTextPrimary,
            )
            Text(
                text = "Tap any control or say commands like \"turn on flashlight\", \"open YouTube\", or \"set timer 5 minutes\".",
                style = MaterialTheme.typography.bodySmall,
                color = NexisTextSecondary,
            )

            // Quick device control grid (3 columns x 4 rows)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                controls.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { item ->
                            Surface(
                                onClick = {
                                    onExecuteCommand(item.command)
                                    if (item.command !is PhoneCommand.Flashlight &&
                                        item.command !is PhoneCommand.AdjustVolume
                                    ) {
                                        onDismiss()
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = if (item.active) NexisOrangeContainer else NexisSurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (item.active) NexisOrangeBright else extras.borderColor,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(item.tag),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = if (item.active) NexisOrangeBright else NexisTextPrimary,
                                        modifier = Modifier.size(21.dp),
                                    )
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.active) NexisOrangeBright else NexisTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (installedApps.isNotEmpty()) {
                HorizontalDivider(color = NexisSurfaceHigh, thickness = 1.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = null,
                        tint = NexisOrangeBright,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Run Installed Apps (${installedApps.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = NexisTextPrimary,
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(installedApps, key = { it.packageName }) { app ->
                        Surface(
                            onClick = {
                                onLaunchApp(app)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = NexisSurfaceElevated,
                            border = BorderStroke(1.dp, extras.borderColor),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(NexisOrangeContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = app.label.take(1).uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NexisOrangeBright,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexisTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "Open",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NexisOrange,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

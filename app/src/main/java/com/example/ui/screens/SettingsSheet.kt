package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppState
import com.example.data.ColorMode
import com.example.data.WeightUnit
import com.example.multiplayer.hasNearbyPermissions
import com.example.multiplayer.requiredNearbyPermissions
import com.example.ui.components.AccentButton
import com.example.ui.components.BoardTopRestOffset
import com.example.ui.components.OutlinedPaperButton
import com.example.ui.components.PaperDivider
import com.example.ui.components.SegmentedControl
import com.example.ui.components.SegmentedControlDefaults
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.MarkerFamily
import com.example.ui.theme.ClipboardTheme
import java.time.LocalDate

/**
 * Settings rendered directly on the wooden backside of the clipboard (no paper sheet)
 * with the back of the steel clip riveted at the top. Keeps the desk/black background
 * visible above the board edge so only the clipboard turns over.
 */
@Composable
fun SettingsBoardBackContent(
    state: AppState,
    onFlipBack: () -> Unit,
    onToggleUnit: (WeightUnit) -> Unit,
    onChangeColorMode: (ColorMode) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Pair<Boolean, String>,
    onClearAll: () -> Unit,
    nearbyPermissionsGranted: Boolean? = null,
    onNearbyPermissionsUpdated: () -> Unit = {},
    isGuestMode: Boolean = false,
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    val boardInk = Color(0xFFFAF5EA)
    val boardInkMuted = Color(0xFFE7DAC5)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_board_back")
    ) {
        val clipWidth = (maxWidth * 0.40f).coerceIn(136.dp, 184.dp)

        val minBoardHeight = maxHeight

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val boardShape = RoundedCornerShape(22.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minBoardHeight)
                        .shadow(elevation = if (pal.isDark) 10.dp else 6.dp, shape = boardShape, clip = false)
                        .clip(boardShape)
                        .background(Brush.linearGradient(colors = listOf(pal.boardA, pal.boardB)), boardShape)
                        .border(1.dp, pal.boardEdge, boardShape)
                        .navigationBarsPadding()
                        .padding(top = topInset + 32.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = 4.dp)
                                    .graphicsLayer { rotationZ = -0.6f }
                            ) {
                                Text(
                                    text = "CLIPboard",
                                    fontFamily = MarkerFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 32.sp,
                                    lineHeight = 38.sp,
                                    color = boardInk
                                )
                                Text(
                                    text = "Calculate Loads, Inventory Plates",
                                    fontFamily = MarkerFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    color = boardInkMuted
                                )
                            }
                            IconButton(
                                onClick = onFlipBack,
                                modifier = Modifier.testTag("settings_flip_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = "Flip back to clipboard",
                                    tint = boardInkMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Text(
                            text = "Settings",
                            fontFamily = DmSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            color = boardInk
                        )

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = boardInk.copy(alpha = 0.22f)
                        )

                        SettingsContentBody(
                            state = state,
                            isGuestMode = isGuestMode,
                            onWoodBoard = true,
                            nearbyPermissionsGranted = nearbyPermissionsGranted,
                            onNearbyPermissionsUpdated = onNearbyPermissionsUpdated,
                            onToggleUnit = onToggleUnit,
                            onChangeColorMode = onChangeColorMode,
                            onExportJson = onExportJson,
                            onImportJson = onImportJson,
                            onClearAll = onClearAll
                        )
                    }
                }
            }

            BackOfClipboardClip(
                clipWidth = clipWidth,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topInset + BoardTopRestOffset)
            )
        }
    }
}

/**
 * Simplified back view of the low-profile clipboard clip: clean flat backing plate
 * seated inside the board edge with two simple rivets.
 */
@Composable
private fun BackOfClipboardClip(
    clipWidth: Dp,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    Canvas(
        modifier = modifier
            .width(clipWidth)
            .height(34.dp)
    ) {
        val w = size.width
        val plateTop = 2.dp.toPx()
        val plateH = 26.dp.toPx()
        val plateBottom = plateTop + plateH
        val plateInset = 6.dp.toPx()
        val plateW = (w - plateInset * 2f).coerceAtLeast(60.dp.toPx())
        val corner = 6.dp.toPx()
        val highlightAlpha = if (pal.isDark) 0.22f else 0.55f

        // Soft cast shadow on the wood
        drawRoundRect(
            color = Color.Black.copy(alpha = if (pal.isDark) 0.44f else 0.24f),
            topLeft = Offset(plateInset, plateTop + 2.5.dp.toPx()),
            size = Size(plateW, plateH + 0.5.dp.toPx()),
            cornerRadius = CornerRadius(corner, corner)
        )

        // Flat backing plate
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to pal.clipHi,
                    0.35f to pal.clipMid,
                    1.0f to pal.clipLo
                ),
                startY = plateTop,
                endY = plateBottom
            ),
            topLeft = Offset(plateInset, plateTop),
            size = Size(plateW, plateH),
            cornerRadius = CornerRadius(corner, corner)
        )
        drawLine(
            color = Color.White.copy(alpha = highlightAlpha),
            start = Offset(plateInset + corner, plateTop + 1.dp.toPx()),
            end = Offset(plateInset + plateW - corner, plateTop + 1.dp.toPx()),
            strokeWidth = 0.85.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = pal.clipEdge,
            topLeft = Offset(plateInset, plateTop),
            size = Size(plateW, plateH),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
        )

        // Twin simple rivets
        val midY = plateTop + plateH / 2f
        val rivetR = 2.8.dp.toPx()
        listOf(plateInset + 16.dp.toPx(), w - plateInset - 16.dp.toPx()).forEach { rx ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(pal.clipHi, pal.clipLo),
                    center = Offset(rx - 0.6.dp.toPx(), midY - 0.6.dp.toPx()),
                    radius = rivetR * 1.4f
                ),
                radius = rivetR,
                center = Offset(rx, midY)
            )
            drawCircle(
                color = pal.clipEdge,
                radius = rivetR,
                center = Offset(rx, midY),
                style = Stroke(width = 0.85.dp.toPx())
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: AppState,
    onDismiss: () -> Unit,
    onToggleUnit: (WeightUnit) -> Unit,
    onChangeColorMode: (ColorMode) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Pair<Boolean, String>,
    onClearAll: () -> Unit,
    nearbyPermissionsGranted: Boolean? = null,
    onNearbyPermissionsUpdated: () -> Unit = {},
    isGuestMode: Boolean = false
) {
    val pal = ClipboardTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = pal.surface,
        contentColor = pal.text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
                .testTag("settings_sheet"),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = pal.text
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("settings_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Settings", tint = pal.textMuted)
                }
            }

            PaperDivider()

            SettingsContentBody(
                state = state,
                isGuestMode = isGuestMode,
                onWoodBoard = false,
                nearbyPermissionsGranted = nearbyPermissionsGranted,
                onNearbyPermissionsUpdated = onNearbyPermissionsUpdated,
                onToggleUnit = onToggleUnit,
                onChangeColorMode = onChangeColorMode,
                onExportJson = onExportJson,
                onImportJson = onImportJson,
                onClearAll = onClearAll
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsContentBody(
    state: AppState,
    isGuestMode: Boolean,
    onWoodBoard: Boolean,
    nearbyPermissionsGranted: Boolean?,
    onNearbyPermissionsUpdated: () -> Unit,
    onToggleUnit: (WeightUnit) -> Unit,
    onChangeColorMode: (ColorMode) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Pair<Boolean, String>,
    onClearAll: () -> Unit
) {
    val pal = ClipboardTheme.palette
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var backupMsg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var confirmClearAll by remember { mutableStateOf(false) }
    var nearbyGranted by remember(context, nearbyPermissionsGranted) {
        mutableStateOf(nearbyPermissionsGranted ?: hasNearbyPermissions(context))
    }
    var nearbyAppSettingsHint by remember { mutableStateOf(false) }
    var nearbyPromptStartedMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = hasNearbyPermissions(context)
                nearbyGranted = nowGranted
                if (nowGranted) nearbyAppSettingsHint = false
                onNearbyPermissionsUpdated()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val nearbyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val nowGranted = hasNearbyPermissions(context)
        nearbyGranted = nowGranted
        onNearbyPermissionsUpdated()
        if (!nowGranted) {
            val activity = context.findActivity()
            val canShowRationale = activity != null && requiredNearbyPermissions().any { perm ->
                ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED &&
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
            }
            val elapsed = System.currentTimeMillis() - nearbyPromptStartedMs
            if (!canShowRationale || elapsed < 350L) {
                nearbyAppSettingsHint = true
            }
        } else {
            nearbyAppSettingsHint = false
        }
    }

    val primaryText = if (onWoodBoard) Color(0xFFFAF5EA) else pal.text
    val mutedText = if (onWoodBoard) Color(0xFFE7DAC5) else pal.textMuted
    val subtleText = if (onWoodBoard) Color(0xFFCBBBA2) else pal.textSubtle
    val dividerColor = if (onWoodBoard) Color(0xFFFAF5EA).copy(alpha = 0.22f) else pal.border
    val okColor = if (onWoodBoard) Color(0xFF7CE6B8) else pal.ok
    val dangerColor = if (onWoodBoard) Color(0xFFFFA5A5) else pal.danger
    val segColors = if (onWoodBoard) SegmentedControlDefaults.woodBoardColors() else SegmentedControlDefaults.paperColors()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportJson().toByteArray(Charsets.UTF_8))
                }
                backupMsg = true to "Exported JSON backup file."
            } catch (_: Exception) {
                backupMsg = false to "Could not save backup file."
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader().readText()
                }
                if (text != null) {
                    backupMsg = onImportJson(text)
                } else {
                    backupMsg = false to "Could not read JSON file."
                }
            } catch (_: Exception) {
                backupMsg = false to "Could not read JSON file."
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Theme selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Theme", fontFamily = DmSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = primaryText)
            Text(
                "Match your device automatically, or pick light or dark mode.",
                fontFamily = DmSansFamily,
                fontSize = 12.sp,
                color = mutedText
            )
            SegmentedControl(
                options = listOf(ColorMode.AUTO, ColorMode.LIGHT, ColorMode.DARK),
                selected = state.colorMode,
                label = { mode ->
                    when (mode) {
                        ColorMode.AUTO -> "Auto"
                        ColorMode.LIGHT -> "Light"
                        ColorMode.DARK -> "Dark"
                    }
                },
                icon = { mode ->
                    when (mode) {
                        ColorMode.AUTO -> Icons.Rounded.Smartphone
                        ColorMode.LIGHT -> Icons.Rounded.LightMode
                        ColorMode.DARK -> Icons.Rounded.DarkMode
                    }
                },
                onSelect = onChangeColorMode,
                colors = segColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
            )
        }

        HorizontalDivider(thickness = 1.dp, color = dividerColor)

        // Display unit
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Display unit", fontFamily = DmSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = primaryText)
            Text(
                "Auto-converts targets, increments, limits, and equipment between pounds and kilograms.",
                fontFamily = DmSansFamily,
                fontSize = 12.sp,
                color = mutedText
            )
            SegmentedControl(
                options = WeightUnit.entries,
                selected = state.unit,
                label = { it.wire.uppercase() },
                onSelect = onToggleUnit,
                colors = segColors,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 260.dp)
            )
        }

        HorizontalDivider(thickness = 1.dp, color = dividerColor)

        // Nearby P2P permissions
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Nearby P2P sharing",
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = primaryText
            )
            Text(
                text = if (nearbyGranted) {
                    "Enabled — ready for offline Bluetooth & Wi-Fi Direct session linking."
                } else {
                    "Disabled — only affects offline Bluetooth/Wi-Fi Direct linking. Wi-Fi LAN sync still works."
                },
                fontFamily = DmSansFamily,
                fontSize = 12.sp,
                color = if (nearbyGranted) okColor else mutedText,
                modifier = Modifier.testTag("settings_nearby_status")
            )
            if (!nearbyGranted) {
                if (nearbyAppSettingsHint) {
                    Text(
                        text = "Android blocked the permission popup. Open App Settings to allow Nearby devices.",
                        fontFamily = DmSansFamily,
                        fontSize = 12.sp,
                        color = dangerColor
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val requestNearby: () -> Unit = {
                        nearbyPromptStartedMs = System.currentTimeMillis()
                        nearbyPermissionLauncher.launch(requiredNearbyPermissions().toTypedArray())
                    }
                    val openAppSettings: () -> Unit = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        context.startActivity(intent)
                    }
                    if (onWoodBoard) {
                        BoardButton(
                            text = "Enable Nearby",
                            filled = true,
                            onClick = requestNearby,
                            leadingIcon = {
                                Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = Color(0xFF241E18), modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("settings_enable_nearby_button")
                        )
                        BoardButton(
                            text = "App Settings",
                            filled = false,
                            onClick = openAppSettings,
                            leadingIcon = {
                                Icon(Icons.Rounded.Settings, contentDescription = null, tint = primaryText, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("settings_app_settings_button")
                        )
                    } else {
                        AccentButton(
                            text = "Enable Nearby",
                            onClick = requestNearby,
                            leadingIcon = {
                                Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = pal.accentFg, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("settings_enable_nearby_button")
                        )
                        OutlinedPaperButton(
                            text = "App Settings",
                            onClick = openAppSettings,
                            leadingIcon = {
                                Icon(Icons.Rounded.Settings, contentDescription = null, tint = pal.text, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("settings_app_settings_button")
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = dividerColor)

        // Backup & restore (SAF zero-permission file picker)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Backup & restore", fontFamily = DmSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = primaryText)
            Text(
                text = if (isGuestMode) {
                    "Export still backs up your personal solo setup. Leave the hosted session before importing or clearing."
                } else {
                    "All changes save automatically on this device. Export a JSON file to back up or transfer your setup."
                },
                fontFamily = DmSansFamily,
                fontSize = 12.sp,
                color = mutedText
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onWoodBoard) {
                    BoardButton(
                        text = "Export JSON",
                        filled = true,
                        onClick = {
                            exportLauncher.launch("clipboard-backup-${LocalDate.now()}.json")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = Color(0xFF241E18), modifier = Modifier.size(16.dp))
                        }
                    )
                    BoardButton(
                        text = "Import JSON",
                        filled = false,
                        enabled = !isGuestMode,
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Upload,
                                contentDescription = null,
                                tint = if (isGuestMode) subtleText else primaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                } else {
                    AccentButton(
                        text = "Export JSON",
                        onClick = {
                            exportLauncher.launch("clipboard-backup-${LocalDate.now()}.json")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = pal.accentFg, modifier = Modifier.size(16.dp))
                        }
                    )
                    OutlinedPaperButton(
                        text = "Import JSON",
                        enabled = !isGuestMode,
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Upload,
                                contentDescription = null,
                                tint = if (isGuestMode) pal.textSubtle else pal.text,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = dividerColor)

        // Clear all data
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Clear all data", fontFamily = DmSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = primaryText)
            Text(
                text = if (isGuestMode) {
                    "Disabled while connected to a hosted workout."
                } else {
                    "Removes all plates, bars, dumbbell handles, weight stacks, and stations so you can start fresh."
                },
                fontFamily = DmSansFamily,
                fontSize = 12.sp,
                color = mutedText
            )
            if (confirmClearAll && !isGuestMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = pal.danger,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable {
                                onClearAll()
                                confirmClearAll = false
                                backupMsg = true to "Cleared all plates, equipment, and stations."
                            }
                    ) {
                        Text(
                            text = "Confirm clear",
                            fontFamily = DmSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    if (onWoodBoard) {
                        BoardButton(
                            text = "Cancel",
                            filled = false,
                            onClick = { confirmClearAll = false }
                        )
                    } else {
                        OutlinedPaperButton(
                            text = "Cancel",
                            onClick = { confirmClearAll = false }
                        )
                    }
                }
            } else {
                if (onWoodBoard) {
                    BoardButton(
                        text = "Clear all",
                        filled = false,
                        enabled = !isGuestMode,
                        isDanger = true,
                        onClick = { confirmClearAll = true },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = if (isGuestMode) subtleText else dangerColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                } else {
                    OutlinedPaperButton(
                        text = "Clear all",
                        enabled = !isGuestMode,
                        isDanger = true,
                        onClick = { confirmClearAll = true },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = if (isGuestMode) pal.textSubtle else pal.danger,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }

        backupMsg?.let { (ok, text) ->
            Text(
                text = text,
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = if (ok) okColor else dangerColor
            )
        }
    }
}

@Composable
private fun BoardButton(
    text: String,
    filled: Boolean,
    enabled: Boolean = true,
    isDanger: Boolean = false,
    onClick: () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cream = Color(0xFFFAF5EA)
    val darkInk = Color(0xFF241E18)
    val dangerTint = Color(0xFFFFA5A5)
    val bgColor = when {
        filled && enabled -> cream
        filled -> cream.copy(alpha = 0.45f)
        else -> Color.Black.copy(alpha = 0.22f)
    }
    val borderColor = when {
        filled -> Color.Transparent
        isDanger && enabled -> dangerTint.copy(alpha = 0.55f)
        else -> cream.copy(alpha = if (enabled) 0.35f else 0.16f)
    }
    val contentColor = when {
        filled -> darkInk
        !enabled -> cream.copy(alpha = 0.45f)
        isDanger -> dangerTint
        else -> cream
    }
    Surface(
        shape = CircleShape,
        color = bgColor,
        border = if (filled) null else BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            leadingIcon?.invoke()
            Text(
                text = text,
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = contentColor
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

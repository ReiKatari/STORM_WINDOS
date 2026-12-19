package com.stormwindos.emulator.ui.emulator.skin

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.ScreenRectConfig
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.StormPlatformDropdown
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState

@Composable
fun ConsoleSkinPickerDialog(
    initialSystem: ConsoleSystem,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(initialSystem) }
    var refreshTick by remember { mutableIntStateOf(0) }

    val chassisEnabled = WindosPrefs.enable3dChassisState.value
    val selectedKey = remember(activeTab, refreshTick) { WindosPrefs.getSkinKey(activeTab) }
    val dimming = remember(activeTab, refreshTick) { WindosPrefs.getSkinDimming(activeTab) }
    val skins = remember(activeTab) { WindosSkinId.skinsForSystem(activeTab) }

    StormModalDialog(
        onDismissRequest = onDismiss,
        showBottomBackButton = true,
        maxWidth = 720.dp,
        fillMaxHeightFraction = 1f,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            elevation = 20.dp,
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Devices, contentDescription = null, tint = colors.green, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.skin_title), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.skin_subtitle), color = colors.text2, fontSize = 11.sp)
                    }
                }

                // Master 3D Console Chassis Switch
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, if (chassisEnabled) colors.green.copy(alpha = 0.5f) else colors.line, RoundedCornerShape(12.dp))
                        .clickable { WindosPrefs.setEnable3dChassis(!chassisEnabled) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ctrl_enable_3d_chassis),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.ctrl_enable_3d_chassis_sub),
                            color = colors.text2,
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    WatermelonSwitch(
                        checked = chassisEnabled,
                        onCheckedChange = { WindosPrefs.setEnable3dChassis(it) },
                    )
                }
        val autoSkinBezel = WindosPrefs.autoSkinBezelOrientationState.value
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface2)
                .border(1.dp, if (autoSkinBezel) colors.green.copy(alpha = 0.6f) else colors.line, RoundedCornerShape(12.dp))
                .clickable { WindosPrefs.setAutoSkinBezelOrientation(!autoSkinBezel) }
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = stringResource(R.string.auto_skin_bezel_title),
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.auto_skin_bezel_sub),
                    color = colors.text2,
                    fontSize = 10.5.sp,
                )
            }
            WatermelonSwitch(
                checked = autoSkinBezel,
                onCheckedChange = { c -> WindosPrefs.setAutoSkinBezelOrientation(c) },
            )
        }
        // 3D Photorealistic Studio Editions (WebP assets/skins3d/<platform>/<style>.webp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Skin3DRepository.STYLES.forEach { style ->
                val is3dSel = chassisEnabled && selectedKey.equals(style, ignoreCase = true)
                Column(
                    modifier = Modifier
                        .width(96.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (is3dSel) colors.green.copy(alpha = 0.16f) else colors.surface2)
                        .border(
                            width = if (is3dSel) 1.8.dp else 1.dp,
                            color = if (is3dSel) colors.green else colors.line,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable {
                                    WindosPrefs.setSkinKey(activeTab, style)
                                    WindosPrefs.setEnable3dChassis(true)
                                    refreshTick++
                        }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.75f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0A0E17)),
                    ) {
                                SkinMiniPreview(
                                    skin = WindosSkinId.fromKey(null, activeTab),
                                    dimming = dimming,
                                    skinKeyOverride = style,
                                    modifier = Modifier.fillMaxSize(),
                                )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(Skin3DRepository.styleTitleRes(style)),
                        color = if (is3dSel) colors.green else colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 10.sp,
                        fontWeight = if (is3dSel) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        minLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 12.sp,
                    )
                }
            }
        }

                Spacer(Modifier.height(8.dp))

                // Unified Platform Dropdown with Bespoke Left Icon
                StormPlatformDropdown(
                    selectedSystem = activeTab,
                    onSelect = { activeTab = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                )

                // Dimming slider
                Column(
                    modifier = Modifier
                        .alpha(if (chassisEnabled) 1f else 0.45f)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(R.string.skin_brightness_fmt, activeTab.fullName), color = colors.text2, fontSize = 12.sp)
                        Text("$dimming%", color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = dimming.toFloat(),
                        enabled = chassisEnabled,
                        onValueChange = {
                            WindosPrefs.setSkinDimming(activeTab, it.toInt())
                            refreshTick++
                        },
                        valueRange = 20f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.green,
                            activeTrackColor = colors.green,
                            inactiveTrackColor = colors.surface3,
                        ),
                    )
                }

                // 2-Column Live Canvas Preview Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(skins, key = { "${activeTab.name}_${it.key}" }) { skin ->
                        val isSelected = if (skin == WindosSkinId.NONE) {
                            !chassisEnabled || selectedKey.equals("none", ignoreCase = true)
                        } else {
                            chassisEnabled && skin.key.equals(selectedKey, ignoreCase = true)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) colors.green.copy(alpha = 0.14f) else colors.surface2)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) colors.green else colors.line,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    WindosPrefs.setSkinKey(activeTab, skin.key)
                                    WindosPrefs.setEnable3dChassis(skin != WindosSkinId.NONE)
                                    refreshTick++
                                }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.15f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0A0E17))
                                    .border(0.8.dp, colors.line, RoundedCornerShape(10.dp)),
                            ) {
                                SkinMiniPreview(
                                    skin = skin,
                                    dimming = dimming,
                                    skinKeyOverride = if (skin == WindosSkinId.NONE) null else skin.key,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(colors.green),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (skin == WindosSkinId.NONE) stringResource(R.string.skin_none) else skin.localizedLabel(context),
                                color = if (isSelected) colors.green else colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                minLines = 2,
                                lineHeight = 14.sp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SkinMiniPreview(
    skin: WindosSkinId,
    dimming: Int,
    skinKeyOverride: String? = null,
    modifier: Modifier = Modifier,
) {
    val previewRect = remember {
        ScreenRectConfig(
            centerX = 0.50f,
            centerY = 0.45f,
            widthFraction = 0.78f,
            heightFraction = 0.66f,
        )
    }
    BoxWithConstraints(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val hw = w * previewRect.widthFraction
            val hh = h * previewRect.heightFraction
            val left = w * previewRect.centerX - hw / 2f
            val top = h * previewRect.centerY - hh / 2f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F2B46), Color(0xFF1D4E89), Color(0xFF38BDF8)),
                    startY = top,
                    endY = top + hh,
                ),
                topLeft = Offset(left, top),
                size = Size(hw, hh),
            )
        }
        ConsoleSkinOverlayView(
            skin = skin,
            screenRect = previewRect,
            isLandscape = false,
            dimmingPct = dimming,
            modifier = Modifier.fillMaxSize(),
            skinKeyOverride = skinKeyOverride,
        )
    }
}

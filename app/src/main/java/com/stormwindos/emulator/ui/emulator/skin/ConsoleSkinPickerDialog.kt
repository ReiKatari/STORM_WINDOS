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
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon

private enum class SkinSystemCategory(
    @StringRes val labelRes: Int,
    val systems: List<ConsoleSystem>,
) {
    IBM_PC_DOS(
        R.string.skin_category_ibm_pc,
        listOf(
            ConsoleSystem.MS_DOS,
            ConsoleSystem.IBM_PC,
            ConsoleSystem.IBM_PCJR,
            ConsoleSystem.TANDY_VIS,
            ConsoleSystem.FORTE_VFX1,
        ),
    ),
    MSX_FAMILY(
        R.string.windos_cat_msx_family,
        listOf(
            ConsoleSystem.MSX,
            ConsoleSystem.MSX2,
            ConsoleSystem.MSX2_PLUS,
            ConsoleSystem.MSX_TURBO_R,
        ),
    ),
    WORKSTATION(
        R.string.skin_category_workstation,
        listOf(
            ConsoleSystem.WINDOWS_3X,
            ConsoleSystem.WINDOWS_9X,
            ConsoleSystem.WINDOWS_NT,
            ConsoleSystem.WINDOWS_2000,
            ConsoleSystem.WINDOWS_XP,
            ConsoleSystem.IBM_OS2,
        ),
    ),
    SOVIET_PC(
        R.string.skin_category_soviet,
        listOf(
            ConsoleSystem.ISKRA_1030,
            ConsoleSystem.POISK,
            ConsoleSystem.ELEKTRONIKA_MS1502,
        ),
    ),
    ZEMMIX_SVI(
        R.string.skin_category_zemmix_svi,
        listOf(
            ConsoleSystem.DAEWOO_ZEMMIX,
            ConsoleSystem.SPECTRAVIDEO_SV318,
            ConsoleSystem.SPECTRAVIDEO_SV328,
        ),
    );

    companion object {
        fun forSystem(system: ConsoleSystem): SkinSystemCategory =
            entries.firstOrNull { system in it.systems } ?: IBM_PC_DOS
    }
}

@Composable
fun ConsoleSkinPickerDialog(
    initialSystem: ConsoleSystem,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    var activeCategory by remember { mutableStateOf(SkinSystemCategory.forSystem(initialSystem)) }
    var activeTab by remember { mutableStateOf(initialSystem) }
    var refreshTick by remember { mutableIntStateOf(0) }

    val chassisEnabled = WindosPrefs.enable3dChassisState.value
    val selectedKey = remember(activeTab, refreshTick) { WindosPrefs.getSkinKey(activeTab) }
    val dimming = remember(activeTab, refreshTick) { WindosPrefs.getSkinDimming(activeTab) }
    val skins = remember(activeTab) { WindosSkinId.skinsForSystem(activeTab) }

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 540.dp) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            elevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = colors.text2, modifier = Modifier.size(16.dp))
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

                Spacer(Modifier.height(8.dp))

                // 5 Hardware Category Tabs (21 Systems total, zero horizontal scrolling)
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                ) {
                    SkinSystemCategory.entries.chunked(2).forEach { catRow ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            catRow.forEach { cat ->
                                val selected = cat == activeCategory
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (selected) colors.green else colors.surface2)
                                        .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(9.dp))
                                        .clickable {
                                            activeCategory = cat
                                            if (activeTab !in cat.systems) {
                                                activeTab = cat.systems.first()
                                            }
                                        }
                                        .padding(vertical = 6.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(cat.labelRes),
                                        color = if (selected) Color(0xFF05060A) else colors.text,
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (catRow.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    // Systems inside active category
                    activeCategory.systems.chunked(2).forEach { rowSystems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowSystems.forEach { sys ->
                                val selected = sys == activeTab
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) colors.greenDim else colors.surface2)
                                        .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(8.dp))
                                        .clickable { activeTab = sys }
                                        .padding(vertical = 6.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = sys.fullName,
                                        color = if (selected) colors.green else colors.text,
                                        fontFamily = WatermelonMono,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (rowSystems.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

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
                        .weight(1f, fill = false)
                        .heightIn(max = 360.dp),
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
                                overflow = TextOverflow.Ellipsis,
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
private fun SkinMiniPreview(
    skin: WindosSkinId,
    dimming: Int,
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
            isLandscape = true,
            dimmingPct = dimming,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

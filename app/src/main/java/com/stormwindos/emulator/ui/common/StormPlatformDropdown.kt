package com.stormwindos.emulator.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.stormwindos.emulator.ui.common.StormPopupImmersiveEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.R
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomFilter
import com.stormwindos.emulator.sgw.SgwPlatform
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon

@DrawableRes
fun platformIconRes(system: ConsoleSystem?): Int = when (system) {
    null -> R.drawable.ic_plat_all
    ConsoleSystem.MS_DOS -> R.drawable.ic_plat_ms_dos
    ConsoleSystem.MSX -> R.drawable.ic_plat_msx
    ConsoleSystem.MSX2 -> R.drawable.ic_plat_msx2
    ConsoleSystem.MSX2_PLUS -> R.drawable.ic_plat_msx2_plus
    ConsoleSystem.MSX_TURBO_R -> R.drawable.ic_plat_msx_turbo_r
    ConsoleSystem.WINDOWS_3X -> R.drawable.ic_plat_windows_3x
    ConsoleSystem.WINDOWS_9X -> R.drawable.ic_plat_windows_9x
    ConsoleSystem.IBM_PCJR -> R.drawable.ic_plat_ibm_pcjr
    ConsoleSystem.TANDY_VIS -> R.drawable.ic_plat_tandy_vis
    ConsoleSystem.SPECTRAVIDEO_SV318 -> R.drawable.ic_plat_spectravideo
}

@DrawableRes
fun sgwPlatformIconRes(platform: SgwPlatform?): Int = when (platform) {
    null -> R.drawable.ic_plat_all
    SgwPlatform.MS_DOS -> R.drawable.ic_plat_ms_dos
    SgwPlatform.WINDOWS_3X -> R.drawable.ic_plat_windows_3x
    SgwPlatform.WINDOWS_9X -> R.drawable.ic_plat_windows_9x
    SgwPlatform.MSX -> R.drawable.ic_plat_msx
    SgwPlatform.MSX2 -> R.drawable.ic_plat_msx2
    SgwPlatform.MSX2_PLUS -> R.drawable.ic_plat_msx2_plus
    SgwPlatform.MSX_TURBO_R -> R.drawable.ic_plat_msx_turbo_r
    SgwPlatform.IBM_PCJR -> R.drawable.ic_plat_ibm_pcjr
    SgwPlatform.TANDY_VIS -> R.drawable.ic_plat_tandy_vis
    SgwPlatform.SPECTRAVIDEO_SV318 -> R.drawable.ic_plat_spectravideo
}

@DrawableRes
fun sgwRegionIconRes(regionCode: String?): Int {
    val norm = regionCode?.trim()?.uppercase(java.util.Locale.ROOT).orEmpty()
    return when (norm) {
        "", "ALL" -> R.drawable.ic_reg_all
        "US", "USA", "U" -> R.drawable.ic_reg_usa
        "EU", "EUR", "EUROPE", "E" -> R.drawable.ic_reg_eur
        "JP", "JPN", "JAPAN", "J" -> R.drawable.ic_reg_jpn
        "WW", "WORLD", "W", "WLD" -> R.drawable.ic_reg_ww
        "BR", "BRA", "BRAZIL" -> R.drawable.ic_reg_bra
        "KR", "KOR", "KOREA" -> R.drawable.ic_reg_kor
        else -> R.drawable.ic_reg_ww
    }
}

@DrawableRes
fun sgwSourceIconRes(sourceKey: String?): Int {
    val norm = sourceKey?.trim()?.uppercase(java.util.Locale.ROOT).orEmpty()
    return when {
        norm.isEmpty() || norm == "ALL" -> R.drawable.ic_src_all
        norm == "STORM_TEAM" || norm == "STORM TEAM" || norm.contains("STORM TEAM") || norm.contains("STORM_TEAM") -> R.drawable.ic_src_storm_team
        norm == "TRANSLATIONS" -> R.drawable.ic_cat_translations
        norm == "INSTALLED" -> R.drawable.ic_src_installed
        else -> R.drawable.ic_src_other_team
    }
}

@DrawableRes
fun romFilterIconRes(filter: RomFilter): Int? = when (filter) {
    RomFilter.ALL -> R.drawable.ic_cat_all_games
    RomFilter.FAVORITES -> R.drawable.ic_cat_favorites
    RomFilter.RECENTLY_PLAYED -> R.drawable.ic_cat_recent
    RomFilter.UNPLAYED -> R.drawable.ic_cat_unplayed
    RomFilter.HAS_SAVES -> R.drawable.ic_cat_saves
    RomFilter.RUS_TRANSLATIONS -> R.drawable.ic_cat_translations
    RomFilter.WITH_RETRO_ACHIEVEMENTS -> R.drawable.ic_cat_achievements
    RomFilter.EXO_COLLECTIONS -> R.drawable.ic_cat_all_games
    RomFilter.MS_DOS -> R.drawable.ic_plat_ms_dos
    RomFilter.MSX -> R.drawable.ic_plat_msx
    RomFilter.MSX2 -> R.drawable.ic_plat_msx2
    RomFilter.MSX2_PLUS -> R.drawable.ic_plat_msx2_plus
    RomFilter.MSX_TURBO_R -> R.drawable.ic_plat_msx_turbo_r
    RomFilter.WINDOWS_3X -> R.drawable.ic_plat_windows_3x
    RomFilter.WINDOWS_9X -> R.drawable.ic_plat_windows_9x
    RomFilter.IBM_PCJR -> R.drawable.ic_plat_ibm_pcjr
    RomFilter.TANDY_VIS -> R.drawable.ic_plat_tandy_vis
    RomFilter.SPECTRAVIDEO_SV318 -> R.drawable.ic_plat_spectravideo
}

data class StormDropdownOption<T>(
    val value: T,
    val label: String,
    @DrawableRes val iconRes: Int? = null,
    val vectorIcon: ImageVector? = null,
    val badgeText: String? = null,
    val accentColor: Color? = null,
)

@Composable
fun <T> StormIconDropdown(
    selectedValue: T,
    options: List<StormDropdownOption<T>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    titlePrefix: String? = null,
    iconSize: Dp = 22.dp,
    compact: Boolean = false,
    iconOnlyTrigger: Boolean = false,
) {
    val colors = watermelon
    var expanded by remember { mutableStateOf(false) }
    val selectedOption = options.firstOrNull { it.value == selectedValue } ?: options.firstOrNull()

    Box(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (iconOnlyTrigger) Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (iconOnlyTrigger) 40.dp else if (compact) 38.dp else 44.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.surface2)
                .border(1.dp, colors.green.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                .clickable { expanded = true }
                .padding(horizontal = if (iconOnlyTrigger) 8.dp else 12.dp, vertical = if (compact || iconOnlyTrigger) 6.dp else 8.dp),
        ) {
            if (iconOnlyTrigger) {
                if (selectedOption?.iconRes != null) {
                    Image(
                        painter = painterResource(selectedOption.iconRes),
                        contentDescription = selectedOption.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(24.dp),
                    )
                } else if (selectedOption?.vectorIcon != null) {
                    Icon(
                        imageVector = selectedOption.vectorIcon,
                        contentDescription = selectedOption.label,
                        tint = selectedOption.accentColor ?: colors.green,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                if (selectedOption?.iconRes != null) {
                    Image(
                        painter = painterResource(selectedOption.iconRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(iconSize),
                    )
                } else if (selectedOption?.vectorIcon != null) {
                    Icon(
                        imageVector = selectedOption.vectorIcon,
                        contentDescription = null,
                        tint = selectedOption.accentColor ?: colors.green,
                        modifier = Modifier.size(iconSize - 2.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (!titlePrefix.isNullOrBlank()) {
                        Text(
                            text = titlePrefix,
                            color = colors.text2,
                            fontFamily = WatermelonMono,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = selectedOption?.label.orEmpty(),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = if (compact) 12.5.sp else 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!selectedOption?.badgeText.isNullOrBlank()) {
                    Text(
                        text = selectedOption?.badgeText.orEmpty(),
                        color = colors.green,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(colors.surface)
                .border(1.dp, colors.line, RoundedCornerShape(10.dp)),
        ) {
            StormPopupImmersiveEffect()
            options.forEach { opt ->
                val isSelected = opt.value == selectedValue
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onSelect(opt.value)
                    },
                    modifier = Modifier.background(if (isSelected) colors.greenDim else Color.Transparent),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (opt.iconRes != null) {
                            Image(
                                painter = painterResource(opt.iconRes),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(22.dp),
                            )
                        } else if (opt.vectorIcon != null) {
                            Icon(
                                imageVector = opt.vectorIcon,
                                contentDescription = null,
                                tint = opt.accentColor ?: if (isSelected) colors.green else colors.text2,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = opt.label,
                            color = if (isSelected) colors.green else colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        if (!opt.badgeText.isNullOrBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = opt.badgeText,
                                color = if (isSelected) colors.green else colors.text2,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (isSelected) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = colors.green,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StormPlatformDropdown(
    selectedSystem: ConsoleSystem,
    onSelect: (ConsoleSystem) -> Unit,
    modifier: Modifier = Modifier,
    systems: List<ConsoleSystem> = ConsoleSystem.entries,
    titlePrefix: String? = null,
    compact: Boolean = false,
) {
    val options = remember(systems) {
        systems.map { sys ->
            StormDropdownOption(
                value = sys,
                label = sys.fullName,
                iconRes = platformIconRes(sys),
                accentColor = Color(sys.accentHex),
            )
        }
    }
    StormIconDropdown(
        selectedValue = selectedSystem,
        options = options,
        onSelect = onSelect,
        modifier = modifier,
        titlePrefix = titlePrefix,
        compact = compact,
    )
}

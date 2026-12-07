package com.stormwindos.emulator.ui.library

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.RomModTagExtractor
import com.stormwindos.emulator.sgw.SgwInstalledMeta
import com.stormwindos.emulator.sgw.SgwSourceKind
import com.stormwindos.emulator.sgw.SgwUpdateCandidate
import com.stormwindos.emulator.sgw.SgwUpdateReason
import com.stormwindos.emulator.sgw.SgwVersionMatcher
import com.stormwindos.emulator.ui.common.StormBoxArtAspectRatio
import com.stormwindos.emulator.ui.common.StormColorPill
import com.stormwindos.emulator.ui.common.StormCoverModPill
import com.stormwindos.emulator.ui.common.StormCoverPlatformPill
import com.stormwindos.emulator.ui.common.StormExoBadge
import com.stormwindos.emulator.ui.common.rememberStormPillPalette
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonColors
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import java.io.File
import java.util.Locale
import kotlin.math.absoluteValue

fun platformPillColor(system: ConsoleSystem): Color = Color(system.accentHex).copy(alpha = 0.90f)

private fun systemMiniMonogram(system: ConsoleSystem): String = when (system) {
    ConsoleSystem.MS_DOS -> "DOS"
    ConsoleSystem.MSX -> "MSX"
    ConsoleSystem.MSX2 -> "M2"
    ConsoleSystem.MSX2_PLUS -> "M2+"
    ConsoleSystem.MSX_TURBO_R -> "TR"
    ConsoleSystem.WINDOWS_3X -> "3x"
    ConsoleSystem.WINDOWS_9X -> "9x"
    ConsoleSystem.IBM_PC -> "PC"
    ConsoleSystem.IBM_PCJR -> "JR"
    ConsoleSystem.TANDY_VIS -> "VIS"
    ConsoleSystem.FORTE_VFX1 -> "VR"
    ConsoleSystem.ISKRA_1030 -> "ISK"
    ConsoleSystem.POISK -> "PSK"
    ConsoleSystem.ELEKTRONIKA_MS1502 -> "MS"
    ConsoleSystem.WINDOWS_NT -> "NT"
    ConsoleSystem.WINDOWS_2000 -> "2K"
    ConsoleSystem.WINDOWS_XP -> "XP"
    ConsoleSystem.IBM_OS2 -> "OS2"
    ConsoleSystem.DAEWOO_ZEMMIX -> "ZMX"
    ConsoleSystem.SPECTRAVIDEO_SV318 -> "318"
    ConsoleSystem.SPECTRAVIDEO_SV328 -> "328"
}

@Composable
fun RomMiniIcon(
    rom: RomEntry,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    val accent = Color(rom.system.accentHex)
    val monogram = remember(rom.system) { systemMiniMonogram(rom.system) }
    Box(
        modifier = modifier
            .size(size)
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.95f),
                        accent.copy(alpha = 0.72f),
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = monogram,
            color = Color.White,
            fontFamily = Manrope,
            fontSize = if (monogram.length >= 3) 6.5.sp else 7.5.sp,
            lineHeight = 8.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )
    }
}

fun resolveRomRegionBadge(rom: RomEntry): Pair<String, String> {
    val regions = SgwVersionMatcher.extractRegionsFromRom(null, rom.fileName, rom.title)
    val candidate = regions.firstOrNull().orEmpty()
    return mapRegionToFlagAndCode(candidate)
}

private fun mapRegionToFlagAndCode(region: String): Pair<String, String> {
    return when (region.trim().uppercase(Locale.ROOT)) {
        "US", "USA" -> "\uD83C\uDDFA\uD83C\uDDF8" to "USA"
        "EU", "EUR", "EUROPE" -> "\uD83C\uDDEA\uD83C\uDDFA" to "EUR"
        "JP", "JPN", "JAPAN" -> "\uD83C\uDDEF\uD83C\uDDF5" to "JPN"
        "RU", "RUS", "RUSSIA" -> "\uD83C\uDDF7\uD83C\uDDFA" to "RUS"
        "AU", "AUS", "AUSTRALIA" -> "\uD83C\uDDE6\uD83C\uDDFA" to "AUS"
        "KR", "KOR", "KOREA" -> "\uD83C\uDDF0\uD83C\uDDF7" to "KOR"
        "CN", "CHN", "CHINA" -> "\uD83C\uDDE8\uD83C\uDDF3" to "CHN"
        "DE", "GER", "GERMANY" -> "\uD83C\uDDE9\uD83C\uDDEA" to "GER"
        "FR", "FRA", "FRANCE" -> "\uD83C\uDDEB\uD83C\uDDF7" to "FRA"
        "IT", "ITA", "ITALY" -> "\uD83C\uDDEE\uD83C\uDDF9" to "ITA"
        "ES", "SPA", "SPAIN" -> "\uD83C\uDDEA\uD83C\uDDF8" to "SPA"
        else -> "\uD83C\uDF10" to "WW"
    }
}

fun fallbackGradient(title: String): Brush {
    val hash = title.hashCode()
    val h1 = (hash.absoluteValue % 360).toFloat()
    val h2 = ((hash / 360).absoluteValue % 360).toFloat()
    return Brush.linearGradient(listOf(Color.hsl(h1, 0.65f, 0.44f), Color.hsl(h2, 0.58f, 0.24f)))
}

fun formatPlayTime(
    seconds: Long,
    hoursUnit: String = "h",
    minutesUnit: String = "m",
): String {
    if (seconds < 60L) return ""
    val mins = seconds / 60L
    val hours = mins / 60L
    val remMins = mins % 60L
    return if (hours > 0L) "${hours}${hoursUnit} ${remMins}${minutesUnit}" else "${remMins}${minutesUnit}"
}

fun resolveRomVersionLabel(rom: RomEntry, installedMeta: SgwInstalledMeta?): String {
    val baseVer = installedMeta?.version
        ?.let(SgwVersionMatcher::stripVersionPrefix)
        ?.takeIf { it.isNotBlank() }
    if (baseVer != null) return baseVer
    return SgwVersionMatcher.extractVersion(rom.fileName)
        ?.let(SgwVersionMatcher::stripVersionPrefix)
        ?.takeIf { it.isNotBlank() }
        ?: "1.0"
}

@Composable
fun RegionBadge(
    flag: String,
    code: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.40f))
            .padding(horizontal = 4.dp, vertical = 1.5.dp),
    ) {
        Text(
            text = flag,
            fontSize = 10.5.sp,
            lineHeight = 11.5.sp,
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = code,
            color = Color.White,
            fontFamily = WatermelonMono,
            fontSize = 8.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
        )
    }
}

@Composable
fun PlatformBadge(
    system: ConsoleSystem,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 8.5.sp,
) {
    val bgColor = platformPillColor(system)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(
            text = system.label,
            color = Color.White,
            fontFamily = Manrope,
            fontSize = fontSize,
            lineHeight = fontSize * 1.15f,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
fun RaTrophyBadge(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 8.sp,
    iconSize: Dp = 10.dp,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xD90F172A))
            .border(0.7.dp, WatermelonColors.gold.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = WatermelonColors.gold,
                modifier = Modifier.size(iconSize),
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = "RA",
                color = WatermelonColors.gold,
                fontFamily = WatermelonMono,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RomGridCard(
    rom: RomEntry,
    boxArtPath: String?,
    installedMeta: SgwInstalledMeta? = null,
    hasRaAchievements: Boolean = false,
    gameUpdate: SgwUpdateCandidate? = null,
    showPlatformBadge: Boolean = WindosPrefs.showPlatformBadgeState.value,
    showRegionBadge: Boolean = WindosPrefs.showRegionBadgeState.value,
    showHardwareBadge: Boolean = WindosPrefs.showHardwareBadgeState.value,
    showRaBadge: Boolean = WindosPrefs.showRaBadgeState.value,
    onSgwBadgeClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val cardStyle = WindosPrefs.cardStyleState.value
    val title = rom.title

    val corner = when (cardStyle) {
        "3d_boxart" -> 5.dp
        "flat_minimal" -> 2.dp
        "solid" -> 12.dp
        else -> 14.dp
    }
    val shape = RoundedCornerShape(corner)
    val shadowElev = when (cardStyle) {
        "3d_boxart" -> 12.dp
        "flat_minimal" -> 0.dp
        "solid" -> 4.dp
        else -> 6.dp
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else if (focused) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "card_scale",
    )

    val (regFlag, regCode) = remember(rom.fileName, rom.title) { resolveRomRegionBadge(rom) }
    val isTranslated = remember(rom.fileName, rom.modTag, installedMeta) {
        SgwVersionMatcher.hasTranslationMarker(rom.fileName) ||
            SgwVersionMatcher.hasTranslationMarker(rom.modTag) ||
            installedMeta?.sourceKind == SgwSourceKind.TRANSLATION.name ||
            installedMeta?.isStormTeam == true
    }
    val versionLabel = remember(rom.fileName, installedMeta) { resolveRomVersionLabel(rom, installedMeta) }
    val modLabel = remember(rom.fileName, rom.title, rom.modTag) {
        val tags = RomModTagExtractor.extractModTags(rom.fileName, rom.title, rom.modTag)
        tags.firstOrNull { RomModTagExtractor.isRussianModTag(it) }
            ?: tags.firstOrNull()
            ?: rom.modTag.takeIf { it.isNotBlank() }
    }
    val showLegacyRus = isTranslated && modLabel == null
    val isExoRom = rom.isExo || rom.isExoCollection

    var artLoaded by remember(boxArtPath) { mutableStateOf(false) }
    val bgGradient = remember(title) { fallbackGradient(title) }
    val showUpdateBadge = gameUpdate != null && gameUpdate.updateReason != SgwUpdateReason.RUSSIAN_TRANSLATION_AVAILABLE
    val topBadgeGap = if (showUpdateBadge) 21.dp else 7.dp

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .fillMaxWidth()
            .aspectRatio(StormBoxArtAspectRatio)
            .shadow(shadowElev, shape)
            .clip(shape)
            .background(bgGradient)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress,
            ),
    ) {
        if (!boxArtPath.isNullOrBlank()) {
            val imageRequest = remember(boxArtPath) {
                ImageRequest.Builder(context)
                    .data(File(boxArtPath))
                    .size(400, 400)
                    .allowRgb565(true)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                onSuccess = { artLoaded = true },
                onError = { artLoaded = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (!artLoaded) {
            val initials = remember(title, rom.system) {
                title.split(' ', '-', ':', '_').filter { it.isNotBlank() && it.first().isLetterOrDigit() }.take(2)
                    .joinToString("") { it.take(1).uppercase() }.ifBlank { rom.system.label }
            }
            Text(
                text = initials,
                color = Color.White.copy(alpha = 0.28f),
                fontFamily = SpaceGrotesk,
                fontSize = if (initials.length <= 2) 38.sp else 26.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        when (cardStyle) {
            "3d_boxart" -> {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(10.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.65f),
                                    Color.Black.copy(alpha = 0.40f),
                                    Color.White.copy(alpha = 0.35f),
                                    Color.Transparent,
                                )
                            )
                        ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.30f),
                                    Color.White.copy(alpha = 0.05f),
                                    Color.Transparent,
                                )
                            )
                        ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = if (focused) 2.5.dp else 1.5.dp,
                            color = if (focused) colors.red else Color.White.copy(alpha = 0.40f),
                            shape = shape,
                        ),
                )
            }
            "solid" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = if (focused) 2.5.dp else 1.2.dp,
                            color = if (focused) colors.red else colors.line,
                            shape = shape,
                        ),
                )
            }
            "flat_minimal" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = if (focused) 2.5.dp else 1.dp,
                            color = if (focused) colors.red else colors.line,
                            shape = shape,
                        ),
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)
                            )
                        ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = if (focused) 2.5.dp else 1.2.dp,
                            color = if (focused) colors.red else Color.White.copy(alpha = 0.22f),
                            shape = shape,
                        ),
                )
            }
        }

        if (showUpdateBadge) {
            val badgeShape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .clip(badgeShape)
                    .background(Color(0xD90A101C))
                    .border(0.85.dp, colors.green.copy(alpha = 0.85f), badgeShape)
                    .let { m -> if (onSgwBadgeClick != null) m.clickable(onClick = onSgwBadgeClick) else m }
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdateAlt,
                        contentDescription = null,
                        tint = colors.green,
                        modifier = Modifier.size(9.dp),
                    )
                    Text(
                        text = stringResource(R.string.sgw_badge_update),
                        color = Color.White,
                        fontFamily = Manrope,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        maxLines = 1,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(start = 7.dp, end = 7.dp, top = topBadgeGap, bottom = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (showPlatformBadge) {
                StormCoverPlatformPill(
                    text = rom.system.fullName,
                    accent = platformPillColor(rom.system),
                    modifier = Modifier.fillMaxWidth(0.96f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (showRegionBadge) {
                        RegionBadge(flag = regFlag, code = regCode)
                    }
                    if (showHardwareBadge && isExoRom) {
                        StormExoBadge(compact = false)
                    }
                    if (showHardwareBadge && modLabel != null) {
                        StormCoverModPill(
                            text = modLabel,
                            compact = false,
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (rom.isFavorite) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = WatermelonColors.favoriteStar,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    if (showHardwareBadge) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xD90F172A))
                                .border(0.7.dp, Color(0x9900E5FF), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = versionLabel,
                                color = Color(0xFF00E5FF),
                                fontFamily = WatermelonMono,
                                fontSize = 8.5.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    if (hasRaAchievements && showRaBadge) {
                        RaTrophyBadge()
                    }
                }
            }
        }

        val hoursUnit = stringResource(R.string.unit_hours_short)
        val minutesUnit = stringResource(R.string.unit_minutes_short)

        if (!artLoaded) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                    .padding(start = 8.dp, end = 8.dp, top = 20.dp, bottom = 7.dp),
            ) {
                if (showLegacyRus && showHardwareBadge) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(bottom = 3.dp),
                    ) {
                        StormCoverPlatformPill(
                            text = stringResource(R.string.sgw_badge_rus),
                            accent = Color(0xD9059669),
                        )
                    }
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val pt = formatPlayTime(rom.playTimeSeconds, hoursUnit, minutesUnit)
                if (pt.isNotEmpty()) {
                    Text(
                        text = pt,
                        color = Color.White.copy(alpha = 0.80f),
                        fontFamily = WatermelonMono,
                        fontSize = 8.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else if (showLegacyRus && showHardwareBadge) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(7.dp),
            ) {
                StormCoverPlatformPill(
                    text = stringResource(R.string.sgw_badge_rus),
                    accent = Color(0xD9059669),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RomListRow(
    rom: RomEntry,
    boxArtPath: String?,
    installedMeta: SgwInstalledMeta? = null,
    hasRaAchievements: Boolean = false,
    gameUpdate: SgwUpdateCandidate? = null,
    showPlatformBadge: Boolean = WindosPrefs.showPlatformBadgeState.value,
    showRegionBadge: Boolean = WindosPrefs.showRegionBadgeState.value,
    showHardwareBadge: Boolean = WindosPrefs.showHardwareBadgeState.value,
    showRaBadge: Boolean = WindosPrefs.showRaBadgeState.value,
    onSgwBadgeClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onOpenDetails: () -> Unit = onLongPress,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val pills = rememberStormPillPalette()
    val context = LocalContext.current
    val cardStyle = WindosPrefs.cardStyleState.value
    val cornerRadius = when (cardStyle) {
        "3d_boxart" -> 4.dp
        "flat_minimal" -> 0.dp
        "solid" -> 8.dp
        else -> 10.dp
    }
    val shape = RoundedCornerShape(cornerRadius)
    val borderWidth = when (cardStyle) {
        "3d_boxart" -> 1.2.dp
        "flat_minimal" -> 0.5.dp
        else -> 0.75.dp
    }
    val borderColor = when (cardStyle) {
        "3d_boxart" -> Color.White.copy(alpha = 0.22f)
        else -> colors.line
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "list_row_press",
    )

    val title = rom.title
    val (regFlag, regCode) = remember(rom.fileName, rom.title) { resolveRomRegionBadge(rom) }
    val isTranslated = remember(rom.fileName, rom.modTag, installedMeta) {
        SgwVersionMatcher.hasTranslationMarker(rom.fileName) ||
            SgwVersionMatcher.hasTranslationMarker(rom.modTag) ||
            installedMeta?.sourceKind == SgwSourceKind.TRANSLATION.name ||
            installedMeta?.isStormTeam == true
    }
    val versionLabel = remember(rom.fileName, installedMeta) { resolveRomVersionLabel(rom, installedMeta) }
    val modLabel = remember(rom.fileName, rom.title, rom.modTag) {
        val tags = RomModTagExtractor.extractModTags(rom.fileName, rom.title, rom.modTag)
        tags.firstOrNull { RomModTagExtractor.isRussianModTag(it) }
            ?: tags.firstOrNull()
            ?: rom.modTag.takeIf { it.isNotBlank() }
    }
    val isExoRom = rom.isExo || rom.isExoCollection

    val hoursUnit = stringResource(R.string.unit_hours_short)
    val minutesUnit = stringResource(R.string.unit_minutes_short)
    val playTime = remember(rom.playTimeSeconds, hoursUnit, minutesUnit) {
        formatPlayTime(rom.playTimeSeconds, hoursUnit, minutesUnit)
    }
    val showUpdateBadge = gameUpdate != null && gameUpdate.updateReason != SgwUpdateReason.RUSSIAN_TRANSLATION_AVAILABLE
    val ext = remember(rom.fileName) { File(rom.fileName).extension.uppercase(Locale.ROOT) }
    val subtitle = remember(rom.system, ext, installedMeta?.translatorTeam) {
        listOfNotNull(
            rom.system.fullName,
            ext.takeIf { it.isNotBlank() },
            installedMeta?.translatorTeam?.takeIf { it.isNotBlank() },
        ).joinToString(" | ")
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(colors.surface)
            .border(borderWidth, borderColor, shape)
            .then(if (focused) Modifier.border(2.5.dp, colors.red, shape) else Modifier)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = if (showUpdateBadge) 15.dp else 7.dp, bottom = 7.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .aspectRatio(StormBoxArtAspectRatio)
                    .clip(RoundedCornerShape(7.dp))
                    .background(remember(title) { fallbackGradient(title) }),
                contentAlignment = Alignment.Center,
            ) {
                if (!boxArtPath.isNullOrBlank()) {
                    val imageRequest = remember(boxArtPath) {
                        ImageRequest.Builder(context)
                            .data(File(boxArtPath))
                            .size(240, 240)
                            .allowRgb565(true)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val initials = remember(title) {
                        title.split(' ', '-', ':', '_').filter { it.isNotBlank() && it.first().isLetterOrDigit() }.take(2)
                            .joinToString("") { it.take(1).uppercase() }.ifBlank { "PC" }
                    }
                    Text(
                        text = initials,
                        color = Color.White,
                        fontFamily = Manrope,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (showHardwareBadge && isExoRom) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        StormExoBadge(compact = true)
                    }
                }

                if (rom.isFavorite) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = WatermelonColors.favoriteStar,
                            modifier = Modifier.size(10.dp),
                        )
                    }
                }

                if (showHardwareBadge && modLabel != null) {
                    StormCoverModPill(
                        text = modLabel,
                        compact = true,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 2.dp, end = 2.dp, bottom = 2.dp),
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.5.sp,
                    lineHeight = 17.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = colors.text3,
                        fontFamily = Manrope,
                        fontSize = 11.5.sp,
                        lineHeight = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (hasRaAchievements && showRaBadge) {
                        RaTrophyBadge(fontSize = 7.5.sp, iconSize = 9.dp)
                    }
                    if (versionLabel.isNotBlank()) {
                        StormColorPill(
                            text = versionLabel,
                            bg = pills.cyanBg,
                            textColor = pills.cyanText,
                            fontSize = 9.sp,
                            mono = true,
                            horizontalPadding = 5.dp,
                            verticalPadding = 1.5.dp,
                        )
                    }
                }
                if (showRegionBadge) {
                    StormColorPill(
                        text = "$regFlag $regCode",
                        bg = pills.blueBg,
                        textColor = pills.blueText,
                        fontSize = 8.5.sp,
                    )
                }
                if (showHardwareBadge && isTranslated && modLabel == null) {
                    StormColorPill(
                        text = stringResource(R.string.sgw_badge_rus),
                        bg = pills.emeraldBg,
                        textColor = pills.emeraldText,
                        fontSize = 8.5.sp,
                    )
                }
                if (playTime.isNotBlank()) {
                    Text(
                        text = playTime,
                        color = colors.text3,
                        fontFamily = WatermelonMono,
                        fontSize = 9.sp,
                    )
                }
            }

            IconButton(
                onClick = onOpenDetails,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = null,
                    tint = colors.text3,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        if (showUpdateBadge) {
            val badgeShape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .clip(badgeShape)
                    .background(colors.surface2.copy(alpha = 0.94f))
                    .background(colors.green.copy(alpha = 0.16f))
                    .border(0.85.dp, colors.green.copy(alpha = 0.70f), badgeShape)
                    .let { m -> if (onSgwBadgeClick != null) m.clickable(onClick = onSgwBadgeClick) else m }
                    .padding(horizontal = 8.dp, vertical = 1.5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdateAlt,
                        contentDescription = null,
                        tint = colors.green,
                        modifier = Modifier.size(9.dp),
                    )
                    Text(
                        text = stringResource(R.string.sgw_badge_update),
                        color = colors.green,
                        fontFamily = Manrope,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

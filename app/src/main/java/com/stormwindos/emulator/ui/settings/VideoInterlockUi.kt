package com.stormwindos.emulator.ui.settings

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import ru.stormgames.windos.NativeCore

private val InterlockAmber = Color(0xFFF59E0B)

data class VideoInterlockState(
    val hasActiveSlangp: Boolean,
    val activeSlangpName: String = "",
    val isMaxCompiler: Boolean,
    val effectiveFilter: Int,
    val fsrMode: Int,
    val isVulkan: Boolean,
    val displayRefreshHz: Float,
    val fsrQualityMode: Int = 1,
    val fsrSharpnessPct: Int = 35,
) {
    val builtinFiltersLocked: Boolean get() = hasActiveSlangp
    val fsr3Locked: Boolean get() = hasActiveSlangp || isMaxCompiler
    val fsrParamsLocked: Boolean get() = hasActiveSlangp || fsrMode == 0
    val isFsrFilter: Boolean get() = fsrMode > 0
    val showVulkanLowHzWarning: Boolean get() = !isMaxCompiler && isVulkan && displayRefreshHz < 85f
}

fun computeVideoInterlockState(
    activeSlangpPath: String,
    effectiveFilter: Int,
    fsrMode: Int = WindosPrefs.fsrModeState.intValue,
    isVulkan: Boolean = WindosPrefs.rendererBackendState.intValue == 1,
    displayRefreshHz: Float = 60f,
    fsrQualityMode: Int = WindosPrefs.fsrQualityState.intValue,
    fsrSharpness: Float = WindosPrefs.rcasSharpnessState.value,
): VideoInterlockState {
    val hasSlangp = activeSlangpPath.isNotBlank()
    val slangpName = activeSlangpPath.substringAfterLast('/').substringAfterLast('\\').trim()
    val isMax = WindosPrefs.getEffectiveCompilerMode() == NativeCore.COMPILER_ULTRA
    return VideoInterlockState(
        hasActiveSlangp = hasSlangp,
        activeSlangpName = slangpName,
        isMaxCompiler = isMax,
        effectiveFilter = effectiveFilter,
        fsrMode = fsrMode.coerceIn(0, 2),
        isVulkan = isVulkan,
        displayRefreshHz = displayRefreshHz,
        fsrQualityMode = fsrQualityMode.coerceIn(0, 5),
        fsrSharpnessPct = (fsrSharpness * 100f).toInt().coerceIn(0, 100),
    )
}

@Composable
private fun formatFsrActiveSummary(state: VideoInterlockState): String {
    val modeLabel = stringResource(
        if (state.fsrMode == 2) R.string.filter_fsr3 else R.string.filter_fsr1,
    )
    val qualityRes = when (state.fsrQualityMode.coerceIn(0, 5)) {
        0 -> R.string.vid_fsr_q_native
        1 -> R.string.vid_fsr_q_super
        2 -> R.string.vid_fsr_q_quality
        3 -> R.string.vid_fsr_q_balanced
        4 -> R.string.vid_fsr_q_performance
        else -> R.string.vid_fsr_q_ultra_perf
    }
    val qualityLabel = stringResource(qualityRes)
    return "$modeLabel - $qualityLabel, ${state.fsrSharpnessPct}%"
}

fun readDisplayRefreshHz(context: Context): Float = runCatching {
    val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    dm?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 60f
}.getOrDefault(60f)

fun applyBalancedCompilerProfile(context: Context) {
    WindosPrefs.setStormCompilerProfile(NativeCore.COMPILER_PROFILE_BALANCED)
    PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        .edit()
        .putString("storm_compiler_profile", NativeCore.COMPILER_PROFILE_BALANCED)
        .putInt("storm_compiler_mode", NativeCore.COMPILER_BALANCED)
        .putBoolean("enable_storm_compiler", true)
        .apply()
}

@Composable
fun VideoInterlockBanner(
    state: VideoInterlockState,
    compact: Boolean = false,
    onClearSlangp: () -> Unit,
    onSwitchToBalanced: () -> Unit,
) {
    val colors = watermelon
    val fsrSummary = formatFsrActiveSummary(state)
    val (accent, icon, message, actionLabel, onAction) = when {
        state.hasActiveSlangp -> {
            val baseMsg = stringResource(R.string.video_interlock_banner_slangp)
            val msgWithFile = if (state.activeSlangpName.isNotBlank()) {
                "$baseMsg (${state.activeSlangpName})"
            } else {
                baseMsg
            }
            BannerSpec(
                accent = InterlockAmber,
                icon = Icons.Filled.Lock,
                message = msgWithFile,
                actionLabel = stringResource(R.string.video_interlock_clear_slangp),
                onAction = onClearSlangp,
            )
        }
        state.isMaxCompiler -> BannerSpec(
            accent = InterlockAmber,
            icon = Icons.Filled.Lock,
            message = stringResource(R.string.video_interlock_banner_max_perf),
            actionLabel = stringResource(R.string.video_interlock_switch_balanced),
            onAction = onSwitchToBalanced,
        )
        state.isFsrFilter && state.isVulkan -> BannerSpec(
            accent = InterlockAmber,
            icon = Icons.Filled.Warning,
            message = stringResource(R.string.video_interlock_banner_fsr_vulkan_fmt, fsrSummary),
            actionLabel = null,
            onAction = null,
        )
        state.isFsrFilter -> BannerSpec(
            accent = colors.green,
            icon = Icons.Filled.CheckCircle,
            message = stringResource(R.string.video_interlock_banner_fsr_gles_fmt, fsrSummary),
            actionLabel = null,
            onAction = null,
        )
        else -> BannerSpec(
            accent = colors.text2,
            icon = Icons.Filled.Info,
            message = stringResource(R.string.video_interlock_banner_builtin),
            actionLabel = null,
            onAction = null,
        )
    }

    val isNeutral = !state.hasActiveSlangp && !state.isMaxCompiler && !state.isFsrFilter
    val bgColor = if (isNeutral) colors.surface2 else accent.copy(alpha = 0.13f)
    val borderColor = if (isNeutral) colors.line else accent.copy(alpha = 0.55f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 8.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = message,
                color = if (isNeutral) colors.text2 else colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = if (compact) 11.sp else 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.2f))
                    .border(1.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = actionLabel,
                    color = accent,
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun VideoInterlockCompactLine(
    state: VideoInterlockState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    val fsrSummary = formatFsrActiveSummary(state)
    val (accent, icon, text) = when {
        state.hasActiveSlangp -> {
            val baseMsg = stringResource(R.string.video_interlock_banner_slangp)
            val msgWithFile = if (state.activeSlangpName.isNotBlank()) {
                "$baseMsg (${state.activeSlangpName})"
            } else {
                baseMsg
            }
            Triple(InterlockAmber, Icons.Filled.Lock, msgWithFile)
        }
        state.isMaxCompiler -> Triple(
            InterlockAmber,
            Icons.Filled.Lock,
            stringResource(R.string.video_interlock_banner_max_perf),
        )
        state.isFsrFilter && state.isVulkan -> Triple(
            InterlockAmber,
            Icons.Filled.Warning,
            stringResource(R.string.video_interlock_banner_fsr_vulkan_fmt, fsrSummary),
        )
        state.isFsrFilter -> Triple(
            colors.green,
            Icons.Filled.CheckCircle,
            stringResource(R.string.video_interlock_banner_fsr_gles_fmt, fsrSummary),
        )
        else -> Triple(
            colors.text2,
            Icons.Filled.Info,
            stringResource(R.string.video_interlock_banner_builtin),
        )
    }
    val isNeutral = !state.hasActiveSlangp && !state.isMaxCompiler && !state.isFsrFilter

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isNeutral) colors.surface2 else accent.copy(alpha = 0.13f))
            .border(1.dp, if (isNeutral) colors.line else accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            color = if (isNeutral) colors.text2 else colors.text,
            fontFamily = WatermelonMono,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun InterlockInlineHint(
    message: String,
    actionLabel: String? = null,
    isWarning: Boolean = false,
    onAction: (() -> Unit)? = null,
) {
    val colors = watermelon
    val tint = if (isWarning) InterlockAmber else colors.text2
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isWarning) InterlockAmber.copy(alpha = 0.12f) else colors.surface2)
            .border(1.dp, if (isWarning) InterlockAmber.copy(alpha = 0.5f) else colors.line, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Icon(
            imageVector = if (isWarning) Icons.Filled.Lock else Icons.Filled.Info,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = message,
            color = if (isWarning) colors.text else colors.text2,
            fontSize = 11.sp,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(InterlockAmber.copy(alpha = 0.2f))
                    .border(1.dp, InterlockAmber.copy(alpha = 0.8f), RoundedCornerShape(7.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = actionLabel,
                    color = InterlockAmber,
                    fontFamily = SpaceGrotesk,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private data class BannerSpec(
    val accent: Color,
    val icon: ImageVector,
    val message: String,
    val actionLabel: String?,
    val onAction: (() -> Unit)?,
)

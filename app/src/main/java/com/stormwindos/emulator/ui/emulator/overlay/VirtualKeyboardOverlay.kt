package com.stormwindos.emulator.ui.emulator.overlay

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.R
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import ru.stormgames.windos.NativeCore
import java.util.Locale

private data class VKeySpec(
    val label: String,
    val retroKey: Int,
    val unicodeChar: Int = 0,
    val weight: Float = 1f,
    val specialCode: Int = 0,
    val isSticky: Boolean = false,
)

private const val KEY_ACTION_HIDE = -1
private const val KEY_ACTION_LANG = -2
private const val KEY_ACTION_SPECIAL = -3

private fun isMsxOrSviSystem(system: ConsoleSystem): Boolean =
    system.isMsx || system == ConsoleSystem.SPECTRAVIDEO_SV318

@Composable
fun VirtualKeyboardOverlay(
    system: ConsoleSystem,
    onSendRetroKey: (retroKey: Int, pressed: Boolean, unicodeChar: Int) -> Unit,
    onSendSpecialKey: (Int) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(system.accentHex)
    val haptic = LocalHapticFeedback.current
    var isCyrillic by remember(system) { mutableStateOf(false) }
    var shiftLocked by remember { mutableStateOf(false) }
    val hideLabel = stringResource(R.string.close).take(4).uppercase(Locale.getDefault())
    val spaceLabel = stringResource(R.string.kbd_space_key)
    val langToggleLabel = if (isCyrillic) "LAT" else stringResource(R.string.kbd_alt_layout_key)

    val rows = remember(system, isCyrillic, shiftLocked, hideLabel, spaceLabel, langToggleLabel) {
        val topRow = buildList {
            add(VKeySpec("ESC", NativeCore.RETROK_ESCAPE, 27))
            when {
                system.isWindows -> {
                    add(VKeySpec("F1", NativeCore.RETROK_F1))
                    add(VKeySpec("F5", NativeCore.RETROK_F5))
                    add(VKeySpec("A+TAB", KEY_ACTION_SPECIAL, specialCode = 2, weight = 1.25f))
                    add(VKeySpec("CAD", KEY_ACTION_SPECIAL, specialCode = 1, weight = 1.2f))
                    add(VKeySpec("WIN", KEY_ACTION_SPECIAL, specialCode = 3))
                }
                isMsxOrSviSystem(system) -> {
                    add(VKeySpec("F1", NativeCore.RETROK_F1))
                    add(VKeySpec("F2", NativeCore.RETROK_F2))
                    add(VKeySpec("F3", NativeCore.RETROK_F3))
                    add(VKeySpec("GRAPH", NativeCore.RETROK_LALT, weight = 1.25f))
                    add(VKeySpec("CODE", NativeCore.RETROK_RALT, weight = 1.15f))
                    add(VKeySpec("STOP", NativeCore.RETROK_BREAK))
                }
                system == ConsoleSystem.TANDY_VIS -> {
                    add(VKeySpec("1", NativeCore.KEY_A.let { '1'.code }, '1'.code))
                    add(VKeySpec("2", '2'.code, '2'.code))
                    add(VKeySpec("3", '3'.code, '3'.code))
                    add(VKeySpec("MENU", NativeCore.RETROK_F10, weight = 1.2f))
                    add(VKeySpec("PAUSE", NativeCore.RETROK_PAUSE, weight = 1.2f))
                }
                system == ConsoleSystem.IBM_PCJR -> {
                    add(VKeySpec("FN", NativeCore.RETROK_RCTRL, weight = 1.1f))
                    add(VKeySpec("F1", NativeCore.RETROK_F1))
                    add(VKeySpec("F2", NativeCore.RETROK_F2))
                    add(VKeySpec("F3", NativeCore.RETROK_F3))
                    add(VKeySpec("F5", NativeCore.RETROK_F5))
                    add(VKeySpec("F10", NativeCore.RETROK_F10))
                }
                else -> {
                    add(VKeySpec("F1", NativeCore.RETROK_F1))
                    add(VKeySpec("F2", NativeCore.RETROK_F2))
                    add(VKeySpec("F3", NativeCore.RETROK_F3))
                    add(VKeySpec("F5", NativeCore.RETROK_F5))
                    add(VKeySpec("F8", NativeCore.RETROK_F8))
                    add(VKeySpec("F10", NativeCore.RETROK_F10))
                }
            }
            add(VKeySpec("DEL", NativeCore.RETROK_DELETE, 127))
            add(VKeySpec(langToggleLabel, KEY_ACTION_LANG, weight = 1.1f))
            add(VKeySpec(hideLabel, KEY_ACTION_HIDE, weight = 1.15f))
        }

        val numRow = listOf(
            VKeySpec("1", '1'.code, '1'.code),
            VKeySpec("2", '2'.code, '2'.code),
            VKeySpec("3", '3'.code, '3'.code),
            VKeySpec("4", '4'.code, '4'.code),
            VKeySpec("5", '5'.code, '5'.code),
            VKeySpec("6", '6'.code, '6'.code),
            VKeySpec("7", '7'.code, '7'.code),
            VKeySpec("8", '8'.code, '8'.code),
            VKeySpec("9", '9'.code, '9'.code),
            VKeySpec("0", '0'.code, '0'.code),
            VKeySpec("BKSP", NativeCore.RETROK_BACKSPACE, 8, weight = 1.45f),
        )

        val alphaRow1 = if (isCyrillic) {
            listOf(
                VKeySpec("Й", 'q'.code, 'й'.code),
                VKeySpec("Ц", 'w'.code, 'ц'.code),
                VKeySpec("У", 'e'.code, 'у'.code),
                VKeySpec("К", 'r'.code, 'к'.code),
                VKeySpec("Е", 't'.code, 'е'.code),
                VKeySpec("Н", 'y'.code, 'н'.code),
                VKeySpec("Г", 'u'.code, 'г'.code),
                VKeySpec("Ш", 'i'.code, 'ш'.code),
                VKeySpec("Щ", 'o'.code, 'щ'.code),
                VKeySpec("З", 'p'.code, 'з'.code),
                VKeySpec("Х", '['.code, 'х'.code),
            )
        } else {
            listOf(
                VKeySpec("Q", 'q'.code, if (shiftLocked) 'Q'.code else 'q'.code),
                VKeySpec("W", 'w'.code, if (shiftLocked) 'W'.code else 'w'.code),
                VKeySpec("E", 'e'.code, if (shiftLocked) 'E'.code else 'e'.code),
                VKeySpec("R", 'r'.code, if (shiftLocked) 'R'.code else 'r'.code),
                VKeySpec("T", 't'.code, if (shiftLocked) 'T'.code else 't'.code),
                VKeySpec("Y", 'y'.code, if (shiftLocked) 'Y'.code else 'y'.code),
                VKeySpec("U", 'u'.code, if (shiftLocked) 'U'.code else 'u'.code),
                VKeySpec("I", 'i'.code, if (shiftLocked) 'I'.code else 'i'.code),
                VKeySpec("O", 'o'.code, if (shiftLocked) 'O'.code else 'o'.code),
                VKeySpec("P", 'p'.code, if (shiftLocked) 'P'.code else 'p'.code),
                VKeySpec("\\", '\\'.code, '\\'.code),
            )
        }

        val alphaRow2 = if (isCyrillic) {
            listOf(
                VKeySpec("Ф", 'a'.code, 'ф'.code),
                VKeySpec("Ы", 's'.code, 'ы'.code),
                VKeySpec("В", 'd'.code, 'в'.code),
                VKeySpec("А", 'f'.code, 'а'.code),
                VKeySpec("П", 'g'.code, 'п'.code),
                VKeySpec("Р", 'h'.code, 'р'.code),
                VKeySpec("О", 'j'.code, 'о'.code),
                VKeySpec("Л", 'k'.code, 'л'.code),
                VKeySpec("Д", 'l'.code, 'д'.code),
                VKeySpec("Ж", ';'.code, 'ж'.code),
                VKeySpec("Э", '\''.code, 'э'.code),
                VKeySpec("ENT", NativeCore.RETROK_RETURN, 13, weight = 1.35f),
            )
        } else {
            listOf(
                VKeySpec("A", 'a'.code, if (shiftLocked) 'A'.code else 'a'.code),
                VKeySpec("S", 's'.code, if (shiftLocked) 'S'.code else 's'.code),
                VKeySpec("D", 'd'.code, if (shiftLocked) 'D'.code else 'd'.code),
                VKeySpec("F", 'f'.code, if (shiftLocked) 'F'.code else 'f'.code),
                VKeySpec("G", 'g'.code, if (shiftLocked) 'G'.code else 'g'.code),
                VKeySpec("H", 'h'.code, if (shiftLocked) 'H'.code else 'h'.code),
                VKeySpec("J", 'j'.code, if (shiftLocked) 'J'.code else 'j'.code),
                VKeySpec("K", 'k'.code, if (shiftLocked) 'K'.code else 'k'.code),
                VKeySpec("L", 'l'.code, if (shiftLocked) 'L'.code else 'l'.code),
                VKeySpec(":", ';'.code, ':'.code),
                VKeySpec("ENT", NativeCore.RETROK_RETURN, 13, weight = 1.55f),
            )
        }

        val alphaRow3 = if (isCyrillic) {
            listOf(
                VKeySpec("SHFT", NativeCore.RETROK_LSHIFT, 0, weight = 1.3f, isSticky = true),
                VKeySpec("Я", 'z'.code, 'я'.code),
                VKeySpec("Ч", 'x'.code, 'ч'.code),
                VKeySpec("С", 'c'.code, 'с'.code),
                VKeySpec("М", 'v'.code, 'м'.code),
                VKeySpec("И", 'b'.code, 'и'.code),
                VKeySpec("Т", 'n'.code, 'т'.code),
                VKeySpec("Ь", 'm'.code, 'ь'.code),
                VKeySpec("Б", ','.code, 'б'.code),
                VKeySpec("Ю", '.'.code, 'ю'.code),
                VKeySpec("▲", NativeCore.RETROK_UP),
            )
        } else {
            listOf(
                VKeySpec("SHFT", NativeCore.RETROK_LSHIFT, 0, weight = 1.3f, isSticky = true),
                VKeySpec("Z", 'z'.code, if (shiftLocked) 'Z'.code else 'z'.code),
                VKeySpec("X", 'x'.code, if (shiftLocked) 'X'.code else 'x'.code),
                VKeySpec("C", 'c'.code, if (shiftLocked) 'C'.code else 'c'.code),
                VKeySpec("V", 'v'.code, if (shiftLocked) 'V'.code else 'v'.code),
                VKeySpec("B", 'b'.code, if (shiftLocked) 'B'.code else 'b'.code),
                VKeySpec("N", 'n'.code, if (shiftLocked) 'N'.code else 'n'.code),
                VKeySpec("M", 'm'.code, if (shiftLocked) 'M'.code else 'm'.code),
                VKeySpec(".", '.'.code, '.'.code),
                VKeySpec("/", '/'.code, '/'.code),
                VKeySpec("▲", NativeCore.RETROK_UP),
            )
        }

        val bottomRow = listOf(
            VKeySpec("CTRL", NativeCore.RETROK_LCTRL, 0, weight = 1.2f),
            VKeySpec("ALT", NativeCore.RETROK_LALT, 0, weight = 1.1f),
            VKeySpec("TAB", NativeCore.RETROK_TAB, 9, weight = 1.1f),
            VKeySpec(spaceLabel, NativeCore.RETROK_SPACE, 32, weight = 3.2f),
            VKeySpec("-", '-'.code, '-'.code),
            VKeySpec("◀", NativeCore.RETROK_LEFT),
            VKeySpec("▼", NativeCore.RETROK_DOWN),
            VKeySpec("▶", NativeCore.RETROK_RIGHT),
        )

        listOf(topRow, numRow, alphaRow1, alphaRow2, alphaRow3, bottomRow)
    }

    Column(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xF00B101D), Color(0xFA060912)),
                ),
            )
            .border(1.2.dp, accent.copy(alpha = 0.60f), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {}
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        val latestOnSendRetroKey by rememberUpdatedState(onSendRetroKey)
        val latestOnSendSpecialKey by rememberUpdatedState(onSendSpecialKey)
        val latestOnClose by rememberUpdatedState(onClose)

        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (key in row) {
                    when (key.retroKey) {
                        KEY_ACTION_HIDE -> {
                            StylizedActionCap(
                                label = key.label,
                                bgColor = Color(0xFF7F1D1D),
                                borderColor = Color(0xFFEF4444),
                                modifier = Modifier.weight(key.weight),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnClose()
                                },
                            )
                        }

                        KEY_ACTION_LANG -> {
                            StylizedActionCap(
                                label = key.label,
                                bgColor = if (isCyrillic) accent.copy(alpha = 0.35f) else Color(0xFF172033),
                                borderColor = accent,
                                modifier = Modifier.weight(key.weight),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isCyrillic = !isCyrillic
                                },
                            )
                        }

                        KEY_ACTION_SPECIAL -> {
                            StylizedActionCap(
                                label = key.label,
                                bgColor = Color(0xFF17253B),
                                borderColor = Color(0xFF38BDF8),
                                modifier = Modifier.weight(key.weight),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnSendSpecialKey(key.specialCode)
                                },
                            )
                        }

                        else -> {
                            var down by remember(key.label, isCyrillic) { mutableStateOf(false) }
                            val active = down || (key.isSticky && shiftLocked)
                            val keyScale by animateFloatAsState(
                                targetValue = if (down) 0.90f else 1f,
                                animationSpec = tween(durationMillis = 60),
                                label = "vkScale",
                            )
                            val keyBg by animateColorAsState(
                                targetValue = if (active) accent.copy(alpha = 0.92f) else Color(0xFF182032),
                                animationSpec = tween(durationMillis = 60),
                                label = "vkBg",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(key.weight)
                                    .graphicsLayer(scaleX = keyScale, scaleY = keyScale)
                                    .shadow(if (down) 0.dp else 2.dp, RoundedCornerShape(8.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (active) keyBg
                                        else Color(0xFF151C2D),
                                    )
                                    .border(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) Color.White else accent.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .pointerInput(key.retroKey, key.unicodeChar, key.isSticky, isCyrillic) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val ev = awaitPointerEvent()
                                                val isPressed = ev.changes.any { it.pressed }
                                                if (isPressed != down) {
                                                    down = isPressed
                                                    if (isPressed) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    if (key.isSticky) {
                                                        if (isPressed) {
                                                            val nextShift = !shiftLocked
                                                            shiftLocked = nextShift
                                                            latestOnSendRetroKey(key.retroKey, nextShift, 0)
                                                        }
                                                    } else {
                                                        latestOnSendRetroKey(key.retroKey, isPressed, key.unicodeChar)
                                                    }
                                                }
                                                ev.changes.forEach { it.consume() }
                                            }
                                        }
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = key.label,
                                    color = if (active) Color(0xFF06080E) else Color.White,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StylizedActionCap(
    label: String,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .shadow(2.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontFamily = SpaceGrotesk,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

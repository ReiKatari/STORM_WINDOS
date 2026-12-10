package com.stormwindos.emulator.ui.emulator.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.R
import com.stormwindos.emulator.model.ConsoleSystem
import ru.stormgames.windos.NativeCore

private data class VKeySpec(
    val label: String,
    val retroKey: Int,
    val unicodeChar: Int = 0,
    val weight: Float = 1f,
    val specialCode: Int = 0,
)

private const val KEY_ACTION_HIDE = -1
private const val KEY_ACTION_LANG = -2
private const val KEY_ACTION_SPECIAL = -3

private fun isSovietSystem(system: ConsoleSystem): Boolean = false

private fun isWorkstationSystem(system: ConsoleSystem): Boolean = system.isWindows

private fun isMsxLikeSystem(system: ConsoleSystem): Boolean =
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
    var isCyrillic by remember(system) { mutableStateOf(isSovietSystem(system)) }
    val hideLabel = stringResource(R.string.close)

    val rows = remember(system, isCyrillic, hideLabel) {
        val topRow = buildList {
            add(VKeySpec("ESC", NativeCore.RETROK_ESCAPE, 27))
            add(VKeySpec("F1", NativeCore.RETROK_F1))
            add(VKeySpec("F2", NativeCore.RETROK_F2))
            add(VKeySpec("F3", NativeCore.RETROK_F3))
            add(VKeySpec("F5", NativeCore.RETROK_F5))
            if (isWorkstationSystem(system)) {
                add(VKeySpec("CAD", KEY_ACTION_SPECIAL, specialCode = 1, weight = 1.2f))
                add(VKeySpec("WIN", KEY_ACTION_SPECIAL, specialCode = 3))
            } else if (isMsxLikeSystem(system)) {
                add(VKeySpec("GRAPH", NativeCore.RETROK_LALT, weight = 1.2f))
                add(VKeySpec("STOP", NativeCore.RETROK_F1))
            } else {
                add(VKeySpec("F8", NativeCore.RETROK_F8))
                add(VKeySpec("F10", NativeCore.RETROK_F10))
            }
            add(VKeySpec("DEL", NativeCore.RETROK_DELETE, 127))
            add(VKeySpec(if (isCyrillic) "LAT" else "РУС", KEY_ACTION_LANG, weight = 1.15f))
            add(VKeySpec(hideLabel.take(4).uppercase(), KEY_ACTION_HIDE, weight = 1.15f))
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
            VKeySpec("BKSP", NativeCore.RETROK_BACKSPACE, 8, weight = 1.4f),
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
                VKeySpec("Q", 'q'.code, 'q'.code),
                VKeySpec("W", 'w'.code, 'w'.code),
                VKeySpec("E", 'e'.code, 'e'.code),
                VKeySpec("R", 'r'.code, 'r'.code),
                VKeySpec("T", 't'.code, 't'.code),
                VKeySpec("Y", 'y'.code, 'y'.code),
                VKeySpec("U", 'u'.code, 'u'.code),
                VKeySpec("I", 'i'.code, 'i'.code),
                VKeySpec("O", 'o'.code, 'o'.code),
                VKeySpec("P", 'p'.code, 'p'.code),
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
                VKeySpec("A", 'a'.code, 'a'.code),
                VKeySpec("S", 's'.code, 's'.code),
                VKeySpec("D", 'd'.code, 'd'.code),
                VKeySpec("F", 'f'.code, 'f'.code),
                VKeySpec("G", 'g'.code, 'g'.code),
                VKeySpec("H", 'h'.code, 'h'.code),
                VKeySpec("J", 'j'.code, 'j'.code),
                VKeySpec("K", 'k'.code, 'k'.code),
                VKeySpec("L", 'l'.code, 'l'.code),
                VKeySpec(":", ':'.code, ':'.code),
                VKeySpec("ENT", NativeCore.RETROK_RETURN, 13, weight = 1.5f),
            )
        }

        val alphaRow3 = if (isCyrillic) {
            listOf(
                VKeySpec("SHFT", NativeCore.RETROK_LSHIFT, 0, weight = 1.3f),
                VKeySpec("Я", 'z'.code, 'я'.code),
                VKeySpec("Ч", 'x'.code, 'ч'.code),
                VKeySpec("С", 'c'.code, 'с'.code),
                VKeySpec("М", 'v'.code, 'м'.code),
                VKeySpec("И", 'b'.code, 'и'.code),
                VKeySpec("Т", 'n'.code, 'т'.code),
                VKeySpec("Ь", 'm'.code, 'ь'.code),
                VKeySpec("Б", ','.code, 'б'.code),
                VKeySpec("Ю", '.'.code, 'ю'.code),
                VKeySpec("UP", NativeCore.RETROK_UP),
            )
        } else {
            listOf(
                VKeySpec("SHFT", NativeCore.RETROK_LSHIFT, 0, weight = 1.3f),
                VKeySpec("Z", 'z'.code, 'z'.code),
                VKeySpec("X", 'x'.code, 'x'.code),
                VKeySpec("C", 'c'.code, 'c'.code),
                VKeySpec("V", 'v'.code, 'v'.code),
                VKeySpec("B", 'b'.code, 'b'.code),
                VKeySpec("N", 'n'.code, 'n'.code),
                VKeySpec("M", 'm'.code, 'm'.code),
                VKeySpec(".", '.'.code, '.'.code),
                VKeySpec("/", '/'.code, '/'.code),
                VKeySpec("UP", NativeCore.RETROK_UP),
            )
        }

        val bottomRow = listOf(
            VKeySpec("CTRL", NativeCore.RETROK_LCTRL, 0, weight = 1.2f),
            VKeySpec("ALT", NativeCore.RETROK_LALT, 0, weight = 1.1f),
            VKeySpec("TAB", NativeCore.RETROK_TAB, 9, weight = 1.1f),
            VKeySpec(if (isCyrillic) "ПРОБЕЛ" else "SPACE", NativeCore.RETROK_SPACE, 32, weight = 3.2f),
            VKeySpec("-", '-'.code, '-'.code),
            VKeySpec("LEFT", NativeCore.RETROK_LEFT),
            VKeySpec("DOWN", NativeCore.RETROK_DOWN),
            VKeySpec("RGHT", NativeCore.RETROK_RIGHT),
        )

        listOf(topRow, numRow, alphaRow1, alphaRow2, alphaRow3, bottomRow)
    }

    Column(
        modifier = modifier
            .background(Color(0xEC100C20))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { /* absorb backdrop taps without blocking child keys */ }
            .padding(horizontal = 6.dp, vertical = 8.dp),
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
                            Box(
                                modifier = Modifier
                                    .weight(key.weight)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color(0xFF7F1D1D))
                                    .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(7.dp))
                                    .clickable { latestOnClose() }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(key.label, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        KEY_ACTION_LANG -> {
                            Box(
                                modifier = Modifier
                                    .weight(key.weight)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isCyrillic) accent.copy(alpha = 0.35f) else Color(0xFF1D1836))
                                    .border(1.dp, accent, RoundedCornerShape(7.dp))
                                    .clickable { isCyrillic = !isCyrillic }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(key.label, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        KEY_ACTION_SPECIAL -> {
                            Box(
                                modifier = Modifier
                                    .weight(key.weight)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color(0xFF1E293B))
                                    .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(7.dp))
                                    .clickable { latestOnSendSpecialKey(key.specialCode) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(key.label, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        else -> {
                            var down by remember(key.label, isCyrillic) { mutableStateOf(false) }
                            val keyScale by animateFloatAsState(
                                targetValue = if (down) 0.90f else 1f,
                                animationSpec = tween(durationMillis = 65),
                                label = "vkScale",
                            )
                            val keyBg by animateColorAsState(
                                targetValue = if (down) accent.copy(alpha = 0.92f) else Color(0xFF1D1836),
                                animationSpec = tween(durationMillis = 65),
                                label = "vkBg",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(key.weight)
                                    .graphicsLayer(scaleX = keyScale, scaleY = keyScale)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(keyBg)
                                    .border(if (down) 1.5.dp else 1.dp, if (down) Color.White else accent.copy(alpha = 0.50f), RoundedCornerShape(7.dp))
                                    .pointerInput(key.retroKey, key.unicodeChar, isCyrillic) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val ev = awaitPointerEvent()
                                                val isPressed = ev.changes.any { it.pressed }
                                                if (isPressed != down) {
                                                    down = isPressed
                                                    latestOnSendRetroKey(key.retroKey, isPressed, key.unicodeChar)
                                                }
                                                ev.changes.forEach { it.consume() }
                                            }
                                        }
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    key.label,
                                    color = if (down) Color(0xFF06080E) else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = if (down) FontWeight.ExtraBold else FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

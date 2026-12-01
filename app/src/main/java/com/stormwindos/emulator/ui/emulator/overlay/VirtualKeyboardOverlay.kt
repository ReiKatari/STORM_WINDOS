package com.stormwindos.emulator.ui.emulator.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.model.ConsoleSystem
import ru.stormgames.windos.NativeCore

private data class VKeySpec(
    val label: String,
    val retroKey: Int,
    val unicodeChar: Int = 0,
    val weight: Float = 1f,
)

@Composable
fun VirtualKeyboardOverlay(
    system: ConsoleSystem,
    onSendRetroKey: (retroKey: Int, pressed: Boolean, unicodeChar: Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(system.accentHex)
    val rows = remember(system) {
        listOf(
            listOf(
                VKeySpec("ESC", NativeCore.RETROK_ESCAPE, 27),
                VKeySpec("F1", NativeCore.RETROK_F1),
                VKeySpec("F2", NativeCore.RETROK_F2),
                VKeySpec("F3", NativeCore.RETROK_F3),
                VKeySpec("F4", NativeCore.RETROK_F4),
                VKeySpec("F5", NativeCore.RETROK_F5),
                VKeySpec("F8", NativeCore.RETROK_F8),
                VKeySpec("F10", NativeCore.RETROK_F10),
                VKeySpec("DEL", NativeCore.RETROK_DELETE, 127),
                VKeySpec("HIDE", -1),
            ),
            listOf(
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
            ),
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
            ),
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
            ),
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
            ),
            listOf(
                VKeySpec("CTRL", NativeCore.RETROK_LCTRL, 0, weight = 1.2f),
                VKeySpec("ALT", NativeCore.RETROK_LALT, 0, weight = 1.1f),
                VKeySpec("TAB", NativeCore.RETROK_TAB, 9, weight = 1.1f),
                VKeySpec("SPACE", NativeCore.RETROK_SPACE, 32, weight = 3.2f),
                VKeySpec("-", '-'.code, '-'.code),
                VKeySpec("LEFT", NativeCore.RETROK_LEFT),
                VKeySpec("DOWN", NativeCore.RETROK_DOWN),
                VKeySpec("RGHT", NativeCore.RETROK_RIGHT),
            ),
        )
    }

    Column(
        modifier = modifier
            .background(Color(0xEC100C20))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (key in row) {
                    if (key.retroKey == -1) {
                        Box(
                            modifier = Modifier
                                .weight(key.weight)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF7F1D1D))
                                .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(7.dp))
                                .clickable(onClick = onClose)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(key.label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        var down by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .weight(key.weight)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (down) accent else Color(0xFF1D1836))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                                .pointerInput(key.retroKey) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val isPressed = ev.changes.any { it.pressed }
                                            if (isPressed != down) {
                                                down = isPressed
                                                onSendRetroKey(key.retroKey, isPressed, key.unicodeChar)
                                            }
                                        }
                                    }
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(key.label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

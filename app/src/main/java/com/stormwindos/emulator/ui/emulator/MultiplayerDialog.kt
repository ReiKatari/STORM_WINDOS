package com.stormwindos.emulator.ui.emulator

import com.stormwindos.emulator.netplay.UnifiedNetplay4ModeSection
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.R
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.WatermelonCard
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import ru.stormgames.windos.NativeCore

data class WindosNetplayStatus(
    val active: Boolean = false,
    val modeLabel: String = "",
    val peerEndpoint: String = "",
    val statusText: String = "",
)

@Composable
fun MultiplayerPanelContent(
    nativeHandle: Long = 0L,
    onApplyNetplayOption: ((key: String, value: String?) -> Unit)? = null,
) {
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context.applicationContext) }

    var selectedCategory by remember { mutableIntStateOf(prefs.getInt("netplay_mode", 0)) } // 0=DOS IPX, 1=Serial Null-Modem, 2=MSX Netplay, 3=Loopback
    var roomName by remember { mutableStateOf(prefs.getString("netplay_room", "STORM-LAN") ?: "STORM-LAN") }
    var hostIp by remember { mutableStateOf(prefs.getString("netplay_host_ip", "192.168.1.100") ?: "192.168.1.100") }
    var portStr by remember { mutableStateOf(prefs.getInt("netplay_port", 213).toString()) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isConnected by remember { mutableStateOf(false) }

    fun saveNetplayPrefs(mode: Int, room: String, ip: String, port: Int) {
        prefs.edit()
            .putInt("netplay_mode", mode)
            .putString("netplay_room", room)
            .putString("netplay_host_ip", ip)
            .putInt("netplay_port", port)
            .apply()
    }

    val fieldColors = TextFieldDefaults.outlinedTextFieldColors(
        textColor = colors.text,
        cursorColor = colors.green,
        focusedBorderColor = colors.green,
        unfocusedBorderColor = colors.line,
        focusedLabelColor = colors.green,
        unfocusedLabelColor = colors.text2,
        backgroundColor = colors.surface2,
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        UnifiedNetplay4ModeSection(nativeHandle = nativeHandle, romTitle = "DOS / MSX")

        // Live Status Card
        WatermelonCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (isConnected) Color(0xFF22C55E) else colors.red),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isConnected) {
                            "${stringResource(R.string.vk_mgr_active_badge)}: $roomName"
                        } else {
                            stringResource(R.string.mp_status_disconnected)
                        },
                        color = colors.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                    )
                    if (isConnected) {
                        Text(
                            text = "${hostIp.ifBlank { "0.0.0.0" }}:$portStr",
                            color = colors.green,
                            fontFamily = WatermelonMono,
                            fontSize = 11.sp,
                        )
                    }
                }
                if (isConnected) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.red.copy(alpha = 0.2f))
                            .border(1.dp, colors.red, RoundedCornerShape(9.dp))
                            .clickable {
                                isConnected = false
                                if (nativeHandle != 0L) {
                                    NativeCore.nativeSetCoreOption(nativeHandle, "dosbox_pure_ipx", "false")
                                }
                                onApplyNetplayOption?.invoke("dosbox_pure_ipx", "false")
                                feedback = context.getString(R.string.mp_status_disconnected)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LinkOff, contentDescription = null, tint = colors.red, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.mp_disconnect), color = colors.red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Mode Selection (Clean vertical cards, zero horizontal scrolling)
        val modes: List<Triple<Int, ImageVector, String>> = listOf(
            Triple(0, Icons.Filled.Lan, stringResource(R.string.mp_mode_lan_link)),
            Triple(1, Icons.Filled.Cable, stringResource(R.string.mp_mode_ir)),
            Triple(2, Icons.Filled.SettingsEthernet, stringResource(R.string.mp_mode_ipx)),
            Triple(3, Icons.Filled.Router, stringResource(R.string.mp_mode_loopback)),
        )
        WatermelonCard {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                modes.forEach { (idx, icon, title) ->
                    val sel = selectedCategory == idx
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) colors.greenDim else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable {
                                selectedCategory = idx
                                feedback = null
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(icon, contentDescription = null, tint = if (sel) colors.green else colors.text, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(title, color = if (sel) colors.green else colors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Mode Configuration Card
        WatermelonCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (selectedCategory != 3) {
                    OutlinedTextField(
                        value = roomName,
                        onValueChange = { roomName = it },
                        label = { Text(stringResource(R.string.mp_room_name)) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hostIp,
                            onValueChange = { hostIp = it },
                            label = { Text(stringResource(R.string.mp_host_ip)) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1.7f),
                        )
                        OutlinedTextField(
                            value = portStr,
                            onValueChange = { portStr = it.filter { ch -> ch.isDigit() } },
                            label = { Text(stringResource(R.string.mp_port)) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.green)
                                .clickable {
                                    val p = portStr.toIntOrNull() ?: 213
                                    saveNetplayPrefs(selectedCategory, roomName, hostIp, p)
                                    if (nativeHandle != 0L && selectedCategory == 0) {
                                        NativeCore.nativeSetCoreOption(nativeHandle, "dosbox_pure_ipx", "true")
                                    }
                                    onApplyNetplayOption?.invoke("dosbox_pure_ipx", "true")
                                    isConnected = true
                                    feedback = context.getString(R.string.mp_hosted_fmt, p)
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.mp_host_room), color = Color(0xFF05060A), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.green, RoundedCornerShape(10.dp))
                                .clickable {
                                    val p = portStr.toIntOrNull() ?: 213
                                    saveNetplayPrefs(selectedCategory, roomName, hostIp, p)
                                    if (nativeHandle != 0L && selectedCategory == 0) {
                                        NativeCore.nativeSetCoreOption(nativeHandle, "dosbox_pure_ipx", "true")
                                    }
                                    onApplyNetplayOption?.invoke("dosbox_pure_ipx", "true")
                                    isConnected = true
                                    feedback = context.getString(R.string.mp_connected_fmt, hostIp, p)
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.mp_join_room), color = colors.green, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.mp_loopback_desc),
                        color = colors.text2,
                        fontSize = 12.sp,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.green)
                            .clickable {
                                saveNetplayPrefs(3, roomName, "127.0.0.1", 213)
                                if (nativeHandle != 0L) {
                                    NativeCore.nativeSetCoreOption(nativeHandle, "dosbox_pure_ipx", "true")
                                }
                                onApplyNetplayOption?.invoke("dosbox_pure_ipx", "true")
                                isConnected = true
                                feedback = context.getString(R.string.mp_loopback_active)
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.mp_mode_loopback), color = Color(0xFF05060A), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                feedback?.let { msg ->
                    Text(msg, color = colors.green, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                }
            }
        }
    }
}

@Composable
fun MultiplayerDialog(
    nativeHandle: Long,
    onApplyNetplayOption: ((key: String, value: String?) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormModalDialog(
        onDismissRequest = onDismiss,
        showBottomBackButton = true,
        maxWidth = 540.dp,
    ) {
        Surface(
            color = colors.bg,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 760.dp)
                .border(1.dp, colors.line, RoundedCornerShape(22.dp)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Icon(Icons.Filled.Cable, contentDescription = null, tint = colors.green, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.mp_title), color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = colors.text)
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    MultiplayerPanelContent(
                        nativeHandle = nativeHandle,
                        onApplyNetplayOption = onApplyNetplayOption,
                    )
                }
            }
        }
    }
}

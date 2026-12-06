package io.github.vicariusagent.pollux.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import android.widget.TextView
import android.net.Uri
import android.provider.Settings as SystemSettings
import io.github.vicariusagent.pollux.floating.FloatingRemoteService

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TvRemote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolumeDown
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.framework.CastButtonFactory
import io.github.vicariusagent.pollux.remote.AndroidTvRemoteProvider
import io.github.vicariusagent.pollux.remote.RemoteRuntime
import io.github.vicariusagent.pollux.remote.TvConnectionState
import io.github.vicariusagent.pollux.model.RemoteCommand
import io.github.vicariusagent.pollux.cast.GoogleCastMediaProvider
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.vicariusagent.pollux.designsystem.PolluxTheme
import io.github.vicariusagent.pollux.designsystem.ThemeMode

private enum class Destination(val label: String) {
    Remote("Remote"), Devices("Devices"), Apps("Apps"), Customise("Customise"), Settings("Settings")
}
private data class ShortcutSlot(val name: String, val tap: String, val hold: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PolluxApp() {
    val context = LocalContext.current
    val remoteProvider = remember(context) { RemoteRuntime.get(context) }
    val castProvider = remember(context) { GoogleCastMediaProvider(context) }
    DisposableEffect(castProvider) {
        onDispose { castProvider.release() }
    }
    var destination by remember { mutableStateOf(Destination.Remote) }
    var themeMode by remember {
        mutableStateOf(runCatching { ThemeMode.valueOf(context.getSharedPreferences("pollux_settings", android.content.Context.MODE_PRIVATE).getString("theme", "System") ?: "System") }.getOrDefault(ThemeMode.System))
    }
    var navigationMode by remember {
        mutableStateOf(context.getSharedPreferences("pollux_settings", android.content.Context.MODE_PRIVATE).getString("navigation", "Choose for me") ?: "Choose for me")
    }
    val slots = remember {
        val loaded = mutableStateListOf<ShortcutSlot>()
        val saved = context.getSharedPreferences("pollux_remote_layout", android.content.Context.MODE_PRIVATE)
            .getString("shortcuts", null)
        if (saved != null) {
            runCatching {
                val array = JSONArray(saved)
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    loaded.add(ShortcutSlot(
                        item.optString("name", "Shortcut ${index + 1}"),
                        item.optString("tap", "Not assigned"),
                        item.optString("hold", "Not assigned")
                    ))
                }
            }
        }
        if (loaded.isEmpty()) {
            loaded.add(ShortcutSlot("YouTube", "YouTube", "Not assigned"))
            loaded.add(ShortcutSlot("Netflix", "Netflix", "Not assigned"))
        }
        loaded
    }
    fun persistShortcuts() {
        val array = JSONArray()
        slots.forEach { slot ->
            array.put(JSONObject().put("name", slot.name).put("tap", slot.tap).put("hold", slot.hold))
        }
        context.getSharedPreferences("pollux_remote_layout", android.content.Context.MODE_PRIVATE)
            .edit().putString("shortcuts", array.toString()).apply()
    }
    var editing by remember { mutableStateOf<Int?>(null) }

    PolluxTheme(mode = themeMode) {
        Scaffold(
            topBar = {
                TopAppBar(title = {
                    Column {
                        Text("Pollux", fontWeight = FontWeight.SemiBold)
                        Text(destination.label, style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                })
            },
            bottomBar = {
                NavigationBar {
                    Destination.entries.forEach { item ->
                        val icon = when (item) {
                            Destination.Remote -> Icons.Filled.TvRemote
                            Destination.Devices -> Icons.Outlined.Devices
                            Destination.Apps -> Icons.Outlined.Apps
                            Destination.Customise -> Icons.Outlined.MoreHoriz
                            Destination.Settings -> Icons.Outlined.Settings
                        }
                        NavigationBarItem(
                            selected = destination == item,
                            onClick = { destination = item },
                            icon = { Icon(icon, contentDescription = null) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (destination) {
                    Destination.Remote -> RemoteScreen(remoteProvider, slots, navigationMode) { destination = Destination.Devices }
                    Destination.Devices -> DevicesScreen(remoteProvider, castProvider)
                    Destination.Apps -> AppsScreen(remoteProvider)
                    Destination.Customise -> CustomiseScreen(
                        slots = slots,
                        onEdit = { editing = it },
                        onMove = { index, delta ->
                            val target = (index + delta).coerceIn(0, slots.lastIndex)
                            if (target != index) {
                                val moved = slots.removeAt(index)
                                slots.add(target, moved)
                                persistShortcuts()
                            }
                        },
                        onRemove = { index ->
                            slots.removeAt(index)
                            persistShortcuts()
                        },
                        onAdd = {
                            slots.add(ShortcutSlot("Shortcut ${slots.size + 1}", "Not assigned", "Not assigned"))
                            persistShortcuts()
                        }
                    )
                    Destination.Settings -> SettingsScreen(
                        themeMode, {
                            themeMode = it
                            context.getSharedPreferences("pollux_settings", android.content.Context.MODE_PRIVATE).edit().putString("theme", it.name).apply()
                        }, navigationMode, {
                            navigationMode = it
                            context.getSharedPreferences("pollux_settings", android.content.Context.MODE_PRIVATE).edit().putString("navigation", it).apply()
                        }
                    )
                }
            }
        }
    }

    editing?.let { index ->
        val current = slots.getOrNull(index)
        if (current != null) {
            ShortcutEditor(current, onDismiss = { editing = null }) { name, tap, hold ->
                slots[index] = current.copy(name = name, tap = tap, hold = hold)
                persistShortcuts()
                editing = null
            }
        }
    }
}

@Composable
private fun RemoteScreen(remoteProvider: AndroidTvRemoteProvider, slots: List<ShortcutSlot>, navigationMode: String, onFind: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val connection by remoteProvider.connectionState.collectAsState()
    val connected = connection is TvConnectionState.Connected
    var keyboardOpen by remember { mutableStateOf(false) }
    var typedText by remember { mutableStateOf("") }
    var voiceRecording by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var voiceJob by remember { mutableStateOf<Job?>(null) }
    var pendingVoiceSession by remember { mutableStateOf<Int?>(null) }

    fun startVoiceCapture(requestedSessionId: Int? = null) {
        if (!connected) return
        if (!remoteProvider.supportsVoice) {
            voiceError = "This TV does not advertise voice input support."
            return
        }
        voiceError = null
        voiceJob = scope.launch {
            try {
                val session = if (requestedSessionId != null) {
                    remoteProvider.acceptVoice(requestedSessionId)
                    requestedSessionId
                } else {
                    remoteProvider.startVoice()
                }
                if (session == null) {
                    voiceError = "The TV did not open a voice-search session."
                    return@launch
                }
                voiceRecording = true
                withContext(Dispatchers.IO) {
                    val minimum = AudioRecord.getMinBufferSize(
                        8_000,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    )
                    if (minimum <= 0) throw IllegalStateException("The microphone audio format is unavailable.")
                    val recorder = AudioRecord(
                        MediaRecorder.AudioSource.VOICE_RECOGNITION,
                        8_000,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        maxOf(minimum, 20 * 1024)
                    )
                    try {
                        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                            throw IllegalStateException("Could not initialise the microphone.")
                        }
                        recorder.startRecording()
                        val buffer = ByteArray(maxOf(minimum, 4 * 1024))
                        val packet = ByteArray(20 * 1024)
                        var packetSize = 0
                        while (
                            currentCoroutineContext().isActive &&
                            remoteProvider.connectionState.value is TvConnectionState.Connected
                        ) {
                            val count = recorder.read(
                                buffer, 0, buffer.size, AudioRecord.READ_NON_BLOCKING
                            )
                            if (count > 0) {
                                var offset = 0
                                while (offset < count) {
                                    val copied = minOf(packet.size - packetSize, count - offset)
                                    System.arraycopy(buffer, offset, packet, packetSize, copied)
                                    packetSize += copied
                                    offset += copied
                                    if (packetSize == packet.size) {
                                        remoteProvider.sendVoice(packet.copyOf(), packetSize)
                                        packetSize = 0
                                    }
                                }
                            } else if (count < 0) {
                                throw IllegalStateException("Microphone capture failed (code $count).")
                            } else {
                                delay(10)
                            }
                        }
                        if (packetSize > 0) {
                            remoteProvider.sendVoice(packet.copyOf(packetSize), packetSize)
                        }
                    } finally {
                        runCatching {
                            if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) recorder.stop()
                        }
                        recorder.release()
                    }
                }
            } catch (error: Exception) {
                if (error !is kotlinx.coroutines.CancellationException) {
                    voiceError = error.message ?: "Voice search failed."
                }
            } finally {
                remoteProvider.endVoice()
                voiceRecording = false
                voiceJob = null
            }
        }
    }

    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val requestedSession = pendingVoiceSession
            pendingVoiceSession = null
            startVoiceCapture(requestedSession)
        } else {
            pendingVoiceSession = null
            voiceError = "Microphone permission is needed for voice search."
        }
    }

    fun stopVoiceCapture() {
        voiceJob?.cancel()
        remoteProvider.endVoice()
        voiceRecording = false
        voiceJob = null
    }

    LaunchedEffect(remoteProvider) {
        remoteProvider.voiceEnded.collect {
            stopVoiceCapture()
        }
    }

    LaunchedEffect(connected) {
        if (!connected && voiceRecording) stopVoiceCapture()
    }

    LaunchedEffect(remoteProvider) {
        remoteProvider.voiceRequests.collect { sessionId ->
            pendingVoiceSession = sessionId
            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                pendingVoiceSession = null
                startVoiceCapture(sessionId)
            } else {
                microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun dispatchShortcut(action: String) {
        when (action) {
            "YouTube" -> scope.launch { remoteProvider.launchApp("com.google.android.youtube.tv") }
            "Netflix" -> scope.launch { remoteProvider.launchApp("com.netflix.ninja") }
            "Prime Video" -> scope.launch { remoteProvider.launchApp("com.amazon.amazonvideo.livingroom") }
            "Home" -> scope.launch { remoteProvider.send(RemoteCommand.HOME) }
            "Back" -> scope.launch { remoteProvider.send(RemoteCommand.BACK) }
            "Play / Pause" -> scope.launch { remoteProvider.send(RemoteCommand.PLAY_PAUSE) }
            "Volume Up" -> scope.launch { remoteProvider.send(RemoteCommand.VOLUME_UP) }
            "Volume Down" -> scope.launch { remoteProvider.send(RemoteCommand.VOLUME_DOWN) }
            "Mute" -> scope.launch { remoteProvider.send(RemoteCommand.MUTE) }
            "Power" -> scope.launch { remoteProvider.send(RemoteCommand.POWER) }
            "Rewind" -> scope.launch { remoteProvider.send(RemoteCommand.REWIND) }
            "Fast forward" -> scope.launch { remoteProvider.send(RemoteCommand.FAST_FORWARD) }
            else -> if (action.startsWith("App:")) scope.launch {
                remoteProvider.launchApp(action.removePrefix("App:"))
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Your TV, one tap away", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        (connection as? TvConnectionState.Connected)?.device?.name
                            ?.let { "Connected to $it" }
                            ?: "Connect to a Google TV or Android TV on your Wi-Fi network to start using Pollux.",
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (!connected) {
                        Button(onClick = onFind) {
                            Icon(Icons.Outlined.Devices, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Find a device")
                        }
                    }
                }
            }
        }
        if (slots.isNotEmpty()) {
            item {
                Text("Your shortcuts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    slots.forEach { slot ->
                        Surface(
                            modifier = Modifier.width(132.dp).combinedClickable(
                                enabled = connected,
                                onClick = { dispatchShortcut(slot.tap) },
                                onLongClick = { dispatchShortcut(slot.hold) }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(slot.name, style = MaterialTheme.typography.titleSmall)
                                Text("Tap: ${slot.tap}", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Hold: ${slot.hold}", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        item {
            Text("Remote controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                if (connected) "Your TV is connected. Tap a control to send a command."
                else "Connect and pair a compatible TV to enable the controls.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (navigationMode == "Choose for me" || navigationMode == "D-pad" || navigationMode == "Hybrid") {
            item {
                DpadPreview(enabled = connected) { command ->
                    scope.launch { remoteProvider.send(command) }
                }
            }
        }
        if (navigationMode == "Touchpad" || navigationMode == "Hybrid") {
            item {
                Touchpad(enabled = connected) { command ->
                    scope.launch { remoteProvider.send(command) }
                }
            }
        }
        if (connected && remoteProvider.supportsVoice) {
            item {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (voiceRecording) stopVoiceCapture()
                        else microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                ) {
                    Text(if (voiceRecording) "Stop voice search" else "Voice search")
                }
                voiceError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionKey("Back", Icons.Outlined.ArrowBack, Modifier.weight(1f), enabled = connected) {
                    scope.launch { remoteProvider.send(RemoteCommand.BACK) }
                }
                ActionKey("Home", Icons.Outlined.Home, Modifier.weight(1f), enabled = connected) {
                    scope.launch { remoteProvider.send(RemoteCommand.HOME) }
                }
                ActionKey("Keyboard", Icons.Outlined.Keyboard, Modifier.weight(1f), enabled = connected) {
                    keyboardOpen = true
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionKey("Volume down", Icons.Outlined.VolumeDown, Modifier.weight(1f), enabled = connected) {
                    scope.launch { remoteProvider.send(RemoteCommand.VOLUME_DOWN) }
                }
                ActionKey("Volume up", Icons.Outlined.VolumeUp, Modifier.weight(1f), enabled = connected) {
                    scope.launch { remoteProvider.send(RemoteCommand.VOLUME_UP) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionKey("Play / Pause", Icons.Outlined.MoreHoriz, Modifier.weight(1f), enabled = connected) {
                    scope.launch { remoteProvider.send(RemoteCommand.PLAY_PAUSE) }
                }
                ActionKey("Mute", Icons.Outlined.VolumeDown, Modifier.weight(1f), enabled = connected) {
                    scope.launch { remoteProvider.send(RemoteCommand.MUTE) }
                }
            }
        }
    }

    if (keyboardOpen) {
        AlertDialog(
            onDismissRequest = { keyboardOpen = false },
            title = { Text("Type on your TV") },
            text = {
                OutlinedTextField(
                    value = typedText,
                    onValueChange = { typedText = it },
                    label = { Text("Text") },
                    singleLine = false
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val textToSend = typedText
                    scope.launch { remoteProvider.sendText(textToSend) }
                    typedText = ""
                    keyboardOpen = false
                }) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { keyboardOpen = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun Touchpad(enabled: Boolean, onCommand: (RemoteCommand) -> Unit) {
    val density = LocalDensity.current
    val threshold = with(density) { 42.dp.toPx() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clickable(enabled = enabled) { onCommand(RemoteCommand.SELECT) }
            .pointerInput(enabled, threshold) {
                var accumulatedX = 0f
                var accumulatedY = 0f
                detectDragGestures(
                    onDragStart = { accumulatedX = 0f; accumulatedY = 0f }
                ) { change, dragAmount ->
                    change.consume()
                    accumulatedX += dragAmount.x
                    accumulatedY += dragAmount.y
                    if (abs(accumulatedX) >= threshold) {
                        onCommand(if (accumulatedX > 0) RemoteCommand.RIGHT else RemoteCommand.LEFT)
                        accumulatedX = 0f
                    }
                    if (abs(accumulatedY) >= threshold) {
                        onCommand(if (accumulatedY > 0) RemoteCommand.DOWN else RemoteCommand.UP)
                        accumulatedY = 0f
                    }
                }
            },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.Tune, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Touchpad", style = MaterialTheme.typography.titleMedium)
                Text("Swipe to navigate · Tap to select", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DpadPreview(enabled: Boolean, onCommand: (RemoteCommand) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        DirectionKey("↑", RemoteCommand.UP, enabled, onCommand)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            DirectionKey("←", RemoteCommand.LEFT, enabled, onCommand)
            Surface(
                onClick = { onCommand(RemoteCommand.SELECT) },
                enabled = enabled,
                modifier = Modifier.size(88.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("OK", color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                }
            }
            DirectionKey("→", RemoteCommand.RIGHT, enabled, onCommand)
        }
        DirectionKey("↓", RemoteCommand.DOWN, enabled, onCommand)
    }
}

@Composable
private fun DirectionKey(
    label: String,
    command: RemoteCommand,
    enabled: Boolean,
    onCommand: (RemoteCommand) -> Unit
) {
    Surface(
        onClick = { onCommand(command) },
        enabled = enabled,
        modifier = Modifier.padding(4.dp).size(56.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ActionKey(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DevicesScreen(
    remoteProvider: AndroidTvRemoteProvider,
    castProvider: GoogleCastMediaProvider
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val castSession by castProvider.activeSession.collectAsState()
    val remoteState by remoteProvider.connectionState.collectAsState()
    var scanning by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var pairingError by remember { mutableStateOf<String?>(null) }
    var pairingPin by remember { mutableStateOf("") }
    var pairingInProgress by remember { mutableStateOf(false) }
    var castSeekFraction by remember { mutableFloatStateOf(0f) }
    var castSeeking by remember { mutableStateOf(false) }
    var castVolume by remember(castSession?.deviceId) { mutableFloatStateOf(0.5f) }
    LaunchedEffect(castSession?.deviceId, castSession?.positionMs, castSession?.durationMs) {
        if (!castSeeking) {
            val duration = castSession?.durationMs ?: 0L
            castSeekFraction = if (duration > 0L) {
                ((castSession?.positionMs ?: 0L).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            } else 0f
        }
    }
    var devices by remember { mutableStateOf(emptyList<io.github.vicariusagent.pollux.model.PolluxDevice>()) }
    val pairingDevice = (remoteState as? TvConnectionState.Pairing)?.device

    fun scanForDevices() {
        scanning = true
        scanError = null
        scope.launch {
            try {
                devices = remoteProvider.discover()
            } catch (error: Exception) {
                scanError = error.message ?: "Discovery failed"
            } finally {
                scanning = false
            }
        }
    }

    val nearbyPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) scanForDevices()
        else scanError = "Nearby devices permission is needed to discover TVs on your Wi-Fi network."
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Your devices", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(
                when (remoteState) {
                    is TvConnectionState.Connected -> "Connected to ${(remoteState as TvConnectionState.Connected).device.name}"
                    is TvConnectionState.Pairing -> "Enter the code shown on your TV to finish pairing."
                    is TvConnectionState.Connecting -> "Connecting to your TV…"
                    is TvConnectionState.Failed -> (remoteState as TvConnectionState.Failed).reason
                    else -> "Find and connect to a TV on your local Wi-Fi network."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Card {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Devices, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Google TV and Android TV", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Pollux searches for the Android TV Remote v2 service. Pairing is confirmed by the code displayed on the TV.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = {
                        if (Build.VERSION.SDK_INT >= 33 &&
                            context.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED
                        ) {
                            nearbyPermission.launch(Manifest.permission.NEARBY_WIFI_DEVICES)
                        } else {
                            scanForDevices()
                        }
                    }, enabled = !scanning) {
                        Text(if (scanning) "Scanning…" else "Scan for TVs")
                    }
                    scanError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    devices.forEach { device ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(device.name, style = MaterialTheme.typography.titleSmall)
                                    Text(device.address.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(onClick = {
                                    pairingError = null
                                    pairingPin = ""
                                    scope.launch {
                                        try { remoteProvider.connect(device) }
                                        catch (error: Exception) { pairingError = error.message ?: "Could not connect" }
                                    }
                                }) { Text("Connect") }
                            }
                        }
                    }
                }
            }
        }
        if (remoteState is TvConnectionState.Connected) {
            item {
                OutlinedButton(onClick = { scope.launch { remoteProvider.disconnect() } }) {
                    Text("Disconnect")
                }
            }
        } else if (remoteState is TvConnectionState.Failed) {
            item {
                OutlinedButton(onClick = { remoteProvider.reconnectLastDevice() }) {
                    Text("Retry connection")
                }
            }
        }
        pairingError?.let { message ->
            item { Text(message, color = MaterialTheme.colorScheme.error) }
        }
        item {
            Card {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cast media", style = MaterialTheme.typography.titleMedium)
                    Text(
                        castSession?.let { "Connected to ${it.deviceName}" }
                            ?: "Choose a Cast receiver to start or resume a media session. Cast controls do not imply D-pad or Home/Back support.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    castSession?.let { session ->
                        session.title?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        session.subtitle?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        if (session.durationMs > 0L) {
                            Text(
                                "Playback position",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = castSeekFraction,
                                onValueChange = {
                                    castSeeking = true
                                    castSeekFraction = it
                                },
                                onValueChangeFinished = {
                                    scope.launch {
                                        castProvider.seekTo((castSeekFraction * session.durationMs).toLong())
                                    }
                                    castSeeking = false
                                }
                            )
                            Text(
                                "${session.positionMs / 1000}s of ${session.durationMs / 1000}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("Receiver volume · starts at 50%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = castVolume,
                            onValueChange = { castVolume = it },
                            onValueChangeFinished = {
                                scope.launch { castProvider.setVolume(castVolume) }
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                scope.launch { if (session.isPlaying) castProvider.pause() else castProvider.play() }
                            }) { Text(if (session.isPlaying) "Pause" else "Play") }
                            OutlinedButton(onClick = { scope.launch { castProvider.endSession() } }) {
                                Text("End session")
                            }
                        }
                    }
                    AndroidView(modifier = Modifier.wrapContentSize(), factory = { viewContext ->
                        runCatching {
                            MediaRouteButton(viewContext).also {
                                it.contentDescription = "Choose Cast receiver"
                                CastButtonFactory.setUpMediaRouteButton(viewContext, it)
                            }
                        }.getOrElse { error ->
                            Log.e("PolluxDevices", "Could not initialise the Cast route button", error)
                            TextView(viewContext).apply {
                                text = "Cast receiver selection unavailable"
                                isEnabled = false
                            }
                        }
                    })
                }
            }
        }
        item { Text("First test targets: Chromecast with Google TV 4K and HD.") }
    }

    if (pairingDevice != null) {
        AlertDialog(
            onDismissRequest = {
                if (!pairingInProgress) scope.launch { remoteProvider.disconnect() }
            },
            title = { Text("Pair with ${pairingDevice.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the six-character code displayed on your TV.")
                    OutlinedTextField(
                        value = pairingPin,
                        onValueChange = { pairingPin = it.filter { char -> char in '0'..'9' || char.uppercaseChar() in 'A'..'F' }.uppercase().take(6) },
                        enabled = !pairingInProgress,
                        label = { Text("TV pairing code") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = pairingPin.length == 6 && !pairingInProgress,
                    onClick = {
                        val pinToSend = pairingPin
                        pairingInProgress = true
                        pairingError = null
                        scope.launch {
                            try { remoteProvider.pair(pairingDevice, pinToSend) }
                            catch (error: Exception) { pairingError = error.message ?: "Pairing failed" }
                            finally { pairingInProgress = false }
                        }
                    }
                ) { Text(if (pairingInProgress) "Pairing…" else "Pair") }
            },
            dismissButton = {
                TextButton(enabled = !pairingInProgress, onClick = { scope.launch { remoteProvider.disconnect() } }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AppsScreen(remoteProvider: AndroidTvRemoteProvider) {
    val scope = rememberCoroutineScope()
    val connection by remoteProvider.connectionState.collectAsState()
    val connected = connection is TvConnectionState.Connected
    var packageId by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val apps = listOf(
        "YouTube" to "com.google.android.youtube.tv",
        "Netflix" to "com.netflix.ninja",
        "Prime Video" to "com.amazon.amazonvideo.livingroom",
        "Disney+" to "com.disney.disneyplus",
        "Spotify" to "com.spotify.tv.android",
        "Plex" to "com.plexapp.android",
        "YouTube Music" to "com.google.android.youtube.tvmusic"
    )
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("TV apps", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(
                if (connected) "Choose an app to send a launch request to your connected TV."
                else "Connect and pair a Google TV or Android TV to launch apps.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        itemsIndexed(apps) { _, app ->
            Card {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(app.first, style = MaterialTheme.typography.titleMedium)
                        Text(app.second, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(enabled = connected, onClick = {
                        scope.launch {
                            runCatching { remoteProvider.launchApp(app.second) }
                                .onSuccess { message = "Launch request sent for ${app.first}." }
                                .onFailure { message = it.message ?: "Could not send launch request." }
                        }
                    }) { Text("Launch") }
                }
            }
        }
        item {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Launch by package ID", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "The Android TV Remote protocol does not provide a reliable installed-app catalogue. Enter an app package ID instead.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = packageId,
                        onValueChange = { packageId = it.trim() },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Package ID") },
                        placeholder = { Text("com.example.tvapp") },
                        singleLine = true
                    )
                    Button(
                        enabled = connected && packageId.matches(Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")),
                        onClick = {
                            val target = packageId
                            scope.launch {
                                runCatching { remoteProvider.launchApp(target) }
                                    .onSuccess { message = "Launch request sent for $target." }
                                    .onFailure { message = it.message ?: "Could not send launch request." }
                            }
                        }
                    ) { Text("Launch package") }
                }
            }
        }
        message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
        item {
            Text(
                "App availability and package IDs vary by TV model, region and installed app version. A sent request does not guarantee that the app opened.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CustomiseScreen(
    slots: List<ShortcutSlot>,
    onEdit: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onAdd: () -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Make it yours", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text("Edit each button, choose separate tap and long-press actions, and arrange the order.")
        }
        itemsIndexed(slots) { index, slot ->
            Card(Modifier.fillMaxWidth().clickable { onEdit(index) }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(slot.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text("Edit", color = MaterialTheme.colorScheme.primary)
                    }
                    Text("Tap: ${slot.tap}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Hold: ${slot.hold}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(enabled = index > 0, onClick = { onMove(index, -1) }) { Text("Move up") }
                        TextButton(enabled = index < slots.lastIndex, onClick = { onMove(index, 1) }) { Text("Move down") }
                        TextButton(onClick = { onRemove(index) }) { Text("Remove") }
                    }
                }
            }
        }
        item {
            OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add shortcut button") }
        }
    }
}

@Composable
private fun ShortcutEditor(slot: ShortcutSlot, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    val actions = listOf("Not assigned", "YouTube", "Netflix", "Prime Video", "Home", "Back", "Power", "Play / Pause", "Rewind", "Fast forward", "Volume Up", "Volume Down", "Mute", "Custom app")
    var name by remember(slot) { mutableStateOf(slot.name) }
    var tap by remember(slot) { mutableStateOf(if (slot.tap.startsWith("App:")) "Custom app" else slot.tap) }
    var hold by remember(slot) { mutableStateOf(if (slot.hold.startsWith("App:")) "Custom app" else slot.hold) }
    var tapPackageName by remember(slot) {
        mutableStateOf(slot.tap.removePrefix("App:").takeIf { slot.tap.startsWith("App:") }.orEmpty())
    }
    var holdPackageName by remember(slot) {
        mutableStateOf(slot.hold.removePrefix("App:").takeIf { slot.hold.startsWith("App:") }.orEmpty())
    }
    fun resolve(action: String, rawPackageName: String): String {
        val candidate = rawPackageName.trim()
        val validPackage = candidate.matches(Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))
        return when {
            action != "Custom app" -> action
            validPackage -> "App:$candidate"
            else -> "Not assigned"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customise shortcut") },
        text = {
            Column(
                Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Button label") }, singleLine = true)
                Text("Tap action", fontWeight = FontWeight.SemiBold)
                actions.forEach { action ->
                    TextButton(onClick = { tap = action }) {
                        Icon(if (tap == action) Icons.Outlined.Check else Icons.Outlined.MoreHoriz, null)
                        Spacer(Modifier.width(6.dp)); Text(action)
                    }
                }
                if (tap == "Custom app") {
                    OutlinedTextField(
                        value = tapPackageName,
                        onValueChange = { tapPackageName = it.trim() },
                        label = { Text("Tap app package ID") },
                        placeholder = { Text("com.example.tvapp") },
                        singleLine = true
                    )
                }
                Text("Long-press action", fontWeight = FontWeight.SemiBold)
                actions.forEach { action ->
                    TextButton(onClick = { hold = action }) {
                        Icon(if (hold == action) Icons.Outlined.Check else Icons.Outlined.MoreHoriz, null)
                        Spacer(Modifier.width(6.dp)); Text(action)
                    }
                }
                if (hold == "Custom app") {
                    OutlinedTextField(
                        value = holdPackageName,
                        onValueChange = { holdPackageName = it.trim() },
                        label = { Text("Long-press app package ID") },
                        placeholder = { Text("com.example.tvapp") },
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    name.ifBlank { slot.name },
                    resolve(tap, tapPackageName),
                    resolve(hold, holdPackageName)
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SettingsScreen(
    theme: ThemeMode, onTheme: (ThemeMode) -> Unit,
    navigation: String, onNavigation: (String) -> Unit
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Appearance", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Theme")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(ThemeMode.Light, ThemeMode.Dark, ThemeMode.System).forEachIndexed { index, mode ->
                SegmentedButton(selected = theme == mode, onClick = { onTheme(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, 3)) { Text(mode.label) }
            }
        }
        Text("Navigation", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Choose how you want to move around your TV.")
        listOf("Choose for me", "D-pad", "Touchpad", "Hybrid").forEach { option ->
            Surface(
                onClick = { onNavigation(option) },
                shape = RoundedCornerShape(16.dp),
                color = if (navigation == option) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(option, Modifier.weight(1f))
                    if (navigation == option) Icon(Icons.Outlined.Check, null)
                }
            }
        }
        Text("Dynamic colour follows your Android system palette where supported.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Floating Remote", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Keep a compact remote above other apps. Pollux will ask for overlay access only when you enable it.")
        Button(onClick = {
            if (SystemSettings.canDrawOverlays(context)) {
                context.startForegroundService(
                    Intent(context, FloatingRemoteService::class.java).setAction(FloatingRemoteService.ACTION_SHOW)
                )
            } else {
                context.startActivity(
                    Intent(SystemSettings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                )
            }
        }) {
            Text(if (SystemSettings.canDrawOverlays(context)) "Start Floating Remote" else "Allow overlay access")
        }
    }
}

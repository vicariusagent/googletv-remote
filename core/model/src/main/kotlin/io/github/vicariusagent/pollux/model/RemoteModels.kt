package io.github.vicariusagent.pollux.model

enum class DeviceKind { GOOGLE_TV, ANDROID_TV, CAST_RECEIVER }

data class DeviceCapabilities(
    val dpad: Boolean = false,
    val home: Boolean = false,
    val back: Boolean = false,
    val textInput: Boolean = false,
    val appLaunch: Boolean = false,
    val mediaSession: Boolean = false,
    val volume: Boolean = false,
    val power: Boolean = false
)

data class PolluxDevice(
    val id: String,
    val name: String,
    val kind: DeviceKind,
    val address: String? = null,
    val capabilities: DeviceCapabilities = DeviceCapabilities()
)

enum class RemoteCommand {
    UP, DOWN, LEFT, RIGHT, SELECT, BACK, HOME,
    PLAY_PAUSE, REWIND, FAST_FORWARD, VOLUME_UP, VOLUME_DOWN, MUTE, POWER
}

enum class RemoteActionKind { SYSTEM_COMMAND, APP_SHORTCUT, NO_ACTION }

data class RemoteButtonAction(
    val kind: RemoteActionKind,
    val label: String,
    val command: RemoteCommand? = null,
    val packageName: String? = null,
    val deepLink: String? = null
)

data class RemoteButtonConfiguration(
    val id: String,
    val label: String,
    val tapAction: RemoteButtonAction,
    val longPressAction: RemoteButtonAction? = null,
    val visible: Boolean = true,
    val order: Int = 0
)

data class RemoteLayout(
    val id: String,
    val name: String,
    val buttons: List<RemoteButtonConfiguration>,
    val isDefault: Boolean = false
)

enum class NavigationPreference { AUTOMATIC, DPAD, TOUCHPAD, HYBRID }

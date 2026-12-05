package io.github.vicariusagent.pollux.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteModelsTest {
    @Test
    fun shortcutSupportsTapAndLongPressActions() {
        val button = RemoteButtonConfiguration(
            id = "slot-1",
            label = "Shortcut 1",
            tapAction = RemoteButtonAction(RemoteActionKind.APP_SHORTCUT, "YouTube", packageName = "com.google.android.youtube.tv"),
            longPressAction = RemoteButtonAction(RemoteActionKind.SYSTEM_COMMAND, "Home", command = RemoteCommand.HOME)
        )
        assertEquals("com.google.android.youtube.tv", button.tapAction.packageName)
        assertEquals(RemoteCommand.HOME, button.longPressAction?.command)
    }
}

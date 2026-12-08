package com.nuvio.tv.ui.util

import android.view.KeyEvent
import android.view.ViewConfiguration
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.key.onPreviewKeyEvent

@Composable
fun rememberLongPressKeyTracker(): LongPressKeyTracker = remember { LongPressKeyTracker() }

class LongPressKeyTracker(
    private val timeoutMillis: Long = ViewConfiguration.getLongPressTimeout().toLong()
) {
    private var pressedKeyCode: Int? = null
    private var pressedAtMillis: Long = 0L
    private var handledLongPress = false

    fun handle(
        event: KeyEvent,
        isLongPressKey: (Int) -> Boolean,
        onLongPress: () -> Unit
    ): Boolean {
        if (!isLongPressKey(event.keyCode)) return false

        return when (event.action) {
            KeyEvent.ACTION_DOWN -> handleDown(event, onLongPress)
            KeyEvent.ACTION_UP -> handleUp(event, onLongPress)
            else -> false
        }
    }

    private fun handleDown(event: KeyEvent, onLongPress: () -> Unit): Boolean {
        if (event.repeatCount == 0 || pressedKeyCode != event.keyCode) {
            pressedKeyCode = event.keyCode
            pressedAtMillis = event.eventTime
            handledLongPress = false
        }

        if (event.isLongPress || event.repeatCount > 0 || heldDurationMillis(event) >= timeoutMillis) {
            if (!handledLongPress) {
                handledLongPress = true
                onLongPress()
            }
            return true
        }

        return false
    }

    private fun handleUp(event: KeyEvent, onLongPress: () -> Unit): Boolean {
        val wasHandled = handledLongPress && pressedKeyCode == event.keyCode
        val isLongPress = !wasHandled && heldDurationMillis(event) >= timeoutMillis

        reset()

        if (isLongPress) {
            onLongPress()
            return true
        }

        return wasHandled
    }

    private fun heldDurationMillis(event: KeyEvent): Long {
        val startedAt = if (pressedKeyCode == event.keyCode) pressedAtMillis else event.downTime
        return event.eventTime - startedAt
    }

    private fun reset() {
        pressedKeyCode = null
        pressedAtMillis = 0L
        handledLongPress = false
    }
}

/**
 * Drops the rest of an OK press that began before this screen appeared. Holding OK on a game in Sports opens the
 * Live TV guide in full screen while the button is still down; without this the guide got that press's repeats
 * (a held OK opens the channel menu) and its release (opens what's highlighted).
 */
fun Modifier.ignoreOkFromBefore(): Modifier = composed {
    val shownAt = remember { SystemClock.uptimeMillis() }
    Modifier.onPreviewKeyEvent { e ->
        val k = e.nativeKeyEvent.keyCode
        (k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER) &&
            e.nativeKeyEvent.downTime < shownAt
    }
}

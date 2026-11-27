package com.example.ui.components

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

class KeyFeedbackController {
    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
    } catch (_: Throwable) {
        null
    }

    fun playKeySound(isError: Boolean) {
        try {
            if (isError) {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 45)
            } else {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 22)
            }
        } catch (_: Throwable) {
            // Ignore audio failures in headless/test environments
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
        }
        toneGenerator = null
    }
}

@Composable
fun rememberKeyFeedbackDispatcher(
    soundEnabled: Boolean,
    vibrationEnabled: Boolean
): (isError: Boolean) -> Unit {
    val haptic = LocalHapticFeedback.current
    val controller = remember { KeyFeedbackController() }
    DisposableEffect(Unit) {
        onDispose { controller.release() }
    }
    return remember(soundEnabled, vibrationEnabled, haptic) {
        { isError: Boolean ->
            if (soundEnabled) {
                controller.playKeySound(isError)
            }
            if (vibrationEnabled) {
                haptic.performHapticFeedback(
                    if (isError) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                )
            }
        }
    }
}

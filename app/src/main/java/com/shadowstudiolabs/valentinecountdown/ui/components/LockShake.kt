package com.shadowstudiolabs.valentinecountdown.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A single-shot lock shake. The animation is 520 ms of pure rotation, always
 * snaps back to exactly 0°, and ignores further triggers while it is running so
 * rapid taps can never overlap.
 */
@Stable
class LockShakeState internal constructor(
    private val scope: CoroutineScope,
    val rotation: Animatable<Float, AnimationVector1D>,
    private val running: MutableState<Boolean>
) {
    fun trigger(onFinished: () -> Unit) {
        if (running.value) return
        running.value = true
        scope.launch {
            try {
                rotation.snapTo(0f)
                rotation.animateTo(
                    targetValue = 0f,
                    animationSpec = keyframes {
                        durationMillis = 520
                        0f at 0
                        -9f at 70
                        9f at 150
                        -7f at 230
                        7f at 310
                        -4f at 390
                        4f at 440
                        0f at 520
                    }
                )
                rotation.snapTo(0f)
                onFinished()
            } finally {
                withContext(NonCancellable) { rotation.snapTo(0f) }
                running.value = false
            }
        }
    }
}

@Composable
fun rememberLockShakeState(): LockShakeState {
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    val running = remember { mutableStateOf(false) }
    return remember(scope, rotation, running) {
        LockShakeState(scope, rotation, running)
    }
}

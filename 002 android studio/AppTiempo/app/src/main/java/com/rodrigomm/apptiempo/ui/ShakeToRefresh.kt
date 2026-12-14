package com.rodrigomm.apptiempo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

// Escucha el acelerómetro solo mientras la pantalla está en primer plano.
// Devuelve true si el móvil tiene acelerómetro (para mostrar el aviso en pantalla).
@Composable
fun rememberShakeToRefresh(onShake: () -> Unit): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = rememberUpdatedState(LocalHapticFeedback.current)
    val currentOnShake = rememberUpdatedState(onShake)

    val detector = remember {
        ShakeDetector(context.applicationContext) {
            // Feedback inmediato: vibración corta. No necesita permiso.
            haptic.value.performHapticFeedback(HapticFeedbackType.LongPress)
            currentOnShake.value()
        }
    }

    DisposableEffect(lifecycleOwner, detector) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> detector.start()
                Lifecycle.Event.ON_PAUSE -> detector.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            detector.stop()
        }
    }

    return detector.isAvailable
}
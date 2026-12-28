package com.timmymango.pourover.wear

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.timmymango.pourover.wear.data.Recipe
import com.timmymango.pourover.wear.data.Recipes
import com.timmymango.pourover.wear.haptic.HapticPlayer
import com.timmymango.pourover.wear.timer.BrewEngine
import com.timmymango.pourover.wear.timer.BrewStatus
import com.timmymango.pourover.wear.ui.BrewScreen
import com.timmymango.pourover.wear.ui.PresetScreen
import com.timmymango.pourover.wear.ui.theme.PourOverWearTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun PourOverApp() {
    PourOverWearTheme {
        val context = LocalContext.current
        val view = LocalView.current
        val activity = context as? Activity
        val haptics = remember { HapticPlayer(context) }
        var vibrationOn by remember { mutableStateOf(true) }
        var selected by remember { mutableStateOf<Recipe?>(null) }
        var engine by remember { mutableStateOf<BrewEngine?>(null) }
        var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
        var confirmExit by remember { mutableStateOf(false) }

        haptics.enabled = vibrationOn

        val snapshot = engine?.snapshot(nowMs)
        val keepAwake = snapshot?.keepScreenOn == true

        DisposableEffect(keepAwake) {
            val window = activity?.window
            if (keepAwake) {
                window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                view.keepScreenOn = true
            } else {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                view.keepScreenOn = false
            }
            onDispose {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                view.keepScreenOn = false
            }
        }

        LaunchedEffect(engine, selected) {
            val current = engine ?: return@LaunchedEffect
            while (isActive) {
                nowMs = System.currentTimeMillis()
                val snap = current.tick(nowMs)
                haptics.playAll(snap.hapticCues)
                delay(50)
            }
        }

        BackHandler(enabled = selected != null) {
            val status = engine?.status
            if (status == BrewStatus.Running || status == BrewStatus.Paused) {
                confirmExit = true
            } else {
                engine?.reset()
                engine = null
                selected = null
                confirmExit = false
            }
        }

        if (selected == null || engine == null || snapshot == null) {
            PresetScreen(
                recipes = Recipes.all,
                vibrationOn = vibrationOn,
                onToggleVibration = { vibrationOn = !vibrationOn },
                onSelect = { recipe ->
                    selected = recipe
                    engine = BrewEngine(recipe)
                    confirmExit = false
                },
            )
        } else {
            BrewScreen(
                snapshot = snapshot,
                vibrationOn = vibrationOn,
                confirmExit = confirmExit,
                onPlayPause = {
                    val current = engine ?: return@BrewScreen
                    current.togglePause()
                    nowMs = System.currentTimeMillis()
                },
                onPrimary = {
                    val current = engine ?: return@BrewScreen
                    when (current.status) {
                        BrewStatus.Idle -> current.start()
                        BrewStatus.Paused -> current.resume()
                        BrewStatus.Running -> {
                            val snap = current.snapshot()
                            if (snap.phase == com.timmymango.pourover.wear.timer.PourPhase.Pouring) {
                                current.markWaterStop()
                            } else {
                                current.nextStage()
                            }
                        }
                        BrewStatus.Finished -> {
                            current.reset()
                            engine = null
                            selected = null
                        }
                    }
                    nowMs = System.currentTimeMillis()
                },
                onNext = {
                    engine?.nextStage()
                    nowMs = System.currentTimeMillis()
                },
                onReset = {
                    engine?.reset()
                    nowMs = System.currentTimeMillis()
                    confirmExit = false
                },
                onToggleVibration = { vibrationOn = !vibrationOn },
                onConfirmExit = {
                    engine?.reset()
                    engine = null
                    selected = null
                    confirmExit = false
                },
                onCancelExit = { confirmExit = false },
            )
        }
    }
}

package de.heldenakte.htbah

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import kotlin.math.max

/** Register only while this particular tray is visible, in focus and waiting for movement. */
@Composable
private fun readMotion(enabled: Boolean, motion: TrayMotion, onShake: () -> Unit): Boolean {
    val context = LocalContext.current
    val view = LocalView.current
    val manager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    val sensor = remember(manager) { manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    var available by remember { mutableStateOf(sensor != null) }
    val shake by rememberUpdatedState(onShake)
    DisposableEffect(enabled, sensor, motion) {
        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            override fun onSensorChanged(e: SensorEvent) {
                val v = e.values
                if (motion.sample(v[0], v[1], v[2], view.display?.rotation ?: 0, e.timestamp)) shake()
            }
        }
        if (enabled && sensor != null && manager != null) {
            available = manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose { manager?.unregisterListener(listener) }
    }
    return available
}

@Composable
internal fun DiceTray(
    title: String, detail: String, sides: Int, count: Int,
    onCancel: (() -> Unit)?, enabled: Boolean = true,
    preview: (List<Int>) -> String,
    accept: (List<Int>) -> String = { tr("Übernehmen", "Keep roll") },
    onReroll: ((List<Int>) -> Boolean)? = null,
    onResult: (List<Int>) -> Unit
) {
    // Restore the exact throw after rotation, including the time between attack and damage.
    var rolled by rememberSaveable { mutableStateOf<IntArray?>(null) }
    var settled by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val settings = remember(context) { context.getSharedPreferences("dice-tray", Context.MODE_PRIVATE) }
    var useMotion by rememberSaveable { mutableStateOf(settings.getBoolean("motion", true)) }
    var soundOn by rememberSaveable { mutableStateOf(settings.getBoolean("sound", true)) }
    val tray = remember { DiceMotion(if (sides == 100) 2 * count else count) }
    val renderer = remember { DiceRenderer(sides) }
    val ready = rolled == null
    val dice = remember(rolled) { rolled?.toList() }
    val faces = remember(dice) { dice?.let { trayFaces(sides,it) } }
    val cancel = onCancel.takeIf { ready }
    val notation = tr("${count}W$sides", "${count}D$sides")
    Dialog(onDismissRequest = { cancel?.invoke() }, properties = DialogProperties(
        dismissOnClickOutside = false, dismissOnBackPress = cancel != null, usePlatformDefaultWidth = false
    )) {
        val haptic = LocalHapticFeedback.current
        var resumed by remember { mutableStateOf(false) }
        LifecycleResumeEffect(Unit) {
            resumed = true
            onPauseOrDispose { resumed = false }
        }
        val focused = resumed && LocalWindowInfo.current.isWindowFocused
        val sounds = remember { DiceSounds() }
        DisposableEffect(focused, soundOn, context) {
            if (focused && soundOn) sounds.open(context)
            onDispose { sounds.close() }
        }
        val active = focused && !settled
        val motion = remember(active, useMotion) { TrayMotion() }
        val frame = remember { mutableIntStateOf(0) }
        fun launch(x: Float, y: Float) {
            if (rolled != null || !active || !enabled) return
            rolled = Rules.roll(sides, count).toIntArray()
            tray.launch(x,y)
        }
        val hasSensor = readMotion(active && useMotion && enabled, motion) {
            launch(motion.tiltX / 10f, motion.tiltY / 10f)
        }
        LaunchedEffect(active, ready, hasSensor, motion) {
            if (!active || (ready && (!useMotion || !hasSensor))) return@LaunchedEffect
            if (!ready && !tray.launched) tray.launch(0f,0f)
            var last = 0L
            while (!tray.stopped) {
                if (ready && motion.tiltX == 0f && motion.tiltY == 0f &&
                    tray.bodies.none { kotlin.math.abs(it.vx) + kotlin.math.abs(it.vy) > .1f }) {
                    last = 0L
                    delay(32)
                    continue
                }
                val now = withFrameNanos { it }
                val hit = tray.step(if (last == 0L) .016f else (now - last) * 1e-9f, motion.tiltX, motion.tiltY)
                if (hit != null) sounds.play(hit)
                frame.intValue++
                last = now
            }
            settled = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        val hint = when {
            !enabled -> tr("Warte auf die Verbindung …", "Waiting for the connection…")
            !ready -> tr("Die Würfel rollen …", "Rolling…")
            hasSensor && useMotion -> tr("Leicht schütteln, wischen oder tippen.", "Shake gently, swipe or tap.")
            else -> tr("Über das Brett wischen oder tippen.", "Swipe across the tray or tap.")
        }
        val description = tr("Würfelbrett", "Dice tray") + " · " + notation
        val swipe by rememberUpdatedState { delta: Offset -> launch(delta.x,delta.y) }
        val board: @Composable (Modifier) -> Unit = { modifier ->
            Canvas(modifier.aspectRatio(440f / 340f)
                .semantics { contentDescription = description }
                .pointerInput(ready) {
                    if (ready) detectTapGestures { swipe(Offset(.15f,-.85f)) }
                }
                .pointerInput(ready) {
                    if (ready) {
                        var travel = Offset.Zero
                        detectDragGestures(onDragStart = { travel = Offset.Zero },
                            onDrag = { change, amount -> change.consume(); travel += amount },
                            onDragEnd = {
                                if (travel.getDistance() > 16.dp.toPx()) swipe(travel / max(1f,size.width * .28f))
                            })
                    }
                }) {
                frame.intValue
                renderer.draw(drawContext.canvas.nativeCanvas, size.width, tray, faces)
            }
        }
        val config = LocalConfiguration.current
        val wide = config.screenWidthDp >= 540 && config.screenHeightDp < 540
        Surface(modifier = Modifier.padding(12.dp).widthIn(max = if (wide) 760.dp else 480.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge, tonalElevation = 4.dp) {
            BoxWithConstraints(Modifier.padding(18.dp)) {
                val boardWidth = if (wide) minOf(maxWidth * .5f, maxHeight * 440f / 340f)
                    else minOf(maxWidth, (maxHeight - 250.dp).coerceAtLeast(150.dp) * 440f / 340f)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (wide) board(Modifier.width(boardWidth))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(if (title == detail) tr("Würfelbrett", "Dice tray") else detail,
                                    style = MaterialTheme.typography.bodyMedium, maxLines = 2,
                                    overflow = TextOverflow.Ellipsis)
                            }
                            IconToggleButton(checked = soundOn, onCheckedChange = { enabled ->
                                soundOn = enabled
                                settings.edit { putBoolean("sound", enabled) }
                            }) {
                                Icon(painterResource(if (soundOn) R.drawable.ic_dice_sound else R.drawable.ic_dice_mute),
                                    tr("Würfelton", "Dice sound"))
                            }
                            if (cancel != null) IconButton(onClick = { if (rolled == null) cancel() }) {
                                Icon(Icons.Default.Close, tr("Abbrechen", "Cancel"))
                            }
                        }
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!wide) board(Modifier.width(boardWidth))
                            if (settled && dice != null) {
                                Text(preview(dice), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary)
                                Small("$notation  ·  " + if (sides == 100 && count == 1) {
                                    val value = dice.single()
                                    "${value / 10 % 10}0 + ${value % 10} = $value"
                                } else dice.joinToString(" + "))
                            } else {
                                Text(hint, style = MaterialTheme.typography.bodyMedium)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(notation, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Small(when {
                                            sides == 100 -> tr("Gold = Zehner · 00 + 0 = 100", "Gold = tens · 00 + 0 = 100")
                                            hasSensor && !useMotion -> tr("Sensor aus", "Motion off")
                                            hasSensor -> tr("Neigen bewegt die Würfel", "Tilt to move the dice")
                                            else -> tr("Ohne Bewegungssensor", "No motion sensor")
                                        })
                                    }
                                    if (hasSensor && ready) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Small(tr("Sensor", "Motion"))
                                        Switch(useMotion, { enabled ->
                                            useMotion = enabled
                                            settings.edit { putBoolean("motion", enabled) }
                                        }, modifier = Modifier.semantics { contentDescription = tr("Bewegungssensor", "Motion sensor") })
                                    }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val action = Modifier.weight(1f).heightIn(min = 50.dp)
                            if (settled && dice != null && onReroll != null) {
                                OutlinedButton(modifier = action, enabled = enabled,
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    onClick = {
                                        if (settled && onReroll(dice)) {
                                            settled = false
                                            rolled = Rules.roll(sides, count).toIntArray()
                                            tray.throwAgain()
                                        }
                                    }) { Text(tr("Nachwürfeln", "Reroll")) }
                            }
                            Button(modifier = action, enabled = enabled && (ready || settled),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                onClick = {
                                    if (settled && dice != null) onResult(dice)
                                    else launch(.15f,-.85f)
                                }) {
                                Text(if (settled && dice != null) accept(dice) else if (ready) tr("Werfen", "Throw")
                                    else tr("Würfelt …", "Rolling dice…"))
                            }
                        }
                    }
                }
            }
        }
    }
}

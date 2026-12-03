package com.spiderstudio.amrplayer

import android.app.Activity
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun PlayerTools(ps: PlayerState, onQueue: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var speedMenu by remember { mutableStateOf(false) }
    var sleepMenu by remember { mutableStateOf(false) }
    var sleepAt by remember { mutableLongStateOf(store.sleepAt) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            sleepAt = store.sleepAt
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val equalizer = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    fun setSleep(minutes: Int) {
        val v = when {
            minutes > 0 -> System.currentTimeMillis() + minutes * 60_000L
            else -> minutes.toLong()
        }
        store.sleepAt = v
        sleepAt = v
        sleepMenu = false
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        TextButton(onClick = onQueue, modifier = Modifier.height(48.dp)) { Text("القائمة (${ps.queue.size})", color = C.Text, fontSize = 13.sp) }
        Box {
            TextButton(onClick = { speedMenu = true }, modifier = Modifier.height(48.dp)) {
                Text("${ps.speed}x", color = if (ps.speed != 1f) C.Teal else C.Text, fontSize = 13.sp)
            }
            DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { v ->
                    DropdownMenuItem(text = { Text("${v}x") }, onClick = { ps.controller?.setPlaybackSpeed(v); speedMenu = false })
                }
            }
        }
        Box {
            TextButton(onClick = { sleepMenu = true }, modifier = Modifier.height(48.dp)) {
                val label = when {
                    sleepAt == -1L -> "نهاية الأغنية"
                    sleepAt > now -> "نوم ${formatTime(sleepAt - now)}"
                    else -> "مؤقّت النوم"
                }
                Text(label, color = if (sleepAt != 0L) C.Teal else C.Text, fontSize = 13.sp)
            }
            DropdownMenu(expanded = sleepMenu, onDismissRequest = { sleepMenu = false }) {
                listOf(10, 20, 30, 45, 60).forEach { m ->
                    DropdownMenuItem(text = { Text("بعد $m دقيقة") }, onClick = { setSleep(m) })
                }
                DropdownMenuItem(text = { Text("عند نهاية الأغنية") }, onClick = { setSleep(-1) })
                DropdownMenuItem(text = { Text("إلغاء المؤقّت") }, onClick = { setSleep(0) })
            }
        }
        TextButton(
            onClick = {
                val i = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
                    .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, store.audioSession)
                    .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                    .putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                try {
                    equalizer.launch(i)
                } catch (_: Exception) {
                    Toast.makeText(context, "ما في معادل صوت على هذا الجهاز", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.height(48.dp),
        ) { Text("المعادل", color = C.Text, fontSize = 13.sp) }
    }
}

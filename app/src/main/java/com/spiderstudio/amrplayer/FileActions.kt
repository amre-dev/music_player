package com.spiderstudio.amrplayer

import android.app.RecoverableSecurityException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

fun shareSong(context: Context, song: AudioSong) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("audio/*")
        .putExtra(Intent.EXTRA_STREAM, song.uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(song.title, song.uri)
    try {
        context.startActivity(Intent.createChooser(send, "مشاركة الأغنية"))
    } catch (_: Exception) {
        Toast.makeText(context, "تعذّرت المشاركة", Toast.LENGTH_SHORT).show()
    }
}

/** يرجّع دالة حذف: أندرويد 11+ بنافذة موافقة النظام، وأندرويد 10 بتأكيد ثم إذن النظام عند الحاجة. */
@Composable
fun rememberSongDeleter(onDeleted: (AudioSong) -> Unit): (AudioSong) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<AudioSong?>(null) }
    var confirm by remember { mutableStateOf<AudioSong?>(null) }

    fun fail() = Toast.makeText(context, "تعذّر حذف الملف", Toast.LENGTH_SHORT).show()

    var retry by remember { mutableStateOf<AudioSong?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val song = pending
        pending = null
        if (song != null && result.resultCode == android.app.Activity.RESULT_OK) {
            if (Build.VERSION.SDK_INT >= 30) onDeleted(song) else retry = song
        }
    }

    fun deleteOnQ(song: AudioSong) {
        try {
            if (context.contentResolver.delete(song.uri, null, null) > 0) onDeleted(song) else fail()
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= 29 && e is RecoverableSecurityException) {
                pending = song
                launcher.launch(IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build())
            } else {
                fail()
            }
        } catch (_: Exception) {
            fail()
        }
    }

    LaunchedEffect(retry) {
        retry?.let {
            retry = null
            deleteOnQ(it)
        }
    }

    confirm?.let { song ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("حذف من الجهاز؟") },
            text = { Text(song.title) },
            confirmButton = { TextButton(onClick = { confirm = null; deleteOnQ(song) }) { Text("حذف", color = C.Red) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("إلغاء") } },
        )
    }

    return { song ->
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                pending = song
                val request = MediaStore.createDeleteRequest(context.contentResolver, listOf(song.uri))
                launcher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            } catch (_: Exception) {
                fail()
            }
        } else {
            confirm = song
        }
    }
}

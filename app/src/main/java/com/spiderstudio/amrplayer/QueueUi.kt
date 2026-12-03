package com.spiderstudio.amrplayer

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ───────────────────────── قائمة التشغيل الحالية ─────────────────────────

@Composable
fun QueueScreen(ps: PlayerState, songsById: Map<String, AudioSong>, onClose: () -> Unit) {
    val c = ps.controller
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = ps.index.coerceAtLeast(0))
    Column(Modifier.fillMaxSize().background(C.Bg).pointerInput(Unit) { detectTapGestures {} }.systemBarsPadding().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(AppIcons.Down, "إغلاق", tint = C.Text) }
            Text("قائمة التشغيل", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { c?.clearMediaItems(); onClose() }) { Text("مسح الكل", color = C.Red) }
        }
        if (ps.shuffle) {
            Text("الخلط مفعّل: ترتيب التشغيل مختلف عن الترتيب الظاهر.", color = C.Muted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            itemsIndexed(ps.queue) { i, entry ->
                val playing = i == ps.index
                val song = songsById[entry.mediaId]
                Surface(
                    color = C.Card,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (playing) C.Teal else C.Border),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable {
                        c?.let { it.seekTo(i, 0L); it.prepare(); it.play() }
                    },
                ) {
                    Row(Modifier.padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Art(song?.uri, song?.id ?: -1L, 40.dp, 10.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, color = if (playing) C.Teal else C.Text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(entry.artist, color = C.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { c?.moveMediaItem(i, i - 1) }, enabled = i > 0) {
                            Icon(AppIcons.Up, "تحريك للأعلى", tint = if (i > 0) C.Text else C.Border)
                        }
                        IconButton(onClick = { c?.moveMediaItem(i, i + 1) }, enabled = i < ps.queue.lastIndex) {
                            Icon(AppIcons.Down, "تحريك للأسفل", tint = if (i < ps.queue.lastIndex) C.Text else C.Border)
                        }
                        IconButton(onClick = { c?.removeMediaItem(i) }) {
                            Icon(AppIcons.Close, "حذف من القائمة", tint = C.Muted)
                        }
                    }
                }
            }
        }
    }
}

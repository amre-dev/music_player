package com.spiderstudio.amrplayer

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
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
    // أثناء السحب القائمة ثابتة، وخط يبيّن وين رح تنزل الأغنية
    var dragFrom by remember(ps.queue) { mutableStateOf<Int?>(null) }
    var fingerY by remember { mutableFloatStateOf(0f) }

    /** مكان الإدراج: قبل الأغنية اللي تحت الإصبع، أو بآخر القائمة. */
    fun insertionPoint(): Int? {
        val visible = listState.layoutInfo.visibleItemsInfo
        val last = visible.lastOrNull() ?: return null
        if (fingerY > last.offset + last.size) return last.index + 1
        return (visible.firstOrNull { fingerY <= it.offset + it.size } ?: last).index
    }

    fun drop() {
        val from = dragFrom ?: return
        val before = insertionPoint()
        dragFrom = null
        if (before == null) return
        val to = if (from < before) before - 1 else before
        if (to != from) c?.moveMediaItem(from, to)
    }

    // تمرير تلقائي لما توصل لحافة القائمة
    LaunchedEffect(dragFrom) {
        while (dragFrom != null) {
            val height = listState.layoutInfo.viewportSize.height
            val edge = height * 0.1f
            if (fingerY < edge) listState.scrollBy(-18f) else if (fingerY > height - edge) listState.scrollBy(18f)
            delay(16)
        }
    }

    Column(Modifier.fillMaxSize().background(C.Bg).pointerInput(Unit) { detectTapGestures {} }.systemBarsPadding().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(AppIcons.Down, "إغلاق", tint = C.Text) }
            Text("قائمة التشغيل", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { c?.clearMediaItems(); onClose() }) { Text("مسح الكل", color = C.Red) }
        }
        if (ps.shuffle) {
            Text("الخلط مفعّل: ترتيب التشغيل مختلف عن الترتيب الظاهر.", color = C.Muted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        Box(Modifier.fillMaxSize()) {
        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            itemsIndexed(ps.queue) { i, entry ->
                val playing = i == ps.index
                val song = songsById[entry.mediaId]
                Surface(
                    color = if (dragFrom == i) C.Card2 else C.Card,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (playing) C.Teal else C.Border),
                    modifier = Modifier.fillMaxWidth().alpha(if (dragFrom == i) 0.45f else 1f).clip(RoundedCornerShape(18.dp)).clickable {
                        c?.let { it.seekTo(i, 0L); it.prepare(); it.play() }
                    },
                ) {
                    Row(Modifier.padding(start = 2.dp, end = 2.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(AppIcons.Drag, "اسحب لإعادة الترتيب", tint = C.Muted)
                        }
                        Art(song?.uri, song?.id ?: -1L, 40.dp, 10.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, color = if (playing) C.Teal else C.Text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(entry.artist, color = C.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { c?.removeMediaItem(i) }) {
                            Icon(AppIcons.Close, "حذف من القائمة", tint = C.Muted)
                        }
                    }
                }
            }
        }
        // شريط السحب فوق المقابض: برّا القائمة حتى ما ينقطع السحب أثناء التمرير
        Box(
            Modifier.align(Alignment.CenterStart).width(52.dp).fillMaxHeight().pointerInput(ps.queue) {
                detectDragGestures(
                    onDragStart = { start ->
                        fingerY = start.y
                        dragFrom = listState.layoutInfo.visibleItemsInfo
                            .firstOrNull { start.y >= it.offset && start.y <= it.offset + it.size }?.index
                    },
                    onDragEnd = { drop() },
                    onDragCancel = { dragFrom = null },
                    onDrag = { change, amount ->
                        change.consume()
                        fingerY += amount.y
                    },
                )
            },
        )
        val from = dragFrom
        if (from != null) {
            val before = insertionPoint()
            val visible = listState.layoutInfo.visibleItemsInfo
            val lineY = visible.firstOrNull { it.index == before }?.let { it.offset - 6 }
                ?: visible.lastOrNull()?.let { it.offset + it.size }
            if (lineY != null) {
                Box(Modifier.offset { IntOffset(0, lineY.coerceAtLeast(0)) }.fillMaxWidth().height(4.dp).background(C.Teal, CircleShape))
            }
            ps.queue.getOrNull(from)?.let { dragged ->
                Surface(
                    color = C.Card2,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, C.Teal),
                    modifier = Modifier.offset { IntOffset(0, fingerY.toInt() + 24) }.padding(horizontal = 40.dp).fillMaxWidth(),
                ) {
                    Text(dragged.title, color = C.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(12.dp))
                }
            }
        }
        }
    }
}

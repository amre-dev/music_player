package com.spiderstudio.amrplayer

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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    // نسخة محلية بنرتّبها أثناء السحب، وبنبعت النقلة للمشغّل عند الإفلات
    val rows = remember(ps.queue) { ps.queue.mapIndexed { i, e -> i to e }.toMutableStateList() }
    var dragKey by remember(rows) { mutableStateOf<Int?>(null) }
    var dragOffset by remember(rows) { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()

    fun swapIfNeeded() {
        val key = dragKey ?: return
        val visible = listState.layoutInfo.visibleItemsInfo
        val me = visible.firstOrNull { it.key == key } ?: return
        val from = rows.indexOfFirst { it.first == key }
        if (from != me.index) return // لسا ما انعاد رسم القائمة
        val center = me.offset + dragOffset + me.size / 2
        val target = visible.firstOrNull { it.index != from && it.index < rows.size && center >= it.offset && center <= it.offset + it.size } ?: return
        val first = listState.firstVisibleItemIndex
        val firstOffset = listState.firstVisibleItemScrollOffset
        rows.add(target.index, rows.removeAt(from))
        dragOffset -= (target.offset - me.offset)
        if (from == first || target.index == first) scope.launch { listState.scrollToItem(first, firstOffset) }
    }

    fun drop() {
        val key = dragKey ?: return
        val to = rows.indexOfFirst { it.first == key }
        dragKey = null
        dragOffset = 0f
        if (to >= 0 && to != key) c?.moveMediaItem(key, to)
    }

    // تمرير تلقائي لما توصل لحافة القائمة
    LaunchedEffect(dragKey) {
        while (dragKey != null) {
            val info = listState.layoutInfo
            val me = info.visibleItemsInfo.firstOrNull { it.key == dragKey }
            if (me != null) {
                val top = me.offset + dragOffset
                val bottom = top + me.size
                val step = when {
                    top < info.viewportStartOffset -> -18f
                    bottom > info.viewportEndOffset -> 18f
                    else -> 0f
                }
                if (step != 0f) {
                    dragOffset += listState.scrollBy(step)
                    swapIfNeeded()
                }
            }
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
        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            itemsIndexed(rows, key = { _, row -> row.first }) { i, row ->
                val (original, entry) = row
                val playing = original == ps.index
                val dragging = dragKey == original
                val song = songsById[entry.mediaId]
                Surface(
                    color = if (dragging) C.Card2 else C.Card,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (playing) C.Teal else C.Border),
                    modifier = (if (dragging) Modifier.zIndex(1f).graphicsLayer { translationY = dragOffset } else Modifier.animateItem())
                        .fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable {
                        c?.let { it.seekTo(i, 0L); it.prepare(); it.play() }
                    },
                ) {
                    Row(Modifier.padding(start = 2.dp, end = 2.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(48.dp).pointerInput(rows, original) {
                                detectDragGestures(
                                    onDragStart = { dragKey = original; dragOffset = 0f },
                                    onDragEnd = { drop() },
                                    onDragCancel = { drop() },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                        swapIfNeeded()
                                    },
                                )
                            },
                            contentAlignment = Alignment.Center,
                        ) { Icon(AppIcons.Drag, "اسحب لإعادة الترتيب", tint = C.Muted) }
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
    }
}

package com.spiderstudio.amrplayer

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player

// ───────────────────────── الشريط السفلي + المصغّر ─────────────────────────

@Composable
fun BottomBar(tab: Int, onTab: (Int) -> Unit) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = C.Teal,
        selectedTextColor = C.Teal,
        indicatorColor = C.Teal.copy(alpha = 0.15f),
        unselectedIconColor = C.Muted,
        unselectedTextColor = C.Muted,
    )
    NavigationBar(containerColor = C.Card) {
        NavigationBarItem(
            selected = tab == 0, onClick = { onTab(0) }, colors = colors,
            icon = { Icon(AppIcons.MusicNote, contentDescription = null) },
            label = { Text("المكتبة") },
        )
        NavigationBarItem(
            selected = tab == 1, onClick = { onTab(1) }, colors = colors,
            icon = { Icon(AppIcons.Heart, contentDescription = null) },
            label = { Text("المفضلة") },
        )
        NavigationBarItem(
            selected = tab == 2, onClick = { onTab(2) }, colors = colors,
            icon = { Icon(AppIcons.Lists, contentDescription = null) },
            label = { Text("القوائم") },
        )
    }
}

@Composable
fun MiniPlayer(ps: PlayerState, song: AudioSong?, onOpen: () -> Unit) {
    val c = ps.controller
    val frac = if (ps.duration > 0) (ps.position.toFloat() / ps.duration).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth().background(C.Card2).clickable(onClick = onOpen)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(C.Border)) {
            Box(Modifier.fillMaxWidth(frac).height(2.dp).background(C.Teal))
        }
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(song?.uri, song?.id ?: -1L, 44.dp, 10.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ps.title, color = C.Text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(ps.artist, color = C.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                IconButton(onClick = { c?.let { if (it.isPlaying) it.pause() else it.play() } }) {
                    Icon(
                        if (ps.playing) AppIcons.Pause else AppIcons.Play,
                        if (ps.playing) "إيقاف مؤقت" else "تشغيل",
                        tint = C.Teal,
                        modifier = Modifier.size(32.dp),
                    )
                }
                IconButton(onClick = { c?.seekToNextMediaItem() }) {
                    Icon(AppIcons.Next, "التالي", tint = C.Text)
                }
            }
        }
    }
}

// ───────────────────────── شاشة التشغيل ─────────────────────────

@Composable
fun FullPlayer(ps: PlayerState, song: AudioSong?, isFav: Boolean, onFav: () -> Unit, onQueue: () -> Unit, onClose: () -> Unit) {
    val c = ps.controller
    var drag by remember { mutableStateOf<Float?>(null) }
    val frac = if (ps.duration > 0) (ps.position.toFloat() / ps.duration).coerceIn(0f, 1f) else 0f

    Column(
        Modifier.fillMaxSize().background(C.Bg).pointerInput(Unit) { detectTapGestures {} }.systemBarsPadding().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(AppIcons.Down, "إغلاق", tint = C.Text) }
            Spacer(Modifier.weight(1f))
            Text("قيد التشغيل", color = C.Muted, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onFav) {
                Icon(
                    if (isFav) AppIcons.Heart else AppIcons.HeartOutline,
                    "المفضلة",
                    tint = if (isFav) C.Teal else C.Muted,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Art(song?.uri, song?.id ?: -1L, 250.dp, 24.dp)
        Spacer(Modifier.weight(1f))
        Text(ps.title, color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(ps.artist, color = C.Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        if (ps.error != null) {
            Spacer(Modifier.height(6.dp))
            Text(ps.error ?: "", color = C.Red, fontSize = 13.sp)
        }
        Spacer(Modifier.height(18.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Slider(
                value = drag ?: frac,
                onValueChange = { drag = it },
                onValueChangeFinished = {
                    val d = drag
                    if (d != null && ps.duration > 0) {
                        val target = (d * ps.duration).toLong()
                        c?.seekTo(target)
                        ps.position = target
                    }
                    drag = null
                },
                colors = SliderDefaults.colors(
                    thumbColor = C.Teal,
                    activeTrackColor = C.Teal,
                    inactiveTrackColor = C.Border,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                val shown = if (drag != null) (drag!! * ps.duration).toLong() else ps.position
                Text(formatTime(shown), color = C.Muted, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text(formatTime(ps.duration), color = C.Muted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { c?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }, modifier = Modifier.size(52.dp)) {
                    Icon(AppIcons.Shuffle, "خلط", tint = if (ps.shuffle) C.Teal else C.Muted)
                }
                IconButton(onClick = { c?.seekToPreviousMediaItem() }, modifier = Modifier.size(56.dp)) {
                    Icon(AppIcons.Prev, "السابق", tint = C.Text, modifier = Modifier.size(34.dp))
                }
                Surface(
                    color = C.Teal,
                    shape = CircleShape,
                    modifier = Modifier.size(68.dp).clip(CircleShape).clickable {
                        c?.let { if (it.isPlaying) it.pause() else it.play() }
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (ps.playing) AppIcons.Pause else AppIcons.Play,
                            if (ps.playing) "إيقاف مؤقت" else "تشغيل",
                            tint = C.OnTeal,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
                IconButton(onClick = { c?.seekToNextMediaItem() }, modifier = Modifier.size(56.dp)) {
                    Icon(AppIcons.Next, "التالي", tint = C.Text, modifier = Modifier.size(34.dp))
                }
                IconButton(
                    onClick = {
                        c?.let {
                            it.repeatMode = when (it.repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
                        }
                    },
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(
                        if (ps.repeat == Player.REPEAT_MODE_ONE) AppIcons.RepeatOne else AppIcons.Repeat,
                        "تكرار",
                        tint = if (ps.repeat == Player.REPEAT_MODE_OFF) C.Muted else C.Teal,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        PlayerTools(ps, onQueue)
        Spacer(Modifier.height(18.dp))
    }
}

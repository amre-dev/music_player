package com.spiderstudio.amrplayer

import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ───────────────────────── المكتبة ─────────────────────────

class SongActions(
    val addToPlaylist: (AudioSong) -> Unit,
    val share: (AudioSong) -> Unit,
    val delete: (AudioSong) -> Unit,
    val removeFromPlaylist: ((AudioSong) -> Unit)?,
)

@Composable
fun LibraryScreen(
    title: String,
    countText: String,
    libTab: LibTab?,
    onLibTab: (LibTab) -> Unit,
    groups: List<SongGroup>?,
    onGroup: (String) -> Unit,
    onBack: (() -> Unit)?,
    showSort: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    sortMode: SortMode,
    onSort: (SortMode) -> Unit,
    cards: Boolean,
    onCards: (Boolean) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    loaded: Boolean,
    emptyText: String,
    songs: List<AudioSong>,
    playingId: String?,
    favs: Set<String>,
    onPlay: (Int) -> Unit,
    onFav: (Long) -> Unit,
    onQueueAdd: (AudioSong, Boolean) -> Unit,
    actions: SongActions,
    error: String?,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(14.dp))
        Text("AmrPlayer", color = C.Teal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(AppIcons.Back, "رجوع", tint = C.Text) }
            }
            Text(title, color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(countText, color = C.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(50),
            placeholder = { Text("ابحث بالاسم أو الفنان أو الألبوم") },
            leadingIcon = { Icon(AppIcons.Search, null, tint = C.Muted) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = C.Text,
                unfocusedTextColor = C.Text,
                focusedBorderColor = C.Teal,
                unfocusedBorderColor = C.Border,
                cursorColor = C.Teal,
                focusedPlaceholderColor = C.Muted,
                unfocusedPlaceholderColor = C.Muted,
            ),
        )
        Spacer(Modifier.height(10.dp))
        if (libTab != null) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LibTab.entries.forEach { t -> Pill(t.label, t == libTab) { onLibTab(t) } }
            }
            Spacer(Modifier.height(4.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterButton(sortMode, onSort, cards, onCards, showSort)
            Spacer(Modifier.weight(1f))
            if (groups == null && songs.isNotEmpty()) {
                Pill("تشغيل الكل", false) { onPlayAll(false) }
                Pill("خلط", false) { onPlayAll(true) }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (error != null) {
            Text(error, color = C.Red, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
        }

        if (!loaded) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("جاري تحميل المكتبة...", color = C.Muted)
            }
        } else if (groups?.isEmpty() ?: songs.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(emptyText, color = C.Muted, textAlign = TextAlign.Center)
            }
        } else if (cards) {
            val artSize = ((LocalConfiguration.current.screenWidthDp - 32 - 10) / 2 - 16).dp
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (groups != null) {
                    gridItems(groups, key = { it.key }) { g -> GroupCard(g, artSize) { onGroup(g.key) } }
                } else {
                    gridItemsIndexed(songs, key = { _, song -> song.id }) { i, song ->
                        SongCard(
                            song = song,
                            artSize = artSize,
                            playing = playingId == song.id.toString(),
                            fav = favs.contains(song.id.toString()),
                            onClick = { onPlay(i) },
                            onFav = { onFav(song.id) },
                            menu = { SongMenu(song, onQueueAdd, actions) },
                        )
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 8.dp), modifier = Modifier.fillMaxSize()) {
                if (groups != null) {
                    items(groups, key = { it.key }) { g -> GroupRow(g) { onGroup(g.key) } }
                } else {
                    itemsIndexed(songs, key = { _, song -> song.id }) { i, song ->
                        SongRow(
                            song = song,
                            playing = playingId == song.id.toString(),
                            fav = favs.contains(song.id.toString()),
                            onClick = { onPlay(i) },
                            onFav = { onFav(song.id) },
                            menu = { SongMenu(song, onQueueAdd, actions) },
                        )
                    }
                }
            }
        }
    }
}

/** كل خيارات العرض والفرز بزر واحد، والاختيار بينحفظ. */
@Composable
private fun FilterButton(sortMode: SortMode, onSort: (SortMode) -> Unit, cards: Boolean, onCards: (Boolean) -> Unit, showSort: Boolean) {
    var open by remember { mutableStateOf(false) }
    val view = if (cards) "بطاقات" else "قائمة"
    Box {
        Pill(if (showSort) "العرض: $view · ${sortMode.label}" else "العرض: $view", true) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MenuChoice("عرض بطاقات", cards) { open = false; onCards(true) }
            MenuChoice("عرض قائمة", !cards) { open = false; onCards(false) }
            if (showSort) {
                HorizontalDivider()
                SortMode.entries.forEach { m -> MenuChoice("ترتيب حسب ${m.label}", m == sortMode) { open = false; onSort(m) } }
            }
        }
    }
}

@Composable
private fun MenuChoice(text: String, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, color = if (selected) C.Teal else C.Text) },
        trailingIcon = { if (selected) Text("✓", color = C.Teal) },
        onClick = onClick,
    )
}

@Composable
private fun SongMenu(song: AudioSong, onQueueAdd: (AudioSong, Boolean) -> Unit, actions: SongActions) {
    var menu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menu = true }) { Icon(AppIcons.More, "خيارات", tint = C.Muted) }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("شغّل التالي") }, onClick = { menu = false; onQueueAdd(song, true) })
            DropdownMenuItem(text = { Text("أضف للقائمة الحالية") }, onClick = { menu = false; onQueueAdd(song, false) })
            DropdownMenuItem(text = { Text("أضف إلى قائمة تشغيل") }, onClick = { menu = false; actions.addToPlaylist(song) })
            actions.removeFromPlaylist?.let { remove ->
                DropdownMenuItem(text = { Text("إزالة من هذه القائمة") }, onClick = { menu = false; remove(song) })
            }
            DropdownMenuItem(text = { Text("مشاركة") }, onClick = { menu = false; actions.share(song) })
            DropdownMenuItem(text = { Text("حذف من الجهاز", color = C.Red) }, onClick = { menu = false; actions.delete(song) })
        }
    }
}

@Composable
private fun SongCard(song: AudioSong, artSize: Dp, playing: Boolean, fav: Boolean, onClick: () -> Unit, onFav: () -> Unit, menu: @Composable () -> Unit) {
    Surface(
        color = C.Card,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (playing) 2.dp else 1.dp, if (playing) C.Teal else C.Border),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(8.dp)) {
            Art(song.uri, song.id, artSize, 14.dp)
            Spacer(Modifier.height(8.dp))
            Text(song.title, color = if (playing) C.Teal else C.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, color = C.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (song.duration > 0) formatTime(song.duration) else "", color = C.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                IconButton(onClick = onFav) {
                    Icon(
                        if (fav) AppIcons.Heart else AppIcons.HeartOutline,
                        contentDescription = if (fav) "إزالة من المفضلة" else "إضافة للمفضلة",
                        tint = if (fav) C.Teal else C.Muted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                menu()
            }
        }
    }
}

@Composable
private fun GroupCard(group: SongGroup, artSize: Dp, onClick: () -> Unit) {
    val first = group.songs.first()
    Surface(
        color = C.Card,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, C.Border),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(8.dp)) {
            Art(first.uri, first.id, artSize, 14.dp)
            Spacer(Modifier.height(8.dp))
            Text(group.title, color = C.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${group.songs.size} أغنية", color = C.Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) C.Teal.copy(alpha = 0.15f) else C.Card,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (selected) C.Teal else C.Border),
        modifier = Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable(onClick = onClick),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
            text,
            color = if (selected) C.Teal else C.Muted,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
      }
    }
}

@Composable
private fun SongRow(song: AudioSong, playing: Boolean, fav: Boolean, onClick: () -> Unit, onFav: () -> Unit, menu: @Composable () -> Unit) {
    Surface(
        color = C.Card,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (playing) C.Teal else C.Border),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(start = 6.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(6.dp))
            Art(song.uri, song.id, 48.dp, 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    song.title,
                    color = if (playing) C.Teal else C.Text,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(song.artist, color = C.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                if (song.duration > 0) formatTime(song.duration) else "",
                color = C.Muted,
                fontSize = 12.sp,
            )
            IconButton(onClick = onFav) {
                Icon(
                    if (fav) AppIcons.Heart else AppIcons.HeartOutline,
                    contentDescription = if (fav) "إزالة من المفضلة" else "إضافة للمفضلة",
                    tint = if (fav) C.Teal else C.Muted,
                    modifier = Modifier.size(22.dp),
                )
            }
            menu()
        }
    }
}

@Composable
private fun GroupRow(group: SongGroup, onClick: () -> Unit) {
    val first = group.songs.first()
    Surface(
        color = C.Card,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, C.Border),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(first.uri, first.id, 48.dp, 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(group.title, color = C.Text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (group.subtitle.isNotBlank()) {
                    Text(group.subtitle, color = C.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text("${group.songs.size} أغنية", color = C.Muted, fontSize = 12.sp)
        }
    }
}

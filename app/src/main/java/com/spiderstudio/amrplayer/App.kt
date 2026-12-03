package com.spiderstudio.amrplayer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ───────────────────────── صلاحيات ─────────────────────────

private fun audioPermission(): String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED

// ───────────────────────── الجذر ─────────────────────────

@Composable
fun AppRoot(resumeTick: Int, openUri: Uri?, onOpenHandled: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    val ps = rememberPlayerState(context)

    var granted by remember { mutableStateOf(hasAudioPermission(context)) }
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(resumeTick) { granted = hasAudioPermission(context) }

    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        asked = true
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    // إذن الإشعارات (أندرويد 13+) بعد منح إذن الصوت
    LaunchedEffect(granted) {
        if (granted && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // المكتبة
    var songs by remember { mutableStateOf(emptyList<AudioSong>()) }
    var loaded by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(granted, refreshKey) {
        if (granted) {
            songs = withContext(Dispatchers.IO) { readSongs(context) }
            loaded = true
        }
    }

    // مراقبة MediaStore: أي أغنية جديدة بتظهر لحالها
    DisposableEffect(granted) {
        if (!granted) {
            onDispose { }
        } else {
            val handler = Handler(Looper.getMainLooper())
            val reload = Runnable { refreshKey++ }
            val observer = object : ContentObserver(handler) {
                override fun onChange(selfChange: Boolean) {
                    handler.removeCallbacks(reload)
                    handler.postDelayed(reload, 800)
                }
            }
            context.contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)
            onDispose {
                context.contentResolver.unregisterContentObserver(observer)
                handler.removeCallbacks(reload)
            }
        }
    }

    var favs by remember(refreshKey) { mutableStateOf(store.favorites()) }
    var sortMode by remember { mutableStateOf(store.sortMode) }
    var cards by remember { mutableStateOf(store.cards) }
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showFull by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    var libTab by remember { mutableStateOf(store.libTab) }
    var openGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var openList by rememberSaveable { mutableStateOf<String?>(null) }

    val db = remember { Db.get(context) }
    var dbTick by remember { mutableIntStateOf(0) }
    val playlists = remember(dbTick, tab) { db.playlists() }
    val playlistId = openList?.removePrefix("p:")?.toLongOrNull()
    val listSongs = remember(openList, songs, dbTick, tab) {
        when {
            openList == "recent" -> songs.sortedByDescending { it.added }.take(100)
            openList == "top" -> resolveSongs(db.mostPlayed(), songs)
            playlistId != null -> resolveSongs(db.items(playlistId), songs)
            else -> emptyList()
        }
    }
    val listTitle = when (openList) {
        "recent" -> "المضافة حديثاً"
        "top" -> "الأكثر تشغيلاً"
        else -> playlists.firstOrNull { it.id == playlistId }?.name ?: "قائمة"
    }
    var adding by remember { mutableStateOf<AudioSong?>(null) }
    val deleter = rememberSongDeleter { song ->
        val c = ps.controller
        if (c != null) {
            for (i in c.mediaItemCount - 1 downTo 0) {
                if (c.getMediaItemAt(i).mediaId == song.id.toString()) c.removeMediaItem(i)
            }
        }
        if (favs.contains(song.id.toString())) removeFavorite(store, song.id)
        refreshKey++
    }

    val sorted = remember(songs, sortMode) { sortSongs(songs, sortMode) }
    val grouping = if (tab == 0) libTab else LibTab.SONGS
    val allGroups = remember(songs, grouping) { groupSongs(songs, grouping) }
    val group = allGroups.firstOrNull { it.key == openGroup }
    val groups = if (grouping == LibTab.SONGS || group != null) null else {
        val q = query.trim()
        if (q.isEmpty()) allGroups else allGroups.filter { it.title.contains(q, true) || it.subtitle.contains(q, true) }
    }
    val visible = remember(sorted, group, query, tab, favs, listSongs, sortMode) {
        val base = when {
            tab == 1 -> sorted.filter { favs.contains(it.id.toString()) }
            tab == 2 -> listSongs
            // داخل الألبوم نحافظ على ترتيب المقاطع
            group != null -> if (grouping == LibTab.ALBUMS) group.songs else sortSongs(group.songs, sortMode)
            else -> sorted
        }
        val q = query.trim()
        if (q.isEmpty()) base else base.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
        }
    }
    val songsById = remember(songs) { songs.associateBy { it.id.toString() } }

    fun play(list: List<AudioSong>, index: Int) {
        val c = ps.controller ?: return
        if (index < 0 || index >= list.size) return
        ps.error = null
        c.setMediaItems(list.map { toMediaItem(it) }, index, 0L)
        c.prepare()
        c.play()
    }

    fun toggleFav(id: Long) {
        val key = id.toString()
        val next = HashSet(favs)
        if (!next.add(key)) next.remove(key)
        favs = next
        store.saveFavorites(next)
    }

    // استرجاع آخر جلسة (بدون تشغيل تلقائي). لازم يسبق فتح الملف الخارجي
    var restored by remember { mutableStateOf(false) }
    LaunchedEffect(ps.controller, loaded, songs) {
        val c = ps.controller ?: return@LaunchedEffect
        if (restored || !loaded || songs.isEmpty()) return@LaunchedEffect
        restored = true
        if (c.mediaItemCount != 0 || openUri != null) return@LaunchedEffect
        val byId = songs.associateBy { it.id }
        var list = store.queue.mapNotNull { byId[it] }
        // الفهرس المحفوظ أولاً (القائمة ممكن تحوي تكرار)
        var idx = store.lastIndex
        if (list.getOrNull(idx)?.id != store.lastId) idx = list.indexOfFirst { it.id == store.lastId }
        if (idx < 0) {
            list = sorted
            idx = list.indexOfFirst { it.id == store.lastId }
        }
        if (idx >= 0) {
            c.setMediaItems(list.map { toMediaItem(it) }, idx, store.lastPos)
            c.prepare()
        }
    }

    // فتح ملف من تطبيق خارجي: من المكتبة إن وُجد، وإلا نشغّل الرابط نفسه
    LaunchedEffect(ps.controller, loaded, openUri) {
        val uri = openUri ?: return@LaunchedEffect
        val c = ps.controller ?: return@LaunchedEffect
        if (granted && !loaded) return@LaunchedEffect
        val id = if (uri.authority == "media") uri.lastPathSegment?.toLongOrNull() else null
        val idx = if (id != null) sorted.indexOfFirst { it.id == id } else -1
        if (idx >= 0) {
            play(sorted, idx)
        } else {
            val name = withContext(Dispatchers.IO) { displayName(context, uri) }
            ps.error = null
            c.setMediaItem(
                MediaItem.Builder()
                    .setMediaId("ext:$uri")
                    .setUri(uri)
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(name).build())
                    .build(),
            )
            c.prepare()
            c.play()
        }
        showFull = true
        onOpenHandled()
    }

    // تحديث موضع الواجهة (الحفظ صار بالخدمة)
    LaunchedEffect(ps.controller) {
        while (true) {
            val c = ps.controller
            if (c != null) {
                ps.position = c.currentPosition.coerceAtLeast(0L)
                if (c.duration > 0) ps.duration = c.duration
            }
            delay(500)
        }
    }

    // إذا فضيت القائمة نسكّر شاشة التشغيل
    LaunchedEffect(ps.controller, ps.queue.isEmpty()) {
        if (ps.controller != null && ps.queue.isEmpty()) {
            showQueue = false
            showFull = false
        }
    }

    val current = ps.mediaId?.let { id -> songs.firstOrNull { it.id.toString() == id } }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        Scaffold(
            containerColor = C.Bg,
            bottomBar = {
                Column {
                    if (ps.mediaId != null) {
                        MiniPlayer(ps, current, onOpen = { showFull = true })
                    }
                    BottomBar(tab) { tab = it; openGroup = null; openList = null; query = "" }
                }
            },
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize()) {
                if (!granted) {
                    PermissionScreen(
                        asked = asked,
                        onAllow = { audioLauncher.launch(audioPermission()) },
                        onSettings = {
                            val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            try { context.startActivity(i) } catch (_: Exception) { }
                        },
                    )
                } else if (tab == 2 && openList == null) {
                    PlaylistsScreen(
                        playlists = playlists,
                        onOpen = { openList = it; query = "" },
                        onCreate = { db.create(it); dbTick++ },
                        onRename = { id, name -> db.rename(id, name); dbTick++ },
                        onDelete = { db.delete(it); dbTick++ },
                    )
                } else {
                    LibraryScreen(
                        title = if (tab == 1) "المفضلة" else if (tab == 2) listTitle else group?.title ?: libTab.label,
                        countText = if (groups != null) "العدد: ${groups.size}" else "${visible.size} أغنية",
                        libTab = if (tab == 0 && group == null) libTab else null,
                        onLibTab = { libTab = it; store.libTab = it; openGroup = null; query = "" },
                        groups = groups,
                        onGroup = { openGroup = it; query = "" },
                        onBack = if (tab == 0 && group != null) ({ openGroup = null; query = "" })
                            else if (tab == 2) ({ openList = null; query = "" }) else null,
                        showSort = tab == 1 || (tab == 0 && (grouping == LibTab.SONGS || (group != null && grouping != LibTab.ALBUMS))),
                        query = query,
                        onQuery = { query = it },
                        sortMode = sortMode,
                        onSort = { sortMode = it; store.sortMode = it },
                        cards = cards,
                        onCards = { cards = it; store.cards = it },
                        onPlayAll = { shuffle ->
                            ps.controller?.let { c ->
                                c.shuffleModeEnabled = shuffle
                                play(visible, if (shuffle) visible.indices.randomOrNull() ?: 0 else 0)
                            }
                        },
                        loaded = loaded,
                        emptyText = if (tab == 2) "ما في أغاني بهاي القائمة بعد." else if (tab == 1) "ما في أغاني مفضلة بعد. اضغط القلب بجانب أي أغنية." else "ما لقينا أغاني على الجهاز.",
                        songs = visible,
                        playingId = ps.mediaId,
                        favs = favs,
                        onPlay = { idx -> play(visible, idx) },
                        onFav = { toggleFav(it) },
                        onQueueAdd = { song, next -> ps.controller?.enqueue(song, next) },
                        actions = SongActions(
                            addToPlaylist = { adding = it },
                            share = { shareSong(context, it) },
                            delete = deleter,
                            removeFromPlaylist = if (tab == 2 && playlistId != null) ({ db.remove(playlistId, it); dbTick++ }) else null,
                        ),
                        error = ps.error,
                    )
                }
            }
        }

        if (tab == 0 && group != null) {
            BackHandler { openGroup = null; query = "" }
        }

        if (tab == 2 && openList != null) {
            BackHandler { openList = null; query = "" }
        }

        adding?.let { song ->
            AddToPlaylistDialog(
                playlists = playlists,
                onDismiss = { adding = null },
                onPick = { db.add(it, song); dbTick++; adding = null },
                onCreate = { db.add(db.create(it), song); dbTick++; adding = null },
            )
        }

        if (showFull && ps.mediaId != null) {
            BackHandler { showFull = false }
            FullPlayer(
                ps = ps,
                song = current,
                isFav = current != null && favs.contains(current.id.toString()),
                onFav = { current?.let { toggleFav(it.id) } },
                onQueue = { showQueue = true },
                onClose = { showFull = false },
            )
        }

        if (showFull && showQueue && ps.mediaId != null) {
            BackHandler { showQueue = false }
            QueueScreen(ps, songsById, onClose = { showQueue = false })
        }
    }
}

private fun displayName(context: Context, uri: Uri): String {
    val name = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }
    return name ?: uri.lastPathSegment ?: "مقطع صوتي"
}

private fun removeFavorite(store: Store, id: Long) {
    val next = HashSet(store.favorites())
    next.remove(id.toString())
    store.saveFavorites(next)
}

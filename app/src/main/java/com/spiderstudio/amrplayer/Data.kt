package com.spiderstudio.amrplayer

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class AudioSong(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val added: Long,
    val uri: Uri,
    val albumId: Long,
    val folder: String,
    val track: Int,
)

/** قراءة المكتبة من MediaStore فقط. أي فشل يرجّع قائمة فاضية بدل الانهيار. */
fun readSongs(context: Context): List<AudioSong> {
    val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATE_ADDED,
        MediaStore.Audio.Media.ALBUM_ID,
        MediaStore.Audio.Media.RELATIVE_PATH,
        MediaStore.Audio.Media.TRACK,
    )
    val selection = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ?)"
    val args = arrayOf("Music/%")
    val out = ArrayList<AudioSong>()
    try {
        context.contentResolver.query(collection, projection, selection, args, null)?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val iDur = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val iAdded = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val iAlbumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val iPath = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val iTrack = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            while (c.moveToNext()) {
                val id = c.getLong(iId)
                out += AudioSong(
                    id = id,
                    title = c.getString(iTitle)?.takeIf { it.isNotBlank() } ?: "مقطع صوتي",
                    artist = c.getString(iArtist)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "فنان غير معروف",
                    album = c.getString(iAlbum)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "",
                    duration = c.getLong(iDur),
                    added = c.getLong(iAdded),
                    uri = ContentUris.withAppendedId(collection, id),
                    albumId = c.getLong(iAlbumId),
                    folder = c.getString(iPath)?.trimEnd('/') ?: "",
                    track = c.getInt(iTrack),
                )
            }
        }
    } catch (_: Exception) {
        return emptyList()
    }
    return out
}

fun formatTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}

/** تخزين خفيف محلي: المفضلة + آخر جلسة تشغيل (تكتبها الخدمة). */
class Store(context: Context) {
    private val sp = context.getSharedPreferences("amrplayer", Context.MODE_PRIVATE)

    fun watch(l: android.content.SharedPreferences.OnSharedPreferenceChangeListener) = sp.registerOnSharedPreferenceChangeListener(l)
    fun unwatch(l: android.content.SharedPreferences.OnSharedPreferenceChangeListener) = sp.unregisterOnSharedPreferenceChangeListener(l)

    fun favorites(): Set<String> = HashSet(sp.getStringSet("favs", emptySet()) ?: emptySet())
    fun saveFavorites(s: Set<String>) { sp.edit().putStringSet("favs", HashSet(s)).apply() }

    var lastId: Long
        get() = sp.getLong("last_id", -1L)
        set(v) { sp.edit().putLong("last_id", v).apply() }
    var lastPos: Long
        get() = sp.getLong("last_pos", 0L)
        set(v) { sp.edit().putLong("last_pos", v).apply() }
    var lastIndex: Int
        get() = sp.getInt("last_index", -1)
        set(v) { sp.edit().putInt("last_index", v).apply() }
    var queue: List<Long>
        get() = (sp.getString("queue", "") ?: "").split(',').mapNotNull { it.toLongOrNull() }
        set(v) { sp.edit().putString("queue", v.joinToString(",")).apply() }
    var shuffle: Boolean
        get() = sp.getBoolean("shuffle", false)
        set(v) { sp.edit().putBoolean("shuffle", v).apply() }
    var sortMode: SortMode
        get() = SortMode.entries.getOrElse(sp.getInt("sort_mode", 0)) { SortMode.NAME }
        set(v) { sp.edit().putInt("sort_mode", v.ordinal).apply() }
    var cards: Boolean
        get() = sp.getBoolean("view_cards", true)
        set(v) { sp.edit().putBoolean("view_cards", v).apply() }
    var libTab: LibTab
        get() = LibTab.entries.getOrElse(sp.getInt("lib_tab", 0)) { LibTab.SONGS }
        set(v) { sp.edit().putInt("lib_tab", v.ordinal).apply() }

    var speed: Float
        get() = sp.getFloat("speed", 1f)
        set(v) { sp.edit().putFloat("speed", v).apply() }
    var audioSession: Int
        get() = sp.getInt("audio_session", 0)
        set(v) { sp.edit().putInt("audio_session", v).apply() }

    /** مؤقّت النوم: 0 متوقف، -1 عند نهاية الأغنية، غير هيك وقت الإيقاف بالملي ثانية. */
    var sleepAt: Long
        get() = sp.getLong("sleep_at", 0L)
        set(v) { sp.edit().putLong("sleep_at", v).apply() }

    var repeat: Int
        get() = sp.getInt("repeat", 0)
        set(v) { sp.edit().putInt("repeat", v).apply() }
}

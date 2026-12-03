package com.spiderstudio.amrplayer

enum class SortMode(val label: String) { NAME("الاسم"), NEWEST("المضافة حديثاً"), ARTIST("الفنان"), DURATION("المدة") }

fun sortSongs(songs: List<AudioSong>, mode: SortMode): List<AudioSong> = when (mode) {
    SortMode.NAME -> songs.sortedBy { it.title.lowercase() }
    SortMode.NEWEST -> songs.sortedByDescending { it.added }
    SortMode.ARTIST -> songs.sortedWith(compareBy<AudioSong> { it.artist.lowercase() }.thenBy { it.title.lowercase() })
    SortMode.DURATION -> songs.sortedByDescending { it.duration }
}

/** تجميع المكتبة: ألبومات / فنانين / مجلدات. */
enum class LibTab(val label: String) { SONGS("الأغاني"), ALBUMS("الألبومات"), ARTISTS("الفنانين"), FOLDERS("المجلدات") }

data class SongGroup(val key: String, val title: String, val subtitle: String, val songs: List<AudioSong>)

fun groupSongs(songs: List<AudioSong>, tab: LibTab): List<SongGroup> {
    val groups = when (tab) {
        LibTab.SONGS -> emptyList()
        LibTab.ALBUMS -> songs.groupBy { it.albumId }.map { (id, list) ->
            val artists = list.map { it.artist }.distinct()
            SongGroup(
                key = id.toString(),
                title = list.first().album.ifBlank { "ألبوم غير معروف" },
                subtitle = if (artists.size == 1) artists.first() else "فنانين متعددين",
                songs = list.sortedWith(compareBy<AudioSong> { it.track }.thenBy { it.title.lowercase() }),
            )
        }
        LibTab.ARTISTS -> songs.groupBy { it.artist }.map { (name, list) ->
            SongGroup(name, name, "", list.sortedBy { it.title.lowercase() })
        }
        LibTab.FOLDERS -> songs.groupBy { it.folder }.map { (path, list) ->
            SongGroup(
                key = path,
                title = path.substringAfterLast('/').ifBlank { "الذاكرة الرئيسية" },
                subtitle = path,
                songs = list.sortedBy { it.title.lowercase() },
            )
        }
    }
    return groups.sortedBy { it.title.lowercase() }
}

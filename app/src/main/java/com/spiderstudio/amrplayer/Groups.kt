package com.spiderstudio.amrplayer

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

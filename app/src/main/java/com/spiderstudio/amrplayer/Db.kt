package com.spiderstudio.amrplayer

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Playlist(val id: Long, val name: String, val count: Int)

/** مرجع أغنية: رقم MediaStore مع احتياط بالعنوان والفنان لو تغيّر الرقم. */
data class SongRef(val id: Long, val title: String, val artist: String)

fun resolveSongs(refs: List<SongRef>, songs: List<AudioSong>): List<AudioSong> {
    val byId = songs.associateBy { it.id }
    val byName = songs.associateBy { it.title to it.artist }
    return refs.mapNotNull { byId[it.id] ?: byName[it.title to it.artist] }.distinctBy { it.id }
}

/** قوائم التشغيل وإحصاءات التشغيل (SQLite مباشرة بدون مكتبات إضافية). */
class Db private constructor(context: Context) : SQLiteOpenHelper(context, "amrplayer.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE playlists(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL)")
        db.execSQL("CREATE TABLE items(playlist_id INTEGER NOT NULL, song_id INTEGER NOT NULL, title TEXT NOT NULL, artist TEXT NOT NULL, UNIQUE(playlist_id, song_id))")
        db.execSQL("CREATE TABLE plays(song_id INTEGER PRIMARY KEY, title TEXT NOT NULL, artist TEXT NOT NULL, count INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun playlists(): List<Playlist> {
        val out = ArrayList<Playlist>()
        readableDatabase.rawQuery(
            "SELECT p.id, p.name, COUNT(i.song_id) FROM playlists p LEFT JOIN items i ON i.playlist_id = p.id GROUP BY p.id ORDER BY p.name",
            null,
        ).use { while (it.moveToNext()) out += Playlist(it.getLong(0), it.getString(1), it.getInt(2)) }
        return out
    }

    fun create(name: String): Long = writableDatabase.insert("playlists", null, ContentValues().apply { put("name", name) })

    fun rename(id: Long, name: String) {
        writableDatabase.update("playlists", ContentValues().apply { put("name", name) }, "id = ?", arrayOf(id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("items", "playlist_id = ?", arrayOf(id.toString()))
        writableDatabase.delete("playlists", "id = ?", arrayOf(id.toString()))
    }

    fun add(playlist: Long, song: AudioSong) {
        val v = ContentValues().apply {
            put("playlist_id", playlist)
            put("song_id", song.id)
            put("title", song.title)
            put("artist", song.artist)
        }
        writableDatabase.insertWithOnConflict("items", null, v, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun remove(playlist: Long, song: AudioSong) {
        writableDatabase.delete(
            "items",
            "playlist_id = ? AND (song_id = ? OR (title = ? AND artist = ?))",
            arrayOf(playlist.toString(), song.id.toString(), song.title, song.artist),
        )
    }

    fun items(playlist: Long): List<SongRef> =
        refs("SELECT song_id, title, artist FROM items WHERE playlist_id = ? ORDER BY rowid", arrayOf(playlist.toString()))

    fun mostPlayed(): List<SongRef> = refs("SELECT song_id, title, artist FROM plays ORDER BY count DESC LIMIT 100", null)

    fun countPlay(id: Long, title: String, artist: String) {
        val db = writableDatabase
        db.execSQL("INSERT OR IGNORE INTO plays(song_id, title, artist, count) VALUES(?, ?, ?, 0)", arrayOf<Any>(id, title, artist))
        db.execSQL("UPDATE plays SET count = count + 1 WHERE song_id = ?", arrayOf<Any>(id))
    }

    private fun refs(sql: String, args: Array<String>?): List<SongRef> {
        val out = ArrayList<SongRef>()
        readableDatabase.rawQuery(sql, args).use { while (it.moveToNext()) out += SongRef(it.getLong(0), it.getString(1), it.getString(2)) }
        return out
    }

    companion object {
        @Volatile private var instance: Db? = null
        fun get(context: Context): Db =
            instance ?: synchronized(this) { instance ?: Db(context.applicationContext).also { instance = it } }
    }
}

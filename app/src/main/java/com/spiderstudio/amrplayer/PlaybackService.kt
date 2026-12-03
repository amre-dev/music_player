package com.spiderstudio.amrplayer

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/** المشغّل يعيش هون (مو بالواجهة) فيكمل بعد إغلاق التطبيق، وهو اللي بيحفظ الجلسة. */
class PlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private lateinit var store: Store
    private val handler = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            savePosition()
            if (player?.isPlaying == true) handler.postDelayed(this, 3000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true, // تركيز الصوت
            )
            .setHandleAudioBecomingNoisy(true) // إيقاف عند فصل السماعة
            .build()
        exo.shuffleModeEnabled = store.shuffle
        exo.repeatMode = store.repeat
        exo.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (events.contains(Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)) store.shuffle = player.shuffleModeEnabled
                if (events.contains(Player.EVENT_REPEAT_MODE_CHANGED)) store.repeat = player.repeatMode
                if (events.contains(Player.EVENT_TIMELINE_CHANGED)) saveQueue()
                savePosition()
                handler.removeCallbacks(ticker)
                if (player.isPlaying) handler.postDelayed(ticker, 3000)
            }
        })
        player = exo

        // الضغط على إشعار التشغيل يفتح التطبيق
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        mediaSession = MediaSession.Builder(this, exo).setSessionActivity(open).build()
    }

    private fun saveQueue() {
        val p = player ?: return
        val ids = (0 until p.mediaItemCount).mapNotNull { p.getMediaItemAt(it).mediaId.toLongOrNull() }
        // ملف خارجي (بدون رقم مكتبة) ما بيمسح الجلسة المحفوظة
        if (ids.isNotEmpty() || p.mediaItemCount == 0) store.queue = ids
        if (p.mediaItemCount == 0) store.lastId = -1L
    }

    private fun savePosition() {
        val p = player ?: return
        val id = p.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        store.lastId = id
        store.lastIndex = p.currentMediaItemIndex
        store.lastPos = p.currentPosition.coerceAtLeast(0L)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        savePosition()
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        super.onDestroy()
    }
}

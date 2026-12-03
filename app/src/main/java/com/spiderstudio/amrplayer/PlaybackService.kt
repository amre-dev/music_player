package com.spiderstudio.amrplayer

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import androidx.media3.common.PlaybackParameters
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

    private var sleepListener: android.content.SharedPreferences.OnSharedPreferenceChangeListener? = null
    private var artwork: ArtworkLoader? = null
    private var countedId: Long = -1L
    private var listened = 0L

    // كل ثانية: مؤقّت النوم + احتساب مرات التشغيل
    private val clock = object : Runnable {
        override fun run() {
            val p = player ?: return
            val at = store.sleepAt
            if (at > 0 && System.currentTimeMillis() >= at) {
                p.pause()
                store.sleepAt = 0L
            }
            if (p.isPlaying) trackPlay(p)
            handler.postDelayed(this, 1000)
        }
    }

    private fun trackPlay(p: Player) {
        val id = p.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        if (id != countedId) {
            countedId = id
            listened = 0L
        }
        if (listened < 0) return
        listened += 1000
        val half = if (p.duration > 0) p.duration / 2 else 30_000L
        // تُحتسب بعد 30 ثانية استماع أو نص الأغنية
        if (listened >= minOf(30_000L, half)) {
            listened = -1
            val title = p.mediaMetadata.title?.toString() ?: ""
            val artist = p.mediaMetadata.artist?.toString() ?: ""
            try { Db.get(this).countPlay(id, title, artist) } catch (_: Exception) { }
        }
    }

    private fun effectIntent(action: String, session: Int) = Intent(action)
        .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, session)
        .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)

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
        val session = (getSystemService(Context.AUDIO_SERVICE) as AudioManager).generateAudioSessionId()
        if (session > 0) {
            exo.setAudioSessionId(session)
            store.audioSession = session
            sendBroadcast(effectIntent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION, session))
        }
        store.sleepAt = 0L
        exo.playbackParameters = PlaybackParameters(store.speed)
        exo.shuffleModeEnabled = store.shuffle
        exo.repeatMode = store.repeat
        exo.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) store.sleepAt = 0L
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                store.speed = playbackParameters.speed
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                countedId = -1L // تكرار نفس الأغنية يُحتسب من جديد
            }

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
        sleepListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "sleep_at") exo.pauseAtEndOfMediaItems = store.sleepAt == -1L
        }.also { store.watch(it) }
        handler.post(clock)
        val loader = ArtworkLoader(this)
        artwork = loader

        // الضغط على إشعار التشغيل يفتح التطبيق
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        mediaSession = MediaSession.Builder(this, exo).setSessionActivity(open).setBitmapLoader(loader).build()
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
        handler.removeCallbacks(clock)
        sleepListener?.let { store.unwatch(it) }
        store.sleepAt = 0L
        if (store.audioSession > 0) sendBroadcast(effectIntent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION, store.audioSession))
        artwork?.release()
        savePosition()
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        super.onDestroy()
    }
}

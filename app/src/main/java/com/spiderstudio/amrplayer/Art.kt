package com.spiderstudio.amrplayer

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ───────────────────────── الغلاف ─────────────────────────

private val artCache = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8 / 1024).toInt()) {
    override fun sizeOf(key: String, value: ImageBitmap): Int = (value.width * value.height * 4 / 1024).coerceAtLeast(1)
}
private val artMissing = HashSet<String>()

private fun loadArt(ctx: Context, uri: Uri, id: Long, px: Int): ImageBitmap? {
    val k = "$id:$px"
    synchronized(artMissing) { if (artMissing.contains(k)) return null }
    return try {
        val bmp: Bitmap = ctx.contentResolver.loadThumbnail(uri, Size(px, px), null)
        val img = bmp.asImageBitmap()
        artCache.put(k, img)
        img
    } catch (_: Exception) {
        synchronized(artMissing) { artMissing.add(k) }
        null
    }
}

@Composable
fun Art(uri: Uri?, id: Long, size: Dp, radius: Dp) {
    val ctx = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(64)
    // لازم نعيد التعيين عند تغيّر الأغنية، وإلا بتضل الصورة القديمة
    val bmp by produceState<ImageBitmap?>(initialValue = artCache.get("$id:$px"), uri, id, px) {
        value = artCache.get("$id:$px")
        if (uri != null && value == null) {
            value = withContext(Dispatchers.IO) { loadArt(ctx, uri, id, px) }
        }
    }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(radius)).background(C.Card2),
        contentAlignment = Alignment.Center,
    ) {
        val b = bmp
        if (b != null) {
            Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(AppIcons.MusicNote, null, tint = C.Teal, modifier = Modifier.size(size / 2))
        }
    }
}

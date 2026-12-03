package com.spiderstudio.amrplayer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

class MainActivity : ComponentActivity() {
    private var resumeTick by mutableIntStateOf(0)
    private var openUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        if (savedInstanceState == null) openUri = parseOpenUri(intent)
        setContent {
            AmrPlayerTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AppRoot(resumeTick = resumeTick, openUri = openUri, onOpenHandled = { openUri = null })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseOpenUri(intent)?.let { openUri = it }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }

    /** فتح ملف صوتي من تطبيق ثاني (Amrtune أو مدير الملفات). */
    private fun parseOpenUri(i: Intent?): Uri? = if (i?.action == Intent.ACTION_VIEW) i.data else null
}

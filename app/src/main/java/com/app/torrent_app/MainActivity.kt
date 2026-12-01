package com.app.torrent_app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.app.torrent_app.ui.SkinimeTheme
import com.app.torrent_app.ui.AppRoot
import androidx.core.view.WindowCompat
import androidx.core.graphics.toColorInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = "#17130F".toColorInt()
        window.navigationBarColor = "#17130F".toColorInt()
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        setContent { SkinimeTheme { AppRoot() } }
    }
}
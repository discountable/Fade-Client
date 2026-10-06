package com.fade.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.ui.FadeApp
import com.fade.client.ui.theme.FadeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ModuleManager.attach(this)
        setContent { FadeTheme { FadeApp() } }
    }

    override fun onDestroy() {
        ModuleManager.detach()
        super.onDestroy()
    }
}

package com.fade.client

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.fade.client.core.content.ContentAccess
import com.fade.client.core.instances.InstanceStore
import com.fade.client.core.network.NetworkStatus
import com.fade.client.core.diagnostics.Heartbeat
import com.fade.client.core.servers.ServerStore
import com.fade.client.data.AppSettings
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.utils.CrashReporter
import com.fade.client.ui.FadeApp
import com.fade.client.ui.theme.FadeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        CrashReporter.install(this)
        NetworkStatus.start(this)
        Heartbeat.start(this)
        AppSettings.init(this)
        ContentAccess.init(this)
        ServerStore.init(this)
        InstanceStore.init(this)
        ModuleManager.attach(this)
        setContent { FadeTheme { FadeApp() } }
    }

    override fun onDestroy() {
        ModuleManager.detach()
        if (isFinishing) { Heartbeat.stop(); NetworkStatus.stop() }
        super.onDestroy()
    }
}

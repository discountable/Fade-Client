package com.fade.client.modules.api

import android.app.Activity
import android.content.Context
import java.lang.ref.WeakReference

/** What a module can use. An Activity (if any) is held weakly to avoid leaking memory. */
class ModuleContext(source: Context) {
    val context: Context = source.applicationContext
    private val ref = WeakReference(source as? Activity)
    val activity: Activity? get() = ref.get()
}

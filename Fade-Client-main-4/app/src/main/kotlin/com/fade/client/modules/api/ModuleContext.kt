package com.fade.client.modules.api

import android.app.Activity
import android.content.Context
import java.lang.ref.WeakReference

/** What a module can use. The Activity is held weakly to avoid leaking memory. */
class ModuleContext(activity: Activity) {
    val context: Context = activity.applicationContext
    private val ref = WeakReference(activity)
    val activity: Activity? get() = ref.get()
}

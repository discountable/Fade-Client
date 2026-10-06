package com.fade.client.modules.api

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** A module setting. Its value is observable by the UI and saved automatically. */
abstract class Setting<T>(val key: String, val label: String, default: T) {
    var value: T by mutableStateOf(default)
        protected set

    internal var onChange: (() -> Unit)? = null

    /** Changes the value (from the UI) and persists it. */
    fun update(newValue: T) {
        value = newValue
        onChange?.invoke()
    }

    abstract fun serialize(): String
    abstract fun restore(raw: String)
}

class BooleanSetting(key: String, label: String, default: Boolean = false) :
    Setting<Boolean>(key, label, default) {
    override fun serialize() = value.toString()
    override fun restore(raw: String) { raw.toBooleanStrictOrNull()?.let { value = it } }
}

class IntSetting(key: String, label: String, default: Int, val range: IntRange, val unit: String = "") :
    Setting<Int>(key, label, default) {
    override fun serialize() = value.toString()
    override fun restore(raw: String) { raw.toIntOrNull()?.let { value = it.coerceIn(range) } }
}

class ChoiceSetting(key: String, label: String, val options: List<String>, default: String = options.first()) :
    Setting<String>(key, label, default) {
    override fun serialize() = value
    override fun restore(raw: String) { if (raw in options) value = raw }
}

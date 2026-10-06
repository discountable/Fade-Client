package com.fade.client.ui.components

import androidx.compose.ui.graphics.Color
import com.fade.client.ui.theme.FadeDim

private val Warn = Color(0xFFFFC857)
private val Bad = Color(0xFFFF6B6B)

fun pingLevel(ms: Int?) = when {
    ms == null -> 0
    ms < 60 -> 4
    ms < 100 -> 3
    ms < 160 -> 2
    else -> 1
}

fun pingColor(ms: Int?) = when (pingLevel(ms)) {
    4, 3 -> OnlineGreen
    2 -> Warn
    1 -> Bad
    else -> FadeDim
}

fun pingLabel(ms: Int?) = when (pingLevel(ms)) {
    4 -> "Excellent"
    3 -> "Good"
    2 -> "Fair"
    1 -> "Poor"
    else -> "No connection"
}

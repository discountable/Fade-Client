package com.fade.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.Color

@Composable
fun FadeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(primary = FadeAccent, background = FadeBg, surface = FadePanel),
        content = { CompositionLocalProvider(LocalContentColor provides Color.White, content = content) }
    )
}

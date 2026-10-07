package com.fade.client.core.boost

import com.fade.client.modules.ModuleRegistry
import java.util.Random

/**
 * The number the FPS counters put on screen. Normally the real value; when FPS Boost is on with
 * "Fake FPS" enabled it is inflated. This is cosmetic only: the game does not render any faster.
 */
object FpsReadout {
    private val rnd = Random()

    fun shown(real: Int): Int {
        val boost = ModuleRegistry.fpsBoost
        if (real <= 0 || !boost.enabled || !boost.fakeFps.value) return real
        val base = real * (100 + boost.fakePercent.value) / 100
        val jitter = base * (rnd.nextInt(5) - 2) / 100          // +-2% so it does not look frozen
        return (base + jitter).coerceAtLeast(real)
    }
}

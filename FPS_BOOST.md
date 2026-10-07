# FPS Boost module

Module id `fpsboost` (category *Utilities*). Enable it in Modules, then launch Minecraft.

## Runtime improvements

Fade's runtime boost is now adaptive:

- Uses the highest supported display refresh rate when enabled.
- Uses Android sustained-performance mode only when the device is not in power-save mode and is not under severe thermal pressure.
- Uses Android Performance Hint/ADPF on Android 12+ when available.
- Temporarily raises only the busiest game threads to `THREAD_PRIORITY_DISPLAY`, not `URGENT_DISPLAY`.
- Remembers every changed thread priority and restores it when the boost stops.
- Re-evaluates busy threads about every 5 seconds instead of continuously changing scheduling.
- Automatically removes the aggressive part of the boost during power-save or severe thermal conditions.
- Keeps the display awake only when the setting is enabled.

This is designed to improve frame consistency rather than simply forcing every available performance switch.

## Pre-launch optimization

When enabled, Fade can still:

- Lower expensive Minecraft graphics options.
- Disable V-Sync.
- Reduce view distance to the configured ceiling.
- Reduce MSAA where the option exists.
- Lift an existing frame cap.
- Install/activate the bundled lightweight `Octane 3 FPS` pack.
- Apply the same options to the installed Minecraft directory when folder access is available.
- Apply root-only CPU/GPU tweaks when root is actually available.

Root tweaks remain optional. `Ignore thermal limits` is off by default because it can increase temperature and throttling.

## New runtime settings

- Adaptive device boost
- Highest refresh rate
- Android performance hints
- Busy-thread boost
- Keep screen awake
- Smooth FPS counter

`Fake FPS` remains cosmetic only and is disabled by default; it never changes the game's real frame rate.

## Files

- `modules/impl/FpsBoostModule.kt` — module/settings/HUD
- `core/boost/GameBoost.kt` — adaptive in-game performance work
- `core/boost/BoostEngine.kt` — pre-launch work
- `core/boost/OptionsTweaker.kt` — `options.txt`
- `core/boost/PackInstaller.kt` — lightweight resource pack
- `core/boost/RootTweaks.kt` — optional root path
- `core/boost/FpsReadout.kt` — displayed FPS

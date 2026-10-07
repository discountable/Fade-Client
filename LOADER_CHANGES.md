# Fade Client 0.4 — Minecraft now runs inside Fade

**Why the modules did nothing:** Fade used to open the installed Minecraft as a separate app. Modules ran in
Fade's process, the game in another one, so only the CPS overlay (which watches taps) could work.

**What changed (same idea as Xelo):**
- `:minecraft` module (copied from Xelo): the Java half of Minecraft (`com.mojang.minecraftpe.MainActivity`, FMOD, Xbox glue).
  `minecraft-msftauth` is **not** needed (nothing in Xelo's app uses it).
- `core/game/GameLoader.kt`: extracts the game's `.so` files from the *installed* Minecraft APKs and loads them in Fade's process.
- `core/game/FadeMinecraftActivity.kt`: Mojang's `MainActivity` hosted by Fade; hands touches/ticks to the modules.
- `cpp/fadeloader`: tiny lib GameActivity loads; forwards `GameActivity_onCreate` to `libminecraftpe.so`.
- `cpp/fadegame`: eglSwapBuffers hook (ShadowHook) for the FPS module.
- `core/game/GameHost|GameUi|GameMenu.kt`: HUD labels, draggable buttons, key injection, in-game "F" menu.
- `modules/impl/InbuiltModules.kt`: modules now implemented.

**Working (in theory, needs a device test):** CPS, FPS, Auto Sprint, Snaplook, Hotbar Slots, More Buttons, Quick Drop, Toggle HUD.
**Not available (need native hooks into game code):** Zoom, Gyro Aim, Virtual Cursor.

Build: AGP 8.7.3, Gradle 8.10.2, compileSdk 35 (needed by games-activity 4.0.0).

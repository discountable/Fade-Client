# Fade integration of recovered Flarial systems

Fade 0.3 remains the source of truth for UI, navigation, module contracts and branding.

## Ported concepts
- `NetworkStatus` -> `com.fade.client.core.network.NetworkStatus`
  - Real-time Android connectivity state.
  - No upload/telemetry.
- `Telemetry/Heartbeat` -> `core/diagnostics/Heartbeat`
  - Local lifecycle heartbeat only.
  - No remote endpoint.
- `BackupActivity` / `MCDataManagerActivity` / migration classes -> `core/backup/FadeBackupManager`
  - Profile backup/restore for Fade module state and settings.
  - Does not copy Microsoft/Xbox tokens or private account credentials.
- Crash-log architecture -> enhanced `CrashReporter`
  - Rolling local crash history.
  - No automatic upload.
- Recovered native diagnostics -> `recovered_reference/native`
  - Preserved for reverse-engineering/reference.
  - NOT linked into Fade because its JNI exports target `com.flarial.*` and its hooks target a specific Minecraft/Flarial runtime.

## Deliberately not transplanted
The recovered native hooks for LevelRenderer, ItemRenderer, NameTags, OreUI, RakPeer and ImGui are runtime-specific. Copying the `.so` into Fade would not make those features work and could crash the launcher. Fade's existing module/overlay API is therefore kept intact, and those systems should be reimplemented against Fade's own loader/runtime when one exists.

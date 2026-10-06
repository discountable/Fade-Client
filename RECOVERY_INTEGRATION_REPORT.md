# Fade Client 0.3 Enhanced — Recovery Integration

This project keeps Fade's original UI and module architecture and integrates the most useful recoverable ideas from the supplied Flarial APK.

## Included
1. Live Android network status.
2. Local lifecycle heartbeat.
3. Client health diagnostics: RAM, free storage, Android version and network transport.
4. Profile backup/restore using ZIP + JSON.
5. Rolling local crash history (10 most recent).
6. Safer ping target parsing.
7. Version bumped to 0.3.0-enhanced.
8. Recovered Flarial native libraries and selected reconstructed classes preserved under `recovered_reference/` for reference.

## UI rule
No Flarial visual components were copied into Fade. New functionality is surfaced through existing Fade cards, buttons, switches, colors and spacing.

## Native integration boundary
`libflarialclient.so` contains Minecraft-specific native hooks and JNI symbols such as:
- `Java_com_flarial_client_Telemetry_FlarialRoleUpdates_nativeOnVipWebSocketMessage`
- LevelRenderer hooks
- ItemRenderer hooks
- NameTag hooks
- OreUI hooks
- RakPeer hooks
- ImGui/OpenGL renderer code

Those symbols are tied to `com.flarial.*` and a particular Minecraft runtime. Loading that binary from Fade without its original runtime would be unsafe and would not activate the features. The binary is therefore preserved as `recovered_reference/native/`, not bundled into the Fade APK.

## Privacy
The new heartbeat and health systems are local. They do not send telemetry. Profile backups intentionally exclude account tokens.

## Build note
The uploaded project contains `gradle/wrapper/gradle-wrapper.properties` but does not contain the Gradle wrapper launcher script or wrapper JAR, and this environment has no Gradle installation. Source integrity was checked, but a real Android build still needs to be run in Android Studio/Gradle.

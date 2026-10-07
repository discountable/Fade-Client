# Discord Rich Presence

Fade now publishes a live Rich Presence while the `Discord RPC` module is enabled.

## What Discord shows

| Situation | Details |
|---|---|
| Fade launcher | `Fade Client` + `Browsing the launcher` |
| Server launched from Fade | `Playing on <server>` + address/version/FPS |
| Server joined from Minecraft | Same format when the current Bedrock log exposes the remote host |
| Local world | `Playing in <world>` + version/FPS/boost status |
| Other in-game state | `Playing Minecraft` + live telemetry |

The elapsed timer starts when the Minecraft window opens. FPS and `FPS Boost` are optional module settings.

### Server detection

Fade uses the server selected in its Servers/Instances UI when available, so that value is exact.

If the player joins a server from Minecraft's own menu, Fade also performs a low-frequency, best-effort scan of recent Bedrock logs. It does not intercept packets, require root, or run a permanent network sniffer. Log formats vary between Bedrock versions, so this fallback can occasionally remain unavailable.

### World detection

For local worlds, Fade checks the `minecraftWorlds` directory for a world that has written `level.dat`, `levelname.txt`, or database files since the current game session began. This avoids claiming an old world when possible.

## Discord setup

1. Create an application in the Discord Developer Portal and copy its **Application ID**.
2. Add a Rich Presence large asset named `fade_logo`.
3. Obtain the current Android Discord Social SDK and place `discord_partner_sdk.aar` in `app/libs/`.
4. Set the same Application ID in `DiscordConfig.APP_ID`.
5. Set the same Application ID in `app/build.gradle.kts`:
   `manifestPlaceholders["DISCORD_APP_ID"] = "YOUR_ID"`
6. Register the Android redirect/deep-link required by the SDK if you use its authorization flow.
7. Build and enable `Discord RPC` in Fade's Modules screen.

Discord's current Social SDK supports Rich Presence on Android. Recent SDK releases also added an unauthenticated Android RPC transport, which can publish presence to the signed-in Discord Android client without an OAuth flow; if your downloaded SDK exposes that transport, it is preferable for a pure Rich Presence integration. Check the SDK version's Android API before changing the backend. citeturn1search0turn1search1

## Module settings

- Show server
- Show server address
- Show world
- Show Minecraft version
- Show current FPS
- Show FPS Boost status
- Show while in launcher

The RPC loop updates its local game-state discovery every few seconds but throttles Discord presence writes to avoid unnecessary traffic.

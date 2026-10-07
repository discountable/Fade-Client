# Fade Client — RPC + FPS Boost update

## Discord RPC
- Live launcher/game presence.
- Exact Fade-launched server name/address.
- Best-effort detection of servers joined inside Minecraft from recent Bedrock logs.
- Local-world detection improved using recent world writes.
- Optional FPS and FPS Boost telemetry.
- Manifest support for Discord Social SDK Android authorization.
- Discord browser dependency added.
- Documentation updated for current Android Social SDK behavior.

## FPS Boost
- Adaptive refresh/performance-hint/thread boost settings.
- No longer changes the current thread to `URGENT_DISPLAY`.
- Busy-thread priorities are tracked and restored.
- Power-save and severe thermal conditions disable the aggressive runtime boost.
- Busy-thread sampling reduced to a sane 5-second interval.
- Smoothed FPS display.
- New settings for refresh rate, ADPF hints, thread boost, and screen wake.
- Root thermal bypass remains opt-in and disabled by default.

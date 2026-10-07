cmake_minimum_required(VERSION 3.22)
project(fade_native LANGUAGES CXX)

add_subdirectory(preloader)
add_subdirectory(pairipcore)
# Entry point GameActivity loads (forwards to the game's own libminecraftpe.so).
add_subdirectory(fadeloader)
# Game-side native helpers (FPS counter).
add_subdirectory(fadegame)
# Discord Social SDK bridge (Rich Presence). Skipped automatically when the SDK is not present.
add_subdirectory(fadediscord)

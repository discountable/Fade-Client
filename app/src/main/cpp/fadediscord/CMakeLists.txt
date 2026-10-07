cmake_minimum_required(VERSION 3.22)
project(fadediscord LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# DISCORD_SDK_DIR is passed by app/build.gradle.kts (it unpacks app/libs/discord_partner_sdk.aar there).
if(NOT DISCORD_SDK_DIR OR NOT EXISTS "${DISCORD_SDK_DIR}/include/discordpp.h")
    message(STATUS "fadediscord: Discord Social SDK not found, skipping native Rich Presence bridge")
    return()
endif()

add_library(discord_partner_sdk SHARED IMPORTED)
set_target_properties(discord_partner_sdk PROPERTIES
    IMPORTED_LOCATION "${DISCORD_SDK_DIR}/lib/${ANDROID_ABI}/libdiscord_partner_sdk.so")

add_library(fadediscord SHARED src/discord_bridge.cpp)
target_include_directories(fadediscord PRIVATE "${DISCORD_SDK_DIR}/include")
target_link_libraries(fadediscord PRIVATE discord_partner_sdk android log)

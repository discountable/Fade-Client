# Minecraft's native code finds these classes and methods by name (JNI): never rename or remove them.
-keep class com.mojang.** { *; }
-keep class com.microsoft.** { *; }
-keep class com.xbox.** { *; }
-keep class org.fmod.** { *; }
-keep class com.google.androidgamesdk.** { *; }
-keep class com.fade.client.core.game.** { *; }
-keepclasseswithmembernames class * { native <methods>; }
-dontwarn org.apache.http.**
-dontwarn org.simpleframework.**
-dontwarn javax.xml.stream.**
-dontwarn org.xmlpull.**
-dontwarn org.conscrypt.**
-dontwarn org.spongycastle.**
# Discord Rich Presence: the backend is created by reflection and talks to libfadediscord.so over JNI.
-keep class com.fade.client.core.discord.SocialSdkBackend { *; }
-keep class com.fade.client.core.discord.DiscordNative { *; }
-keep class com.discord.** { *; }
-dontwarn com.discord.**
-dontwarn org.webrtc.**

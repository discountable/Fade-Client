pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "FadeClient"
include(":app")
// Java side of Minecraft (com.mojang.minecraftpe.MainActivity & friends), taken from the Xelo reference client.
include(":minecraft")

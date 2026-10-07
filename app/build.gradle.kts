plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }

// Discord Rich Presence backend: only built when you drop the Social SDK in app/libs (see DISCORD_RPC.md).
val discordSdk = file("libs/discord_partner_sdk.aar")
// The SDK's API is C++ only: its headers and .so are unpacked here so CMake can build the JNI bridge (cpp/fadediscord).
val discordSdkDir = layout.buildDirectory.dir("discord-sdk").get().asFile

val extractDiscordSdk by tasks.registering(Sync::class) {
    onlyIf { discordSdk.exists() }
    into(discordSdkDir)
    if (discordSdk.exists()) {
        from(zipTree(discordSdk)) {
            include("prefab/modules/discord_partner_sdk/include/*")
            eachFile { relativePath = RelativePath(true, "include", name) }
            includeEmptyDirs = false
        }
        from(zipTree(discordSdk)) {
            include("jni/*/libdiscord_partner_sdk.so")
            eachFile { relativePath = RelativePath(true, "lib", relativePath.segments[1], name) }
            includeEmptyDirs = false
        }
    }
}
tasks.matching { it.name.startsWith("configureCMake") || it.name.startsWith("buildCMake") }
    .configureEach { dependsOn(extractDiscordSdk) }
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("JniLibFolders") }
    .configureEach { dependsOn(extractDiscordSdk) }

android {
    namespace = "com.fade.client"
    compileSdk = 35
    defaultConfig {
        // Must match the Application ID from Discord Developer Portal.
        manifestPlaceholders["DISCORD_APP_ID"] = "1556707833817600041"
        applicationId = "com.fade.client"
        minSdk = 26
        targetSdk = 34
        versionCode = 4
        versionName = "0.4.0-loader"
        externalNativeBuild {
            cmake {
                cppFlags("-std=c++20")
                abiFilters("arm64-v8a", "armeabi-v7a")
                if (discordSdk.exists()) arguments("-DDISCORD_SDK_DIR=${discordSdkDir.absolutePath}")
            }
        }
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    buildTypes {
        release {
            // Optimised, non-debuggable build: Compose animations run far smoother than in debug.
            // Signed with the debug key so it can be installed without creating a keystore.
            isMinifyEnabled = true
            // Minecraft's native code looks resources up by name, so they must not be stripped.
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    sourceSets {
        if (discordSdk.exists()) {
            getByName("main").java.srcDir("src/discord/kotlin")
            // Same .so the AAR carries; pickFirsts below makes the duplicate harmless.
            getByName("main").jniLibs.srcDir(File(discordSdkDir, "lib"))
        }
    }
    buildFeatures {
        compose = true
        prefab = true   // ShadowHook is consumed from C++ (FPS counter hook)
    }
    packaging {
        // Minecraft's libraries are extracted from the installed APK and loaded by path, and the
        // loader looks libfadeloader.so up through the class loader, so ship the .so files extracted.
        jniLibs {
            useLegacyPackaging = true
            pickFirsts += "**/libdiscord_partner_sdk.so"
        }
        resources {
            excludes += listOf(
                "META-INF/AL2.0", "META-INF/LGPL2.1", "META-INF/DEPENDENCIES", "META-INF/LICENSE",
                "META-INF/LICENSE.txt", "META-INF/license.txt", "META-INF/NOTICE", "META-INF/NOTICE.txt",
                "META-INF/notice.txt", "META-INF/ASL2.0", "META-INF/INDEX.LIST"
            )
        }
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    if (discordSdk.exists()) implementation(files(discordSdk))
    // Java half of Minecraft (MainActivity, FMOD, Xbox/HTTP glue). FadeMinecraftActivity extends it.
    implementation(project(":minecraft"))
    // Hooks the game's eglSwapBuffers to count real frames for the FPS module.
    implementation("com.bytedance.android:shadowhook:2.0.0")
    implementation("androidx.core:core-ktx:1.13.1")
    // Required by Discord Social SDK's Android authorization flow.
    implementation("androidx.browser:browser:1.8.0")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    // Folder access (worlds, packs, screenshots) through the Storage Access Framework.
    implementation("androidx.documentfile:documentfile:1.0.1")
    // Installs the baseline profiles that Compose ships, so the first launches are not interpreted.
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
}

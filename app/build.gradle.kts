plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.fade.client"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.fade.client"
        minSdk = 26
        targetSdk = 34
        versionCode = 3
        versionName = "0.3.0-enhanced"
        externalNativeBuild {
            cmake {
                cppFlags("-std=c++20")
                abiFilters("arm64-v8a", "armeabi-v7a")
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
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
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

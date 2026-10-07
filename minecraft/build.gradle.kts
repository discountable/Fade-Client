plugins {
    id("com.android.library")
}

android {
    namespace = "com.mojang.minecraftpe"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // GameActivity must match the version Minecraft's libminecraftpe.so was built against.
    api("androidx.games:games-activity:4.0.0")
    api("androidx.appcompat:appcompat:1.7.0")
    api("com.google.android.material:material:1.12.0")
    api("androidx.core:core-splashscreen:1.0.1")
    api("androidx.preference:preference-ktx:1.2.1")
    api("androidx.activity:activity-ktx:1.9.3")
    api("androidx.fragment:fragment-ktx:1.8.5")

    // Room: the *_Impl classes are already generated and checked in, so no annotation processor is needed.
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.lifecycle:lifecycle-process:2.8.7")
    implementation("androidx.sqlite:sqlite-framework:2.4.0")
    implementation("androidx.annotation:annotation:1.9.1")
    implementation("androidx.browser:browser:1.8.0")
    implementation("org.jetbrains:annotations:26.0.2")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.apache.httpcomponents:httpclient:4.5.14")
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("org.simpleframework:simple-xml:2.7.1")
    implementation("com.google.firebase:firebase-messaging:24.1.0")
    implementation("com.google.firebase:firebase-iid:21.1.0")
    implementation("com.madgag.spongycastle:core:1.58.0.0")
    implementation("com.madgag.spongycastle:prov:1.58.0.0")
    implementation("com.madgag.spongycastle:pkix:1.54.0.0")
    implementation("com.android.billingclient:billing:7.1.1")
    implementation("org.conscrypt:conscrypt-android:2.5.3")
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    // Samsung's setup docs mention applying kotlin-parcelize; left out here
    // since nothing in this module declares its own @Parcelize class yet.
    // Add `id("org.jetbrains.kotlin.plugin.parcelize") version "2.2.10"` if
    // a real compile error against the actual .aar says otherwise.
}

android {
    namespace = "dev.rosinski.watchface.companion"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.rosinski.watchface.companion"
        minSdk = 29 // Samsung Health Data SDK's floor: Android 10 / API 29.
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("com.google.android.gms:play-services-wearable:19.0.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    // Samsung Health Data SDK. Not a Maven artifact - Samsung ships it as a
    // downloadable .aar, not redistributable, so it is NOT checked into this
    // repo (see .gitignore). An empty libs/ doesn't fail *this* step -
    // fileTree with no matches just contributes nothing - the actual
    // failure shows up as "unresolved reference" compiling
    // SamsungEnergyScoreReader.kt against classes that were never added.
    // See libs/README.md for where to get the file and how.
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.aar"))))
    implementation("com.google.code.gson:gson:2.15.0")
}

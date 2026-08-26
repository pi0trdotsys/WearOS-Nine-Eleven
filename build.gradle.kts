plugins {
    id("com.android.application") version "8.13.2" apply false
    // Only energy-bridge-companion uses this - the Samsung Health Data SDK's
    // permission/read API is coroutine-based (suspend fun), so that one
    // module needed a Kotlin source set alongside its existing Java.
    id("org.jetbrains.kotlin.android") version "2.2.10" apply false
}

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    // AGP 9+ has BUILT-IN Kotlin support (bundles its own Kotlin Gradle
    // Plugin, currently 2.2.10, which already includes the JDK 25 fix from
    // Kotlin 2.1.20+). Do NOT apply org.jetbrains.kotlin.android separately —
    // that now fails with "no longer required for Kotlin support since AGP 9.0".
    id("com.android.application") version "9.2.0" apply false
    // KSP 2.3+ is decoupled from a specific Kotlin version and is what
    // fixed compatibility with AGP 9's built-in Kotlin (KSP <-> KAPT
    // circular-dependency bug), so we don't need to match it to a Kotlin
    // version number anymore.
    id("com.google.devtools.ksp") version "2.3.5" apply false
}

// Each generated slot is a standalone Gradle build.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.baselineprofile) apply false
    // KSP is declared once here and applied by `:app` (Room's processor). Pinned to the Kotlin
    // version in use; applied exactly once, never beside the external Kotlin plugin (annex A §A.13).
    alias(libs.plugins.ksp) apply false
}

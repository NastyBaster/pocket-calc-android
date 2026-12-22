// The top-level build file. Plugins are declared here once and applied in
// app/build.gradle.kts. `apply false` means "download it, but do not apply it
// to this root project".
plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.2.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.20" apply false
    id("app.cash.paparazzi") version "2.0.0-alpha05" apply false
}

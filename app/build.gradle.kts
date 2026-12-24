import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.cash.paparazzi")
}

// Signing details live in keystore.properties, outside the build script and outside
// the repository: the key that signs an app for Play is the app's identity, and it
// must never be in git. The file is looked for in the places a release machine keeps
// it, first match wins:
//
//   1. -PkeystoreProps=/path/to/keystore.properties, or POCKET_CALC_KEYSTORE_PROPS
//   2. ~/.pocket-calc/keystore.properties
//   3. <repo>/keystore.properties            (git-ignored, for a one-off local build)
//   4. <parent of the repo>/keys/keystore.properties
//
// storeFile inside that file is resolved relative to the file itself. If none of the
// four exists the release build simply comes out unsigned, which is what a fresh
// clone should do.
val signingPropsFile: File? = run {
    val named = (findProperty("keystoreProps") as String?)
        ?: System.getenv("POCKET_CALC_KEYSTORE_PROPS")
    listOfNotNull(
        named?.let { file(it) },
        File(System.getProperty("user.home"), ".pocket-calc/keystore.properties"),
        rootProject.file("keystore.properties"),
        rootProject.projectDir.parentFile?.resolve("keys/keystore.properties")
    ).firstOrNull { it.isFile }
}
val hasKeystore = signingPropsFile != null
val keystoreProps = Properties().apply {
    signingPropsFile?.inputStream()?.use { load(it) }
}

// A release artifact carries its source revision: AGP writes it into
// META-INF/version-control-info.textproto from the repository HEAD at build time. A
// build started before the work is committed therefore stamps the parent commit, and
// the APK on the store names a revision that does not contain its own source. That
// happened once, on 8.33. The release tasks now refuse a working tree that differs
// from HEAD, so the stamp can only ever be the commit the artifact was built from.
fun gitDirty(root: File): String {
    // Tracked changes only: build tools drop untracked scratch files (Kotlin's
    // .kotlin/sessions, for one) while they run, and those are not source.
    val process = ProcessBuilder("git", "status", "--porcelain", "--untracked-files=no")
        .directory(root)
        .redirectErrorStream(true)
        .start()
    val output = process.inputStream.bufferedReader().readText().trim()
    process.waitFor()
    return output
}

android {
    namespace = "com.nastybaster.pocketcalc"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.nastybaster.pocketcalc"
        minSdk = 24
        targetSdk = 36
        versionCode = 42
        versionName = "8.34"
    }

    signingConfigs {
        if (hasKeystore) {
            create("release") {
                storeFile = signingPropsFile!!.parentFile.resolve(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // On, and it matters: a debug build runs every class through the
            // interpreter, opens six compressed DEX files out of the APK at start,
            // and verifies classes the first time it touches them. The 8.24 trace
            // measured 729 ms of the launch in opening APK code and 1,393 ms in the
            // first Compose traversal, both of which a shrunk, dexopt-able build cuts.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasKeystore) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        // Paparazzi renders the screens inside the unit-test JVM, which needs
        // room for layoutlib and a 2742 by 1233 frame.
        unitTests.all {
            it.maxHeapSize = "1400m"
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.02"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Plain JUnit for the calculator logic tests (app/src/test).
    testImplementation("junit:junit:4.13.2")
    // Paparazzi renders the screens off-device inside the unit-test JVM. Its
    // version comes from the plugin in the root build file, so it is not pinned
    // again here: the two have to match, and the plugin is the one that knows.
}

// The VCS stamp is a cached task output, so it can survive a new commit and be
// copied into the next artifact - which is exactly how a build can name the wrong
// revision with a clean tree. It is regenerated for every release build.
tasks.matching { it.name.startsWith("extract") && it.name.endsWith("VersionControlInfo") }
    .configureEach { outputs.upToDateWhen { false } }

tasks.matching { it.name == "bundleRelease" || it.name == "assembleRelease" }.configureEach {
    doFirst {
        val dirty = gitDirty(rootDir)
        check(dirty.isEmpty()) {
            "the working tree is not clean, so the artifact's stamped revision would not " +
                "be the source it was built from:\n$dirty"
        }
    }
}

import java.util.zip.ZipFile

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
fun git(root: File, vararg args: String): String {
    val process = ProcessBuilder(listOf("git") + args)
        .directory(root)
        .redirectErrorStream(true)
        .start()
    val output = process.inputStream.bufferedReader().readText().trim()
    process.waitFor()
    return output
}

/** Tracked changes only: build tools drop untracked scratch files while they run. */
fun gitDirty(root: File): String = git(root, "status", "--porcelain", "--untracked-files=no")

/**
 * The revision this build is built from, or a failure.
 *
 * A linked worktree, or a directory that is not a repository at all, makes AGP write
 * NO_VALID_GIT_FOUND into the stamp - an artifact that cannot name its own commit.
 * That is refused here rather than shipped.
 */
fun gitRevision(root: File): String {
    val revision = git(root, "rev-parse", "HEAD")
    check(Regex("^[0-9a-f]{40}$").matches(revision)) {
        "this build cannot name the commit it is built from: git rev-parse HEAD said " +
            "\"$revision\". A release artifact has to carry its own revision."
    }
    return revision
}

android {
    namespace = "com.nastybaster.pocketcalc"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.nastybaster.pocketcalc"
        minSdk = 24
        targetSdk = 36
        versionCode = 49
        versionName = "8.41"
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
        debug {
            // A debug build is signed with a different key from the Play one, so it can
            // never install over it - Android refuses a package whose signature changed.
            // A suffix makes it a different package instead, which means it sits beside
            // the Play build on the same phone. That matters right now: the Play build is
            // on a closed track with a 14 day test running, and uninstalling it to try a
            // debug build would drop that tester out of the count.
            applicationIdSuffix = ".debug"
        }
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
        // Exercise the same optimizations as Play while updating the side-by-side test app.
        create("compact") {
            initWith(getByName("release"))
            applicationIdSuffix = ".debug"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }
    sourceSets.getByName("compact").res.srcDir("src/debug/res")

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

// Every task that produces or signs a release artifact, not just the two entry points:
// calling packageRelease directly skipped the guard entirely.
tasks.matching {
    it.name in setOf(
        "assembleRelease",
        "bundleRelease",
        "packageRelease",
        "packageReleaseBundle",
        "signReleaseBundle"
    )
}.configureEach {
    doFirst {
        val dirty = gitDirty(rootDir)
        check(dirty.isEmpty()) {
            "the working tree is not clean, so the artifact's stamped revision would not " +
                "be the source it was built from:\n$dirty"
        }
        gitRevision(rootDir)
    }
}

/**
 * The stamp inside the finished artifact, compared with HEAD.
 *
 * The guard above can only check the state before the build. This reads the revision
 * AGP actually wrote into the APK and the AAB and fails the build if either disagrees
 * with the commit it was built from, so an artifact that cannot name its own commit is
 * never produced.
 */
val verifyReleaseStamp = tasks.register("verifyReleaseStamp") {
    doLast {
        val expected = gitRevision(rootDir)
        val artifacts = listOf(
            File(projectDir, "build/outputs/apk/release/app-release.apk") to "META-INF/version-control-info.textproto",
            File(projectDir, "build/outputs/bundle/release/app-release.aab") to "base/root/META-INF/version-control-info.textproto"
        )
        for ((file, entry) in artifacts) {
            if (!file.isFile) continue
            val stamp = ZipFile(file).use { zip ->
                val item = zip.getEntry(entry) ?: error("${file.name} carries no ${entry}")
                zip.getInputStream(item).bufferedReader().readText()
            }
            val revision = Regex("revision: \"([^\"]+)\"").find(stamp)?.groupValues?.get(1)
            check(revision == expected) {
                "${file.name} is stamped ${revision ?: "nothing"} but was built from $expected"
            }
            println("stamp ok: ${file.name} carries $revision")
        }
    }
}

tasks.matching { it.name == "assembleRelease" || it.name == "bundleRelease" }
    .configureEach { finalizedBy(verifyReleaseStamp) }

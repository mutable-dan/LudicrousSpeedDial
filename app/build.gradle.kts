import java.time.LocalDate
import java.time.ZoneOffset

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jlleitschuh.gradle.ktlint")
}

// Output files are named lsd-debug.apk / lsd-release.apk
base {
    archivesName.set("lsd")
}

// Shown on the About screen. "git describe --dirty" gives the commit (or the nearest tag), with "-dirty"
// when there are uncommitted changes; "unknown" when built without git (for example from a ZIP download).
val gitDescribe: String = try {
    providers.exec { commandLine("git", "describe", "--always", "--dirty") }
        .standardOutput.asText.get().trim()
} catch (e: Exception) {
    "unknown"
}

// Date only (UTC), so BuildConfig changes at most once a day instead of on every build.
val buildDate: String = LocalDate.now(ZoneOffset.UTC).toString()

android {
    namespace = "com.mutable_dan.lsd"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mutable_dan.lsd"
        minSdk = 26
        targetSdk = 35
        // The release workflow passes -PappVersionCode / -PappVersionName; local builds use 1 / "1.0".
        versionCode = providers.gradleProperty("appVersionCode").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("appVersionName").orNull ?: "1.0"
        buildConfigField("String", "GIT_COMMIT", "\"$gitDescribe\"")
        buildConfigField("String", "BUILD_DATE", "\"$buildDate\"")
    }

    // Shared, non-secret debug key (password "android"), so local and GitHub builds install over each other.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
        }
    }

    buildTypes {
        // Release builds start noticeably faster than debug ones: R8 shrinks and optimizes the code, and Android
        // precompiles the hot startup code from Compose's bundled baseline profiles (it skips that for debuggable
        // apps). Signed with the same shared key, so a release installs over a debug build and back.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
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
        buildConfig = true
    }
    lint {
        abortOnError = true
        warningsAsErrors = false
        htmlReport = true
        textReport = true
    }
}

ktlint {
    version.set("1.5.0")
    android.set(true)
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release builds take the version from the git tag (v1.2.3) via -PversionName.
val appVersion = (project.findProperty("versionName") as String?) ?: "0.1.0"
val (major, minor, patch) = appVersion.split(".").map { it.toInt() }
val keystorePath: String? = System.getenv("MUTELIO_KEYSTORE")

android {
    namespace = "com.alwaysmod.mutelio"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        // -PappId builds a local test copy under another ID; releases keep the real one.
        applicationId = (project.findProperty("appId") as String?) ?: "com.alwaysmod.mutelio"
        minSdk = 31
        targetSdk = 36
        versionName = appVersion
        versionCode = major * 10000 + minor * 100 + patch
        buildConfigField("String", "UPDATE_URL", "\"https://api.github.com/repos/alwaysmod/Mutelio/releases/latest\"")
    }
    signingConfigs {
        if (keystorePath != null) create("release") {
            storeFile = file(keystorePath)
            storePassword = System.getenv("MUTELIO_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("MUTELIO_KEY_ALIAS")
            keyPassword = System.getenv("MUTELIO_KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        debug {
            // Lets the update flow be tested against a local server: -PupdateUrl=http://host:port/latest.json
            (project.findProperty("updateUrl") as String?)?.let { buildConfigField("String", "UPDATE_URL", "\"$it\"") }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(bom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    testImplementation("junit:junit:4.13.2")
}

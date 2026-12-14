import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// The release key: a git-ignored file written by tools/make-keystore.sh. Without it the release build is unsigned (F-Droid, contributors).
val signing = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { f -> Properties().apply { f.inputStream().use(::load) } }

android {
    // Install for the main user only, never into a work profile or Private space.
    installation { installOptions += listOf("--user", "0") }
    namespace = "app.siddur"
    compileSdk = 37
    defaultConfig {
        // Permanent once uploaded to a store. The code stays in the app.siddur package (namespace).
        applicationId = "io.github.druzini.siddur"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures { compose = true; buildConfig = true }
    if (signing != null) signingConfigs.create("release") {
        storeFile = file(signing.getProperty("storeFile"))
        storePassword = signing.getProperty("password")
        keyAlias = signing.getProperty("keyAlias")
        keyPassword = signing.getProperty("password")
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
            vcsInfo.include = false
        }
    }
    // An encrypted block only Google can read; F-Droid rejects it.
    dependenciesInfo { includeInApk = false; includeInBundle = false }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.activity.compose)
    implementation(libs.datastore.preferences)
    implementation(libs.graphics.path)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.navigation.compose)
    testImplementation(libs.junit4)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    // Espresso before 3.7 calls InputManager.getInstance, which Android 17 removed.
    androidTestImplementation(libs.androidx.test.espresso)
    androidTestImplementation(libs.androidx.test.core)
    debugImplementation(libs.compose.ui.test.manifest)
}

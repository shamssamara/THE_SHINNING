plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.theshinning.market"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.theshinning.market"
        minSdk = 26
        targetSdk = 35
        versionCode = 4
        versionName = "2.0.0"
        // Emulator: http://10.0.2.2:8000 | Physical phone: -PSHINNING_API_BASE_URL=http://LAN_IP:8000
        // Production: configure a valid HTTPS address and release networking policy.
        buildConfigField("String", "API_BASE_URL", "\"${providers.gradleProperty("SHINNING_API_BASE_URL").orNull ?: "http://10.0.2.2:8000"}\"")
        buildConfigField("boolean", "CLOUD_MODE", "${providers.gradleProperty("SHINNING_CLOUD_MODE").orNull ?: "true"}")
        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.05.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    // Cloud sync + Room normalized cache.
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.room:room-runtime:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")
    ksp("androidx.room:room-compiler:2.7.2")
    implementation("io.coil-kt:coil-compose:2.7.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}

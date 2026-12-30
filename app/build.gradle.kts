plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.cashcounter.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cashcounter.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 4
        versionName = "1.4"
        buildConfigField("String", "ADMOB_APP_ID", "\"ca-app-pub-6949717503043005~6776370602\"")
        buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-6949717503043005/9159825519\"")
    }

    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

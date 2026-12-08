
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val lucidKeystorePath = System.getenv("LUCID_KEYSTORE_PATH")
val lucidKeystorePassword = System.getenv("LUCID_KEYSTORE_PASSWORD")
val lucidKeyAlias = System.getenv("LUCID_KEY_ALIAS")
val lucidKeyPassword = System.getenv("LUCID_KEY_PASSWORD")
val hasLucidSigning = listOf(lucidKeystorePath, lucidKeystorePassword, lucidKeyAlias, lucidKeyPassword).all { !it.isNullOrBlank() }

android {
    namespace = "com.lookupai"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lookupai"
        minSdk = 24
        targetSdk = 36
        versionCode = 5
        versionName = "2.0"
    }

    signingConfigs {
        if (hasLucidSigning) {
            create("lucidStable") {
                storeFile = file(lucidKeystorePath!!)
                storePassword = lucidKeystorePassword
                keyAlias = lucidKeyAlias
                keyPassword = lucidKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (hasLucidSigning) {
                signingConfig = signingConfigs.getByName("lucidStable")
            }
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
}

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.10.1")

    implementation("androidx.compose.ui:ui:1.9.0")
    implementation("androidx.compose.material3:material3:1.3.2")

    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // Google Sign-In using Credential Manager
    implementation("androidx.credentials:credentials:1.6.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.6.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
}

import org.gradle.api.GradleException

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val releaseStoreFile = providers.gradleProperty("AY_VIDPLAY_STORE_FILE").orNull
val releaseStorePassword = providers.gradleProperty("AY_VIDPLAY_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.gradleProperty("AY_VIDPLAY_KEY_ALIAS").orNull
val releaseKeyPassword = providers.gradleProperty("AY_VIDPLAY_KEY_PASSWORD").orNull

val releaseSigningReady = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).all { !it.isNullOrBlank() }

android {
    namespace = "com.yadavjii.vidplus"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.yadavjii.vidplus"
        minSdk = 24
        targetSdk = 35
        versionCode = 7
        versionName = "0.5.0"
    }

    signingConfigs {
        if (releaseSigningReady) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            if (releaseSigningReady) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

tasks.configureEach {
    if (name == "assembleRelease" || name == "packageRelease") {
        doFirst {
            if (!releaseSigningReady) {
                throw GradleException("Release signing is not configured.")
            }
        }
    }
}

dependencies {
    implementation("androidx.webkit:webkit:1.12.1")
    testImplementation("junit:junit:4.13.2")
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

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

    buildTypes {
        release {
            // Signing is configured outside this repository. See docs/BUILD.md.
            isMinifyEnabled = false
        }
    }

    // Java and Kotlin must target the same JVM version or the build stops.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.webkit:webkit:1.12.1")
    testImplementation("junit:junit:4.13.2")
}

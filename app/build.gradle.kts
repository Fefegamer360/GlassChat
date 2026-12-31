plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.fefegamer360.glasschat"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.fefegamer360.glasschat"
        minSdk = 33
        targetSdk = 35
        versionCode = 2
        versionName = "1.0.1"
    }

    signingConfigs {
        create("glasschat") {
            storeFile = file("glasschat-release.jks")
            storePassword = System.getenv("GLASSCHAT_KEYSTORE_PASSWORD")
                ?: error("Missing GLASSCHAT_KEYSTORE_PASSWORD GitHub Actions secret")
            keyAlias = System.getenv("GLASSCHAT_KEY_ALIAS")
                ?: error("Missing GLASSCHAT_KEY_ALIAS GitHub Actions secret")
            keyPassword = System.getenv("GLASSCHAT_KEY_PASSWORD")
                ?: error("Missing GLASSCHAT_KEY_PASSWORD GitHub Actions secret")
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("glasschat")
        }
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.savedstate:savedstate:1.2.1")
    implementation("io.github.kyant0:backdrop:2.0.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.musacmyk.wovenote"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.musacmyk.wovenote"
        minSdk = 26 // Android 8.0
        targetSdk = 35
        versionCode = providers.gradleProperty("buildNumber").getOrElse("1").toInt()
        versionName = "0.1." + providers.gradleProperty("buildNumber").getOrElse("0")
    }

    // Satu kunci tetap (dari GitHub Secrets) supaya versi baru bisa dipasang menimpa yang lama.
    // Tanpa kunci itu, build memakai kunci debug sekali pakai.
    val keystore = System.getenv("WOVENOTE_KEYSTORE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (keystore != null) create("wovenote") {
            storeFile = keystore
            storeType = "pkcs12"
            storePassword = System.getenv("WOVENOTE_KEY_PASS")
            keyAlias = "wovenote"
            keyPassword = System.getenv("WOVENOTE_KEY_PASS")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName(if (keystore != null) "wovenote" else "debug")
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
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.core:core-ktx:1.15.0")

    testImplementation("junit:junit:4.13.2")
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val ciKeystorePath: String? = System.getenv("PH_KEYSTORE_PATH")
val ciKeystorePass: String? = System.getenv("PH_KEYSTORE_PASS")
val ciKeyAlias: String? = System.getenv("PH_KEY_ALIAS")
val ciKeyPass: String? = System.getenv("PH_KEY_PASS")
val hasCiSigning = !ciKeystorePath.isNullOrBlank() &&
    file(ciKeystorePath).exists() &&
    !ciKeystorePass.isNullOrBlank() &&
    !ciKeyAlias.isNullOrBlank() &&
    !ciKeyPass.isNullOrBlank()

android {
    namespace = "com.phuonghoang.helper"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.phuonghoang.helper"
        minSdk = 26
        targetSdk = 34
        versionCode = 14
        versionName = "2.10.0"
    }

    signingConfigs {
        if (hasCiSigning) {
            create("ciPersistent") {
                storeFile = file(ciKeystorePath!!)
                storePassword = ciKeystorePass
                keyAlias = ciKeyAlias
                keyPassword = ciKeyPass
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (hasCiSigning) {
                signingConfig = signingConfigs.getByName("ciPersistent")
            }
        }
        getByName("release") {
            isMinifyEnabled = false
            if (hasCiSigning) {
                signingConfig = signingConfigs.getByName("ciPersistent")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
}

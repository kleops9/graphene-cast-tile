import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// The release key is kept outside the repository. Without it, the build uses the debug key.
val signing = Properties().apply {
    val file = File(System.getProperty("user.home"), ".config/cast-tile/signing.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    // The code keeps CastMirror's package names, so that its fixes are easy to take over.
    namespace = "app.castmirror"
    compileSdk = 35

    defaultConfig {
        applicationId = "org.unllock.casttile"
        minSdk = 29
        targetSdk = 35
        versionCode = 500
        versionName = "0.5.0"
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    signingConfigs {
        create("release") {
            if (signing.isNotEmpty()) {
                storeFile = file(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                storeType = "PKCS12"
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("storePassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName(if (signing.isEmpty()) "debug" else "release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
    implementation(project(":core"))
}

plugins { id("com.android.application") }

android {
    namespace = "com.meneerduif.orbitaldominion"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.meneerduif.orbitaldominion"
        minSdk = 24
        targetSdk = 36
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.1." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
    }

    signingConfigs {
        create("release") {
            // This key signs the sideload APK and is the upload key for the Play Store bundle.
            storeFile = file("orbital.keystore")
            storePassword = "orbitaldominion"
            keyAlias = "orbital"
            keyPassword = "orbitaldominion"
        }
    }

    flavorDimensions += "store"
    productFlavors {
        // Developer build: everything unlocked, installs next to the Play version.
        create("full") {
            dimension = "store"
            applicationIdSuffix = ".full"
            versionNameSuffix = "-dev"
            manifestPlaceholders["appLabel"] = "Orbital Dominion Dev"
        }
        // Google Play build: missions 1-10 free, in-app purchases for the rest.
        create("play") {
            dimension = "store"
            manifestPlaceholders["appLabel"] = "Orbital Dominion"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    "playImplementation"("com.android.billingclient:billing:8.0.0")
}

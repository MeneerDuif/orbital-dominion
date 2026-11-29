plugins { id("com.android.application") }

android {
    namespace = "com.meneerduif.orbitaldominion"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.meneerduif.orbitaldominion"
        minSdk = 24
        targetSdk = 34
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.0." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
    }

    signingConfigs {
        create("release") {
            // Personal sideload key, kept in the repo so every build can update the installed app.
            storeFile = file("orbital.keystore")
            storePassword = "orbitaldominion"
            keyAlias = "orbital"
            keyPassword = "orbitaldominion"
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

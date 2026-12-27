plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.tower_game"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.tower_game"
        minSdk = 26
        targetSdk = 37
        versionCode = 20 // Must also upgrade locally distributed builds through code 19.
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    // The in-game picker must work offline even for languages not on the device.
    bundle {
        language {
            enableSplit = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}

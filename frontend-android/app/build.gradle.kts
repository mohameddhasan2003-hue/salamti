plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.salamti.mobile"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.salamti.mobile"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)

    implementation(libs.appcompat)

    implementation(libs.constraintlayout)

    implementation(libs.material)
    // Retrofit : communication avec Spring Boot
    implementation("com.squareup.retrofit2:retrofit:2.11.0")

    // Conversion JSON avec Gson
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // Gestion des requêtes HTTP
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Listes (comptes, médecins, rendez-vous...)
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    testImplementation(libs.junit)

    androidTestImplementation(libs.espresso.core)

    androidTestImplementation(libs.ext.junit)
}
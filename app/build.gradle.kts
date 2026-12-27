plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val ciSigningVariableNames = listOf(
    "ANDROID_KEYSTORE_PATH",
    "ANDROID_SIGNING_STORE_PASSWORD",
    "ANDROID_SIGNING_KEY_ALIAS",
    "ANDROID_SIGNING_KEY_PASSWORD",
)
val ciSigningValues = ciSigningVariableNames.associateWith {
    providers.environmentVariable(it).orNull
}
val hasCiSigningValues = ciSigningValues.values.any { !it.isNullOrBlank() }
check(!hasCiSigningValues || ciSigningValues.values.all { !it.isNullOrBlank() }) {
    "CI signing requires ANDROID_KEYSTORE_PATH and all Android signing credentials."
}

android {
    namespace = "com.taskflow.app"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    signingConfigs {
        if (hasCiSigningValues) {
            create("ci") {
                storeFile = file(requireNotNull(ciSigningValues["ANDROID_KEYSTORE_PATH"]))
                storePassword = requireNotNull(ciSigningValues["ANDROID_SIGNING_STORE_PASSWORD"])
                keyAlias = requireNotNull(ciSigningValues["ANDROID_SIGNING_KEY_ALIAS"])
                keyPassword = requireNotNull(ciSigningValues["ANDROID_SIGNING_KEY_PASSWORD"])
            }
        }
    }

    defaultConfig {
        applicationId = "com.taskflow.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 17
        versionName = "2.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            if (hasCiSigningValues) {
                signingConfig = signingConfigs.getByName("ci")
            }
        }
        release {
            // Use the local debug key so the release APK can be installed for device testing.
            signingConfig = if (hasCiSigningValues) {
                signingConfigs.getByName("ci")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.1.3")
    implementation("androidx.glance:glance-appwidget:1.1.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}

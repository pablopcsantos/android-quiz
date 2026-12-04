plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "br.com.androidquiz"
    compileSdk = 35
    defaultConfig {
        applicationId = "br.com.androidquiz"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
    // Keep one signing certificate for test APK upgrades when CI secrets are configured.
    // Never commit a keystore or its password to the repository.
    val stableKeystorePath = System.getenv("ANDROID_STABLE_KEYSTORE_PATH")
    if (!stableKeystorePath.isNullOrBlank()) {
        signingConfigs {
            create("stableTest") {
                storeFile = file(stableKeystorePath)
                storePassword = requireNotNull(System.getenv("ANDROID_STABLE_KEYSTORE_PASSWORD")) {
                    "ANDROID_STABLE_KEYSTORE_PASSWORD missing"
                }
                keyAlias = requireNotNull(System.getenv("ANDROID_STABLE_KEY_ALIAS")) {
                    "ANDROID_STABLE_KEY_ALIAS missing"
                }
                keyPassword = requireNotNull(System.getenv("ANDROID_STABLE_KEY_PASSWORD")) {
                    "ANDROID_STABLE_KEY_PASSWORD missing"
                }
            }
        }
        buildTypes {
            getByName("debug") {
                signingConfig = signingConfigs.getByName("stableTest")
            }
        }
    }
    sourceSets {
        getByName("main") {
            // Inclui a pasta public/assets/aistudio nos assets empacotados no APK
            // para disponibilizar o banco de questões de exemplo (HRPP-2024_e074d6e6.json)
            // sem duplicar o arquivo no repositório.
            assets.srcDirs("src/main/assets", "../public/assets/aistudio")
        }
    }
}
dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

import java.util.Properties
import java.io.FileInputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.aero.keyboard"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.aero.keyboard"
        minSdk = 28
        targetSdk = 35
        versionCode = 8
        versionName = "1.5.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    // Release signing: đọc keystore.properties (local) hoặc env (CI)
    // Không hard-code mật khẩu trong repo công khai.
    val keystorePropsFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties()
    if (keystorePropsFile.exists()) {
        keystoreProps.load(FileInputStream(keystorePropsFile))
    }

    signingConfigs {
        create("release") {
            val storePath = System.getenv("AERO_STORE_FILE")
                ?: keystoreProps.getProperty("storeFile")
            val storePass = System.getenv("AERO_STORE_PASSWORD")
                ?: keystoreProps.getProperty("storePassword")
            val alias = System.getenv("AERO_KEY_ALIAS")
                ?: keystoreProps.getProperty("keyAlias")
            val keyPass = System.getenv("AERO_KEY_PASSWORD")
                ?: keystoreProps.getProperty("keyPassword")

            if (storePath != null && storePass != null && alias != null && keyPass != null) {
                storeFile = rootProject.file(storePath)
                storePassword = storePass
                keyAlias = alias
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
        debug {
            // debug vẫn dùng debug key; bản cài chính thức dùng release
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

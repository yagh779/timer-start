plugins {
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
}

val compileSdkVersion = System.getenv("COMPILE_SDK")?.toIntOrNull() ?: 37

kotlin {
    android {
        androidResources.enable = true
        compileSdk {
            version = release(compileSdkVersion) {
                minorApiLevel = 0
            }
        }
        minSdk = 28
        namespace = "com.timer.start.shared"
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.miuix.ui)
            implementation(libs.miuix.icons)
            implementation(libs.miuix.preference)
            implementation(libs.miuix.squircle)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtime)
            implementation(libs.androidx.navigationevent)
            implementation(libs.jetbrains.components.resources)
            implementation(libs.kotlinx.collections.immutable)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.datastore.preferences)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.timer.start.resources"
}

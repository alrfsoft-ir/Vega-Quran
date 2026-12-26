plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.vega.quran"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.vega.quran"
        minSdk = 24
        targetSdk = 36
        versionCode = 10500
        versionName = "1.5.0"

    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.leanback)
    implementation(libs.glide)
}
// ===== Custom APK output name: Vega Quran-<variant>-<version>.apk =====
androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val vn = runCatching { output.versionName?.orNull }.getOrNull() ?: "1.0"
            (output as? com.android.build.api.variant.impl.VariantOutputImpl)
                ?.outputFileName
                ?.set("Vega-Quran-${variant.name}-$vn.apk")
        }
    }
}

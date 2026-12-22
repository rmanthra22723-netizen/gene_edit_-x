import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use(::load)
    }
}

val defaultSupabaseUrl = (project.findProperty("helixSupabaseUrl") as? String)
    ?: localProps.getProperty("SUPABASE_URL", "https://qgclpcrjcwzdircjubev.supabase.co/")
val defaultSupabaseAnonKey = (project.findProperty("helixSupabaseAnonKey") as? String)
    ?: localProps.getProperty("SUPABASE_ANON_KEY", "")

android {
    namespace = "com.helix.genomics"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.helix.genomics"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "2.0.0"

        // Supabase backend defaults (can also be configured in-app via the "SUPABASE" button).
        buildConfigField("String", "DEFAULT_SUPABASE_URL", "\"$defaultSupabaseUrl\"")
        buildConfigField("String", "DEFAULT_SUPABASE_ANON_KEY", "\"$defaultSupabaseAnonKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)
}

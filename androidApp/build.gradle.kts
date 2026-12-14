import org.jetbrains.kotlin.gradle.dsl.JvmTarget

buildscript {
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://maven.pkg.github.com/webscarepk/WebCareAds")
            credentials {
                username = (findProperty("gpr.user") as? String) ?: "webscarepk"
                password = (findProperty("gpr.key") as? String) ?: System.getenv("GITHUB_TOKEN") ?: ""
            }
        }
    }
    dependencies {
        classpath("com.webscare.ads:webscare-ads-placements:4.2.6")
    }
}

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

apply(plugin = "com.webscare.ads.placements")

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)

    // WebsCare Ads Dependencies
    implementation("com.webscare.ads:webscare-ads-android:4.2.6")
    implementation("com.webscare.ads:webscare-ads-admob-android:4.2.6")
    implementation("com.webscare.ads:webscare-ads-admob-meta-android:4.2.6")
}

android {
    namespace = "volume.normalizer"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "volume.normalizer"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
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

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}
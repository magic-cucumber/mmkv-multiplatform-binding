import com.vanniktech.maven.publish.AndroidSingleVariantLibrary


plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("com.vanniktech.maven.publish")
}

group = "top.kagg886.mkmb"
version()

android {
    namespace = "top.kagg886.mkmb.android"
    compileSdk = 35
    providers.gradleProperty("androidTestTargetSdk").orNull?.let {
        testOptions.targetSdk = it.toInt()
    }
    if ((providers.gradleProperty("androidTestDeviceApi").orNull?.toInt() ?: 0) >= 35) {
        installation.installOptions.add("--bypass-low-target-sdk-block")
    }

    defaultConfig {
        minSdk = 23

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
        externalNativeBuild {
            cmake {
                cppFlags("-std=c++17")
                abiFilters("arm64-v8a", "x86", "x86_64")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    externalNativeBuild {
        cmake {
            path("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_22
        targetCompatibility = JavaVersion.VERSION_22
    }
}

publishing(AndroidSingleVariantLibrary())

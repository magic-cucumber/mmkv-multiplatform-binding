import com.vanniktech.maven.publish.AndroidSingleVariantLibrary


plugins {
    id("com.android.library")
    id("com.vanniktech.maven.publish")
}

group = "top.kagg886.mkmb"
version()

val wrapper = prepareJni()
tasks.configureEach {
    if (name.startsWith("configureCMake") || name.startsWith("buildCMake") || name == "preBuild") {
        dependsOn(wrapper)
    }
}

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
                arguments("-DSWIG_WRAPPER=" + layout.buildDirectory.file("jni/mmkv_wrap.cpp").get().asFile.invariantSeparatorsPath)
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
            path("../CMakeLists.txt")
            version = "3.22.1"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_22
        targetCompatibility = JavaVersion.VERSION_22
    }
}

publishing(AndroidSingleVariantLibrary())

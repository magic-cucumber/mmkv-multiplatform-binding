import com.android.build.gradle.LibraryExtension
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * ================================================
 * Author:     886kagg
 * Created on: 2025/8/25 14:17
 * ================================================
 */

fun Project.library(
    block: KotlinMultiplatformExtension.() -> Unit = {}
) {
    extensions.configure<KotlinMultiplatformExtension>("kotlin") {
        jvmToolchain(22)
        androidTarget { publishLibraryVariants("release") }
        jvm()
        iosArm64()
        iosSimulatorArm64()

        applyDefaultHierarchyTemplate {
            common {
                group("jvmAndAndroid") {
                    withJvm()
                    withAndroidTarget()
                }
            }
        }
        block()
    }
    android()
}


internal fun Project.android() = extensions.configure<LibraryExtension>("android") {
    namespace = group.toString()
    compileSdk = 35
    providers.gradleProperty("androidTestTargetSdk").orNull?.let {
        testOptions.targetSdk = it.toInt()
    }
    // Android 15 blocks targetSdk < 24 unless this test installation flag is set.
    if ((providers.gradleProperty("androidTestDeviceApi").orNull?.toInt() ?: 0) >= 35) {
        installation.installOptions.add("--bypass-low-target-sdk-block")
    }

    defaultConfig {
        minSdk = 23
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

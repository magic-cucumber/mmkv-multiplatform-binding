import com.vanniktech.maven.publish.KotlinMultiplatform


plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.parcelize")
    alias(libs.plugins.kotlinx.atomicfu)
    id("com.vanniktech.maven.publish")
    id("org.jetbrains.dokka")
}

group = "top.kagg886.mkmb"
val coreVersion = version()

val swigJava = configurations.create("swigJava") { isCanBeConsumed = false }
dependencies { add(swigJava.name, project(mapOf("path" to ":core-swig", "configuration" to "java"))) }

library {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.atomicfu)
        }

        commonTest.dependencies {
            implementation(libs.okio)
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.core)
        }

        jvmTest.dependencies {
            implementation(project(":platform:platform-${hostTarget.name.lowercase()}"))
        }

        androidMain.dependencies {
            implementation(project(":platform:platform-android"))
        }

        iosMain.dependencies {
            implementation(project(":platform:platform-ios"))
        }


        androidInstrumentedTest.dependencies {
            implementation(libs.androidx.junit)
            implementation(libs.junit)
            implementation(libs.androidx.espresso.core)
        }
    }
}

extensions.configure<org.gradle.api.tasks.SourceSetContainer>("sourceSets") {
    named("jvmMain") { java.srcDir(swigJava) }
}
android.sourceSets.getByName("main").java.srcDir(swigJava)

// AtomicFU replaces the JVM compilation output with transformed Kotlin classes.
val bindingClasses = tasks.named<JavaCompile>("compileJvmMainJava").flatMap { it.destinationDirectory }
tasks.named<Jar>("jvmJar") { from(bindingClasses) }
dependencies { add("jvmTestRuntimeOnly", files(bindingClasses)) }

publishing(KotlinMultiplatform(sourcesJar = true))

dokka {
    moduleName.set("mmkv-multiplatform-binding:core")
    pluginsConfiguration {
        versioning {
            version.set(coreVersion)
        }
    }

    dokkaSourceSets.configureEach {
        includes.from("Module.md")
    }
}

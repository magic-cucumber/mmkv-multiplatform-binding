import com.vanniktech.maven.publish.KotlinJvm

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("com.vanniktech.maven.publish")
}

group = "top.kagg886.mkmb"
version()

kotlin { jvmToolchain(22) }
desktopNative(JvmTarget.WINDOWS)
publishing(KotlinJvm())

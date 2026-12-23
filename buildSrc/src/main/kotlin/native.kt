import org.gradle.api.Project
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.named
import org.gradle.language.jvm.tasks.ProcessResources

fun Project.prepareJni(): TaskProvider<Sync> {
    val wrapper = configurations.create("swigCpp") { isCanBeConsumed = false }
    dependencies.add(wrapper.name, dependencies.project(mapOf("path" to ":core-swig", "configuration" to "cpp")))
    return tasks.register<Sync>("prepareJni") {
        from(wrapper)
        into(layout.buildDirectory.dir("jni"))
    }
}

fun Project.desktopNative(target: JvmTarget) {
    if (target != hostTarget) return
    val wrapper = prepareJni()
    val source = rootProject.file("platform")
    val output = layout.buildDirectory.dir("native").get().asFile
    val library = output.resolve("bin/" + System.mapLibraryName("mmkvc"))
    val configure = tasks.register<Exec>("configureNative") {
        dependsOn(wrapper)
        commandLine("cmake", "-S", source, "-B", output,
            "-DSWIG_WRAPPER=" + layout.buildDirectory.file("jni/mmkv_wrap.cpp").get().asFile.invariantSeparatorsPath)
        if (target == JvmTarget.WINDOWS) args("-A", "x64") else args("-DCMAKE_BUILD_TYPE=Release")
    }
    val build = tasks.register<Exec>("processBuild") {
        dependsOn(configure)
        commandLine("cmake", "--build", output, "--config", "Release", "--parallel", "4")
        outputs.file(library)
        outputs.upToDateWhen { false } // Let CMake track C++ header dependencies.
    }
    tasks.named<ProcessResources>("processResources") {
        dependsOn(build)
        from(library)
    }
}

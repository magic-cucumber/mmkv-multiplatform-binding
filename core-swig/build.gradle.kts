import java.net.URI
import java.security.MessageDigest

plugins { base }

val swigVersion = "4.5.1"
val localSwig = providers.gradleProperty("swigExecutable").orNull
val wheelDir = layout.buildDirectory.dir("swig/$swigVersion").get().asFile
val tool = wheelDir.resolve("swig/data")
val swigBinary = tool.resolve("bin/" + if (hostTarget == JvmTarget.WINDOWS) "swig.exe" else "swig")
val generated = layout.buildDirectory.dir("generated")
val headers = rootProject.file("MMKV/Core/cbridge")
val interfaces = file("src/main/swig")

// The PyPI wheels contain standalone SWIG binaries and their matching library.
val prepareSwig by tasks.registering {
    onlyIf { localSwig == null }
    val arch = System.getProperty("os.arch")
    inputs.property("host", "$hostTarget-$arch")
    inputs.property("swigVersion", swigVersion)
    outputs.dir(wheelDir)
    doLast {
        val (path, sha256) = when {
            hostTarget == JvmTarget.MACOS ->
                "7d/11/d3c62d2fd989b2e5c2e0eb24e4debf90de0783f6841f2233b49d8ffa3227/swig-$swigVersion-py3-none-macosx_10_9_universal2.whl" to
                    "ffdde0c2ca9e35792c4416abb087029d559399aa897d362c2bcb77e80c4efc16"
            hostTarget == JvmTarget.WINDOWS ->
                "f4/cb/271a977ec2e190c8391478fcd05af7dfc912fde330339dd8514e4104490b/swig-$swigVersion-py3-none-win_amd64.whl" to
                    "0e9218aacd2f221bc6c29282cf9e0546ec68b6aab826239f3d383ff975565914"
            arch == "aarch64" ->
                "ce/d4/5cf2a7af16d950d8d5a3028bb08133892d786481b3c29bbfe722603c13b4/swig-$swigVersion-py3-none-manylinux2014_aarch64.manylinux_2_17_aarch64.whl" to
                    "cc174e318c713fa6e813085ef4b6a6fba354ddfca53ca14d188ff956fc546dea"
            else ->
                "e3/0b/cea4ec8414faf951ec2702416f4dea63f9b5a092472e19cff83a0d1b137f/swig-$swigVersion-py3-none-manylinux_2_12_x86_64.manylinux2010_x86_64.whl" to
                    "e0cdc78a984dac35aa78091234e5d62909741ec63df6d03b0764075248cb7845"
        }
        val wheel = temporaryDir.resolve("swig.zip")
        val bytes = URI("https://files.pythonhosted.org/packages/$path").toURL().readBytes()
        check(MessageDigest.getInstance("SHA-256").digest(bytes).toHexString() == sha256)
        wheel.writeBytes(bytes)
        copy {
            // Preserve relative paths for bundled native dependencies on Linux.
            from(zipTree(wheel).matching { include("swig/data/**", "swig.libs/**") })
            includeEmptyDirs = false
            into(wheelDir)
        }
        check(swigBinary.setExecutable(true))
    }
}

val generateSwigBindings by tasks.registering(Exec::class) {
    description = ""
    dependsOn(prepareSwig)
    val javaDir = generated.get().dir("java/top/kagg886/mkmb/binding").asFile
    val wrapper = generated.get().file("cpp/mmkv_wrap.cpp").asFile
    inputs.dir(interfaces)
    inputs.file(headers.resolve("MMKVBridge.h"))
    inputs.file(localSwig ?: swigBinary)
    inputs.property("swigVersion", swigVersion)
    outputs.dir(generated)
    doFirst {
        generated.get().asFile.deleteRecursively()
        javaDir.mkdirs()
        wrapper.parentFile.mkdirs()
    }
    if (localSwig == null) environment("SWIG_LIB", tool.resolve("share/swig/$swigVersion"))
    commandLine(localSwig ?: swigBinary, "-java", "-c++", "-package", "top.kagg886.mkmb.binding",
        "-I$headers", "-outdir", javaDir, "-o", wrapper, interfaces.resolve("mmkv.i"))
}

for (kind in listOf("java", "cpp")) {
    configurations.consumable(kind)
    artifacts.add(kind, generated.map { it.dir(kind) }) { builtBy(generateSwigBindings) }
}

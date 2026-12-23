package top.kagg886.mkmb

import java.nio.file.Files

actual val MMKV.Companion.defaultLoader: MMKVOptions.MMKVCLibLoader by lazy {
    MMKVOptions.MMKVCLibLoader {
        val name = System.mapLibraryName("mmkvc")
        val resource = MMKV::class.java.getResourceAsStream("/$name") ?: error("Library resource /$name not found")
        resource.use {
            val file = Files.createTempFile("mmkv", "." + name.substringAfterLast('.')).toFile()
            file.deleteOnExit()
            file.writeBytes(it.readAllBytes())
            file.absolutePath
        }
    }
}

actual fun MMKV.Companion.initialize(path: String, options: MMKVOptions) =
    initializeJni(path, options) { if (java.io.File(it).isAbsolute) System.load(it) else System.loadLibrary(it) }

actual fun MMKV.Companion.defaultMMKV(mode: MMKVMode, cryptKey: String?): MMKV =
    JNIPointerMMKV.open(null, mode, cryptKey)

actual fun MMKV.Companion.mmkvWithID(id: String, mode: MMKVMode, cryptKey: String?): MMKV =
    JNIPointerMMKV.open(id, mode, cryptKey)

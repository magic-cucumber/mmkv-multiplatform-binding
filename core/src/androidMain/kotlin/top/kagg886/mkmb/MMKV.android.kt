package top.kagg886.mkmb

actual val MMKV.Companion.defaultLoader: MMKVOptions.MMKVCLibLoader by lazy {
    MMKVOptions.MMKVCLibLoader { "mmkvc" }
}

actual fun MMKV.Companion.initialize(path: String, options: MMKVOptions) =
    initializeJni(path, options) { System.loadLibrary(it) }

actual fun MMKV.Companion.defaultMMKV(mode: MMKVMode, cryptKey: String?): MMKV =
    JNIPointerMMKV.open(null, mode, cryptKey)

actual fun MMKV.Companion.mmkvWithID(id: String, mode: MMKVMode, cryptKey: String?): MMKV =
    JNIPointerMMKV.open(id, mode, cryptKey)

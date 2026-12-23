package top.kagg886.mkmb

import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.update
import kotlinx.cinterop.ExperimentalForeignApi

internal class AppleMMKV(private val binding: AppleBinding) : MMKV {
    private var alive by atomic(true)

    internal inline fun <T> access(block: AppleBinding.() -> T): T {
        if (!alive) throw MMKVException("MMKV instance $binding was destroyed")
        return binding.block()
    }

    override fun set(key: String, value: Int, expire: Int) =
        access { setInt(key, value, expire) }

    override fun set(key: String, value: String, expire: Int) =
        access { setString(key, value, expire) }

    override fun set(key: String, value: ByteArray, expire: Int) =
        access { setData(key, value, expire) }

    override fun set(key: String, value: List<String>, expire: Int) =
        access { setStringList(key, value, expire) }

    override fun set(key: String, value: Boolean, expire: Int) =
        access { setBool(key, value, expire) }

    override fun set(key: String, value: Long, expire: Int) =
        access { setLong(key, value, expire) }

    override fun set(key: String, value: Float, expire: Int) =
        access { setFloat(key, value, expire) }

    override fun set(key: String, value: Double, expire: Int) =
        access { setDouble(key, value, expire) }

    override fun getInt(key: String): Int =
        access { getInt(key) }

    override fun getString(key: String): String =
        access { getString(key) }

    override fun getByteArray(key: String): ByteArray =
        access { getData(key) }

    override fun getStringList(key: String): List<String> =
        access { getStringList(key) }

    override fun getBoolean(key: String): Boolean =
        access { getBool(key) }

    override fun getLong(key: String): Long =
        access { getLong(key) }

    override fun getFloat(key: String): Float =
        access { getFloat(key) }

    override fun getDouble(key: String): Double =
        access { getDouble(key) }

    override fun remove(key: String): Boolean =
        access { remove(key) }

    override fun clear() =
        access { clear() }

    override fun destroy(): Boolean {
        if (!alive) return false
        val removed = binding.destroy()
        if (removed) alive = false
        return removed
    }

    override fun isAlive(): Boolean = alive && binding.isAlive()

    override fun size(): Int =
        access { size() }

    override fun allKeys(): List<String> =
        access { allKeys() }

    override fun exists(key: String): Boolean =
        access { exists(key) }

}

@OptIn(ExperimentalForeignApi::class)
actual fun MMKV.Companion.defaultMMKV(mode: MMKVMode, cryptKey: String?): MMKV {
    return AppleMMKV(AppleBinding.defaultMMKV(mode.value.toULong(), cryptKey))
}
@OptIn(ExperimentalForeignApi::class)
actual fun MMKV.Companion.mmkvWithID(id: String, mode: MMKVMode, cryptKey: String?): MMKV {
    return AppleMMKV(AppleBinding.mmkvWithID(id, mode.value.toULong(), cryptKey))
}

actual fun MMKV.Companion.initialize(path: String, options: MMKVOptions) {
    if (_initialized.value) error("MMKV was already initialized")
    AppleBinding.initializeByPath(path, options.logLevel.ordinal.toULong()) { level, tag, it ->
        options.logFunc(MMKVOptions.LogLevel.from(level.toInt()), tag, it)
    }
    _initialized.update { true }
    options.logFunc(MMKVOptions.LogLevel.Warning, "mmkv-multiplatform-binding", "you are calling the MMKV initialize function on iOS. this function can't support multi-process mode. to support multi-process-mode, you should call 'initializeWithMultiProcess'")
}

/**
 * # Initialize MMKV with multi-process support on iOS
 * Initialize MMKV with App Groups to enable data sharing across processes
 * @param group App Group identifier (e.g., obtained from NSFileManager.defaultManager.containerURLForSecurityApplicationGroupIdentifier("group.***")?.path?.toPath())
 * @param options MMKV configuration options
 * @see initialize
 */
fun MMKV.Companion.initializeWithMultiProcess(group: String, options: MMKVOptions) {
    AppleBinding.initializeByGroup(group, options.logLevel.ordinal.toULong()) { level, tag, it ->
        options.logFunc(MMKVOptions.LogLevel.from(level.toInt()), tag, it)
    }
    _initialized.update { true }
}

actual val MMKV.Companion.defaultLoader: MMKVOptions.MMKVCLibLoader by lazy {
    MMKVOptions.MMKVCLibLoader {
        ""
    }
}

package top.kagg886.mkmb

import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write
import top.kagg886.mkmb.binding.MMKVNative as Native

internal class JNIPointerMMKV private constructor(private val handle: Long) : MMKV {
    companion object {
        // MMKV reuses handles. Removal closes the native instance for every alias.
        private val instances = mutableMapOf<Long, JNIPointerMMKV>()
        private val lifecycle = ReentrantReadWriteLock()

        fun open(id: String?, mode: MMKVMode, cryptKey: String?): MMKV = lifecycle.write {
            val handle = Native.openInstance(id, mode.value, cryptKey)
            if (handle == 0L) throw MMKVException("Cannot open MMKV instance $id")
            instances.getOrPut(handle) { JNIPointerMMKV(handle) }
        }
    }

    private val id = Native.mmkv_mmap_id(handle)
    private var alive = true

    private inline fun <T> access(block: () -> T): T = lifecycle.read {
        if (!alive) throw MMKVException("MMKV instance $id was destroyed")
        block()
    }

    override fun set(key: String, value: Int, expire: Int) {
        access { Native.mmkv_encode_int32_v2(handle, key, value, expire) }
    }

    override fun getInt(key: String) = access { Native.mmkv_decode_int32(handle, key, 0) }

    override fun set(key: String, value: Long, expire: Int) {
        access { Native.mmkv_encode_int64_v2(handle, key, value, expire) }
    }

    override fun getLong(key: String) = access { Native.mmkv_decode_int64(handle, key, 0L) }

    override fun set(key: String, value: Float, expire: Int) {
        access { Native.mmkv_encode_float_v2(handle, key, value, expire) }
    }

    override fun getFloat(key: String) = access { Native.mmkv_decode_float(handle, key, 0f) }

    override fun set(key: String, value: Double, expire: Int) {
        access { Native.mmkv_encode_double_v2(handle, key, value, expire) }
    }

    override fun getDouble(key: String) = access { Native.mmkv_decode_double(handle, key, 0.0) }

    override fun set(key: String, value: Boolean, expire: Int) {
        access { Native.mmkv_encode_bool_v2(handle, key, value, expire) }
    }

    override fun getBoolean(key: String) = access { Native.mmkv_decode_bool(handle, key, false) }

    override fun set(key: String, value: String, expire: Int) =
        access { Native.setString(handle, key, value, expire) }

    override fun getString(key: String): String = access { Native.getString(handle, key) }

    override fun set(key: String, value: ByteArray, expire: Int) =
        access { Native.setBytes(handle, key, value, expire) }

    override fun getByteArray(key: String): ByteArray = access { Native.getBytes(handle, key) }

    override fun set(key: String, value: List<String>, expire: Int) =
        access { Native.setStrings(handle, key, value.toTypedArray(), expire) }

    override fun getStringList(key: String) = access { Native.getStrings(handle, key).toList() }

    override fun remove(key: String) = access { Native.removeKey(handle, key) }

    override fun clear() = access { Native.mmkv_clear_all(handle, false) }

    override fun size() = access { Native.mmkv_count(handle, false).toInt() }

    override fun allKeys() = access { Native.allKeys(handle).toList() }

    override fun exists(key: String) = access { Native.mmkv_contains_key(handle, key) }

    override fun isAlive() = lifecycle.read { alive && Native.mmkv_check_exist(id, null) }

    override fun destroy() = lifecycle.write {
        if (!alive) return@write false
        val removed = Native.mmkv_remove_storage(id, null)
        if (removed) {
            alive = false
            instances.remove(handle)
        }
        removed
    }
}

internal fun MMKV.Companion.initializeJni(path: String, options: MMKVOptions, load: (String) -> Unit) {
    synchronized(this) {
        check(!initialized) { "MMKV was already initialized" }
        load(options.libLoader.load())
        Native.initialize(path, options.logLevel.level) { level, tag, message ->
            options.logFunc(MMKVOptions.LogLevel.from(level), tag, message)
        }
        _initialized.value = true
    }
}

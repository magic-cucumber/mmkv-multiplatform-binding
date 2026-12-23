package top.kagg886.mkmb

import kotlinx.cinterop.*
import mmkv.MMKV
import mmkv.MMKVExpireNever
import mmkv.MMKVHandlerProtocol
import mmkv.MMKVLogLevel
import mmkv.MMKVMode
import platform.Foundation.NSMutableArray
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
class AppleBinding private constructor(private val mmkv: MMKV) {
    companion object {
        fun defaultMMKV(mode: MMKVMode, cryptKey: String?): AppleBinding = mmkvWithID("mmkv.default", mode, cryptKey)

        fun mmkvWithID(id: String, mode: MMKVMode, cryptKey: String?): AppleBinding {
            val mmkv = cryptKey?.encodeToByteArray()?.useAsNSData {
                MMKV.mmkvWithID(mmapID = id, cryptKey = this, mode = mode)!!
            } ?: MMKV.mmkvWithID(mmapID = id, cryptKey = null, mode = mode)!!

            mmkv.enableAutoKeyExpire(MMKVExpireNever)

            return AppleBinding(mmkv)
        }

        fun initializeByPath(path: String, level: ULong, log: (ULong, String, String) -> Unit) {
            MMKV.initializeMMKV(rootDir = path, logLevel = level, handler = MMKVHandler(log))
        }
        fun initializeByGroup(group: String, level: ULong, log: (ULong, String, String) -> Unit) {
            MMKV.initializeMMKV(rootDir = null, groupDir = group, logLevel = level, handler = MMKVHandler(log))
        }
    }

    fun setInt(key: String, value: Int, expire: Int) {
        mmkv.setInt32(value, key, expire.toUInt())
    }

    fun setString(key: String, value: String, expire: Int) {
        mmkv.setString(value, key, expire.toUInt())
    }

    fun setData(key: String, value: ByteArray, expire: Int) {
        value.useAsNSData {
            mmkv.setData(this, key, expire.toUInt())
        }
    }

    fun setStringList(key: String, value: List<String>, expire: Int) {
        val arr = NSMutableArray()
        for (i in value) {
            arr.addObject(i)
        }
        mmkv.setObject(arr, key, expire.toUInt())
    }

    fun setBool(key: String, value: Boolean, expire: Int) {
        mmkv.setBool(value, key, expire.toUInt())
    }

    fun setLong(key: String, value: Long, expire: Int) {
        mmkv.setInt64(value, key, expire.toUInt())
    }

    fun setFloat(key: String, value: Float, expire: Int) {
        mmkv.setFloat(value, key, expire.toUInt())
    }

    fun setDouble(key: String, value: Double, expire: Int) {
        mmkv.setDouble(value, key, expire.toUInt())
    }

    fun getInt(key: String): Int {
        return mmkv.getInt32ForKey(key)
    }

    fun getString(key: String): String {
        return mmkv.getStringForKey(key) ?: ""
    }

    fun getData(key: String): ByteArray {
        val data = mmkv.getDataForKey(key) ?: return byteArrayOf()
        return data.bytes()?.readBytes(data.length.toInt()) ?: byteArrayOf()
    }

    @OptIn(BetaInteropApi::class)
    fun getStringList(key: String): List<String> {
        val arr = mmkv.getObjectOfClass(NSMutableArray.`class`()!!, key) as NSMutableArray?
        if (arr == null) {
            return emptyList()
        }

        val list = mutableListOf<String>()

        for (i in 0.toULong()..<arr.count()) {
            val data = arr.objectAtIndex(i) as String
            list.add(data)
        }
        return list
    }

    fun getBool(key: String): Boolean {
        return mmkv.getBoolForKey(key)
    }

    fun getLong(key: String): Long {
        return mmkv.getInt64ForKey(key)
    }

    fun getFloat(key: String): Float {
        return mmkv.getFloatForKey(key)
    }

    fun getDouble(key: String): Double {
        return mmkv.getDoubleForKey(key)
    }

    @OptIn(BetaInteropApi::class)
    fun getNSCoding(key: String, clazz: ObjCClass): Any? {
        return mmkv.getObjectOfClass(clazz, key)
    }

    fun setNSCoding(key: String, value: NSObject?, expire: Int) {
        mmkv.setObject(value, key, expire.toUInt())
    }

    fun remove(key: String): Boolean {
        if (!mmkv.containsKey(key)) {
            return false
        }
        mmkv.removeValueForKey(key)
        return true
    }

    fun clear() {
        mmkv.clearAll()
    }

    fun destroy(): Boolean {
        return MMKV.removeStorage(mmkv.mmapID(), MMKV.mmkvBasePath())
    }

    fun isAlive(): Boolean {
        return MMKV.checkExist(mmkv.mmapID(), MMKV.mmkvBasePath())
    }

    fun size(): Int {
        return mmkv.count().toInt()
    }

    fun allKeys(): List<String> {
        val list = mutableListOf<String>()
        mmkv.enumerateKeys { s, _ ->
            list.add(s!!)
        }
        return list
    }

    fun exists(key: String): Boolean {
        return mmkv.containsKey(key)
    }
}


@OptIn(ExperimentalForeignApi::class)
private class MMKVHandler(private val log: (ULong, String, String) -> Unit) : NSObject(), MMKVHandlerProtocol {
    override fun mmkvLogWithLevel(
        level: MMKVLogLevel,
        file: CPointer<ByteVar>?,
        line: Int,
        func: CPointer<ByteVar>?,
        message: String?
    ) {
        log(level, file?.toKString() ?: "", message ?: "")
    }
}

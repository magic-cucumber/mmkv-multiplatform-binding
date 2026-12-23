%module MMKVNative
%{
#include "MMKVBridge.h"
#include "MMKV.h"
#include <memory>
#include <string>
#include <vector>
%}
%include <stdint.i>
%include "types.i"
%include "arrays.i"

// Only expose the subset consumed by core. Config and callback structs never escape JNI.
%ignore "";
%rename("%s", regexmatch$name="^mmkv_(encode_(bool|int32|int64|float|double)_v2|decode_(bool|int32|int64|float|double)|clear_all|count|contains_key|remove_storage|check_exist|mmap_id|version)$") "";
%include "MMKVBridge.h"
%rename("%s") "";

%include "callbacks.i"
%inline %{
static MMKVHandle_t openInstance(const char *id, int mode, const char *secret) {
    MMKVConfig_t cfg{};
    cfg.mode = mode;
    cfg.cryptKey = secret;
    cfg.enableKeyExpire = 1;
    cfg.recover = -1;
    return id ? mmkv_with_id(id, cfg) : mmkv_default(cfg);
}

// The C bridge discards the removal result. Keep the atomic native result.
static bool removeKey(MMKVHandle_t handle, const char *key) {
    return static_cast<MMKV *>(handle)->removeValueForKey(key);
}

// The C bridge doesn't expose vector<string>. Use the original MMKV wire format.
static void setStrings(MMKVHandle_t handle, const char *key, const std::vector<std::string> &values, uint32_t expire) {
    static_cast<MMKV *>(handle)->set(values, key, expire);
}

static std::vector<std::string> getStrings(MMKVHandle_t handle, const char *key) {
    std::vector<std::string> values;
    static_cast<MMKV *>(handle)->getVector(key, values);
    return values;
}

static std::vector<std::string> allKeys(MMKVHandle_t handle) {
    uint64_t count = 0;
    auto keys = mmkv_all_keys(handle, &count, false);
    std::vector<std::string> values;
    values.reserve(count);
    for (uint64_t i = 0; i < count; ++i) {
        if (keys[i]) values.emplace_back(keys[i]);
        mmkv_free(keys[i]);
    }
    mmkv_free(keys);
    return values;
}

static void setBytes(MMKVHandle_t handle, const char *key, const std::string &data, uint32_t expire) {
    mmkv_encode_bytes_v2(handle, key, data.c_str(), data.size(), expire);
}

static std::string getBytes(MMKVHandle_t handle, const char *key) {
    uint64_t length = 0;
    std::unique_ptr<void, decltype(&mmkv_free)> data(mmkv_decode_bytes(handle, key, &length), mmkv_free);
    return data ? std::string(static_cast<char *>(data.get()), length) : std::string();
}

// MMKV strings and bytes share the same length-delimited representation.
// Keep embedded NULs instead of truncating at the C string terminator.
static std::string getString(MMKVHandle_t handle, const char *key) { return getBytes(handle, key); }
static void setString(MMKVHandle_t handle, const char *key, const std::string &text, uint32_t expire) {
    setBytes(handle, key, text, expire);
}
%}

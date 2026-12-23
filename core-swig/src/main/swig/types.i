%apply long long { MMKVHandle_t, uint64_t };
%apply int { uint32_t };
%typemap(in) MMKVHandle_t { $1 = reinterpret_cast<MMKVHandle_t>(static_cast<uintptr_t>($input)); }
%typemap(out) MMKVHandle_t { $result = static_cast<jlong>(reinterpret_cast<uintptr_t>($1)); }
%typemap(in, numinputs=0) JNIEnv *env { $1 = jenv; }

%{
static std::string bytes(JNIEnv *env, jbyteArray a) {
    std::string data(env->GetArrayLength(a), 0);
    env->GetByteArrayRegion(a, 0, data.size(), reinterpret_cast<jbyte *>(data.data()));
    return data;
}

static jbyteArray byteArray(JNIEnv *env, const std::string &data) {
    auto a = env->NewByteArray(data.size());
    if (a) env->SetByteArrayRegion(a, 0, data.size(), reinterpret_cast<const jbyte *>(data.data()));
    return a;
}

// Preserve the previous Android JNI modified UTF-8 and desktop UTF-8 encodings.
static std::string nativeText(JNIEnv *env, jstring value) {
#ifdef __ANDROID__
    const char *p = env->GetStringUTFChars(value, nullptr);
    if (!p) return {};
    std::string result(p);
    env->ReleaseStringUTFChars(value, p);
    return result;
#else
    auto cls = env->GetObjectClass(value);
    static auto encode = env->GetMethodID(cls, "getBytes", "(Ljava/lang/String;)[B");
    auto charset = env->NewStringUTF("UTF-8");
    auto a = static_cast<jbyteArray>(env->CallObjectMethod(value, encode, charset));
    auto result = a ? bytes(env, a) : std::string();
    env->DeleteLocalRef(a);
    env->DeleteLocalRef(charset);
    env->DeleteLocalRef(cls);
    return result;
#endif
}

static jstring javaText(JNIEnv *env, const std::string &value) {
#ifdef __ANDROID__
    return env->NewStringUTF(value.c_str());
#else
    auto cls = env->FindClass("java/lang/String");
    static auto ctor = env->GetMethodID(cls, "<init>", "([BLjava/lang/String;)V");
    auto charset = env->NewStringUTF("UTF-8");
    auto a = byteArray(env, value);
    auto result = static_cast<jstring>(env->NewObject(cls, ctor, a, charset));
    env->DeleteLocalRef(a);
    env->DeleteLocalRef(charset);
    env->DeleteLocalRef(cls);
    return result;
#endif
}
%}

%typemap(in) const char * (std::string storage) {
    if ($input) storage = nativeText(jenv, $input);
    $1 = $input ? const_cast<char *>(storage.c_str()) : nullptr;
}
%typemap(freearg) const char * ""
%typemap(out) const char * { $result = $1 ? javaText(jenv, $1) : nullptr; }

%typemap(jni) const std::string &text "jstring"
%typemap(jtype) const std::string &text "String"
%typemap(jstype) const std::string &text "String"
%typemap(javain) const std::string &text "$javainput"
%typemap(in) const std::string &text (std::string storage) {
    storage = nativeText(jenv, $input);
    $1 = &storage;
}
%typemap(jni) std::string getString "jstring"
%typemap(jtype) std::string getString "String"
%typemap(jstype) std::string getString "String"
%typemap(javaout) std::string getString { return $jnicall; }
%typemap(out) std::string getString { $result = javaText(jenv, $1); }

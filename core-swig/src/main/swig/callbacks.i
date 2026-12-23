%pragma(java) modulecode=%{
  public interface Logger {
    void log(int level, String tag, String message);
  }
%}
%typemap(jstype) jobject logger "Logger"
%{
static JavaVM *vm;
static jobject logTarget;
static jmethodID logMethod;

static void logMessage(int32_t level, const char *file, int32_t, const char *, const char *message) {
    JNIEnv *env = nullptr;
    bool attach = vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) == JNI_EDETACHED;
    if (attach) {
#ifdef __ANDROID__
        if (vm->AttachCurrentThread(&env, nullptr) != JNI_OK) return;
#else
        if (vm->AttachCurrentThread(reinterpret_cast<void **>(&env), nullptr) != JNI_OK) return;
#endif
    }
    if (env && !env->ExceptionCheck()) {
        auto tag = javaText(env, file ? file : "");
        auto text = javaText(env, message ? message : "");
        env->CallVoidMethod(logTarget, logMethod, level, tag, text);
        env->DeleteLocalRef(tag);
        env->DeleteLocalRef(text);
        if (env->ExceptionCheck()) {
            env->ExceptionDescribe();
            env->ExceptionClear();
        }
    }
    if (attach) vm->DetachCurrentThread();
}

extern "C" JNIEXPORT void JNICALL JNI_OnUnload(JavaVM *jvm, void *) {
    mmkv_unregister_handler();
    JNIEnv *env = nullptr;
    if (jvm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) == JNI_OK)
        env->DeleteGlobalRef(logTarget);
}
%}

%inline %{
static void initialize(JNIEnv *env, const char *path, int level, jobject logger) {
    env->GetJavaVM(&vm);
    logMethod = env->GetMethodID(env->GetObjectClass(logger), "log", "(ILjava/lang/String;Ljava/lang/String;)V");
    if (!logMethod) return;
    logTarget = env->NewGlobalRef(logger);
    if (!logTarget) return;
    MMKVHandler_t handler{};
    handler.log = logMessage;
    mmkv_initialize_with_handler(path, level, handler);
}
%}

%typemap(jni) std::string, const std::string &data "jbyteArray"
%typemap(jtype) std::string, const std::string &data "byte[]"
%typemap(jstype) std::string, const std::string &data "byte[]"
%typemap(javain) const std::string &data "$javainput"
%typemap(javaout) std::string { return $jnicall; }
%typemap(in) const std::string &data (std::string storage) {
    storage = bytes(jenv, $input);
    $1 = &storage;
}
%typemap(out) std::string { $result = byteArray(jenv, $1); }

%typemap(jni) std::vector<std::string>, const std::vector<std::string> & "jobjectArray"
%typemap(jtype) std::vector<std::string>, const std::vector<std::string> & "String[]"
%typemap(jstype) std::vector<std::string>, const std::vector<std::string> & "String[]"
%typemap(javain) const std::vector<std::string> & "$javainput"
%typemap(javaout) std::vector<std::string> { return $jnicall; }
%typemap(in) const std::vector<std::string> & (std::vector<std::string> items) {
    auto size = jenv->GetArrayLength($input);
    items.reserve(size);
    for (jsize i = 0; i < size; ++i) {
        auto item = static_cast<jstring>(jenv->GetObjectArrayElement($input, i));
        items.push_back(nativeText(jenv, item));
        jenv->DeleteLocalRef(item);
    }
    $1 = &items;
}
%typemap(out) std::vector<std::string> {
    $result = jenv->NewObjectArray($1.size(), jenv->FindClass("java/lang/String"), nullptr);
    for (jsize i = 0; $result && i < $1.size(); ++i) {
        auto item = javaText(jenv, $1[i]);
        jenv->SetObjectArrayElement($result, i, item);
        jenv->DeleteLocalRef(item);
    }
}

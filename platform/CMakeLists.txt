cmake_minimum_required(VERSION 3.22.1)
project(mmkvc LANGUAGES C CXX)

set(MMKV_CORE "${CMAKE_CURRENT_SOURCE_DIR}/../MMKV/Core")
add_subdirectory("${MMKV_CORE}" core)
add_library(mmkvc SHARED "${SWIG_WRAPPER}")
target_compile_features(mmkvc PRIVATE cxx_std_20)
target_include_directories(mmkvc PRIVATE "${MMKV_CORE}")
target_link_libraries(mmkvc PRIVATE core)

if(ANDROID)
    target_link_libraries(mmkvc PRIVATE android log)
else()
    find_package(JNI REQUIRED)
    target_include_directories(mmkvc PRIVATE ${JNI_INCLUDE_DIRS})
    set_target_properties(mmkvc PROPERTIES
        RUNTIME_OUTPUT_DIRECTORY_RELEASE "${CMAKE_BINARY_DIR}/bin"
        LIBRARY_OUTPUT_DIRECTORY_RELEASE "${CMAKE_BINARY_DIR}/bin")
    if(APPLE)
        target_compile_definitions(mmkvc PRIVATE FORCE_POSIX)
    endif()
endif()

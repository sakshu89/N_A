cmake_minimum_required(VERSION 3.22.1)
project(cactus_jni)

add_library(cactus_jni SHARED cactus_jni.cpp cxx_stubs.cpp)

add_library(cactus STATIC IMPORTED)
set_target_properties(cactus PROPERTIES
    IMPORTED_LOCATION ${CMAKE_CURRENT_SOURCE_DIR}/prebuilt/${ANDROID_ABI}/libcactus.a)

target_include_directories(cactus_jni PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})
target_link_libraries(cactus_jni cactus log z dl atomic c++_shared)

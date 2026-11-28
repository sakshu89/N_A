#include <jni.h>
#include <cstdlib>
#include <cstring>
#include "cactus.h"

extern "C" {

JNIEXPORT jint JNICALL
Java_ai_antigem_A_1_N_cactus_CactusNative_load(JNIEnv* env, jclass, jbyteArray data) {
    if (data == nullptr) return -1;
    jsize n = env->GetArrayLength(data);
    unsigned char* buf = reinterpret_cast<unsigned char*>(env->GetByteArrayElements(data, nullptr));
    int r = cactus_load(buf, static_cast<unsigned long long>(n));
    env->ReleaseByteArrayElements(data, reinterpret_cast<jbyte*>(buf), JNI_ABORT);
    return r;
}

JNIEXPORT jint JNICALL
Java_ai_antigem_A_1_N_cactus_CactusNative_initNative(JNIEnv* env, jclass,
        jstring systemPrompt, jstring toolsJson) {
    const char* sp = env->GetStringUTFChars(systemPrompt, nullptr);
    const char* tj = toolsJson != nullptr ? env->GetStringUTFChars(toolsJson, nullptr) : "{}";
    int r = cactus_init(sp, tj, nullptr);
    env->ReleaseStringUTFChars(systemPrompt, sp);
    if (toolsJson != nullptr) env->ReleaseStringUTFChars(toolsJson, tj);
    return r;
}

JNIEXPORT jstring JNICALL
Java_ai_antigem_A_1_N_cactus_CactusNative_completeNative(JNIEnv* env, jclass,
        jstring input, jint maxTokens) {
    const char* in = env->GetStringUTFChars(input, nullptr);
    const int cap = 16384;
    char* out = static_cast<char*>(calloc(cap, 1));
    int r = cactus_complete(in, nullptr, 0, maxTokens, out, cap);
    env->ReleaseStringUTFChars(input, in);
    jstring result;
    if (r < 0) {
        const char* err = cactus_last_error();
        result = env->NewStringUTF(err != nullptr ? err : "Cactus inference failed");
    } else {
        result = env->NewStringUTF(out);
    }
    free(out);
    return result;
}

JNIEXPORT jstring JNICALL
Java_ai_antigem_A_1_N_cactus_CactusNative_describeNative(JNIEnv* env, jclass,
        jbyteArray rgb, jint width, jint height) {
    if (rgb == nullptr) return env->NewStringUTF("No image");
    jsize n = env->GetArrayLength(rgb);
    unsigned char* data = reinterpret_cast<unsigned char*>(env->GetByteArrayElements(rgb, nullptr));
    const int cap = 32768;
    char* out = static_cast<char*>(calloc(cap, 1));
    int r = cactus_describe(data, width, height, "{}", "en", nullptr, out, cap);
    env->ReleaseByteArrayElements(rgb, reinterpret_cast<jbyte*>(data), JNI_ABORT);
    jstring result;
    if (r < 0) {
        const char* err = cactus_last_error();
        result = env->NewStringUTF(err != nullptr ? err : "Vision inference failed");
    } else {
        result = env->NewStringUTF(out);
    }
    free(out);
    return result;
}

JNIEXPORT void JNICALL
Java_ai_antigem_A_1_N_cactus_CactusNative_resetNative(JNIEnv*, jclass) {
    cactus_reset();
}

JNIEXPORT jstring JNICALL
Java_ai_antigem_A_1_N_cactus_CactusNative_lastError(JNIEnv* env, jclass) {
    const char* err = cactus_last_error();
    return env->NewStringUTF(err != nullptr ? err : "no error");
}

} // extern "C"

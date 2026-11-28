package ai.antigem.A_N.cactus

/** JNI bridge to the shared Cactus runtime (libcactus.a). */
object CactusNative {
    init {
        System.loadLibrary("cactus_jni")
    }

    external fun load(data: ByteArray): Int
    external fun initNative(systemPrompt: String, toolsJson: String): Int
    external fun completeNative(input: String, maxTokens: Int): String
    external fun describeNative(rgb: ByteArray, width: Int, height: Int): String
    external fun resetNative()
    external fun lastError(): String
}

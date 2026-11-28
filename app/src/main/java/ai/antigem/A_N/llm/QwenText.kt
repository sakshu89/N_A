package ai.antigem.A_N.llm

/**
 * Qwen2.5 uses a byte-level BPE tokenizer (the GPT-2 byte→unicode mapping).
 * MediaPipe LLM Inference 0.10.28 hands the raw token strings back to Kotlin
 * without applying the inverse mapping, so any non-ASCII answer (Hindi,
 * Arabic, Chinese, emoji…) arrives as mojibake such as "à¤¨à¤¿".
 *
 * This reverses that mapping and re-decodes the bytes as UTF-8. ASCII is
 * unaffected (its mapping is the identity), and text MediaPipe already
 * decoded correctly is passed through untouched.
 */
object QwenText {

    private val charToByte: Map<Char, Int> by lazy {
        val bytes = ArrayList<Int>(256)
        bytes += (33..126)
        bytes += (161..172)
        bytes += (174..255)
        val chars = ArrayList<Int>(256)
        chars += bytes
        var extra = 0
        for (b in 0..255) {
            if (b !in bytes) {
                bytes += b
                chars += 256 + extra
                extra++
            }
        }
        bytes.indices.associate { i -> chars[i].toChar() to bytes[i] }
    }

    fun repair(text: String): String {
        if (text.isEmpty()) return text
        // Pure ASCII is always correct already.
        if (text.all { it.code < 128 }) return text
        if (text.none { charToByte.containsKey(it) }) return text

        val out = java.io.ByteArrayOutputStream(text.length)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            val b = charToByte[ch]
            if (b != null) {
                out.write(b)
                i++
            } else {
                val cp = text.codePointAt(i)
                val n = Character.charCount(cp)
                out.write(text.substring(i, i + n).toByteArray(Charsets.UTF_8))
                i += n
            }
        }
        val bytes = out.toByteArray()
        return try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPLACE)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPLACE)
            decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        } catch (_: Exception) {
            String(bytes, Charsets.UTF_8)
        }
    }
}

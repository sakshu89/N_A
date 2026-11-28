package ai.antigem.A_N.language

import java.util.Locale

/**
 * The ten Hindi-like (Indo-Aryan) languages the companion understands and
 * speaks, plus Hinglish. Everything is matched by BCP-47 tag so Android's
 * own speech recogniser and TTS do the real work.
 */
object IndianLanguages {

    data class Lang(val tag: String, val name: String, val ttsTag: String)

    val HINGLISH = Lang("hi-IN", "Hinglish", "en-GB") // Jarvis-style profile
    val HINDI = Lang("hi-IN", "हिन्दी", "hi-IN")
    val URDU = Lang("ur-IN", "اردو", "ur-IN")
    val PUNJABI = Lang("pa-IN", "ਪੰਜਾਬੀ", "pa-IN")
    val GUJARATI = Lang("gu-IN", "ગુજરાતી", "gu-IN")
    val MARATHI = Lang("mr-IN", "मराठी", "mr-IN")
    val BENGALI = Lang("bn-IN", "বাংলা", "bn-IN")
    val ODIA = Lang("or-IN", "ଓଡ଼ିଆ", "or-IN")
    val ASSAMESE = Lang("as-IN", "অসমীয়া", "as-IN")
    val NEPALI = Lang("ne-IN", "नेपाली", "ne-IN")
    val KONKANI = Lang("kok-IN", "कोंकणी", "kok-IN")

    val ALL = listOf(
        HINDI, URDU, PUNJABI, GUJARATI, MARATHI, BENGALI, ODIA, ASSAMESE, NEPALI, KONKANI, HINGLISH
    )

    /** Never hard-code a single language: use the tag STT actually heard. */
    fun fromTag(tag: String?): Lang {
        if (tag.isNullOrBlank()) return HINDI
        val base = tag.replace('_', '-').lowercase(Locale.ROOT)
        return ALL.firstOrNull { it.tag.lowercase(Locale.ROOT) == base || base.startsWith(it.tag.substringBefore('-')) }
            ?: HINDI
    }

    /**
     * Hinglish = Latin-script speech carrying Hindi words ("kya kar rahe ho").
     * We reply in the same mixed style rather than translating literally.
     */
    fun isHinglish(text: String): Boolean {
        val latin = text.count { it in 'a'..'z' || it in 'A'..'Z' }
        val devanagari = text.count { it in '\u0900'..'\u097F' }
        if (latin < 4 || devanagari > 0) return false
        val markers = listOf(
            "kya", "kaise", "kar", "rahe", "ho", "hai", "nahi", "haan", "theek", "acha",
            "please", "do", "de", "mujhe", "aap", "tum", "sab", "chalo", "wala", "gar"
        )
        val lower = text.lowercase(Locale.ROOT)
        return markers.count { lower.contains(it) } >= 2
    }

    /** Reply language mirrors the user; Hinglish keeps its mixed identity. */
    fun replyLanguage(text: String, sttTag: String?): Lang =
        if (isHinglish(text)) HINGLISH else fromTag(sttTag)

    /** Prompt the boss to answer in the same language without code switching. */
    fun replyInstruction(lang: Lang): String = when (lang) {
        HINGLISH -> "Answer in natural Hinglish — conversational Hindi written with English words, like a friend. Keep it short."
        else -> "Answer only in ${lang.name}. Use simple, natural, everyday words. Keep it short."
    }
}

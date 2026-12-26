package com.mpscpyq.app.domain

import java.security.MessageDigest
import java.text.Normalizer

object ContentHasher {
    /**
     * Generates a stable SHA-256 fingerprint for deduplication across Marathi and English text.
     * Preserves Devanagari characters and mathematical symbols while collapsing whitespace/case.
     */
    fun computeQuestionHash(
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String
    ): String {
        val normalized = listOf(questionText, optionA, optionB, optionC, optionD)
            .joinToString("|") { normalizeForHash(it) }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun normalizeForHash(input: String): String {
        return Normalizer.normalize(input, Normalizer.Form.NFC)
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}

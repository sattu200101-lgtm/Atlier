package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.math.min

object SecurityUtils {
    private const val ITERATIONS = 12000
    private const val KEY_LENGTH = 256

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
    private fun String.hexToBytes(): ByteArray =
        chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.toHex()
    }

    fun hashPassword(password: String, saltHex: String): String {
        val salt = saltHex.hexToBytes()
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return hash.toHex()
    }

    fun verifyPassword(password: String, saltHex: String, expectedHash: String): Boolean {
        val actual = hashPassword(password, saltHex)
        return MessageDigest.isEqual(actual.toByteArray(), expectedHash.toByteArray())
    }

    fun generateTokenizedPaymentRef(provider: String): String {
        val shortId = UUID.randomUUID().toString().replace("-", "").take(12).uppercase(Locale.US)
        return "tok_${provider.lowercase(Locale.US)}_$shortId"
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.contains("@") && trimmed.contains(".") && trimmed.length >= 5
    }

    fun isValidPhone(phone: String): Boolean {
        val digits = phone.count { it.isDigit() }
        return digits in 7..15
    }
}

object FormatUtils {
    fun formatPrice(cents: Long): String {
        val dollars = cents / 100.0
        val fmt = NumberFormat.getCurrencyInstance(Locale.US)
        return fmt.format(dollars)
    }

    fun discountPercent(priceCents: Long, originalCents: Long): Int {
        if (originalCents <= priceCents || originalCents <= 0L) return 0
        return (((originalCents - priceCents) * 100.0) / originalCents).toInt()
    }

    fun formatDate(epochMs: Long): String {
        return SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(epochMs))
    }

    fun formatDateTime(epochMs: Long): String {
        return SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.US).format(Date(epochMs))
    }
}

object SearchMatcher {
    /**
     * Computes a relevance score (>= 0) for typo-tolerant search across title, brand, sku, and category.
     * Returns -1 if not a meaningful match.
     */
    fun scoreMatch(query: String, vararg fields: String): Int {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return 100
        val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
        var totalScore = 0
        val combined = fields.joinToString(" ").lowercase(Locale.US)

        if (combined.contains(q)) {
            totalScore += 120
        }

        for (token in tokens) {
            var tokenScore = -1
            for (field in fields) {
                val f = field.lowercase(Locale.US)
                if (f.startsWith(token)) {
                    tokenScore = maxOf(tokenScore, 80)
                } else if (f.contains(token)) {
                    tokenScore = maxOf(tokenScore, 60)
                } else {
                    val words = f.split(Regex("[\\s\\-_]+"))
                    for (w in words) {
                        if (w.length >= 3 && token.length >= 3) {
                            val dist = levenshtein(token, w)
                            val threshold = if (token.length <= 4) 1 else 2
                            if (dist <= threshold) {
                                tokenScore = maxOf(tokenScore, 40 - dist * 10)
                            }
                        }
                    }
                }
            }
            if (tokenScore < 0) return -1
            totalScore += tokenScore
        }
        return totalScore
    }

    private fun levenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (kotlin.math.abs(m - n) > 3) return 99
        val dp = IntArray(n + 1) { it }
        for (i in 1..m) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..n) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[n]
    }
}

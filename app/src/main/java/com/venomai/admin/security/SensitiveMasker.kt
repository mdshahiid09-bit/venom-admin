package com.venomai.admin.security

object SensitiveMasker {
    fun maskEmail(raw: String): String {
        val clean = raw.trim()
        val at = clean.indexOf('@')
        if (at <= 1 || at == clean.lastIndex) {
            return if (clean.isBlank()) "N/A" else "***"
        }
        val local = clean.substring(0, at)
        val domain = clean.substring(at)
        val visible = local.take(2)
        return "$visible****$domain"
    }

    fun maskSecret(raw: String): String {
        val clean = raw.trim()
        if (clean.length <= 6) return if (clean.isBlank()) "N/A" else "******"
        return "${clean.take(3)}****${clean.takeLast(3)}"
    }

    fun maskUtr(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.length < 6) return if (raw.isBlank()) "N/A" else "******"
        return "${digits.take(2)}******${digits.takeLast(4)}"
    }
}

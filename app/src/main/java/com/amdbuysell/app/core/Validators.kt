package com.amdbuysell.app.core

/** Pure functions, unit-tested in app/src/test. */
object Validators {
    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(v: String) = emailRegex.matches(v.trim())
    fun isValidPassword(v: String) = v.length >= 8 && v.any { it.isDigit() } && v.any { it.isLetter() }

    /** Indian mobile: 10 digits starting 6-9, optional +91 / 0 prefix. */
    fun normalizeIndianPhone(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        val ten = when {
            digits.length == 10 -> digits
            digits.length == 12 && digits.startsWith("91") -> digits.drop(2)
            digits.length == 11 && digits.startsWith("0") -> digits.drop(1)
            else -> return null
        }
        return if (ten[0] in '6'..'9') "+91$ten" else null
    }

    fun titleError(v: String): String? = when {
        v.trim().length < Limits.TITLE_MIN -> "Title must be at least ${Limits.TITLE_MIN} characters"
        v.trim().length > Limits.TITLE_MAX -> "Title can be at most ${Limits.TITLE_MAX} characters"
        else -> null
    }

    fun descriptionError(v: String): String? = when {
        v.trim().length < Limits.DESC_MIN -> "Describe your item in at least ${Limits.DESC_MIN} characters"
        v.trim().length > Limits.DESC_MAX -> "Description can be at most ${Limits.DESC_MAX} characters"
        else -> null
    }

    fun priceError(v: String): String? {
        val p = v.toLongOrNull() ?: return "Enter a valid price"
        return if (p < 0 || p > Limits.MAX_PRICE) "Price out of range" else null
    }

    /** Lower-cased unique tokens used for Firestore array-contains keyword search. */
    fun searchTokens(title: String): List<String> =
        title.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }.distinct().take(20)
}

fun Long.toRupees(): String {
    val s = this.toString()
    if (s.length <= 3) return "₹ $s"
    val last3 = s.takeLast(3)
    val rest = s.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
    return "₹ $rest,$last3" // Indian digit grouping: 12,34,567
}

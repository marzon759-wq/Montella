package com.dramix.app.core.util

object Validators {
    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val USERNAME = Regex("^[a-z0-9_.]{3,24}$")

    fun isEmail(s: String) = EMAIL.matches(s.trim())
    fun isUsername(s: String) = USERNAME.matches(s)
    /** Lower-cases, transliterates Turkish/accented letters (ş→s, ı→i, é→e) and drops anything else. */
    fun normalizeUsername(s: String): String {
        val turkish = s.trim()
            .replace('ı', 'i').replace('İ', 'i').replace('ş', 's').replace('Ş', 's')
            .replace('ğ', 'g').replace('Ğ', 'g').replace('ç', 'c').replace('Ç', 'c')
            .replace('ö', 'o').replace('Ö', 'o').replace('ü', 'u').replace('Ü', 'u')
            .lowercase(java.util.Locale.ROOT)
        val ascii = java.text.Normalizer.normalize(turkish, java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
        return ascii.filter { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '.' }.take(24)
    }

    /** At least 8 chars, one letter and one digit. */
    fun isStrongPassword(s: String) = s.length >= 8 && s.any { it.isLetter() } && s.any { it.isDigit() }

    fun isSeriesTitle(s: String) = s.trim().length in 2..80
    fun isEpisodeTitle(s: String) = s.trim().length in 1..80
}

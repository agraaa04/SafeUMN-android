package org.umn.projectuts.util

object Validators {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(value: String): Boolean = EMAIL_REGEX.matches(value.trim())

    fun isDigitsOnly(value: String): Boolean = value.all { it.isDigit() }

    /** Hanya meloloskan angka (dipakai untuk field numerik) dan membatasi panjang. */
    fun filterDigits(value: String, maxLength: Int): String =
        value.filter { it.isDigit() }.take(maxLength)

    fun isUmnAccount(email: String): Boolean = email.trim().lowercase().endsWith("umn.ac.id")

    /** Email yang boleh membuat akun: mahasiswa (@student.umn.ac.id) atau dosen (@lecturer.umn.ac.id / @umn.ac.id). */
    fun isAllowedSignupEmail(email: String): Boolean {
        val e = email.trim().lowercase()
        return e.endsWith("@student.umn.ac.id") || e.endsWith("@lecturer.umn.ac.id") || e.endsWith("@umn.ac.id")
    }
}

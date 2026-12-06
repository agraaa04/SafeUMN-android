package org.umn.projectuts.viewmodel

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.exception.AuthWeakPasswordException
import io.github.jan.supabase.exceptions.HttpRequestException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.umn.projectuts.data.AuthRepository
import org.umn.projectuts.util.Validators
import java.io.IOException

private const val TAG = "SafeUMN-Register"
private const val MIN_PASSWORD = 6

class RegisterViewModel : ViewModel() {
    private val authRepository = AuthRepository()

    var name by mutableStateOf("")
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var confirm by mutableStateOf("")
    var passwordVisible by mutableStateOf(false)
    var isLoading by mutableStateOf(false)
        private set
    var submitted by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    val nameError: String?
        get() = if (submitted && name.isBlank()) "Nama wajib diisi" else null

    val emailError: String?
        get() = when {
            email.isBlank() -> if (submitted) "Email wajib diisi" else null
            !submitted && !email.contains("@") -> null
            !Validators.isValidEmail(email) -> "Format email tidak valid"
            !Validators.isAllowedSignupEmail(email) ->
                "Gunakan email @student.umn.ac.id atau @lecturer.umn.ac.id"
            else -> null
        }

    val passwordError: String?
        get() = when {
            password.isEmpty() -> if (submitted) "Password wajib diisi" else null
            password.length < MIN_PASSWORD -> "Password minimal $MIN_PASSWORD karakter"
            else -> null
        }

    val confirmError: String?
        get() = when {
            confirm.isEmpty() -> if (submitted) "Konfirmasi password wajib diisi" else null
            confirm != password -> "Password tidak sama"
            else -> null
        }

    /**
     * Membuat akun. Bila berhasil, [onRegistered] dipanggil dengan email dan pesan
     * untuk ditampilkan di layar login, lalu pengguna login memakai email tersebut.
     */
    fun register(onRegistered: (email: String, message: String) -> Unit) {
        if (isLoading) return
        submitted = true
        error = null
        if (nameError != null || emailError != null || passwordError != null || confirmError != null) return

        val regEmail = email.trim().lowercase()
        viewModelScope.launch {
            isLoading = true
            try {
                val created = authRepository.signUp(name, regEmail, password)
                if (!created) {
                    error = "Email ini sudah terdaftar. Silakan login."
                    return@launch
                }
                val message = if (authRepository.hasSession()) {
                    // Akun aktif langsung; keluar dulu supaya pengguna login dengan emailnya.
                    authRepository.signOut()
                    "Akun berhasil dibuat. Silakan login dengan $regEmail."
                } else {
                    "Akun berhasil dibuat. Cek email $regEmail untuk konfirmasi, lalu login."
                }
                onRegistered(regEmail, message)
                reset()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Sign up gagal: ${e::class.simpleName}")
                error = e.toRegisterMessage()
            } finally {
                isLoading = false
            }
        }
    }

    fun reset() {
        name = ""
        email = ""
        password = ""
        confirm = ""
        passwordVisible = false
        submitted = false
        error = null
    }
}

private fun Exception.toRegisterMessage(): String = when (this) {
    is HttpRequestException, is IOException -> "Tidak ada koneksi. Coba lagi."
    is AuthWeakPasswordException -> "Password terlalu lemah. Gunakan minimal $MIN_PASSWORD karakter."
    is AuthRestException -> when (errorCode) {
        AuthErrorCode.UserAlreadyExists, AuthErrorCode.EmailExists ->
            "Email ini sudah terdaftar. Silakan login."
        AuthErrorCode.WeakPassword -> "Password terlalu lemah. Gunakan minimal $MIN_PASSWORD karakter."
        AuthErrorCode.EmailAddressInvalid -> "Alamat email tidak valid."
        AuthErrorCode.OverRequestRateLimit, AuthErrorCode.OverEmailSendRateLimit ->
            "Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi."
        AuthErrorCode.SignupDisabled, AuthErrorCode.EmailProviderDisabled ->
            "Pendaftaran dimatikan di Supabase."
        else -> "Pendaftaran ditolak server. Periksa data Anda."
    }
    else -> "Pendaftaran gagal. Coba lagi."
}

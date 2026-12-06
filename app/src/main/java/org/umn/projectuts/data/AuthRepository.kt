package org.umn.projectuts.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.umn.projectuts.data.remote.SupabaseConfig

class AuthRepository {

    private val auth = SupabaseConfig.client.auth

    suspend fun signIn(email: String, password: String) {
        auth.signInWith(Email) {
            this.email = email.trim().lowercase()
            this.password = password
        }
    }

    /**
     * Membuat akun baru di Supabase Auth.
     * Baris di tbl_users dibuat otomatis oleh trigger on_auth_user_created di database.
     * Mengembalikan false bila email sudah terdaftar (Supabase menyamarkan hal ini
     * saat "Confirm email" aktif dengan mengembalikan user tanpa identity).
     */
    suspend fun signUp(name: String, email: String, password: String): Boolean {
        val user = auth.signUpWith(Email) {
            this.email = email.trim().lowercase()
            this.password = password
            data = buildJsonObject { put("name", name.trim()) }
        }
        return user == null || !user.identities.isNullOrEmpty()
    }

    /** true bila Supabase langsung membuat sesi (opsi "Confirm email" dimatikan). */
    fun hasSession(): Boolean = auth.currentSessionOrNull() != null

    suspend fun signOut() {
        auth.signOut()
    }
}

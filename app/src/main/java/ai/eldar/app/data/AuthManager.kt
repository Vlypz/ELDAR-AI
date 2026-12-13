package ai.eldar.app.data

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await

data class FirebaseConfig(
    val apiKey: String = "",
    val appId: String = "",
    val projectId: String = "",
    val webClientId: String = ""
) {
    fun isReady(): Boolean =
        apiKey.isNotBlank() && appId.isNotBlank() && projectId.isNotBlank() && webClientId.isNotBlank()
}

object AuthManager {
    private fun auth(context: Context, config: FirebaseConfig): FirebaseAuth {
        require(config.isReady()) {
            "Konfigurasi Firebase belum lengkap. Isi API key, App ID, Project ID, dan Web Client ID di Settings."
        }
        val app = FirebaseApp.getApps(context).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
            ?: FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApiKey(config.apiKey.trim())
                    .setApplicationId(config.appId.trim())
                    .setProjectId(config.projectId.trim())
                    .build()
            )
            ?: throw IllegalStateException("Firebase gagal diinisialisasi.")
        return FirebaseAuth.getInstance(app)
    }

    suspend fun registerEmail(context: Context, config: FirebaseConfig, email: String, password: String): FirebaseUser {
        require(email.contains("@")) { "Masukkan alamat email yang valid." }
        require(password.length >= 6) { "Kata sandi minimal 6 karakter." }
        return auth(context, config).createUserWithEmailAndPassword(email.trim(), password).await().user
            ?: throw IllegalStateException("Pendaftaran berhasil tetapi akun tidak ditemukan.")
    }

    suspend fun signInEmail(context: Context, config: FirebaseConfig, email: String, password: String): FirebaseUser {
        require(email.contains("@")) { "Masukkan alamat email yang valid." }
        require(password.isNotBlank()) { "Masukkan kata sandi." }
        return auth(context, config).signInWithEmailAndPassword(email.trim(), password).await().user
            ?: throw IllegalStateException("Login berhasil tetapi akun tidak ditemukan.")
    }

    suspend fun signInGoogle(context: Context, config: FirebaseConfig): FirebaseUser {
        require(config.isReady()) { "Lengkapi konfigurasi Firebase dan OAuth Web Client ID terlebih dahulu." }
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(config.webClientId.trim())
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = CredentialManager.create(context).getCredential(context, request)
        val credential = result.credential as? CustomCredential
            ?: throw IllegalStateException("Google tidak mengembalikan kredensial yang sesuai.")
        if (credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw IllegalStateException("Jenis kredensial Google tidak dikenali.")
        }
        val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
        return auth(context, config)
            .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
            .await().user ?: throw IllegalStateException("Login Google tidak menghasilkan akun.")
    }

    suspend fun sendPasswordReset(context: Context, config: FirebaseConfig, email: String) {
        require(email.contains("@")) { "Masukkan alamat email yang valid." }
        auth(context, config).sendPasswordResetEmail(email.trim()).await()
    }

    fun currentUser(context: Context, config: FirebaseConfig): FirebaseUser? =
        runCatching { auth(context, config).currentUser }.getOrNull()

    fun signOut(context: Context, config: FirebaseConfig) {
        runCatching { auth(context, config).signOut() }
    }
}

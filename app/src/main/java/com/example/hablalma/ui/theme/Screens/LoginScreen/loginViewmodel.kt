package com.example.hablalma.ui.theme.Screens.LoginScreen

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hablalma.Datos.UserRepository
import com.example.hablalma.Models.Usuario
import com.example.hablalma.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {

    private val userRepository = UserRepository()
    private val auth = FirebaseAuth.getInstance()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _loginSuccess = MutableStateFlow(false)
    val loginSuccess = _loginSuccess.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val _usuarioLog = MutableStateFlow<Usuario?>(null)
    val usuarioLog = _usuarioLog.asStateFlow()

    private val _googleToastMessage = MutableStateFlow<String?>(null)
    val googleToastMessage = _googleToastMessage.asStateFlow()

    val isUserLoggedIn: Boolean
        get() = auth.currentUser != null

    fun loginWithEmail(email: String, password: String) {
        if (_isLoading.value) return

        if (email.isBlank() || password.isEmpty()) {
            _errorMessage.value = "Introduce el correo y la contraseña."
            return
        }

        prepareRequest()

        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    getUserLoginRol(task.result.user, crearSiFalta = true)
                } else {
                    finishRequest(false, task.exception)
                }
            }
    }

    fun registerWithEmail(email: String, password: String, nombre: String) {
        if (_isLoading.value) return

        if (nombre.isBlank() || email.isBlank() || password.length < 6) {
            _errorMessage.value =
                "Introduce tu nombre, tu correo y una contraseña de al menos 6 caracteres."
            return
        }

        prepareRequest()

        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    getUserLoginRol(
                        task.result.user,
                        crearSiFalta = true,
                        nombre = nombre
                    )
                } else {
                    finishRequest(false, task.exception)
                }
            }
    }

    fun launchGoogle(context: Context, isRegistering: Boolean, nombre: String = "") {
        if (_isLoading.value) return

        if (isRegistering && nombre.isBlank()) {
            _errorMessage.value = "Escribe el nombre que quieres usar en Hablalma."
            return
        }

        prepareRequest()

        viewModelScope.launch {
            try {
                val googleClientId = context.getString(R.string.default_web_client_id)
                val credentialManager = CredentialManager.create(context)

                val googleOption = if (isRegistering) {
                    GetSignInWithGoogleOption.Builder(googleClientId).build()
                } else {
                    GetGoogleIdOption.Builder()
                        .setServerClientId(googleClientId)
                        .setFilterByAuthorizedAccounts(false)
                        .setAutoSelectEnabled(false)
                        .build()
                }

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleOption)
                    .build()

                val result = credentialManager.getCredential(context, request)
                val credential = GoogleIdTokenCredential.createFrom(result.credential.data)

                loginWithGoogle(credential.idToken, isRegistering, nombre)
            } catch (_: GetCredentialCancellationException) {
                _googleToastMessage.value = "Se canceló el acceso con Google."
                _isLoading.value = false
            } catch (error: GetCredentialException) {
                Log.e("LoginViewModel", "Error al seleccionar la cuenta de Google", error)
                _googleToastMessage.value = "No se pudo seleccionar la cuenta de Google."
                _isLoading.value = false
            } catch (error: GoogleIdTokenParsingException) {
                Log.e("LoginViewModel", "Error al leer el token de Google", error)
                _googleToastMessage.value = "La respuesta de Google no es válida."
                _isLoading.value = false
            } catch (error: CancellationException) {
                _isLoading.value = false
                throw error
            } catch (error: Exception) {
                Log.e("LoginViewModel", "Error en el acceso con Google", error)
                _googleToastMessage.value = "No se pudo continuar con Google."
                _isLoading.value = false
            }
        }
    }

    private fun loginWithGoogle(idToken: String, isRegistering: Boolean, nombre: String) {
        if (idToken.isBlank()) {
            finishRequest(false, IllegalStateException("Google no devolvió un token válido."))
            return
        }

        val credential = GoogleAuthProvider.getCredential(idToken, null)

        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    getUserLoginRol(
                        task.result.user,
                        crearSiFalta = isRegistering,
                        nombre = nombre
                    )
                } else {
                    finishRequest(false, task.exception)
                }
            }
    }

    private fun getUserLoginRol(
        usuarioFirebase: FirebaseUser?,
        crearSiFalta: Boolean,
        nombre: String = ""
    ) {
        if (usuarioFirebase == null) {
            finishRequest(false, IllegalStateException("No se pudo identificar al usuario."))
            return
        }

        val nuevoUsuario = Usuario(
            uid = usuarioFirebase.uid,
            rol = 0,
            nombre = nombre.trim()
        )
        val consulta = userRepository.login(nuevoUsuario)

        consulta.addOnSuccessListener { resultado ->
            val documento = resultado.documents.firstOrNull()

            if (resultado.documents.size > 1) {
                finishRequest(false, IllegalStateException("La cuenta tiene perfiles duplicados."))
            } else if (documento != null) {
                val rol = when (documento.get("rol")) {
                    0L -> 0
                    1L -> 1
                    else -> null
                }

                if (rol == null) {
                    finishRequest(false, IllegalStateException("El perfil tiene un rol inválido."))
                } else {
                    _usuarioLog.value = Usuario(
                        uid = usuarioFirebase.uid,
                        rol = rol,
                        nombre = documento.getString("nombre").orEmpty()
                    )
                    finishRequest(true, null)
                }
            } else if (crearSiFalta) {
                userRepository.crear(nuevoUsuario)
                    .addOnSuccessListener {
                        _usuarioLog.value = nuevoUsuario
                        finishRequest(true, null)
                    }
                    .addOnFailureListener { error ->
                        finishRequest(false, error)
                    }
            } else {
                finishRequest(
                    false,
                    IllegalStateException("Esta cuenta aún no tiene perfil. Pulsa Regístrate.")
                )
            }
        }.addOnFailureListener { error ->
            finishRequest(false, error)
        }
    }

    fun consumeGoogleToastMessage() {
        _googleToastMessage.value = null
    }

    fun getCurrentUser(): FirebaseUser? = auth.currentUser

    fun signOut() {
        auth.signOut()
        _loginSuccess.value = false
        _usuarioLog.value = null
        _errorMessage.value = null
        _googleToastMessage.value = null
    }

    private fun prepareRequest() {
        _isLoading.value = true
        _loginSuccess.value = false
        _usuarioLog.value = null
        _errorMessage.value = null
        _googleToastMessage.value = null
    }

    private fun finishRequest(success: Boolean, exception: Exception?) {
        if (!success) {
            auth.signOut()
            _usuarioLog.value = null
            _errorMessage.value = exception?.message
                ?: "No se pudo completar la operación."
        }

        _loginSuccess.value = success
        _isLoading.value = false
    }
}
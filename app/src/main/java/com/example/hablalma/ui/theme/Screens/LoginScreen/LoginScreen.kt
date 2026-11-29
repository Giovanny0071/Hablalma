package com.example.hablalma.ui.theme.Login

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.hablalma.Helpers.Colores
import com.example.hablalma.ui.theme.Screens.LoginScreen.LoginViewModel



@Composable
fun LoginScreen(
    navController: NavHostController,
    loginViewModel: LoginViewModel = LoginViewModel()
) {
    val context = LocalContext.current

    val isLoading by loginViewModel.isLoading.collectAsStateWithLifecycle()
    val loginSuccess by loginViewModel.loginSuccess.collectAsStateWithLifecycle()
    val errorMessage by loginViewModel.errorMessage.collectAsStateWithLifecycle()
    val googleToastMessage by loginViewModel.googleToastMessage.collectAsStateWithLifecycle()
    val usuarioLog by loginViewModel.usuarioLog.collectAsStateWithLifecycle()

    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var enRegistro by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(loginSuccess, usuarioLog) {
        val usuario = usuarioLog

        if (loginSuccess && usuario != null) {
            if (enRegistro) {
                loginViewModel.signOut()
                enRegistro = false
                nombre = ""
                contrasena = ""

                Toast.makeText(
                    context,
                    "Registro correcto. Ya puedes iniciar sesión.",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                val destino = if (usuario.rol == 1) "admin" else "inicio"

                navController.navigate(destino) {
                    popUpTo("login") { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    LaunchedEffect(googleToastMessage) {
        googleToastMessage?.let { mensaje ->
            Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
            loginViewModel.consumeGoogleToastMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Lavanda)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Hablalma",
            color = Colores.MoradoOscuro,
            style = MaterialTheme.typography.headlineLarge
        )

        Text(
            text = if (enRegistro) "Crea tu cuenta" else "Inicia sesión",
            color = Colores.MoradoOscuro,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(8.dp))

        if (enRegistro) {
            SeccionNombre(
                nombre = nombre,
                onNombreChange = { nombre = it }
            )
        }

        SeccionCorreo(
            correo = correo,
            onCorreoChange = { correo = it }
        )

        SeccionContrasena(
            contrasena = contrasena,
            onContrasenaChange = { contrasena = it }
        )

        if (!enRegistro) {
            TextButton(
                onClick = {},
                enabled = false,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("¿Has olvidado tu contraseña?")
            }
        }

        Button(
            onClick = {
                if (enRegistro) {
                    loginViewModel.registerWithEmail(
                        correo.trim(),
                        contrasena,
                        nombre.trim()
                    )
                } else {
                    loginViewModel.loginWithEmail(correo.trim(), contrasena)
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Colores.MoradoOscuro,
                contentColor = Color.White
            )
        ) {
            Text(if (enRegistro) "Crear cuenta" else "Iniciar sesión")
        }

        OutlinedButton(
            onClick = {
                loginViewModel.launchGoogle(context, enRegistro, nombre.trim())
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor =  Colores.MoradoOscuro
            )
        ) {
            Text(if (enRegistro) "Registrarme con Google" else "Entrar con Google")
        }

        TextButton(
            onClick = {
                enRegistro = !enRegistro
                contrasena = ""
            },
            enabled = !isLoading,
            colors = ButtonDefaults.textButtonColors(
                contentColor =  Colores.MoradoOscuro
            )
        ) {
            Text(
                if (enRegistro) "¿Ya tienes cuenta? Inicia sesión"
                else "¿No tienes cuenta? Regístrate"
            )
        }

        if (isLoading) {
            CircularProgressIndicator(color =  Colores.MoradoOscuro)
        }

        errorMessage?.let { mensaje ->
            Text(
                text = mensaje,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun SeccionNombre(
    nombre: String,
    onNombreChange: (String) -> Unit
) {
    TextField(
        value = nombre,
        onValueChange = onNombreChange,
        label = { Text("Nombre") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SeccionCorreo(
    correo: String,
    onCorreoChange: (String) -> Unit
) {
    TextField(
        value = correo,
        onValueChange = onCorreoChange,
        label = { Text("Correo electrónico") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SeccionContrasena(
    contrasena: String,
    onContrasenaChange: (String) -> Unit
) {
    TextField(
        value = contrasena,
        onValueChange = onContrasenaChange,
        label = { Text("Contraseña") },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}
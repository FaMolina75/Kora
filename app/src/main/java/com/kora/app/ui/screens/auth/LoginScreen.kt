package com.kora.app.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.kora.app.ui.navigation.Home
import com.kora.app.ui.navigation.Login
import com.kora.app.ui.navigation.Register
import com.kora.app.ui.theme.AppleBlue
import com.kora.app.ui.theme.AppleGrayInput
import com.kora.app.ui.theme.AppleRed
import com.kora.app.ui.theme.AppleTextBlack
import com.kora.app.viewmodel.AuthUiState
import com.kora.app.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(navController: NavController, viewModel: AuthViewModel = hiltViewModel()) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    var showResetDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState) {
        when (uiState) {
            is AuthUiState.Success -> {
                navController.navigate(Home) {
                    popUpTo(Login) { inclusive = true }
                }
            }
            is AuthUiState.ResetSent -> {
                showResetDialog = false
                snackbarHostState.showSnackbar("Correo de recuperación enviado")
                viewModel.clearState()
            }
            else -> {}
        }
    }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))
            
            Text(
                text = "Bienvenido",
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                color = AppleTextBlack,
                modifier = Modifier.align(Alignment.Start)
            )
            
            Text(
                text = "Inicia sesión para continuar en Kora",
                fontSize = 17.sp,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.Start).padding(top = 4.dp)
            )
            
            Spacer(modifier = Modifier.height(48.dp))

            // Campo Email
            TextField(
                value = email,
                onValueChange = { 
                    email = it
                    errorMessage = null 
                },
                placeholder = { Text("Correo electrónico") },
                leadingIcon = { Icon(Icons.Outlined.Email, null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = AppleGrayInput,
                    unfocusedContainerColor = AppleGrayInput,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            // Campo Contraseña
            TextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text("Contraseña") },
                leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            contentDescription = null
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = AppleGrayInput,
                    unfocusedContainerColor = AppleGrayInput,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true
            )

            // Mostrar errores
            val currentError = errorMessage ?: (uiState as? AuthUiState.Error)?.message
            currentError?.let {
                Text(
                    text = it,
                    color = AppleRed,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 8.dp).align(Alignment.Start)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { 
                    val emailLower = email.trim().lowercase()
                    // Si el correo es del TecNM pero NO de Toluca, avisamos al alumno
                    if (emailLower.endsWith("@tecnm.mx") && !emailLower.endsWith("@toluca.tecnm.mx")) {
                        errorMessage = "Alumnos deben usar @toluca.tecnm.mx"
                    } else if (emailLower.contains("@") && emailLower.contains(".")) {
                        viewModel.login(emailLower, password)
                    } else {
                        errorMessage = "Ingresa un correo válido"
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppleTextBlack),
                enabled = uiState !is AuthUiState.Loading
            ) {
                if (uiState is AuthUiState.Loading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Iniciar sesión", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // BOTÓN OLVIDÉ MI CONTRASEÑA
            TextButton(onClick = { 
                resetEmail = email.trim()
                showResetDialog = true 
            }) {
                Text("¿Olvidaste tu contraseña?", color = AppleBlue, fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 32.dp)) {
                Text("¿No tienes una cuenta? ", color = Color.Gray)
                TextButton(onClick = { navController.navigate(Register) }) {
                    Text("Regístrate", color = AppleTextBlack, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // DIÁLOGO DE RECUPERACIÓN
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Recuperar acceso", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Te enviaremos un enlace para restablecer tu contraseña.", fontSize = 14.sp, color = Color.Gray)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        placeholder = { Text("Tu correo electrónico") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { if (resetEmail.isNotBlank()) viewModel.resetPassword(resetEmail.trim().lowercase()) },
                    colors = ButtonDefaults.buttonColors(containerColor = AppleTextBlack)
                ) {
                    Text("Enviar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancelar", color = Color.Gray) }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

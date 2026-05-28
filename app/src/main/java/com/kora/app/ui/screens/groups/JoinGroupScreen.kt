package com.kora.app.ui.screens.groups

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.kora.app.ui.navigation.QrScanner
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.GruposViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinGroupScreen(
    navController: NavController,
    viewModel: GruposViewModel = hiltViewModel()
) {
    var codigo by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // TAREA 2-PASO 3: Recibir el código desde QrScannerScreen
    val scannedCode = navController.currentBackStackEntry
        ?.savedStateHandle
        ?.get<String>("scanned_code")

    LaunchedEffect(scannedCode) {
        if (scannedCode != null) {
            codigo = scannedCode
            // Limpiamos el valor para que no se repita si volvemos a entrar
            navController.currentBackStackEntry?.savedStateHandle?.remove<String>("scanned_code")
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        containerColor = AppleSystemGray6,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Unirse a un grupo", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = AppleTextBlack)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Ingresa el código del grupo o escanea el código QR proporcionado por tu maestro.",
                textAlign = TextAlign.Center,
                color = Color.Gray,
                fontSize = 15.sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            // TAREA 2-PASO 3: Animación fade-in si el código fue escaneado
            AnimatedVisibility(visible = true, enter = fadeIn()) {
                OutlinedTextField(
                    value = codigo,
                    onValueChange = { if (it.length <= 6) codigo = it.uppercase() },
                    placeholder = { Text("Código de 6 caracteres") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TextStyle(
                        textAlign = TextAlign.Center, 
                        fontSize = 18.sp, 
                        fontWeight = FontWeight.Bold,
                        color = AppleTextBlack
                    ),
                    trailingIcon = {
                        IconButton(onClick = {
                            navController.navigate(QrScanner)
                        }) {
                            Icon(Icons.Default.QrCodeScanner, null, tint = AppleBlue)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppleBlue,
                        unfocusedBorderColor = Color.LightGray,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { 
                    if (codigo.length == 6) {
                        viewModel.unirseAGrupo(codigo)
                        navController.popBackStack()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = codigo.length == 6,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppleTextBlack)
            ) {
                Text("Unirse al grupo", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

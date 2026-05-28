package com.kora.app.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.kora.app.ui.navigation.Profile
import com.kora.app.ui.navigation.Welcome
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val usuario by viewModel.usuarioActual.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showNotifPreview by remember { mutableStateOf(false) }
    
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(showNotifPreview) {
        if (showNotifPreview) {
            delay(3000)
            showNotifPreview = false
        }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        containerColor = AppleSystemGray6,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Ajustes", fontWeight = FontWeight.Bold, color = AppleTextBlack) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = AppleTextBlack)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // --- HEADER DE PERFIL ---
                ProfileHeader(
                    name = usuario?.name ?: "Usuario",
                    email = usuario?.email ?: "Cargando...",
                    role = usuario?.role ?: "",
                    onClick = { navController.navigate(Profile) }
                )

                // --- SECCIÓN CUENTA ---
                Column {
                    SectionTitle("CUENTA")
                    SettingsGroup {
                        SettingsItem(
                            title = "Cambiar Contraseña",
                            icon = Icons.Outlined.Lock,
                            iconColor = Color(0xFF5856D6),
                            onClick = { showPasswordDialog = true }
                        )
                    }
                }

                // --- SECCIÓN NOTIFICACIONES ---
                Column {
                    SectionTitle("NOTIFICACIONES")
                    SettingsGroup {
                        ToggleItem(
                            title = "Mensajes",
                            icon = Icons.Outlined.ChatBubbleOutline,
                            iconColor = AppleBlue,
                            checked = usuario?.notifMensajes ?: true,
                            onCheckedChange = { 
                                viewModel.actualizarNotificaciones(it, usuario?.notifRecursos ?: true)
                                if(it) showNotifPreview = true
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp), 
                            thickness = 0.5.dp, 
                            color = AppleSystemGray4.copy(alpha = 0.5f)
                        )
                        ToggleItem(
                            title = "Recursos",
                            icon = Icons.Outlined.FolderOpen,
                            iconColor = AppleGreen,
                            checked = usuario?.notifRecursos ?: true,
                            onCheckedChange = { 
                                viewModel.actualizarNotificaciones(usuario?.notifMensajes ?: true, it)
                                if(it) showNotifPreview = true
                            }
                        )
                    }
                }

                // --- SECCIÓN INFORMACIÓN & CRÉDITOS ---
                Column {
                    SectionTitle("SOBRE KORA")
                    SettingsGroup {
                        SettingsItem(
                            title = "Creado por CodeMaster",
                            subtitle = "Versión 1.0.0",
                            icon = Icons.Outlined.Code,
                            iconColor = Color(0xFF32ADE6),
                            onClick = { }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp), 
                            thickness = 0.5.dp, 
                            color = AppleSystemGray4.copy(alpha = 0.5f)
                        )
                        SettingsItem(
                            title = "Contacto",
                            subtitle = "codemaster@gmail.com",
                            icon = Icons.Outlined.Email,
                            iconColor = Color(0xFFFF9500),
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:codemaster@gmail.com")
                                    putExtra(Intent.EXTRA_SUBJECT, "Soporte Kora")
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (e: Exception) { }
                            }
                        )
                    }
                }

                // --- BOTÓN CERRAR SESIÓN ---
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLogoutDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null, tint = AppleRed, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cerrar sesión", color = AppleRed, fontWeight = FontWeight.Bold)
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
            }

            // --- NOTIFICACIÓN INTERACTIVA (PREVIEW) ---
            AnimatedVisibility(
                visible = showNotifPreview,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(16.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = AppleBlue, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.NotificationsActive, null, tint = Color.White, modifier = Modifier.padding(6.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Kora Notificaciones", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AppleTextBlack)
                            Text("Las notificaciones están activadas", fontSize = 13.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            onDismiss = { showPasswordDialog = false },
            onConfirm = { actual, nueva -> 
                viewModel.cambiarPassword(actual, nueva)
                showPasswordDialog = false
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.logout()
                    navController.navigate(Welcome) {
                        popUpTo(0) { inclusive = true }
                    }
                }) {
                    Text("Cerrar sesión", color = AppleRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar", color = Color.Gray)
                }
            },
            title = { Text("¿Cerrar sesión?") },
            text = { Text("¿Estás seguro de que quieres salir de tu cuenta?") },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
fun ProfileHeader(name: String, email: String, role: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(60.dp),
                shape = CircleShape,
                color = if (role == "maestro") AppleBlue.copy(alpha = 0.1f) else AppleGreen.copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = name.take(1).uppercase(),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (role == "maestro") AppleBlue else AppleGreen
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AppleTextBlack)
                Text(text = email, color = Color.Gray, fontSize = 14.sp)
                Text(
                    text = if (role == "maestro") "Maestro" else "Alumno",
                    color = if (role == "maestro") AppleBlue else AppleGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.LightGray)
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        color = Color.Gray,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

@Composable
fun SettingsItem(
    title: String, 
    subtitle: String? = null, 
    icon: ImageVector, 
    iconColor: Color = AppleTextBlack,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(32.dp),
            shape = RoundedCornerShape(8.dp),
            color = iconColor.copy(alpha = 0.1f)
        ) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.padding(6.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = AppleTextBlack)
            if (subtitle != null) {
                Text(text = subtitle, fontSize = 13.sp, color = Color.Gray)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.LightGray, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun ToggleItem(
    title: String, 
    icon: ImageVector, 
    iconColor: Color = AppleTextBlack, 
    checked: Boolean, 
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(32.dp),
            shape = RoundedCornerShape(8.dp),
            color = iconColor.copy(alpha = 0.1f)
        ) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.padding(6.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title, 
            fontSize = 16.sp, 
            fontWeight = FontWeight.Medium, 
            modifier = Modifier.weight(1f),
            color = AppleTextBlack
        )
        Switch(
            checked = checked, 
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = AppleGreen
            )
        )
    }
}

@Composable
fun ChangePasswordDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var actual by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cambiar Contraseña", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = actual,
                    onValueChange = { actual = it },
                    label = { Text("Contraseña actual") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nueva,
                    onValueChange = { nueva = it },
                    label = { Text("Nueva contraseña") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmar,
                    onValueChange = { confirmar = it },
                    label = { Text("Confirmar nueva contraseña") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = Color.Red, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nueva != confirmar) {
                        error = "Las contraseñas no coinciden"
                    } else if (nueva.length < 8) {
                        error = "Mínimo 8 caracteres"
                    } else {
                        onConfirm(actual, nueva)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppleTextBlack)
            ) {
                Text("Actualizar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = Color.Gray) }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}

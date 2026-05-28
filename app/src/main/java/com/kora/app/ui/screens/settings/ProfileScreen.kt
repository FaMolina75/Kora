package com.kora.app.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavController, 
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val usuario by viewModel.usuarioActual.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    var isEditing by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    
    var localPhotoUri by remember { mutableStateOf<Uri?>(null) }
    
    // Catalogos
    val carreras = listOf(
        "Ingeniería Electromecánica", "Ingeniería Electrónica", "Ingeniería en Gestión Empresarial",
        "Ingeniería en Logística", "Ingeniería en Sistemas Computacionales",
        "Ingeniería en Tecnologías de la Información y Comunicaciones (TICs)",
        "Ingeniería Industrial", "Ingeniería Mecatrónica", "Ingeniería Química"
    )

    // Edit fields
    var nombre by remember(usuario) { mutableStateOf(usuario?.name ?: "") }
    var materia by remember(usuario) { mutableStateOf(usuario?.materia ?: "") }
    var carrera by remember(usuario) { mutableStateOf(usuario?.carrera ?: "") }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { 
            localPhotoUri = it
            viewModel.subirFotoPerfil(it)
        }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        containerColor = Color(0xFFF2F2F7),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Mi Perfil", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    if (isEditing) {
                        IconButton(onClick = { isEditing = false; nombre = usuario?.name ?: ""; materia = usuario?.materia ?: ""; carrera = usuario?.carrera ?: "" }) {
                            Icon(Icons.Default.Close, null, tint = AppleRed)
                        }
                        IconButton(onClick = { 
                            viewModel.actualizarPerfil(nombre, if(usuario?.role == "maestro") materia else null, if(usuario?.role == "alumno") carrera else null)
                            isEditing = false 
                        }) {
                            Icon(Icons.Default.Check, null, tint = AppleGreen)
                        }
                    } else {
                        TextButton(onClick = { isEditing = true }) {
                            Text("Editar", color = AppleBlue, fontWeight = FontWeight.Bold)
                        }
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
                .verticalScroll(rememberScrollState())
        ) {
            // Header con degradado
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(AppleBlue, AppleBlue.copy(alpha = 0.6f))
                        )
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Foto de perfil
                Box(
                    modifier = Modifier
                        .offset(y = (-60).dp)
                        .size(120.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize().shadow(8.dp, CircleShape),
                        shape = CircleShape,
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(4.dp, Color.White)
                    ) {
                        AsyncImage(
                            model = localPhotoUri ?: usuario?.photoUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                    
                    if (isEditing) {
                        FloatingActionButton(
                            onClick = { launcher.launch("image/*") },
                            modifier = Modifier.size(36.dp),
                            containerColor = AppleBlue,
                            contentColor = Color.White,
                            shape = CircleShape
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Text(
                    text = usuario?.name ?: "Usuario",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.offset(y = (-40).dp)
                )
                Text(
                    text = usuario?.role?.uppercase() ?: "",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppleBlue,
                    modifier = Modifier.offset(y = (-40).dp),
                    letterSpacing = 1.sp
                )

                // Secciones de información
                ProfileSection(title = "INFORMACIÓN PERSONAL") {
                    ProfileFieldPro(
                        label = "Nombre Completo",
                        value = nombre,
                        isEditing = isEditing,
                        onValueChange = { nombre = it },
                        icon = Icons.Outlined.Person
                    )
                    ProfileFieldPro(
                        label = "Correo Institucional",
                        value = usuario?.email ?: "",
                        isEditing = false,
                        icon = Icons.Outlined.Email
                    )
                }

                usuario?.let { user ->
                    if (user.role == "maestro") {
                        ProfileSection(title = "DATOS DOCENTE") {
                            ProfileFieldPro(
                                label = "Materia",
                                value = materia,
                                isEditing = isEditing,
                                onValueChange = { materia = it },
                                icon = Icons.AutoMirrored.Outlined.MenuBook
                            )
                            ProfileFieldPro(
                                label = "Número de Empleado",
                                value = user.numEmpleado,
                                isEditing = false,
                                icon = Icons.Outlined.Badge,
                                helperText = "Dato único e inmutable"
                            )
                        }
                    } else {
                        ProfileSection(title = "DATOS ACADÉMICOS") {
                            if (isEditing) {
                                var expanded by remember { mutableStateOf(false) }
                                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                    Text("Carrera", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                    Spacer(Modifier.height(8.dp))
                                    ExposedDropdownMenuBox(
                                        expanded = expanded,
                                        onExpandedChange = { expanded = it }
                                    ) {
                                        OutlinedTextField(
                                            value = carrera,
                                            onValueChange = {},
                                            readOnly = true,
                                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable, true),
                                            shape = RoundedCornerShape(12.dp),
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AppleBlue)
                                        )
                                        ExposedDropdownMenu(
                                            expanded = expanded,
                                            onDismissRequest = { expanded = false }
                                        ) {
                                            carreras.forEach { c ->
                                                DropdownMenuItem(
                                                    text = { Text(c) },
                                                    onClick = { carrera = c; expanded = false }
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                ProfileFieldPro(
                                    label = "Carrera",
                                    value = user.carrera,
                                    isEditing = false,
                                    icon = Icons.Outlined.AccountBalance
                                )
                            }
                            
                            ProfileFieldPro(
                                label = "Semestre",
                                value = "${user.semestre}° Semestre",
                                isEditing = false,
                                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                                helperText = "Se actualiza automáticamente cada 6 meses"
                            )
                            
                            ProfileFieldPro(
                                label = "Número de Control",
                                value = user.numControl,
                                isEditing = false,
                                icon = Icons.Outlined.Fingerprint,
                                helperText = "Identificador único"
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
fun ProfileSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray,
            modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
            letterSpacing = 1.sp
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
fun ProfileFieldPro(
    label: String,
    value: String,
    isEditing: Boolean,
    onValueChange: (String) -> Unit = {},
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    helperText: String? = null
) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
        Spacer(modifier = Modifier.height(8.dp))
        if (isEditing) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                leadingIcon = { Icon(icon, null, tint = AppleBlue, modifier = Modifier.size(20.dp)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppleBlue,
                    unfocusedBorderColor = AppleSystemGray4
                ),
                singleLine = true
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = AppleBlue.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(text = value, fontSize = 16.sp, color = AppleTextBlack, fontWeight = FontWeight.Medium)
                    if (helperText != null) {
                        Text(text = helperText, fontSize = 10.sp, color = Color.LightGray)
                    }
                }
            }
        }
    }
}

package com.kora.app.ui.screens.auth

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kora.app.ui.navigation.Home
import com.kora.app.ui.navigation.Login
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.AuthUiState
import com.kora.app.viewmodel.AuthViewModel
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(navController: NavController, viewModel: AuthViewModel = hiltViewModel()) {
    val context = LocalContext.current
    
    // Estados que sobreviven a la apertura de la cámara
    var step by rememberSaveable { mutableIntStateOf(1) }
    var email by rememberSaveable { mutableStateOf("") }
    var selectedRole by rememberSaveable { mutableStateOf<String?>(null) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var materia by rememberSaveable { mutableStateOf("") }
    var numEmpleado by rememberSaveable { mutableStateOf("") }
    var carrera by rememberSaveable { mutableStateOf("") }
    var semestre by rememberSaveable { mutableIntStateOf(1) }
    var numControl by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    
    // Multimedia
    var imageUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var tempCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var showSuccessAnimation by remember { mutableStateOf(false) }

    val imageUri = imageUriString?.let { Uri.parse(it) }

    val carreras = listOf(
        "Ingeniería Electromecánica", "Ingeniería Electrónica", "Ingeniería en Gestión Empresarial",
        "Ingeniería en Logística", "Ingeniería en Sistemas Computacionales",
        "Ingeniería en Tecnologías de la Información y Comunicaciones (TICs)",
        "Ingeniería Industrial", "Ingeniería Mecatrónica", "Ingeniería Química"
    )

    val isEmailValid = remember(email, selectedRole) {
        val emailLower = email.trim().lowercase()
        if (selectedRole == "alumno") emailLower.endsWith("@toluca.tecnm.mx")
        else emailLower.contains("@") && emailLower.contains(".")
    }

    val isNumControlValid = remember(numControl) {
        numControl.matches(Regex("^[cC]?\\d{8}$"))
    }

    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) {
            showSuccessAnimation = true
            delay(2500)
            navController.navigate(Home) { popUpTo(Login) { inclusive = true } }
        }
    }

    // Launchers
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) imageUriString = uri.toString()
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) imageUriString = tempCameraUriString
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            try {
                val uri = createTempPictureUri(context)
                tempCameraUriString = uri.toString()
                cameraLauncher.launch(uri)
            } catch (e: Exception) {
                Toast.makeText(context, "Error al preparar cámara", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Permiso de cámara obligatorio", Toast.LENGTH_SHORT).show()
        }
    }

    if (showSuccessAnimation) {
        SuccessAnimationOverlay()
    } else {
        Scaffold(
            containerColor = Color.White,
            topBar = {
                TopAppBar(
                    title = { Text("Registro: Paso $step de 3", fontSize = 14.sp, color = Color.Gray) },
                    navigationIcon = {
                        IconButton(onClick = { if (step > 1) step-- else navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
            ) {
                Text(
                    text = when(step) { 1 -> "Crea tu cuenta"; 2 -> "Sobre ti"; else -> "Foto de perfil" },
                    fontSize = 32.sp, fontWeight = FontWeight.Black, color = AppleTextBlack
                )
                
                Spacer(modifier = Modifier.height(24.dp))

                when (step) {
                    1 -> StepOne(selectedRole, { selectedRole = it }, email, { email = it }, isEmailValid) { step = 2 }
                    2 -> StepTwo(
                        selectedRole, nombre, { nombre = it }, materia, { materia = it },
                        numEmpleado, { numEmpleado = it }, carrera, { carrera = it },
                        semestre, { semestre = it }, numControl, { numControl = it },
                        password, { password = it }, confirmPassword, { confirmPassword = it },
                        carreras, isNumControlValid
                    ) { step = 3 }
                    3 -> StepThree(
                        imageUri = imageUri,
                        uiState = uiState,
                        onGalleryClick = { galleryLauncher.launch("image/*") },
                        onCameraClick = {
                            val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                            if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                                try {
                                    val uri = createTempPictureUri(context)
                                    tempCameraUriString = uri.toString()
                                    cameraLauncher.launch(uri)
                                } catch (e: Exception) {
                                    // Si hay un error de seguridad, forzamos la petición de permiso
                                    permissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        onFinish = {
                            val extra = if (selectedRole == "maestro") {
                                mapOf("materia" to materia, "numEmpleado" to numEmpleado)
                            } else {
                                mapOf("carrera" to carrera, "semestre" to semestre, "numControl" to numControl)
                            }
                            viewModel.register(email.trim().lowercase(), password, nombre, selectedRole!!, extra, imageUri)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun StepOne(role: String?, onRoleSelect: (String) -> Unit, email: String, onEmailChange: (String) -> Unit, isValid: Boolean, onNext: () -> Unit) {
    Text("Elige tu rol para continuar:", fontSize = 16.sp, color = Color.Gray)
    Spacer(modifier = Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RoleCard(title = "Alumno", icon = Icons.Outlined.School, isSelected = role == "alumno", color = AppleGreen, modifier = Modifier.weight(1f)) { onRoleSelect("alumno") }
        RoleCard(title = "Maestro", icon = Icons.Outlined.AutoStories, isSelected = role == "maestro", color = AppleBlue, modifier = Modifier.weight(1f)) { onRoleSelect("maestro") }
    }
    Spacer(modifier = Modifier.height(32.dp))
    TextField(
        value = email, onValueChange = onEmailChange,
        placeholder = { Text(if(role == "alumno") "usuario@toluca.tecnm.mx" else "correo@ejemplo.com") },
        leadingIcon = { Icon(Icons.Outlined.Email, null) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = TextFieldDefaults.colors(focusedContainerColor = AppleGrayInput, unfocusedContainerColor = AppleGrayInput, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
    )
    if (email.isNotEmpty() && role == "alumno" && !email.lowercase().endsWith("@toluca.tecnm.mx")) {
        Text("Dominio @toluca.tecnm.mx obligatorio para alumnos", color = AppleRed, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
    Spacer(modifier = Modifier.height(40.dp))
    Button(onClick = onNext, enabled = isValid && role != null, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = AppleTextBlack)) {
        Text("Siguiente", fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepTwo(
    role: String?, nombre: String, onNombre: (String) -> Unit, materia: String, onMateria: (String) -> Unit,
    numEmp: String, onNumEmp: (String) -> Unit, carrera: String, onCarrera: (String) -> Unit,
    sem: Int, onSem: (Int) -> Unit, numCon: String, onNumCon: (String) -> Unit,
    pass: String, onPass: (String) -> Unit, confPass: String, onConfPass: (String) -> Unit,
    carreras: List<String>, isNumValid: Boolean, onNext: () -> Unit
) {
    RegisterField(value = nombre, onValueChange = onNombre, placeholder = "Nombre completo")
    if (role == "maestro") {
        RegisterField(value = materia, onValueChange = onMateria, placeholder = "Materia principal")
        RegisterField(value = numEmp, onValueChange = onNumEmp, placeholder = "Número de empleado")
    } else {
        var expanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = carrera, onValueChange = {}, readOnly = true, placeholder = { Text("Selecciona tu carrera") },
                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable, true),
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = TextFieldDefaults.colors(focusedContainerColor = AppleGrayInput, unfocusedContainerColor = AppleGrayInput, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent)
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                carreras.forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { onCarrera(c); expanded = false }) }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            var semExp by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = semExp, onExpandedChange = { semExp = it }, modifier = Modifier.weight(1f)) {
                TextField(value = "Sem. $sem", onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true), shape = RoundedCornerShape(12.dp), colors = TextFieldDefaults.colors(focusedContainerColor = AppleGrayInput, unfocusedContainerColor = AppleGrayInput, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
                ExposedDropdownMenu(expanded = semExp, onDismissRequest = { semExp = false }) {
                    (1..12).forEach { s -> DropdownMenuItem(text = { Text("Semestre $s") }, onClick = { onSem(s); semExp = false }) }
                }
            }
            TextField(
                value = numCon, onValueChange = onNumCon, placeholder = { Text("No. Control") },
                modifier = Modifier.weight(1.5f), shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(focusedContainerColor = AppleGrayInput, unfocusedContainerColor = AppleGrayInput, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent)
            )
        }
        if (numCon.isNotEmpty() && !isNumValid) {
            Text("Formato: 20280170 o C20280170", color = AppleRed, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
        }
    }
    Spacer(modifier = Modifier.height(12.dp))
    RegisterField(value = pass, onValueChange = onPass, placeholder = "Contraseña (mín. 8)", isPassword = true)
    RegisterField(value = confPass, onValueChange = onConfPass, placeholder = "Confirmar contraseña", isPassword = true)
    
    val canGoNext = nombre.isNotEmpty() && pass.length >= 8 && pass == confPass && (if(role == "alumno") isNumValid && carrera.isNotEmpty() else numEmp.isNotEmpty())
    Button(onClick = onNext, enabled = canGoNext, modifier = Modifier.fillMaxWidth().height(56.dp).padding(top = 16.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = AppleTextBlack)) {
        Text("Siguiente", fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StepThree(imageUri: Uri?, uiState: AuthUiState, onGalleryClick: () -> Unit, onCameraClick: () -> Unit, onFinish: () -> Unit) {
    var showOptions by remember { mutableStateOf(false) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("Sube una foto real para finalizar tu registro.", textAlign = TextAlign.Center, color = Color.Gray)
        Spacer(modifier = Modifier.height(40.dp))
        Box(contentAlignment = Alignment.BottomEnd) {
            Surface(
                modifier = Modifier.size(170.dp).shadow(12.dp, CircleShape),
                shape = CircleShape, color = AppleGrayInput,
                border = androidx.compose.foundation.BorderStroke(3.dp, AppleBlue)
            ) {
                if (imageUri != null) {
                    AsyncImage(model = imageUri, contentDescription = null, modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                } else {
                    Icon(Icons.Outlined.Person, null, modifier = Modifier.padding(45.dp), tint = Color.LightGray)
                }
            }
            FloatingActionButton(onClick = { showOptions = true }, containerColor = AppleBlue, contentColor = Color.White, shape = CircleShape, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Outlined.AddAPhoto, null, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(modifier = Modifier.height(50.dp))
        if (uiState is AuthUiState.Error) Text(uiState.message, color = AppleRed, fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))
        Button(
            onClick = onFinish, enabled = imageUri != null && uiState !is AuthUiState.Loading,
            modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppleTextBlack)
        ) {
            if (uiState is AuthUiState.Loading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            else Text("Finalizar Registro", fontWeight = FontWeight.Bold)
        }
        if (imageUri == null) Text("La foto es obligatoria", fontSize = 12.sp, color = AppleRed, modifier = Modifier.padding(top = 12.dp))
    }

    if (showOptions) {
        AlertDialog(
            onDismissRequest = { showOptions = false },
            title = { Text("Elegir foto") },
            text = { Text("Selecciona una opción para subir tu foto de perfil.") },
            confirmButton = { TextButton(onClick = { onCameraClick(); showOptions = false }) { Text("Cámara") } },
            dismissButton = { TextButton(onClick = { onGalleryClick(); showOptions = false }) { Text("Galería") } }
        )
    }
}

@Composable
fun SuccessAnimationOverlay() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.85f, targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "scale"
    )
    Box(modifier = Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(150.dp).scale(scale).background(Brush.linearGradient(listOf(AppleBlue, AppleGreen)), CircleShape).shadow(30.dp, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("K", color = Color.White, fontSize = 84.sp, fontWeight = FontWeight.Black)
            }
            Spacer(modifier = Modifier.height(32.dp))
            Text("¡Bienvenido a Kora!", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = AppleTextBlack)
            Text("Configurando todo...", fontSize = 14.sp, color = Color.Gray)
        }
    }
}

@Composable
fun RoleCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, isSelected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(115.dp).clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) color.copy(alpha = 0.12f) else AppleGrayInput,
        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, color) else null
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = if (isSelected) color else Color.Gray, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, fontWeight = FontWeight.Bold, color = if (isSelected) color else Color.Gray)
        }
    }
}

@Composable
fun RegisterField(value: String, onValueChange: (String) -> Unit, placeholder: String, isPassword: Boolean = false) {
    TextField(
        value = value, onValueChange = onValueChange, placeholder = { Text(placeholder) },
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        shape = RoundedCornerShape(12.dp),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = TextFieldDefaults.colors(focusedContainerColor = AppleGrayInput, unfocusedContainerColor = AppleGrayInput, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
        singleLine = true,
        keyboardOptions = if (isPassword) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default
    )
}

private fun createTempPictureUri(context: Context): Uri {
    // Usamos el directorio de caché externo para asegurar que la app de cámara tenga acceso total
    val tempFile = File(context.externalCacheDir, "temp_profile_img_${System.currentTimeMillis()}.jpg").apply {
        if (exists()) delete()
        createNewFile()
    }
    return FileProvider.getUriForFile(context, "com.kora.app.fileprovider", tempFile)
}

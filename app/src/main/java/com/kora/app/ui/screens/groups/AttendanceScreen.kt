package com.kora.app.ui.screens.groups

import android.graphics.Bitmap
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.kora.app.data.model.Usuario
import com.kora.app.ui.navigation.AttendanceHistory
import com.kora.app.ui.navigation.QrScanner
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.GruposViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    navController: NavController,
    groupId: String,
    groupName: String,
    viewModel: GruposViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val esMaestro = uiState.usuarioActual?.role == "maestro"
    val sesion = uiState.asistenciaSesion
    val alumnos = uiState.miembros.filter { it.role == "alumno" }
    
    // Escuchar el resultado del scanner
    val scannedCode = navController.currentBackStackEntry
        ?.savedStateHandle
        ?.getStateFlow<String?>("scanned_code", null)
        ?.collectAsState()

    LaunchedEffect(scannedCode?.value) {
        scannedCode?.value?.let { code ->
            if (code.startsWith("ATT:$groupId:")) {
                val token = code.removePrefix("ATT:$groupId:")
                viewModel.registrarMiAsistencia(groupId, token)
                navController.currentBackStackEntry?.savedStateHandle?.set("scanned_code", null)
            }
        }
    }

    LaunchedEffect(groupId) {
        viewModel.cargarMiembros(groupId)
        viewModel.escucharAsistencia(groupId)
    }

    Scaffold(
        containerColor = Color(0xFFF2F2F7),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Pase de Lista", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(groupName, fontSize = 12.sp, color = Color.Gray)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    if (esMaestro) {
                        IconButton(onClick = { 
                            navController.navigate(AttendanceHistory(groupId, groupName))
                        }) {
                            Icon(Icons.Default.History, "Historial", tint = AppleBlue)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        if (esMaestro) {
            TeacherAttendanceContent(
                padding = padding,
                sesion = sesion,
                alumnos = alumnos,
                registros = uiState.registrosAsistencia,
                onStart = { viewModel.iniciarAsistencia(groupId) },
                onStop = { viewModel.detenerAsistencia(groupId) },
                groupId = groupId
            )
        } else {
            StudentAttendanceContent(
                padding = padding, 
                sesion = sesion, 
                yaFirmo = uiState.registrosAsistencia.any { it.alumnoUid == uiState.usuarioActual?.uid },
                isLoading = uiState.isLoading,
                onScanClick = { navController.navigate(QrScanner) }
            )
        }
    }
}

@Composable
fun TeacherAttendanceContent(
    padding: PaddingValues,
    sesion: com.kora.app.data.model.AsistenciaSesion?,
    alumnos: List<Usuario>,
    registros: List<com.kora.app.data.model.RegistroAsistencia>,
    onStart: () -> Unit,
    onStop: () -> Unit,
    groupId: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp)
    ) {
        if (sesion == null || !sesion.active) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.QrCode2, null, modifier = Modifier.size(64.dp), tint = AppleBlue)
                    Spacer(Modifier.height(16.dp))
                    Text("Control de Asistencia", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Genera un código dinámico para que tus alumnos registren su presencia hoy.",
                        textAlign = TextAlign.Center,
                        color = Color.Gray,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onStart,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppleBlue)
                    ) {
                        Text("Iniciar Pase de Lista", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    modifier = Modifier.weight(1f).aspectRatio(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        val qrContent = "KORA:ATT:$groupId:${sesion.codeToken}"
                        AttendanceQrImage(qrContent)
                    }
                }
                
                Column(modifier = Modifier.weight(0.6f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Presentes", "${registros.size}", AppleGreen)
                    StatCard("Faltan", "${alumnos.size - registros.size}", AppleRed)
                    Button(
                        onClick = onStop,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Default.Stop, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Finalizar", fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            
            Text("LISTA EN TIEMPO REAL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, letterSpacing = 1.sp)
            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(alumnos) { alumno ->
                    val registro = registros.find { it.alumnoUid == alumno.uid }
                    AlumnoAsistenciaItem(alumno, registro)
                }
            }
        }
    }
}

@Composable
fun AttendanceQrImage(content: String, size: Int = 512) {
    val bitmap = remember(content) {
        val writer = QRCodeWriter()
        val matrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
        bmp
    }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "QR Asistencia",
        modifier = Modifier.padding(12.dp).fillMaxSize()
    )
}

@Composable
fun StatCard(label: String, value: String, color: Color) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Black, color = color)
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
        }
    }
}

@Composable
fun AlumnoAsistenciaItem(alumno: Usuario, registro: com.kora.app.data.model.RegistroAsistencia?) {
    val estaPresente = registro != null
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(if(estaPresente) AppleGreen.copy(0.1f) else AppleSystemGray6, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(alumno.name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = if(estaPresente) AppleGreen else Color.Gray)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(alumno.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                if (estaPresente) {
                    val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(registro.timestamp.toDate())
                    Text("Presente • $time", fontSize = 11.sp, color = AppleGreen)
                } else {
                    Text("Sin registrar", fontSize = 11.sp, color = Color.Gray)
                }
            }
            Icon(
                imageVector = if(estaPresente) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if(estaPresente) AppleGreen else Color.LightGray,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun StudentAttendanceContent(
    padding: PaddingValues, 
    sesion: com.kora.app.data.model.AsistenciaSesion?, 
    yaFirmo: Boolean,
    isLoading: Boolean,
    onScanClick: () -> Unit
) {
    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            if (yaFirmo) {
                Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(80.dp), tint = AppleGreen)
                Spacer(Modifier.height(16.dp))
                Text("Asistencia Registrada", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Tu presencia ha sido confirmada correctamente para el día de hoy.", textAlign = TextAlign.Center, color = Color.Gray)
            } else if (sesion != null && sesion.active) {
                Icon(Icons.Default.QrCode2, null, modifier = Modifier.size(80.dp), tint = AppleBlue)
                Spacer(Modifier.height(16.dp))
                Text("Sesión Abierta", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Escanea el código QR que proyecta el profesor para marcar tu asistencia.", textAlign = TextAlign.Center, color = Color.Gray)
                Spacer(Modifier.height(32.dp))
                
                Button(
                    onClick = onScanClick,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppleBlue),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Icon(Icons.Default.QrCodeScanner, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Escanear Código QR", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Icon(Icons.Default.RadioButtonUnchecked, null, modifier = Modifier.size(80.dp), tint = Color.LightGray)
                Spacer(Modifier.height(16.dp))
                Text("Sin Sesión Activa", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("El profesor aún no ha iniciado el pase de lista. Espera a que se proyecte el código.", textAlign = TextAlign.Center, color = Color.Gray)
            }
        }
    }
}

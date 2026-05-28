package com.kora.app.ui.screens.tasks

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.TasksViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailAlumnoScreen(
    navController: NavController,
    groupId: String,
    taskId: String,
    viewModel: TasksViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val tarea = uiState.tareas.find { it.id == taskId }
    val snackbarHostState = remember { SnackbarHostState() }
    
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("") }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedUri = it
            selectedFileName = "Entrega_${System.currentTimeMillis()}"
        }
    }

    LaunchedEffect(groupId, taskId) {
        viewModel.cargarTareas(groupId)
        viewModel.loadMyDelivery(groupId, taskId)
    }

    LaunchedEffect(uiState.uploadSuccess) {
        if (uiState.uploadSuccess) {
            selectedUri = null
            selectedFileName = ""
            snackbarHostState.showSnackbar("¡Tarea entregada con éxito! 🚀")
        }
    }

    Scaffold(
        containerColor = Color(0xFFF2F2F7),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Detalle de Tarea", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        if (tarea == null) {
            TaskSkeleton(padding)
        } else {
            val entrega = uiState.myDelivery
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Header de la Tarea
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = AppleBlue.copy(0.1f),
                                shape = CircleShape
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Assignment, 
                                    null, 
                                    tint = AppleBlue, 
                                    modifier = Modifier.padding(8.dp).size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "${tarea.puntos} puntos posibles", 
                                fontSize = 14.sp, 
                                fontWeight = FontWeight.Bold, 
                                color = AppleBlue
                            )
                        }
                        
                        Spacer(Modifier.height(16.dp))
                        Text(tarea.titulo, fontSize = 24.sp, fontWeight = FontWeight.Black, color = AppleTextBlack)
                        
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Schedule, null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                            Spacer(Modifier.width(6.dp))
                            val sdf = SimpleDateFormat("EEE, dd MMM - HH:mm", Locale.getDefault())
                            Text(
                                "Vence: ${tarea.fechaEntrega?.toDate()?.let { sdf.format(it) } ?: "Sin fecha"}", 
                                color = Color.Gray, 
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Descripción
                Text("INSTRUCCIONES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Text(
                        tarea.descripcion, 
                        fontSize = 15.sp, 
                        color = Color(0xFF3A3A3C), 
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                Spacer(Modifier.height(24.dp))

                // Sección de Entrega / Calificación
                if (entrega != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)) {
                        Text("TU TRABAJO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.Lock, null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                        Text("ENTREGA BLOQUEADA", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                    }
                    
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Outlined.InsertDriveFile, null, tint = AppleBlue, modifier = Modifier.size(32.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(entrega.archivoNombre, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                                    val statusText = if (entrega.estado == "calificado") "Calificado ✓" else "Entregado"
                                    val statusColor = if (entrega.estado == "calificado") AppleGreen else AppleBlue
                                    Text(statusText, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (entrega.estado == "calificado") {
                                HorizontalDivider(Modifier.padding(vertical = 16.dp), color = AppleSystemGray6)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("TU CALIFICACIÓN", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                        Row(verticalAlignment = Alignment.Bottom) {
                                            Text("${entrega.calificacion}", fontSize = 32.sp, fontWeight = FontWeight.Black, color = AppleTextBlack)
                                            Text(" / ${tarea.puntos}", fontSize = 16.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 6.dp))
                                        }
                                    }
                                    Surface(
                                        color = AppleGreen.copy(0.1f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            "Completado", 
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            color = AppleGreen, 
                                            fontSize = 10.sp, 
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                                
                                if (!entrega.comentarioMaestro.isNullOrBlank()) {
                                    Spacer(Modifier.height(16.dp))
                                    Text("RETROALIMENTACIÓN DEL MAESTRO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        color = AppleSystemGray6,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            entrega.comentarioMaestro, 
                                            fontSize = 14.sp, 
                                            color = AppleTextBlack,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            } else {
                                Spacer(Modifier.height(12.dp))
                                Text("Tu tarea ha sido enviada. No puedes realizar cambios.", fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                } else {
                    // Flujo de Entrega
                    Text("ENTREGAR TAREA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                    
                    if (selectedUri == null) {
                        Button(
                            onClick = { launcher.launch("*/*") },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AppleBlue),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AppleBlue)
                        ) {
                            Icon(Icons.Outlined.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Cargar archivo", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Outlined.InsertDriveFile, null, tint = AppleBlue)
                                    Spacer(Modifier.width(12.dp))
                                    Text("Archivo listo", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { selectedUri = null }) {
                                        Icon(Icons.Default.Close, null, tint = Color.Gray, modifier = Modifier.size(20.dp))
                                    }
                                }
                                
                                Spacer(Modifier.height(16.dp))
                                
                                Button(
                                    onClick = { 
                                        viewModel.submitTask(groupId, taskId, selectedUri!!, selectedFileName)
                                    },
                                    modifier = Modifier.fillMaxWidth().height(50.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AppleBlue),
                                    enabled = !uiState.isUploading
                                ) {
                                    if (uiState.isUploading) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                                    } else {
                                        Icon(Icons.Default.FileUpload, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Entregar ahora", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

@Composable
fun TaskSkeleton(padding: PaddingValues) {
    val transition = rememberInfiniteTransition(label = "")
    val alpha by transition.animateFloat(
        initialValue = 0.3f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse), label = ""
    )

    Column(Modifier.padding(padding).padding(16.dp)) {
        Box(Modifier.fillMaxWidth().height(150.dp).background(Color.LightGray.copy(alpha), RoundedCornerShape(24.dp)))
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth(0.5f).height(20.dp).background(Color.LightGray.copy(alpha), RoundedCornerShape(4.dp)))
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(100.dp).background(Color.LightGray.copy(alpha), RoundedCornerShape(20.dp)))
    }
}

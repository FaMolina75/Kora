package com.kora.app.ui.screens.tasks

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.kora.app.data.model.EntregaTarea
import com.kora.app.data.model.Usuario
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.GruposViewModel
import com.kora.app.viewmodel.TasksViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailMaestroScreen(
    navController: NavController,
    groupId: String,
    taskId: String,
    tasksViewModel: TasksViewModel = hiltViewModel(),
    gruposViewModel: GruposViewModel = hiltViewModel()
) {
    val tasksUiState by tasksViewModel.uiState.collectAsState()
    val gruposUiState by gruposViewModel.uiState.collectAsState()
    val tarea = tasksUiState.tareas.find { it.id == taskId }
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(groupId, taskId) {
        tasksViewModel.cargarTareas(groupId)
        tasksViewModel.loadDeliveries(groupId, taskId)
        gruposViewModel.cargarMiembros(groupId)
    }

    LaunchedEffect(tasksUiState.gradeSuccess) {
        if (tasksUiState.gradeSuccess) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            snackbarHostState.showSnackbar("Calificación guardada correctamente ✓")
            tasksViewModel.resetGradeSuccess()
        }
    }

    Scaffold(
        containerColor = Color(0xFFF2F2F7),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(tarea?.titulo ?: "Revisión", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("Panel de Control Kora", fontSize = 12.sp, color = Color.Gray)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    val pendientesIds = gruposUiState.miembros
                        .filter { it.role == "alumno" && tasksUiState.deliveries.none { d -> d.alumnoUid == it.uid } }
                        .map { it.uid }
                    
                    if (pendientesIds.isNotEmpty()) {
                        IconButton(onClick = { 
                            tasksViewModel.enviarRecordatorioMasivo(groupId, taskId, pendientesIds)
                        }) {
                            Icon(Icons.Default.Bolt, "Recordar a todos", tint = Color(0xFFFFCC00))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        val alumnos = gruposUiState.miembros.filter { it.role == "alumno" }
        val entregas = tasksUiState.deliveries
        val calificadasCount = entregas.count { it.estado.lowercase() == "calificado" }
        
        val promedio = if (entregas.any { it.calificacion != null }) {
            entregas.mapNotNull { it.calificacion }.average()
        } else 0.0

        val filteredAlumnos = alumnos.filter { 
            it.name.contains(searchQuery, ignoreCase = true) || it.numControl.contains(searchQuery)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("REPORTE DE GRUPO", fontSize = 10.sp, fontWeight = FontWeight.Black, color = AppleBlue)
                        if (calificadasCount == alumnos.size && alumnos.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Text("¡100% REVISADO! 🚀", fontSize = 10.sp, fontWeight = FontWeight.Black, color = AppleGreen)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMiniItemPro(Modifier.weight(1f), "Revisadas", "$calificadasCount", AppleGreen)
                        StatMiniItemPro(Modifier.weight(1f), "Promedio", "%.1f".format(promedio), Color(0xFF5856D6))
                        StatMiniItemPro(Modifier.weight(1f), "Faltan", "${alumnos.size - calificadasCount}", AppleRed)
                    }
                    
                    Spacer(Modifier.height(16.dp))
                    // Barra de progreso inteligente
                    LinearProgressIndicator(
                        progress = { if (alumnos.isNotEmpty()) calificadasCount.toFloat() / alumnos.size else 0f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = AppleGreen,
                        trackColor = Color(0xFFF2F2F7)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar alumno...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = AppleBlue
                    )
                )
            }

            items(filteredAlumnos, key = { it.uid }) { alumno ->
                val entrega = entregas.find { it.alumnoUid == alumno.uid }
                AlumnoEntregaCardPro(
                    alumno = alumno,
                    entrega = entrega,
                    maxPuntos = tarea?.puntos ?: 100,
                    isLoading = tasksUiState.isLoading,
                    onCalificar = { calif, coment ->
                        tasksViewModel.gradeTask(groupId, taskId, alumno.uid, calif, coment)
                    }
                )
            }
        }
    }
}

@Composable
fun StatMiniItemPro(modifier: Modifier, label: String, value: String, color: Color) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.Black)
        Text(label.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun AlumnoEntregaCardPro(
    alumno: Usuario,
    entrega: EntregaTarea?,
    maxPuntos: Int,
    isLoading: Boolean,
    onCalificar: (Int, String) -> Unit
) {
    var showGradeDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(Modifier.size(46.dp), shape = CircleShape, color = AppleBlue.copy(alpha = 0.1f)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(alumno.name.take(1).uppercase(), color = AppleBlue, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(alumno.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                val status = when {
                    entrega?.estado?.lowercase() == "calificado" -> "Calificado: ${entrega.calificacion}/$maxPuntos"
                    entrega?.estado?.lowercase() == "tarde" -> "Entregó Tarde ⚠"
                    entrega != null -> "Listo para calificar"
                    else -> "No ha entregado"
                }
                val color = when {
                    entrega?.estado?.lowercase() == "calificado" -> AppleBlue
                    entrega?.estado?.lowercase() == "tarde" -> AppleRed
                    entrega != null -> AppleGreen
                    else -> Color.Gray
                }
                Text(status, fontSize = 12.sp, color = color, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { showGradeDialog = true }) {
                Icon(
                    if (entrega?.estado?.lowercase() == "calificado") Icons.Default.CheckCircle else Icons.Default.Edit,
                    null,
                    tint = if (entrega?.estado?.lowercase() == "calificado") AppleGreen else AppleBlue,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }

    if (showGradeDialog) {
        SmartGradeDialog(
            entrega = entrega ?: EntregaTarea(alumnoUid = alumno.uid, alumnoNombre = alumno.name),
            maxPuntos = maxPuntos,
            isLoading = isLoading,
            onDismiss = { showGradeDialog = false },
            onConfirm = { calif, coment ->
                onCalificar(calif, coment)
                showGradeDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartGradeDialog(
    entrega: EntregaTarea,
    maxPuntos: Int,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit
) {
    var calif by remember { mutableStateOf(entrega.calificacion?.toString() ?: "") }
    var coment by remember { mutableStateOf(entrega.comentarioMaestro ?: "") }

    val quickGrades = listOf(100, 90, 80, 0)
    val koraTags = listOf("¡Excelente!", "Buen trabajo", "Revisar formato", "Incompleto")

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.White) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 40.dp)) {
            Text("Calificar a ${entrega.alumnoNombre}", fontSize = 22.sp, fontWeight = FontWeight.Black)
            if (entrega.estado.lowercase() == "tarde") {
                Text("ENTREGA TARDÍA", color = AppleRed, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(24.dp))

            Text("CALIFICACIÓN RÁPIDA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 12.dp)) {
                items(quickGrades) { grade ->
                    FilterChip(
                        selected = calif == grade.toString(),
                        onClick = { calif = grade.toString() },
                        label = { Text("$grade pts") }
                    )
                }
            }

            OutlinedTextField(
                value = calif,
                onValueChange = { if(it.length <= 3) calif = it },
                label = { Text("Puntos") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            )
            
            Spacer(Modifier.height(16.dp))
            
            Text("KORA SMART TAGS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 12.dp)) {
                items(koraTags) { tag ->
                    SuggestionChip(
                        onClick = { coment = if(coment.isEmpty()) tag else "$coment. $tag" },
                        label = { Text(tag) }
                    )
                }
            }

            OutlinedTextField(
                value = coment,
                onValueChange = { coment = it },
                label = { Text("Retroalimentación") },
                modifier = Modifier.fillMaxWidth().height(100.dp),
                shape = RoundedCornerShape(16.dp)
            )
            
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = { onConfirm(calif.toIntOrNull() ?: 0, coment) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppleBlue),
                enabled = !isLoading
            ) {
                if (isLoading) CircularProgressIndicator(Modifier.size(24.dp), Color.White)
                else Text("Confirmar Calificación", fontWeight = FontWeight.Bold)
            }
        }
    }
}

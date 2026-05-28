package com.kora.app.ui.screens.tasks

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.google.firebase.Timestamp
import com.kora.app.data.model.Tarea
import com.kora.app.ui.navigation.TaskDetailAlumno
import com.kora.app.ui.navigation.TaskDetailMaestro
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.TasksViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    navController: NavController,
    groupId: String,
    groupName: String,
    viewModel: TasksViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val esMaestro = uiState.currentUser?.role == "maestro"
    var showTaskDialog by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<Tarea?>(null) }

    LaunchedEffect(groupId) {
        if (groupId.isNotBlank()) {
            viewModel.cargarTareas(groupId)
        }
    }

    LaunchedEffect(uiState.success) {
        if (uiState.success) {
            showTaskDialog = false
            taskToEdit = null
            viewModel.resetSuccess()
        }
    }

    Scaffold(
        containerColor = AppleSystemGray6,
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(groupName, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("Tareas y Asignaciones", fontSize = 12.sp, color = Color.Gray)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        floatingActionButton = {
            if (esMaestro) {
                FloatingActionButton(
                    onClick = { taskToEdit = null; showTaskDialog = true },
                    containerColor = AppleBlue,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, null)
                }
            }
        }
    ) { padding ->
        if (uiState.tareas.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.Assignment, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                    Spacer(Modifier.height(8.dp))
                    Text("No hay tareas publicadas", color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.tareas) { tarea ->
                    ModernTaskCard(
                        tarea = tarea,
                        esMaestro = esMaestro,
                        onEdit = { 
                            taskToEdit = tarea
                            showTaskDialog = true
                        },
                        onClick = {
                            if (esMaestro) {
                                navController.navigate(TaskDetailMaestro(groupId, tarea.id))
                            } else {
                                navController.navigate(TaskDetailAlumno(groupId, tarea.id))
                            }
                        }
                    )
                }
            }
        }
    }

    if (showTaskDialog) {
        TaskFormDialog(
            tarea = taskToEdit,
            onDismiss = { showTaskDialog = false; taskToEdit = null },
            onSave = { title, desc, date, points, notify ->
                if (taskToEdit == null) {
                    viewModel.guardarTarea(title, desc, Timestamp(Date(date)), points, groupId, groupName)
                } else {
                    viewModel.editarTarea(taskToEdit!!.id, title, desc, Timestamp(Date(date)), points, groupId, notify)
                }
            }
        )
    }
}

@Composable
fun ModernTaskCard(tarea: Tarea, esMaestro: Boolean, onEdit: () -> Unit, onClick: () -> Unit) {
    val sdfDate = SimpleDateFormat("EEE, dd MMM", Locale.getDefault())
    val sdfTime = SimpleDateFormat("HH:mm", Locale.getDefault())
    val dateObj = tarea.fechaEntrega?.toDate() ?: Date()
    
    val hoy = System.currentTimeMillis()
    val entregaMs = dateObj.time
    val diff = entregaMs - hoy
    val dias = (diff / (1000 * 60 * 60 * 24)).toInt()
    
    val (statusLabel, statusColor) = when {
        diff < 0 -> "VENCIDA" to AppleRed
        dias == 0 -> "VENCE HOY" to Color(0xFFFFCC00)
        else -> "EN CURSO" to AppleGreen
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = statusColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        statusLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = statusColor
                    )
                }
                Spacer(Modifier.weight(1f))
                if (esMaestro) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Edit, null, tint = AppleBlue, modifier = Modifier.size(18.dp))
                    }
                }
                Text("${tarea.puntos} pts", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AppleTextBlack)
            }
            
            Spacer(Modifier.height(12.dp))
            
            Text(
                tarea.titulo, 
                fontWeight = FontWeight.Bold, 
                fontSize = 18.sp, 
                color = AppleTextBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            
            Spacer(Modifier.height(8.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CalendarToday, null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                Spacer(Modifier.width(4.dp))
                Text(sdfDate.format(dateObj), fontSize = 13.sp, color = Color.Gray)
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Default.AccessTime, null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                Spacer(Modifier.width(4.dp))
                Text(sdfTime.format(dateObj), fontSize = 13.sp, color = Color.Gray)
            }

            if (esMaestro) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    color = AppleBlue.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.AssignmentInd, null, tint = AppleBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Revisar entregas", fontSize = 13.sp, color = AppleBlue, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = AppleBlue, modifier = Modifier.size(14.dp).rotate(180f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskFormDialog(
    tarea: Tarea?,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Int, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(tarea?.titulo ?: "") }
    var desc by remember { mutableStateOf(tarea?.descripcion ?: "") }
    var points by remember { mutableStateOf(tarea?.puntos?.toString() ?: "100") }
    var notifyStudents by remember { mutableStateOf(false) }
    
    val calendar = Calendar.getInstance().apply {
        tarea?.fechaEntrega?.toDate()?.let { time = it }
    }
    
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = calendar.timeInMillis
    )
    val timePickerState = rememberTimePickerState(
        initialHour = calendar.get(Calendar.HOUR_OF_DAY),
        initialMinute = calendar.get(Calendar.MINUTE)
    )
    
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxSize()
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = AppleSystemGray6) {
            Column {
                TopAppBar(
                    title = { Text(if (tarea == null) "Nueva Tarea" else "Editar Tarea", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    },
                    actions = {
                        Button(
                            onClick = {
                                if (title.isNotBlank() && datePickerState.selectedDateMillis != null) {
                                    val finalCal = Calendar.getInstance().apply {
                                        timeInMillis = datePickerState.selectedDateMillis!!
                                        set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                                        set(Calendar.MINUTE, timePickerState.minute)
                                    }
                                    onSave(title, desc, finalCal.timeInMillis, points.toIntOrNull() ?: 100, notifyStudents)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AppleBlue),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (tarea == null) "Asignar" else "Guardar", fontWeight = FontWeight.Bold)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
                
                Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                    Text("GENERAL", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                    
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("Título") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AppleBlue)
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = desc,
                                onValueChange = { desc = it },
                                label = { Text("Instrucciones") },
                                modifier = Modifier.fillMaxWidth().height(120.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AppleBlue)
                            )
                        }
                    }
                    
                    Spacer(Modifier.height(24.dp))
                    Text("CONFIGURACIÓN DE ENTREGA", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                    
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { showDatePicker = true }) {
                                Icon(Icons.Outlined.CalendarMonth, null, tint = AppleBlue)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Fecha de vencimiento", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        datePickerState.selectedDateMillis?.let { 
                                            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it))
                                        } ?: "Seleccionar fecha",
                                        fontSize = 13.sp, color = Color.Gray
                                    )
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
                            }
                            
                            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = AppleSystemGray6)
                            
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { showTimePicker = true }) {
                                Icon(Icons.Outlined.Schedule, null, tint = AppleBlue)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Hora de vencimiento", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "%02d:%02d".format(timePickerState.hour, timePickerState.minute),
                                        fontSize = 13.sp, color = Color.Gray
                                    )
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
                            }

                            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = AppleSystemGray6)

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Stars, null, tint = AppleBlue)
                                Spacer(Modifier.width(12.dp))
                                OutlinedTextField(
                                    value = points,
                                    onValueChange = { points = it },
                                    label = { Text("Puntos") },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AppleBlue)
                                )
                            }
                        }
                    }
                    
                    if (tarea != null) {
                        Spacer(Modifier.height(24.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Notifications, null, tint = AppleBlue)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Notificar a los alumnos", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("Informar sobre la actualización", fontSize = 11.sp, color = Color.Gray)
                                }
                                Switch(
                                    checked = notifyStudents,
                                    onCheckedChange = { notifyStudents = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AppleBlue)
                                )
                            }
                        }
                    }
                    
                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = { TextButton(onClick = { showDatePicker = false }) { Text("Aceptar") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        TimePickerDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = { TextButton(onClick = { showTimePicker = false }) { Text("Aceptar") } }
        ) {
            TimePicker(state = timePickerState)
        }
    }
}

@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        text = { content() }
    )
}

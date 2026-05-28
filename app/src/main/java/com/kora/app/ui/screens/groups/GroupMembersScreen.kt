package com.kora.app.ui.screens.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.kora.app.data.model.Usuario
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.GruposViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupMembersScreen(
    navController: NavController,
    grupoId: String,
    viewModel: GruposViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentUid = uiState.usuarioActual?.uid ?: ""
    val esMaestro = uiState.usuarioActual?.role == "maestro"

    // TAREA 1-B: Carga segura
    LaunchedEffect(grupoId) {
        if (grupoId.isNotBlank()) {
            viewModel.cargarMiembros(grupoId)
        }
    }
    
    Scaffold(
        containerColor = AppleSystemGray6,
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Miembros del grupo", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        // TAREA 1-G: Contador
                        if (uiState.miembros.isNotEmpty()) {
                            Text(
                                "${uiState.miembros.size} miembros · ${uiState.miembros.count { it.online }} en línea",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = AppleTextBlack)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        // TAREA 1-E: Estados de UI
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                uiState.error != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Error: ${uiState.error}", color = Color.Red, modifier = Modifier.padding(16.dp))
                    }
                }
                uiState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = AppleBlue)
                }
                uiState.miembros.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No hay miembros en este grupo", color = Color.Gray)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.miembros) { miembro ->
                            MiembroItem(
                                miembro = miembro,
                                esMaestroActual = esMaestro,
                                onRemove = { viewModel.eliminarAlumno(grupoId, miembro.uid) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MiembroItem(miembro: Usuario, esMaestroActual: Boolean, onRemove: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val esMaestro = miembro.role == "maestro"

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar miembro") },
            text = { Text("¿Estás seguro de que quieres eliminar a ${miembro.name} del grupo?") },
            confirmButton = {
                TextButton(onClick = { onRemove(); showDeleteDialog = false }) {
                    Text("Eliminar", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color.White
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // TAREA 1-F: Avatar circular con iniciales
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(if (esMaestro) Color(0x1A0071E3) else Color(0x1A34C759), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = miembro.name.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = if (esMaestro) Color(0xFF0071E3) else Color(0xFF34C759)
                    )
                }
                
                // Punto de estado
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(Color.White, CircleShape)
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (miembro.online) AppleGreen else Color.Gray, CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(miembro.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AppleTextBlack)
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (esMaestro) "Maestro" else "Alumno", 
                        fontSize = 12.sp, 
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(modifier = Modifier.size(2.dp).background(Color.LightGray, CircleShape))
                    Spacer(modifier = Modifier.width(6.dp))
                    
                    val statusText = if (miembro.online) "En línea" else {
                        val lastSeen = miembro.lastSeen?.toDate()
                        if (lastSeen != null) {
                            getTimeAgo(lastSeen)
                        } else "Desconectado"
                    }
                    Text(statusText, fontSize = 12.sp, color = Color.Gray)
                }
            }

            // TAREA 1-F: Botón eliminar solo si el actual es maestro y el miembro es alumno
            if (esMaestroActual && !esMaestro) {
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(Icons.Outlined.Delete, null, tint = AppleRed)
                }
            }
        }
    }
}

fun getTimeAgo(date: Date): String {
    val diff = Date().time - date.time
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        seconds < 60 -> "Hace un momento"
        minutes < 60 -> "Hace $minutes min"
        hours < 24 -> "Hace $hours h"
        else -> "Hace $days d"
    }
}

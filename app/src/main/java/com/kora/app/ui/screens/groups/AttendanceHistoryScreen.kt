package com.kora.app.ui.screens.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.kora.app.data.model.AsistenciaSesion
import com.kora.app.ui.navigation.AttendanceDetail
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.GruposViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceHistoryScreen(
    navController: NavController,
    groupId: String,
    groupName: String,
    viewModel: GruposViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(groupId) {
        viewModel.cargarHistorialAsistencias(groupId)
    }

    Scaffold(
        containerColor = Color(0xFFF2F2F7),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Historial de Asistencias", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(groupName, fontSize = 12.sp, color = Color.Gray)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        if (uiState.historialAsistencias.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.History, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                    Spacer(Modifier.height(8.dp))
                    Text("No hay registros guardados", color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.historialAsistencias) { sesion ->
                    SessionHistoryCard(sesion) {
                        navController.navigate(AttendanceDetail(groupId, sesion.id, groupName))
                    }
                }
            }
        }
    }
}

@Composable
fun SessionHistoryCard(sesion: AsistenciaSesion, onClick: () -> Unit) {
    val sdf = SimpleDateFormat("EEEE, dd 'de' MMMM", Locale("es", "MX"))
    val dateStr = try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(sesion.id)
        sdf.format(date ?: Date()).replaceFirstChar { it.uppercase() }
    } catch (e: Exception) {
        sesion.id
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = if (sesion.active) AppleGreen.copy(0.1f) else AppleBlue.copy(0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Today, 
                        null, 
                        tint = if (sesion.active) AppleGreen else AppleBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            
            Spacer(Modifier.width(16.dp))
            
            Column(Modifier.weight(1f)) {
                Text(dateStr, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    if (sesion.active) "Sesión en curso" else "Sesión finalizada",
                    fontSize = 12.sp,
                    color = if (sesion.active) AppleGreen else Color.Gray,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.LightGray)
        }
    }
}

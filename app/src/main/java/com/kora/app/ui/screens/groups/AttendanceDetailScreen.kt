package com.kora.app.ui.screens.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
fun AttendanceDetailScreen(
    navController: NavController,
    groupId: String,
    sessionId: String,
    groupName: String,
    viewModel: GruposViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Presentes", "Ausentes")

    LaunchedEffect(groupId, sessionId) {
        viewModel.cargarMiembros(groupId)
        viewModel.cargarDetalleSesion(groupId, sessionId)
    }

    val sesion = uiState.asistenciaSesion
    val registros = uiState.registrosAsistencia
    val alumnosTotal = uiState.miembros.filter { it.role == "alumno" }
    
    val presentes = alumnosTotal.filter { alumno -> registros.any { it.alumnoUid == alumno.uid } }
    val ausentes = alumnosTotal.filter { alumno -> registros.none { it.alumnoUid == alumno.uid } }

    val sdf = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("es", "MX"))
    val dateStr = try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(sessionId)
        sdf.format(date ?: Date()).replaceFirstChar { it.uppercase() }
    } catch (e: Exception) { sessionId }

    Scaffold(
        containerColor = Color(0xFFF2F2F7),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Detalle de Asistencia", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(groupName, fontSize = 12.sp, color = Color.Gray)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    IconButton(onClick = { /* Implementar PDF en el futuro */ }) {
                        Icon(Icons.Outlined.FileDownload, "Exportar PDF", tint = AppleBlue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Header Info
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, null, tint = AppleBlue, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("RESUMEN DE SESIÓN", fontSize = 11.sp, fontWeight = FontWeight.Black, color = AppleBlue, letterSpacing = 1.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(dateStr, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (sesion != null) {
                        Text("Token de verificación: ${sesion.codeToken}", fontSize = 12.sp, color = Color.Gray)
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatItemDetail("Total", "${alumnosTotal.size}", Color.Black)
                        StatItemDetail("Asistieron", "${presentes.size}", AppleGreen)
                        StatItemDetail("Faltaron", "${ausentes.size}", AppleRed)
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = AppleTextBlack,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = if (selectedTab == 0) AppleGreen else AppleRed
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { 
                            Text(
                                "$title (${if(index == 0) presentes.size else ausentes.size})",
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                if (selectedTab == 0) {
                    AttendanceList(presentes, registros, isPresent = true)
                } else {
                    AttendanceList(ausentes, registros, isPresent = false)
                }
            }
        }
    }
}

@Composable
fun StatItemDetail(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.Black, color = color)
        Text(label.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
    }
}

@Composable
fun AttendanceList(alumnos: List<Usuario>, registros: List<com.kora.app.data.model.RegistroAsistencia>, isPresent: Boolean) {
    if (alumnos.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No hay registros en esta categoría", color = Color.Gray, fontSize = 14.sp)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(alumnos) { alumno ->
                val registro = registros.find { it.alumnoUid == alumno.uid }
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
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(if(isPresent) AppleGreen.copy(0.1f) else AppleRed.copy(0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(alumno.name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = if(isPresent) AppleGreen else AppleRed)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(alumno.name, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text(alumno.numControl, fontSize = 11.sp, color = Color.Gray)
                        }
                        if (isPresent && registro != null) {
                            val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(registro.timestamp.toDate())
                            Text(time, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppleGreen)
                        } else {
                            Text("FALTA", fontSize = 11.sp, fontWeight = FontWeight.Black, color = AppleRed)
                        }
                    }
                }
            }
        }
    }
}

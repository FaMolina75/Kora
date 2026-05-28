package com.kora.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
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
import com.kora.app.data.model.Grupo
import com.kora.app.ui.navigation.*
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.AuthViewModel
import com.kora.app.viewmodel.GruposViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    authViewModel: AuthViewModel = hiltViewModel(),
    gruposViewModel: GruposViewModel = hiltViewModel()
) {
    val usuario by authViewModel.usuarioActual.collectAsState()
    val gruposState by gruposViewModel.uiState.collectAsState()
    
    val esMaestro = usuario?.role == "maestro"
    val accentColor = if (esMaestro) AppleBlue else AppleGreen
    val unreadNotifications = gruposState.notificaciones.count { !it.leido }
    
    var showCreateGroupDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color(0xFFF8F9FB), // Fondo gris suave moderno
        bottomBar = {
            Surface(shadowElevation = 16.dp) {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = true,
                        onClick = { },
                        icon = { Icon(Icons.Outlined.Dashboard, null) },
                        label = { Text("Inicio") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = accentColor,
                            indicatorColor = accentColor.copy(alpha = 0.1f)
                        )
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { navController.navigate(Profile) },
                        icon = { Icon(Icons.Outlined.Person, null) },
                        label = { Text("Perfil") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { navController.navigate(Settings) },
                        icon = { Icon(Icons.Outlined.Settings, null) },
                        label = { Text("Ajustes") }
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (esMaestro) showCreateGroupDialog = true else navController.navigate(JoinGroup) },
                containerColor = AppleTextBlack,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.size(60.dp).shadow(12.dp, CircleShape)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(32.dp))
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                // --- HEADER DE ALTO IMPACTO ---
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(accentColor, accentColor.copy(alpha = 0.8f))
                            )
                        )
                        .padding(horizontal = 24.dp, vertical = 50.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (esMaestro) "Panel de Maestro" else "Panel de Alumno",
                                fontSize = 14.sp,
                                color = Color.White.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "¡Hola, ${usuario?.name?.split(" ")?.firstOrNull() ?: "Kora"}!",
                                fontSize = 34.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-1).sp
                            )
                        }

                        // FOTO DE PERFIL - INTERACTIVA (Lleva al Perfil al tocarla)
                        Surface(
                            modifier = Modifier
                                .size(68.dp)
                                .shadow(15.dp, CircleShape)
                                .clickable { navController.navigate(Profile) },
                            shape = CircleShape,
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(3.dp, Color.White.copy(alpha = 0.5f))
                        ) {
                            AsyncImage(
                                model = usuario?.photoUrl,
                                contentDescription = "Ver Perfil",
                                modifier = Modifier.fillMaxSize().padding(3.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mis Grupos Activos",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppleTextBlack
                    )
                    
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge(containerColor = Color.Red) {
                                    Text(unreadNotifications.toString(), color = Color.White)
                                }
                            }
                        },
                        modifier = Modifier.clickable { navController.navigate(Notifications) }
                    ) {
                        Icon(Icons.Outlined.Notifications, "Avisos", modifier = Modifier.size(28.dp))
                    }
                }
            }

            if (gruposState.grupos.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.School, null, modifier = Modifier.size(100.dp), tint = Color.LightGray)
                        Spacer(Modifier.height(16.dp))
                        Text("No tienes grupos registrados", color = Color.Gray, fontWeight = FontWeight.Medium)
                    }
                }
            } else {
                items(gruposState.grupos) { grupo ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .clickable { navController.navigate(GroupDetail(grupo.id, grupo.nombre)) },
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(accentColor.copy(alpha = 0.1f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Class, null, tint = accentColor, modifier = Modifier.size(28.dp))
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(grupo.nombre, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = AppleTextBlack)
                                Text("Código: ${grupo.codigo}", fontSize = 14.sp, color = Color.Gray)
                            }
                            Icon(Icons.AutoMirrored.Outlined.ArrowForwardIos, null, modifier = Modifier.size(16.dp), tint = Color.LightGray)
                        }
                    }
                }
            }
            
            item { Spacer(Modifier.height(100.dp)) }
        }
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            onDismiss = { showCreateGroupDialog = false },
            onCreate = { gruposViewModel.crearGrupo(it) }
        )
    }
}

@Composable
fun CreateGroupDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var nombre by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { 
            Button(
                onClick = { if(nombre.isNotBlank()) onCreate(nombre); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = AppleBlue),
                shape = RoundedCornerShape(12.dp)
            ) { 
                Text("Crear Ahora", fontWeight = FontWeight.Bold) 
            } 
        },
        title = { Text("Nueva Clase", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Asigna un nombre a tu nuevo grupo académico.")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = nombre, onValueChange = { nombre = it }, 
                    placeholder = { Text("Ej: Programación Móvil") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(28.dp)
    )
}

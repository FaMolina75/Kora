package com.kora.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.NotificationsNone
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
import com.kora.app.data.model.Notificacion
import com.kora.app.ui.navigation.GroupDetail
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.GruposViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    navController: NavController,
    viewModel: GruposViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val notificaciones = uiState.notificaciones

    Scaffold(
        containerColor = AppleSystemGray6,
        topBar = {
            TopAppBar(
                title = { Text("Notificaciones", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = AppleTextBlack)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        if (notificaciones.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.NotificationsNone, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                    Text("No tienes notificaciones", color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                items(notificaciones) { notif ->
                    NotificationItem(notif = notif) {
                        viewModel.marcarNotificacionLeida(notif.id)
                        navController.navigate(GroupDetail(notif.groupId, notif.groupName))
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppleSystemGray5, thickness = 0.5.dp)
                }
            }
        }
    }
}

@Composable
fun NotificationItem(notif: Notificacion, onClick: () -> Unit) {
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(notif.timestamp.toDate())
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (notif.leido) Color.Transparent else Color.White)
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(if (notif.tipo == "recurso") AppleBlue.copy(0.1f) else AppleGreen.copy(0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (notif.tipo == "recurso") Icons.Outlined.Description else Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                tint = if (notif.tipo == "recurso") AppleBlue else AppleGreen,
                modifier = Modifier.size(24.dp)
            )
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(notif.titulo, fontWeight = if (notif.leido) FontWeight.Normal else FontWeight.Bold, fontSize = 15.sp, color = AppleTextBlack)
            Text(notif.mensaje, fontSize = 13.sp, color = Color.Gray, maxLines = 2)
            Text(time, fontSize = 11.sp, color = Color.LightGray, modifier = Modifier.padding(top = 4.dp))
        }
        
        if (!notif.leido) {
            Box(modifier = Modifier.size(8.dp).background(AppleBlue, CircleShape))
        }
    }
}

package com.kora.app.ui.screens.groups

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.kora.app.data.model.Grupo
import com.kora.app.data.model.MensajeGrupo
import com.kora.app.data.model.RecursoGrupo
import com.kora.app.ui.navigation.*
import com.kora.app.ui.theme.*
import com.kora.app.viewmodel.GruposViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    navController: NavController,
    grupoId: String,
    nombreGrupo: String,
    viewModel: GruposViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val esMaestro = uiState.usuarioActual?.role == "maestro"
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Chat", "Recursos", "Tareas")
    val snackbarHostState = remember { SnackbarHostState() }
    
    var showQrDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    
    val grupoActual = uiState.grupos.find { it.id == grupoId }
    val currentNombre = grupoActual?.nombre ?: nombreGrupo
    val estaActivo = grupoActual?.activo ?: true

    LaunchedEffect(grupoId) {
        viewModel.escucharGrupo(grupoId)
    }

    LaunchedEffect(uiState.uploadSuccess) {
        if (uiState.uploadSuccess) {
            snackbarHostState.showSnackbar("Archivo subido correctamente")
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        containerColor = AppleSystemGray6,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(currentNombre, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            if (!estaActivo) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = AppleRed.copy(0.1f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        "INACTIVO", 
                                        color = AppleRed, 
                                        fontSize = 10.sp, 
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            when(selectedTab) {
                                0 -> "Canal de comunicación"
                                1 -> "Archivos y apuntes"
                                else -> "Asignaciones y proyectos"
                            }, 
                            fontSize = 12.sp, 
                            color = Color.Gray
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = AppleTextBlack)
                    }
                },
                actions = {
                    // Botón de Asistencia
                    IconButton(onClick = { 
                        navController.navigate(Attendance(grupoId, currentNombre))
                    }) {
                        Icon(Icons.Default.HowToReg, "Asistencia", tint = AppleBlue)
                    }

                    if (esMaestro && grupoActual != null) {
                        IconButton(onClick = { showQrDialog = true }) {
                            Icon(Icons.Default.QrCode, "Compartir QR", tint = AppleBlue)
                        }
                    }
                    IconButton(onClick = { 
                        if (grupoId.isNotBlank()) {
                            navController.navigate(GroupMembers(grupoId))
                        }
                    }) {
                        Icon(Icons.Outlined.People, null, tint = AppleTextBlack)
                    }
                    
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, null, tint = AppleTextBlack)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            if (esMaestro) {
                                DropdownMenuItem(
                                    text = { Text(if (estaActivo) "Desactivar grupo" else "Activar grupo") },
                                    onClick = { 
                                        showMenu = false
                                        viewModel.toggleGrupoActivo(grupoId, !estaActivo)
                                    },
                                    leadingIcon = { Icon(if (estaActivo) Icons.Outlined.Lock else Icons.Outlined.LockOpen, null) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Editar nombre") },
                                    onClick = { showMenu = false; showEditNameDialog = true },
                                    leadingIcon = { Icon(Icons.Outlined.Edit, null) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Eliminar grupo", color = Color.Red) },
                                    onClick = { showMenu = false; showDeleteConfirm = true },
                                    leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = Color.Red) }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Abandonar grupo", color = Color.Red) },
                                    onClick = { showMenu = false; showLeaveConfirm = true },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ExitToApp, null, tint = Color.Red) }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        if (!estaActivo && !esMaestro) {
            Box(modifier = Modifier.fillMaxSize().padding(padding).background(Color.White), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Icon(Icons.Default.Lock, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Grupo Inactivo",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppleTextBlack
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "El profesor ha desactivado este grupo temporalmente. No puedes acceder al contenido.",
                        textAlign = TextAlign.Center,
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { navController.popBackStack() },
                        colors = ButtonDefaults.buttonColors(containerColor = AppleTextBlack)
                    ) {
                        Text("Regresar")
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (uiState.isUploading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = AppleBlue)
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.White,
                    contentColor = AppleTextBlack,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = if (esMaestro) AppleBlue else AppleGreen
                        )
                    }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { 
                                if (index == 2) {
                                    navController.navigate(Tasks(grupoId, currentNombre))
                                } else {
                                    selectedTab = index
                                }
                            },
                            text = { Text(title, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> ChatTab(grupoId, viewModel, uiState)
                        1 -> ResourcesTab(grupoId, viewModel, uiState, esMaestro, snackbarHostState)
                    }
                }
            }
        }
    }

    if (showQrDialog && grupoActual != null) {
        QrCodeDialog(grupoActual) { showQrDialog = false }
    }
    
    if (showEditNameDialog) {
        var newName by remember { mutableStateOf(currentNombre) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Editar nombre de la materia") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        viewModel.editarNombreGrupo(grupoId, newName)
                        showEditNameDialog = false
                    }
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar grupo?") },
            text = { Text("Se borrarán todos los mensajes y recursos. Esta acción es definitiva.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminarGrupo(grupoId) {
                        navController.popBackStack()
                    }
                    showDeleteConfirm = false
                }) { Text("Eliminar", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
            }
        )
    }

    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            title = { Text("¿Abandonar grupo?") },
            text = { Text("Dejarás de recibir notificaciones y no podrás ver el contenido.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.abandonarGrupo(grupoId) {
                        navController.popBackStack()
                    }
                    showLeaveConfirm = false
                }) { Text("Abandonar", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
fun QrCodeImage(content: String, size: Int = 512) {
    val bitmap = remember(content) {
        val writer = QRCodeWriter()
        val matrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bmp.setPixel(x, y,
                    if (matrix[x, y]) android.graphics.Color.BLACK
                    else android.graphics.Color.WHITE
                )
            }
        }
        bmp
    }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "QR Code",
        modifier = Modifier.size(280.dp)
    )
}

@Composable
fun QrCodeDialog(grupo: Grupo, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val qrContent = "KORA:${grupo.codigo}"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.White
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.Close, null)
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                Text(
                    text = grupo.nombre,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(32.dp))
                
                QrCodeImage(content = qrContent)
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = "Código: ${grupo.codigo}",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AppleTextBlack
                )
                
                Spacer(modifier = Modifier.height(48.dp))
                
                Button(
                    onClick = {
                        val shareIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "Únete a mi grupo en Kora con el código: ${grupo.codigo}")
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Compartir código"))
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppleTextBlack),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Share, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compartir", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun ChatTab(grupoId: String, viewModel: GruposViewModel, uiState: com.kora.app.viewmodel.GruposUiState) {
    var messageText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.mensajes.size) {
        if (uiState.mensajes.isNotEmpty()) {
            listState.animateScrollToItem(uiState.mensajes.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(uiState.mensajes) { msg ->
                MessageBubble(msg, isMine = msg.senderId == uiState.usuarioActual?.uid)
            }
        }

        Surface(color = Color.White, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).navigationBarsPadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = { Text("Mensaje") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = AppleGrayInput,
                        unfocusedContainerColor = AppleGrayInput,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (messageText.isNotBlank()) {
                            viewModel.enviarMensaje(grupoId, messageText)
                            messageText = ""
                        }
                    },
                    modifier = Modifier.background(AppleTextBlack, CircleShape).size(40.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
fun MessageBubble(msg: MensajeGrupo, isMine: Boolean) {
    val time = msg.timestamp.toDate().let { 
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(it) 
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        if (!isMine) {
            Text(msg.senderName, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(start = 8.dp, bottom = 2.dp))
        }
        Surface(
            color = if (isMine) AppleTextBlack else Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(msg.texto, color = if (isMine) Color.White else AppleTextBlack, fontSize = 15.sp)
                Text(time, color = if (isMine) Color.White.copy(0.6f) else Color.Gray, fontSize = 10.sp, modifier = Modifier.align(Alignment.End))
            }
        }
    }
}

@Composable
fun ResourcesTab(
    grupoId: String, 
    viewModel: GruposViewModel, 
    uiState: com.kora.app.viewmodel.GruposUiState, 
    esMaestro: Boolean,
    snackbarHostState: SnackbarHostState
) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            viewModel.subirRecurso(grupoId, it, "Archivo_${System.currentTimeMillis()}")
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (uiState.recursos.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Outlined.FolderOpen, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                Text("No hay recursos compartidos", color = Color.Gray)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(uiState.recursos) { res ->
                    ModernResourceItem(
                        res = res, 
                        esMaestro = esMaestro,
                        onDelete = { viewModel.eliminarRecurso(grupoId, res.id, res.fileUrl) },
                        snackbarHostState = snackbarHostState
                    )
                }
            }
        }

        if (esMaestro) {
            FloatingActionButton(
                onClick = { launcher.launch("*/*") },
                modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
                containerColor = AppleBlue,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Outlined.FileUpload, null)
            }
        }
    }
}

@Composable
fun ModernResourceItem(
    res: RecursoGrupo, 
    esMaestro: Boolean, 
    onDelete: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showQuickLook by remember { mutableStateOf(false) }
    
    val date = SimpleDateFormat("dd MMM", Locale.getDefault()).format(res.uploadedAt.toDate())
    
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("¿Eliminar archivo?") },
            text = { Text("Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { 
                    onDelete()
                    showDeleteDialog = false
                    scope.launch { snackbarHostState.showSnackbar("Archivo eliminado") }
                }) {
                    Text("Eliminar", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showQuickLook) {
        QuickLookDialog(res) { showQuickLook = false }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f)
            .clickable { showQuickLook = true },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(AppleSystemGray6.copy(alpha = 0.5f), AppleSystemGray6)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Glassmorphism effect background for icon
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.4f))
                        .blur(10.dp)
                )
                
                when (res.fileType) {
                    "image" -> {
                        AsyncImage(
                            model = res.fileUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    "pdf" -> {
                        Icon(Icons.Outlined.PictureAsPdf, null, modifier = Modifier.size(40.dp), tint = Color(0xFFE57373))
                    }
                    else -> {
                        Icon(Icons.AutoMirrored.Outlined.InsertDriveFile, null, modifier = Modifier.size(40.dp), tint = AppleBlue)
                    }
                }
                
                if (esMaestro) {
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(32.dp)
                            .background(Color.White.copy(alpha = 0.7f), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp), tint = Color.Red)
                    }
                }
            }
            
            Column(
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = res.fileName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = AppleTextBlack
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(date, fontSize = 11.sp, color = Color.Gray)
                    Icon(
                        Icons.Outlined.FileDownload, 
                        null, 
                        modifier = Modifier.size(16.dp), 
                        tint = AppleBlue
                    )
                }
            }
        }
    }
}

@Composable
fun QuickLookDialog(res: RecursoGrupo, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black.copy(alpha = 0.9f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Main Content
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (res.fileType == "image") {
                        AsyncImage(
                            model = res.fileUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                if (res.fileType == "pdf") Icons.Outlined.PictureAsPdf else Icons.AutoMirrored.Outlined.InsertDriveFile,
                                null,
                                modifier = Modifier.size(120.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                res.fileName,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp)
                            )
                        }
                    }
                }

                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .statusBarsPadding(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.background(Color.White.copy(0.2f), CircleShape)) {
                        Icon(Icons.Default.Close, null, tint = Color.White)
                    }
                    
                    Text(
                        "Quick Look",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    
                    IconButton(
                        onClick = {
                            val request = DownloadManager.Request(Uri.parse(res.fileUrl))
                                .setTitle(res.fileName)
                                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, res.fileName)
                                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                            dm.enqueue(request)
                            onDismiss()
                        },
                        modifier = Modifier.background(AppleBlue, CircleShape)
                    ) {
                        Icon(Icons.Outlined.FileDownload, null, tint = Color.White)
                    }
                }
                
                // Footer Info
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(24.dp)
                        .navigationBarsPadding(),
                    color = Color.White.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.fileName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("Subido el ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(res.uploadedAt.toDate())}", color = Color.White.copy(0.6f), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

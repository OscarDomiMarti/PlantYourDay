package cat.oscar.plantyourday.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import cat.oscar.plantyourday.data.CreateUserRequest
import cat.oscar.plantyourday.R
import cat.oscar.plantyourday.ui.viewmodel.AdminViewModel
import cat.oscar.plantyourday.ui.viewmodel.AdminViewModelFactory
import coil.compose.AsyncImage
import cat.oscar.plantyourday.ui.components.UserPhotoImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import androidx.lifecycle.viewmodel.compose.viewModel

// Data Models
data class Tutor(val id: String, val nombre: String, val foto: String?) {
    override fun equals(other: Any?) = other is Tutor && id == other.id
    override fun hashCode() = id.hashCode()
}

data class AlumnoAdmin(val id: String, val nombre: String, val foto: String?) {
    override fun equals(other: Any?) = other is AlumnoAdmin && id == other.id
    override fun hashCode() = id.hashCode()
}

private const val DEFAULT_PROFILE_IMAGE_URL =
    "https://wallpapers.com/images/hd/blank-default-pfp-wue0zko1dfxs9z2c.jpg"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(onLogout: () -> Unit) {
    val context = LocalContext.current
    val viewModel: AdminViewModel = viewModel(factory = AdminViewModelFactory(context))

    val isLoading by viewModel.isLoading.collectAsState()
    val isSavingAsignaciones by viewModel.isSavingAsignaciones.collectAsState()
    val isCreatingUser by viewModel.isCreatingUser.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var mostrarDialogoCrear by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.cargarDatos()
    }

    var tutorSeleccionado by remember { mutableStateOf<Tutor?>(null) }
    var mostrarDialogo by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.admin_panel)) },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.ExitToApp, contentDescription = stringResource(R.string.logout_desc), tint = Color.Red)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { mostrarDialogoCrear = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = stringResource(R.string.create_user_desc), tint = Color.White)
            }
        },
        containerColor = Color(0xFFF0F4F8)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // ── Saludo superior ──
            Text(
                text = stringResource(R.string.hello_user, viewModel.nombreAdmin),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2D3748),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
            )

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            errorMessage?.let { mensaje ->
                Text(
                    text = mensaje,
                    color = Color.Red,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Text(
                text = stringResource(R.string.tutor_management),
                style = MaterialTheme.typography.headlineSmall,
                color = Color(0xFF2D3748),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // ── Cuadrícula de 2 columnas ──
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(viewModel.listaTutores.size) { index ->
                    val tutor = viewModel.listaTutores[index]
                    val alumnosDelTutor = viewModel.asignaciones[tutor.id] ?: emptyList()

                    ItemTutorAdmin(
                        tutor = tutor,
                        cantidadAlumnos = alumnosDelTutor.size,
                        onClick = {
                            tutorSeleccionado = tutor
                            mostrarDialogo = true
                        }
                    )
                }
            }
        }
    }

    if (mostrarDialogo && tutorSeleccionado != null) {
        val tutor = tutorSeleccionado!!

        DialogGestionarAlumnos(
            tutor = tutor,
            todosLosAlumnos = viewModel.todosLosAlumnos,
            alumnosAsignados = viewModel.asignaciones[tutor.id] ?: emptyList(),
            isSaving = isSavingAsignaciones,
            onDismiss = {
                if (!isSavingAsignaciones) {
                    mostrarDialogo = false
                }
            },
            onGuardar = { alumnosIdsFinales ->
                viewModel.guardarAsignaciones(tutor.id, alumnosIdsFinales) {
                    mostrarDialogo = false
                }
            }
        )
    }

    if (mostrarDialogoCrear) {
        DialogCreateUser(
            isSaving = isCreatingUser,
            onDismiss = { if (!isCreatingUser) mostrarDialogoCrear = false },
            onSave = { request ->
                viewModel.crearUsuario(request) {
                    mostrarDialogoCrear = false
                }
            }
        )
    }
}

@Composable
fun ItemTutorAdmin(tutor: Tutor, cantidadAlumnos: Int, onClick: () -> Unit) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            UserPhotoImage(
                photo = tutor.foto,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.LightGray)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = tutor.nombre,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2
            )
            Text(
                text = stringResource(R.string.students_assigned, cantidadAlumnos),
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun DialogGestionarAlumnos(
    tutor: Tutor,
    todosLosAlumnos: List<AlumnoAdmin>,
    alumnosAsignados: List<AlumnoAdmin>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onGuardar: (List<String>) -> Unit
) {
    var alumnosLocales by remember { mutableStateOf(alumnosAsignados.toSet()) }
    var searchQuery by remember { mutableStateOf("") }

    val alumnosFiltrados by remember {
        derivedStateOf {
            if (searchQuery.isBlank()) todosLosAlumnos
            else todosLosAlumnos.filter { it.nombre.contains(searchQuery, ignoreCase = true) }
        }
    }

    LaunchedEffect(alumnosAsignados) {
        alumnosLocales = alumnosAsignados.toSet()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(500.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.tutor_students, tutor.nombre),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.search_user_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = alumnosFiltrados,
                        key = { alumno -> alumno.id }
                    ) { alumno ->
                        val estaAsignado = alumnosLocales.any { it.id == alumno.id }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (estaAsignado) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable {
                                    alumnosLocales = if (estaAsignado) {
                                        alumnosLocales.filterNot { it.id == alumno.id }.toSet()
                                    } else {
                                        alumnosLocales + alumno
                                    }
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                UserPhotoImage(
                                    photo = alumno.foto,
                                    modifier = Modifier.size(40.dp).clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(alumno.nombre, style = MaterialTheme.typography.bodyLarge)
                            }

                            if (estaAsignado) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = stringResource(R.string.assigned_desc),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        onGuardar(alumnosLocales.map { it.id })
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSaving
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text(stringResource(R.string.save_and_close))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogCreateUser(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (CreateUserRequest) -> Unit
) {
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()

    var name         by remember { mutableStateOf("") }
    var surname      by remember { mutableStateOf("") }
    var username     by remember { mutableStateOf("") }
    var password     by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(2) }
    var expanded     by remember { mutableStateOf(false) }
    var birthday     by remember { mutableStateOf("") }

    // Foto: URI para preview y base64 para enviar a la API
    var photoUri    by remember { mutableStateOf<Uri?>(null) }
    var photoBase64 by remember { mutableStateOf("") }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    val roles = listOf(
        Triple(0, stringResource(R.string.role_admin),  stringResource(R.string.role_admin_desc)),
        Triple(1, stringResource(R.string.role_tutor),  stringResource(R.string.role_tutor_desc)),
        Triple(2, stringResource(R.string.role_student), stringResource(R.string.role_student_desc))
    )
    val selectedRoleLabel = roles.first { it.first == selectedRole }.second
    val formValida = name.isNotBlank() && username.isNotBlank() && password.isNotBlank()

    // Procesa URI -> bitmap 400x400 -> base64 en hilo IO con decode sampleado para evitar OOM
    fun processPhoto(uri: Uri) {
        scope.launch {
            isProcessingPhoto = true
            try {
                photoBase64 = withContext(Dispatchers.IO) {
                    try {
                        val resolver = context.contentResolver

                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

                        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext ""

                        val reqSize = 400
                        var inSampleSize = 1
                        var halfWidth = bounds.outWidth / 2
                        var halfHeight = bounds.outHeight / 2

                        while (halfWidth / inSampleSize >= reqSize && halfHeight / inSampleSize >= reqSize) {
                            inSampleSize *= 2
                        }

                        val decodeOpts = BitmapFactory.Options().apply {
                            this.inSampleSize = inSampleSize.coerceAtLeast(1)
                        }

                        val sampled = resolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, decodeOpts)
                        } ?: return@withContext ""

                        val scaled = Bitmap.createScaledBitmap(sampled, 400, 400, true)
                        if (scaled != sampled) sampled.recycle()

                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
                        scaled.recycle()

                        "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    } catch (_: Throwable) {
                        ""
                    }
                }
            } finally {
                isProcessingPhoto = false
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {

                Text(
                    text = stringResource(R.string.create_new_user),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.required_fields),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 2.dp, bottom = 16.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Name (obligatorio)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.name_required)) },
                        singleLine = true,
                        isError = name.isBlank(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Surname (opcional)
                    OutlinedTextField(
                        value = surname,
                        onValueChange = { surname = it },
                        label = { Text(stringResource(R.string.surname_optional)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Username (obligatorio)
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(stringResource(R.string.username_required)) },
                        singleLine = true,
                        isError = username.isBlank(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Password (obligatorio)
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.password_required)) },
                        singleLine = true,
                        isError = password.isBlank(),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Role (obligatorio)
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedRoleLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.role_required)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            roles.forEach { (roleId, label, _) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = { selectedRole = roleId; expanded = false },
                                    trailingIcon = {
                                        if (selectedRole == roleId)
                                            Icon(Icons.Default.Check, contentDescription = null)
                                    }
                                )
                            }
                        }
                    }

                    // Birthday (opcional)
                    OutlinedTextField(
                        value = birthday,
                        onValueChange = { birthday = it },
                        label = { Text(stringResource(R.string.birthday_optional)) },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.date_format_hint)) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Photo picker (opcional)
                    PhotoPickerButton(
                        photoUri = photoUri,
                        isProcessing = isProcessingPhoto,
                        onPhotoSelected = { uri ->
                            photoUri = uri
                            processPhoto(uri)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        onSave(
                            CreateUserRequest(
                                name     = name.trim(),
                                surname  = surname.trim(),
                                username = username.trim(),
                                password = password,
                                role     = selectedRole,
                                photo    = photoBase64,
                                birthday = birthday.trim()
                            )
                        )
                    },
                    enabled  = !isSaving && !isProcessingPhoto && formValida,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier    = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color       = Color.White
                        )
                    } else {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    }
}

// ── Composable: selector de foto (cámara / galería) ─────────────────────────
@Composable
private fun PhotoPickerButton(
    photoUri: Uri?,
    isProcessing: Boolean,
    onPhotoSelected: (Uri) -> Unit
) {
    val context = LocalContext.current
    var showMenu      by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Launcher: cámara (TakePicture)
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) tempCameraUri?.let { onPhotoSelected(it) }
    }

    // Launcher: galería
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { onPhotoSelected(it) } }

    // Launcher: permiso cámara
    val cameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val file = File.createTempFile("photo_", ".jpg", context.cacheDir)
            val uri  = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.photo_optional),
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFF0F0F0))
                .clickable { showMenu = true },
            contentAlignment = Alignment.Center
        ) {
            when {
                isProcessing -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.processing), style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    }
                }
                photoUri != null -> {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = stringResource(R.string.photo_preview_desc),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    // Icono de editar encima
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.AddAPhoto,
                            contentDescription = stringResource(R.string.change_photo_desc),
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                else -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.AddAPhoto,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.tap_to_select_photo), color = Color.Gray, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    // Popup cámara / galería
    if (showMenu) {
        AlertDialog(
            onDismissRequest = { showMenu = false },
            title = { Text(stringResource(R.string.select_photo)) },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            showMenu = false
                            cameraPermission.launch(android.Manifest.permission.CAMERA)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.camera))
                    }
                    TextButton(
                        onClick = {
                            showMenu = false
                            galleryLauncher.launch("image/*")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.gallery))
                    }
                }
            },
            confirmButton = {}
        )
    }
}


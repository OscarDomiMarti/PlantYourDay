package cat.oscar.trans

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cat.oscar.plantyourday.R
import cat.oscar.trans.ui.theme.TransTheme
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TransTheme {
                TransApp()
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun TransApp() {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.HOME) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach { destination ->
                item(
                    icon = {
                        Icon(
                            destination.icon,
                            contentDescription = destination.label
                        )
                    },
                    label = { Text(destination.label) },
                    selected = destination == currentDestination,
                    onClick = { currentDestination = destination }
                )
            }
        }
    ) {
        when (currentDestination) {
            AppDestinations.HOME -> MainLayout()
            AppDestinations.FAVORITES -> PantallaGenerica("Tus Favoritos")
            AppDestinations.PROFILE -> PantallaGenerica("Tu Perfil")
        }
    }
}

@Composable
fun PantallaGenerica(titulo: String) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = titulo)
    }
}

enum class AppDestinations(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Home", Icons.Default.Home),
    FAVORITES("Favorites", Icons.Default.Favorite),
    PROFILE("Profile", Icons.Default.AccountBox),
}

@Composable
fun SelectorDeEstado(
    estadoActual: Int,
    onSeleccion: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // VERDE
        BotonColor(
            texto = "",
            colorFondo = Color(0xFF4CAF50),
            icono = Icons.Default.Check,
            seleccionado = estadoActual == 1,
            onClick = { onSeleccion(1) }
        )
        // ROJO
        BotonColor(
            texto = "",
            colorFondo = Color(0xFFE53935),
            icono = Icons.Default.Close,
            seleccionado = estadoActual == 2,
            onClick = { onSeleccion(2) }
        )
        // AMARILLO
        BotonColor(
            texto = "",
            colorFondo = Color(0xFFFFC107),
            icono = Icons.Default.Warning,
            seleccionado = estadoActual == 3,
            onClick = { onSeleccion(3) }
        )
    }
}

@Composable
fun BotonColor(texto: String, colorFondo: Color, icono: ImageVector, seleccionado: Boolean, onClick: () -> Unit) {
    val colorReal = if (seleccionado) colorFondo else colorFondo.copy(alpha = 0.3f)
    val anchoBorde = if (seleccionado) 2.dp else 0.dp
    val colorBorde = if (seleccionado) Color.Black else Color.Transparent

    androidx.compose.material3.Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = colorReal),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(45.dp)
            .border(anchoBorde, colorBorde, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
    ) {
        Icon(imageVector = icono, contentDescription = null, tint = Color.Black, modifier = Modifier.padding(end = 8.dp))
        Text(text = texto, color = Color.Black, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun MainLayout() {
    val pagerState = rememberPagerState(pageCount = { 24 })
    val coroutineScope = rememberCoroutineScope()
    val idsPictogramas = remember { listOf(6976, 2552, 3233, 5440, 7000, 8000, 9000, 10000) }

    // 0 = Nada, 1 = Verde, 2 = Rojo, 3 = Amarillo
    val estadosDeLasHoras = remember {
        mutableStateListOf<Int>().apply {
            repeat(24) { add(0) }
        }
    }

    Scaffold(
        content = { paddingValues ->
            Row(
                modifier = Modifier.fillMaxSize().padding(paddingValues).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // --- COLUMNA IZQUIERDA (IMAGEN) ---
                // He bajado el weight a 0.6f para hacerla más estrecha
                Column(modifier = Modifier.weight(0.7f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.jardi),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                VerticalDivider(thickness = 1.dp, color = Color.Gray)

                // --- COLUMNA CENTRAL (INTERACTIVA) ---
                Box(modifier = Modifier.weight(1.5f).fillMaxHeight()) {

                    // LÓGICA DE BLOQUEO DE SCROLL
                    // Si está completada, userScrollEnabled = true, sino false
                    val paginaActual = pagerState.currentPage
                    val tareaCompletada = estadosDeLasHoras[paginaActual] != 0

                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        // IMPORTANTE: Bloqueamos scroll manual si no está completada
                        userScrollEnabled = tareaCompletada
                    ) { page ->
                        val pId = idsPictogramas[page % idsPictogramas.size]

                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            FilaImagenConHora(
                                hora = "$page:00",
                                pictogramaId = pId,
                                estadoActual = estadosDeLasHoras[page],
                                onEstadoChange = { nuevoEstado ->
                                    estadosDeLasHoras[page] = nuevoEstado
                                }
                            )
                        }
                    }

                    // Flecha ARRIBA
                    if (pagerState.currentPage > 0) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            },
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, null, modifier = Modifier.size(64.dp))
                        }
                    }

                    // Flecha ABAJO
                    if (pagerState.currentPage < 23) {
                        if (tareaCompletada) {
                            IconButton(
                                onClick = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                },
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Siguiente",
                                    modifier = Modifier.size(64.dp),
                                    tint = Color.Black
                                )
                            }
                        } else {
                            Text(
                                text = "Selecciona una opción",
                                color = Color.Gray,
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp)
                            )
                        }
                    }
                }

                VerticalDivider(thickness = 1.dp, color = Color.Gray)

                // --- NUEVA COLUMNA DERECHA (LISTA NO INTERACTIVA) ---
                // Mismo weight que la izquierda para equilibrar, o ajusta según prefieras
                Column(
                    modifier = Modifier
                        .weight(0.35f)
                        .fillMaxHeight()
                        .padding(start = 8.dp),
                    verticalArrangement = Arrangement.Top
                ) {
                    Text(
                        text = "Agenda del día",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Iteramos las 24 horas
                        items(24) { index ->
                            val pId = idsPictogramas[index % idsPictogramas.size]

                            // Elemento visual de la lista
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color.LightGray, androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$index:00",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.width(45.dp) // Ancho fijo para alinear
                                )

                                AsyncImage(
                                    model = "https://api.arasaac.org/v1/pictograms/$pId?color=true&backgroundColor=%23ffffff&download=false",
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp),
                                    placeholder = painterResource(R.drawable.jardi),
                                    error = painterResource(R.drawable.jardi)
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun FilaImagenConHora(
    hora: String,
    pictogramaId: Int,
    estadoActual: Int,
    onEstadoChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Reducido un poco para que quepa bien con la nueva columna
    val sizeImagen = 220.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = hora,
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            AsyncImage(
                model = "https://api.arasaac.org/v1/pictograms/$pictogramaId?color=true&backgroundColor=%23000000&download=false",
                contentDescription = "Tarea",
                modifier = Modifier.size(sizeImagen),
                placeholder = painterResource(R.drawable.jardi),
                error = painterResource(R.drawable.jardi)
            )

            SelectorDeEstado(
                estadoActual = estadoActual,
                onSeleccion = onEstadoChange,
                modifier = Modifier
                    .padding(start = 16.dp)
                    .width(240.dp)
            )
        }
    }
}

@Composable
fun Modifier.simpleVerticalScrollbar(
    state: LazyListState,
    width: Dp = 4.dp
): Modifier {
    return this.drawWithContent {
        drawContent()

        val firstVisibleElementIndex = state.layoutInfo.visibleItemsInfo.firstOrNull()?.index
        if (firstVisibleElementIndex != null) {
            val elementCount = state.layoutInfo.totalItemsCount
            val viewPortHeight = size.height
            val scrollbarHeight = viewPortHeight / elementCount * state.layoutInfo.visibleItemsInfo.size
            val scrollbarOffsetY = viewPortHeight / elementCount * state.firstVisibleItemIndex

            drawRect(
                color = Color.Gray.copy(alpha = 0.5f),
                topLeft = Offset(size.width - width.toPx(), scrollbarOffsetY),
                size = Size(width.toPx(), scrollbarHeight)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    TransTheme {
    }
}
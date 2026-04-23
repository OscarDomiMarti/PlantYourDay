package cat.oscar.plantyourday.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import cat.oscar.plantyourday.R
import coil.compose.AsyncImage

@Composable
fun FilaImagenConHora(
    hora: String,
    pictogramaId: Int,
    estadoActual: Int,
    onEstadoChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPopup by remember { mutableStateOf(false) }
    val blurRadius by animateDpAsState(if (showPopup) 10.dp else 0.dp, label = "blur")

    if (showPopup) {
        Dialog(
            onDismissRequest = { showPopup = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth(0.85f).fillMaxHeight(0.6f),
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(stringResource(R.string.other_options), style = MaterialTheme.typography.headlineSmall)
                    LazyRow(
                        modifier = Modifier.padding(vertical = 30.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(listOf(2260, 2262, 2264, 2266, 2268)) { id ->
                            AsyncImage(
                                model = "https://api.arasaac.org/v1/pictograms/$id?color=true",
                                contentDescription = null,
                                modifier = Modifier
                                    .size(110.dp)
                                    .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp))
                                    .clickable { showPopup = false }
                            )
                        }
                    }
                    Button(onClick = { showPopup = false }) {
                        Text(stringResource(R.string.close))
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().blur(blurRadius),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(hora, style = MaterialTheme.typography.displayLarge)
        Spacer(modifier = Modifier.height(20.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AsyncImage(
                model = "https://api.arasaac.org/v1/pictograms/$pictogramaId?color=true",
                contentDescription = null,
                modifier = Modifier.size(280.dp).clickable { showPopup = true }
            )
            Spacer(modifier = Modifier.width(30.dp))

            SelectorDeEstado(
                estadoActual = estadoActual,
                onSeleccion = onEstadoChange
            )
        }
    }
}
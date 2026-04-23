package cat.oscar.plantyourday.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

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
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(45.dp)
            .border(anchoBorde, colorBorde, RoundedCornerShape(12.dp))
    ) {
        Icon(imageVector = icono, contentDescription = null, tint = Color.Black, modifier = Modifier.padding(end = 8.dp))
        Text(text = texto, color = Color.Black, style = MaterialTheme.typography.titleMedium)
    }
}

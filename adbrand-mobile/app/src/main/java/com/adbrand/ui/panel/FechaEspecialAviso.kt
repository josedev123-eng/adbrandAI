package com.adbrand.ui.panel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adbrand.core.theme.SuperficieBlanca
import com.adbrand.core.theme.TextoPrincipal
import com.adbrand.core.theme.TextoSecundario
import com.adbrand.core.theme.VioletaAdbrand
import com.adbrand.ui.panel.viewmodel.FechaEspecialViewModel

// HU 35: tarjeta del Inicio cuando faltan 15 días o menos para un festivo de su rubro y no tiene encendida la función.
@Composable
fun FechaEspecialAviso(viewModel: FechaEspecialViewModel = viewModel()) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    val fecha = estado.fecha ?: return

    if (estado.listo) {
        Surface(shape = RoundedCornerShape(16.dp), color = SuperficieBlanca, border = BorderStroke(1.dp, VioletaAdbrand),
            modifier = Modifier.fillMaxWidth()) {
            Text(
                "✅ Listo: te avisaremos cuando tu anuncio para ${fecha.nombre} esté preparado.",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = TextoPrincipal
            )
        }
        return
    }

    Surface(shape = RoundedCornerShape(16.dp), color = SuperficieBlanca, border = BorderStroke(1.dp, VioletaAdbrand),
        modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (estado.dias <= 0) "🎁 Hoy es ${fecha.nombre}. ¿Quieres que preparemos tu anuncio?"
                else "🎁 Faltan ${estado.dias} ${if (estado.dias == 1L) "día" else "días"} para ${fecha.nombre}. ¿Quieres que preparemos tu anuncio?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextoPrincipal
            )
            Text(
                "La IA lo prepara con tu marca y lo que vas a vender. Te avisamos cuando esté listo para revisarlo.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario
            )
            // Aviso de gasto en tono amarillo y letra pequeña.
            Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFEF3C7)) {
                Text(
                    "⚠ Esto gastará tokens de tu plan.",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF92400E)
                )
            }
            estado.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = viewModel::prepararlo, enabled = !estado.guardando) { Text("Sí, prepáralo") }
                TextButton(onClick = viewModel::cerrar) { Text("Cerrar") }
            }
        }
    }

    if (estado.pidiendoProducto) {
        var descripcion by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::omitirProducto,
            title = { Text("¿Qué vas a vender este día?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Para ${fecha.nombre}. La foto del producto la puedes agregar desde la web, en el Calendario.",
                        style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
                    OutlinedTextField(
                        value = descripcion,
                        onValueChange = { descripcion = it.take(150) },
                        placeholder = { Text("Ej.: Kit de labiales a S/ 49") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.guardarProducto(descripcion) }, enabled = descripcion.isNotBlank() && !estado.guardando) {
                    Text("Guardar")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::omitirProducto) { Text("Ahora no") } }
        )
    }
}

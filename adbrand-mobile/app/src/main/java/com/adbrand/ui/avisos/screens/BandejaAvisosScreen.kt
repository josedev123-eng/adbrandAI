package com.adbrand.ui.avisos.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adbrand.core.theme.BordeSuave
import com.adbrand.core.theme.ErrorRojo
import com.adbrand.core.theme.FondoClaro
import com.adbrand.core.theme.IndigoAdbrand
import com.adbrand.core.theme.SuperficieBlanca
import com.adbrand.core.theme.TextoSecundario
import com.adbrand.domain.model.AvisoUsuario
import com.adbrand.ui.avisos.viewmodel.BandejaAvisosViewModel

// Ícono del aviso según su tipo (los mismos de la web).
private fun iconoDe(tipo: String): String = when (tipo) {
    "ANUNCIO_SUGERIDO" -> "✨"
    "CAMPANA", "PUBLICAR_HOY" -> "📅"
    "SUSCRIPCION" -> "⏳"
    "TOKENS" -> "⚡"
    "PAGO" -> "✅"
    "MODERACION" -> "🛡️"
    "CUENTA" -> "⚠️"
    else -> "🔔"
}

// "2026-12-20T10:00:00" → "20/12 10:00".
internal fun fechaCortaAviso(fecha: String): String {
    val partes = fecha.split("T")
    val dia = partes.getOrNull(0)?.split("-") ?: return fecha
    val hora = partes.getOrNull(1)?.take(5).orEmpty()
    return if (dia.size == 3) "${dia[2]}/${dia[1]} $hora".trim() else fecha
}

// La campanita de la barra de arriba de Inicio, con el número de avisos sin leer.
@Composable
fun BotonCampana(alAbrir: () -> Unit, viewModel: BandejaAvisosViewModel = viewModel(key = "campana-inicio")) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    val sinLeer = estado.bandeja.sinLeer
    Box {
        IconButton(
            onClick = alAbrir,
            modifier = Modifier
                .testTag("boton-campana")
                .semantics { contentDescription = if (sinLeer > 0) "Avisos: $sinLeer sin leer" else "Avisos" }
        ) {
            Icon(Icons.Filled.Notifications, contentDescription = null, tint = IndigoAdbrand)
        }
        if (sinLeer > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(ErrorRojo),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (sinLeer > 9) "9+" else sinLeer.toString(),
                    color = SuperficieBlanca,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// La lista de avisos: tocar uno lo marca leído y lleva a su pantalla.
@Composable
fun BandejaAvisosScreen(
    alVolver: () -> Unit,
    alAbrirPantalla: (String?) -> Unit,
    viewModel: BandejaAvisosViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoClaro)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            IconButton(onClick = alVolver) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text("Avisos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (estado.bandeja.sinLeer > 0) {
                TextButton(onClick = viewModel::leerTodos) { Text("Marcar todos como leídos") }
            }
        }
        estado.error?.let {
            Text(it, color = ErrorRojo, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
        }
        if (!estado.cargando && estado.bandeja.avisos.isEmpty() && estado.error == null) {
            Text(
                "No tienes avisos todavía.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextoSecundario,
                modifier = Modifier.padding(16.dp)
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(estado.bandeja.avisos, key = { it.id }) { aviso ->
                TarjetaAviso(aviso) {
                    viewModel.abrir(aviso)
                    alAbrirPantalla(aviso.pantalla)
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun TarjetaAviso(aviso: AvisoUsuario, alTocar: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = alTocar),
        shape = RoundedCornerShape(14.dp),
        color = if (aviso.leido) SuperficieBlanca else IndigoAdbrand.copy(alpha = 0.07f),
        border = androidx.compose.foundation.BorderStroke(1.dp, BordeSuave)
    ) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(iconoDe(aviso.tipo), fontSize = 20.sp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(
                    (if (aviso.leido) "" else "● ") + aviso.titulo,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(aviso.cuerpo, style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
                Text(fechaCortaAviso(aviso.fecha), style = MaterialTheme.typography.labelSmall, color = TextoSecundario)
            }
        }
    }
}

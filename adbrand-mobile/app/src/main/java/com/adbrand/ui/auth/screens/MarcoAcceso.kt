package com.adbrand.ui.auth.screens

import com.adbrand.core.theme.VioletaAdbrand
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.adbrand.core.theme.Blanco
import com.adbrand.core.theme.BlancoSuave
import com.adbrand.core.theme.CoralSobreMarca
import com.adbrand.core.theme.DegradadoAcceso
import com.adbrand.core.theme.FondoClaro
import com.adbrand.ui.components.LogoApp
import com.adbrand.ui.components.SLOGAN_ADBRAND

// Pantallas de cuenta del móvil (login, crear cuenta y recuperar contraseña): la misma idea que la web
// en dos mitades, adaptada al celular. Arriba un encabezado con el degradado de la marca y abajo el
// formulario en una tarjeta que sube encima del encabezado. Solo es diseño: la lógica sigue en los ViewModel.
@Composable
internal fun MarcoAcceso(
    encabezado: @Composable ColumnScope.() -> Unit,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoClaro)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DegradadoAcceso)
            ) {
                FormasDeFondo()
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 64.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = encabezado
                )
            }
            // La tarjeta del formulario sube 40 dp sobre el encabezado.
            Column(
                modifier = Modifier
                    .offset(y = (-40).dp)
                    .padding(horizontal = 18.dp),
                content = contenido
            )
        }
    }
}

// Logo, nombre y slogan en blanco sobre el degradado.
@Composable
internal fun MarcaSobreDegradado(etiqueta: String? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LogoApp(tamano = 44.dp, sombra = false)
        Column {
            Text(
                text = buildAnnotatedString {
                    append("AdBrand")
                    withStyle(SpanStyle(color = CoralSobreMarca)) { append(".AI") }
                },
                style = MaterialTheme.typography.titleLarge,
                color = Blanco,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = etiqueta ?: SLOGAN_ADBRAND,
                style = MaterialTheme.typography.bodySmall,
                color = BlancoSuave
            )
        }
    }
}

// Círculos suaves de adorno (quietos: no gastan batería ni molestan a quien quitó las animaciones).
@Composable
private fun BoxScope.FormasDeFondo() {
    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 70.dp, y = (-60).dp)
            .size(200.dp)
            .background(Color.White.copy(alpha = 0.10f), CircleShape)
    )
    Box(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .offset(x = (-50).dp, y = 60.dp)
            .size(170.dp)
            .background(VioletaAdbrand.copy(alpha = 0.30f), CircleShape)
    )
}

// Título grande y subtítulo del encabezado.
@Composable
internal fun TituloSobreDegradado(titulo: String, subtitulo: String) {
    Spacer(modifier = Modifier.height(14.dp))
    Text(text = titulo, style = MaterialTheme.typography.headlineMedium, color = Blanco)
    Text(text = subtitulo, style = MaterialTheme.typography.bodyMedium, color = BlancoSuave)
}

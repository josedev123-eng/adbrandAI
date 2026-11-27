package com.adbrand.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adbrand.core.theme.ExitoSuave
import com.adbrand.core.theme.ExitoVerde
import com.adbrand.core.theme.TextoSecundario
import com.adbrand.core.theme.VioletaAdbrand

// Candado de las funciones que dependen del plan (reemplaza al emoji 🔒), igual que en la web.
// - Cerrado: tu plan no la incluye. El botón dice en qué plan está y lleva a Planes.
// - Abierto (verde): tu plan sí la incluye. Al aparecer, el candado gira un poco al abrirse.

/** Botón de una función que tu plan no incluye: candado cerrado y "Disponible en … · Mejorar plan". */
@Composable
fun BotonBloqueadoPorPlan(texto: String, plan: String, alPresionar: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = alPresionar,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Filled.Lock, contentDescription = "Bloqueado", tint = TextoSecundario, modifier = Modifier.size(18.dp))
            Column {
                Text(texto, style = MaterialTheme.typography.labelLarge)
                Text(
                    "Disponible en $plan · Mejorar plan",
                    style = MaterialTheme.typography.bodySmall,
                    color = VioletaAdbrand,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** Etiqueta verde "Incluido en tu plan …" con el candado abierto. */
@Composable
fun IncluidoEnPlan(plan: String? = null) {
    // El candado entra girado (como recién abierto) y vuelve a su sitio con un rebote corto.
    val giro = remember { Animatable(-35f) }
    LaunchedEffect(Unit) {
        giro.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Surface(shape = RoundedCornerShape(50), color = ExitoSuave) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Filled.LockOpen,
                contentDescription = null,
                tint = ExitoVerde,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(giro.value)
            )
            Text(
                if (plan != null) "Incluido en tu plan $plan" else "Incluido en tu plan",
                style = MaterialTheme.typography.labelMedium,
                color = ExitoVerde,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

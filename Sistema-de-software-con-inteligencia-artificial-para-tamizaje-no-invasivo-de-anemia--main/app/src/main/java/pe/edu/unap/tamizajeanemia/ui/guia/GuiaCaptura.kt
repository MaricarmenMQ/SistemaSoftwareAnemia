package pe.edu.unap.tamizajeanemia.ui.guia

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pe.edu.unap.tamizajeanemia.ia.Modalidad
import pe.edu.unap.tamizajeanemia.ui.tema.LocalColoresRiesgo

/** Contenido de la guía de cada zona: pasos a seguir y errores que invalidan la foto. */
data class ContenidoGuia(val resumen: String, val pasos: List<String>, val evitar: List<String>)

val Modalidad.guiaCaptura: ContenidoGuia
    get() = when (this) {
        Modalidad.CONJUNTIVA -> ContenidoGuia(
            resumen = "Se analiza la parte interna rosada del párpado inferior.",
            pasos = listOf(
                "Pida al niño que mire hacia arriba (puede sostenerlo la madre).",
                "Con el pulgar, baje suavemente el párpado inferior hasta ver la franja rosada.",
                "Ubique esa franja dentro del recuadro, a unos 10–15 cm del ojo.",
                "Use luz natural indirecta o la luz LED neutra; mantenga el celular firme.",
            ),
            evitar = listOf(
                "Flash directo o reflejos brillantes sobre el ojo.",
                "Que el recuadro muestre la pupila o las pestañas en vez de la conjuntiva.",
                "Fotos con el niño llorando: el ojo se enrojece y altera el color.",
            ),
        )
        Modalidad.PALMA -> ContenidoGuia(
            resumen = "Se analiza el color de la piel en el centro de la palma.",
            pasos = listOf(
                "Pida que abra la mano con la palma hacia arriba y los dedos juntos.",
                "Apoye el dorso sobre una superficie lisa y clara.",
                "Llene el recuadro con el centro de la palma, a unos 20 cm.",
                "Use la misma luz en todas las fotos de la jornada.",
            ),
            evitar = listOf(
                "Manos frías, sucias, mojadas o recién frotadas (cambia el color).",
                "Sombras de su propia mano o del celular sobre la palma.",
                "Mano empuñada o muy estirada: la piel se blanquea.",
            ),
        )
        Modalidad.UNA -> ContenidoGuia(
            resumen = "Se analiza el color del lecho ungueal (bajo la uña).",
            pasos = listOf(
                "Elija el dedo índice o medio, sin esmalte ni suciedad.",
                "Apoye el dedo estirado y relajado sobre una superficie clara.",
                "Acerque la cámara hasta que una sola uña llene el recuadro.",
                "Espere a que la cámara enfoque antes de tomar la foto.",
            ),
            evitar = listOf(
                "Presionar el dedo o la uña: la sangre se retira y la uña palidece.",
                "Esmalte, tierra o heridas en la uña.",
                "Fotos borrosas por estar demasiado cerca.",
            ),
        )
    }

/**
 * Guía ilustrada que se muestra antes de cada foto (y desde el botón «?» de la cámara). Las
 * ilustraciones se dibujan con código: no ocupan espacio ni requieren internet.
 */
@Composable
fun GuiaCaptura(modalidad: Modalidad, onContinuar: () -> Unit, modifier: Modifier = Modifier) {
    val guia = modalidad.guiaCaptura
    Column(modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Ilustracion(modalidad, Modifier.fillMaxWidth().aspectRatio(1.5f))
            Text(guia.resumen, style = MaterialTheme.typography.titleMedium)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cómo tomar la foto", style = MaterialTheme.typography.titleSmall)
                    guia.pasos.forEachIndexed { i, paso -> Paso(i + 1, paso) }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Evite", style = MaterialTheme.typography.titleSmall)
                    guia.evitar.forEach { Evitar(it) }
                }
            }
        }
        Button(
            onClick = onContinuar,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp),
        ) { Text("Entendido, abrir cámara") }
    }
}

@Composable
private fun Paso(numero: Int, texto: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) { Text("$numero", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary) }
        Spacer(Modifier.width(10.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Evitar(texto: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(Icons.Filled.Close, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

// --- Ilustraciones -------------------------------------------------------------------------

private val PIEL = Color(0xFFE0A47C)
private val PIEL_SOMBRA = Color(0xFFC6865F)
private val CONJUNTIVA = Color(0xFFE5737F)
private val UNA = Color(0xFFF2B3B0)

@Composable
fun Ilustracion(modalidad: Modalidad, modifier: Modifier = Modifier) {
    val fondo = MaterialTheme.colorScheme.secondaryContainer
    val guia = MaterialTheme.colorScheme.primary
    val ok = LocalColoresRiesgo.current.bajo
    Box(
        modifier
            .clip(MaterialTheme.shapes.large)
            .background(fondo)
            .semantics { contentDescription = "Ilustración: cómo fotografiar ${modalidad.titulo.lowercase()}" },
    ) {
        Canvas(Modifier.fillMaxSize().padding(12.dp)) {
            when (modalidad) {
                Modalidad.CONJUNTIVA -> ojo(guia)
                Modalidad.PALMA -> palma(guia)
                Modalidad.UNA -> una(guia)
            }
        }
        Row(
            Modifier.align(Alignment.TopStart).padding(10.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = ok, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Así debe verse en el recuadro", style = MaterialTheme.typography.labelMedium, color = Color(0xFF1F1F1F))
        }
    }
}

/** Recuadro guía punteado, con la misma proporción que en la cámara. */
private fun DrawScope.recuadro(color: Color, centro: Offset, ancho: Float, alto: Float) {
    drawRoundRect(
        color = color,
        topLeft = Offset(centro.x - ancho / 2, centro.y - alto / 2),
        size = Size(ancho, alto),
        cornerRadius = CornerRadius(16f),
        style = Stroke(width = 6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 14f))),
    )
}

private fun DrawScope.ojo(guia: Color) {
    val w = size.width
    val h = size.height
    val c = Offset(w / 2, h * 0.38f)
    val ancho = w * 0.62f
    val alto = h * 0.36f
    // Piel alrededor del ojo.
    drawOval(PIEL, topLeft = Offset(c.x - ancho * 0.75f, c.y - alto * 1.05f), size = Size(ancho * 1.5f, alto * 2.3f))
    // Conjuntiva palpebral expuesta: medialuna rosada bajo el ojo.
    val conjuntiva = Path().apply {
        moveTo(c.x - ancho / 2, c.y + alto * 0.05f)
        quadraticTo(c.x, c.y + alto * 1.4f, c.x + ancho / 2, c.y + alto * 0.05f)
        quadraticTo(c.x, c.y + alto * 0.55f, c.x - ancho / 2, c.y + alto * 0.05f)
        close()
    }
    drawPath(conjuntiva, CONJUNTIVA)
    // Globo ocular (forma de almendra).
    val globo = Path().apply {
        moveTo(c.x - ancho / 2, c.y)
        quadraticTo(c.x, c.y - alto * 1.0f, c.x + ancho / 2, c.y)
        quadraticTo(c.x, c.y + alto * 0.6f, c.x - ancho / 2, c.y)
        close()
    }
    drawPath(globo, Color.White)
    drawCircle(Color(0xFF6B4226), radius = alto * 0.38f, center = Offset(c.x, c.y - alto * 0.12f))
    drawCircle(Color(0xFF1B1B1B), radius = alto * 0.17f, center = Offset(c.x, c.y - alto * 0.12f))
    drawCircle(Color.White, radius = alto * 0.06f, center = Offset(c.x + alto * 0.1f, c.y - alto * 0.22f))
    drawPath(globo, Color(0xFF5A3A2A), style = Stroke(width = 5f))
    // Pulgar que baja el párpado.
    val dedoCentro = Offset(c.x - ancho * 0.05f, c.y + alto * 1.7f)
    drawRoundRect(
        PIEL_SOMBRA,
        topLeft = Offset(dedoCentro.x - ancho * 0.32f, dedoCentro.y - alto * 0.32f),
        size = Size(ancho * 0.64f, alto * 0.7f),
        cornerRadius = CornerRadius(alto * 0.35f),
    )
    // Flecha hacia abajo: «baje el párpado».
    val fx = c.x + ancho * 0.55f
    drawLine(guia, Offset(fx, c.y + alto * 0.3f), Offset(fx, c.y + alto * 1.2f), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(guia, Offset(fx - 18f, c.y + alto * 1.0f), Offset(fx, c.y + alto * 1.2f), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(guia, Offset(fx + 18f, c.y + alto * 1.0f), Offset(fx, c.y + alto * 1.2f), strokeWidth = 7f, cap = StrokeCap.Round)
    // Recuadro sobre la conjuntiva (proporción de Modalidad.CONJUNTIVA.guia).
    recuadro(guia, Offset(c.x, c.y + alto * 0.55f), ancho * 1.08f, alto * 0.6f)
}

private fun DrawScope.palma(guia: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2
    val palmaAncho = h * 0.52f
    val palmaAlto = h * 0.5f
    val top = h * 0.44f
    // Dedos.
    val anchoDedo = palmaAncho / 4.4f
    val largos = listOf(0.30f, 0.36f, 0.34f, 0.27f)
    largos.forEachIndexed { i, largo ->
        val x = cx - palmaAncho / 2 + anchoDedo * 0.25f + i * (anchoDedo * 1.07f)
        drawRoundRect(PIEL, topLeft = Offset(x, top - h * largo + anchoDedo / 2), size = Size(anchoDedo, h * largo),
            cornerRadius = CornerRadius(anchoDedo / 2))
    }
    // Pulgar inclinado.
    rotate(degrees = -38f, pivot = Offset(cx - palmaAncho / 2, top + palmaAlto * 0.55f)) {
        drawRoundRect(PIEL, topLeft = Offset(cx - palmaAncho / 2 - anchoDedo * 0.5f, top + palmaAlto * 0.1f),
            size = Size(anchoDedo * 1.1f, palmaAlto * 0.6f), cornerRadius = CornerRadius(anchoDedo / 2))
    }
    // Palma.
    drawRoundRect(PIEL, topLeft = Offset(cx - palmaAncho / 2, top), size = Size(palmaAncho, palmaAlto),
        cornerRadius = CornerRadius(palmaAncho * 0.28f))
    // Líneas de la palma.
    drawArc(PIEL_SOMBRA, 200f, 110f, false, topLeft = Offset(cx - palmaAncho * 0.35f, top + palmaAlto * 0.2f),
        size = Size(palmaAncho * 0.7f, palmaAlto * 0.5f), style = Stroke(4f))
    // Recuadro en el centro de la palma.
    recuadro(guia, Offset(cx, top + palmaAlto * 0.5f), palmaAncho * 0.72f, palmaAlto * 0.45f)
}

private fun DrawScope.una(guia: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2
    val dedoAncho = w * 0.22f
    val top = h * 0.12f
    // Dedo de frente, con la punta hacia arriba.
    drawRoundRect(PIEL, topLeft = Offset(cx - dedoAncho / 2, top), size = Size(dedoAncho, h * 0.95f),
        cornerRadius = CornerRadius(dedoAncho / 2))
    // Pliegues del nudillo.
    for (k in 0..1) {
        val y = top + h * (0.62f + k * 0.06f)
        drawLine(PIEL_SOMBRA, Offset(cx - dedoAncho * 0.25f, y), Offset(cx + dedoAncho * 0.25f, y), strokeWidth = 4f, cap = StrokeCap.Round)
    }
    // Uña con el lecho ungueal rosado y la lúnula clara.
    val unaAncho = dedoAncho * 0.72f
    val unaAlto = h * 0.34f
    val unaTop = top + dedoAncho * 0.22f
    drawRoundRect(UNA, topLeft = Offset(cx - unaAncho / 2, unaTop), size = Size(unaAncho, unaAlto),
        cornerRadius = CornerRadius(unaAncho / 2.2f))
    drawOval(Color.White.copy(alpha = 0.7f), topLeft = Offset(cx - unaAncho * 0.3f, unaTop + unaAlto * 0.72f),
        size = Size(unaAncho * 0.6f, unaAlto * 0.22f))
    drawRoundRect(Color(0xFFD98C8C), topLeft = Offset(cx - unaAncho / 2, unaTop), size = Size(unaAncho, unaAlto),
        cornerRadius = CornerRadius(unaAncho / 2.2f), style = Stroke(4f))
    // Recuadro alrededor de una sola uña.
    recuadro(guia, Offset(cx, unaTop + unaAlto / 2), unaAncho * 1.7f, unaAlto * 1.35f)
}

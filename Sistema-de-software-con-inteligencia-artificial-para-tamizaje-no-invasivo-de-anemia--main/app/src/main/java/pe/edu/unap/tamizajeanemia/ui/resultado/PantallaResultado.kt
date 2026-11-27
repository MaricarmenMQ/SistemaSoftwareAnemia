package pe.edu.unap.tamizajeanemia.ui.resultado

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import pe.edu.unap.tamizajeanemia.ui.formatearDuracion
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import androidx.compose.material.icons.filled.LocationOn
import pe.edu.unap.tamizajeanemia.clinico.ContextoAltitud
import pe.edu.unap.tamizajeanemia.dominio.Rol
import pe.edu.unap.tamizajeanemia.clinico.CriterioAjuste
import pe.edu.unap.tamizajeanemia.clinico.GradoAnemia
import pe.edu.unap.tamizajeanemia.ia.IndicesColor
import pe.edu.unap.tamizajeanemia.ui.formatearDecimal
import pe.edu.unap.tamizajeanemia.clinico.Hemoglobina
import pe.edu.unap.tamizajeanemia.datos.Tamizaje
import pe.edu.unap.tamizajeanemia.ia.Modalidad
import pe.edu.unap.tamizajeanemia.ia.decodificarReducida
import pe.edu.unap.tamizajeanemia.ui.IndicadorCircular
import pe.edu.unap.tamizajeanemia.ui.InsigniaRiesgo
import pe.edu.unap.tamizajeanemia.dominio.NivelRiesgo
import pe.edu.unap.tamizajeanemia.ui.Seccion
import pe.edu.unap.tamizajeanemia.ui.colores
import pe.edu.unap.tamizajeanemia.ui.edadLegible
import pe.edu.unap.tamizajeanemia.ui.formatearFecha
import pe.edu.unap.tamizajeanemia.ui.formatearHb
import pe.edu.unap.tamizajeanemia.ui.formatearPorcentaje
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaResultado(
    tamizaje: Flow<Tamizaje?>,
    onVolver: () -> Unit,
    onNuevo: () -> Unit,
    onEliminar: (Tamizaje) -> Unit,
    metodoHbPorDefecto: String,
    onGuardarHb: (Long, Double?, String?) -> Unit,
    contextoAltitud: ContextoAltitud?,
    rol: Rol = Rol.PROFESIONAL,
) {
    val t by tamizaje.collectAsStateWithLifecycle(initialValue = null)
    var confirmarEliminar by remember { mutableStateOf(false) }
    var editarHb by remember { mutableStateOf(false) }

    val actualParaHb = t
    if (editarHb && actualParaHb != null) {
        DialogoHb(
            t = actualParaHb,
            metodoPorDefecto = metodoHbPorDefecto,
            onGuardar = { hb, metodo ->
                editarHb = false
                onGuardarHb(actualParaHb.id, hb, metodo)
            },
            onCerrar = { editarHb = false },
        )
    }

    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("¿Eliminar este tamizaje?") },
            text = { Text("Se borrarán del equipo el registro y sus tres fotos. No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEliminar = false
                    t?.let(onEliminar)
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") } },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resultado") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (t != null && rol.puedeEliminar) {
                        IconButton(onClick = { confirmarEliminar = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar tamizaje")
                        }
                    }
                },
            )
        },
    ) { relleno ->
        val actual = t ?: return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Estimacion(actual, simple = !rol.veDatosClinicos)
            PorZona(actual)
            // El promotor ve solo la estimación y la indicación; los datos clínicos son del personal de salud.
            if (rol.veDatosClinicos) {
                HemoglobinaReferencia(actual, onEditar = { editarHb = true })
                ContextoAltitudSeccion(actual, contextoAltitud)
                Colorimetria(actual)
            }
            Seccion("Participante", Icons.Filled.Person) {
                Dato("Código", actual.codigoParticipante)
                Dato("Edad", "${edadLegible(actual.edadMeses)} (${actual.edadMeses} meses)")
                Dato("Sexo", actual.sexo.etiqueta)
                Dato("Altitud", "${actual.altitudMsnm} m s. n. m.")
                Dato("Fecha", formatearFecha(actual.fechaMillis))
                if (actual.establecimiento.isNotBlank()) Dato("Establecimiento", actual.establecimiento)
                if (actual.responsable.isNotBlank()) Dato("Responsable", actual.responsable)
                actual.metodoHb?.let { Dato("Método de Hb", it) }
                Dato("Consentimiento", if (actual.consentimiento) "Firmado" else "No registrado")
                actual.duracionSegundos?.let { Dato("Tiempo del registro", formatearDuracion(it)) }
            }
            Aviso(actual.iaSimulada)
            Button(onClick = onNuevo, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Nuevo tamizaje")
            }
            OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Text("Volver al inicio")
            }
        }
    }
}

@Composable
private fun Estimacion(t: Tamizaje, simple: Boolean) {
    val nivel = NivelRiesgo.de(t.probabilidadIa)
    val (color, fondo) = nivel.colores()
    Card(
        colors = CardDefaults.cardColors(containerColor = fondo.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Estimación por imágenes", style = MaterialTheme.typography.titleMedium)
            IndicadorCircular(valor = t.probabilidadIa, color = color) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(formatearPorcentaje(t.probabilidadIa), style = MaterialTheme.typography.displaySmall, color = color)
                    Text("probabilidad\nde anemia", style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            InsigniaRiesgo(nivel)
            Text(if (simple) nivel.indicacionSimple else nivel.recomendacion,
                style = if (simple) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PorZona(t: Tamizaje) {
    val zonas = listOf(
        Triple(Modalidad.CONJUNTIVA, t.probConjuntiva, t.rutaConjuntiva),
        Triple(Modalidad.PALMA, t.probPalma, t.rutaPalma),
        Triple(Modalidad.UNA, t.probUna, t.rutaUna),
    )
    Seccion("Resultado por zona", Icons.Filled.Search) {
        zonas.forEachIndexed { i, (modalidad, prob, ruta) ->
            if (i > 0) HorizontalDivider()
            val miniatura = remember(ruta) { decodificarReducida(File(ruta), 160) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                miniatura?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = modalidad.titulo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.small),
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row {
                        Text(modalidad.corto, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text(prob?.let { formatearPorcentaje(it) } ?: "Sin modelo",
                            style = MaterialTheme.typography.titleSmall,
                            color = prob?.let { NivelRiesgo.de(it).colores().first }
                                ?: MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (prob != null) {
                        LinearProgressIndicator(
                            progress = { prob },
                            color = NivelRiesgo.de(prob).colores().first,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                        )
                    } else {
                        Text("La foto se guardó para el dataset, pero aún no se analiza.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Text("Modelo: ${t.modeloIa}", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HemoglobinaReferencia(t: Tamizaje, onEditar: () -> Unit) {
    Seccion("Hemoglobina de referencia", Icons.Filled.Favorite) {
        val hb = t.hbObservada
        val corregida = t.hbCorregida
        if (hb == null || corregida == null) {
            Text("No se registró medición con hemoglobinómetro.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onEditar) { Text("Registrar Hb") }
            return@Seccion
        }
        val grado = Hemoglobina.clasificar(corregida, t.edadMeses)
        Dato("Observada", formatearHb(hb))
        Dato("Ajuste ${Hemoglobina.CRITERIO_PRINCIPAL.etiqueta}", "−" + formatearHb(Hemoglobina.ajustePorAltitud(t.altitudMsnm)))
        Dato("Corregida", formatearHb(corregida))
        Text("Severidad: ${grado.etiqueta.lowercase()}", style = MaterialTheme.typography.titleMedium,
            color = nivelDe(grado).colores().first)
        // Comparación con el criterio CDC 1989: en altura puede cambiar la etiqueta (artículo, sec. 4.4).
        val cdc = t.grado(CriterioAjuste.CDC_1989)
        val hbCdc = t.hbCorregida(CriterioAjuste.CDC_1989)
        if (cdc != null && hbCdc != null) {
            HorizontalDivider()
            Dato("Con ajuste CDC 1989", "${formatearHb(hbCdc)} · ${cdc.etiqueta.lowercase()}")
            if (cdc != grado) {
                Text(
                    "Los dos criterios de ajuste clasifican distinto esta medición: es justo la diferencia que estudia el proyecto. " +
                        "La clasificación oficial en el Perú es la de la NTS 213 (OMS 2024).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
        Text(
            "La severidad sale de la Hb medida, no de la IA. A más altura el cuerpo produce más hemoglobina, " +
                "por eso se resta un ajuste antes de comparar con los puntos de corte por edad.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onEditar) { Text("Corregir Hb") }
    }
}

private fun nivelDe(grado: GradoAnemia) = when (grado) {
    GradoAnemia.SIN_ANEMIA -> NivelRiesgo.BAJO
    GradoAnemia.LEVE -> NivelRiesgo.MEDIO
    else -> NivelRiesgo.ALTO
}

/** Contexto poblacional del SIEN-HIS para la altitud del niño (informativo). */
@Composable
private fun ContextoAltitudSeccion(t: Tamizaje, contexto: ContextoAltitud?) {
    val banda = contexto?.banda(t.altitudMsnm) ?: return
    Seccion("Contexto de altitud", Icons.Filled.LocationOn) {
        if (t.granAltitud) {
            Text(
                "Reside a gran altitud (≥ ${Hemoglobina.GRAN_ALTITUD_MSNM} m s. n. m.)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        Text(
            "En 2025, en establecimientos ubicados a ${banda.etiqueta} m, el " +
                "${formatearDecimal(banda.prevalenciaOms2024, 1)} % de los niños de 6 a 59 meses tuvo anemia " +
                "(n = ${banda.n}; Hb observada mediana ${formatearHb(banda.hbMediana)}).",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "Fuente: ${contexto.fuente}. Criterio OMS 2024 · NTS 213. Dato poblacional de referencia; no cambia el resultado de este niño.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Índices de color de cada zona (colorimetría), para el análisis del estudio. */
@Composable
private fun Colorimetria(t: Tamizaje) {
    val zonas = listOf("Conjuntiva" to t.colorConjuntiva, "Palma" to t.colorPalma, "Uña" to t.colorUna)
        .mapNotNull { (nombre, codificado) -> IndicesColor.decodificar(codificado)?.let { nombre to it } }
    if (zonas.isEmpty()) return
    Seccion("Colorimetría", Icons.Filled.Search) {
        Row(Modifier.fillMaxWidth()) {
            listOf("Zona", "a*", "Eritema", "r").forEachIndexed { i, titulo ->
                Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(if (i == 0) 1.4f else 1f))
            }
        }
        zonas.forEach { (nombre, c) ->
            Row(Modifier.fillMaxWidth()) {
                Text(nombre, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.4f))
                Text(formatearDecimal(c.a, 1), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(formatearDecimal(c.eritema, 1), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(formatearDecimal(c.rCromaticidad, 3), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
        Text(
            "a* (CIELAB) e índice de eritema bajan con la palidez. Se guardan y exportan para el análisis; la IA no los usa.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Registrar o corregir la Hb de referencia, p. ej. cuando el resultado llega después de las fotos. */
@Composable
private fun DialogoHb(
    t: Tamizaje,
    metodoPorDefecto: String,
    onGuardar: (Double?, String?) -> Unit,
    onCerrar: () -> Unit,
) {
    var hb by remember { mutableStateOf(t.hbObservada?.toString().orEmpty()) }
    var metodo by remember { mutableStateOf(t.metodoHb ?: metodoPorDefecto) }
    val valor = hb.trim().replace(',', '.').toDoubleOrNull()
    val error = when {
        hb.isNotBlank() && (valor == null || valor !in 3.0..25.0) -> "Entre 3 y 25 g/dL, o vacío para quitarla"
        hb.isNotBlank() && metodo.isBlank() -> "Indique el equipo o método"
        else -> null
    }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Hemoglobina de referencia") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hb,
                    onValueChange = { hb = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5) },
                    label = { Text("Hb medida (g/dL), sin corregir") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = metodo,
                    onValueChange = { metodo = it },
                    label = { Text("Hemoglobinómetro o método") },
                    singleLine = true,
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(enabled = error == null, onClick = {
                onGuardar(valor, metodo.trim().takeIf { valor != null && it.isNotEmpty() })
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Aviso(simulado: Boolean) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Row(Modifier.padding(12.dp)) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (simulado) {
                    "DEMO: aún no hay un modelo entrenado. Este resultado es simulado y no tiene valor clínico."
                } else {
                    "Modelos provisionales en investigación, entrenados con fotos de niños de Ghana y aún no " +
                        "validados en el altiplano. Herramienta de apoyo: no reemplaza el diagnóstico clínico " +
                        "ni la medición oficial de hemoglobina."
                } + " La IA estima palidez compatible con anemia pero no su causa. A esta edad la causa más " +
                    "frecuente es la deficiencia de hierro (anemia ferropénica); otras causas requieren evaluación clínica.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

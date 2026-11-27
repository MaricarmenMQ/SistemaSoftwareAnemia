package pe.edu.unap.tamizajeanemia.ui.piloto

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import pe.edu.unap.tamizajeanemia.clinico.Concordancia
import pe.edu.unap.tamizajeanemia.clinico.EscalaSus
import pe.edu.unap.tamizajeanemia.clinico.interpretarKappa
import pe.edu.unap.tamizajeanemia.dominio.ResumenPiloto
import pe.edu.unap.tamizajeanemia.ui.Seccion
import pe.edu.unap.tamizajeanemia.ui.formatearDecimal
import pe.edu.unap.tamizajeanemia.ui.formatearDuracion


/**
 * Métricas de la prueba piloto: concordancia de la IA con la Hb de referencia bajo los dos
 * criterios de etiquetado del estudio (Hb corregida por altitud y Hb sin corregir), tiempo por
 * registro y usabilidad (SUS).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaEstadisticas(
    resumen: StateFlow<ResumenPiloto>,
    onVolver: () -> Unit,
    onEncuesta: () -> Unit,
) {
    val r by resumen.collectAsStateWithLifecycle()
    val oms = r.concordanciaOms
    val cdc = r.concordanciaCdc
    val observada = r.concordanciaSinAjuste

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Estadísticas del piloto") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { relleno ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Resultados preliminares calculados en este equipo. Con pocos registros las métricas son muy inestables.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Seccion("Concordancia IA vs. hemoglobina", Icons.Filled.Favorite) {
                Text(
                    "${r.evaluables} de ${r.totalTamizajes} tamizajes tienen Hb de referencia y modelo real. " +
                        "IA positiva si la probabilidad es ≥ 50 %.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (r.evaluables == 0) {
                    Text("Aún no hay datos suficientes. Registre la Hb en los tamizajes para ver la concordancia.")
                } else {
                    BloqueConcordancia("Ajuste OMS 2024 · NTS 213 (oficial)", oms)
                    HorizontalDivider()
                    BloqueConcordancia("Ajuste CDC 1989", cdc)
                    HorizontalDivider()
                    BloqueConcordancia("Sin ajuste por altitud", observada)
                    Text(
                        "La diferencia entre los bloques muestra cómo el criterio de ajuste por altitud cambia las etiquetas: es la comparación central del estudio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Seccion("Tiempo por registro", Icons.Filled.DateRange) {
                val t = r.tiempos
                if (t == null) {
                    Text("Sin datos todavía.")
                } else {
                    Fila("Registros medidos", t.n.toString())
                    Fila("Mediana", formatearDuracion(t.mediana))
                    Fila("Promedio", formatearDuracion(t.promedio))
                    Fila("Mínimo · máximo", "${formatearDuracion(t.minimo)} · ${formatearDuracion(t.maximo)}")
                }
            }

            Seccion("Usabilidad (escala SUS)", Icons.Filled.ThumbUp) {
                val promedio = r.susPromedio
                if (promedio == null) {
                    Text("Aún no se aplicó la encuesta.")
                } else {
                    Fila("Encuestas", r.encuestas.toString())
                    Fila("Puntaje promedio", formatearDecimal(promedio, 1) + " / 100")
                    Fila("Interpretación", EscalaSus.interpretar(promedio))
                }
                Button(onClick = onEncuesta, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Text("Aplicar encuesta SUS", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun BloqueConcordancia(titulo: String, c: Concordancia) {
    Text(titulo, style = MaterialTheme.typography.titleSmall)
    Matriz(c)
    Fila("Prevalencia de anemia", c.prevalencia.porcentaje())
    Fila("Sensibilidad", c.sensibilidad.porcentaje())
    Fila("Especificidad", c.especificidad.porcentaje())
    Fila("Exactitud", c.exactitud.porcentaje())
    Fila(
        "Kappa de Cohen",
        when {
            c.n < MINIMO_KAPPA -> "— (mín. $MINIMO_KAPPA registros)"
            else -> c.kappa?.let { "${formatearDecimal(it)} · ${interpretarKappa(it)}" } ?: "—"
        },
    )
}

/** Con menos registros el Kappa es tan inestable que mostrarlo confunde más de lo que informa. */
private const val MINIMO_KAPPA = 10

/** Matriz de confusión 2×2: filas = IA, columnas = referencia. */
@Composable
private fun Matriz(c: Concordancia) {
    val celdas = listOf(
        listOf("", "Ref. anemia", "Ref. sin anemia"),
        listOf("IA anemia", c.vp.toString(), c.fp.toString()),
        listOf("IA sin anemia", c.fn.toString(), c.vn.toString()),
    )
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        celdas.forEachIndexed { fila, valores ->
            Row(Modifier.fillMaxWidth()) {
                valores.forEachIndexed { col, valor ->
                    val encabezado = fila == 0 || col == 0
                    // Diagonal (aciertos) resaltada.
                    val acierto = fila > 0 && col > 0 && fila == col
                    Box(
                        Modifier
                            .weight(if (col == 0) 1.3f else 1f)
                            .height(40.dp)
                            .background(if (acierto) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            valor,
                            style = if (encabezado) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Fila(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun Double?.porcentaje() = this?.let { formatearDecimal(it * 100, 0) + " %" } ?: "—"

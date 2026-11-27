package pe.edu.unap.tamizajeanemia.ui.reportes

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pe.edu.unap.tamizajeanemia.clinico.GradoAnemia
import pe.edu.unap.tamizajeanemia.dominio.NivelRiesgo
import pe.edu.unap.tamizajeanemia.dominio.Periodo
import pe.edu.unap.tamizajeanemia.ui.InsigniaRiesgo
import pe.edu.unap.tamizajeanemia.ui.ReportesViewModel
import pe.edu.unap.tamizajeanemia.ui.Seccion
import pe.edu.unap.tamizajeanemia.ui.colores
import pe.edu.unap.tamizajeanemia.ui.formatearFecha
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Reporte operativo: indicadores, severidad, pendientes de derivación y desglose por persona y lugar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaReportes(vm: ReportesViewModel, onVolver: () -> Unit, onAbrir: (Long) -> Unit) {
    val r by vm.reporte.collectAsStateWithLifecycle()
    val filtro by vm.filtro.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    val guardar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        alcance.launch {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)!!.use { it.write(("﻿" + r.aCsv()).toByteArray(Charsets.UTF_8)) }
            }.isSuccess
            Toast.makeText(context, if (ok) "Reporte guardado" else "No se pudo guardar el reporte", Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reportes") },
                navigationIcon = { IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") } },
                actions = {
                    if (vm.puedeExportar) {
                        IconButton(onClick = {
                            guardar.launch("reporte_anemia_${SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date())}.csv")
                        }) { Icon(Icons.Filled.Share, contentDescription = "Guardar reporte en CSV") }
                    }
                },
            )
        },
    ) { relleno ->
        Column(
            Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Filtros.
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Periodo.entries.forEach { p ->
                    FilterChip(selected = filtro.periodo == p, onClick = { vm.cambiarPeriodo(p) }, label = { Text(p.etiqueta) })
                }
            }
            if (vm.veTodoElEquipo) {
                Selector("Responsable", vm.responsables, filtro.responsable, vm::cambiarResponsable)
                Selector("Establecimiento", vm.establecimientos, filtro.establecimiento, vm::cambiarEstablecimiento)
            } else {
                Text("Mostrando solo sus tamizajes (${vm.usuario}).", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Seccion("Resumen", Icons.Filled.DateRange) {
                Fila("Tamizajes", r.total.toString())
                NivelRiesgo.entries.reversed().forEach { nivel ->
                    val n = r.porNivel[nivel] ?: 0
                    Fila(nivel.etiqueta, "$n${porcentaje(n, r.total)}", nivel.colores().first)
                }
                Fila("Residentes a 3700 m o más", r.granAltitud.toString())
            }

            if (vm.veDatosClinicos) {
                Seccion("Severidad por hemoglobina", Icons.Filled.Favorite) {
                    Fila("Con Hb registrada", "${r.conHb} de ${r.total}")
                    GradoAnemia.entries.forEach { g ->
                        val n = r.porSeveridad[g] ?: 0
                        Fila(g.etiqueta, "$n${porcentaje(n, r.conHb)}")
                    }
                    Text("Criterio OMS 2024 · NTS 213. Solo cuenta a los niños con Hb medida.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Seccion("Pendientes de derivación (${r.pendientes.size})", Icons.Filled.Warning) {
                Text(
                    "Niños con riesgo intermedio o alto que aún no tienen hemoglobina registrada.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (r.pendientes.isEmpty()) Text("No hay pendientes.")
                r.pendientes.take(30).forEach { t ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.codigoParticipante, style = MaterialTheme.typography.titleSmall)
                            Text(formatearFecha(t.fechaMillis), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        InsigniaRiesgo(NivelRiesgo.de(t.probabilidadIa))
                        TextButton(onClick = { onAbrir(t.id) }) { Text("Ver") }
                    }
                }
            }

            if (vm.veTodoElEquipo) {
                Seccion("Por responsable", Icons.Filled.Person) { Tabla(r.porResponsable) }
                Seccion("Por establecimiento", Icons.AutoMirrored.Filled.List) { Tabla(r.porEstablecimiento) }
            }
        }
    }
}

@Composable
private fun Selector(titulo: String, opciones: List<String>, elegido: String?, onElegir: (String?) -> Unit) {
    if (opciones.size < 2) return
    Text(titulo, style = MaterialTheme.typography.labelLarge)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = elegido == null, onClick = { onElegir(null) }, label = { Text("Todos") })
        opciones.forEach { o -> FilterChip(selected = elegido == o, onClick = { onElegir(o) }, label = { Text(o) }) }
    }
}

@Composable
private fun Tabla(filas: List<pe.edu.unap.tamizajeanemia.dominio.FilaGrupo>) {
    Row(Modifier.fillMaxWidth()) {
        listOf("Nombre" to 1.6f, "Total" to 1f, "Alto" to 1f, "Con Hb" to 1f).forEach { (t, w) ->
            Text(t, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(w))
        }
    }
    HorizontalDivider()
    if (filas.isEmpty()) Text("Sin datos en este periodo.")
    filas.forEach { f ->
        Row(Modifier.fillMaxWidth()) {
            Text(f.nombre, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.6f))
            Text("${f.tamizajes}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("${f.riesgoAlto}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("${f.conHb}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun Fila(etiqueta: String, valor: String, color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface) {
    Row(Modifier.fillMaxWidth()) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

private fun porcentaje(n: Int, total: Int) = if (total == 0) "" else " (${Math.round(n * 100.0 / total)} %)"

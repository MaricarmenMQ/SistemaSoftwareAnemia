package pe.edu.unap.tamizajeanemia.ui.nuevo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pe.edu.unap.tamizajeanemia.clinico.CriterioExclusion
import pe.edu.unap.tamizajeanemia.clinico.Hemoglobina
import pe.edu.unap.tamizajeanemia.clinico.Sexo
import pe.edu.unap.tamizajeanemia.ui.Seccion
import pe.edu.unap.tamizajeanemia.ui.edadLegible
import pe.edu.unap.tamizajeanemia.ui.formatearHb

/**
 * Atajos de altitud (m s. n. m.) para llenar rápido el campo. Agregar aquí las localidades del
 * trabajo de campo con su altitud verificada.
 */
private val ALTITUDES = listOf("Puno" to Hemoglobina.ALTITUD_PUNO_MSNM, "Juliaca" to 3824)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDatos(
    vm: NuevoTamizajeViewModel,
    onVolver: () -> Unit,
    onContinuar: () -> Unit,
) {
    // Tras el primer intento de continuar, el error se recalcula en vivo al corregir los campos.
    var intentado by remember { mutableStateOf(false) }
    val error = if (intentado) vm.validarDatos() else null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Nuevo tamizaje")
                        Text("Paso 1 de 2 · Datos del niño", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp)) {
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
                }
                Button(
                    onClick = {
                        intentado = true
                        if (vm.validarDatos() == null) onContinuar()
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Continuar a las fotos")
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                        modifier = Modifier.padding(start = 8.dp).size(18.dp))
                }
            }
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
            Seccion("Protocolo del estudio", Icons.Filled.CheckCircle) {
                FilaCasilla(
                    texto = "El padre, la madre o el tutor firmó el consentimiento informado",
                    marcado = vm.consentimiento,
                    onCambio = { vm.consentimiento = it },
                )
                HorizontalDivider()
                Text("¿El niño presenta alguno de estos criterios de exclusión?", style = MaterialTheme.typography.labelLarge)
                CriterioExclusion.entries.forEach { criterio ->
                    FilaCasilla(
                        texto = criterio.etiqueta,
                        marcado = criterio in vm.exclusiones,
                        onCambio = { vm.alternarExclusion(criterio) },
                    )
                }
                if (vm.exclusiones.isNotEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(
                            "Con un criterio de exclusión el niño no se incluye en el estudio. Derívelo según el protocolo del establecimiento.",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            Seccion("Participante", Icons.Filled.Person) {
                OutlinedTextField(
                    value = vm.codigo,
                    onValueChange = { vm.codigo = it.uppercase() },
                    label = { Text("Código del participante") },
                    supportingText = { Text("Sin nombres ni DNI. Ej.: PUNO-001") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = vm.edadMeses,
                    onValueChange = { vm.edadMeses = it.filter(Char::isDigit).take(2) },
                    label = { Text("Edad (meses)") },
                    supportingText = {
                        val edad = vm.edadMeses.toIntOrNull()
                        Text(
                            if (edad != null && edad in Hemoglobina.EDAD_MIN_MESES..Hemoglobina.EDAD_MAX_MESES) {
                                edadLegible(edad)
                            } else {
                                "De 6 a 59 meses"
                            },
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Sexo", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Sexo.entries.forEach { opcion ->
                        val elegido = vm.sexo == opcion
                        FilterChip(
                            selected = elegido,
                            onClick = { vm.sexo = opcion },
                            label = { Text(opcion.etiqueta) },
                            leadingIcon = if (elegido) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            } else {
                                null
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            }

            Seccion("Lugar y responsable", Icons.Filled.LocationOn) {
                OutlinedTextField(
                    value = vm.establecimiento,
                    onValueChange = { vm.establecimiento = it },
                    label = { Text("Establecimiento de salud") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = vm.responsable,
                    onValueChange = { vm.responsable = it.uppercase() },
                    label = { Text("Código del responsable") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Altitud de residencia del niño", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = vm.altitud,
                    onValueChange = { vm.altitud = it.filter(Char::isDigit).take(4) },
                    label = { Text("Altitud (m s. n. m.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ALTITUDES.forEach { (lugar, metros) ->
                        FilterChip(
                            selected = vm.altitud == metros.toString(),
                            onClick = { vm.altitud = metros.toString() },
                            label = { Text(lugar, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
            }

            // El promotor no mide hemoglobina: la registra el personal de salud.
            if (vm.registraHb) Seccion("Hemoglobina (opcional)", Icons.Filled.Favorite) {
                OutlinedTextField(
                    value = vm.hb,
                    onValueChange = { vm.hb = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5) },
                    label = { Text("Hb medida (g/dL)") },
                    supportingText = { Text("Valor del hemoglobinómetro, sin corregir") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (vm.hb.isNotBlank()) {
                    OutlinedTextField(
                        value = vm.metodoHb,
                        onValueChange = { vm.metodoHb = it },
                        label = { Text("Hemoglobinómetro o método") },
                        supportingText = { Text("Ej.: HemoCue Hb 201+. Se precarga desde Ajustes.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                VistaPreviaHb(vm)
            }
        }
    }
}

@Composable
private fun FilaCasilla(texto: String, marcado: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .toggleable(value = marcado, role = Role.Checkbox, onValueChange = onCambio)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = marcado, onCheckedChange = null)
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Muestra en vivo la Hb corregida por altitud y el grado, para que el promotor lo vea al momento. */
@Composable
private fun VistaPreviaHb(vm: NuevoTamizajeViewModel) {
    val hb = vm.hb.replace(',', '.').toDoubleOrNull()?.takeIf { it in 3.0..25.0 } ?: return
    val altitud = vm.altitud.toIntOrNull() ?: return
    val edad = vm.edadMeses.toIntOrNull()?.takeIf { it in Hemoglobina.EDAD_MIN_MESES..Hemoglobina.EDAD_MAX_MESES }
    val corregida = Hemoglobina.corregir(hb, altitud)
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                "Corregida (${Hemoglobina.CRITERIO_PRINCIPAL.etiqueta}): ${formatearHb(corregida)}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                edad?.let { Hemoglobina.clasificar(corregida, it).etiqueta } ?: "Ingrese la edad para ver el grado",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

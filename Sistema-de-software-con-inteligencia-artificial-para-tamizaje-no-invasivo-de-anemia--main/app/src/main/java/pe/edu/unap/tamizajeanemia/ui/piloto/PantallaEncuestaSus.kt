package pe.edu.unap.tamizajeanemia.ui.piloto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import pe.edu.unap.tamizajeanemia.clinico.EscalaSus
import pe.edu.unap.tamizajeanemia.ui.formatearDecimal

/** Encuesta SUS: 10 ítems de 1 (muy en desacuerdo) a 5 (muy de acuerdo). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaEncuestaSus(
    responsablePorDefecto: String,
    onVolver: () -> Unit,
    onGuardar: (responsable: String, respuestas: List<Int>) -> Unit,
) {
    var responsable by remember { mutableStateOf(responsablePorDefecto) }
    val respuestas = remember { mutableStateListOf<Int?>().apply { repeat(10) { add(null) } } }
    val completas = respuestas.all { it != null } && responsable.isNotBlank()
    val puntaje = respuestas.takeIf { r -> r.all { it != null } }?.let { r -> EscalaSus.puntaje(r.map { it!! }) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Encuesta de usabilidad (SUS)") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                puntaje?.let {
                    Text(
                        "Puntaje: ${formatearDecimal(it, 1)} / 100 · ${EscalaSus.interpretar(it)}",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                Button(
                    onClick = { onGuardar(responsable.trim(), respuestas.map { it!! }) },
                    enabled = completas,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text(if (completas) "Guardar encuesta" else "Responda las 10 preguntas") }
            }
        },
    ) { relleno ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Para el personal que usó la app. 1 = muy en desacuerdo, 5 = muy de acuerdo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = responsable,
                onValueChange = { responsable = it.uppercase() },
                label = { Text("Código de quien responde") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            EscalaSus.PREGUNTAS.forEachIndexed { i, pregunta ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${i + 1}. $pregunta", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..5).forEach { valor ->
                                FilterChip(
                                    selected = respuestas[i] == valor,
                                    onClick = { respuestas[i] = valor },
                                    label = { Text("$valor") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

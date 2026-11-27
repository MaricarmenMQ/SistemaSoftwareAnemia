package pe.edu.unap.tamizajeanemia.ui.ajustes

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pe.edu.unap.tamizajeanemia.datos.AjustesCampo
import pe.edu.unap.tamizajeanemia.datos.Preferencias
import pe.edu.unap.tamizajeanemia.dominio.UsuarioLocal
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import pe.edu.unap.tamizajeanemia.ui.Seccion

/** Datos de la jornada de campo: se llenan una vez y se precargan en cada tamizaje. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAjustes(
    preferencias: Preferencias,
    onVolver: () -> Unit,
    onVerIntroduccion: () -> Unit,
    usuario: UsuarioLocal,
    usuarios: List<UsuarioLocal>,
    onAgregarUsuario: () -> Unit,
    onCerrarSesion: () -> Unit,
    onManual: () -> Unit,
) {
    var mostrarGuias by remember { mutableStateOf(preferencias.mostrarGuias) }
    val context = LocalContext.current
    val inicial = remember { preferencias.leer() }
    var establecimiento by remember { mutableStateOf(inicial.establecimiento) }
    var responsable by remember { mutableStateOf(inicial.responsable) }
    var altitud by remember { mutableStateOf(inicial.altitudMsnm.toString()) }
    var metodoHb by remember { mutableStateOf(inicial.metodoHb) }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajustes de campo") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp)) {
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp)) }
                Button(
                    onClick = {
                        val alt = altitud.toIntOrNull()
                        if (alt == null || alt !in 0..5500) {
                            error = "Ingrese una altitud válida en m s. n. m."
                            return@Button
                        }
                        preferencias.guardar(AjustesCampo(establecimiento, responsable, alt, metodoHb))
                        Toast.makeText(context, "Ajustes guardados", Toast.LENGTH_SHORT).show()
                        onVolver()
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("Guardar") }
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
            Text(
                "Estos datos se precargan en cada tamizaje nuevo y se pueden cambiar en el formulario.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Seccion("Lugar de trabajo", Icons.Filled.LocationOn) {
                OutlinedTextField(
                    value = establecimiento,
                    onValueChange = { establecimiento = it },
                    label = { Text("Establecimiento de salud") },
                    supportingText = { Text("Nombre del puesto o centro de salud") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = altitud,
                    onValueChange = { altitud = it.filter(Char::isDigit).take(4) },
                    label = { Text("Altitud por defecto (m s. n. m.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = responsable,
                    onValueChange = { responsable = it.uppercase() },
                    label = { Text("Código del responsable") },
                    supportingText = { Text("Quien toma las fotos y los datos. Ej.: ENF-01") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Seccion("Medición de referencia", Icons.Filled.Favorite) {
                OutlinedTextField(
                    value = metodoHb,
                    onValueChange = { metodoHb = it },
                    label = { Text("Hemoglobinómetro o método") },
                    supportingText = { Text("Ej.: HemoCue Hb 201+") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Seccion("Mi cuenta", Icons.Filled.Person) {
                Text(usuario.nombre.ifBlank { usuario.codigo }, style = MaterialTheme.typography.titleSmall)
                Text("${usuario.codigo} · ${usuario.rol.etiqueta}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
            }
            if (usuario.rol.gestionaUsuarios) {
                Seccion("Usuarios del equipo (${usuarios.size})", Icons.Filled.Lock) {
                    usuarios.forEach { u ->
                        Column {
                            Text("${u.codigo}${if (u.nombre.isNotBlank()) " · ${u.nombre}" else ""}", style = MaterialTheme.typography.bodyLarge)
                            Text(u.rol.etiqueta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    OutlinedButton(onClick = onAgregarUsuario, modifier = Modifier.fillMaxWidth()) { Text("Agregar usuario") }
                }
            }
            Seccion("Ayuda", Icons.Filled.Info) {
                OutlinedButton(onClick = onManual, modifier = Modifier.fillMaxWidth()) { Text("Manual de uso") }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Guía ilustrada antes de cada foto", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Se aplica al instante. Desactívela si el personal ya domina la captura.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = mostrarGuias, onCheckedChange = {
                        mostrarGuias = it
                        preferencias.mostrarGuias = it
                    })
                }
                OutlinedButton(onClick = onVerIntroduccion, modifier = Modifier.fillMaxWidth()) { Text("Ver la introducción otra vez") }
            }
        }
    }
}

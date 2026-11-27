package pe.edu.unap.tamizajeanemia.ui.acceso

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.edu.unap.tamizajeanemia.dominio.ResultadoAcceso
import pe.edu.unap.tamizajeanemia.dominio.Rol
import pe.edu.unap.tamizajeanemia.dominio.ServicioAcceso
import pe.edu.unap.tamizajeanemia.dominio.UsuarioLocal

/**
 * Acceso local con código y PIN. Si el equipo aún no tiene usuarios, muestra el registro del
 * primer usuario; [soloRegistro] se usa desde Ajustes para agregar otro.
 */
@Composable
fun PantallaAcceso(
    acceso: ServicioAcceso,
    onIngreso: (UsuarioLocal) -> Unit,
    soloRegistro: Boolean = false,
    onCancelar: (() -> Unit)? = null,
) {
    var registrando by remember { mutableStateOf(soloRegistro || !acceso.hayUsuarios()) }
    var codigo by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var rol by remember { mutableStateOf(Rol.PROFESIONAL) }

    fun enviar() {
        val r = if (registrando) acceso.crearUsuario(codigo, nombre, pin, confirmacion, rol) else acceso.iniciarSesion(codigo, pin)
        when (r) {
            is ResultadoAcceso.Correcto -> onIngreso(r.usuario)
            is ResultadoAcceso.Error -> { mensaje = r.mensaje; pin = ""; confirmacion = "" }
            is ResultadoAcceso.Bloqueado -> { mensaje = "Demasiados intentos. Espere ${r.segundos} s."; pin = "" }
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier.size(88.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(44.dp)) }
            Text("Tamizaje de anemia", style = MaterialTheme.typography.headlineSmall)
            Text(
                if (registrando) "Cree el acceso de una persona del equipo" else "Ingrese con su código y PIN",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            OutlinedTextField(
                value = codigo,
                onValueChange = { codigo = it.uppercase().take(15); mensaje = null },
                label = { Text("Código del personal") },
                supportingText = { Text("Ej.: ENF-01. Se usará como responsable de los registros.") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            if (registrando && !acceso.hayUsuarios()) {
                Text(
                    "Esta primera cuenta será la del coordinador del estudio: podrá crear las cuentas del resto del equipo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    textAlign = TextAlign.Center,
                )
            }
            if (registrando && acceso.hayUsuarios()) {
                Text("Perfil", style = MaterialTheme.typography.labelLarge, modifier = Modifier.fillMaxWidth())
                Rol.entries.forEach { opcion ->
                    Card(
                        onClick = { rol = opcion },
                        colors = CardDefaults.cardColors(
                            containerColor = if (rol == opcion) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(opcion.etiqueta, style = MaterialTheme.typography.titleSmall)
                            Text(opcion.descripcion, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (registrando) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it.take(40) },
                    label = { Text("Nombre (opcional)") },
                    supportingText = { Text("Solo para reconocer la cuenta en este celular.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit).take(ServicioAcceso.PIN_MAX); mensaje = null },
                label = { Text("PIN (${ServicioAcceso.PIN_MIN} a ${ServicioAcceso.PIN_MAX} dígitos)") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = if (registrando) ImeAction.Next else ImeAction.Done),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (registrando) {
                OutlinedTextField(
                    value = confirmacion,
                    onValueChange = { confirmacion = it.filter(Char::isDigit).take(ServicioAcceso.PIN_MAX); mensaje = null },
                    label = { Text("Repita el PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
            Button(
                onClick = ::enviar,
                enabled = codigo.isNotBlank() && pin.length >= ServicioAcceso.PIN_MIN,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (registrando) "Crear acceso" else "Ingresar") }
            when {
                onCancelar != null -> TextButton(onClick = onCancelar) { Text("Cancelar") }
                registrando && acceso.hayUsuarios() -> TextButton(onClick = { registrando = false; mensaje = null }) { Text("Ya tengo acceso") }
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        "El acceso funciona sin internet y protege los datos de este celular. El PIN no se guarda: " +
                            "solo una huella cifrada. Si alguien olvida su PIN, otra persona del equipo puede crearle un acceso nuevo " +
                            "desde Ajustes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

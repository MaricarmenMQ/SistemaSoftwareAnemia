package pe.edu.unap.tamizajeanemia.ui.ayuda

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.edu.unap.tamizajeanemia.dominio.Rol
import pe.edu.unap.tamizajeanemia.ia.Modalidad
import pe.edu.unap.tamizajeanemia.ui.guia.Ilustracion

private class Tema(val titulo: String, val parrafos: List<String>, val ilustraciones: List<Modalidad> = emptyList())

private fun temas(rol: Rol): List<Tema> = buildList {
    add(Tema("Antes de empezar", listOf(
        "Cada persona entra con su propio código y PIN. Así cada registro queda a nombre de quien lo hizo.",
        "Su perfil es: ${rol.etiqueta}. ${rol.descripcion}",
        "Revise en Ajustes el establecimiento, la altitud y el hemoglobinómetro de la jornada: se llenan solos en cada tamizaje.",
        "Tenga a mano la hoja de consentimiento firmada por el padre, la madre o el tutor. Sin ella no se registra al niño.",
    )))
    add(Tema("Registrar un tamizaje", listOf(
        "1. Toque «Nuevo tamizaje».",
        "2. Marque el consentimiento y revise los criterios de exclusión (conjuntivitis, lesiones, ictericia, dermatitis). Si el niño tiene alguno, no se incluye: derívelo según el protocolo.",
        "3. Escriba el código del niño (nunca su nombre ni DNI), la edad en meses y el sexo.",
        if (rol.veDatosClinicos) "4. Si ya midió la hemoglobina, escríbala tal como sale del equipo, sin corregir. La app hace el ajuste por altitud."
        else "4. Usted no registra hemoglobina: eso lo hace el personal del establecimiento.",
        "5. Toque «Continuar a las fotos».",
    )))
    add(Tema("Tomar las tres fotos", listOf(
        "Antes de cada foto la app muestra una guía. Siga los pasos y ubique la zona dentro del recuadro.",
        "Use siempre la misma luz (natural indirecta o LED neutra), sin flash directo. Si hay poca luz, active la linterna.",
        "En «Revisar fotos», si aparece un aviso (oscura, sobreexpuesta o borrosa), toque «Repetir».",
        "Puede volver a ver la guía en cualquier momento con el botón «i» de la cámara.",
    ), ilustraciones = Modalidad.entries))
    add(Tema("Entender el resultado", buildList {
        add("El semáforo indica cuánta palidez ven las fotos: verde (bajo), amarillo (intermedio) o rojo (alto).")
        add("Siempre siga la indicación que aparece debajo: rojo significa llevar al niño a medir la hemoglobina lo antes posible.")
        if (rol.veDatosClinicos) {
            add("La severidad (leve, moderada o severa) sale de la hemoglobina medida, no de las fotos. Se corrige por altitud con la NTS 213 (OMS 2024); la comparación con CDC 1989 es para el estudio.")
            add("La IA no identifica la causa. A esta edad la más frecuente es la falta de hierro (anemia ferropénica), pero hay otras que requieren evaluación clínica.")
        }
        add("El resultado es una ayuda para priorizar: no es un diagnóstico.")
    }))
    if (rol.veDatosClinicos) {
        add(Tema("Registrar la hemoglobina después", listOf(
            "Si el resultado del hemoglobinómetro llega más tarde, abra el tamizaje en el historial y toque «Registrar Hb».",
            "En Reportes, «Pendientes de derivación» lista a los niños con riesgo intermedio o alto que aún no tienen hemoglobina.",
        )))
    }
    add(Tema("Reportes", listOf(
        "Toque «Reportes» en el inicio. Elija el periodo (hoy, 7 días, 30 días o todo).",
        if (rol.veTodoElEquipo) "Puede filtrar por responsable y establecimiento, y guardar el reporte en CSV para Excel."
        else "Usted ve solo los tamizajes que registró.",
    )))
    if (rol.puedeExportar) {
        add(Tema("Exportar los datos del estudio", listOf(
            "El botón Compartir del inicio guarda un ZIP con el CSV de todos los tamizajes y las fotos, para el equipo de investigación.",
            "Guarde el archivo en un lugar seguro: contiene fotos de los niños (sin rostro).",
        )))
    }
    if (rol.gestionaUsuarios) {
        add(Tema("Administrar usuarios", listOf(
            "En Ajustes → Usuarios del equipo puede crear accesos con su perfil: coordinador, profesional de salud o promotor.",
            "Si alguien olvida su PIN, créele un acceso nuevo con otro código.",
        )))
    }
    add(Tema("Privacidad y seguridad", listOf(
        "La app no usa internet: los datos y las fotos se quedan en este celular.",
        "Cierre sesión al terminar o al prestar el celular (Ajustes → Cerrar sesión). La app pide el PIN cada vez que se abre.",
        "Después de 5 intentos fallidos de PIN, el acceso se bloquea 30 segundos.",
    )))
    add(Tema("Preguntas frecuentes", listOf(
        "¿Puedo usarla sin señal? Sí, funciona completamente sin internet.",
        "¿Qué hago si me equivoqué de foto? En «Revisar fotos» toque «Repetir» en esa foto.",
        "¿Y si ya guardé el tamizaje con un error? " +
            (if (rol.puedeEliminar) "Ábralo y elimínelo con la papelera; luego regístrelo de nuevo." else "Avise al profesional o al coordinador para que lo corrija."),
        "¿Sirve para adultos? No: solo para niños de 6 a 59 meses.",
    )))
}

/** Manual de uso dentro de la app, adaptado al perfil del usuario. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaManual(rol: Rol, onVolver: () -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(0) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manual de uso") },
                navigationIcon = { IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") } },
            )
        },
    ) { relleno ->
        Column(
            Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            temas(rol).forEachIndexed { i, tema ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { abierto = if (abierto == i) -1 else i }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(tema.titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Icon(if (abierto == i) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = if (abierto == i) "Cerrar" else "Abrir")
                    }
                    AnimatedVisibility(abierto == i) {
                        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            tema.parrafos.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            tema.ilustraciones.forEach { m ->
                                Text(m.titulo, style = MaterialTheme.typography.titleSmall)
                                Ilustracion(m, Modifier.fillMaxWidth().aspectRatio(1.6f))
                            }
                        }
                    }
                }
            }
        }
    }
}

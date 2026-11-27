package pe.edu.unap.tamizajeanemia.ui.nuevo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pe.edu.unap.tamizajeanemia.clinico.CriterioExclusion
import pe.edu.unap.tamizajeanemia.clinico.Hemoglobina
import pe.edu.unap.tamizajeanemia.clinico.Sexo
import pe.edu.unap.tamizajeanemia.datos.Preferencias
import pe.edu.unap.tamizajeanemia.dominio.FormularioTamizaje
import pe.edu.unap.tamizajeanemia.dominio.RegistrarTamizaje
import pe.edu.unap.tamizajeanemia.dominio.TamizajeRepositorio
import pe.edu.unap.tamizajeanemia.dominio.ValidacionTamizaje
import pe.edu.unap.tamizajeanemia.ia.Modalidad
import java.io.File

/**
 * Borrador del tamizaje en curso, compartido por las pantallas de datos y captura. Guarda el
 * estado de la interfaz; las reglas viven en [ValidacionTamizaje] y el registro en [RegistrarTamizaje].
 */
class NuevoTamizajeViewModel(
    private val repositorio: TamizajeRepositorio,
    private val preferencias: Preferencias,
    private val registrarTamizaje: RegistrarTamizaje,
    /** Código del usuario con sesión abierta: es el responsable del registro. */
    private val usuarioActual: () -> String? = { null },
    /** Si el perfil registra hemoglobina (no aplica a promotores). */
    private val perfilRegistraHb: () -> Boolean = { true },
) : ViewModel() {

    var consentimiento by mutableStateOf(false)
    val exclusiones = mutableStateListOf<CriterioExclusion>()
    var codigo by mutableStateOf("")
    var edadMeses by mutableStateOf("")
    var sexo by mutableStateOf<Sexo?>(null)
    var altitud by mutableStateOf(Hemoglobina.ALTITUD_PUNO_MSNM.toString())
    var hb by mutableStateOf("")
    var establecimiento by mutableStateOf("")
    var responsable by mutableStateOf("")
    var metodoHb by mutableStateOf("")

    val fotos = mutableStateMapOf<Modalidad, File>()
    var analizando by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    /** Mostrar la guía ilustrada antes de cada foto (preferencia de Ajustes). */
    val mostrarGuias get() = preferencias.mostrarGuias

    val registraHb get() = perfilRegistraHb()

    /** Momento en que se abrió el formulario, para medir el tiempo por registro. */
    private var inicioMillis = System.currentTimeMillis()

    /** Limpia el borrador y precarga los datos de la jornada guardados en Ajustes. */
    fun reiniciar() {
        val ajustes = preferencias.leer()
        consentimiento = false
        exclusiones.clear()
        codigo = ""
        edadMeses = ""
        sexo = null
        altitud = ajustes.altitudMsnm.toString()
        hb = ""
        establecimiento = ajustes.establecimiento
        responsable = usuarioActual() ?: ajustes.responsable
        metodoHb = ajustes.metodoHb
        fotos.clear()
        error = null
        inicioMillis = System.currentTimeMillis()
    }

    fun alternarExclusion(criterio: CriterioExclusion) {
        if (!exclusiones.remove(criterio)) exclusiones.add(criterio)
    }

    private fun formulario() = FormularioTamizaje(
        consentimiento = consentimiento,
        exclusiones = exclusiones.toSet(),
        codigo = codigo,
        edadMeses = edadMeses,
        sexo = sexo,
        altitud = altitud,
        hb = hb,
        establecimiento = establecimiento,
        responsable = responsable,
        metodoHb = metodoHb,
    )

    /** Devuelve el primer problema del formulario, o null si está completo. */
    fun validarDatos(): String? = ValidacionTamizaje.primerError(formulario())

    fun nuevoArchivo(modalidad: Modalidad): File = repositorio.nuevoArchivoFoto(modalidad)

    fun guardarFoto(modalidad: Modalidad, archivo: File) {
        fotos[modalidad]?.takeIf { it != archivo }?.delete()
        fotos[modalidad] = archivo
    }

    fun analizarYGuardar(onGuardado: (Long) -> Unit) {
        val datos = ValidacionTamizaje.convertir(formulario())
        if (analizando || datos == null || fotos.size < Modalidad.entries.size) return
        analizando = true
        error = null
        viewModelScope.launch {
            try {
                val id = withContext(Dispatchers.Default) { registrarTamizaje(datos, fotos.toMap(), inicioMillis) }
                onGuardado(id)
            } catch (e: Exception) {
                error = "No se pudo analizar: ${e.message}"
            } finally {
                analizando = false
            }
        }
    }
}

package pe.edu.unap.tamizajeanemia.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.edu.unap.tamizajeanemia.clinico.ContextoAltitud
import pe.edu.unap.tamizajeanemia.clinico.EscalaSus
import pe.edu.unap.tamizajeanemia.datos.EncuestaSus
import pe.edu.unap.tamizajeanemia.datos.Preferencias
import pe.edu.unap.tamizajeanemia.datos.Tamizaje
import pe.edu.unap.tamizajeanemia.dominio.FiltroReporte
import pe.edu.unap.tamizajeanemia.dominio.Periodo
import pe.edu.unap.tamizajeanemia.dominio.Reporte
import pe.edu.unap.tamizajeanemia.dominio.ResumenPiloto
import pe.edu.unap.tamizajeanemia.dominio.UsuarioLocal
import pe.edu.unap.tamizajeanemia.dominio.TamizajeRepositorio
import java.io.OutputStream

private const val ESPERA_MS = 5_000L

/** Historial y exportación. */
class InicioViewModel(
    private val repositorio: TamizajeRepositorio,
    val estadoIa: String,
    val usuario: UsuarioLocal,
) : ViewModel() {
    /** El promotor ve solo sus registros; los demás perfiles, los de todo el equipo. */
    val tamizajes: StateFlow<List<Tamizaje>?> = repositorio.todos()
        .map { lista -> if (usuario.rol.veTodoElEquipo) lista else lista.filter { it.responsable == usuario.codigo } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_MS), null)

    suspend fun exportar(salida: OutputStream): Int = repositorio.exportar(salida)
}

/** Un resultado: lectura, corrección de la Hb y eliminación. */
class ResultadoViewModel(
    private val id: Long,
    private val repositorio: TamizajeRepositorio,
    preferencias: Preferencias,
    val contextoAltitud: ContextoAltitud?,
) : ViewModel() {
    val tamizaje: StateFlow<Tamizaje?> =
        repositorio.porId(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_MS), null)
    val metodoHbPorDefecto = preferencias.leer().metodoHb

    fun guardarHb(hb: Double?, metodo: String?) {
        viewModelScope.launch { repositorio.actualizarHb(id, hb, metodo) }
    }

    fun eliminar(t: Tamizaje, alTerminar: () -> Unit) {
        viewModelScope.launch {
            repositorio.eliminar(t)
            alTerminar()
        }
    }
}

/** Estadísticas del piloto y encuesta SUS. */
class PilotoViewModel(
    private val repositorio: TamizajeRepositorio,
    preferencias: Preferencias,
) : ViewModel() {
    val resumen: StateFlow<ResumenPiloto> =
        combine(repositorio.todos(), repositorio.encuestasSus(), ResumenPiloto::calcular)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_MS), ResumenPiloto.calcular(emptyList(), emptyList()))
    val responsablePorDefecto = preferencias.leer().responsable

    fun guardarEncuesta(responsable: String, respuestas: List<Int>, alTerminar: () -> Unit) {
        viewModelScope.launch {
            repositorio.guardarEncuesta(
                EncuestaSus(
                    fechaMillis = System.currentTimeMillis(),
                    responsable = responsable,
                    respuestas = respuestas.joinToString(","),
                    puntaje = EscalaSus.puntaje(respuestas),
                ),
            )
            alTerminar()
        }
    }
}

/** Reportes: filtros y reporte calculado en el dominio. El promotor solo ve sus propios registros. */
class ReportesViewModel(
    repositorio: TamizajeRepositorio,
    usuarioSesion: UsuarioLocal,
) : ViewModel() {
    val usuario = usuarioSesion.codigo
    val veTodoElEquipo = usuarioSesion.rol.veTodoElEquipo
    val veDatosClinicos = usuarioSesion.rol.veDatosClinicos
    val puedeExportar = usuarioSesion.rol.puedeExportar

    private val _filtro = MutableStateFlow(FiltroReporte(responsable = if (veTodoElEquipo) null else usuario))
    val filtro: StateFlow<FiltroReporte> = _filtro

    private val todos = repositorio.todos().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val responsables get() = todos.value.map { it.responsable }.filter { it.isNotBlank() }.distinct().sorted()
    val establecimientos get() = todos.value.map { it.establecimiento }.filter { it.isNotBlank() }.distinct().sorted()

    val reporte: StateFlow<Reporte> = combine(todos, _filtro) { lista, f -> Reporte.generar(lista, f) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_MS), Reporte.generar(emptyList(), _filtro.value))

    fun cambiarPeriodo(p: Periodo) = _filtro.update { it.copy(periodo = p) }
    fun cambiarResponsable(r: String?) { if (veTodoElEquipo) _filtro.update { it.copy(responsable = r) } }
    fun cambiarEstablecimiento(e: String?) = _filtro.update { it.copy(establecimiento = e) }
}

package pe.edu.unap.tamizajeanemia.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pe.edu.unap.tamizajeanemia.Contenedor
import pe.edu.unap.tamizajeanemia.dominio.UsuarioLocal
import pe.edu.unap.tamizajeanemia.ui.acceso.PantallaAcceso
import pe.edu.unap.tamizajeanemia.ui.ajustes.PantallaAjustes
import pe.edu.unap.tamizajeanemia.ui.ayuda.PantallaManual
import pe.edu.unap.tamizajeanemia.ui.inicio.PantallaInicio
import pe.edu.unap.tamizajeanemia.ui.introduccion.PantallaIntroduccion
import pe.edu.unap.tamizajeanemia.ui.nuevo.NuevoTamizajeViewModel
import pe.edu.unap.tamizajeanemia.ui.nuevo.PantallaCaptura
import pe.edu.unap.tamizajeanemia.ui.nuevo.PantallaDatos
import pe.edu.unap.tamizajeanemia.ui.piloto.PantallaEncuestaSus
import pe.edu.unap.tamizajeanemia.ui.piloto.PantallaEstadisticas
import pe.edu.unap.tamizajeanemia.ui.reportes.PantallaReportes
import pe.edu.unap.tamizajeanemia.ui.resultado.PantallaResultado

/** Rutas de navegación en un solo lugar (evita errores de tipeo en cadenas sueltas). */
object Rutas {
    const val INTRODUCCION = "introduccion"
    const val ACCESO = "acceso"
    const val NUEVO_USUARIO = "nuevo_usuario"
    const val INICIO = "inicio"
    const val AJUSTES = "ajustes"
    const val MANUAL = "manual"
    const val REPORTES = "reportes"
    const val ESTADISTICAS = "estadisticas"
    const val ENCUESTA_SUS = "sus"
    const val DATOS = "datos"
    const val CAPTURA = "captura"
    const val RESULTADO = "resultado/{id}"
    fun resultado(id: Long) = "resultado/$id"
}

/** Crea un ViewModel con una fábrica en línea (inyección manual desde el [Contenedor]). */
@Composable
private inline fun <reified VM : ViewModel> vm(key: String? = null, crossinline crear: () -> VM): VM =
    viewModel(key = key, factory = viewModelFactory { initializer { crear() } })

/** Vuelve al acceso, borrando todo el historial de navegación. */
private fun NavHostController.irAlAcceso() = navigate(Rutas.ACCESO) { popUpTo(graph.id) { inclusive = true } }

/**
 * Grafo de navegación. La entrada es siempre el acceso (tras la introducción de la primera vez);
 * toda pantalla de trabajo exige una sesión abierta. No contiene lógica de negocio.
 */
@Composable
fun NavegacionApp(contenedor: Contenedor) {
    val nav = rememberNavController()
    val sesion by contenedor.sesion.collectAsState()
    // Un solo borrador de tamizaje compartido por las pantallas de datos y captura.
    val borrador = vm {
        NuevoTamizajeViewModel(
            contenedor.repositorio, contenedor.preferencias, contenedor.registrarTamizaje,
            usuarioActual = { contenedor.sesion.value?.codigo },
            perfilRegistraHb = { contenedor.sesion.value?.rol?.veDatosClinicos ?: false },
        )
    }
    val volverAlInicio: () -> Unit = { nav.popBackStack(Rutas.INICIO, inclusive = false) }
    val nuevoTamizaje = {
        borrador.reiniciar()
        nav.navigate(Rutas.DATOS) { popUpTo(Rutas.INICIO) }
    }
    val entrada = if (contenedor.preferencias.introduccionVista) Rutas.ACCESO else Rutas.INTRODUCCION

    /** Muestra [contenido] solo con sesión abierta; si no la hay (p. ej. tras cerrar la app), vuelve al acceso. */
    @Composable
    fun ConSesion(contenido: @Composable (UsuarioLocal) -> Unit) {
        val u = sesion
        if (u == null) LaunchedEffect(Unit) { nav.irAlAcceso() } else contenido(u)
    }

    NavHost(navController = nav, startDestination = entrada) {
        composable(Rutas.INTRODUCCION) {
            PantallaIntroduccion(onTerminar = {
                contenedor.preferencias.introduccionVista = true
                // Desde Ajustes se vuelve atrás; en la primera apertura se pasa al acceso.
                if (nav.previousBackStackEntry != null) nav.popBackStack() else nav.irAlAcceso()
            })
        }
        composable(Rutas.ACCESO) {
            PantallaAcceso(contenedor.acceso, onIngreso = { usuario ->
                contenedor.sesion.value = usuario
                nav.navigate(Rutas.INICIO) { popUpTo(Rutas.ACCESO) { inclusive = true } }
            })
        }
        composable(Rutas.NUEVO_USUARIO) {
            ConSesion {
                PantallaAcceso(
                    contenedor.acceso,
                    onIngreso = { nav.popBackStack() },
                    soloRegistro = true,
                    onCancelar = { nav.popBackStack() },
                )
            }
        }
        composable(Rutas.INICIO) {
            ConSesion { usuario ->
                val modelo = vm(key = "inicio-${usuario.codigo}") {
                    InicioViewModel(contenedor.repositorio, contenedor.clasificador.descripcion, usuario)
                }
                PantallaInicio(
                    tamizajes = modelo.tamizajes,
                    estadoIa = modelo.estadoIa,
                    onNuevo = nuevoTamizaje,
                    onAbrir = { id -> nav.navigate(Rutas.resultado(id)) },
                    onAjustes = { nav.navigate(Rutas.AJUSTES) },
                    onEstadisticas = { nav.navigate(Rutas.ESTADISTICAS) },
                    exportar = modelo::exportar,
                    usuario = usuario,
                    onReportes = { nav.navigate(Rutas.REPORTES) },
                    onManual = { nav.navigate(Rutas.MANUAL) },
                )
            }
        }
        composable(Rutas.AJUSTES) {
            ConSesion { usuario ->
                PantallaAjustes(
                    preferencias = contenedor.preferencias,
                    onVolver = { nav.popBackStack() },
                    onVerIntroduccion = { nav.navigate(Rutas.INTRODUCCION) },
                    usuario = usuario,
                    usuarios = contenedor.acceso.usuarios(),
                    onAgregarUsuario = { nav.navigate(Rutas.NUEVO_USUARIO) },
                    onCerrarSesion = {
                        contenedor.sesion.value = null
                        nav.irAlAcceso()
                    },
                    onManual = { nav.navigate(Rutas.MANUAL) },
                )
            }
        }
        composable(Rutas.MANUAL) {
            ConSesion { usuario -> PantallaManual(usuario.rol, onVolver = { nav.popBackStack() }) }
        }
        composable(Rutas.REPORTES) {
            ConSesion { usuario ->
                val modelo = vm(key = "reportes-${usuario.codigo}") { ReportesViewModel(contenedor.repositorio, usuario) }
                PantallaReportes(modelo, onVolver = { nav.popBackStack() }, onAbrir = { id -> nav.navigate(Rutas.resultado(id)) })
            }
        }
        composable(Rutas.ESTADISTICAS) {
            ConSesion {
                val modelo = vm { PilotoViewModel(contenedor.repositorio, contenedor.preferencias) }
                PantallaEstadisticas(
                    resumen = modelo.resumen,
                    onVolver = { nav.popBackStack() },
                    onEncuesta = { nav.navigate(Rutas.ENCUESTA_SUS) },
                )
            }
        }
        composable(Rutas.ENCUESTA_SUS) {
            ConSesion { usuario ->
                val modelo = vm { PilotoViewModel(contenedor.repositorio, contenedor.preferencias) }
                PantallaEncuestaSus(
                    responsablePorDefecto = usuario.codigo,
                    onVolver = { nav.popBackStack() },
                    onGuardar = { responsable, respuestas ->
                        modelo.guardarEncuesta(responsable, respuestas) { nav.popBackStack() }
                    },
                )
            }
        }
        composable(Rutas.DATOS) {
            ConSesion {
                PantallaDatos(vm = borrador, onVolver = { nav.popBackStack() }, onContinuar = { nav.navigate(Rutas.CAPTURA) })
            }
        }
        composable(Rutas.CAPTURA) {
            ConSesion {
                PantallaCaptura(
                    vm = borrador,
                    onVolver = { nav.popBackStack() },
                    onGuardado = { id -> nav.navigate(Rutas.resultado(id)) { popUpTo(Rutas.INICIO) } },
                )
            }
        }
        composable(Rutas.RESULTADO, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entrada ->
            ConSesion { usuario ->
                val id = entrada.arguments!!.getLong("id")
                val modelo = vm(key = "resultado-$id") {
                    ResultadoViewModel(id, contenedor.repositorio, contenedor.preferencias, contenedor.contextoAltitud)
                }
                PantallaResultado(
                    tamizaje = modelo.tamizaje,
                    onVolver = volverAlInicio,
                    onNuevo = nuevoTamizaje,
                    onEliminar = { t -> modelo.eliminar(t, volverAlInicio) },
                    metodoHbPorDefecto = modelo.metodoHbPorDefecto,
                    onGuardarHb = { _, hb, metodo -> modelo.guardarHb(hb, metodo) },
                    contextoAltitud = modelo.contextoAltitud,
                    rol = usuario.rol,
                )
            }
        }
    }
}

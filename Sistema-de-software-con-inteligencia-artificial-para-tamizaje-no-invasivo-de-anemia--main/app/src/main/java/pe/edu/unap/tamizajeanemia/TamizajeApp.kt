package pe.edu.unap.tamizajeanemia

import android.app.Application
import pe.edu.unap.tamizajeanemia.clinico.ContextoAltitud
import pe.edu.unap.tamizajeanemia.datos.BaseDatos
import pe.edu.unap.tamizajeanemia.datos.Preferencias
import pe.edu.unap.tamizajeanemia.datos.RepositorioTamizajes
import kotlinx.coroutines.flow.MutableStateFlow
import pe.edu.unap.tamizajeanemia.datos.UsuariosLocales
import pe.edu.unap.tamizajeanemia.dominio.RegistrarTamizaje
import pe.edu.unap.tamizajeanemia.dominio.ServicioAcceso
import pe.edu.unap.tamizajeanemia.dominio.UsuarioLocal
import pe.edu.unap.tamizajeanemia.dominio.TamizajeRepositorio
import pe.edu.unap.tamizajeanemia.ia.ClasificadorAnemia
import pe.edu.unap.tamizajeanemia.ia.Colorimetria

class TamizajeApp : Application() {
    lateinit var contenedor: Contenedor
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = Contenedor(this)
    }
}

/**
 * Raíz de composición: único lugar donde se crean las dependencias concretas (inyección manual,
 * suficiente para el prototipo). El resto de la app recibe interfaces y casos de uso.
 */
class Contenedor(app: Application) {
    private val baseDatos = BaseDatos.crear(app)
    val repositorio: TamizajeRepositorio =
        RepositorioTamizajes(baseDatos.tamizajes(), baseDatos.encuestasSus(), app.filesDir)
    val preferencias = Preferencias(app)
    val clasificador: ClasificadorAnemia by lazy { ClasificadorAnemia.crear(app) }
    val contextoAltitud: ContextoAltitud? by lazy {
        runCatching {
            ContextoAltitud.desdeJson(app.assets.open(ContextoAltitud.ASSET).bufferedReader().readText())
        }.getOrNull()
    }
    val acceso = ServicioAcceso(UsuariosLocales(app))

    /** Usuario con sesión abierta; se pide de nuevo el PIN cada vez que se abre la app. */
    val sesion = MutableStateFlow<UsuarioLocal?>(null)

    val registrarTamizaje = RegistrarTamizaje(
        repositorio = repositorio,
        clasificador = { clasificador },
        colorimetria = { modalidad, archivo -> Colorimetria.calcular(archivo, modalidad.guia)?.codificar() },
    )
}

package pe.edu.unap.tamizajeanemia.datos

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pe.edu.unap.tamizajeanemia.dominio.TamizajeRepositorio
import pe.edu.unap.tamizajeanemia.ia.Modalidad
import java.io.File
import java.io.OutputStream

class RepositorioTamizajes(
    private val dao: TamizajeDao,
    private val susDao: EncuestaSusDao,
    raizArchivos: File,
) : TamizajeRepositorio {
    /** Las fotos van al almacenamiento privado de la app: no aparecen en la galería. */
    private val carpetaFotos = File(raizArchivos, "fotos").apply { mkdirs() }

    override fun todos() = dao.todos()

    override fun porId(id: Long) = dao.porId(id)

    override suspend fun guardar(tamizaje: Tamizaje): Long = dao.insertar(tamizaje)

    /** Registra o corrige la Hb de referencia (p. ej. cuando el resultado llega después). */
    override suspend fun actualizarHb(id: Long, hb: Double?, metodo: String?) = dao.actualizarHb(id, hb, metodo)

    /** Borra el registro y sus fotos del equipo. */
    override suspend fun eliminar(tamizaje: Tamizaje) = withContext(Dispatchers.IO) {
        dao.eliminar(tamizaje)
        listOf(tamizaje.rutaConjuntiva, tamizaje.rutaPalma, tamizaje.rutaUna).forEach { File(it).delete() }
    }

    override fun encuestasSus() = susDao.todas()

    override suspend fun guardarEncuesta(encuesta: EncuestaSus) = susDao.insertar(encuesta)

    override suspend fun exportar(salida: OutputStream): Int = withContext(Dispatchers.IO) {
        Exportador.exportarZip(dao.listaCompleta(), susDao.listaCompleta(), salida)
    }

    override fun nuevoArchivoFoto(modalidad: Modalidad): File =
        File(carpetaFotos, "${System.currentTimeMillis()}_${modalidad.name.lowercase()}.jpg")
}

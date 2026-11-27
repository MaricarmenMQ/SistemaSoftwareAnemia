package pe.edu.unap.tamizajeanemia.dominio

import kotlinx.coroutines.flow.Flow
import pe.edu.unap.tamizajeanemia.datos.EncuestaSus
import pe.edu.unap.tamizajeanemia.datos.Tamizaje
import pe.edu.unap.tamizajeanemia.ia.Modalidad
import java.io.File
import java.io.OutputStream

/**
 * Contrato de acceso a los datos del estudio. La capa de dominio y los ViewModels dependen de
 * esta interfaz y no de Room, para poder probarlos con una implementación falsa en memoria.
 */
interface TamizajeRepositorio {
    fun todos(): Flow<List<Tamizaje>>
    fun porId(id: Long): Flow<Tamizaje?>
    suspend fun guardar(tamizaje: Tamizaje): Long
    suspend fun actualizarHb(id: Long, hb: Double?, metodo: String?)
    suspend fun eliminar(tamizaje: Tamizaje)
    fun encuestasSus(): Flow<List<EncuestaSus>>
    suspend fun guardarEncuesta(encuesta: EncuestaSus): Long
    suspend fun exportar(salida: OutputStream): Int
    fun nuevoArchivoFoto(modalidad: Modalidad): File
}

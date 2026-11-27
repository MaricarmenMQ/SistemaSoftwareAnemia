package pe.edu.unap.tamizajeanemia.datos

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface TamizajeDao {
    @Query("SELECT * FROM tamizajes ORDER BY fechaMillis DESC")
    fun todos(): Flow<List<Tamizaje>>

    @Query("SELECT * FROM tamizajes ORDER BY fechaMillis")
    suspend fun listaCompleta(): List<Tamizaje>

    @Query("SELECT * FROM tamizajes WHERE id = :id")
    fun porId(id: Long): Flow<Tamizaje?>

    @Insert
    suspend fun insertar(tamizaje: Tamizaje): Long

    @Delete
    suspend fun eliminar(tamizaje: Tamizaje)

    @Query("UPDATE tamizajes SET hbObservada = :hb, metodoHb = :metodo WHERE id = :id")
    suspend fun actualizarHb(id: Long, hb: Double?, metodo: String?)
}

@Dao
interface EncuestaSusDao {
    @Query("SELECT * FROM encuestas_sus ORDER BY fechaMillis DESC")
    fun todas(): Flow<List<EncuestaSus>>

    @Query("SELECT * FROM encuestas_sus ORDER BY fechaMillis")
    suspend fun listaCompleta(): List<EncuestaSus>

    @Insert
    suspend fun insertar(encuesta: EncuestaSus): Long
}

/**
 * v2: datos del protocolo de estudio (consentimiento, establecimiento, responsable, método de Hb).
 * v3: duración de cada registro y encuestas SUS de la prueba piloto.
 * v4: índices de color (colorimetría) de cada zona.
 * Las migraciones son automáticas y conservan los registros anteriores.
 */
@Database(
    entities = [Tamizaje::class, EncuestaSus::class],
    version = 4,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
    ],
)
abstract class BaseDatos : RoomDatabase() {
    abstract fun tamizajes(): TamizajeDao
    abstract fun encuestasSus(): EncuestaSusDao

    companion object {
        fun crear(context: Context): BaseDatos =
            Room.databaseBuilder(context, BaseDatos::class.java, "tamizaje.db").build()
    }
}

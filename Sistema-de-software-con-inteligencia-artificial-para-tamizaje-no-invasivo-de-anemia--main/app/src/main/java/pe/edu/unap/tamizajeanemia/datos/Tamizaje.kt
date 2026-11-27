package pe.edu.unap.tamizajeanemia.datos

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import pe.edu.unap.tamizajeanemia.clinico.CriterioAjuste
import pe.edu.unap.tamizajeanemia.clinico.GradoAnemia
import pe.edu.unap.tamizajeanemia.clinico.Hemoglobina
import pe.edu.unap.tamizajeanemia.clinico.Sexo

/**
 * Un tamizaje registrado en el equipo. No guarda nombres: el niño se identifica solo con
 * un código anónimo asignado por el equipo de campo.
 */
@Entity(tableName = "tamizajes")
data class Tamizaje(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fechaMillis: Long,
    val codigoParticipante: String,
    val edadMeses: Int,
    val sexo: Sexo,
    val altitudMsnm: Int,
    /** Hb medida con hemoglobinómetro (g/dL), si se tomó. Es la etiqueta de referencia. */
    val hbObservada: Double?,
    val rutaConjuntiva: String,
    val rutaPalma: String,
    val rutaUna: String,
    val probabilidadIa: Float,
    val probConjuntiva: Float?,
    val probPalma: Float?,
    val probUna: Float?,
    val modeloIa: String,
    val iaSimulada: Boolean,
    /** Consentimiento informado firmado por el padre, madre o tutor. Los registros de la v1 quedan en falso. */
    @ColumnInfo(defaultValue = "0") val consentimiento: Boolean = false,
    @ColumnInfo(defaultValue = "''") val establecimiento: String = "",
    /** Código de quien tomó las fotos y los datos (no su nombre). */
    @ColumnInfo(defaultValue = "''") val responsable: String = "",
    /** Equipo o método con que se midió la Hb de referencia (p. ej. "HemoCue Hb 201+"). */
    val metodoHb: String? = null,
    /** Segundos desde que se abrió el formulario hasta que se guardó (métrica de la prueba piloto). */
    val duracionSegundos: Int? = null,
    /** Índices de color de cada zona ("l;a;b;eritema;r", ver IndicesColor). */
    val colorConjuntiva: String? = null,
    val colorPalma: String? = null,
    val colorUna: String? = null,
) {
    /** Hb corregida con el criterio oficial (OMS 2024 · NTS 213). */
    val hbCorregida: Double? get() = hbObservada?.let { Hemoglobina.corregir(it, altitudMsnm) }

    fun hbCorregida(criterio: CriterioAjuste): Double? = hbObservada?.let { Hemoglobina.corregir(it, altitudMsnm, criterio) }

    fun grado(criterio: CriterioAjuste?): GradoAnemia? {
        val hb = if (criterio == null) hbObservada else hbCorregida(criterio)
        return hb?.let { Hemoglobina.clasificar(it, edadMeses) }
    }

    val granAltitud get() = altitudMsnm >= Hemoglobina.GRAN_ALTITUD_MSNM
}

/** Una aplicación de la escala SUS (System Usability Scale) al usuario de la app. */
@Entity(tableName = "encuestas_sus")
data class EncuestaSus(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fechaMillis: Long,
    /** Código de quien respondió (no su nombre). */
    val responsable: String,
    /** Diez respuestas de 1 (muy en desacuerdo) a 5 (muy de acuerdo), separadas por comas. */
    val respuestas: String,
    val puntaje: Double,
)

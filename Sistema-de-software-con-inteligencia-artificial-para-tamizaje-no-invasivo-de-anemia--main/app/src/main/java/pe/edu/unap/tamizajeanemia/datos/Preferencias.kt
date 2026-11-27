package pe.edu.unap.tamizajeanemia.datos

import android.content.Context
import androidx.core.content.edit
import pe.edu.unap.tamizajeanemia.clinico.Hemoglobina

/** Datos de la jornada de campo que se repiten en cada tamizaje y se precargan en el formulario. */
data class AjustesCampo(
    val establecimiento: String = "",
    val responsable: String = "",
    val altitudMsnm: Int = Hemoglobina.ALTITUD_PUNO_MSNM,
    val metodoHb: String = "",
)

class Preferencias(context: Context) {
    private val prefs = context.getSharedPreferences("ajustes_campo", Context.MODE_PRIVATE)

    fun leer() = AjustesCampo(
        establecimiento = prefs.getString("establecimiento", "").orEmpty(),
        responsable = prefs.getString("responsable", "").orEmpty(),
        altitudMsnm = prefs.getInt("altitud", Hemoglobina.ALTITUD_PUNO_MSNM),
        metodoHb = prefs.getString("metodo_hb", "").orEmpty(),
    )

    /** Mostrar la guía ilustrada antes de cada foto (se puede desactivar con experiencia). */
    var mostrarGuias: Boolean
        get() = prefs.getBoolean("mostrar_guias", true)
        set(valor) = prefs.edit { putBoolean("mostrar_guias", valor) }

    /** Si ya se vio la introducción de la primera apertura. */
    var introduccionVista: Boolean
        get() = prefs.getBoolean("introduccion_vista", false)
        set(valor) = prefs.edit { putBoolean("introduccion_vista", valor) }

    fun guardar(ajustes: AjustesCampo) = prefs.edit {
        putString("establecimiento", ajustes.establecimiento.trim())
        putString("responsable", ajustes.responsable.trim())
        putInt("altitud", ajustes.altitudMsnm)
        putString("metodo_hb", ajustes.metodoHb.trim())
    }
}

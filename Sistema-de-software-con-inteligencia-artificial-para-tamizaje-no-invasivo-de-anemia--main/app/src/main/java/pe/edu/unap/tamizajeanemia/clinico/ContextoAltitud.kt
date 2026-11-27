package pe.edu.unap.tamizajeanemia.clinico

import org.json.JSONObject

/** Una banda de altitud con datos poblacionales (SIEN-HIS 2025). */
data class BandaAltitud(
    val desde: Int,
    val hasta: Int,
    val etiqueta: String,
    val n: Int,
    val hbMediana: Double,
    val prevalenciaOms2024: Double,
)

/**
 * Contexto poblacional por altitud, generado por ml/analizar_sien.py a partir de los datos
 * abiertos del SIEN-HIS (INS/CENAN). Solo informa; no modifica la estimación ni el diagnóstico.
 */
class ContextoAltitud(val fuente: String, val bandas: List<BandaAltitud>) {

    fun banda(altitudMsnm: Int): BandaAltitud? = bandas.firstOrNull { altitudMsnm >= it.desde && altitudMsnm < it.hasta }

    companion object {
        const val ASSET = "contexto/altitud_sien.json"

        fun desdeJson(texto: String): ContextoAltitud {
            val json = JSONObject(texto)
            val arreglo = json.getJSONArray("bandas")
            val bandas = (0 until arreglo.length()).map { i ->
                val b = arreglo.getJSONObject(i)
                BandaAltitud(
                    desde = b.getInt("desde"),
                    hasta = b.getInt("hasta"),
                    etiqueta = b.getString("etiqueta"),
                    n = b.getInt("n"),
                    hbMediana = b.getDouble("hb_mediana"),
                    prevalenciaOms2024 = b.getDouble("prevalencia_oms_2024"),
                )
            }
            return ContextoAltitud(json.getString("fuente"), bandas)
        }
    }
}

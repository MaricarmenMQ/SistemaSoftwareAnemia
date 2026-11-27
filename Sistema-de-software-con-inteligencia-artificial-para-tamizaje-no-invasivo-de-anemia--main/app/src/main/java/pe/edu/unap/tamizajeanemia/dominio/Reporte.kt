package pe.edu.unap.tamizajeanemia.dominio

import pe.edu.unap.tamizajeanemia.clinico.GradoAnemia
import pe.edu.unap.tamizajeanemia.clinico.Hemoglobina
import pe.edu.unap.tamizajeanemia.datos.Tamizaje
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class Periodo(val etiqueta: String, val dias: Int?) {
    HOY("Hoy", 0),
    SEMANA("7 días", 7),
    MES("30 días", 30),
    TODO("Todo", null),
}

/** Filtros del reporte; null significa «todos». */
data class FiltroReporte(
    val periodo: Periodo = Periodo.MES,
    val responsable: String? = null,
    val establecimiento: String? = null,
)

data class FilaGrupo(val nombre: String, val tamizajes: Int, val riesgoAlto: Int, val conHb: Int, val conAnemiaHb: Int)

/** Reporte operativo para el establecimiento y el estudio. */
data class Reporte(
    val filtro: FiltroReporte,
    val desdeMillis: Long?,
    val hastaMillis: Long,
    val total: Int,
    val porNivel: Map<NivelRiesgo, Int>,
    val conHb: Int,
    /** Severidad por Hb (OMS 2024 · NTS 213) entre los que tienen Hb. */
    val porSeveridad: Map<GradoAnemia, Int>,
    /** Riesgo alto o intermedio sin Hb registrada: niños a derivar o con resultado pendiente. */
    val pendientes: List<Tamizaje>,
    val granAltitud: Int,
    val porResponsable: List<FilaGrupo>,
    val porEstablecimiento: List<FilaGrupo>,
) {
    fun aCsv(): String {
        val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
        val sb = StringBuilder()
        sb.append("Reporte de tamizaje de anemia infantil\n")
        sb.append("Periodo,${filtro.periodo.etiqueta},${desdeMillis?.let { fecha.format(Date(it)) } ?: "inicio"},${fecha.format(Date(hastaMillis))}\n")
        sb.append("Responsable,${filtro.responsable ?: "todos"}\nEstablecimiento,${filtro.establecimiento ?: "todos"}\n\n")
        sb.append("Indicador,Valor\n")
        sb.append("Tamizajes,$total\n")
        NivelRiesgo.entries.forEach { sb.append("${it.etiqueta},${porNivel[it] ?: 0}\n") }
        sb.append("Con Hb registrada,$conHb\n")
        GradoAnemia.entries.forEach { sb.append("${it.etiqueta} (por Hb),${porSeveridad[it] ?: 0}\n") }
        sb.append("Derivaciones o Hb pendientes,${pendientes.size}\n")
        sb.append("Residentes a 3700 m o más,$granAltitud\n\n")
        for ((titulo, filas) in listOf("Responsable" to porResponsable, "Establecimiento" to porEstablecimiento)) {
            sb.append("$titulo,Tamizajes,Riesgo alto,Con Hb,Con anemia por Hb\n")
            filas.forEach { sb.append("\"${it.nombre}\",${it.tamizajes},${it.riesgoAlto},${it.conHb},${it.conAnemiaHb}\n") }
            sb.append('\n')
        }
        sb.append("Pendientes (código, fecha, riesgo)\n")
        pendientes.forEach { sb.append("${it.codigoParticipante},${fecha.format(Date(it.fechaMillis))},${NivelRiesgo.de(it.probabilidadIa).etiqueta}\n") }
        return sb.toString()
    }

    companion object {
        private const val DIA_MS = 86_400_000L

        fun generar(tamizajes: List<Tamizaje>, filtro: FiltroReporte, ahora: Long = System.currentTimeMillis()): Reporte {
            val desde = filtro.periodo.dias?.let { dias ->
                // «Hoy» y los demás periodos empiezan a medianoche (hora local).
                val cal = Calendar.getInstance().apply {
                    timeInMillis = ahora
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                cal.timeInMillis - dias * DIA_MS
            }
            val lista = tamizajes.filter { t ->
                (desde == null || t.fechaMillis >= desde) &&
                    (filtro.responsable == null || t.responsable == filtro.responsable) &&
                    (filtro.establecimiento == null || t.establecimiento == filtro.establecimiento)
            }
            val conHb = lista.filter { it.hbObservada != null }
            fun grupos(clave: (Tamizaje) -> String) = lista.groupBy { clave(it).ifBlank { "Sin dato" } }
                .map { (nombre, g) ->
                    FilaGrupo(
                        nombre = nombre,
                        tamizajes = g.size,
                        riesgoAlto = g.count { NivelRiesgo.de(it.probabilidadIa) == NivelRiesgo.ALTO },
                        conHb = g.count { it.hbObservada != null },
                        conAnemiaHb = g.count { it.grado(Hemoglobina.CRITERIO_PRINCIPAL)?.conAnemia == true },
                    )
                }.sortedByDescending { it.tamizajes }
            return Reporte(
                filtro = filtro,
                desdeMillis = desde,
                hastaMillis = ahora,
                total = lista.size,
                porNivel = lista.groupingBy { NivelRiesgo.de(it.probabilidadIa) }.eachCount(),
                conHb = conHb.size,
                porSeveridad = conHb.groupingBy { it.grado(Hemoglobina.CRITERIO_PRINCIPAL)!! }.eachCount(),
                pendientes = lista.filter { it.hbObservada == null && NivelRiesgo.de(it.probabilidadIa) != NivelRiesgo.BAJO }
                    .sortedByDescending { it.probabilidadIa },
                granAltitud = lista.count { it.granAltitud },
                porResponsable = grupos { it.responsable },
                porEstablecimiento = grupos { it.establecimiento },
            )
        }
    }
}

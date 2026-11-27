package pe.edu.unap.tamizajeanemia.dominio

import pe.edu.unap.tamizajeanemia.clinico.Concordancia
import pe.edu.unap.tamizajeanemia.clinico.CriterioAjuste
import pe.edu.unap.tamizajeanemia.datos.EncuestaSus
import pe.edu.unap.tamizajeanemia.datos.Tamizaje

data class ResumenTiempos(val n: Int, val mediana: Int, val promedio: Int, val minimo: Int, val maximo: Int)

/** Métricas de la prueba piloto (fase 6 de la propuesta), calculadas fuera de la interfaz. */
data class ResumenPiloto(
    val totalTamizajes: Int,
    /** Registros con Hb de referencia y analizados con un modelo real: los que cuentan para la concordancia. */
    val evaluables: Int,
    val concordanciaOms: Concordancia,
    val concordanciaCdc: Concordancia,
    val concordanciaSinAjuste: Concordancia,
    val tiempos: ResumenTiempos?,
    val encuestas: Int,
    val susPromedio: Double?,
) {
    companion object {
        /** Corte provisional de la IA para considerar el tamizaje positivo (igual al semáforo "alto"). */
        const val CORTE_IA = 0.5f

        fun calcular(tamizajes: List<Tamizaje>, encuestas: List<EncuestaSus>): ResumenPiloto {
            val evaluables = tamizajes.filter { it.hbObservada != null && !it.iaSimulada }
            fun concordancia(criterio: CriterioAjuste?) =
                Concordancia.de(evaluables.map { (it.probabilidadIa >= CORTE_IA) to it.grado(criterio)!!.conAnemia })
            val d = tamizajes.mapNotNull { it.duracionSegundos }.sorted()
            val tiempos = if (d.isEmpty()) null else ResumenTiempos(
                n = d.size,
                mediana = if (d.size % 2 == 1) d[d.size / 2] else (d[d.size / 2 - 1] + d[d.size / 2]) / 2,
                promedio = d.average().toInt(),
                minimo = d.first(),
                maximo = d.last(),
            )
            return ResumenPiloto(
                totalTamizajes = tamizajes.size,
                evaluables = evaluables.size,
                concordanciaOms = concordancia(CriterioAjuste.OMS_2024),
                concordanciaCdc = concordancia(CriterioAjuste.CDC_1989),
                concordanciaSinAjuste = concordancia(null),
                tiempos = tiempos,
                encuestas = encuestas.size,
                susPromedio = encuestas.takeIf { it.isNotEmpty() }?.map { it.puntaje }?.average(),
            )
        }
    }
}

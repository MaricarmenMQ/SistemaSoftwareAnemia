package pe.edu.unap.tamizajeanemia.clinico

/**
 * Métricas de la prueba piloto (propuesta, fase 6): concordancia de la IA con la Hb de
 * referencia (matriz de confusión y Kappa de Cohen) y usabilidad con la escala SUS.
 */
data class Concordancia(
    val vp: Int,
    val fp: Int,
    val vn: Int,
    val fn: Int,
) {
    val n get() = vp + fp + vn + fn
    val sensibilidad: Double? get() = proporcion(vp, vp + fn)
    val especificidad: Double? get() = proporcion(vn, vn + fp)
    val vpp: Double? get() = proporcion(vp, vp + fp)
    val vpn: Double? get() = proporcion(vn, vn + fn)
    val exactitud: Double? get() = proporcion(vp + vn, n)
    val prevalencia: Double? get() = proporcion(vp + fn, n)

    /** Kappa de Cohen; null si no se puede calcular (sin datos o acuerdo esperado = 1). */
    val kappa: Double?
        get() {
            if (n == 0) return null
            val total = n.toDouble()
            val observado = (vp + vn) / total
            val esperado = ((vp + fp) * (vp + fn) + (fn + vn) * (fp + vn)) / (total * total)
            return if (esperado >= 1.0) null else (observado - esperado) / (1 - esperado)
        }

    companion object {
        /** Pares (IA positiva, referencia positiva). */
        fun de(pares: List<Pair<Boolean, Boolean>>) = Concordancia(
            vp = pares.count { (ia, ref) -> ia && ref },
            fp = pares.count { (ia, ref) -> ia && !ref },
            vn = pares.count { (ia, ref) -> !ia && !ref },
            fn = pares.count { (ia, ref) -> !ia && ref },
        )

        private fun proporcion(a: Int, b: Int): Double? = if (b == 0) null else a.toDouble() / b
    }
}

/** Interpretación de Landis y Koch (1977). */
fun interpretarKappa(kappa: Double): String = when {
    kappa < 0 -> "Pobre (peor que el azar)"
    kappa <= 0.20 -> "Leve"
    kappa <= 0.40 -> "Aceptable"
    kappa <= 0.60 -> "Moderada"
    kappa <= 0.80 -> "Considerable"
    else -> "Casi perfecta"
}

object EscalaSus {
    /** Ítems estándar de la System Usability Scale (Brooke, 1996), adaptados al español. */
    val PREGUNTAS = listOf(
        "Creo que me gustaría usar esta aplicación con frecuencia.",
        "Encontré la aplicación innecesariamente compleja.",
        "Pensé que la aplicación era fácil de usar.",
        "Creo que necesitaría el apoyo de una persona técnica para poder usar esta aplicación.",
        "Encontré que las distintas funciones de la aplicación estaban bien integradas.",
        "Pensé que había demasiada inconsistencia en la aplicación.",
        "Imagino que la mayoría de las personas aprenderían a usar esta aplicación muy rápidamente.",
        "Encontré la aplicación muy engorrosa de usar.",
        "Me sentí con confianza al usar la aplicación.",
        "Necesité aprender muchas cosas antes de poder empezar a usar esta aplicación.",
    )

    /** Puntaje 0–100 a partir de diez respuestas de 1 a 5. */
    fun puntaje(respuestas: List<Int>): Double {
        require(respuestas.size == 10 && respuestas.all { it in 1..5 }) { "Se esperan 10 respuestas de 1 a 5" }
        // Ítems impares (positivos): respuesta − 1. Ítems pares (negativos): 5 − respuesta.
        return respuestas.mapIndexed { i, r -> if (i % 2 == 0) r - 1 else 5 - r }.sum() * 2.5
    }

    /** Referencias habituales: 68 es el promedio de la escala (Sauro, 2011). */
    fun interpretar(puntaje: Double): String = when {
        puntaje >= 80.3 -> "Excelente"
        puntaje >= 68 -> "Buena (sobre el promedio)"
        puntaje >= 51 -> "Aceptable con mejoras"
        else -> "Baja: revisar la interfaz"
    }
}

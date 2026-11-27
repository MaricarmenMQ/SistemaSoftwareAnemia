package pe.edu.unap.tamizajeanemia.dominio

/**
 * Semáforo de la estimación por imágenes. Los cortes (0,3 y 0,5) son provisionales y se definirán
 * con la validación de los modelos en el altiplano.
 *
 * [recomendacion] es para el personal de salud; [indicacionSimple] es para promotores y agentes
 * comunitarios, en lenguaje cotidiano y siempre con una acción concreta.
 */
enum class NivelRiesgo(val etiqueta: String, val recomendacion: String, val indicacionSimple: String) {
    BAJO(
        "Riesgo bajo",
        "Sin señales de palidez en las imágenes. Continuar con los controles de crecimiento y desarrollo.",
        "Las fotos no muestran palidez. Siga llevando al niño a sus controles de siempre.",
    ),
    MEDIO(
        "Riesgo intermedio",
        "Hay algunas señales de palidez. Conviene medir la hemoglobina en el próximo control.",
        "Hay algo de palidez. En su próximo control, pida que le midan la hemoglobina.",
    ),
    ALTO(
        "Riesgo alto",
        "Se sugiere medir la hemoglobina en el establecimiento de salud lo antes posible.",
        "Lleve al niño al establecimiento de salud para que le midan la hemoglobina lo antes posible.",
    ),
    ;

    companion object {
        const val CORTE_MEDIO = 0.3f
        const val CORTE_ALTO = 0.5f

        fun de(probabilidad: Float) = when {
            probabilidad >= CORTE_ALTO -> ALTO
            probabilidad >= CORTE_MEDIO -> MEDIO
            else -> BAJO
        }
    }
}

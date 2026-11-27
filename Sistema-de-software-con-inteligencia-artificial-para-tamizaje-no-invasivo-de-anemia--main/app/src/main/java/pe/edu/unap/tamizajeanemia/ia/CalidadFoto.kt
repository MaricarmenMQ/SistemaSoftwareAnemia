package pe.edu.unap.tamizajeanemia.ia

import java.io.File

enum class ProblemaFoto(val mensaje: String) {
    OSCURA("Muy oscura: busque más luz o encienda la linterna"),
    SOBREEXPUESTA("Sobreexpuesta: hay demasiada luz o reflejo"),
    BORROSA("Posiblemente borrosa: sostenga firme el celular y repita"),
}

/**
 * Control de calidad simple sobre la zona del recuadro guía: brillo medio y nitidez (varianza
 * del laplaciano). Los umbrales son conservadores y deben ajustarse con fotos reales del campo.
 */
object CalidadFoto {
    const val BRILLO_MIN = 50.0
    const val BRILLO_MAX = 225.0
    const val NITIDEZ_MIN = 15.0

    /** Evalúa la zona central de la foto que corresponde al recuadro [guia] de la cámara. */
    fun evaluar(archivo: File, guia: Pair<Float, Float>): List<ProblemaFoto> {
        val (pixeles, w, h) = pixelesZonaGuia(archivo, guia) ?: return emptyList()
        return evaluarPixeles(pixeles, w, h)
    }

    /** Versión pura (sin Android) para poder probarla: [pixeles] en formato ARGB. */
    fun evaluarPixeles(pixeles: IntArray, ancho: Int, alto: Int): List<ProblemaFoto> {
        val gris = DoubleArray(pixeles.size) { i ->
            val p = pixeles[i]
            0.299 * ((p shr 16) and 0xFF) + 0.587 * ((p shr 8) and 0xFF) + 0.114 * (p and 0xFF)
        }
        val brillo = gris.average()
        val problemas = mutableListOf<ProblemaFoto>()
        if (brillo < BRILLO_MIN) problemas += ProblemaFoto.OSCURA
        if (brillo > BRILLO_MAX) problemas += ProblemaFoto.SOBREEXPUESTA
        if (ancho >= 3 && alto >= 3 && varianzaLaplaciano(gris, ancho, alto) < NITIDEZ_MIN) {
            problemas += ProblemaFoto.BORROSA
        }
        return problemas
    }

    private fun varianzaLaplaciano(gris: DoubleArray, ancho: Int, alto: Int): Double {
        var suma = 0.0
        var sumaCuadrados = 0.0
        var n = 0
        for (y in 1 until alto - 1) {
            for (x in 1 until ancho - 1) {
                val i = y * ancho + x
                val lap = gris[i - 1] + gris[i + 1] + gris[i - ancho] + gris[i + ancho] - 4 * gris[i]
                suma += lap
                sumaCuadrados += lap * lap
                n++
            }
        }
        val media = suma / n
        return sumaCuadrados / n - media * media
    }
}

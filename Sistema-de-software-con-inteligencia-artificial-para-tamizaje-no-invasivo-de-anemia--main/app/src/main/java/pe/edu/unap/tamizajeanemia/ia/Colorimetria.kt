package pe.edu.unap.tamizajeanemia.ia

import android.graphics.Bitmap
import java.io.File
import java.util.Locale
import kotlin.math.cbrt
import kotlin.math.ln
import kotlin.math.pow

/**
 * Índices de color de la zona fotografiada, como en la colorimetría con smartphone para anemia
 * (Wemyss et al., 2023, PLoS ONE): CIELAB (L*, a*, b*), índice de eritema y cromaticidad r.
 * Se calculan sobre las mismas tres zonas del estudio (conjuntiva, palma, uña), sin fotografiar
 * el rostro. Son variables para el análisis y el dataset; no intervienen en la estimación de la IA.
 */
data class IndicesColor(
    val l: Double,
    val a: Double,
    val b: Double,
    /** ln(R̄/Ḡ) × 100: mayor enrojecimiento → valor más alto; la palidez lo reduce. */
    val eritema: Double,
    /** R̄ / (R̄ + Ḡ + B̄). */
    val rCromaticidad: Double,
) {
    /** Formato compacto para guardar en la base de datos: "l;a;b;eritema;r". */
    fun codificar(): String = listOf(l, a, b, eritema, rCromaticidad).joinToString(";") { "%.3f".format(Locale.ROOT, it) }

    companion object {
        val COLUMNAS = listOf("L", "a", "b", "eritema", "r")

        fun decodificar(texto: String?): IndicesColor? {
            val v = texto?.split(';')?.mapNotNull { it.toDoubleOrNull() }?.takeIf { it.size == 5 } ?: return null
            return IndicesColor(v[0], v[1], v[2], v[3], v[4])
        }
    }
}

object Colorimetria {
    fun calcular(archivo: File, guia: Pair<Float, Float>): IndicesColor? =
        pixelesZonaGuia(archivo, guia)?.let { (pixeles, _, _) -> desdePixeles(pixeles) }

    /** Versión pura (sin Android) para poder probarla: [pixeles] en formato ARGB. */
    fun desdePixeles(pixeles: IntArray): IndicesColor? {
        if (pixeles.isEmpty()) return null
        var r = 0.0
        var g = 0.0
        var b = 0.0
        for (p in pixeles) {
            r += (p shr 16) and 0xFF
            g += (p shr 8) and 0xFF
            b += p and 0xFF
        }
        val n = pixeles.size.toDouble()
        r /= n; g /= n; b /= n
        val (l, aEstrella, bEstrella) = rgbALab(r, g, b)
        val suma = r + g + b
        return IndicesColor(
            l = l,
            a = aEstrella,
            b = bEstrella,
            eritema = 100 * ln((r + 1) / (g + 1)),
            rCromaticidad = if (suma == 0.0) 1.0 / 3 else r / suma,
        )
    }

    /** sRGB (0–255) → CIELAB con iluminante D65. */
    fun rgbALab(r: Double, g: Double, b: Double): Triple<Double, Double, Double> {
        fun lineal(c: Double): Double {
            val v = c / 255
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        val rl = lineal(r)
        val gl = lineal(g)
        val bl = lineal(b)
        val x = (0.4124 * rl + 0.3576 * gl + 0.1805 * bl) / 0.95047
        val y = 0.2126 * rl + 0.7152 * gl + 0.0722 * bl
        val z = (0.0193 * rl + 0.1192 * gl + 0.9505 * bl) / 1.08883
        fun f(t: Double) = if (t > 216.0 / 24389) cbrt(t) else (24389.0 / 27 * t + 16) / 116
        val fx = f(x)
        val fy = f(y)
        val fz = f(z)
        return Triple(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }
}

/**
 * Píxeles ARGB de la zona central de la foto que corresponde al recuadro [guia] de la cámara,
 * junto con su ancho y alto. El recuadro se dibuja sobre la vista previa, que recorta los lados
 * de la foto: su ancho en la foto se aproxima con el mismo factor que usa el recorte de los modelos.
 */
internal fun pixelesZonaGuia(archivo: File, guia: Pair<Float, Float>): Triple<IntArray, Int, Int>? {
    val bitmap = decodificarReducida(archivo, 512) ?: return null
    val w = (bitmap.width * guia.first * 0.76f).toInt().coerceIn(8, bitmap.width)
    val h = (bitmap.height * guia.second).toInt().coerceIn(8, bitmap.height)
    val zona = Bitmap.createBitmap(bitmap, (bitmap.width - w) / 2, (bitmap.height - h) / 2, w, h)
    return Triple(IntArray(w * h).also { zona.getPixels(it, 0, w, 0, 0, w, h) }, w, h)
}

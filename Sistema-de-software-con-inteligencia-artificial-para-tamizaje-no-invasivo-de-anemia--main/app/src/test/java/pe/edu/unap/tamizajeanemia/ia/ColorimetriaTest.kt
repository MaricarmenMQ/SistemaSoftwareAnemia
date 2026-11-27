package pe.edu.unap.tamizajeanemia.ia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorimetriaTest {
    private fun rgb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    @Test
    fun labDeReferencia() {
        // Blanco D65 → L* 100, a* 0, b* 0; rojo sRGB puro → L* ≈ 53,2, a* ≈ 80,1, b* ≈ 67,2.
        val (l, a, b) = Colorimetria.rgbALab(255.0, 255.0, 255.0)
        assertEquals(100.0, l, 0.1); assertEquals(0.0, a, 0.2); assertEquals(0.0, b, 0.2)
        val (lr, ar, br) = Colorimetria.rgbALab(255.0, 0.0, 0.0)
        assertEquals(53.2, lr, 0.3); assertEquals(80.1, ar, 0.5); assertEquals(67.2, br, 0.5)
    }

    @Test
    fun conjuntivaRosadaTieneMasEritemaQueUnaPalida() {
        val rosada = Colorimetria.desdePixeles(IntArray(100) { rgb(200, 90, 100) })!!
        val palida = Colorimetria.desdePixeles(IntArray(100) { rgb(215, 170, 165) })!!
        assertTrue(rosada.eritema > palida.eritema)
        assertTrue(rosada.a > palida.a)
        assertTrue(rosada.rCromaticidad > palida.rCromaticidad)
    }

    @Test
    fun codificaYDecodifica() {
        val i = IndicesColor(55.123, 30.5, 12.25, 70.0, 0.45)
        assertEquals(i.l, IndicesColor.decodificar(i.codificar())!!.l, 0.001)
        assertEquals(null, IndicesColor.decodificar("1;2"))
    }
}

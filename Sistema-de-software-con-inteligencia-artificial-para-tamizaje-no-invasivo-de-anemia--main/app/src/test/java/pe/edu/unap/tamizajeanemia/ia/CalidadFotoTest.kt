package pe.edu.unap.tamizajeanemia.ia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CalidadFotoTest {
    private fun gris(v: Int) = (0xFF shl 24) or (v shl 16) or (v shl 8) or v

    @Test
    fun imagenOscuraYPlanaSeMarcaOscuraYBorrosa() {
        val pixeles = IntArray(64 * 64) { gris(20) }
        assertEquals(
            listOf(ProblemaFoto.OSCURA, ProblemaFoto.BORROSA),
            CalidadFoto.evaluarPixeles(pixeles, 64, 64),
        )
    }

    @Test
    fun imagenConTexturaYBuenaLuzPasa() {
        val azar = Random(1)
        val pixeles = IntArray(64 * 64) { gris(110 + azar.nextInt(60)) }
        assertTrue(CalidadFoto.evaluarPixeles(pixeles, 64, 64).isEmpty())
    }

    @Test
    fun imagenQuemadaSeMarcaSobreexpuesta() {
        val azar = Random(2)
        val pixeles = IntArray(64 * 64) { gris(235 + azar.nextInt(20)) }
        assertTrue(ProblemaFoto.SOBREEXPUESTA in CalidadFoto.evaluarPixeles(pixeles, 64, 64))
    }
}

package pe.edu.unap.tamizajeanemia.clinico

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PilotoTest {

    @Test
    fun matrizYMetricas() {
        val c = Concordancia(vp = 40, fp = 10, vn = 35, fn = 15)
        assertEquals(100, c.n)
        assertEquals(40.0 / 55, c.sensibilidad!!, 1e-9)
        assertEquals(35.0 / 45, c.especificidad!!, 1e-9)
        assertEquals(0.75, c.exactitud!!, 1e-9)
        // po = 0.75; pe = (50·55 + 50·45) / 100² = 0.5 → kappa = 0.5
        assertEquals(0.5, c.kappa!!, 1e-9)
        assertEquals("Moderada", interpretarKappa(c.kappa!!))
    }

    @Test
    fun construyeDesdePares() {
        val c = Concordancia.de(listOf(true to true, true to false, false to false, false to true, true to true))
        assertEquals(Concordancia(vp = 2, fp = 1, vn = 1, fn = 1), c)
    }

    @Test
    fun sinDatosNoHayMetricas() {
        val c = Concordancia(0, 0, 0, 0)
        assertNull(c.sensibilidad)
        assertNull(c.kappa)
    }

    @Test
    fun puntajeSus() {
        assertEquals(100.0, EscalaSus.puntaje(listOf(5, 1, 5, 1, 5, 1, 5, 1, 5, 1)), 0.0)
        assertEquals(0.0, EscalaSus.puntaje(listOf(1, 5, 1, 5, 1, 5, 1, 5, 1, 5)), 0.0)
        assertEquals(50.0, EscalaSus.puntaje(List(10) { 3 }), 0.0)
        assertEquals("Buena (sobre el promedio)", EscalaSus.interpretar(72.5))
    }
}

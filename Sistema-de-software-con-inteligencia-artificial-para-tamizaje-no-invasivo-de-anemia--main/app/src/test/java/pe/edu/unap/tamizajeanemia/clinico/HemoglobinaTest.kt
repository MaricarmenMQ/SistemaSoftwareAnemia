package pe.edu.unap.tamizajeanemia.clinico

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HemoglobinaTest {

    @Test
    fun sinAjusteABajaAltitud() {
        assertEquals(0.0, Hemoglobina.ajustePorAltitud(150, CriterioAjuste.CDC_1989), 0.0)
        assertEquals(0.0, Hemoglobina.ajustePorAltitud(150, CriterioAjuste.OMS_2024), 0.0)
        // La OMS ajusta desde 500 m; el CDC, desde 1000 m.
        assertTrue(Hemoglobina.ajustePorAltitud(800, CriterioAjuste.OMS_2024) > 0)
        assertEquals(0.0, Hemoglobina.ajustePorAltitud(800, CriterioAjuste.CDC_1989), 0.0)
    }

    @Test
    fun ajustesEnPunoCoincidenConElArticulo() {
        // Cuadro 6 del artículo: a 3825 m, OMS 2024 resta 2,60 g/dL y CDC 1989, 3,10 g/dL.
        assertEquals(2.60, Hemoglobina.ajustePorAltitud(3825, CriterioAjuste.OMS_2024), 0.01)
        assertEquals(3.10, Hemoglobina.ajustePorAltitud(3825, CriterioAjuste.CDC_1989), 0.01)
    }

    @Test
    fun ajusteOmsReproduceElSien() {
        // Registro real del SIEN-HIS 2025: Hb 15,0 a 3912 m → Hbc 12,335 g/dL.
        assertEquals(12.335, Hemoglobina.corregir(15.0, 3912, CriterioAjuste.OMS_2024), 0.001)
    }

    @Test
    fun criterioPrincipalEsOms() {
        assertEquals(CriterioAjuste.OMS_2024, Hemoglobina.CRITERIO_PRINCIPAL)
        assertEquals(Hemoglobina.ajustePorAltitud(3825, CriterioAjuste.OMS_2024), Hemoglobina.ajustePorAltitud(3825), 0.0)
    }

    @Test
    fun clasificaSegunEdad() {
        // 10.7 g/dL corregida: normal a los 12 meses, anemia leve a los 36 meses.
        assertEquals(GradoAnemia.SIN_ANEMIA, Hemoglobina.clasificar(10.7, 12))
        assertEquals(GradoAnemia.LEVE, Hemoglobina.clasificar(10.7, 36))
        assertEquals(GradoAnemia.MODERADA, Hemoglobina.clasificar(8.0, 36))
        assertEquals(GradoAnemia.SEVERA, Hemoglobina.clasificar(6.5, 36))
        assertTrue(GradoAnemia.LEVE.conAnemia)
        assertFalse(GradoAnemia.SIN_ANEMIA.conAnemia)
    }

    @Test
    fun elCriterioCambiaLaEtiqueta() {
        // 13,7 g/dL en Puno (3825 m) a los 36 meses: OMS 13,7 − 2,60 = 11,10 → sin anemia;
        // CDC 13,7 − 3,10 = 10,60 → leve. Misma medición, distinta etiqueta.
        val oms = Hemoglobina.clasificar(Hemoglobina.corregir(13.7, 3825, CriterioAjuste.OMS_2024), 36)
        val cdc = Hemoglobina.clasificar(Hemoglobina.corregir(13.7, 3825, CriterioAjuste.CDC_1989), 36)
        assertEquals(GradoAnemia.SIN_ANEMIA, oms)
        assertEquals(GradoAnemia.LEVE, cdc)
    }
}

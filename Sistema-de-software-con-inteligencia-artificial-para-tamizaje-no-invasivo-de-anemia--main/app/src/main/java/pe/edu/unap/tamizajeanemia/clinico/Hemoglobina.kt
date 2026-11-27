package pe.edu.unap.tamizajeanemia.clinico

import kotlin.math.max

enum class Sexo(val etiqueta: String) { FEMENINO("Femenino"), MASCULINO("Masculino") }

enum class GradoAnemia(val etiqueta: String) {
    SIN_ANEMIA("Sin anemia"),
    LEVE("Anemia leve"),
    MODERADA("Anemia moderada"),
    SEVERA("Anemia severa"),
    ;

    /** Etiqueta binaria para el modelo: anemia sí/no (cualquier grado). */
    val conAnemia get() = this != SIN_ANEMIA
}

/** Criterios de exclusión del protocolo (propuesta del semillero, sección 9.2). */
enum class CriterioExclusion(val etiqueta: String) {
    CONJUNTIVITIS("Conjuntivitis activa"),
    LESIONES("Lesiones visibles en el ojo, la palma o las uñas"),
    ICTERICIA("Ictericia evidente (piel u ojos amarillos)"),
    DERMATITIS("Dermatitis en las manos"),
}

/**
 * Ecuaciones de ajuste de la Hb por altitud. La OMS 2024 es la oficial en el Perú (NTS N.º 213-
 * MINSA/DGIESP-2024) y reproduce exactamente el diagnóstico del SIEN-HIS 2025; la del CDC 1989 se
 * conserva para comparar, porque el criterio elegido cambia la etiqueta de anemia en altura.
 */
enum class CriterioAjuste(val etiqueta: String) {
    OMS_2024("OMS 2024 · NTS 213"),
    CDC_1989("CDC 1989"),
}

/** Interpretación de hemoglobina para niños de 6 a 59 meses. */
object Hemoglobina {
    const val EDAD_MIN_MESES = 6
    const val EDAD_MAX_MESES = 59

    /** Altitud de la ciudad de Puno, usada como valor sugerido en el formulario. */
    const val ALTITUD_PUNO_MSNM = 3825

    /** Desde aquí el estudio considera "gran altitud" (comparación < 3700 vs. ≥ 3700 m). */
    const val GRAN_ALTITUD_MSNM = 3700

    val CRITERIO_PRINCIPAL = CriterioAjuste.OMS_2024

    /** Ajuste en g/dL que se resta a la Hb observada. */
    fun ajustePorAltitud(altitudMsnm: Int, criterio: CriterioAjuste = CRITERIO_PRINCIPAL): Double = when (criterio) {
        // ΔHb (g/L) = 0,0056384·A + 0,0000003·A², aplicable desde 500 m.
        CriterioAjuste.OMS_2024 ->
            if (altitudMsnm < 500) 0.0 else (0.0056384 * altitudMsnm + 0.0000003 * altitudMsnm * altitudMsnm) / 10
        // −0,032·a + 0,022·a², con a = altitud en miles de pies (m × 0,0033), aplicable desde 1000 m.
        CriterioAjuste.CDC_1989 -> {
            if (altitudMsnm < 1000) {
                0.0
            } else {
                val a = altitudMsnm * 0.0033
                max(0.0, -0.032 * a + 0.022 * a * a)
            }
        }
    }

    fun corregir(hbObservada: Double, altitudMsnm: Int, criterio: CriterioAjuste = CRITERIO_PRINCIPAL): Double =
        hbObservada - ajustePorAltitud(altitudMsnm, criterio)

    /** Puntos de corte OMS 2024 por edad (g/dL), aplicados a la Hb ya corregida. */
    fun clasificar(hbCorregida: Double, edadMeses: Int): GradoAnemia {
        require(edadMeses in EDAD_MIN_MESES..EDAD_MAX_MESES) { "Edad fuera de 6–59 meses" }
        val (corteAnemia, corteModerada) = if (edadMeses < 24) 10.5 to 9.5 else 11.0 to 10.0
        return when {
            hbCorregida >= corteAnemia -> GradoAnemia.SIN_ANEMIA
            hbCorregida >= corteModerada -> GradoAnemia.LEVE
            hbCorregida >= 7.0 -> GradoAnemia.MODERADA
            else -> GradoAnemia.SEVERA
        }
    }
}

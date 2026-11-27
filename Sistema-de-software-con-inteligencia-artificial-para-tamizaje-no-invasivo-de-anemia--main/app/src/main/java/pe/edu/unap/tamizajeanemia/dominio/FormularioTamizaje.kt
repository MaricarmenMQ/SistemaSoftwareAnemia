package pe.edu.unap.tamizajeanemia.dominio

import pe.edu.unap.tamizajeanemia.clinico.CriterioExclusion
import pe.edu.unap.tamizajeanemia.clinico.Hemoglobina
import pe.edu.unap.tamizajeanemia.clinico.Sexo

/** Datos tal como se escriben en el formulario (texto), antes de validar. */
data class FormularioTamizaje(
    val consentimiento: Boolean = false,
    val exclusiones: Set<CriterioExclusion> = emptySet(),
    val codigo: String = "",
    val edadMeses: String = "",
    val sexo: Sexo? = null,
    val altitud: String = Hemoglobina.ALTITUD_PUNO_MSNM.toString(),
    val hb: String = "",
    val establecimiento: String = "",
    val responsable: String = "",
    val metodoHb: String = "",
)

/** Datos ya validados y convertidos, listos para registrar. */
data class DatosParticipante(
    val consentimiento: Boolean,
    val codigo: String,
    val edadMeses: Int,
    val sexo: Sexo,
    val altitudMsnm: Int,
    val hbObservada: Double?,
    val establecimiento: String,
    val responsable: String,
    val metodoHb: String?,
)

/** Reglas de negocio del formulario (protocolo del estudio, sección 9.2 de la propuesta). */
object ValidacionTamizaje {
    private fun numero(texto: String) = texto.trim().replace(',', '.').toDoubleOrNull()

    /** Primer problema del formulario, o null si está completo. El orden es el del protocolo. */
    fun primerError(f: FormularioTamizaje): String? {
        val edad = f.edadMeses.toIntOrNull()
        val alt = f.altitud.toIntOrNull()
        return when {
            !f.consentimiento -> "Sin consentimiento informado firmado no se puede registrar al niño."
            f.exclusiones.isNotEmpty() -> "El niño cumple un criterio de exclusión: no se incluye en el estudio."
            f.codigo.isBlank() -> "Ingrese el código del participante."
            edad == null || edad !in Hemoglobina.EDAD_MIN_MESES..Hemoglobina.EDAD_MAX_MESES ->
                "La edad debe estar entre ${Hemoglobina.EDAD_MIN_MESES} y ${Hemoglobina.EDAD_MAX_MESES} meses."
            f.sexo == null -> "Seleccione el sexo."
            alt == null || alt !in 0..5500 -> "Ingrese una altitud válida en m s. n. m."
            f.hb.isNotBlank() && numero(f.hb)?.takeIf { it in 3.0..25.0 } == null ->
                "La hemoglobina debe estar entre 3 y 25 g/dL, o dejarse vacía."
            f.hb.isNotBlank() && f.metodoHb.isBlank() -> "Indique con qué equipo o método se midió la hemoglobina."
            else -> null
        }
    }

    /** Convierte un formulario válido; devuelve null si tiene errores. */
    fun convertir(f: FormularioTamizaje): DatosParticipante? {
        if (primerError(f) != null) return null
        val hb = numero(f.hb)
        return DatosParticipante(
            consentimiento = f.consentimiento,
            codigo = f.codigo.trim(),
            edadMeses = f.edadMeses.toInt(),
            sexo = f.sexo!!,
            altitudMsnm = f.altitud.toInt(),
            hbObservada = hb,
            establecimiento = f.establecimiento.trim(),
            responsable = f.responsable.trim(),
            metodoHb = f.metodoHb.trim().takeIf { hb != null && it.isNotEmpty() },
        )
    }
}

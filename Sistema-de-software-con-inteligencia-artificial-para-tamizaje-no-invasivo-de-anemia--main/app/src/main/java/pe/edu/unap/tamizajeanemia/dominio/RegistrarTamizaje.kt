package pe.edu.unap.tamizajeanemia.dominio

import pe.edu.unap.tamizajeanemia.datos.Tamizaje
import pe.edu.unap.tamizajeanemia.ia.ClasificadorAnemia
import pe.edu.unap.tamizajeanemia.ia.Modalidad
import java.io.File

/**
 * Caso de uso «Registrar tamizaje»: clasifica las tres fotos con la IA, calcula la colorimetría de
 * cada zona, arma el registro y lo guarda. Las dependencias llegan por constructor para poder
 * probarlo sin Android (clasificador y colorimetría falsos).
 */
class RegistrarTamizaje(
    private val repositorio: TamizajeRepositorio,
    private val clasificador: () -> ClasificadorAnemia,
    /** Índices de color codificados de una foto, o null si no se pudieron calcular. */
    private val colorimetria: (Modalidad, File) -> String?,
    private val reloj: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(datos: DatosParticipante, fotos: Map<Modalidad, File>, inicioMillis: Long): Long {
        require(fotos.keys.containsAll(Modalidad.entries)) { "Faltan fotos: ${Modalidad.entries - fotos.keys}" }
        val resultado = clasificador().clasificar(fotos)
        val color = fotos.mapValues { (modalidad, archivo) -> runCatching { colorimetria(modalidad, archivo) }.getOrNull() }
        val ahora = reloj()
        return repositorio.guardar(
            Tamizaje(
                fechaMillis = ahora,
                codigoParticipante = datos.codigo,
                edadMeses = datos.edadMeses,
                sexo = datos.sexo,
                altitudMsnm = datos.altitudMsnm,
                hbObservada = datos.hbObservada,
                rutaConjuntiva = fotos.getValue(Modalidad.CONJUNTIVA).path,
                rutaPalma = fotos.getValue(Modalidad.PALMA).path,
                rutaUna = fotos.getValue(Modalidad.UNA).path,
                probabilidadIa = resultado.probabilidad,
                probConjuntiva = resultado.porModalidad[Modalidad.CONJUNTIVA],
                probPalma = resultado.porModalidad[Modalidad.PALMA],
                probUna = resultado.porModalidad[Modalidad.UNA],
                modeloIa = resultado.modelo,
                iaSimulada = resultado.simulado,
                consentimiento = datos.consentimiento,
                establecimiento = datos.establecimiento,
                responsable = datos.responsable,
                metodoHb = datos.metodoHb,
                duracionSegundos = ((ahora - inicioMillis) / 1000).toInt().coerceAtLeast(0),
                colorConjuntiva = color[Modalidad.CONJUNTIVA],
                colorPalma = color[Modalidad.PALMA],
                colorUna = color[Modalidad.UNA],
            ),
        )
    }
}

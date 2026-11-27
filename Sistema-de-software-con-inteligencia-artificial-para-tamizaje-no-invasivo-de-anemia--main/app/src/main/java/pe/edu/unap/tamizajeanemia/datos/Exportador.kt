package pe.edu.unap.tamizajeanemia.datos

import pe.edu.unap.tamizajeanemia.clinico.CriterioAjuste
import pe.edu.unap.tamizajeanemia.ia.IndicesColor
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exporta los datos como un ZIP con `tamizajes.csv`, `encuestas_sus.csv` y la carpeta `fotos/`,
 * para armar el dataset local del estudio. Solo contiene códigos anónimos, nunca nombres.
 */
object Exportador {
    // Cada caso lleva la etiqueta binaria (anemia 0/1) y la severidad con cada criterio de ajuste,
    // para entrenar el modelo binario y analizar la severidad por Hb (ml/entrenar_local.py).
    private val COLUMNAS = listOf(
        "id", "fecha", "codigo_participante", "edad_meses", "sexo", "altitud_msnm", "gran_altitud_3700",
        "hb_observada",
        "hb_corregida_oms2024", "severidad_oms2024", "anemia_oms2024",
        "hb_corregida_cdc1989", "severidad_cdc1989", "anemia_cdc1989",
        "severidad_sin_ajuste", "anemia_sin_ajuste",
        "prob_ia", "prob_conjuntiva", "prob_palma", "prob_una", "modelo_ia", "ia_simulada",
        "consentimiento", "establecimiento", "responsable", "metodo_hb", "duracion_segundos",
    ) + listOf("conjuntiva", "palma", "una").flatMap { zona -> IndicesColor.COLUMNAS.map { "color_${zona}_$it" } } +
        listOf("foto_conjuntiva", "foto_palma", "foto_una")
    private val COLUMNAS_SUS = listOf("id", "fecha", "responsable") + (1..10).map { "p$it" } + "puntaje"

    /** Escribe el ZIP en [salida] y devuelve cuántos tamizajes se exportaron. */
    fun exportarZip(tamizajes: List<Tamizaje>, encuestas: List<EncuestaSus>, salida: OutputStream): Int {
        val formatoFecha = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT)
        ZipOutputStream(salida.buffered()).use { zip ->
            val csv = StringBuilder(COLUMNAS.joinToString(",")).append('\n')
            for (t in tamizajes) {
                val fotos = listOf("conjuntiva" to t.rutaConjuntiva, "palma" to t.rutaPalma, "una" to t.rutaUna)
                    .map { (nombre, ruta) -> "fotos/${t.id}_$nombre.jpg" to File(ruta) }
                fotos.forEach { (entrada, archivo) ->
                    if (archivo.exists()) {
                        zip.putNextEntry(ZipEntry(entrada))
                        archivo.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
                fun criterio(c: CriterioAjuste?): List<Any?> {
                    val grado = t.grado(c)
                    val hb = c?.let { t.hbCorregida(it)?.let { v -> "%.2f".format(Locale.ROOT, v) } }
                    return listOfNotNull(if (c != null) hb ?: "" else null) + listOf(grado?.name, grado?.conAnemia?.let { if (it) 1 else 0 })
                }
                val color = listOf(t.colorConjuntiva, t.colorPalma, t.colorUna).flatMap { codificado ->
                    val i = IndicesColor.decodificar(codificado)
                    if (i == null) List(IndicesColor.COLUMNAS.size) { null }
                    else listOf(i.l, i.a, i.b, i.eritema, i.rCromaticidad).map { "%.3f".format(Locale.ROOT, it) }
                }
                val fila = listOf(
                    t.id, formatoFecha.format(Date(t.fechaMillis)), t.codigoParticipante, t.edadMeses,
                    t.sexo.name, t.altitudMsnm, if (t.granAltitud) 1 else 0, t.hbObservada,
                ) + criterio(CriterioAjuste.OMS_2024) + criterio(CriterioAjuste.CDC_1989) + criterio(null) + listOf(
                    t.probabilidadIa, t.probConjuntiva, t.probPalma, t.probUna, t.modeloIa, t.iaSimulada,
                    t.consentimiento, t.establecimiento, t.responsable, t.metodoHb, t.duracionSegundos,
                ) + color + fotos.map { it.first }
                csv.append(fila.joinToString(",") { campo(it) }).append('\n')
            }
            escribirTexto(zip, "tamizajes.csv", csv.toString())

            val sus = StringBuilder(COLUMNAS_SUS.joinToString(",")).append('\n')
            for (e in encuestas) {
                val fila = listOf(e.id, formatoFecha.format(Date(e.fechaMillis)), e.responsable) +
                    e.respuestas.split(',') + "%.1f".format(Locale.ROOT, e.puntaje)
                sus.append(fila.joinToString(",") { campo(it) }).append('\n')
            }
            escribirTexto(zip, "encuestas_sus.csv", sus.toString())
        }
        return tamizajes.size
    }

    private fun escribirTexto(zip: ZipOutputStream, nombre: String, texto: String) {
        zip.putNextEntry(ZipEntry(nombre))
        zip.write(texto.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun campo(valor: Any?): String {
        val texto = valor?.toString() ?: ""
        return if (texto.any { it == ',' || it == '"' || it == '\n' }) "\"${texto.replace("\"", "\"\"")}\"" else texto
    }
}

package pe.edu.unap.tamizajeanemia.dominio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.edu.unap.tamizajeanemia.clinico.CriterioExclusion
import pe.edu.unap.tamizajeanemia.clinico.Sexo
import pe.edu.unap.tamizajeanemia.datos.EncuestaSus
import pe.edu.unap.tamizajeanemia.datos.Tamizaje
import pe.edu.unap.tamizajeanemia.ia.ClasificadorAnemia
import pe.edu.unap.tamizajeanemia.ia.Modalidad
import pe.edu.unap.tamizajeanemia.ia.ResultadoIa
import java.io.File
import java.io.OutputStream

/** Repositorio en memoria para probar el dominio sin Room ni Android. */
private class RepositorioFalso : TamizajeRepositorio {
    val datos = MutableStateFlow<List<Tamizaje>>(emptyList())
    override fun todos(): Flow<List<Tamizaje>> = datos
    override fun porId(id: Long) = datos.map { l -> l.firstOrNull { it.id == id } }
    override suspend fun guardar(tamizaje: Tamizaje): Long {
        val id = datos.value.size + 1L
        datos.value = datos.value + tamizaje.copy(id = id)
        return id
    }
    override suspend fun actualizarHb(id: Long, hb: Double?, metodo: String?) {
        datos.value = datos.value.map { if (it.id == id) it.copy(hbObservada = hb, metodoHb = metodo) else it }
    }
    override suspend fun eliminar(tamizaje: Tamizaje) { datos.value = datos.value - tamizaje }
    override fun encuestasSus(): Flow<List<EncuestaSus>> = MutableStateFlow(emptyList())
    override suspend fun guardarEncuesta(encuesta: EncuestaSus) = 1L
    override suspend fun exportar(salida: OutputStream) = datos.value.size
    override fun nuevoArchivoFoto(modalidad: Modalidad) = File("${modalidad.name}.jpg")
}

private class ClasificadorFijo(private val p: Float) : ClasificadorAnemia {
    override val nombre = "fijo"
    override val simulado = false
    override val descripcion = "fijo"
    override fun clasificar(fotos: Map<Modalidad, File>) =
        ResultadoIa(p, fotos.keys.associateWith { p }, nombre, simulado = false)
}

class DominioTest {
    private val valido = FormularioTamizaje(
        consentimiento = true, codigo = " PUNO-001 ", edadMeses = "30", sexo = Sexo.FEMENINO,
        altitud = "3825", hb = "12,4", metodoHb = "HemoCue", establecimiento = "PS", responsable = "ENF01",
    )

    @Test
    fun validacionSigueElOrdenDelProtocolo() {
        assertEquals("Sin consentimiento informado firmado no se puede registrar al niño.",
            ValidacionTamizaje.primerError(valido.copy(consentimiento = false)))
        assertTrue(ValidacionTamizaje.primerError(valido.copy(exclusiones = setOf(CriterioExclusion.ICTERICIA)))!!.contains("exclusión"))
        assertTrue(ValidacionTamizaje.primerError(valido.copy(edadMeses = "70"))!!.contains("edad"))
        assertTrue(ValidacionTamizaje.primerError(valido.copy(metodoHb = ""))!!.contains("método"))
        assertNull(ValidacionTamizaje.primerError(valido))
        // Sin Hb, el método no es obligatorio.
        assertNull(ValidacionTamizaje.primerError(valido.copy(hb = "", metodoHb = "")))
    }

    @Test
    fun convierteYNormaliza() {
        val d = ValidacionTamizaje.convertir(valido)!!
        assertEquals("PUNO-001", d.codigo)
        assertEquals(12.4, d.hbObservada!!, 0.0)
        assertEquals(3825, d.altitudMsnm)
        assertNull(ValidacionTamizaje.convertir(valido.copy(codigo = "")))
        assertNull(ValidacionTamizaje.convertir(valido.copy(hb = ""))!!.metodoHb)
    }

    @Test
    fun registrarGuardaResultadoColorYDuracion() = runBlocking {
        val repo = RepositorioFalso()
        val registrar = RegistrarTamizaje(repo, { ClasificadorFijo(0.7f) }, { m, _ -> "color-${m.name}" }, reloj = { 90_000L })
        val fotos = Modalidad.entries.associateWith { File("${it.name}.jpg") }
        val id = registrar(ValidacionTamizaje.convertir(valido)!!, fotos, inicioMillis = 30_000L)
        val t = repo.datos.value.single { it.id == id }
        assertEquals(0.7f, t.probabilidadIa)
        assertEquals("color-PALMA", t.colorPalma)
        assertEquals(60, t.duracionSegundos)
        assertTrue(t.consentimiento)
    }

    @Test(expected = IllegalArgumentException::class)
    fun registrarExigeLasTresFotos() = runBlocking<Unit> {
        RegistrarTamizaje(RepositorioFalso(), { ClasificadorFijo(0.5f) }, { _, _ -> null })(
            ValidacionTamizaje.convertir(valido)!!, mapOf(Modalidad.CONJUNTIVA to File("c.jpg")), 0L,
        )
    }

    @Test
    fun resumenPilotoUsaSoloRegistrosEvaluables() = runBlocking {
        val repo = RepositorioFalso()
        val registrar = RegistrarTamizaje(repo, { ClasificadorFijo(0.8f) }, { _, _ -> null }, reloj = { 10_000L })
        val fotos = Modalidad.entries.associateWith { File("${it.name}.jpg") }
        registrar(ValidacionTamizaje.convertir(valido)!!, fotos, 0L)                // Hb 12,4 → anemia moderada con OMS
        registrar(ValidacionTamizaje.convertir(valido.copy(hb = ""))!!, fotos, 0L)  // sin Hb: no evaluable
        val r = ResumenPiloto.calcular(repo.datos.value, emptyList())
        assertEquals(2, r.totalTamizajes)
        assertEquals(1, r.evaluables)
        assertEquals(1, r.concordanciaOms.vp)
        assertEquals(10, r.tiempos!!.mediana)
        assertNull(r.susPromedio)
    }
}

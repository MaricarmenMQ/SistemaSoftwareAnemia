package pe.edu.unap.tamizajeanemia.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.edu.unap.tamizajeanemia.clinico.GradoAnemia
import pe.edu.unap.tamizajeanemia.clinico.Sexo
import pe.edu.unap.tamizajeanemia.datos.Tamizaje

class ReporteYRolesTest {
    private val ahora = 1_800_000_000_000L
    private val dia = 86_400_000L

    private fun t(id: Long, prob: Float, hb: Double?, responsable: String, hace: Long = 0, lugar: String = "PS A") = Tamizaje(
        id = id, fechaMillis = ahora - hace, codigoParticipante = "N$id", edadMeses = 30, sexo = Sexo.FEMENINO,
        altitudMsnm = 3825, hbObservada = hb, rutaConjuntiva = "", rutaPalma = "", rutaUna = "",
        probabilidadIa = prob, probConjuntiva = null, probPalma = null, probUna = null, modeloIa = "m", iaSimulada = false,
        consentimiento = true, establecimiento = lugar, responsable = responsable,
    )

    private val datos = listOf(
        t(1, 0.8f, null, "ENF-01"),              // alto, sin Hb → pendiente
        t(2, 0.4f, 12.0, "ENF-01"),              // medio, Hb 12,0 → 9,4 corregida: moderada
        t(3, 0.1f, 14.5, "PRO-01", lugar = "PS B"), // bajo, sin anemia
        t(4, 0.9f, null, "PRO-01", hace = 40 * dia), // fuera de 30 días
    )

    @Test
    fun permisosPorPerfil() {
        assertTrue(Rol.COORDINADOR.gestionaUsuarios && Rol.COORDINADOR.veEstadisticasPiloto)
        assertTrue(Rol.PROFESIONAL.veDatosClinicos && !Rol.PROFESIONAL.gestionaUsuarios)
        assertFalse(Rol.PROMOTOR.veDatosClinicos)
        assertFalse(Rol.PROMOTOR.veTodoElEquipo)
        assertFalse(Rol.PROMOTOR.puedeExportar || Rol.PROMOTOR.puedeEliminar)
    }

    @Test
    fun reporteDelMes() {
        val r = Reporte.generar(datos, FiltroReporte(Periodo.MES), ahora)
        assertEquals(3, r.total)
        assertEquals(1, r.porNivel[NivelRiesgo.ALTO])
        assertEquals(2, r.conHb)
        assertEquals(1, r.porSeveridad[GradoAnemia.MODERADA])
        assertEquals(listOf("N1"), r.pendientes.map { it.codigoParticipante })
        assertEquals("ENF-01", r.porResponsable.first().nombre)
        assertTrue(r.aCsv().contains("Derivaciones o Hb pendientes,1"))
    }

    @Test
    fun filtrosPorResponsableYTodo() {
        assertEquals(1, Reporte.generar(datos, FiltroReporte(Periodo.MES, responsable = "PRO-01"), ahora).total)
        assertEquals(4, Reporte.generar(datos, FiltroReporte(Periodo.TODO), ahora).total)
        assertEquals(1, Reporte.generar(datos, FiltroReporte(Periodo.MES, establecimiento = "PS B"), ahora).total)
    }

    @Test
    fun primerUsuarioEsCoordinador() {
        val almacen = object : AlmacenUsuarios {
            val l = mutableListOf<UsuarioLocal>()
            override fun usuarios() = l.toList()
            override fun guardar(usuario: UsuarioLocal) { l += usuario }
        }
        val acceso = ServicioAcceso(almacen)
        acceso.crearUsuario("COO-01", "", "2580", "2580", Rol.PROMOTOR)
        acceso.crearUsuario("PRO-01", "", "3691", "3691", Rol.PROMOTOR)
        assertEquals(Rol.COORDINADOR, almacen.l[0].rol)
        assertEquals(Rol.PROMOTOR, almacen.l[1].rol)
    }
}

package pe.edu.unap.tamizajeanemia.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class AlmacenEnMemoria : AlmacenUsuarios {
    val lista = mutableListOf<UsuarioLocal>()
    override fun usuarios() = lista.toList()
    override fun guardar(usuario: UsuarioLocal) { lista.removeAll { it.codigo == usuario.codigo }; lista += usuario }
}

class AccesoTest {
    private var ahora = 0L
    private val almacen = AlmacenEnMemoria()
    private val acceso = ServicioAcceso(almacen) { ahora }

    @Test
    fun creaUsuarioSinGuardarElPin() {
        val r = acceso.crearUsuario(" enf-01 ", "Prueba", "2580", "2580")
        assertTrue(r is ResultadoAcceso.Correcto)
        val u = almacen.lista.single()
        assertEquals("ENF-01", u.codigo)
        assertFalse(u.hash.contains("2580"))
        assertTrue(acceso.hayUsuarios())
    }

    @Test
    fun validaElPin() {
        assertTrue(acceso.crearUsuario("ENF-01", "", "12", "12") is ResultadoAcceso.Error)
        assertTrue(acceso.crearUsuario("ENF-01", "", "1111", "1111") is ResultadoAcceso.Error)
        assertTrue(acceso.crearUsuario("ENF-01", "", "1234", "1234") is ResultadoAcceso.Error)
        assertTrue(acceso.crearUsuario("ENF-01", "", "2580", "2581") is ResultadoAcceso.Error)
        assertTrue(acceso.crearUsuario("E!", "", "2580", "2580") is ResultadoAcceso.Error)
    }

    @Test
    fun iniciaSesionYBloqueaTrasCincoFallos() {
        acceso.crearUsuario("ENF-01", "", "2580", "2580")
        assertTrue(acceso.iniciarSesion("enf-01", "2580") is ResultadoAcceso.Correcto)
        repeat(4) { assertTrue(acceso.iniciarSesion("ENF-01", "0000") is ResultadoAcceso.Error) }
        assertTrue(acceso.iniciarSesion("ENF-01", "0000") is ResultadoAcceso.Bloqueado)
        // Durante el bloqueo, ni el PIN correcto entra.
        assertTrue(acceso.iniciarSesion("ENF-01", "2580") is ResultadoAcceso.Bloqueado)
        ahora += ServicioAcceso.BLOQUEO_MS
        assertTrue(acceso.iniciarSesion("ENF-01", "2580") is ResultadoAcceso.Correcto)
    }

    @Test
    fun noRevelaSiElCodigoExiste() {
        acceso.crearUsuario("ENF-01", "", "2580", "2580")
        val a = acceso.iniciarSesion("NADIE", "2580") as ResultadoAcceso.Error
        val b = acceso.iniciarSesion("ENF-01", "9999") as ResultadoAcceso.Error
        assertEquals(a.mensaje.substringBefore("."), b.mensaje.substringBefore("."))
    }
}

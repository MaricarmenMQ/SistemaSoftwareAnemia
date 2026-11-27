package pe.edu.unap.tamizajeanemia.dominio

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Perfiles de usuario y lo que cada uno puede hacer. La app la pueden usar personas con distinta
 * formación en el mismo celular; el perfil adapta el lenguaje y oculta lo que no le corresponde.
 */
enum class Rol(val etiqueta: String, val descripcion: String) {
    COORDINADOR(
        "Coordinador del estudio",
        "Investigador del semillero o jefe del establecimiento. Ve todo, administra usuarios, exporta y revisa estadísticas.",
    ),
    PROFESIONAL(
        "Profesional de salud",
        "Enfermera, técnico o médico. Registra la hemoglobina, ve la severidad y los detalles técnicos.",
    ),
    PROMOTOR(
        "Promotor o agente comunitario",
        "Persona sin formación clínica. Toma las fotos y ve un resultado simple con la indicación de derivar; no registra hemoglobina.",
    ),
    ;

    /** Registrar o corregir la Hb y ver la severidad, el ajuste por altitud y la colorimetría. */
    val veDatosClinicos get() = this != PROMOTOR

    /** Ver los tamizajes de todo el equipo (el promotor solo ve los suyos). */
    val veTodoElEquipo get() = this != PROMOTOR

    val puedeEliminar get() = this != PROMOTOR
    val puedeExportar get() = this != PROMOTOR
    val veEstadisticasPiloto get() = this == COORDINADOR
    val gestionaUsuarios get() = this == COORDINADOR
}

/** Usuario local del equipo. El PIN nunca se guarda: solo su derivación PBKDF2 con sal. */
data class UsuarioLocal(
    val codigo: String,
    val nombre: String,
    val sal: String,
    val hash: String,
    val rol: Rol = Rol.PROFESIONAL,
)

/** Almacén de usuarios del equipo (implementado con SharedPreferences en la capa de datos). */
interface AlmacenUsuarios {
    fun usuarios(): List<UsuarioLocal>
    fun guardar(usuario: UsuarioLocal)
}

sealed interface ResultadoAcceso {
    data class Correcto(val usuario: UsuarioLocal) : ResultadoAcceso
    data class Error(val mensaje: String) : ResultadoAcceso
    data class Bloqueado(val segundos: Long) : ResultadoAcceso
}

/**
 * Caso de uso de acceso local (sin internet): crear usuarios con código y PIN, e iniciar sesión con
 * bloqueo temporal tras varios intentos fallidos. Protege los datos del celular si se pierde o se
 * comparte; no reemplaza el cifrado del equipo.
 */
class ServicioAcceso(
    private val almacen: AlmacenUsuarios,
    private val reloj: () -> Long = System::currentTimeMillis,
) {
    private var fallidos = 0
    private var bloqueadoHasta = 0L

    fun hayUsuarios() = almacen.usuarios().isNotEmpty()

    fun usuarios() = almacen.usuarios()

    /** El primer usuario del equipo siempre es coordinador: es quien crea a los demás. */
    fun rolDelPrimerUsuario() = Rol.COORDINADOR

    fun crearUsuario(codigo: String, nombre: String, pin: String, confirmacion: String, rol: Rol = Rol.PROFESIONAL): ResultadoAcceso {
        val c = normalizar(codigo)
        val error = when {
            c.length < 3 -> "El código debe tener al menos 3 caracteres (p. ej. ENF-01)."
            !c.all { it.isLetterOrDigit() || it == '-' } -> "Use solo letras, números y guion en el código."
            almacen.usuarios().any { it.codigo == c } -> "Ya existe un usuario con ese código."
            !pin.all(Char::isDigit) || pin.length !in PIN_MIN..PIN_MAX -> "El PIN debe tener de $PIN_MIN a $PIN_MAX dígitos."
            pin.toSet().size == 1 || pin in SECUENCIAS -> "Ese PIN es muy fácil de adivinar; elija otro."
            pin != confirmacion -> "Los PIN no coinciden."
            else -> null
        }
        if (error != null) return ResultadoAcceso.Error(error)
        val sal = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val rolFinal = if (almacen.usuarios().isEmpty()) rolDelPrimerUsuario() else rol
        val usuario = UsuarioLocal(c, nombre.trim(), codificar(sal), codificar(derivar(pin, sal)), rolFinal)
        almacen.guardar(usuario)
        return ResultadoAcceso.Correcto(usuario)
    }

    fun iniciarSesion(codigo: String, pin: String): ResultadoAcceso {
        val ahora = reloj()
        if (ahora < bloqueadoHasta) return ResultadoAcceso.Bloqueado((bloqueadoHasta - ahora + 999) / 1000)
        val usuario = almacen.usuarios().firstOrNull { it.codigo == normalizar(codigo) }
        val correcto = usuario != null && codificar(derivar(pin, decodificar(usuario.sal))) == usuario.hash
        if (correcto) {
            fallidos = 0
            return ResultadoAcceso.Correcto(usuario!!)
        }
        fallidos++
        if (fallidos >= INTENTOS_MAX) {
            fallidos = 0
            bloqueadoHasta = ahora + BLOQUEO_MS
            return ResultadoAcceso.Bloqueado(BLOQUEO_MS / 1000)
        }
        // Mismo mensaje para código inexistente y PIN incorrecto: no revela qué códigos existen.
        return ResultadoAcceso.Error("Código o PIN incorrecto. Le quedan ${INTENTOS_MAX - fallidos} intentos.")
    }

    companion object {
        const val PIN_MIN = 4
        const val PIN_MAX = 6
        const val INTENTOS_MAX = 5
        const val BLOQUEO_MS = 30_000L
        private val SECUENCIAS = setOf("1234", "12345", "123456", "4321", "654321", "0123", "012345")

        fun normalizar(codigo: String) = codigo.trim().uppercase()

        fun derivar(pin: String, sal: ByteArray): ByteArray {
            val spec = PBEKeySpec(pin.toCharArray(), sal, 120_000, 256)
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        }

        private fun codificar(b: ByteArray) = Base64.getEncoder().encodeToString(b)
        private fun decodificar(s: String) = Base64.getDecoder().decode(s)
    }
}

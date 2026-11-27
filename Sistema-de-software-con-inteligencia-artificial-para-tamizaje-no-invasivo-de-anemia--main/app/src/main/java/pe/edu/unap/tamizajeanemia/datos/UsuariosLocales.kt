package pe.edu.unap.tamizajeanemia.datos

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import pe.edu.unap.tamizajeanemia.dominio.AlmacenUsuarios
import pe.edu.unap.tamizajeanemia.dominio.Rol
import pe.edu.unap.tamizajeanemia.dominio.UsuarioLocal

/** Usuarios del equipo en almacenamiento privado de la app (solo código, nombre, sal y hash del PIN). */
class UsuariosLocales(context: Context) : AlmacenUsuarios {
    private val prefs = context.getSharedPreferences("usuarios", Context.MODE_PRIVATE)

    override fun usuarios(): List<UsuarioLocal> {
        val arreglo = JSONArray(prefs.getString("lista", "[]"))
        return (0 until arreglo.length()).map { i ->
            val o = arreglo.getJSONObject(i)
            UsuarioLocal(
                o.getString("codigo"), o.optString("nombre"), o.getString("sal"), o.getString("hash"),
                runCatching { Rol.valueOf(o.getString("rol")) }.getOrDefault(Rol.PROFESIONAL),
            )
        }
    }

    override fun guardar(usuario: UsuarioLocal) {
        val lista = usuarios().filter { it.codigo != usuario.codigo } + usuario
        val arreglo = JSONArray()
        lista.forEach {
            arreglo.put(JSONObject().put("codigo", it.codigo).put("nombre", it.nombre).put("sal", it.sal).put("hash", it.hash).put("rol", it.rol.name))
        }
        prefs.edit { putString("lista", arreglo.toString()) }
    }
}

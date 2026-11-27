package cl.academico.kaiju.usuarios.data

import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.model.Usuario
import com.google.gson.Gson
import com.google.gson.JsonParseException
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import java.util.Locale

data class CuentaKaiju(
    val id: String,
    val nombre: String,
    val apellidos: String,
    val correo: String,
    val rol: Rol,
) {
    val usuario get() = Usuario(id, "$nombre $apellidos", rol)
}

data class SesionKaiju(val token: String, val vigenciaSegundos: Long, val cuenta: CuentaKaiju)

data class FormularioCuenta(
    val id: String? = null,
    val nombre: String = "",
    val apellidos: String = "",
    val correo: String = "",
    val rol: Rol = Rol.VENDEDOR,
    val contrasena: String = "",
)

class ErrorUsuarios(
    val codigo: Int,
    mensaje: String,
    val campos: Map<String, String> = emptyMap(),
) : Exception(mensaje) {
    val sesionInvalida get() = codigo == 401 || codigo == 403
}

class UsuariosRepository(private val api: UsuariosApiService) {
    private class RespuestaError(val error: DetalleError?)
    private class DetalleError(val mensaje: String?, val detalles: Map<String, String>?)
    private val gson = Gson()

    suspend fun ingresar(correo: String, contrasena: String): SesionKaiju = solicitar {
        val respuesta = api.ingresar(CredencialesDto(correo.trim(), contrasena))
        SesionKaiju(respuesta.accessToken, respuesta.expiresIn, respuesta.usuario.aModelo())
    }

    suspend fun salir(token: String) = solicitar { api.salir("Bearer $token") }

    suspend fun listar(token: String): List<CuentaKaiju> = solicitar { api.listar("Bearer $token").map { it.aModelo() } }

    suspend fun guardar(token: String, formulario: FormularioCuenta): CuentaKaiju = solicitar {
        val datos = CambiosCuentaDto(
            formulario.nombre.trim(), formulario.apellidos.trim(), formulario.correo.trim(),
            formulario.rol.name.lowercase(Locale.ROOT), formulario.contrasena.ifEmpty { null },
        )
        val id = formulario.id
        (if (id == null) api.crear("Bearer $token", datos) else api.editar("Bearer $token", id, datos)).aModelo()
    }

    suspend fun eliminar(token: String, id: String) = solicitar { api.eliminar("Bearer $token", id) }

    private fun CuentaDto.aModelo() = CuentaKaiju(id, nombre, apellidos, correo, Rol.valueOf(rol.uppercase(Locale.ROOT)))

    private suspend fun <T> solicitar(peticion: suspend () -> T): T = try {
        peticion()
    } catch (error: HttpException) {
        val detalle = try {
            error.response()?.errorBody()?.use { gson.fromJson(it.charStream(), RespuestaError::class.java)?.error }
        } catch (_: JsonParseException) {
            null
        } catch (_: IOException) {
            null
        }
        throw ErrorUsuarios(error.code(), detalle?.mensaje ?: "El servidor respondió con un error (${error.code()}).",
            detalle?.detalles.orEmpty())
    } catch (_: InterruptedIOException) {
        throw ErrorUsuarios(0, "El backend tardó demasiado. Vuelve a intentarlo.")
    } catch (_: IOException) {
        throw ErrorUsuarios(0, "No se pudo conectar con el backend de usuarios.")
    } catch (_: JsonParseException) {
        throw ErrorUsuarios(0, "La respuesta del backend tiene un formato inválido.")
    } catch (_: IllegalArgumentException) {
        throw ErrorUsuarios(0, "La respuesta del backend tiene datos inválidos.")
    } catch (_: NullPointerException) {
        throw ErrorUsuarios(0, "La respuesta del backend está incompleta.")
    }
}

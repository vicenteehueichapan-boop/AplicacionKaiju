package cl.academico.kaiju.usuarios

import cl.academico.kaiju.usuarios.data.CambiosCuentaDto
import cl.academico.kaiju.usuarios.data.CredencialesDto
import cl.academico.kaiju.usuarios.data.CuentaDto
import cl.academico.kaiju.usuarios.data.SesionDto
import cl.academico.kaiju.usuarios.data.UsuariosApiService
import kotlinx.coroutines.CompletableDeferred
import okhttp3.MediaType
import okhttp3.ResponseBody
import retrofit2.HttpException
import retrofit2.Response

/**
 * Doble de Retrofit para pruebas: delega en [ApiUsuariosFalsa] y permite programar un error,
 * una respuesta de listado distinta o una pausa, para recorrer cada camino del Repository.
 */
class ApiUsuariosProgramable(private val base: ApiUsuariosFalsa = ApiUsuariosFalsa()) : UsuariosApiService {
    /** Si no es null, la próxima llamada lanza este error. */
    var error: Throwable? = null
    /** Si no es null, listar() espera a que se complete antes de responder. */
    var pausa: CompletableDeferred<Unit>? = null
    /** Si no es null, listar() responde esta lista en vez de las cuentas guardadas. */
    var listado: List<CuentaDto>? = null
    var ultimoCambio: CambiosCuentaDto? = null
        private set
    var ultimaAutorizacion: String? = null
        private set

    private fun revisar(autorizacion: String?) {
        ultimaAutorizacion = autorizacion
        error?.let { error = null; throw it }
    }

    override suspend fun ingresar(credenciales: CredencialesDto): SesionDto {
        revisar(null)
        return base.ingresar(credenciales)
    }

    override suspend fun salir(autorizacion: String) {
        revisar(autorizacion)
        base.salir(autorizacion)
    }

    override suspend fun listar(autorizacion: String): List<CuentaDto> {
        pausa?.await()
        revisar(autorizacion)
        return listado ?: base.listar(autorizacion)
    }

    override suspend fun crear(autorizacion: String, datos: CambiosCuentaDto): CuentaDto {
        revisar(autorizacion)
        ultimoCambio = datos
        return base.crear(autorizacion, datos)
    }

    override suspend fun editar(autorizacion: String, id: String, datos: CambiosCuentaDto): CuentaDto {
        revisar(autorizacion)
        ultimoCambio = datos
        return base.editar(autorizacion, id, datos)
    }

    override suspend fun eliminar(autorizacion: String, id: String) {
        revisar(autorizacion)
        base.eliminar(autorizacion, id)
    }

    companion object {
        /** Error HTTP como el que devuelve el backend: código y cuerpo JSON. */
        fun errorHttp(codigo: Int, cuerpo: String) = HttpException(
            Response.error<Unit>(codigo, ResponseBody.create(MediaType.parse("application/json"), cuerpo))
        )
    }
}

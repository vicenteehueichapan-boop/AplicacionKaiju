package cl.academico.kaiju.usuarios

import cl.academico.kaiju.usuarios.data.*
import okhttp3.MediaType
import okhttp3.ResponseBody
import retrofit2.HttpException
import retrofit2.Response

class ApiUsuariosFalsa : UsuariosApiService {
    private val admin = CuentaDto("a", "Admin", "Kaiju", "admin@prueba.cl", "administrador")
    private val cuentas = linkedMapOf(admin.id to admin)
    private val contrasenas = mutableMapOf(admin.id to "ClavePrueba")
    private var siguiente = 1
    var intentos = 0
        private set
    var ultimoCierre: String? = null
        private set

    override suspend fun ingresar(credenciales: CredencialesDto): SesionDto {
        intentos++
        val cuenta = cuentas.values.find { it.correo == credenciales.correo && contrasenas[it.id] == credenciales.contrasena }
            ?: throw HttpException(Response.error<Unit>(401,
                ResponseBody.create(MediaType.parse("application/json"),
                    """{"error":{"mensaje":"Correo o contraseña incorrectos."}}""")))
        val token = "token-${cuenta.id}"
        return SesionDto(token, 60, cuenta)
    }

    override suspend fun salir(autorizacion: String) {
        ultimoCierre = autorizacion
    }

    override suspend fun listar(autorizacion: String) = cuentas.values.toList()

    override suspend fun crear(autorizacion: String, datos: CambiosCuentaDto): CuentaDto =
        editar(autorizacion, (siguiente++).toString(), datos)

    override suspend fun editar(autorizacion: String, id: String, datos: CambiosCuentaDto): CuentaDto {
        datos.contrasena?.let { contrasenas[id] = it }
        return CuentaDto(id, datos.nombre, datos.apellidos, datos.correo, datos.rol).also { cuentas[id] = it }
    }

    override suspend fun eliminar(autorizacion: String, id: String) {
        cuentas.remove(id)
        contrasenas.remove(id)
    }
}

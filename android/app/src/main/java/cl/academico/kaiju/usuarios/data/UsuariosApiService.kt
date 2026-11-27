package cl.academico.kaiju.usuarios.data

import cl.academico.kaiju.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

data class CredencialesDto(val correo: String, val contrasena: String)
data class CuentaDto(val id: String, val nombre: String, val apellidos: String, val correo: String, val rol: String)
data class SesionDto(val accessToken: String, val expiresIn: Long, val usuario: CuentaDto)
data class CambiosCuentaDto(
    val nombre: String,
    val apellidos: String,
    val correo: String,
    val rol: String,
    val contrasena: String?,
)

interface UsuariosApiService {
    @POST("auth/login")
    suspend fun ingresar(@Body credenciales: CredencialesDto): SesionDto

    @POST("auth/logout")
    suspend fun salir(@Header("Authorization") autorizacion: String)

    @GET("usuarios")
    suspend fun listar(@Header("Authorization") autorizacion: String): List<CuentaDto>

    @POST("usuarios")
    suspend fun crear(@Header("Authorization") autorizacion: String, @Body datos: CambiosCuentaDto): CuentaDto

    @PATCH("usuarios/{id}")
    suspend fun editar(
        @Header("Authorization") autorizacion: String,
        @Path("id") id: String,
        @Body datos: CambiosCuentaDto,
    ): CuentaDto

    @DELETE("usuarios/{id}")
    suspend fun eliminar(@Header("Authorization") autorizacion: String, @Path("id") id: String)
}

object UsuariosModulo {
    val repositorio by lazy {
        UsuariosRepository(
            Retrofit.Builder()
                .baseUrl(BuildConfig.KAIJU_BACKEND_URL)
                .client(
                    OkHttpClient.Builder()
                        .callTimeout(8, TimeUnit.SECONDS)
                        .followRedirects(false)
                        .build()
                )
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(UsuariosApiService::class.java)
        )
    }
}

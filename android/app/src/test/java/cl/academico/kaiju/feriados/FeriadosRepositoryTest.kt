package cl.academico.kaiju.feriados

import cl.academico.kaiju.feriados.data.FeriadosApiService
import cl.academico.kaiju.feriados.data.FeriadosRepository
import cl.academico.kaiju.feriados.model.FeriadoDto
import cl.academico.kaiju.feriados.model.ResultadoFeriados
import cl.academico.kaiju.feriados.model.TipoFallo
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType
import okhttp3.ResponseBody
import retrofit2.HttpException
import retrofit2.Response
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException

/** API externa Nager.Date: el Repository nunca lanza errores al ViewModel, los traduce a un Fallo con mensaje. */
class FeriadosRepositoryTest {
    private class ApiFeriados : FeriadosApiService {
        var respuesta: List<FeriadoDto>? = emptyList()
        var error: Throwable? = null
        var llamadas = 0
        var ultimoPais: String? = null
        override suspend fun feriadosPorAnio(anio: Int, pais: String): List<FeriadoDto>? {
            llamadas++
            ultimoPais = pais
            error?.let { throw it }
            return respuesta
        }
    }

    private val api = ApiFeriados()
    private val repo = FeriadosRepository(api)

    private fun dto(fecha: String?, nombre: String? = "Feriado") = FeriadoDto(fecha, nombre, "Holiday", "CL", true, listOf("Public"))
    private fun http(codigo: Int) = HttpException(Response.error<Unit>(codigo, ResponseBody.create(MediaType.parse("application/json"), "{}")))

    private suspend fun fallo(anio: Int = 2026) = repo.obtenerFeriados(anio) as ResultadoFeriados.Fallo

    @Test fun ordenaPorFechaDescartaInvalidosYConsultaChile() = runTest {
        api.respuesta = listOf(dto("2026-12-25", "Navidad"), dto("fecha-mala"), dto(null), dto("2026-01-01", "Año Nuevo"))
        val exito = repo.obtenerFeriados(2026) as ResultadoFeriados.Exito
        assertEquals(listOf(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 25)), exito.feriados.map { it.fecha })
        assertFalse(exito.desdeCache)
        assertEquals("CL", api.ultimoPais)
    }

    @Test fun elMismoAnioSeEntregaDesdeLaCache() = runTest {
        api.respuesta = listOf(dto("2026-12-08"))
        repo.obtenerFeriados(2026)
        val segunda = repo.obtenerFeriados(2026) as ResultadoFeriados.Exito
        assertTrue(segunda.desdeCache)
        assertEquals(1, api.llamadas)
    }

    @Test fun respuestaVaciaONulaEsSinDatos() = runTest {
        api.respuesta = null
        assertEquals(TipoFallo.SIN_DATOS, fallo().tipo)
    }

    @Test fun codigos400Y404SignificanAnioSinDatos() = runTest {
        api.error = http(404)
        val f = fallo(1999)
        assertEquals(TipoFallo.SIN_DATOS, f.tipo)
        assertTrue(f.mensaje.contains("404"))
    }

    @Test fun error500EsFalloDelServidor() = runTest {
        api.error = http(500)
        assertEquals(TipoFallo.SERVIDOR, fallo().tipo)
    }

    @Test fun tiempoAgotadoSeDistingueDeSinConexion() = runTest {
        api.error = SocketTimeoutException()
        assertEquals(TipoFallo.TIEMPO_AGOTADO, fallo().tipo)
        api.error = IOException()
        assertEquals(TipoFallo.SIN_CONEXION, fallo().tipo)
    }

    @Test fun cualquierOtroErrorEsRespuestaInvalida() = runTest {
        api.error = IllegalStateException("json raro")
        assertEquals(TipoFallo.RESPUESTA_INVALIDA, fallo().tipo)
    }

    @Test fun unaCancelacionNoSeConvierteEnError() = runTest {
        api.error = CancellationException("el usuario buscó otro año")
        assertThrows(CancellationException::class.java) { kotlinx.coroutines.runBlocking { repo.obtenerFeriados(2026) } }
    }
}

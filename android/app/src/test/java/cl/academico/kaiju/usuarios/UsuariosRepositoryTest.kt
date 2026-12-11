package cl.academico.kaiju.usuarios

import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.usuarios.ApiUsuariosProgramable.Companion.errorHttp
import cl.academico.kaiju.usuarios.data.CuentaDto
import cl.academico.kaiju.usuarios.data.CuentaKaiju
import cl.academico.kaiju.usuarios.data.ErrorUsuarios
import cl.academico.kaiju.usuarios.data.FormularioCuenta
import cl.academico.kaiju.usuarios.data.UsuariosRepository
import com.google.gson.JsonParseException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

/** Integración con el backend: el Repository traduce JSON y errores HTTP a modelos y mensajes. */
class UsuariosRepositoryTest {
    private val api = ApiUsuariosProgramable()
    private val repo = UsuariosRepository(api)

    private suspend fun errorDe(bloque: suspend () -> Unit): ErrorUsuarios =
        try { bloque(); fail("Se esperaba ErrorUsuarios"); throw AssertionError() } catch (e: ErrorUsuarios) { e }

    @Test fun ingresarLimpiaElCorreoYConvierteElRol() = runTest {
        val sesion = repo.ingresar("  admin@prueba.cl ", "ClavePrueba")
        assertEquals("token-a", sesion.token)
        assertEquals(Rol.ADMINISTRADOR, sesion.cuenta.rol)
        assertEquals("Admin Kaiju", sesion.cuenta.usuario.nombre)
    }

    @Test fun listarEnviaElTokenComoBearer() = runTest {
        val cuentas = repo.listar("abc")
        assertEquals("Bearer abc", api.ultimaAutorizacion)
        assertEquals(listOf("admin@prueba.cl"), cuentas.map { it.correo })
    }

    @Test fun crearEnviaLosDatosLimpiosYElRolEnMinuscula() = runTest {
        val cuenta = repo.guardar("t", FormularioCuenta(null, " Ana ", " Pérez ", " ana@prueba.cl ", Rol.ENCARGADO_INVENTARIO, "Clave123"))
        val enviado = api.ultimoCambio!!
        assertEquals("Ana", enviado.nombre)
        assertEquals("ana@prueba.cl", enviado.correo)
        assertEquals("encargado_inventario", enviado.rol)
        assertEquals(Rol.ENCARGADO_INVENTARIO, cuenta.rol)
    }

    @Test fun editarSinContrasenaNoLaEnvia() = runTest {
        repo.guardar("t", FormularioCuenta("a", "Admin", "Kaiju", "admin@prueba.cl", Rol.ADMINISTRADOR, ""))
        assertNull(api.ultimoCambio!!.contrasena)
    }

    @Test fun eliminarQuitaLaCuenta() = runTest {
        val creada = repo.guardar("t", FormularioCuenta(null, "Ana", "Pérez", "ana@prueba.cl", Rol.VENDEDOR, "Clave123"))
        repo.eliminar("t", creada.id)
        assertTrue(repo.listar("t").none { it.id == creada.id })
    }

    @Test fun salirEnviaElToken() = runTest {
        repo.salir("xyz")
        assertEquals("Bearer xyz", api.ultimaAutorizacion)
    }

    @Test fun errorHttpConCuerpoEntregaMensajeYCampos() = runTest {
        api.error = errorHttp(400, """{"error":{"mensaje":"Revisa los datos enviados.","detalles":{"correo":"Ingresa un correo válido."}}}""")
        val error = errorDe { repo.guardar("t", FormularioCuenta()) }
        assertEquals(400, error.codigo)
        assertEquals("Revisa los datos enviados.", error.message)
        assertEquals("Ingresa un correo válido.", error.campos["correo"])
        assertFalse(error.sesionInvalida)
    }

    @Test fun errorHttpSinCuerpoValidoUsaMensajeGenerico() = runTest {
        api.error = errorHttp(500, "<html>caído</html>")
        val error = errorDe { repo.listar("t") }
        assertEquals(500, error.codigo)
        assertEquals("El servidor respondió con un error (500).", error.message)
    }

    @Test fun error401Y403MarcanSesionInvalida() = runTest {
        api.error = errorHttp(401, """{"error":{"mensaje":"Sesión vencida."}}""")
        assertTrue(errorDe { repo.listar("t") }.sesionInvalida)
        api.error = errorHttp(403, """{"error":{"mensaje":"Sin permiso."}}""")
        assertTrue(errorDe { repo.listar("t") }.sesionInvalida)
    }

    @Test fun tiempoAgotadoTieneSuPropioMensaje() = runTest {
        api.error = SocketTimeoutException()
        assertEquals("El backend tardó demasiado. Vuelve a intentarlo.", errorDe { repo.listar("t") }.message)
    }

    @Test fun sinConexionAvisaQueNoHayBackend() = runTest {
        api.error = IOException()
        val error = errorDe { repo.listar("t") }
        assertEquals(0, error.codigo)
        assertEquals("No se pudo conectar con el backend de usuarios.", error.message)
    }

    @Test fun jsonMalFormadoSeInformaComoFormatoInvalido() = runTest {
        api.error = JsonParseException("x")
        assertEquals("La respuesta del backend tiene un formato inválido.", errorDe { repo.listar("t") }.message)
    }

    @Test fun rolDesconocidoSeInformaComoDatoInvalido() = runTest {
        api.listado = listOf(CuentaDto("z", "Zoe", "Ríos", "zoe@prueba.cl", "superusuario"))
        assertEquals("La respuesta del backend tiene datos inválidos.", errorDe { repo.listar("t") }.message)
    }

    @Test fun respuestaIncompletaSeInformaComoTal() = runTest {
        api.error = NullPointerException()
        assertEquals("La respuesta del backend está incompleta.", errorDe { repo.listar("t") }.message)
    }

    @Test fun cuentaArmaElNombreCompletoDelUsuario() {
        val cuenta = CuentaKaiju("1", "Ana", "Pérez", "ana@prueba.cl", Rol.VENDEDOR)
        assertEquals("Ana Pérez", cuenta.usuario.nombre)
        assertEquals(Rol.VENDEDOR, cuenta.usuario.rol)
    }
}

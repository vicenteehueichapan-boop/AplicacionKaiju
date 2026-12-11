package cl.academico.kaiju.usuarios

import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.usuarios.data.*
import cl.academico.kaiju.usuarios.viewmodel.UsuariosViewModel
import cl.academico.kaiju.viewmodel.ReglaDispatcherPrincipal
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** PantallaUsuarios: CRUD de cuentas contra el backend (API falsa, sin red). Solo el administrador opera. */
class UsuariosViewModelTest {
    @get:Rule val dispatcher = ReglaDispatcherPrincipal()

    private val admin = CuentaKaiju("a", "Admin", "Kaiju", "admin@prueba.cl", Rol.ADMINISTRADOR)
    private val sesionAdmin = SesionKaiju("token-a", 60, admin)
    private val invalidados = mutableListOf<String>()

    private fun crear(api: UsuariosApiService = ApiUsuariosFalsa(), sesion: SesionKaiju = sesionAdmin) =
        UsuariosViewModel(UsuariosRepository(api), sesion) { invalidados += it }

    private fun UsuariosViewModel.crearVendedora() {
        nuevo()
        actualizar(estado.value.formulario!!.copy(nombre = "Ana", apellidos = "Venta", correo = "venta@prueba.cl", contrasena = "ClavePrueba"))
        guardar()
    }

    @Test fun cargaLasCuentasAlAbrir() {
        val vm = crear()
        assertTrue(vm.estado.value.cargado)
        assertEquals(listOf(admin), vm.estado.value.cuentas)
        assertFalse(vm.estado.value.cargando)
    }

    @Test fun creaUnUsuarioYLoMuestraEnLaLista() {
        val vm = crear()
        vm.crearVendedora()
        assertEquals(listOf("admin@prueba.cl", "venta@prueba.cl"), vm.estado.value.cuentas.map { it.correo })
        assertEquals("Usuario creado.", vm.estado.value.mensaje)
        assertNull(vm.estado.value.formulario)
    }

    @Test fun editaUnUsuarioExistente() {
        val vm = crear()
        vm.crearVendedora()
        vm.editar(vm.estado.value.cuentas.single { it.correo == "venta@prueba.cl" })
        assertEquals("Ana", vm.estado.value.formulario?.nombre)
        vm.actualizar(vm.estado.value.formulario!!.copy(nombre = "Andrea"))
        vm.guardar()
        assertEquals("Usuario actualizado.", vm.estado.value.mensaje)
        assertEquals("Andrea", vm.estado.value.cuentas.single { it.correo == "venta@prueba.cl" }.nombre)
    }

    @Test fun eliminaSoloDespuesDeConfirmar() {
        val vm = crear()
        vm.crearVendedora()
        val vendedora = vm.estado.value.cuentas.single { it.correo == "venta@prueba.cl" }
        vm.solicitarEliminar(vendedora)
        assertEquals(vendedora, vm.estado.value.porEliminar)
        assertEquals(2, vm.estado.value.cuentas.size)
        vm.confirmarEliminar()
        assertEquals(listOf(admin), vm.estado.value.cuentas)
        assertEquals("Usuario eliminado.", vm.estado.value.mensaje)
        assertNull(vm.estado.value.porEliminar)
    }

    @Test fun cancelarLaEliminacionConservaLaCuenta() {
        val vm = crear()
        vm.crearVendedora()
        vm.solicitarEliminar(vm.estado.value.cuentas.last())
        vm.solicitarEliminar(null)
        assertNull(vm.estado.value.porEliminar)
        assertEquals(2, vm.estado.value.cuentas.size)
    }

    @Test fun soloElAdministradorOperaConElBackend() {
        val vendedora = CuentaKaiju("v", "Ana", "Venta", "venta@prueba.cl", Rol.VENDEDOR)
        val vm = crear(sesion = SesionKaiju("token-v", 60, vendedora))
        assertFalse(vm.estado.value.cargado)
        assertTrue(vm.estado.value.cuentas.isEmpty())
    }

    @Test fun unaSesionRechazadaPorElBackendSeInvalida() {
        val vm = crear(api = ApiSesionVencida())
        assertEquals(listOf("token-a"), invalidados)
        assertEquals("Sesión vencida.", vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)
    }

    /** Backend que rechaza el token en cada petición (401). */
    private class ApiSesionVencida : UsuariosApiService {
        private fun rechazo() = HttpException(Response.error<Unit>(401,
            ResponseBody.create(MediaType.parse("application/json"), """{"error":{"mensaje":"Sesión vencida."}}""")))

        override suspend fun ingresar(credenciales: CredencialesDto): SesionDto = throw rechazo()
        override suspend fun salir(autorizacion: String) = throw rechazo()
        override suspend fun listar(autorizacion: String): List<CuentaDto> = throw rechazo()
        override suspend fun crear(autorizacion: String, datos: CambiosCuentaDto): CuentaDto = throw rechazo()
        override suspend fun editar(autorizacion: String, id: String, datos: CambiosCuentaDto): CuentaDto = throw rechazo()
        override suspend fun eliminar(autorizacion: String, id: String) = throw rechazo()
    }
}

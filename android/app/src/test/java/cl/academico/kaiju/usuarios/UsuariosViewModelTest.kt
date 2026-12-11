package cl.academico.kaiju.usuarios

import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.usuarios.ApiUsuariosProgramable.Companion.errorHttp
import cl.academico.kaiju.usuarios.data.CuentaKaiju
import cl.academico.kaiju.usuarios.data.FormularioCuenta
import cl.academico.kaiju.usuarios.data.SesionKaiju
import cl.academico.kaiju.usuarios.data.UsuariosRepository
import cl.academico.kaiju.usuarios.viewmodel.UsuariosViewModel
import cl.academico.kaiju.viewmodel.ReglaDispatcherPrincipal
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** CRUD de usuarios: el ViewModel coordina la pantalla con el backend y solo actúa como administrador. */
class UsuariosViewModelTest {
    @get:Rule val dispatcher = ReglaDispatcherPrincipal()
    private val api = ApiUsuariosProgramable()
    private val admin = CuentaKaiju("a", "Admin", "Kaiju", "admin@prueba.cl", Rol.ADMINISTRADOR)
    private val invalidados = mutableListOf<String>()

    private fun vm(cuenta: CuentaKaiju = admin) =
        UsuariosViewModel(UsuariosRepository(api), SesionKaiju("token-${cuenta.id}", 60, cuenta)) { invalidados += it }

    private val nueva = FormularioCuenta(null, "Ana", "Pérez", "ana@prueba.cl", Rol.VENDEDOR, "Clave123")

    @Test fun alAbrirCargaLasCuentasDelBackend() {
        val estado = vm().estado.value
        assertTrue(estado.cargado)
        assertFalse(estado.cargando)
        assertEquals(listOf("admin@prueba.cl"), estado.cuentas.map { it.correo })
    }

    @Test fun unVendedorNoPuedeConsultarNiModificarUsuarios() {
        val vendedor = CuentaKaiju("v", "Vale", "Soto", "vale@prueba.cl", Rol.VENDEDOR)
        val vm = vm(vendedor)
        vm.actualizar(nueva)
        vm.guardar()
        assertFalse(vm.estado.value.cargado)
        assertTrue(vm.estado.value.cuentas.isEmpty())
        assertNull(api.ultimoCambio)
    }

    @Test fun crearAgregaLaCuentaOrdenadaYAvisa() {
        val vm = vm()
        vm.nuevo()
        assertNotNull(vm.estado.value.formulario)
        vm.actualizar(nueva)
        vm.guardar()
        val estado = vm.estado.value
        assertEquals("Usuario creado.", estado.mensaje)
        assertNull(estado.formulario)
        assertEquals(listOf("Admin", "Ana"), estado.cuentas.map { it.nombre })
    }

    @Test fun editarActualizaLaCuentaExistente() {
        val vm = vm()
        vm.editar(admin)
        assertEquals("a", vm.estado.value.formulario?.id)
        vm.actualizar(vm.estado.value.formulario!!.copy(apellidos = "Jefe"))
        vm.guardar()
        assertEquals("Usuario actualizado.", vm.estado.value.mensaje)
        assertEquals("Jefe", vm.estado.value.cuentas.single().apellidos)
        assertTrue(invalidados.isEmpty())
    }

    @Test fun cambiarLaPropiaContrasenaCierraLaSesion() {
        val vm = vm()
        vm.editar(admin)
        vm.actualizar(vm.estado.value.formulario!!.copy(contrasena = "NuevaClave1"))
        vm.guardar()
        assertEquals(listOf("token-a"), invalidados)
    }

    @Test fun eliminarPideConfirmacionYQuitaLaCuenta() {
        val vm = vm()
        vm.actualizar(nueva)
        vm.guardar()
        val ana = vm.estado.value.cuentas.first { it.nombre == "Ana" }
        vm.solicitarEliminar(ana)
        assertEquals(ana, vm.estado.value.porEliminar)
        vm.confirmarEliminar()
        assertEquals("Usuario eliminado.", vm.estado.value.mensaje)
        assertNull(vm.estado.value.porEliminar)
        assertTrue(vm.estado.value.cuentas.none { it.id == ana.id })
    }

    @Test fun sinFormularioOSinCuentaElegidaNoHaceNada() {
        val vm = vm()
        vm.guardar()
        vm.confirmarEliminar()
        assertNull(vm.estado.value.mensaje)
        assertNull(api.ultimoCambio)
    }

    @Test fun errorDeValidacionSeMuestraPorCampo() {
        val vm = vm()
        vm.actualizar(nueva)
        api.error = errorHttp(400, """{"error":{"mensaje":"Revisa los datos enviados.","detalles":{"contrasena":"La contraseña debe tener al menos 8 caracteres."}}}""")
        vm.guardar()
        val estado = vm.estado.value
        assertEquals("Revisa los datos enviados.", estado.error)
        assertEquals("La contraseña debe tener al menos 8 caracteres.", estado.campos["contrasena"])
        assertFalse(estado.cargando)
        assertNotNull(estado.formulario)
        assertTrue(invalidados.isEmpty())
    }

    @Test fun sesionVencidaInvalidaElToken() {
        val vm = vm()
        api.error = errorHttp(401, """{"error":{"mensaje":"Sesión vencida."}}""")
        vm.cargar()
        assertEquals("Sesión vencida.", vm.estado.value.error)
        assertEquals(listOf("token-a"), invalidados)
    }

    @Test fun mientrasCargaIgnoraNuevasAcciones() {
        api.pausa = CompletableDeferred()
        val vm = vm()
        assertTrue(vm.estado.value.cargando)
        vm.actualizar(nueva)
        vm.solicitarEliminar(admin)
        assertNull(vm.estado.value.formulario)
        assertNull(vm.estado.value.porEliminar)
        api.pausa!!.complete(Unit)
        assertFalse(vm.estado.value.cargando)
        assertTrue(vm.estado.value.cargado)
    }
}

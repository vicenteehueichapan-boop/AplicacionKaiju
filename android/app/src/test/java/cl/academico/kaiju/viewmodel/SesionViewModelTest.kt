package cl.academico.kaiju.viewmodel

import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.usuarios.ApiUsuariosFalsa
import cl.academico.kaiju.usuarios.data.UsuariosRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** RF-01: la sesión y el perfil dependen de la respuesta del backend. */
class SesionViewModelTest {
    @get:Rule val dispatcher = ReglaDispatcherPrincipal()
    private val api = ApiUsuariosFalsa()
    private val vm = SesionViewModel(UsuariosRepository(api))

    @Test fun rechazaCamposVaciosSinConsultar() {
        vm.ingresar(" ", "")
        assertEquals(0, api.intentos)
        assertNull(vm.estado.value.sesion)
        assertNotNull(vm.estado.value.error)
    }

    @Test fun usaElPerfilDevueltoPorElBackend() {
        vm.ingresar("  admin@prueba.cl  ", "ClavePrueba")
        assertEquals(Rol.ADMINISTRADOR, vm.estado.value.sesion?.cuenta?.rol)
    }

    @Test fun unaCuentaInexistenteNoPuedeEntrar() {
        vm.ingresar("inexistente@prueba.cl", "ClavePrueba")
        assertNull(vm.estado.value.sesion)
        assertEquals("Correo o contraseña incorrectos.", vm.estado.value.error)
    }

    @Test fun salirCierraLaSesionLocalYEnviaElTokenAlBackend() {
        vm.ingresar("admin@prueba.cl", "ClavePrueba")
        vm.cerrarSesion()
        assertNull(vm.estado.value.sesion)
        assertEquals("Bearer token-a", api.ultimoCierre)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun laSesionVenceSegunLaVigenciaRecibida() = runTest {
        vm.ingresar("admin@prueba.cl", "ClavePrueba")
        advanceTimeBy(60_000)
        runCurrent()
        assertNull(vm.estado.value.sesion)
        assertNotNull(vm.estado.value.error)
    }
}

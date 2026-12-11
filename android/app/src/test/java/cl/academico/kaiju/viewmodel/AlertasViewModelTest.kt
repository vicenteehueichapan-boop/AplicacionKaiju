package cl.academico.kaiju.viewmodel

import cl.academico.kaiju.model.Producto
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.model.TipoMovimiento
import cl.academico.kaiju.repository.DatosDePrueba
import cl.academico.kaiju.repository.InventarioRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** PantallaAlertas: solo los productos en estado crítico y acceso según el perfil (RF-09, RN-06). */
class AlertasViewModelTest {
    @get:Rule val dispatcher = ReglaDispatcherPrincipal()

    private val dao = FakeInventarioDao()
    private val repository = InventarioRepository(dao)
    private val vm by lazy { AlertasViewModel(repository) }

    @Test fun listaDeAlertasUsaLaMismaReglaQueElCatalogo() {
        assertEquals(listOf("DEMO-002", "DEMO-004", "DEMO-006", "DEMO-009"), vm.alertas.value.map { it.codigo })
        assertTrue(vm.alertas.value.all { it.stockActual <= it.stockMinimo })
    }
    @Test fun noMuestraProductosConStockSuficiente() {
        assertTrue(vm.alertas.value.none { it.codigo == "DEMO-001" })
    }
    @Test fun sinProductosNoHayAlertas() {
        assertTrue(AlertasViewModel(InventarioRepository(FakeInventarioDao(emptyList()))).alertas.value.isEmpty())
    }
    @Test fun igualAlMinimoYaEsCritico() {
        val limite = Producto("LIM-1", "Justo en el mínimo", "", DatosDePrueba.categorias.first(), "", 100, 2, 2, null)
        val propio = AlertasViewModel(InventarioRepository(FakeInventarioDao(listOf(limite))))
        assertEquals(listOf("LIM-1"), propio.alertas.value.map { it.codigo })
    }
    @Test fun permisosDeAlertasDeLaBaseAcademica() {
        assertTrue(vm.puedeVerAlertas(Rol.ADMINISTRADOR))
        assertTrue(vm.puedeVerAlertas(Rol.ENCARGADO_INVENTARIO))
        assertFalse(vm.puedeVerAlertas(Rol.VENDEDOR))
        assertFalse(vm.puedeVerAlertas(null))
    }
    @Test fun unaSalidaHaceAparecerElProductoSinReabrirLaPantalla() {
        assertEquals(4, vm.alertas.value.size)
        val movimiento = MovimientoViewModel(repository)
        movimiento.nuevoMovimiento("DEMO-001")
        movimiento.seleccionarTipo(TipoMovimiento.SALIDA_CONSUMO)
        movimiento.actualizarCantidad("8")
        assertTrue(movimiento.registrarMovimiento(DatosDePrueba.usuarios.last()))
        assertTrue("DEMO-001" in vm.alertas.value.map { it.codigo })
    }
    @Test fun unaEntradaSacaAlProductoDeLaLista() {
        val movimiento = MovimientoViewModel(repository)
        movimiento.nuevoMovimiento("DEMO-002")
        movimiento.seleccionarTipo(TipoMovimiento.ENTRADA)
        movimiento.actualizarCantidad("10")
        assertTrue(movimiento.registrarMovimiento(DatosDePrueba.usuarios.last()))
        assertTrue("DEMO-002" !in vm.alertas.value.map { it.codigo })
    }
}

package cl.academico.kaiju.viewmodel

import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.model.TipoMovimiento
import cl.academico.kaiju.repository.DatosDePrueba
import cl.academico.kaiju.repository.InventarioRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** PantallaDetalleProducto: producto por código e historial del más reciente al más antiguo (RF-04, RN-05). */
class DetalleProductoViewModelTest {
    @get:Rule val dispatcher = ReglaDispatcherPrincipal()

    private val dao = FakeInventarioDao()
    private val repository = InventarioRepository(dao)
    private var ahora = 1_000L
    private var siguienteId = 0
    // El detalle solo lee: los movimientos se registran con el ViewModel de Movimiento, como en la app.
    private val movimientos by lazy { MovimientoViewModel(repository, reloj = { ahora }, nuevoId = { "mov-${++siguienteId}" }) }
    private fun detalle(codigo: String) = DetalleProductoViewModel(repository, codigo)

    private val inventario = DatosDePrueba.usuarios.single { it.rol == Rol.ENCARGADO_INVENTARIO }

    private fun registrar(codigo: String, tipo: TipoMovimiento, cantidad: String) {
        movimientos.nuevoMovimiento(codigo)
        movimientos.seleccionarTipo(tipo)
        movimientos.actualizarCantidad(cantidad)
        assertTrue(movimientos.registrarMovimiento(inventario))
    }

    @Test fun cargaElProductoElegidoPorCodigo() {
        val vm = detalle("DEMO-002")
        assertEquals("Lápiz de muestra", vm.producto.value?.nombre)
        assertEquals("DEMO-002", vm.codigo)
    }
    @Test fun unCodigoInexistenteNoDevuelveProducto() {
        val vm = detalle("NO-EXISTE")
        assertNull(vm.producto.value)
        assertFalse(vm.enAlerta.value)
        assertTrue(vm.historial.value.isEmpty())
    }
    @Test fun productoSinMovimientosTieneHistorialVacio() {
        assertTrue(detalle("DEMO-001").historial.value.isEmpty())
    }
    @Test fun historialDelMasRecienteAlMasAntiguoIncluidoEmpateDeFecha() {
        val vm = detalle("DEMO-001")
        registrar("DEMO-001", TipoMovimiento.ENTRADA, "1")
        ahora = 2_000L
        registrar("DEMO-001", TipoMovimiento.ENTRADA, "2")
        registrar("DEMO-001", TipoMovimiento.SALIDA_CONSUMO, "3")
        registrar("DEMO-003", TipoMovimiento.ENTRADA, "9")
        assertEquals(listOf("mov-3", "mov-2", "mov-1"), vm.historial.value.map { it.id })
    }
    @Test fun elHistorialSoloIncluyeMovimientosDeSuProducto() {
        registrar("DEMO-003", TipoMovimiento.ENTRADA, "9")
        assertTrue(detalle("DEMO-001").historial.value.isEmpty())
        assertEquals(listOf("mov-1"), detalle("DEMO-003").historial.value.map { it.id })
    }
    @Test fun elStockSeActualizaDespuesDeUnMovimiento() {
        val vm = detalle("DEMO-001")
        assertEquals(12, vm.producto.value?.stockActual)
        registrar("DEMO-001", TipoMovimiento.ENTRADA, "5")
        assertEquals(17, vm.producto.value?.stockActual)
        assertEquals(listOf(5), vm.historial.value.map { it.cantidad })
    }
    @Test fun marcaAlertaConLaMismaReglaDelCatalogo() {
        assertTrue(detalle("DEMO-009").enAlerta.value)   // 5 disponibles, mínimo 5
        assertFalse(detalle("DEMO-001").enAlerta.value)  // 12 disponibles, mínimo 4
    }
    @Test fun unaSalidaPuedeLlevarElProductoALaAlerta() {
        val vm = detalle("DEMO-001")
        registrar("DEMO-001", TipoMovimiento.SALIDA_CONSUMO, "8")
        assertTrue(vm.enAlerta.value)
    }
    @Test fun soloElAdministradorPuedeEditar() {
        val vm = detalle("DEMO-001")
        assertTrue(vm.puedeEditar(Rol.ADMINISTRADOR))
        assertFalse(vm.puedeEditar(Rol.VENDEDOR))
        assertFalse(vm.puedeEditar(Rol.ENCARGADO_INVENTARIO))
        assertFalse(vm.puedeEditar(null))
    }
}

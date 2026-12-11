package cl.academico.kaiju.viewmodel

import cl.academico.kaiju.model.TipoMovimiento
import cl.academico.kaiju.repository.DatosDePrueba
import cl.academico.kaiju.repository.InventarioRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/**
 * RF-10: lo que ya estaba guardado aparece al volver a abrir la app. ViewModels nuevos sobre el mismo DAO
 * simulan reabrirla. Los ViewModels no se comparten estado entre sí: todos lo leen del mismo repositorio.
 */
class PersistenciaViewModelTest {
    @get:Rule val dispatcher = ReglaDispatcherPrincipal()

    @Test fun movimientoRegistradoSigueAlReabrir() {
        val dao = FakeInventarioDao()
        val antes = MovimientoViewModel(InventarioRepository(dao))
        antes.nuevoMovimiento("DEMO-001")
        antes.seleccionarTipo(TipoMovimiento.ENTRADA)
        antes.actualizarCantidad("4")
        assertTrue(antes.registrarMovimiento(DatosDePrueba.usuarios.last()))

        val reabierto = InventarioRepository(dao)
        val detalle = DetalleProductoViewModel(reabierto, "DEMO-001")
        assertEquals(16, detalle.producto.value?.stockActual)
        assertEquals(10, CatalogoViewModel(reabierto).catalogo.value.size)
        assertEquals(listOf(4), detalle.historial.value.map { it.cantidad })
    }

    @Test fun productoCreadoSigueAlReabrirYLosDemasViewModelsLoVen() {
        val dao = FakeInventarioDao()
        val formulario = FormularioProductoViewModel(InventarioRepository(dao))
        formulario.actualizarCodigo("NUEVO"); formulario.actualizarNombre("Muestra")
        formulario.seleccionarCategoria(DatosDePrueba.categorias.first()); formulario.actualizarPrecio("100")
        formulario.actualizarStockMinimo("0")
        assertTrue(formulario.guardarProducto(cl.academico.kaiju.model.Rol.ADMINISTRADOR))

        val reabierto = InventarioRepository(dao)
        assertEquals(11, CatalogoViewModel(reabierto).catalogo.value.size)
        assertEquals(0, DetalleProductoViewModel(reabierto, "NUEVO").producto.value?.stockActual)
        assertTrue("NUEVO" in AlertasViewModel(reabierto).alertas.value.map { it.codigo })   // 0 unidades, mínimo 0
    }
}

package cl.academico.kaiju.viewmodel

import cl.academico.kaiju.model.Producto
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.repository.DatosDePrueba
import cl.academico.kaiju.repository.InventarioRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** PantallaCatalogo: listado, búsqueda, filtro por categoría y conteo de alertas (RF-02, RF-03, RN-06). */
class CatalogoViewModelTest {
    @get:Rule val dispatcher = ReglaDispatcherPrincipal()

    private val dao = FakeInventarioDao()
    private val repository = InventarioRepository(dao)
    // Se crea al usarlo, cuando la regla ya instaló el dispatcher de prueba.
    private val vm by lazy { CatalogoViewModel(repository) }

    @Test fun catalogoMuestraLosDiezProductosDePrueba() {
        assertEquals(10, vm.catalogo.value.size)
        assertEquals(10, vm.productos.value.size)
    }
    @Test fun unaInstalacionNuevaEmpiezaConCatalogoVacio() {
        val vacio = CatalogoViewModel(InventarioRepository(FakeInventarioDao(emptyList())))
        assertTrue(vacio.catalogo.value.isEmpty())
        assertEquals(0, vacio.enAlerta.value)
    }
    @Test fun buscaPorNombreOCodigoParcialSinDistinguirMayusculas() {
        vm.actualizarBusqueda("LÁPIZ")
        assertEquals(listOf("DEMO-002"), vm.catalogo.value.map { it.codigo })
        vm.actualizarBusqueda("demo-01")
        assertEquals(listOf("DEMO-010"), vm.catalogo.value.map { it.codigo })
    }
    @Test fun laBusquedaIgnoraEspaciosAlRededor() {
        vm.actualizarBusqueda("  lápiz ")
        assertEquals(listOf("DEMO-002"), vm.catalogo.value.map { it.codigo })
    }
    @Test fun filtroPorCategoriaSeCombinaConLaBusqueda() {
        vm.filtrarPorCategoria(DatosDePrueba.categorias[1])
        assertEquals(3, vm.catalogo.value.size)
        vm.actualizarBusqueda("caja")
        assertEquals(listOf("DEMO-005"), vm.catalogo.value.map { it.codigo })
        vm.filtrarPorCategoria(null); vm.actualizarBusqueda("")
        assertEquals(10, vm.catalogo.value.size)
        assertEquals(FiltroCatalogo(), vm.filtro.value)
    }
    @Test fun elTotalNoDependeDelFiltro() {
        vm.actualizarBusqueda("caja")
        assertEquals(1, vm.catalogo.value.size)
        assertEquals(10, vm.productos.value.size)
    }
    @Test fun elEncabezadoCuentaLosProductosEnAlerta() {
        assertEquals(4, vm.enAlerta.value)
    }
    @Test fun igualdadConMinimoEstaEnAlerta() {
        val p = DatosDePrueba.productos.first()
        assertTrue(vm.estaEnAlerta(p.copy(stockActual = 4, stockMinimo = 4)))
        assertFalse(vm.estaEnAlerta(p.copy(stockActual = 5, stockMinimo = 4)))
    }
    @Test fun soloElAdministradorVeElBotonCrear() {
        assertTrue(vm.puedeCrear(Rol.ADMINISTRADOR))
        assertFalse(vm.puedeCrear(Rol.VENDEDOR))
        assertFalse(vm.puedeCrear(Rol.ENCARGADO_INVENTARIO))
        assertFalse(vm.puedeCrear(null))
    }
    @Test fun categoriasIncluyenLasBaseYLasDeLosProductosGuardados() {
        val previo = Producto("PREV-1", "Producto guardado antes", "", "Categoría propia", "", 100, 3, 1, null)
        val propio = CatalogoViewModel(InventarioRepository(FakeInventarioDao(listOf(previo))))
        assertEquals(listOf("PREV-1"), propio.catalogo.value.map { it.codigo })
        assertTrue("Categoría propia" in propio.categorias.value)
        assertTrue(propio.categorias.value.containsAll(listOf("Papelería", "Embalaje", "Herramientas")))
    }
    @Test fun unProductoNuevoApareceSinReabrirLaPantalla() = runTest {
        assertEquals(10, vm.catalogo.value.size)
        repository.agregarProducto(Producto("NUEVO", "Muestra", "", DatosDePrueba.categorias.first(), "", 100, 0, 0, null))
        assertEquals(11, vm.catalogo.value.size)
        assertEquals(5, vm.enAlerta.value)
    }
}

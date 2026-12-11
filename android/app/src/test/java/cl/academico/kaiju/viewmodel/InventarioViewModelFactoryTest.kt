package cl.academico.kaiju.viewmodel

import cl.academico.kaiju.repository.InventarioRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** La fábrica entrega a cada pantalla de inventario su propio ViewModel, todos con el mismo repositorio. */
class InventarioViewModelFactoryTest {
    @get:Rule val dispatcher = ReglaDispatcherPrincipal()

    private val fabrica by lazy { InventarioViewModelFactory(InventarioRepository(FakeInventarioDao())) }

    @Test fun creaElViewModelDeCadaPantallaDeInventario() {
        assertTrue(fabrica.create(CatalogoViewModel::class.java) is CatalogoViewModel)
        assertTrue(fabrica.create(FormularioProductoViewModel::class.java) is FormularioProductoViewModel)
        assertTrue(fabrica.create(MovimientoViewModel::class.java) is MovimientoViewModel)
        assertTrue(fabrica.create(AlertasViewModel::class.java) is AlertasViewModel)
    }
    @Test fun cadaPeticionEntregaUnaInstanciaPropia() {
        assertNotSame(fabrica.create(CatalogoViewModel::class.java), fabrica.create(CatalogoViewModel::class.java))
    }
    @Test fun rechazaUnViewModelQueNoEsDeInventario() {
        assertThrows(IllegalArgumentException::class.java) { fabrica.create(LoginViewModel::class.java) }
    }
    @Test fun losViewModelsLeenLosMismosDatos() {
        val catalogo = fabrica.create(CatalogoViewModel::class.java)
        val alertas = fabrica.create(AlertasViewModel::class.java)
        assertEquals(catalogo.enAlerta.value, alertas.alertas.value.size)
    }
    @Test fun elConteoEnAlertaLlegaAlCalendarioDeReposicion() = runTest {
        assertEquals(4, fabrica.conteoEnAlerta().first())
    }
}

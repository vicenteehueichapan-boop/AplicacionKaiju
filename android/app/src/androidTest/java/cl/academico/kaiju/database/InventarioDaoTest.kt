package cl.academico.kaiju.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.academico.kaiju.model.Movimiento
import cl.academico.kaiju.model.TipoMovimiento
import cl.academico.kaiju.repository.DatosDePrueba
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Room en el teléfono: catálogo local y movimiento + stock en una sola transacción. */
@RunWith(AndroidJUnit4::class)
class InventarioDaoTest {
    private lateinit var base: BaseDeDatosKaiju
    private lateinit var dao: InventarioDao
    private val usuario = DatosDePrueba.usuarios.first()

    @Before fun abrir() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        base = Room.inMemoryDatabaseBuilder(contexto, BaseDeDatosKaiju::class.java).build()
        dao = base.inventarioDao()
    }

    @After fun cerrar() = base.close()

    private fun movimiento(id: String, cantidad: Int) =
        Movimiento(id, "DEMO-001", TipoMovimiento.ENTRADA, cantidad, null, 1L, usuario)

    @Test fun unaBaseNuevaNoContieneDatosDeDemostracion() = runTest {
        assertTrue(dao.productos().first().isEmpty())
        assertTrue(dao.movimientos().first().isEmpty())
    }

    @Test fun movimientoYStockSeGuardanJuntos() = runTest {
        dao.insertarProductos(DatosDePrueba.productos)
        assertTrue(dao.registrarMovimiento(movimiento("m1", 3), stockAnterior = 12, stockResultante = 15))
        assertEquals(listOf("m1"), dao.movimientos().first().map { it.id })
        assertEquals(usuario, dao.movimientos().first().single().usuario)
        assertEquals(15, dao.productos().first().single { it.codigo == "DEMO-001" }.stockActual)
    }

    @Test fun siElStockCambioNoSeGuardaNada() = runTest {
        dao.insertarProductos(DatosDePrueba.productos)
        assertFalse(dao.registrarMovimiento(movimiento("m1", 3), stockAnterior = 99, stockResultante = 102))
        assertTrue(dao.movimientos().first().isEmpty())
        assertEquals(12, dao.productos().first().single { it.codigo == "DEMO-001" }.stockActual)
    }

    @Test fun stockEHistorialPersistenAlCerrarYReabrirRoom() = runTest {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val nombre = "kaiju-prueba-${UUID.randomUUID()}.db"
        suspend fun usarBase(operacion: suspend (InventarioDao) -> Unit) {
            val local = Room.databaseBuilder(contexto, BaseDeDatosKaiju::class.java, nombre).build()
            try {
                operacion(local.inventarioDao())
            } finally {
                local.close()
            }
        }
        try {
            usarBase { inventario ->
                inventario.insertarProductos(listOf(DatosDePrueba.productos.first()))
                assertTrue(inventario.registrarMovimiento(movimiento("persistente", 3), 12, 15))
            }
            usarBase { inventario ->
                assertEquals(15, inventario.productos().first().single().stockActual)
                assertEquals(movimiento("persistente", 3), inventario.movimientos().first().single())
            }
        } finally {
            contexto.deleteDatabase(nombre)
        }
    }
}

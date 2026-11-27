package cl.academico.kaiju.repository

import cl.academico.kaiju.database.InventarioDao
import cl.academico.kaiju.model.Movimiento
import cl.academico.kaiju.model.Producto
import kotlinx.coroutines.flow.Flow

/**
 * El único punto que conoce al DAO (Guía 10 sección 3). No valida: el ViewModel revisa las reglas RN
 * antes de llamar aquí. Si mañana cambia la fuente de datos, solo se toca esta clase.
 */
class InventarioRepository(private val dao: InventarioDao) {

    val productos: Flow<List<Producto>> = dao.productos()

    /** Movimientos en el orden en que se registraron. */
    val movimientos: Flow<List<Movimiento>> = dao.movimientos()

    suspend fun agregarProducto(producto: Producto) = dao.insertarProductos(listOf(producto))

    /** Actualiza los datos editables del formulario. No modifica código ni stockActual. */
    suspend fun actualizarDatosProducto(producto: Producto) = with(producto) {
        dao.actualizarDatos(codigo, nombre, descripcion, categoria, tipo, precio, stockMinimo, detalle)
    }

    /**
     * Guarda el movimiento y el stock resultante en una sola operación (Guía 10 sección 4).
     * Devuelve `false` sin guardar nada si el stock ya no es [stockAnterior], es decir,
     * si cambió después de que el ViewModel validó el movimiento.
     */
    suspend fun registrarMovimiento(movimiento: Movimiento, stockAnterior: Int, stockResultante: Int): Boolean =
        dao.registrarMovimiento(movimiento, stockAnterior, stockResultante)
}

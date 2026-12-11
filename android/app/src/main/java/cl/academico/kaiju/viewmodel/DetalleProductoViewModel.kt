package cl.academico.kaiju.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.academico.kaiju.domain.ReglasInventario
import cl.academico.kaiju.model.Movimiento
import cl.academico.kaiju.model.Producto
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.repository.InventarioRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * PantallaDetalleProducto (RF-04): el producto elegido por [codigo], su historial de movimientos
 * y si la persona puede editarlo. Solo lee: crear o editar es del formulario y registrar movimientos, de Movimiento.
 * Se crea una vez por producto abierto (el código viaja en la ruta `detalle/{codigo}`).
 */
class DetalleProductoViewModel(
    repository: InventarioRepository,
    val codigo: String,
) : ViewModel() {

    /** `null` mientras carga o si el código ya no existe: la pantalla muestra el aviso correspondiente. */
    val producto: StateFlow<Producto?> = repository.productos
        .map { lista -> lista.find { it.codigo == codigo } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** RF-04: historial del producto, del más reciente al más antiguo. */
    val historial: StateFlow<List<Movimiento>> = repository.movimientos
        .map { lista ->
            // Invertir primero deja delante al último registrado cuando dos fechas coinciden.
            lista.filter { it.codigoProducto == codigo }.asReversed().sortedByDescending { it.fecha }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** RN-06: el stock se pinta en rojo cuando el producto está en alerta. */
    val enAlerta: StateFlow<Boolean> = producto
        .map { actual -> actual?.let(ReglasInventario::estaEnAlerta) ?: false }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** RF-05: el botón Editar solo aparece para el administrador. */
    fun puedeEditar(rol: Rol?): Boolean = ReglasInventario.puedeGestionarProductos(rol)
}

package cl.academico.kaiju.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.academico.kaiju.domain.ReglasInventario
import cl.academico.kaiju.model.Producto
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.repository.InventarioRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * PantallaAlertas (RF-09): expone únicamente los productos en estado crítico
 * (`stockActual <= stockMinimo`, RN-06) y decide quién puede ver la pantalla.
 */
class AlertasViewModel(repository: InventarioRepository) : ViewModel() {

    val alertas: StateFlow<List<Producto>> = repository.productos
        .map { lista -> lista.filter(ReglasInventario::estaEnAlerta) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** RF-09: solo el administrador y el encargado de inventario ven las alertas. */
    fun puedeVerAlertas(rol: Rol?): Boolean = ReglasInventario.puedeVerAlertas(rol)
}

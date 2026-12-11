package cl.academico.kaiju.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.academico.kaiju.domain.ReglasInventario
import cl.academico.kaiju.model.Producto
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.repository.InventarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Búsqueda y filtro del catálogo (RF-03). */
data class FiltroCatalogo(val texto: String = "", val categoria: String? = null)

/**
 * PantallaCatalogo (RF-02 y RF-03): listado, búsqueda por nombre o código, filtro por categoría,
 * conteo de productos en alerta para el encabezado y permiso para crear productos.
 * No valida ni guarda nada: solo lee del repositorio.
 */
class CatalogoViewModel(repository: InventarioRepository) : ViewModel() {

    val productos: StateFlow<List<Producto>> =
        repository.productos.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categorias: StateFlow<List<String>> = productos
        .map { lista -> ReglasInventario.categorias(lista) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReglasInventario.categoriasBase)

    private val _filtro = MutableStateFlow(FiltroCatalogo())
    val filtro: StateFlow<FiltroCatalogo> = _filtro.asStateFlow()

    /** RF-02 y RF-03: productos que cumplen la búsqueda y la categoría elegida. */
    val catalogo: StateFlow<List<Producto>> = combine(productos, _filtro) { lista, filtro ->
        lista.filter { coincide(it, filtro) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Productos en alerta (RN-06) para el encabezado del catálogo. */
    val enAlerta: StateFlow<Int> = productos
        .map { lista -> ReglasInventario.contarEnAlerta(lista) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun estaEnAlerta(producto: Producto): Boolean = ReglasInventario.estaEnAlerta(producto)

    /** RF-05: el botón "Nuevo producto" solo aparece para el administrador. */
    fun puedeCrear(rol: Rol?): Boolean = ReglasInventario.puedeGestionarProductos(rol)

    fun actualizarBusqueda(texto: String) = _filtro.update { it.copy(texto = texto) }

    /** `null` muestra todas las categorías. */
    fun filtrarPorCategoria(categoria: String?) = _filtro.update { it.copy(categoria = categoria) }

    // Decisión técnica: coincidencia parcial y sin distinguir mayúsculas, en nombre o código.
    private fun coincide(producto: Producto, filtro: FiltroCatalogo): Boolean {
        val texto = filtro.texto.trim()
        val porTexto = texto.isEmpty() ||
            producto.nombre.contains(texto, ignoreCase = true) ||
            producto.codigo.contains(texto, ignoreCase = true)
        return porTexto && (filtro.categoria == null || producto.categoria == filtro.categoria)
    }
}

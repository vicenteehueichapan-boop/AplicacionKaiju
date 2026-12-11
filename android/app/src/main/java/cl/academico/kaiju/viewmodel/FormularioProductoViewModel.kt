package cl.academico.kaiju.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.academico.kaiju.domain.ReglasInventario
import cl.academico.kaiju.model.FormularioProductoErrores
import cl.academico.kaiju.model.FormularioProductoEstado
import cl.academico.kaiju.model.Producto
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.repository.InventarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * PantallaFormularioProducto (RF-05): crear y editar productos.
 * Mantiene el [FormularioProductoEstado], valida RN-02 (precio mayor que cero y mínimo mayor o igual a cero)
 * y RN-03 (código obligatorio y único) antes de llamar al repositorio, y emite la [Confirmacion] al guardar.
 * El producto nace con 0 unidades: las existencias entran con un movimiento (RN-05, ver README).
 */
class FormularioProductoViewModel(private val repository: InventarioRepository) : ViewModel() {

    private val productos: StateFlow<List<Producto>> =
        repository.productos.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categorias: StateFlow<List<String>> = productos
        .map { lista -> ReglasInventario.categorias(lista) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReglasInventario.categoriasBase)

    private val _formulario = MutableStateFlow(FormularioProductoEstado())
    val formulario: StateFlow<FormularioProductoEstado> = _formulario.asStateFlow()

    // Mensaje breve que la pantalla muestra en un Snackbar después de guardar.
    private val _confirmacion = MutableStateFlow<Confirmacion?>(null)
    val confirmacion: StateFlow<Confirmacion?> = _confirmacion.asStateFlow()

    // Entrada del NavHost que ya preparó el formulario: rotar el teléfono no debe borrar lo escrito.
    private var entradaAbierta: String? = null

    /** RF-05: solo el administrador crea y edita productos. */
    fun puedeGestionar(rol: Rol?): Boolean = ReglasInventario.puedeGestionarProductos(rol)

    /**
     * La pantalla lo llama al abrirse. Una entrada nueva del NavHost parte con el formulario limpio
     * (`codigoEditar == null`) o cargado con el producto a editar; la misma entrada (rotación) no se toca.
     */
    fun abrir(entrada: String, codigoEditar: String?) {
        if (entrada == entradaAbierta) return
        entradaAbierta = entrada
        if (codigoEditar == null) nuevoFormulario() else editarProducto(codigoEditar)
    }

    fun nuevoFormulario() {
        _formulario.value = FormularioProductoEstado()
    }

    fun editarProducto(codigo: String) {
        val producto = productos.value.find { it.codigo == codigo } ?: return
        _formulario.value = FormularioProductoEstado(
            codigoEditado = producto.codigo, codigo = producto.codigo, nombre = producto.nombre,
            descripcion = producto.descripcion, categoria = producto.categoria, tipo = producto.tipo,
            precio = producto.precio.toString(), stockMinimo = producto.stockMinimo.toString(),
            detalle = producto.detalle.orEmpty(),
        )
    }

    // Cada campo llama a una función: la pantalla avisa y el ViewModel decide (Guía 09).
    fun actualizarCodigo(valor: String) = _formulario.update {
        if (it.esEdicion) it else it.copy(codigo = valor, errores = it.errores.copy(codigo = null), mensaje = null)
    }
    fun actualizarNombre(valor: String) =
        _formulario.update { it.copy(nombre = valor, errores = it.errores.copy(nombre = null), mensaje = null) }
    fun seleccionarCategoria(valor: String) =
        _formulario.update { it.copy(categoria = valor, errores = it.errores.copy(categoria = null), mensaje = null) }
    fun actualizarPrecio(valor: String) =
        _formulario.update { it.copy(precio = valor, errores = it.errores.copy(precio = null), mensaje = null) }
    fun actualizarStockMinimo(valor: String) =
        _formulario.update { it.copy(stockMinimo = valor, errores = it.errores.copy(stockMinimo = null), mensaje = null) }
    fun actualizarDescripcion(valor: String) = _formulario.update { it.copy(descripcion = valor, mensaje = null) }
    fun actualizarTipo(valor: String) = _formulario.update { it.copy(tipo = valor, mensaje = null) }
    fun actualizarDetalle(valor: String) = _formulario.update { it.copy(detalle = valor, mensaje = null) }

    /** Guía 10 sección 5, RN-02 y RN-03. */
    fun validarProducto(estado: FormularioProductoEstado): FormularioProductoErrores {
        val codigo = estado.codigo.trim()
        val precio = estado.precio.trim().toIntOrNull()
        val minimo = estado.stockMinimo.trim().toIntOrNull()
        return FormularioProductoErrores(
            codigo = when {
                codigo.isEmpty() -> "Escribe el código."
                !estado.esEdicion && productos.value.any { it.codigo == codigo } -> "Este código ya existe."
                else -> null
            },
            nombre = if (estado.nombre.trim().length < 3) "Escribe al menos 3 caracteres." else null,
            categoria = if (estado.categoria !in categorias.value) "Elige una categoría." else null,
            precio = if (precio == null || precio <= 0) "Ingresa un entero mayor que cero." else null,
            stockMinimo = if (minimo == null || minimo < 0) "Ingresa un entero mayor o igual a cero." else null,
        )
    }

    /** Devuelve `true` si el producto quedó guardado. */
    fun guardarProducto(rol: Rol?): Boolean {
        val estado = _formulario.value
        if (!puedeGestionar(rol)) {
            _formulario.update { it.copy(mensaje = "Solo el administrador puede crear o editar productos.") }
            return false
        }
        val errores = validarProducto(estado)
        _formulario.update { it.copy(errores = errores, mensaje = null) }
        if (errores.hayErrores) return false

        val datos = Producto(
            codigo = estado.codigo.trim(), nombre = estado.nombre.trim(), descripcion = estado.descripcion.trim(),
            categoria = estado.categoria, tipo = estado.tipo.trim(), precio = estado.precio.trim().toInt(),
            stockActual = 0, stockMinimo = estado.stockMinimo.trim().toInt(), detalle = estado.detalle.trim().ifBlank { null },
        )
        if (estado.esEdicion) {
            viewModelScope.launch { repository.actualizarDatosProducto(datos) }
            _confirmacion.value = Confirmacion("Producto actualizado.")
        } else {
            // Como en SAP u Odoo, la ficha nace sin unidades: las existencias entran con un movimiento
            // (Entrada), así cada unidad queda trazada (RN-05).
            viewModelScope.launch { repository.agregarProducto(datos) }
            _confirmacion.value = Confirmacion("Producto creado con 0 unidades.", codigoParaEntrada = datos.codigo)
        }
        nuevoFormulario()
        return true
    }

    fun confirmacionMostrada() {
        _confirmacion.value = null
    }
}

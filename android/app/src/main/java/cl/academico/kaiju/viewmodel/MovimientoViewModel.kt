package cl.academico.kaiju.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.academico.kaiju.domain.ReglasInventario
import cl.academico.kaiju.model.AjustePendiente
import cl.academico.kaiju.model.FormularioMovimientoErrores
import cl.academico.kaiju.model.FormularioMovimientoEstado
import cl.academico.kaiju.model.Movimiento
import cl.academico.kaiju.model.Producto
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.model.TipoMovimiento
import cl.academico.kaiju.model.Usuario
import cl.academico.kaiju.repository.InventarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * PantallaMovimiento (RF-06, RF-07 y RF-08): registra entradas, salidas y ajustes por conteo físico.
 * Valida RN-01 (el stock nunca baja de cero) y RN-04 (todo ajuste lleva motivo) antes de llamar al
 * repositorio, pide confirmación antes de aplicar un ajuste ([FormularioMovimientoEstado.ajustePendiente]),
 * procesa el código leído por el lector y avisa cuando un producto entra en stock bajo (RN-06).
 * Stock inicial y ajuste: el producto nace con 0 unidades y el ajuste fija la cantidad contada (ver README).
 */
class MovimientoViewModel(
    private val repository: InventarioRepository,
    private val reloj: () -> Long = System::currentTimeMillis,
    private val nuevoId: () -> String = { UUID.randomUUID().toString() },
) : ViewModel() {

    val productos: StateFlow<List<Producto>> =
        repository.productos.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _formulario = MutableStateFlow(FormularioMovimientoEstado())
    val formulario: StateFlow<FormularioMovimientoEstado> = _formulario.asStateFlow()

    // Mensaje breve que la pantalla muestra en un Snackbar después de guardar.
    private val _confirmacion = MutableStateFlow<Confirmacion?>(null)
    val confirmacion: StateFlow<Confirmacion?> = _confirmacion.asStateFlow()

    // Producto que acaba de quedar en alerta; la interfaz decide si puede notificarlo.
    private val _avisoStockBajo = MutableStateFlow<Producto?>(null)
    val avisoStockBajo: StateFlow<Producto?> = _avisoStockBajo.asStateFlow()

    // Entrada del NavHost y usuario con los que se abrió el formulario por última vez.
    private var entradaAbierta: String? = null
    private var usuarioAbierto: String? = null

    fun estaEnAlerta(producto: Producto): Boolean = ReglasInventario.estaEnAlerta(producto)

    fun tiposPermitidos(rol: Rol?): List<TipoMovimiento> = ReglasInventario.tiposPermitidos(rol)

    private fun producto(codigo: String?): Producto? = productos.value.find { it.codigo == codigo }

    /**
     * La pantalla lo llama al abrirse. Si cambió la persona con sesión (o se cerró la sesión) el formulario
     * parte limpio. Una entrada nueva con producto (desde el detalle o desde el aviso "Registrar entrada")
     * lo deja preparado. Una entrada nueva sin producto (la pestaña del menú) o la misma entrada
     * tras rotar el teléfono conservan lo que ya estaba escrito.
     */
    fun abrir(entrada: String, usuarioId: String?, codigoProducto: String? = null, tipo: TipoMovimiento? = null) {
        val cambioUsuario = usuarioId != usuarioAbierto
        val entradaNueva = entrada != entradaAbierta
        usuarioAbierto = usuarioId
        entradaAbierta = entrada
        if (cambioUsuario) {
            _confirmacion.value = null
            _avisoStockBajo.value = null
        }
        if (entradaNueva && codigoProducto != null) nuevoMovimiento(codigoProducto, tipo)
        else if (cambioUsuario) nuevoMovimiento()
    }

    /** Abre el formulario, con el producto (y el tipo) ya elegidos si se viene desde otra pantalla. */
    fun nuevoMovimiento(codigoProducto: String? = null, tipo: TipoMovimiento? = null) {
        _formulario.value = FormularioMovimientoEstado(codigoProducto = codigoProducto, tipo = tipo)
    }

    fun seleccionarProducto(codigo: String) = _formulario.update {
        it.copy(codigoProducto = codigo, errores = it.errores.copy(producto = null, cantidad = null), mensaje = null)
    }
    fun seleccionarTipo(tipo: TipoMovimiento) = _formulario.update {
        it.copy(tipo = tipo, errores = it.errores.copy(tipo = null, cantidad = null, motivo = null), mensaje = null)
    }
    fun actualizarCantidad(valor: String) = _formulario.update {
        it.copy(cantidad = valor, errores = it.errores.copy(cantidad = null), mensaje = null)
    }
    fun actualizarMotivo(valor: String) = _formulario.update {
        it.copy(motivo = valor, errores = it.errores.copy(motivo = null), mensaje = null)
    }

    /** Resultado del lector de códigos: el ViewModel busca el producto y valida (Guía 11 sección 4). */
    fun codigoLeido(codigo: String) {
        val limpio = codigo.trim()
        if (producto(limpio) != null) seleccionarProducto(limpio)
        else _formulario.update {
            it.copy(errores = it.errores.copy(producto = "No hay un producto con el código $limpio."))
        }
    }

    /** Alternativa cuando el lector no puede usarse: elegir el producto de la lista. */
    fun lectorNoDisponible() = _formulario.update {
        it.copy(mensaje = "No se pudo usar el lector de códigos. Elige el producto de la lista.")
    }

    /** Guía 10 sección 5, RN-01 y RN-04. */
    fun validarMovimiento(estado: FormularioMovimientoEstado, rol: Rol?): FormularioMovimientoErrores {
        val producto = producto(estado.codigoProducto)
        val cantidad = estado.cantidad.trim().toIntOrNull()
        return FormularioMovimientoErrores(
            producto = if (producto == null) "Elige un producto." else null,
            tipo = when {
                estado.tipo == null -> "Elige el tipo de movimiento."
                estado.tipo !in tiposPermitidos(rol) -> "Tu perfil no puede registrar este tipo de movimiento."
                else -> null
            },
            cantidad = when {
                // Ajuste por conteo físico: se ingresa lo contado; 0 es válido (producto agotado).
                estado.tipo == TipoMovimiento.AJUSTE -> when {
                    cantidad == null || cantidad < 0 -> "Ingresa la cantidad contada: un entero, 0 o más."
                    producto != null && cantidad == producto.stockActual ->
                        "Coincide con lo disponible (${producto.stockActual}): no hay diferencia que ajustar."
                    else -> null
                }
                cantidad == null || cantidad <= 0 -> "Ingresa un entero mayor que cero."
                estado.tipo?.esSalida == true && producto != null && cantidad > producto.stockActual ->
                    "La salida supera lo disponible (${producto.stockActual})."
                // Un Int suma hasta 2.147.483.647: más allá, el stock daría la vuelta y quedaría negativo (RN-01).
                estado.tipo == TipoMovimiento.ENTRADA && producto != null && producto.stockActual.toLong() + cantidad > Int.MAX_VALUE ->
                    "La cantidad es demasiado grande."
                else -> null
            },
            motivo = if (estado.tipo == TipoMovimiento.AJUSTE && estado.motivo.isBlank()) "Indica el motivo del ajuste." else null,
        )
    }

    /**
     * Registra el movimiento de [usuario] y actualiza el stock en la misma operación (Guía 10 sección 4).
     * Una entrada o salida se guarda de inmediato y devuelve `true`. Un ajuste válido no se guarda
     * todavía: queda en [FormularioMovimientoEstado.ajustePendiente] para que la persona confirme el cambio.
     */
    fun registrarMovimiento(usuario: Usuario?): Boolean {
        val estado = _formulario.value
        val errores = validarMovimiento(estado, usuario?.rol)
        _formulario.update { it.copy(errores = errores, mensaje = null) }
        if (errores.hayErrores || usuario == null) return false

        val tipo = estado.tipo ?: return false
        val producto = producto(estado.codigoProducto) ?: return false
        val cantidad = estado.cantidad.trim().toInt()
        if (tipo == TipoMovimiento.AJUSTE) {
            // Como en un conteo físico de Odoo: primero se muestra el cambio y se pide confirmación.
            _formulario.update {
                it.copy(ajustePendiente = AjustePendiente(producto, contado = cantidad, motivo = estado.motivo.trim()))
            }
            return false
        }
        val stockResultante = if (tipo == TipoMovimiento.ENTRADA) producto.stockActual + cantidad else producto.stockActual - cantidad
        guardar(producto, tipo, cantidad, estado.motivo.trim().ifBlank { null }, stockResultante, usuario)
        return true
    }

    /** RF-08: aplica el ajuste confirmado. El stock pasa a ser lo contado y se guarda la diferencia (RN-05). */
    fun confirmarAjuste(usuario: Usuario?): Boolean {
        val pendiente = _formulario.value.ajustePendiente ?: return false
        if (usuario == null || TipoMovimiento.AJUSTE !in tiposPermitidos(usuario.rol)) return false
        guardar(pendiente.producto, TipoMovimiento.AJUSTE, pendiente.diferencia, pendiente.motivo, pendiente.contado, usuario)
        return true
    }

    fun cancelarAjuste() = _formulario.update { it.copy(ajustePendiente = null) }

    private fun guardar(producto: Producto, tipo: TipoMovimiento, cantidad: Int, motivo: String?, stockResultante: Int, usuario: Usuario) {
        val movimiento = Movimiento(
            id = nuevoId(), codigoProducto = producto.codigo, tipo = tipo, cantidad = cantidad,
            motivo = motivo, fecha = reloj(), usuario = usuario,
        )
        // Se conservan producto y tipo para registrar el siguiente movimiento más rápido.
        _formulario.value = FormularioMovimientoEstado(codigoProducto = producto.codigo, tipo = tipo)
        viewModelScope.launch {
            if (repository.registrarMovimiento(movimiento, producto.stockActual, stockResultante)) {
                val texto = if (tipo == TipoMovimiento.AJUSTE) "Ajuste registrado" else "Movimiento registrado"
                _confirmacion.value = Confirmacion("$texto. Disponible: $stockResultante.")
                val actualizado = producto.copy(stockActual = stockResultante)
                if (ReglasInventario.entraEnAlerta(producto, actualizado)) _avisoStockBajo.value = actualizado
            } else {
                _formulario.update { it.copy(mensaje = "El stock cambió mientras registrabas. Revisa y vuelve a intentar.") }
            }
        }
    }

    fun confirmacionMostrada() {
        _confirmacion.value = null
    }

    fun avisoAtendido() {
        _avisoStockBajo.value = null
    }
}

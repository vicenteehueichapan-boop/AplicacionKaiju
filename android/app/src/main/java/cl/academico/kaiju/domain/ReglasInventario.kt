package cl.academico.kaiju.domain

import cl.academico.kaiju.model.Producto
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.model.TipoMovimiento

/**
 * Reglas puras de inventario que comparten varias pantallas (Guía 10 sección 1).
 * Viven aquí, y no en un ViewModel, para no duplicarlas: cada ViewModel solo guarda el estado
 * y los eventos de su propia pantalla, y consulta estas reglas cuando las necesita.
 * No depende de Android, de Room ni de coroutines, así que se prueba con una prueba JVM simple.
 */
object ReglasInventario {

    /** Categorías que siempre se ofrecen, aunque todavía no exista un producto en ellas. */
    val categoriasBase: List<String> = listOf("Papelería", "Embalaje", "Herramientas")

    /** Categorías base más las que ya usan los productos guardados, sin repetir. */
    fun categorias(productos: List<Producto>): List<String> =
        (categoriasBase + productos.map(Producto::categoria)).distinct()

    /** RN-06: alerta cuando lo disponible es igual o menor al mínimo. */
    fun estaEnAlerta(producto: Producto): Boolean = producto.stockActual <= producto.stockMinimo

    /** Cantidad de productos en alerta (encabezado del catálogo y resumen del calendario de reposición). */
    fun contarEnAlerta(productos: List<Producto>): Int = productos.count(::estaEnAlerta)

    /** RN-06: un movimiento hace "entrar" en alerta a un producto si antes no lo estaba y ahora sí. */
    fun entraEnAlerta(antes: Producto, despues: Producto): Boolean = !estaEnAlerta(antes) && estaEnAlerta(despues)

    /** RF-05: solo el administrador crea y edita productos. */
    fun puedeGestionarProductos(rol: Rol?): Boolean = rol == Rol.ADMINISTRADOR

    /** RF-09: alertas (y calendario de reposición) para encargado de inventario y administrador. */
    fun puedeVerAlertas(rol: Rol?): Boolean = rol == Rol.ADMINISTRADOR || rol == Rol.ENCARGADO_INVENTARIO

    /**
     * Tipos que la tabla de Guía 10 sección 1 asigna a cada perfil: entrada (RF-06) y ajuste (RF-08)
     * para inventario y administrador; salida por venta para el vendedor y salidas para
     * inventario (RF-07). El administrador no figura en RF-07, por eso no registra salidas.
     */
    fun tiposPermitidos(rol: Rol?): List<TipoMovimiento> = when (rol) {
        Rol.ADMINISTRADOR -> listOf(TipoMovimiento.ENTRADA, TipoMovimiento.AJUSTE)
        Rol.VENDEDOR -> listOf(TipoMovimiento.SALIDA_VENTA)
        Rol.ENCARGADO_INVENTARIO -> TipoMovimiento.entries
        null -> emptyList()
    }
}

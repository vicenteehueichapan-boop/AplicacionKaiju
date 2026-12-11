package cl.academico.kaiju.navigation

import android.net.Uri
import cl.academico.kaiju.model.TipoMovimiento

/**
 * Destinos de la app. [ruta] es el patrón registrado en el NavHost; [inicio] es la dirección con la que se
 * navega sin argumentos (la pestaña del menú). Formulario y Movimiento reciben argumentos opcionales:
 * así cada pantalla sabe con qué abrirse sin que otro ViewModel tenga que prepararla.
 */
sealed class Rutas(val ruta: String) {
    open val inicio: String get() = ruta

    data object Login : Rutas("login")
    data object Catalogo : Rutas("catalogo")
    data object Detalle : Rutas("detalle/{codigo}") {
        fun crear(codigo: String) = "detalle/${Uri.encode(codigo)}"
    }
    /** Sin código crea un producto; con código edita ese producto. */
    data object Formulario : Rutas("formulario?codigo={codigo}") {
        override val inicio = "formulario"
        fun crear(codigo: String? = null) = if (codigo == null) inicio else "$inicio?codigo=${Uri.encode(codigo)}"
    }
    /** Con código (y tipo) abre el formulario con el producto ya elegido; sin argumentos conserva lo escrito. */
    data object Movimiento : Rutas("movimiento?codigo={codigo}&tipo={tipo}") {
        override val inicio = "movimiento"
        fun crear(codigo: String? = null, tipo: TipoMovimiento? = null): String {
            val argumentos = listOfNotNull(
                codigo?.let { "codigo=${Uri.encode(it)}" },
                tipo?.let { "tipo=${it.name}" },
            )
            return if (argumentos.isEmpty()) inicio else "$inicio?${argumentos.joinToString("&")}"
        }
    }
    data object Alertas : Rutas("alertas")
    data object Feriados : Rutas("feriados")
    data object Usuarios : Rutas("usuarios")
}

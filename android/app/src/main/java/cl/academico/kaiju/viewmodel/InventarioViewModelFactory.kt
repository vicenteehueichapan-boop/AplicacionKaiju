package cl.academico.kaiju.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import cl.academico.kaiju.database.BaseDeDatosKaiju
import cl.academico.kaiju.domain.ReglasInventario
import cl.academico.kaiju.repository.InventarioRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Fábrica única de los ViewModels de inventario: según `modelClass` entrega el ViewModel de la pantalla
 * (Catálogo, Formulario, Movimiento o Alertas), todos con el mismo [InventarioRepository].
 * Es la única pieza que necesita el Context; así los ViewModels siguen siendo Kotlin puro y se
 * prueban con un DAO falso, sin emulador.
 *
 * Detalle (necesita el código del producto de la ruta), Login, Feriados y Usuarios se crean en el NavHost con
 * `viewModel { ... }`, porque dependen de datos que solo existen al navegar o de otros módulos.
 */
class InventarioViewModelFactory(
    val repositorio: InventarioRepository,
    private val reloj: () -> Long = System::currentTimeMillis,
    private val nuevoId: () -> String = { java.util.UUID.randomUUID().toString() },
) : ViewModelProvider.Factory {

    constructor(context: Context) : this(InventarioRepository(BaseDeDatosKaiju.obtenerInstancia(context).inventarioDao()))

    /** Cantidad de productos en alerta, para el resumen del calendario de reposición (RF-11). */
    fun conteoEnAlerta(): Flow<Int> = repositorio.productos.map { lista -> ReglasInventario.contarEnAlerta(lista) }

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(CatalogoViewModel::class.java) -> CatalogoViewModel(repositorio)
        modelClass.isAssignableFrom(FormularioProductoViewModel::class.java) -> FormularioProductoViewModel(repositorio)
        modelClass.isAssignableFrom(MovimientoViewModel::class.java) -> MovimientoViewModel(repositorio, reloj, nuevoId)
        modelClass.isAssignableFrom(AlertasViewModel::class.java) -> AlertasViewModel(repositorio)
        else -> throw IllegalArgumentException("ViewModel no registrado en la fábrica: ${modelClass.name}")
    } as T
}

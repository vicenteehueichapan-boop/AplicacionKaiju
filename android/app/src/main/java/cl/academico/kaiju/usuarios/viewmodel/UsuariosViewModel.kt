package cl.academico.kaiju.usuarios.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.usuarios.data.CuentaKaiju
import cl.academico.kaiju.usuarios.data.ErrorUsuarios
import cl.academico.kaiju.usuarios.data.FormularioCuenta
import cl.academico.kaiju.usuarios.data.SesionKaiju
import cl.academico.kaiju.usuarios.data.UsuariosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GestionUsuariosEstado(
    val cuentas: List<CuentaKaiju> = emptyList(),
    val formulario: FormularioCuenta? = null,
    val porEliminar: CuentaKaiju? = null,
    val cargando: Boolean = false,
    val cargado: Boolean = false,
    val error: String? = null,
    val campos: Map<String, String> = emptyMap(),
    val mensaje: String? = null,
)

class UsuariosViewModel(
    private val repositorio: UsuariosRepository,
    private val sesion: SesionKaiju,
    private val invalidar: (String) -> Unit,
) : ViewModel() {
    private val _estado = MutableStateFlow(GestionUsuariosEstado())
    val estado = _estado.asStateFlow()

    init { cargar() }

    fun cargar() = ejecutar {
        val cuentas = repositorio.listar(sesion.token)
        _estado.update { it.copy(cuentas = cuentas, cargado = true) }
    }

    fun nuevo() = actualizar(FormularioCuenta())

    fun editar(cuenta: CuentaKaiju) = actualizar(
        FormularioCuenta(cuenta.id, cuenta.nombre, cuenta.apellidos, cuenta.correo, cuenta.rol)
    )

    fun actualizar(formulario: FormularioCuenta?) {
        if (_estado.value.cargando) return
        _estado.update { it.copy(formulario = formulario, campos = emptyMap(), error = null, mensaje = null) }
    }

    fun guardar() {
        val formulario = _estado.value.formulario ?: return
        ejecutar {
            val cuenta = repositorio.guardar(sesion.token, formulario)
            if (cuenta.id == sesion.cuenta.id && formulario.contrasena.isNotEmpty()) invalidar(sesion.token)
            _estado.update { actual ->
                val cuentas = (actual.cuentas.filterNot { it.id == cuenta.id } + cuenta)
                    .sortedWith(compareBy({ it.nombre }, { it.apellidos }, { it.id }))
                actual.copy(cuentas = cuentas, formulario = null,
                    mensaje = if (formulario.id == null) "Usuario creado." else "Usuario actualizado.")
            }
        }
    }

    fun solicitarEliminar(cuenta: CuentaKaiju?) {
        if (_estado.value.cargando) return
        _estado.update { it.copy(porEliminar = cuenta, error = null, mensaje = null) }
    }

    fun confirmarEliminar() {
        val cuenta = _estado.value.porEliminar ?: return
        ejecutar {
            repositorio.eliminar(sesion.token, cuenta.id)
            _estado.update { actual -> actual.copy(
                cuentas = actual.cuentas.filterNot { it.id == cuenta.id }, porEliminar = null,
                mensaje = "Usuario eliminado.",
            ) }
        }
    }

    private fun ejecutar(operacion: suspend () -> Unit) {
        if (_estado.value.cargando || sesion.cuenta.rol != Rol.ADMINISTRADOR) return
        _estado.update { it.copy(cargando = true, error = null, campos = emptyMap(), mensaje = null) }
        viewModelScope.launch {
            try {
                operacion()
            } catch (error: ErrorUsuarios) {
                if (error.sesionInvalida) invalidar(sesion.token)
                _estado.update { it.copy(error = error.message, campos = error.campos) }
            } finally {
                _estado.update { it.copy(cargando = false) }
            }
        }
    }
}

package cl.academico.kaiju.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.academico.kaiju.usuarios.data.ErrorUsuarios
import cl.academico.kaiju.usuarios.data.SesionKaiju
import cl.academico.kaiju.usuarios.data.UsuariosRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SesionEstado(
    val sesion: SesionKaiju? = null,
    val cargando: Boolean = false,
    val error: String? = null,
)

/** PantallaLogin (RF-01): sesión en memoria, expiración según la vigencia del token y errores de red. */
class LoginViewModel(private val repositorio: UsuariosRepository) : ViewModel() {
    private val _estado = MutableStateFlow(SesionEstado())
    val estado = _estado.asStateFlow()
    private var expiracion: Job? = null

    fun ingresar(correo: String, contrasena: String) {
        if (_estado.value.cargando || _estado.value.sesion != null) return
        if (correo.isBlank() || contrasena.isEmpty()) {
            _estado.update { it.copy(error = "Ingresa tu correo y contraseña.") }
            return
        }
        _estado.value = SesionEstado(cargando = true)
        viewModelScope.launch {
            try {
                val sesion = repositorio.ingresar(correo, contrasena)
                _estado.value = SesionEstado(sesion = sesion)
                expiracion = viewModelScope.launch {
                    delay(sesion.vigenciaSegundos * 1_000)
                    invalidar(sesion.token)
                }
            } catch (error: ErrorUsuarios) {
                _estado.value = SesionEstado(error = error.message)
            }
        }
    }

    fun cerrarSesion() {
        val sesion = _estado.value.sesion ?: return
        expiracion?.cancel()
        _estado.value = SesionEstado(cargando = true)
        viewModelScope.launch {
            try {
                repositorio.salir(sesion.token)
                _estado.value = SesionEstado()
            } catch (error: ErrorUsuarios) {
                _estado.value = SesionEstado(
                    error = if (error.sesionInvalida) null else "Sesión cerrada en este dispositivo. ${error.message}"
                )
            }
        }
    }

    fun invalidar(token: String) {
        if (_estado.value.sesion?.token != token) return
        expiracion?.cancel()
        _estado.value = SesionEstado(error = "Tu sesión ya no está vigente. Vuelve a ingresar.")
    }
}

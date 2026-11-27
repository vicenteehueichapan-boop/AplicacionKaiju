package cl.academico.kaiju.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.academico.kaiju.ui.components.CampoFormulario
import cl.academico.kaiju.ui.components.MensajeError
import cl.academico.kaiju.ui.theme.ColoresKaiju
import cl.academico.kaiju.viewmodel.SesionEstado

@Composable
fun PantallaLogin(estado: SesionEstado, ingresar: (String, String) -> Unit) {
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    val foco = LocalFocusManager.current

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        Column(
            Modifier.fillMaxWidth().background(ColoresKaiju.degradadoMarca).padding(horizontal = 24.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("KAIJU", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text("Inventario y trazabilidad", style = MaterialTheme.typography.titleMedium)
        }
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Iniciar sesión", style = MaterialTheme.typography.titleLarge)
            CampoFormulario(correo, "Correo", Icons.Default.Email, null, { correo = it },
                habilitado = !estado.cargando, tipoTeclado = KeyboardType.Email)
            CampoFormulario(contrasena, "Contraseña", Icons.Default.Lock, null, { contrasena = it },
                habilitado = !estado.cargando, tipoTeclado = KeyboardType.Password)
            estado.error?.let { MensajeError(it) }
            Button(
                onClick = { foco.clearFocus(); ingresar(correo, contrasena) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = !estado.cargando,
            ) {
                Text(if (estado.cargando) "Conectando…" else "Ingresar")
            }
        }
    }
}

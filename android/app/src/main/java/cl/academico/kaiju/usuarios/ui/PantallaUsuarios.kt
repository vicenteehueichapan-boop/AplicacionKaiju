package cl.academico.kaiju.usuarios.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.ui.components.CampoFormulario
import cl.academico.kaiju.ui.components.EstadoVacio
import cl.academico.kaiju.ui.components.MensajeError
import cl.academico.kaiju.ui.components.SelectorFormulario
import cl.academico.kaiju.ui.components.etiqueta
import cl.academico.kaiju.usuarios.data.FormularioCuenta
import cl.academico.kaiju.usuarios.viewmodel.GestionUsuariosEstado
import cl.academico.kaiju.usuarios.viewmodel.UsuariosViewModel

@Composable
fun PantallaUsuarios(idActivo: String, usuarios: UsuariosViewModel, volver: () -> Unit) {
    val estado by usuarios.estado.collectAsStateWithLifecycle()
    val formulario = estado.formulario
    if (formulario != null) {
        EditorUsuario(formulario, idActivo, estado, usuarios::actualizar, usuarios::guardar)
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Gestión de usuarios", style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = volver) { Text("Volver") }
                Button(onClick = usuarios::nuevo, enabled = estado.cargado && !estado.cargando) { Text("Nuevo usuario") }
                TextButton(onClick = usuarios::cargar, enabled = !estado.cargando) { Text("Actualizar") }
            }
            if (estado.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
            estado.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            if (estado.porEliminar == null) estado.error?.let { MensajeError(it) }
            if (estado.cargado && estado.cuentas.isEmpty()) EstadoVacio(Icons.Default.Person, "No hay usuarios registrados.")
        }
        items(estado.cuentas, key = { it.id }) { cuenta ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(cuenta.usuario.nombre, style = MaterialTheme.typography.titleMedium)
                        Text(cuenta.correo, style = MaterialTheme.typography.bodyMedium)
                        Text(cuenta.rol.etiqueta(), style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = { usuarios.editar(cuenta) }, enabled = !estado.cargando) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar ${cuenta.correo}")
                    }
                    if (cuenta.id != idActivo) {
                        IconButton(onClick = { usuarios.solicitarEliminar(cuenta) }, enabled = !estado.cargando) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar ${cuenta.correo}")
                        }
                    }
                }
            }
        }
    }

    estado.porEliminar?.let { cuenta ->
        AlertDialog(
            onDismissRequest = { usuarios.solicitarEliminar(null) },
            title = { Text("Eliminar usuario") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("¿Eliminar la cuenta ${cuenta.correo}? Sus movimientos seguirán en el historial.")
                    estado.error?.let { MensajeError(it) }
                }
            },
            dismissButton = {
                TextButton(onClick = { usuarios.solicitarEliminar(null) }, enabled = !estado.cargando) { Text("Cancelar") }
            },
            confirmButton = {
                TextButton(onClick = usuarios::confirmarEliminar, enabled = !estado.cargando) { Text("Confirmar eliminación") }
            },
        )
    }
}

@Composable
private fun EditorUsuario(
    formulario: FormularioCuenta,
    idActivo: String,
    estado: GestionUsuariosEstado,
    cambiar: (FormularioCuenta?) -> Unit,
    guardar: () -> Unit,
) {
    val foco = LocalFocusManager.current
    val habilitado = !estado.cargando
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(if (formulario.id == null) "Nuevo usuario" else "Editar usuario",
            style = MaterialTheme.typography.headlineMedium)
        CampoFormulario(formulario.nombre, "Nombre", Icons.Default.Person, estado.campos["nombre"],
            { cambiar(formulario.copy(nombre = it)) }, habilitado = habilitado)
        CampoFormulario(formulario.apellidos, "Apellidos", Icons.Default.Person, estado.campos["apellidos"],
            { cambiar(formulario.copy(apellidos = it)) }, habilitado = habilitado)
        CampoFormulario(formulario.correo, "Correo", Icons.Default.Email, estado.campos["correo"],
            { cambiar(formulario.copy(correo = it)) }, habilitado = habilitado, tipoTeclado = KeyboardType.Email)
        if (formulario.id == idActivo) {
            Text("Perfil: ${formulario.rol.etiqueta()}")
        } else {
            SelectorFormulario("Perfil", Icons.Default.Person, formulario.rol.etiqueta(), Rol.entries,
                Rol::etiqueta, estado.campos["rol"], habilitado) { cambiar(formulario.copy(rol = it)) }
        }
        CampoFormulario(formulario.contrasena, "Contraseña", Icons.Default.Lock, estado.campos["contrasena"],
            { cambiar(formulario.copy(contrasena = it)) }, habilitado = habilitado,
            ayuda = if (formulario.id == null) "Mínimo 8 caracteres." else "Déjala vacía para conservar la actual.",
            tipoTeclado = KeyboardType.Password)
        estado.error?.let { MensajeError(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { foco.clearFocus(); guardar() }, enabled = habilitado) { Text("Guardar usuario") }
            TextButton(onClick = { cambiar(null) }, enabled = habilitado) { Text("Cancelar") }
        }
        if (estado.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

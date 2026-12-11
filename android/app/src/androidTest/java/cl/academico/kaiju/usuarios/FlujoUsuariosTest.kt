package cl.academico.kaiju.usuarios

import androidx.compose.runtime.remember
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.academico.kaiju.database.BaseDeDatosKaiju
import cl.academico.kaiju.navigation.AppNavHost
import cl.academico.kaiju.repository.InventarioRepository
import cl.academico.kaiju.usuarios.data.UsuariosRepository
import cl.academico.kaiju.viewmodel.InventarioViewModelFactory
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlujoUsuariosTest {
    @get:Rule val pantalla = createComposeRule()
    private lateinit var base: BaseDeDatosKaiju

    @Before fun abrir() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        base = Room.inMemoryDatabaseBuilder(contexto, BaseDeDatosKaiju::class.java).build()
        val repo = UsuariosRepository(ApiUsuariosFalsa())
        pantalla.setContent {
            // Misma base en memoria para todos los ViewModels de inventario: los entrega la fábrica.
            val fabrica = remember { InventarioViewModelFactory(InventarioRepository(base.inventarioDao())) }
            AppNavHost(fabrica = fabrica, usuariosRepo = repo)
        }
    }

    @After fun cerrar() = base.close()

    @Test fun credencialesInvalidasMantienenElLoginYAdminAbreElCatalogo() {
        pantalla.ingresar("inexistente@prueba.cl", "ClavePrueba")
        pantalla.onNodeWithText("Correo o contraseña incorrectos.").assertIsDisplayed()
        pantalla.onNodeWithContentDescription("Gestionar usuarios").assertDoesNotExist()

        pantalla.ingresar("admin@prueba.cl", "ClavePrueba")
        pantalla.esperar("Admin Kaiju · Administrador")
        pantalla.onNodeWithContentDescription("Gestionar usuarios").assertIsDisplayed()
        pantalla.onNodeWithText("Nuevo producto", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test fun administradorGestionaUsuariosYVendedorSoloVeSuFuncion() {
        pantalla.ingresar("admin@prueba.cl", "ClavePrueba")
        pantalla.esperar("Admin Kaiju · Administrador")
        pantalla.onNodeWithContentDescription("Gestionar usuarios").performClick()
        pantalla.crearUsuario("Ana", "Venta", "venta@prueba.cl", "ClavePrueba")
        pantalla.onNodeWithContentDescription("Editar venta@prueba.cl").performClick()
        pantalla.campo("Nombre", "Andrea")
        pantalla.pulsar("Guardar usuario")
        pantalla.esperar("Andrea Venta")

        pantalla.crearUsuario("Temporal", "Prueba", "temporal@prueba.cl", "ClavePrueba")
        pantalla.onNodeWithContentDescription("Eliminar temporal@prueba.cl").performClick()
        pantalla.onNodeWithText("Confirmar eliminación").performClick()
        pantalla.esperar("Usuario eliminado.")
        pantalla.onNodeWithText("temporal@prueba.cl").assertDoesNotExist()

        pantalla.onNodeWithContentDescription("Cerrar sesión").performClick()
        pantalla.esperar("Iniciar sesión")
        pantalla.ingresar("venta@prueba.cl", "ClavePrueba")
        pantalla.esperar("Andrea Venta · Personal de venta")
        pantalla.onNodeWithContentDescription("Gestionar usuarios").assertDoesNotExist()
        pantalla.onNodeWithText("Nuevo producto", useUnmergedTree = true).assertDoesNotExist()
        pantalla.onNodeWithText("Movimiento").performClick()
        pantalla.esperar("Salida por venta")
        pantalla.onNodeWithText("Entrada").assertDoesNotExist()
        pantalla.onNodeWithText("Ajuste").assertDoesNotExist()
    }
}

internal fun ComposeTestRule.esperar(texto: String, sinFusionar: Boolean = false) {
    try {
        waitUntil(timeoutMillis = 12_000) {
            onAllNodesWithText(texto, useUnmergedTree = sinFusionar).fetchSemanticsNodes().isNotEmpty()
        }
    } catch (error: ComposeTimeoutException) {
        val visibles = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .flatMap { nodo -> nodo.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } }
        throw AssertionError("No apareció \"$texto\". Vista: $visibles", error)
    }
}

internal fun ComposeTestRule.pulsar(texto: String) {
    // El teclado puede desplazar el botón entre el scroll y un toque por coordenadas.
    onNode(hasText(texto) and hasClickAction())
        .performScrollTo()
        .assertIsDisplayed()
        .performSemanticsAction(SemanticsActions.OnClick)
}

internal fun ComposeTestRule.campo(etiqueta: String, valor: String) {
    onNode(hasText(etiqueta) and hasSetTextAction())
        .performScrollTo()
        .performClick()
        .performTextReplacement(valor)
}

internal fun ComposeTestRule.ingresar(correo: String, contrasena: String) {
    campo("Correo", correo)
    campo("Contraseña", contrasena)
    pulsar("Ingresar")
}

internal fun ComposeTestRule.crearUsuario(nombre: String, apellidos: String, correo: String, contrasena: String) {
    esperar("Nuevo usuario")
    waitUntil(timeoutMillis = 12_000) {
        onAllNodes(hasText("Nuevo usuario") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
    }
    pulsar("Nuevo usuario")
    campo("Nombre", nombre)
    campo("Apellidos", apellidos)
    campo("Correo", correo)
    campo("Contraseña", contrasena)
    pulsar("Guardar usuario")
    esperar("$nombre $apellidos")
}

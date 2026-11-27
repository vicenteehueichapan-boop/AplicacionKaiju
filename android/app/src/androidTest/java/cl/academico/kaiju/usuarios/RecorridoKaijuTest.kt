package cl.academico.kaiju.usuarios

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.academico.kaiju.MainActivity
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Prueba opcional de la app real. Usa una base de demostración y conexión con Nager.Date. */
@RunWith(AndroidJUnit4::class)
class RecorridoKaijuTest {
    @get:Rule val pantalla = createAndroidComposeRule<MainActivity>()

    @Test fun recorreUsuariosInventarioYFeriadosConElBackendReal() {
        val args = InstrumentationRegistry.getArguments()
        val correoAdmin = args.getString("kaijuAdminCorreo").orEmpty()
        val claveAdmin = args.getString("kaijuAdminContrasena").orEmpty()
        assumeTrue("Requiere credenciales de una base de demostración", correoAdmin.isNotBlank() && claveAdmin.isNotBlank())
        val sufijo = System.currentTimeMillis().toString().takeLast(7)
        val vendedor = "venta-$sufijo@kaiju.example"
        val temporal = "borrar-$sufijo@kaiju.example"
        val claveVendedor = "PruebaEA3-$sufijo"
        val producto = "Cuaderno $sufijo"
        val codigo = "QA-$sufijo"

        pantalla.ingresar("inexistente-$sufijo@kaiju.example", claveVendedor)
        pantalla.esperar("Correo o contraseña incorrectos.")
        pantalla.ingresar(correoAdmin, claveAdmin)
        pantalla.esperar("Nuevo producto", sinFusionar = true)
        accion("Gestionar usuarios")
        pantalla.crearUsuario("Vendedor", "Kaiju $sufijo", vendedor, claveVendedor)
        accion("Editar $vendedor")
        pantalla.campo("Nombre", "Vendedora")
        pantalla.pulsar("Guardar usuario")
        pantalla.esperar("Usuario actualizado.")
        listaPrincipal().performScrollToNode(hasText("Vendedora Kaiju $sufijo"))
        listaPrincipal().performScrollToIndex(0)
        pantalla.crearUsuario("Temporal", "Kaiju $sufijo", temporal, claveVendedor)
        accion("Eliminar $temporal")
        pantalla.onNodeWithText("Confirmar eliminación").performClick()
        pantalla.esperar("Usuario eliminado.")
        pantalla.onNodeWithText(temporal).assertDoesNotExist()
        pantalla.pulsar("Volver")

        nuevoProducto()
        formularioProducto(codigo, producto, "0")
        pantalla.pulsar("Crear producto")
        pantalla.esperar("Ingresa un entero mayor que cero.")
        pantalla.campo("Precio en pesos chilenos", "1200")
        pantalla.pulsar("Crear producto")
        abrirProducto(codigo)
        pantalla.pulsar("Editar")
        pantalla.esperar("Editar producto")
        pantalla.campo("Nombre", "$producto editado")
        pantalla.pulsar("Guardar cambios")
        pantalla.esperar("Producto actualizado.")
        menu("Catálogo")
        abrirProducto(codigo)
        pantalla.esperar("$producto editado")
        registrarMovimiento()
        pantalla.pulsar("Entrada")
        pantalla.campo("Cantidad", "5")
        pantalla.pulsar("Registrar entrada")
        pantalla.esperar("Movimiento registrado. Disponible: 5.")
        pantalla.pulsar("Ajuste")
        pantalla.campo("Cantidad contada", "4")
        pantalla.pulsar("Revisar ajuste")
        pantalla.esperar("Indica el motivo del ajuste.")
        pantalla.campo("Motivo del ajuste", "Conteo físico")
        pantalla.pulsar("Revisar ajuste")
        pantalla.onNodeWithText("Confirmar").performClick()
        pantalla.esperar("Ajuste registrado. Disponible: 4.")

        menu("Catálogo")
        nuevoProducto()
        formularioProducto(codigo, "Duplicado $sufijo", "1200")
        pantalla.pulsar("Crear producto")
        pantalla.esperar("Este código ya existe.")
        pantalla.pulsar("Volver")

        salir()
        pantalla.ingresar(vendedor, claveVendedor)
        pantalla.esperar("Vendedora Kaiju $sufijo · Personal de venta")
        pantalla.onNodeWithContentDescription("Gestionar usuarios").assertDoesNotExist()
        pantalla.onNodeWithText("Nuevo producto", useUnmergedTree = true).assertDoesNotExist()
        abrirProducto(codigo)
        registrarMovimiento()
        pantalla.pulsar("Salida por venta")
        pantalla.campo("Cantidad", "5")
        pantalla.pulsar("Registrar salida por venta")
        pantalla.esperar("La salida supera lo disponible (4).")
        pantalla.campo("Cantidad", "3")
        pantalla.pulsar("Registrar salida por venta")
        pantalla.esperar("Movimiento registrado. Disponible: 1.")

        salir()
        pantalla.ingresar(correoAdmin, claveAdmin)
        pantalla.esperar("Nuevo producto", sinFusionar = true)
        accion("Gestionar usuarios")
        pantalla.esperar("Nuevo usuario")
        listaPrincipal().performScrollToNode(hasText("Vendedora Kaiju $sufijo"))
        pantalla.onNodeWithText(temporal).assertDoesNotExist()
        menu("Alertas")
        abrirProducto(codigo)
        pantalla.esperar("Historial de movimientos")
        menu("Feriados")
        val resumen = hasText("Próximo feriado") or hasText("Feriados de ${LocalDate.now().year}")
        pantalla.waitUntil(timeoutMillis = 15_000) {
            pantalla.onAllNodes(resumen).fetchSemanticsNodes().isNotEmpty()
        }
        pantalla.waitUntil(timeoutMillis = 15_000) {
            pantalla.onAllNodesWithText("· Nacional", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun formularioProducto(codigo: String, nombre: String, precio: String) {
        pantalla.campo("Código", codigo)
        pantalla.campo("Nombre", nombre)
        pantalla.pulsar("Elegir categoría")
        pantalla.onNodeWithText("Papelería").performClick()
        pantalla.campo("Precio en pesos chilenos", precio)
        pantalla.campo("Stock mínimo", "1")
    }

    private fun nuevoProducto() {
        pantalla.esperar("Nuevo producto", sinFusionar = true)
        pantalla.onNode(hasClickAction() and hasAnyDescendant(hasText("Nuevo producto")),
            useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick) { it() }
        pantalla.esperar("Identificación")
    }

    private fun abrirProducto(codigo: String) {
        listaPrincipal().performScrollToNode(hasText("$codigo · Papelería"))
        pantalla.onNode(hasText("$codigo · Papelería") and hasClickAction()).performScrollTo().performClick()
        pantalla.esperar("Registrar movimiento")
    }

    private fun registrarMovimiento() {
        listaPrincipal().performScrollToNode(hasText("Registrar movimiento"))
        pantalla.onNodeWithText("Registrar movimiento").performClick()
    }

    private fun listaPrincipal() = pantalla.onNode(hasScrollToIndexAction() and !hasAnyAncestor(hasScrollToIndexAction()))

    private fun salir() {
        accion("Cerrar sesión")
        pantalla.esperar("Ingresar")
    }

    private fun menu(texto: String) {
        pantalla.onNode(hasText(texto) and hasClickAction()).performClick()
    }

    private fun accion(descripcion: String) {
        pantalla.onNodeWithContentDescription(descripcion).performClick()
    }
}

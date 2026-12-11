package cl.academico.kaiju.viewmodel

import cl.academico.kaiju.model.FormularioProductoEstado
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.repository.DatosDePrueba
import cl.academico.kaiju.repository.InventarioRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** PantallaFormularioProducto: alta y edición con sus validaciones (RF-05; RN-02, RN-03). */
class FormularioProductoViewModelTest {
    @get:Rule val dispatcher = ReglaDispatcherPrincipal()

    private val dao = FakeInventarioDao()
    private val repository = InventarioRepository(dao)
    // Se crea al usarlo, cuando la regla ya instaló el dispatcher de prueba.
    private val vm by lazy { FormularioProductoViewModel(repository) }
    private fun valido() = FormularioProductoEstado(codigo = "NUEVO", nombre = "Muestra",
        categoria = DatosDePrueba.categorias.first(), precio = "100", stockMinimo = "0")

    // ── Validación de producto (Guía 10 sección 5) ──

    @Test fun formularioVacioDaErroresPorCampo() {
        val errores = vm.validarProducto(FormularioProductoEstado())
        assertNotNull(errores.codigo); assertNotNull(errores.nombre)
        assertNotNull(errores.categoria); assertNotNull(errores.precio); assertNotNull(errores.stockMinimo)
    }
    @Test fun codigoRepetidoSeRechazaAunqueTengaEspacios() {
        assertNotNull(vm.validarProducto(valido().copy(codigo = "DEMO-001")).codigo)
        assertNotNull(vm.validarProducto(valido().copy(codigo = "  DEMO-001 ")).codigo)
    }
    @Test fun nombreDeTresCaracteresSinContarEspacios() {
        assertNotNull(vm.validarProducto(valido().copy(nombre = " ab ")).nombre)
        assertNull(vm.validarProducto(valido().copy(nombre = "abc")).nombre)
    }
    @Test fun categoriaDebePertenecerALaLista() {
        assertNotNull(vm.validarProducto(valido().copy(categoria = "desconocida")).categoria)
        assertNull(vm.validarProducto(valido().copy(categoria = "Embalaje")).categoria)
    }
    @Test fun precioDebeSerEnteroPositivoSinDesbordamiento() {
        listOf("0", "-1", "1.5", "abc", "2147483648").forEach {
            assertNotNull("Precio $it", vm.validarProducto(valido().copy(precio = it)).precio)
        }
    }
    @Test fun minimoAceptaCeroRechazaNegativosDecimalesYDesbordamiento() {
        assertNull(vm.validarProducto(valido()).stockMinimo)
        listOf("-1", "1.5", "2147483648").forEach {
            assertNotNull(vm.validarProducto(valido().copy(stockMinimo = it)).stockMinimo)
        }
    }

    // ── Alta y edición (RF-05) ──

    private fun cargar(estado: FormularioProductoEstado) {
        vm.actualizarCodigo(estado.codigo); vm.actualizarNombre(estado.nombre)
        vm.seleccionarCategoria(estado.categoria); vm.actualizarPrecio(estado.precio)
        vm.actualizarStockMinimo(estado.stockMinimo)
    }

    @Test fun altaValidaSeGuardaConCeroUnidades() {
        cargar(valido().copy(codigo = " NUEVO "))
        assertTrue(vm.guardarProducto(Rol.ADMINISTRADOR))
        val creado = dao.productosGuardados.single { it.codigo == "NUEVO" }
        assertEquals(0, creado.stockActual)
        assertEquals(11, dao.productosGuardados.size)
        assertNotNull("El código recién creado ya no se acepta", vm.validarProducto(valido()).codigo)
    }
    @Test fun altaOfreceRegistrarLaEntradaInicial() {
        cargar(valido())
        vm.guardarProducto(Rol.ADMINISTRADOR)
        assertEquals("NUEVO", vm.confirmacion.value?.codigoParaEntrada)
        assertEquals("Producto creado con 0 unidades.", vm.confirmacion.value?.mensaje)
        assertEquals(FormularioProductoEstado(), vm.formulario.value)
    }
    @Test fun laConfirmacionSeLimpiaCuandoLaPantallaLaMuestra() {
        cargar(valido())
        vm.guardarProducto(Rol.ADMINISTRADOR)
        vm.confirmacionMostrada()
        assertNull(vm.confirmacion.value)
    }
    @Test fun soloElAdministradorCreaOEdita() {
        cargar(valido())
        assertFalse(vm.guardarProducto(Rol.VENDEDOR))
        assertFalse(vm.guardarProducto(Rol.ENCARGADO_INVENTARIO))
        assertFalse(vm.guardarProducto(null))
        assertEquals(DatosDePrueba.productos, dao.productosGuardados)
        assertNotNull(vm.formulario.value.mensaje)
        assertNull(vm.confirmacion.value)
    }
    @Test fun datosInvalidosNuncaLleganAlRepositorio() {
        assertFalse(vm.guardarProducto(Rol.ADMINISTRADOR))
        assertTrue(vm.formulario.value.errores.hayErrores)
        assertEquals(DatosDePrueba.productos, dao.productosGuardados)
        assertNull(vm.confirmacion.value)
    }
    @Test fun editarCambiaDatosPeroConservaCodigoYStock() {
        val original = DatosDePrueba.productos.first()
        vm.editarProducto(original.codigo)
        vm.actualizarCodigo("OTRO")
        vm.actualizarNombre("Cuaderno editado"); vm.actualizarPrecio("1700")
        assertTrue(vm.guardarProducto(Rol.ADMINISTRADOR))
        val editado = dao.productosGuardados.single { it.codigo == original.codigo }
        assertEquals("Cuaderno editado", editado.nombre)
        assertEquals(1700, editado.precio)
        assertEquals(original.stockActual, editado.stockActual)
        assertTrue(dao.productosGuardados.none { it.codigo == "OTRO" })
        assertEquals("Producto actualizado.", vm.confirmacion.value?.mensaje)
        assertNull(vm.confirmacion.value?.codigoParaEntrada)
    }
    @Test fun editarNoMarcaSuPropioCodigoComoRepetido() {
        vm.editarProducto("DEMO-002")
        assertFalse(vm.validarProducto(vm.formulario.value).hayErrores)
    }
    @Test fun corregirUnCampoBorraSoloSuError() {
        vm.guardarProducto(Rol.ADMINISTRADOR)
        vm.actualizarNombre("Muestra")
        val errores = vm.formulario.value.errores
        assertNull(errores.nombre)
        assertNotNull(errores.codigo)
    }
    @Test fun permisoParaGestionarProductos() {
        assertTrue(vm.puedeGestionar(Rol.ADMINISTRADOR))
        assertFalse(vm.puedeGestionar(Rol.VENDEDOR))
        assertFalse(vm.puedeGestionar(null))
    }
    @Test fun lasCategoriasIncluyenLasDeLosProductos() {
        assertTrue(DatosDePrueba.categorias.all { it in vm.categorias.value })
    }

    // ── Apertura desde la navegación ──

    @Test fun unaEntradaNuevaParteConElFormularioLimpio() {
        vm.actualizarNombre("Borrador")
        vm.abrir("entrada-1", null)
        assertEquals(FormularioProductoEstado(), vm.formulario.value)
    }
    @Test fun volverAAbrirLaMismaEntradaNoBorraLoEscrito() {
        vm.abrir("entrada-1", null)
        vm.actualizarNombre("Borrador")
        vm.abrir("entrada-1", null)   // por ejemplo, al rotar el teléfono
        assertEquals("Borrador", vm.formulario.value.nombre)
    }
    @Test fun conCodigoCargaElProductoAEditar() {
        vm.abrir("entrada-1", "DEMO-002")
        assertTrue(vm.formulario.value.esEdicion)
        assertEquals("Lápiz de muestra", vm.formulario.value.nombre)
        assertEquals("3", vm.formulario.value.stockMinimo)
    }
    @Test fun otraEntradaVuelveAEmpezarDeCero() {
        vm.abrir("entrada-1", "DEMO-002")
        vm.abrir("entrada-2", null)
        assertEquals(FormularioProductoEstado(), vm.formulario.value)
    }
}

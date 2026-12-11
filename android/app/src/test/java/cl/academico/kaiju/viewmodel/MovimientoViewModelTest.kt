package cl.academico.kaiju.viewmodel

import cl.academico.kaiju.model.*
import cl.academico.kaiju.repository.DatosDePrueba
import cl.academico.kaiju.repository.InventarioRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** PantallaMovimiento: entradas, salidas y ajustes (RF-06, RF-07, RF-08; RN-01, RN-04, RN-05, RN-06). */
class MovimientoViewModelTest {
    @get:Rule val dispatcher = ReglaDispatcherPrincipal()

    private val dao = FakeInventarioDao()
    private val repository = InventarioRepository(dao)
    private var ahora = 1_000L
    private var siguienteId = 0
    private val vm by lazy { MovimientoViewModel(repository, reloj = { ahora }, nuevoId = { "mov-${++siguienteId}" }) }

    private val admin = DatosDePrueba.usuarios.single { it.rol == Rol.ADMINISTRADOR }
    private val vendedor = DatosDePrueba.usuarios.single { it.rol == Rol.VENDEDOR }
    private val inventario = DatosDePrueba.usuarios.single { it.rol == Rol.ENCARGADO_INVENTARIO }

    private fun stock(codigo: String) = dao.productosGuardados.single { it.codigo == codigo }.stockActual

    private fun registrar(usuario: Usuario, codigo: String, tipo: TipoMovimiento, cantidad: String, motivo: String = ""): Boolean {
        vm.nuevoMovimiento(codigo)
        vm.seleccionarTipo(tipo)
        vm.actualizarCantidad(cantidad)
        vm.actualizarMotivo(motivo)
        return vm.registrarMovimiento(usuario)
    }

    // ── Efecto en stock e historial (Guía 10 sección 4, RN-05) ──

    @Test fun entradaSumaStockYGuardaFechaTipoCantidadYAutor() {
        assertTrue(registrar(inventario, "DEMO-001", TipoMovimiento.ENTRADA, "5"))
        assertEquals(17, stock("DEMO-001"))
        val movimiento = dao.movimientosGuardados.single()
        assertEquals(TipoMovimiento.ENTRADA, movimiento.tipo)
        assertEquals(5, movimiento.cantidad)
        assertEquals(1_000L, movimiento.fecha)
        assertEquals(inventario, movimiento.usuario)
    }
    @Test fun entradaQueDesbordariaElStockSeRechazaSinEscribir() {
        assertFalse(registrar(inventario, "DEMO-001", TipoMovimiento.ENTRADA, Int.MAX_VALUE.toString()))
        assertEquals(12, stock("DEMO-001"))
        assertTrue(dao.movimientosGuardados.isEmpty())
    }
    @Test fun ventaIgualALoDisponibleDejaCero() {
        assertTrue(registrar(vendedor, "DEMO-009", TipoMovimiento.SALIDA_VENTA, "5"))
        assertEquals(0, stock("DEMO-009"))
    }
    @Test fun salidaMayorALoDisponibleSeRechazaSinEscribir() {
        assertFalse(registrar(inventario, "DEMO-002", TipoMovimiento.SALIDA_CONSUMO, "4"))
        assertNotNull(vm.formulario.value.errores.cantidad)
        assertEquals(3, stock("DEMO-002"))
        assertTrue(dao.movimientosGuardados.isEmpty())
    }
    @Test fun cantidadDebeSerEnteroPositivo() {
        listOf("0", "-2", "1.5", "", "abc").forEach {
            assertFalse("Cantidad '$it'", registrar(inventario, "DEMO-001", TipoMovimiento.ENTRADA, it))
            assertNotNull(vm.formulario.value.errores.cantidad)
        }
        assertTrue(dao.movimientosGuardados.isEmpty())
    }
    @Test fun productoYTipoSonObligatorios() {
        vm.nuevoMovimiento()
        vm.actualizarCantidad("1")
        assertFalse(vm.registrarMovimiento(inventario))
        assertNotNull(vm.formulario.value.errores.producto)
        assertNotNull(vm.formulario.value.errores.tipo)
    }

    // ── Permisos por perfil según la tabla de Guía 10 sección 1 ──

    @Test fun tiposPermitidosPorPerfil() {
        assertEquals(listOf(TipoMovimiento.SALIDA_VENTA), vm.tiposPermitidos(Rol.VENDEDOR))
        assertEquals(listOf(TipoMovimiento.ENTRADA, TipoMovimiento.AJUSTE), vm.tiposPermitidos(Rol.ADMINISTRADOR))
        assertEquals(TipoMovimiento.entries, vm.tiposPermitidos(Rol.ENCARGADO_INVENTARIO))
        assertTrue(vm.tiposPermitidos(null).isEmpty())
    }
    @Test fun vendedorNoPuedeRegistrarEntradas() {
        assertFalse(registrar(vendedor, "DEMO-001", TipoMovimiento.ENTRADA, "1"))
        assertNotNull(vm.formulario.value.errores.tipo)
        assertEquals(12, stock("DEMO-001"))
    }
    @Test fun sinUsuarioActivoNoSeRegistra() {
        vm.nuevoMovimiento("DEMO-001"); vm.seleccionarTipo(TipoMovimiento.ENTRADA); vm.actualizarCantidad("1")
        assertFalse(vm.registrarMovimiento(null))
        assertTrue(dao.movimientosGuardados.isEmpty())
    }

    // ── Ajuste por conteo físico (RF-08, RN-04, RN-05) ──

    @Test fun ajusteSinMotivoSeRechaza() {
        assertFalse(registrar(admin, "DEMO-001", TipoMovimiento.AJUSTE, "9"))
        assertNotNull(vm.formulario.value.errores.motivo)
        assertNull(vm.formulario.value.ajustePendiente)
    }
    @Test fun conteoNegativoOIgualAlDisponibleSeRechaza() {
        assertFalse(registrar(admin, "DEMO-001", TipoMovimiento.AJUSTE, "-1", motivo = "Conteo"))
        assertNotNull(vm.formulario.value.errores.cantidad)
        assertFalse(registrar(admin, "DEMO-001", TipoMovimiento.AJUSTE, "12", motivo = "Conteo"))
        assertNotNull(vm.formulario.value.errores.cantidad)
    }
    @Test fun ajusteValidoEsperaConfirmacionSinCambiarNada() {
        registrar(admin, "DEMO-001", TipoMovimiento.AJUSTE, "9", motivo = "Conteo físico")
        val pendiente = vm.formulario.value.ajustePendiente
        assertEquals(9, pendiente?.contado)
        assertEquals(-3, pendiente?.diferencia)
        assertEquals(12, stock("DEMO-001"))
        assertTrue(dao.movimientosGuardados.isEmpty())
    }
    @Test fun ajusteConfirmadoFijaLoContadoYGuardaLaDiferencia() {
        registrar(admin, "DEMO-001", TipoMovimiento.AJUSTE, "9", motivo = "Conteo físico")
        assertTrue(vm.confirmarAjuste(admin))
        assertEquals(9, stock("DEMO-001"))
        val movimiento = dao.movimientosGuardados.single()
        assertEquals(TipoMovimiento.AJUSTE, movimiento.tipo)
        assertEquals(-3, movimiento.cantidad)
        assertEquals("Conteo físico", movimiento.motivo)
        assertEquals(admin, movimiento.usuario)
    }
    @Test fun conteoEnCeroEsValidoParaUnProductoAgotado() {
        registrar(inventario, "DEMO-005", TipoMovimiento.AJUSTE, "0", motivo = "Merma")
        assertTrue(vm.confirmarAjuste(inventario))
        assertEquals(0, stock("DEMO-005"))
        assertEquals(-20, dao.movimientosGuardados.single().cantidad)
    }
    @Test fun ajusteCanceladoNoGuardaNada() {
        registrar(admin, "DEMO-001", TipoMovimiento.AJUSTE, "15", motivo = "Conteo")
        vm.cancelarAjuste()
        assertNull(vm.formulario.value.ajustePendiente)
        assertFalse(vm.confirmarAjuste(admin))
        assertEquals(12, stock("DEMO-001"))
    }
    @Test fun vendedorNoPuedeConfirmarUnAjuste() {
        registrar(admin, "DEMO-001", TipoMovimiento.AJUSTE, "9", motivo = "Conteo")
        assertFalse(vm.confirmarAjuste(vendedor))
        assertEquals(12, stock("DEMO-001"))
    }

    // ── Avisos y confirmación ──

    @Test fun avisaSoloCuandoUnMovimientoHaceEntrarEnAlerta() {
        // DEMO-001: 12 disponibles, mínimo 4. Quedar en 4 entra en alerta (RN-06).
        registrar(vendedor, "DEMO-001", TipoMovimiento.SALIDA_VENTA, "8")
        assertEquals(4, vm.avisoStockBajo.value?.stockActual)
        vm.avisoAtendido()
        // Ya estaba en alerta: una nueva salida no repite el aviso.
        registrar(vendedor, "DEMO-001", TipoMovimiento.SALIDA_VENTA, "1")
        assertNull(vm.avisoStockBajo.value)
    }
    @Test fun registroExitosoConfirmaYConservaProductoYTipo() {
        registrar(inventario, "DEMO-005", TipoMovimiento.ENTRADA, "1", motivo = "Llegada")
        assertNotNull(vm.confirmacion.value)
        val formulario = vm.formulario.value
        assertEquals("DEMO-005", formulario.codigoProducto)
        assertEquals(TipoMovimiento.ENTRADA, formulario.tipo)
        assertEquals("", formulario.cantidad)
        assertEquals("", formulario.motivo)
        vm.confirmacionMostrada()
        assertNull(vm.confirmacion.value)
    }
    @Test fun unRegistroRechazadoNoConfirmaNiAvisa() {
        registrar(vendedor, "DEMO-002", TipoMovimiento.SALIDA_VENTA, "4")
        assertNull(vm.confirmacion.value)
        assertNull(vm.avisoStockBajo.value)
    }

    // ── Lector de códigos: el resultado del recurso lo procesa el ViewModel ──

    @Test fun codigoLeidoExistenteSeleccionaElProducto() {
        vm.nuevoMovimiento()
        vm.codigoLeido(" DEMO-007 ")
        assertEquals("DEMO-007", vm.formulario.value.codigoProducto)
    }
    @Test fun codigoLeidoInexistenteMuestraErrorSinCambiarSeleccion() {
        vm.nuevoMovimiento("DEMO-001")
        vm.codigoLeido("XYZ")
        assertEquals("DEMO-001", vm.formulario.value.codigoProducto)
        assertNotNull(vm.formulario.value.errores.producto)
    }
    @Test fun sinLectorSePideElegirElProductoDeLaLista() {
        vm.lectorNoDisponible()
        assertNotNull(vm.formulario.value.mensaje)
    }

    // ── Apertura desde la navegación ──

    @Test fun conProductoYTipoElFormularioSeAbrePreparado() {
        vm.abrir("entrada-1", "demo-venta", "DEMO-001", TipoMovimiento.ENTRADA)
        assertEquals("DEMO-001", vm.formulario.value.codigoProducto)
        assertEquals(TipoMovimiento.ENTRADA, vm.formulario.value.tipo)
    }
    @Test fun desdeLaPestanaDelMenuSeConservaLoEscrito() {
        vm.abrir("entrada-1", "demo-venta", "DEMO-001")
        vm.actualizarCantidad("3")
        vm.abrir("entrada-2", "demo-venta")
        assertEquals("DEMO-001", vm.formulario.value.codigoProducto)
        assertEquals("3", vm.formulario.value.cantidad)
    }
    @Test fun laMismaEntradaNoSeReiniciaAlRotar() {
        vm.abrir("entrada-1", "demo-venta", "DEMO-001")
        vm.actualizarCantidad("3")
        vm.abrir("entrada-1", "demo-venta", "DEMO-001")
        assertEquals("3", vm.formulario.value.cantidad)
    }
    @Test fun otraEntradaConProductoReemplazaLoAnterior() {
        vm.abrir("entrada-1", "demo-venta", "DEMO-001")
        vm.actualizarCantidad("3")
        vm.abrir("entrada-2", "demo-venta", "DEMO-002")
        assertEquals("DEMO-002", vm.formulario.value.codigoProducto)
        assertEquals("", vm.formulario.value.cantidad)
    }
    @Test fun otraPersonaConSesionEmpiezaConElFormularioLimpio() {
        vm.abrir("entrada-1", "demo-venta", "DEMO-001")
        vm.actualizarCantidad("3")
        vm.abrir("entrada-2", "demo-admin")
        assertEquals(FormularioMovimientoEstado(), vm.formulario.value)
    }
    @Test fun alCerrarSesionSeDescartanConfirmacionYAviso() {
        vm.abrir("entrada-1", "demo-venta")
        registrar(vendedor, "DEMO-001", TipoMovimiento.SALIDA_VENTA, "8")
        assertNotNull(vm.confirmacion.value)
        assertNotNull(vm.avisoStockBajo.value)
        vm.abrir("entrada-2", null)
        assertNull(vm.confirmacion.value)
        assertNull(vm.avisoStockBajo.value)
        assertEquals(FormularioMovimientoEstado(), vm.formulario.value)
    }
}

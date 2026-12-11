package cl.academico.kaiju.domain

import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.model.TipoMovimiento
import cl.academico.kaiju.repository.DatosDePrueba
import org.junit.Assert.*
import org.junit.Test

/** Reglas puras compartidas por varias pantallas (RN-06 y permisos de la Guía 10 sección 1). Sin ViewModel ni coroutines. */
class ReglasInventarioTest {
    private val producto = DatosDePrueba.productos.first()

    @Test fun igualdadConMinimoEstaEnAlerta() {
        assertTrue(ReglasInventario.estaEnAlerta(producto.copy(stockActual = 4, stockMinimo = 4)))
        assertTrue(ReglasInventario.estaEnAlerta(producto.copy(stockActual = 3, stockMinimo = 4)))
        assertFalse(ReglasInventario.estaEnAlerta(producto.copy(stockActual = 5, stockMinimo = 4)))
    }
    @Test fun cuentaSoloLosProductosEnAlerta() {
        assertEquals(4, ReglasInventario.contarEnAlerta(DatosDePrueba.productos))
        assertEquals(0, ReglasInventario.contarEnAlerta(emptyList()))
    }
    @Test fun unMovimientoHaceEntrarEnAlertaSoloSiAntesNoLoEstaba() {
        val sano = producto.copy(stockActual = 9, stockMinimo = 4)
        assertTrue(ReglasInventario.entraEnAlerta(sano, sano.copy(stockActual = 4)))
        assertFalse(ReglasInventario.entraEnAlerta(sano, sano.copy(stockActual = 5)))
        val enAlerta = sano.copy(stockActual = 4)
        assertFalse(ReglasInventario.entraEnAlerta(enAlerta, enAlerta.copy(stockActual = 1)))
    }
    @Test fun soloElAdministradorGestionaProductos() {
        assertTrue(ReglasInventario.puedeGestionarProductos(Rol.ADMINISTRADOR))
        assertFalse(ReglasInventario.puedeGestionarProductos(Rol.VENDEDOR))
        assertFalse(ReglasInventario.puedeGestionarProductos(Rol.ENCARGADO_INVENTARIO))
        assertFalse(ReglasInventario.puedeGestionarProductos(null))
    }
    @Test fun permisosDeAlertasDeLaBaseAcademica() {
        assertTrue(ReglasInventario.puedeVerAlertas(Rol.ADMINISTRADOR))
        assertTrue(ReglasInventario.puedeVerAlertas(Rol.ENCARGADO_INVENTARIO))
        assertFalse(ReglasInventario.puedeVerAlertas(Rol.VENDEDOR))
        assertFalse(ReglasInventario.puedeVerAlertas(null))
    }
    @Test fun tiposPermitidosPorPerfil() {
        assertEquals(listOf(TipoMovimiento.SALIDA_VENTA), ReglasInventario.tiposPermitidos(Rol.VENDEDOR))
        assertEquals(listOf(TipoMovimiento.ENTRADA, TipoMovimiento.AJUSTE), ReglasInventario.tiposPermitidos(Rol.ADMINISTRADOR))
        assertEquals(TipoMovimiento.entries, ReglasInventario.tiposPermitidos(Rol.ENCARGADO_INVENTARIO))
        assertTrue(ReglasInventario.tiposPermitidos(null).isEmpty())
    }
    @Test fun categoriasUnenLasBaseConLasDeLosProductosSinRepetir() {
        assertEquals(ReglasInventario.categoriasBase, ReglasInventario.categorias(emptyList()))
        val conPropia = producto.copy(categoria = "Otra")
        val conBase = producto.copy(categoria = ReglasInventario.categoriasBase.first())
        assertEquals(ReglasInventario.categoriasBase + "Otra", ReglasInventario.categorias(listOf(conPropia, conBase)))
    }
}

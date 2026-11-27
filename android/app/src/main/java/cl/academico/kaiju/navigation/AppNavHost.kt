package cl.academico.kaiju.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import cl.academico.kaiju.feriados.ui.PantallaFeriadosConectada
import cl.academico.kaiju.model.Rol
import cl.academico.kaiju.model.TipoMovimiento
import cl.academico.kaiju.ui.components.etiqueta
import cl.academico.kaiju.ui.recursos.NotificacionesStock
import cl.academico.kaiju.ui.screen.*
import cl.academico.kaiju.ui.theme.ColoresKaiju
import cl.academico.kaiju.ui.theme.KaijuTheme
import cl.academico.kaiju.usuarios.data.UsuariosModulo
import cl.academico.kaiju.usuarios.data.UsuariosRepository
import cl.academico.kaiju.usuarios.ui.PantallaUsuarios
import cl.academico.kaiju.usuarios.viewmodel.UsuariosViewModel
import cl.academico.kaiju.viewmodel.InventarioViewModel
import cl.academico.kaiju.viewmodel.InventarioViewModelFactory
import cl.academico.kaiju.viewmodel.SesionViewModel

/**
 * NavHost, menú inferior y ViewModels compartidos por las seis pantallas (Guía 10 sección 3).
 * Los ViewModels se crean aquí una sola vez y se pasan a cada pantalla: así todas ven los mismos datos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavHost(
    inventario: InventarioViewModel = viewModel(factory = InventarioViewModelFactory(LocalContext.current)),
    usuariosRepo: UsuariosRepository = UsuariosModulo.repositorio,
    sesion: SesionViewModel = viewModel { SesionViewModel(usuariosRepo) },
) {
    val contexto = LocalContext.current

    val estadoSesion by sesion.estado.collectAsStateWithLifecycle()
    val productos by inventario.productos.collectAsStateWithLifecycle()
    val catalogo by inventario.catalogo.collectAsStateWithLifecycle()
    val categorias by inventario.categorias.collectAsStateWithLifecycle()
    val filtro by inventario.filtro.collectAsStateWithLifecycle()
    val alertas by inventario.alertas.collectAsStateWithLifecycle()
    val formulario by inventario.formulario.collectAsStateWithLifecycle()
    val formularioMovimiento by inventario.formularioMovimiento.collectAsStateWithLifecycle()
    val confirmacion by inventario.confirmacion.collectAsStateWithLifecycle()
    val avisoStockBajo by inventario.avisoStockBajo.collectAsStateWithLifecycle()

    // NavHost conserva las funciones de sus destinos. Leyendo la sesión como estado,
    // esos destinos reciben el perfil que inicia sesión o cambia de cuenta.
    val usuarioActivo by remember { derivedStateOf { estadoSesion.sesion?.cuenta?.usuario } }
    val rol by remember { derivedStateOf { usuarioActivo?.rol } }
    val usuario = usuarioActivo
    val nav = rememberNavController()
    val ruta = nav.currentBackStackEntryAsState().value?.destination?.route
    val snackbar = remember { SnackbarHostState() }

    // La navegación puede restaurarse después de cerrar el proceso pero la sesión vive en memoria.
    LaunchedEffect(usuario, ruta) {
        if (usuario == null && ruta != null && ruta != Rutas.Login.ruta) irALogin(nav)
        if (usuario != null && ruta == Rutas.Login.ruta) {
            nav.navigate(Rutas.Catalogo.ruta) { popUpTo(Rutas.Login.ruta) { inclusive = true } }
        }
    }
    LaunchedEffect(confirmacion, usuario) {
        if (usuario == null) {
            inventario.confirmacionMostrada()
            return@LaunchedEffect
        }
        confirmacion?.let {
            val codigo = it.codigoParaEntrada
            // Un producto nuevo nace con 0 unidades: se ofrece ir directo a registrar su entrada.
            val resultado = snackbar.showSnackbar(it.mensaje, actionLabel = codigo?.let { "Registrar entrada" },
                duration = if (codigo != null) SnackbarDuration.Long else SnackbarDuration.Short)
            inventario.confirmacionMostrada()
            if (resultado == SnackbarResult.ActionPerformed && codigo != null) {
                inventario.nuevoMovimiento(codigo, TipoMovimiento.ENTRADA)
                nav.navigate(Rutas.Movimiento.ruta) { launchSingleTop = true }
            }
        }
    }
    LaunchedEffect(avisoStockBajo) {
        avisoStockBajo?.let {
            NotificacionesStock.mostrar(contexto, it)
            inventario.avisoAtendido()
        }
    }

    KaijuTheme {
        Scaffold(
            topBar = {
                if (usuario != null) TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    title = {
                        Column {
                            Text("KAIJU", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            Text("${usuario.nombre} · ${usuario.rol.etiqueta()}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    actions = {
                        if (rol == Rol.ADMINISTRADOR && ruta != Rutas.Usuarios.ruta) {
                            IconButton(onClick = { nav.navigate(Rutas.Usuarios.ruta) { launchSingleTop = true } }) {
                                Icon(Icons.Default.Person, contentDescription = "Gestionar usuarios")
                            }
                        }
                        IconButton(onClick = {
                            sesion.cerrarSesion()
                            inventario.nuevoMovimiento()
                        }) { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión") }
                    },
                )
            },
            bottomBar = { if (usuario != null) MenuInferior(nav, ruta, inventario.puedeVerAlertas(rol)) },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            // Animación con propósito: al cambiar de pantalla, la nueva entra deslizándose y aparece suavemente,
            // así se entiende hacia dónde se navega (avanzar entra por la derecha; volver, por la izquierda).
            NavHost(
                navController = nav, startDestination = Rutas.Login.ruta, modifier = Modifier.padding(padding),
                enterTransition = { fadeIn(tween(250)) + slideInHorizontally(tween(250)) { it / 10 } },
                exitTransition = { fadeOut(tween(200)) },
                popEnterTransition = { fadeIn(tween(250)) + slideInHorizontally(tween(250)) { -it / 10 } },
                popExitTransition = { fadeOut(tween(200)) },
            ) {
                composable(Rutas.Login.ruta) {
                    PantallaLogin(estadoSesion, sesion::ingresar)
                }
                composable(Rutas.Catalogo.ruta) {
                    PantallaCatalogo(
                        productos = catalogo, total = productos.size, enAlerta = alertas.size, filtro = filtro,
                        categorias = categorias,
                        alerta = inventario::estaEnAlerta, puedeCrear = inventario.puedeGestionarProductos(rol),
                        buscar = inventario::actualizarBusqueda, filtrar = inventario::filtrarPorCategoria,
                        abrir = { nav.navigate(Rutas.Detalle.crear(it)) },
                        crear = {
                            inventario.nuevoFormulario()
                            nav.navigate(Rutas.Formulario.ruta)
                        },
                    )
                }
                composable(Rutas.Detalle.ruta) { destino ->
                    val codigo = destino.arguments?.getString("codigo").orEmpty()
                    val producto = productos.find { it.codigo == codigo }
                    val historial by remember(codigo) { inventario.historial(codigo) }.collectAsStateWithLifecycle(emptyList())
                    PantallaDetalleProducto(
                        producto = producto, historial = historial,
                        enAlerta = producto?.let(inventario::estaEnAlerta) ?: false,
                        puedeEditar = inventario.puedeGestionarProductos(rol),
                        registrar = {
                            inventario.nuevoMovimiento(codigo)
                            nav.navigate(Rutas.Movimiento.ruta) { launchSingleTop = true }
                        },
                        editar = {
                            inventario.editarProducto(codigo)
                            nav.navigate(Rutas.Formulario.ruta)
                        },
                        volver = { nav.popBackStack() },
                    )
                }
                composable(Rutas.Formulario.ruta) {
                    if (inventario.puedeGestionarProductos(rol)) PantallaFormularioProducto(
                        formulario, categorias,
                        EventosFormularioProducto(
                            codigo = inventario::actualizarCodigo, nombre = inventario::actualizarNombre,
                            categoria = inventario::seleccionarCategoria, precio = inventario::actualizarPrecio,
                            stockMinimo = inventario::actualizarStockMinimo, descripcion = inventario::actualizarDescripcion,
                            tipo = inventario::actualizarTipo, detalle = inventario::actualizarDetalle,
                            guardar = { if (inventario.guardarProducto(rol)) nav.popBackStack() },
                            volver = { nav.popBackStack() },
                        ),
                    )
                    else Text("Acceso reservado al administrador.", Modifier.padding(20.dp))
                }
                composable(Rutas.Movimiento.ruta) {
                    PantallaMovimiento(
                        formularioMovimiento, productos, inventario.tiposPermitidos(rol), inventario::estaEnAlerta,
                        EventosMovimiento(
                            producto = inventario::seleccionarProductoMovimiento, tipo = inventario::seleccionarTipoMovimiento,
                            cantidad = inventario::actualizarCantidad, motivo = inventario::actualizarMotivo,
                            codigoLeido = inventario::codigoLeido, lectorNoDisponible = inventario::lectorNoDisponible,
                            registrar = { inventario.registrarMovimiento(usuarioActivo) },
                            confirmarAjuste = { inventario.confirmarAjuste(usuarioActivo) },
                            cancelarAjuste = inventario::cancelarAjuste,
                        ),
                    )
                }
                composable(Rutas.Alertas.ruta) {
                    if (inventario.puedeVerAlertas(rol)) PantallaAlertas(alertas) { nav.navigate(Rutas.Detalle.crear(it)) }
                    else Text("Este perfil no tiene acceso a las alertas.", Modifier.padding(20.dp))
                }
                composable(Rutas.Feriados.ruta) {
                    if (inventario.puedeVerAlertas(rol)) PantallaFeriadosConectada(productosEnAlerta = alertas.size)
                    else Text("Este perfil no tiene acceso al calendario de reposición.", Modifier.padding(20.dp))
                }
                composable(Rutas.Usuarios.ruta) {
                    val sesionActual = estadoSesion.sesion
                    if (sesionActual != null && rol == Rol.ADMINISTRADOR) {
                        val gestion: UsuariosViewModel = viewModel {
                            UsuariosViewModel(usuariosRepo, sesionActual, sesion::invalidar)
                        }
                        PantallaUsuarios(sesionActual.cuenta.id, gestion) { nav.popBackStack() }
                    }
                }
            }
        }
    }
}

private data class DestinoMenu(val destino: Rutas, val etiqueta: String, val icono: ImageVector, val color: Color)

/**
 * Catálogo, Movimiento y Alertas (mapa de navegación de la Guía 10). Alertas solo para inventario y administrador (RF-09).
 * Cada sección tiene su color para reconocerla de un vistazo; Alertas usa el rojo reservado para stock bajo.
 */
@Composable
private fun MenuInferior(nav: NavHostController, ruta: String?, verAlertas: Boolean) {
    val rojoAlerta = MaterialTheme.colorScheme.error
    val destinos = buildList {
        add(DestinoMenu(Rutas.Catalogo, "Catálogo", Icons.AutoMirrored.Filled.List, ColoresKaiju.catalogo))
        add(DestinoMenu(Rutas.Movimiento, "Movimiento", Icons.Default.Refresh, ColoresKaiju.movimiento))
        if (verAlertas) add(DestinoMenu(Rutas.Alertas, "Alertas", Icons.Default.Warning, rojoAlerta))
        if (verAlertas) add(DestinoMenu(Rutas.Feriados, "Feriados", Icons.Default.DateRange, ColoresKaiju.exito))
    }
    NavigationBar {
        destinos.forEach { (destino, etiqueta, icono, color) ->
            NavigationBarItem(
                selected = ruta == destino.ruta,
                onClick = {
                    // Cada pestaña parte limpia desde el Catálogo: no se guardan ni restauran las pantallas
                    // abiertas encima (Detalle, Movimiento), así "Catálogo" siempre vuelve al catálogo.
                    nav.navigate(destino.ruta) {
                        popUpTo(Rutas.Catalogo.ruta)
                        launchSingleTop = true
                    }
                },
                icon = { Icon(icono, contentDescription = null) },
                label = { Text(etiqueta) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = color, selectedTextColor = color, indicatorColor = color.copy(alpha = 0.18f),
                    unselectedIconColor = color.copy(alpha = 0.75f), unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

private fun irALogin(nav: NavHostController) {
    nav.navigate(Rutas.Login.ruta) {
        popUpTo(nav.graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

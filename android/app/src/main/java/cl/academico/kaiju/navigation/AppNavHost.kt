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
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.*
import cl.academico.kaiju.domain.ReglasInventario
import cl.academico.kaiju.feriados.data.FeriadosModulo
import cl.academico.kaiju.feriados.ui.PantallaFeriadosConectada
import cl.academico.kaiju.feriados.viewmodel.FeriadosViewModel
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
import cl.academico.kaiju.viewmodel.AlertasViewModel
import cl.academico.kaiju.viewmodel.CatalogoViewModel
import cl.academico.kaiju.viewmodel.Confirmacion
import cl.academico.kaiju.viewmodel.DetalleProductoViewModel
import cl.academico.kaiju.viewmodel.FormularioProductoViewModel
import cl.academico.kaiju.viewmodel.InventarioViewModelFactory
import cl.academico.kaiju.viewmodel.LoginViewModel
import cl.academico.kaiju.viewmodel.MovimientoViewModel
import kotlinx.coroutines.launch

/**
 * NavHost y menú inferior. Cada destino recibe su propio ViewModel (un ViewModel por pantalla):
 * Login, Catálogo, Detalle, Formulario, Movimiento, Alertas, Feriados y Usuarios.
 *
 * Dónde vive cada uno:
 * - Login, Formulario y Movimiento viven con la Activity: la sesión, lo escrito en un formulario y los
 *   guardados en curso sobreviven al cambiar de pestaña o al cerrar la pantalla.
 * - Catálogo, Detalle, Alertas, Feriados y Usuarios viven con su entrada del NavHost: solo leen datos.
 * Las pantallas se hablan por la ruta (argumentos de navegación), no llamándose entre ViewModels.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavHost(
    fabrica: InventarioViewModelFactory = rememberFabricaInventario(),
    usuariosRepo: UsuariosRepository = UsuariosModulo.repositorio,
    login: LoginViewModel = viewModel { LoginViewModel(usuariosRepo) },
) {
    val contexto = LocalContext.current
    // Dueño de los ViewModels que viven con la Activity. Se lee aquí: dentro de un destino sería la entrada del NavHost.
    val propietario = checkNotNull(LocalViewModelStoreOwner.current) { "AppNavHost necesita un ViewModelStoreOwner." }

    val estadoSesion by login.estado.collectAsStateWithLifecycle()

    // NavHost conserva las funciones de sus destinos. Leyendo la sesión como estado,
    // esos destinos reciben el perfil que inicia sesión o cambia de cuenta.
    val usuarioActivo by remember { derivedStateOf { estadoSesion.sesion?.cuenta?.usuario } }
    val rol by remember { derivedStateOf { usuarioActivo?.rol } }
    val usuario = usuarioActivo
    val nav = rememberNavController()
    val ruta = nav.currentBackStackEntryAsState().value?.destination?.route
    val snackbar = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()

    // La navegación puede restaurarse después de cerrar el proceso pero la sesión vive en memoria.
    LaunchedEffect(usuario, ruta) {
        if (usuario == null && ruta != null && ruta != Rutas.Login.ruta) irALogin(nav)
        if (usuario != null && ruta == Rutas.Login.ruta) {
            nav.navigate(Rutas.Catalogo.ruta) { popUpTo(Rutas.Login.ruta) { inclusive = true } }
        }
    }

    // Snackbar de confirmación. Se lanza en el alcance de la app (no en el de la pantalla) para que siga visible
    // aunque la pantalla se cierre al guardar.
    val avisar: (Confirmacion) -> Unit = { confirmacion ->
        alcance.launch {
            val codigo = confirmacion.codigoParaEntrada
            // Un producto nuevo nace con 0 unidades: se ofrece ir directo a registrar su entrada.
            val resultado = snackbar.showSnackbar(
                confirmacion.mensaje, actionLabel = codigo?.let { "Registrar entrada" },
                duration = if (codigo != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (resultado == SnackbarResult.ActionPerformed && codigo != null) {
                nav.navigate(Rutas.Movimiento.crear(codigo, TipoMovimiento.ENTRADA)) { launchSingleTop = true }
            }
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
                        // El formulario de movimiento se limpia solo al abrirse con otra sesión (MovimientoViewModel.abrir).
                        IconButton(onClick = login::cerrarSesion) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                        }
                    },
                )
            },
            bottomBar = { if (usuario != null) MenuInferior(nav, ruta, ReglasInventario.puedeVerAlertas(rol)) },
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
                // Login: LoginViewModel
                composable(Rutas.Login.ruta) {
                    PantallaLogin(estadoSesion, login::ingresar)
                }

                // Catálogo: CatalogoViewModel
                composable(Rutas.Catalogo.ruta) {
                    val vm: CatalogoViewModel = viewModel(factory = fabrica)
                    val productos by vm.productos.collectAsStateWithLifecycle()
                    val catalogo by vm.catalogo.collectAsStateWithLifecycle()
                    val categorias by vm.categorias.collectAsStateWithLifecycle()
                    val filtro by vm.filtro.collectAsStateWithLifecycle()
                    val enAlerta by vm.enAlerta.collectAsStateWithLifecycle()
                    PantallaCatalogo(
                        productos = catalogo, total = productos.size, enAlerta = enAlerta, filtro = filtro,
                        categorias = categorias,
                        alerta = vm::estaEnAlerta, puedeCrear = vm.puedeCrear(rol),
                        buscar = vm::actualizarBusqueda, filtrar = vm::filtrarPorCategoria,
                        abrir = { nav.navigate(Rutas.Detalle.crear(it)) },
                        crear = { nav.navigate(Rutas.Formulario.crear()) },
                    )
                }

                // Detalle: DetalleProductoViewModel (uno por producto abierto)
                composable(Rutas.Detalle.ruta) { destino ->
                    val codigo = destino.arguments?.getString("codigo").orEmpty()
                    val vm: DetalleProductoViewModel = viewModel { DetalleProductoViewModel(fabrica.repositorio, codigo) }
                    val producto by vm.producto.collectAsStateWithLifecycle()
                    val historial by vm.historial.collectAsStateWithLifecycle()
                    val enAlerta by vm.enAlerta.collectAsStateWithLifecycle()
                    PantallaDetalleProducto(
                        producto = producto, historial = historial, enAlerta = enAlerta,
                        puedeEditar = vm.puedeEditar(rol),
                        registrar = { nav.navigate(Rutas.Movimiento.crear(codigo)) { launchSingleTop = true } },
                        editar = { nav.navigate(Rutas.Formulario.crear(codigo)) },
                        volver = { nav.popBackStack() },
                    )
                }

                // Formulario: FormularioProductoViewModel (sin código crea; con código edita)
                composable(
                    Rutas.Formulario.ruta,
                    arguments = listOf(navArgument("codigo") { type = NavType.StringType; nullable = true; defaultValue = null }),
                ) { destino ->
                    val vm: FormularioProductoViewModel = viewModel(viewModelStoreOwner = propietario, factory = fabrica)
                    if (vm.puedeGestionar(rol)) {
                        val codigoEditar = destino.arguments?.getString("codigo")
                        LaunchedEffect(destino.id) { vm.abrir(destino.id, codigoEditar) }
                        val formulario by vm.formulario.collectAsStateWithLifecycle()
                        val categorias by vm.categorias.collectAsStateWithLifecycle()
                        PantallaFormularioProducto(
                            formulario, categorias,
                            EventosFormularioProducto(
                                codigo = vm::actualizarCodigo, nombre = vm::actualizarNombre,
                                categoria = vm::seleccionarCategoria, precio = vm::actualizarPrecio,
                                stockMinimo = vm::actualizarStockMinimo, descripcion = vm::actualizarDescripcion,
                                tipo = vm::actualizarTipo, detalle = vm::actualizarDetalle,
                                guardar = {
                                    if (vm.guardarProducto(rol)) {
                                        // La confirmación se entrega antes de cerrar: esta pantalla desaparece al volver.
                                        vm.confirmacion.value?.let(avisar)
                                        vm.confirmacionMostrada()
                                        nav.popBackStack()
                                    }
                                },
                                volver = { nav.popBackStack() },
                            ),
                        )
                    }
                    else Text("Acceso reservado al administrador.", Modifier.padding(20.dp))
                }

                // Movimiento: MovimientoViewModel (con código y tipo se abre con el producto ya elegido)
                composable(
                    Rutas.Movimiento.ruta,
                    arguments = listOf(
                        navArgument("codigo") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("tipo") { type = NavType.StringType; nullable = true; defaultValue = null },
                    ),
                ) { destino ->
                    val vm: MovimientoViewModel = viewModel(viewModelStoreOwner = propietario, factory = fabrica)
                    val codigoInicial = destino.arguments?.getString("codigo")
                    val tipoInicial = destino.arguments?.getString("tipo")
                        ?.let { nombre -> TipoMovimiento.entries.firstOrNull { it.name == nombre } }
                    LaunchedEffect(destino.id, usuarioActivo?.id) {
                        vm.abrir(destino.id, usuarioActivo?.id, codigoInicial, tipoInicial)
                    }
                    val formulario by vm.formulario.collectAsStateWithLifecycle()
                    val productos by vm.productos.collectAsStateWithLifecycle()
                    val confirmacion by vm.confirmacion.collectAsStateWithLifecycle()
                    val avisoStockBajo by vm.avisoStockBajo.collectAsStateWithLifecycle()
                    LaunchedEffect(confirmacion) {
                        confirmacion?.let {
                            avisar(it)
                            vm.confirmacionMostrada()
                        }
                    }
                    LaunchedEffect(avisoStockBajo) {
                        avisoStockBajo?.let {
                            NotificacionesStock.mostrar(contexto, it)
                            vm.avisoAtendido()
                        }
                    }
                    PantallaMovimiento(
                        formulario, productos, vm.tiposPermitidos(rol), vm::estaEnAlerta,
                        EventosMovimiento(
                            producto = vm::seleccionarProducto, tipo = vm::seleccionarTipo,
                            cantidad = vm::actualizarCantidad, motivo = vm::actualizarMotivo,
                            codigoLeido = vm::codigoLeido, lectorNoDisponible = vm::lectorNoDisponible,
                            registrar = { vm.registrarMovimiento(usuarioActivo) },
                            confirmarAjuste = { vm.confirmarAjuste(usuarioActivo) },
                            cancelarAjuste = vm::cancelarAjuste,
                        ),
                    )
                }

                // Alertas: AlertasViewModel
                composable(Rutas.Alertas.ruta) {
                    val vm: AlertasViewModel = viewModel(factory = fabrica)
                    if (vm.puedeVerAlertas(rol)) {
                        val alertas by vm.alertas.collectAsStateWithLifecycle()
                        PantallaAlertas(alertas) { nav.navigate(Rutas.Detalle.crear(it)) }
                    }
                    else Text("Este perfil no tiene acceso a las alertas.", Modifier.padding(20.dp))
                }

                // Feriados: FeriadosViewModel (el conteo de productos en alerta le llega inyectado)
                composable(Rutas.Feriados.ruta) {
                    if (ReglasInventario.puedeVerAlertas(rol)) {
                        val vm: FeriadosViewModel = viewModel {
                            FeriadosViewModel(FeriadosModulo.repositorio, alertas = fabrica.conteoEnAlerta())
                        }
                        PantallaFeriadosConectada(vm)
                    }
                    else Text("Este perfil no tiene acceso al calendario de reposición.", Modifier.padding(20.dp))
                }

                // Usuarios: UsuariosViewModel
                composable(Rutas.Usuarios.ruta) {
                    val sesionActual = estadoSesion.sesion
                    if (sesionActual != null && rol == Rol.ADMINISTRADOR) {
                        val gestion: UsuariosViewModel = viewModel {
                            UsuariosViewModel(usuariosRepo, sesionActual, login::invalidar)
                        }
                        PantallaUsuarios(sesionActual.cuenta.id, gestion) { nav.popBackStack() }
                    }
                }
            }
        }
    }
}

/** Fábrica de los ViewModels de inventario sobre la base de datos real (una por composición). */
@Composable
internal fun rememberFabricaInventario(): InventarioViewModelFactory {
    val contexto = LocalContext.current
    return remember(contexto) { InventarioViewModelFactory(contexto) }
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
                    nav.navigate(destino.inicio) {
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

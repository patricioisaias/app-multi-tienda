package com.example.multitienda.ui.navigation

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.multitienda.data.local.AppDatabase
import com.example.multitienda.data.remote.RetrofitClient
import com.example.multitienda.data.repository.TiendaRepository
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.util.BexFeedbackBus
import com.example.multitienda.ui.screens.admin.AdminCategoriasScreen
import com.example.multitienda.ui.screens.admin.AdminUsuariosScreen
import com.example.multitienda.ui.screens.auth.LoginScreen
import com.example.multitienda.ui.screens.auth.RecuperarPasswordScreen
import com.example.multitienda.ui.screens.auth.RegistroUsuarioScreen
import com.example.multitienda.ui.screens.auth.SplashScreen
import com.example.multitienda.ui.screens.gerencial.AdminTiendasScreen
import com.example.multitienda.ui.screens.gerencial.AlertasQuiebreScreen
import com.example.multitienda.ui.screens.gerencial.DashboardGerencialScreen
import com.example.multitienda.ui.screens.gerencial.DeclararReposicionScreen
import com.example.multitienda.ui.screens.gerencial.ExportarReportesScreen
import com.example.multitienda.ui.screens.home.EditarPerfilScreen
import com.example.multitienda.ui.screens.home.MenuPrincipalScreen
import com.example.multitienda.ui.screens.home.PerfilUsuarioScreen
import com.example.multitienda.ui.screens.home.SeleccionTiendaScreen
import com.example.multitienda.ui.screens.inventario.DiferenciasStockScreen
import com.example.multitienda.ui.screens.inventario.SolicitudesBodegaScreen
import com.example.multitienda.ui.screens.operador.FormularioAjusteScreen
import com.example.multitienda.ui.screens.operador.ResumenMovimientoScreen
import com.example.multitienda.ui.screens.scanner.EntradaManualCodigoScreen
import com.example.multitienda.ui.screens.scanner.ResultadoScannerScreen
import com.example.multitienda.ui.screens.scanner.ScannerScreen

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val navController = rememberNavController()
    var tiendaActual by rememberSaveable { mutableStateOf("Bodega Pudahuel (Central)") }
    var usuarioActual by rememberSaveable { mutableStateOf("Usuario") }
    var rolActual by rememberSaveable { mutableStateOf("Operador") }

    val tiendas by TiendaRepository.tiendas.collectAsState()
    val movimientoDao = remember(context) { AppDatabase.getDatabase(context).movimientoDAO() }
    val solicitudesPendientes by movimientoDao.contarPendientes().collectAsState(initial = 0)

    // Cargar estado persistido de tiendas habilitadas y sincronizar con MS-1 al iniciar
    LaunchedEffect(Unit) {
        TiendaRepository.cargarTiendas(context)
        TiendaRepository.sincronizarDesdeServidor(context)
    }

    // Si la tienda actual fue suspendida por el Admin, reasignar a la primera tienda habilitada
    LaunchedEffect(tiendas, rolActual) {
        val perfil = PerfilAcceso.desdeRol(rolActual)
        if (!perfil.operaEnRedGlobal()) {
            tiendaActual = TiendaRepository.obtenerTiendaActivaValida(context, tiendaActual)
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppRoutes.SPLASH,
        enterTransition = {
            slideInHorizontally(animationSpec = tween(240)) { it / 5 } + fadeIn(tween(220))
        },
        exitTransition = {
            fadeOut(animationSpec = tween(180))
        },
        popEnterTransition = {
            slideInHorizontally(animationSpec = tween(240)) { -it / 5 } + fadeIn(tween(220))
        },
        popExitTransition = {
            slideOutHorizontally(animationSpec = tween(220)) { it / 5 } + fadeOut(tween(180))
        }
    ) {
        // 1. Splash Screen
        composable(AppRoutes.SPLASH) {
            SplashScreen(
                onNavigateToLogin = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        // 2. Login (el registro de usuarios es exclusivo del rol Admin)
        composable(AppRoutes.LOGIN) {
            LoginScreen(
                onLoginSuccess = { nombre, puesto, rol ->
                    usuarioActual = nombre
                    rolActual = rol.ifBlank { puesto }
                    val perfil = PerfilAcceso.desdeRol(rolActual)
                    tiendaActual = if (perfil.operaEnRedGlobal()) {
                        "Red Comercial Multi-Tienda"
                    } else {
                        TiendaRepository.obtenerTiendaActivaValida(context, tiendaActual)
                    }
                    navController.navigate(AppRoutes.MENU) {
                        popUpTo(AppRoutes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToRecuperar = {
                    navController.navigate(AppRoutes.RECUPERAR_PASSWORD)
                }
            )
        }

        // 2.1 Registro de Usuario (accesible solo desde Gestión de Usuarios del rol Admin)
        composable(AppRoutes.REGISTRO) {
            RegistroUsuarioScreen(
                onRegistroExitoso = {
                    navController.popBackStack()
                },
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // 2.2 Recuperación de Contraseña
        composable(AppRoutes.RECUPERAR_PASSWORD) {
            RecuperarPasswordScreen(
                onRecuperado = {
                    navController.popBackStack()
                },
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // 3. Selección de Tienda (Operador y Bodega eligen sucursal habilitada)
        composable(AppRoutes.TIENDAS) {
            SeleccionTiendaScreen(
                onTiendaSeleccionada = { tienda ->
                    tiendaActual = tienda
                    navController.navigate(AppRoutes.MENU) {
                        popUpTo(AppRoutes.TIENDAS) { inclusive = true }
                    }
                },
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // 4. Menú Principal Adaptativo por Perfil
        composable(AppRoutes.MENU) {
            MenuPrincipalScreen(
                usuario = usuarioActual,
                rol = rolActual,
                tiendaActiva = tiendaActual,
                solicitudesPendientes = solicitudesPendientes,
                onNavigateToScanner = {
                    navController.navigate(AppRoutes.SCANNER)
                },
                onNavigateToAjuste = {
                    navController.navigate(AppRoutes.ajuste("manual"))
                },
                onNavigateToConteo = {
                    navController.navigate(InventarioRoutes.CATALOGO)
                },
                onNavigateToCrearProducto = {
                    navController.navigate(InventarioRoutes.CREAR)
                },
                onNavigateToCatalogo = {
                    navController.navigate(InventarioRoutes.CATALOGO)
                },
                onNavigateToDiferencias = {
                    navController.navigate(AppRoutes.DIFERENCIAS_STOCK)
                },
                onNavigateToAlertas = {
                    navController.navigate("alertas")
                },
                onNavigateToDashboard = {
                    navController.navigate(AppRoutes.DASHBOARD)
                },
                onNavigateToSolicitudesBodega = {
                    navController.navigate(AppRoutes.SOLICITUDES_BODEGA)
                },
                onNavigateToAdminUsuarios = {
                    navController.navigate(AppRoutes.ADMIN_USUARIOS)
                },
                onNavigateToAdminCategorias = {
                    navController.navigate(AppRoutes.ADMIN_CATEGORIAS)
                },
                onNavigateToAdminTiendas = {
                    navController.navigate(AppRoutes.ADMIN_TIENDAS)
                },
                onNavigateToExportar = {
                    navController.navigate(AppRoutes.EXPORTAR_REPORTES)
                },
                onNavigateToPerfil = {
                    navController.navigate(AppRoutes.PERFIL)
                },
                onCambiarTienda = {
                    navController.navigate(AppRoutes.TIENDAS)
                }
            )
        }

        // 5. Formulario de Solicitud de Movimiento (EXCLUSIVO Operador -> Bodega)
        composable(
            route = AppRoutes.AJUSTE,
            arguments = listOf(navArgument("codigo") { type = NavType.StringType })
        ) { backStackEntry ->
            val perfil = PerfilAcceso.desdeRol(rolActual)
            if (!perfil.puedeSolicitarMovimientos()) {
                LaunchedEffect(Unit) {
                    BexFeedbackBus.mostrarError("Solo el perfil Operador envía solicitudes a bodega. Usa Modificar Stock directamente.")
                    navController.popBackStack()
                }
            } else {
                val codigoArg = backStackEntry.arguments?.getString("codigo") ?: ""
                val codigoLimpio = if (codigoArg == "manual") "" else codigoArg

                FormularioAjusteScreen(
                    codigoInicial = codigoLimpio,
                    tienda = tiendaActual,
                    solicitante = usuarioActual,
                    onAbrirScanner = {
                        navController.navigate(AppRoutes.SCANNER)
                    },
                    onAjusteConfirmado = { codigo, tipo, cantidad, motivo ->
                        val motivoSeguro = if (motivo.isBlank()) "SinObservacion" else motivo
                        navController.navigate(
                            AppRoutes.resumen(codigo, tipo, cantidad, motivoSeguro)
                        )
                    },
                    onVolver = {
                        navController.popBackStack()
                    }
                )
            }
        }

        // 6. Resumen de Solicitud Enviada
        composable(
            route = AppRoutes.RESUMEN,
            arguments = listOf(
                navArgument("codigo") { type = NavType.StringType },
                navArgument("tipo") { type = NavType.StringType },
                navArgument("cantidad") { type = NavType.IntType },
                navArgument("motivo") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val codigo = Uri.decode(backStackEntry.arguments?.getString("codigo") ?: "")
            val tipo = Uri.decode(backStackEntry.arguments?.getString("tipo") ?: "")
            val cantidad = backStackEntry.arguments?.getInt("cantidad") ?: 0
            val motivoRaw = Uri.decode(backStackEntry.arguments?.getString("motivo") ?: "")
            val motivo = if (motivoRaw == "SinObservacion") "" else motivoRaw

            ResumenMovimientoScreen(
                codigo = codigo,
                tipo = tipo,
                cantidad = cantidad,
                motivo = motivo,
                tienda = tiendaActual,
                onNuevoAjuste = {
                    navController.navigate(AppRoutes.ajuste("manual")) {
                        popUpTo(AppRoutes.MENU)
                    }
                },
                onVolverMenu = {
                    navController.navigate(AppRoutes.MENU) {
                        popUpTo(AppRoutes.MENU) { inclusive = true }
                    }
                }
            )
        }

        // 7. Perfil de Usuario
        composable(AppRoutes.PERFIL) {
            val perfil = PerfilAcceso.desdeRol(rolActual)
            PerfilUsuarioScreen(
                usuario = usuarioActual,
                rol = rolActual,
                tienda = tiendaActual,
                onEditarPerfil = {
                    navController.navigate(AppRoutes.EDITAR_PERFIL)
                },
                onCambiarTienda = {
                    if (perfil.puedeAdministrarTiendas()) {
                        navController.navigate(AppRoutes.ADMIN_TIENDAS)
                    } else if (perfil.puedeSeleccionarTienda()) {
                        navController.navigate(AppRoutes.TIENDAS)
                    }
                },
                onCerrarSesion = {
                    RetrofitClient.limpiarSesion()
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // 7.1 Modificación de Perfil
        composable(AppRoutes.EDITAR_PERFIL) {
            EditarPerfilScreen(
                nombreActual = usuarioActual,
                rolActual = rolActual,
                onPerfilActualizado = { nuevoNombre, nuevoPuesto ->
                    usuarioActual = nuevoNombre
                    rolActual = nuevoPuesto
                    val perfilNuevo = PerfilAcceso.desdeRol(nuevoPuesto)
                    tiendaActual = if (perfilNuevo.operaEnRedGlobal()) {
                        "Red Comercial Multi-Tienda"
                    } else {
                        TiendaRepository.obtenerTiendaActivaValida(context, tiendaActual)
                    }
                },
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // --- Catálogo y Persistencia Room (lambdas reactivas para evitar estado congelado en NavGraph) ---
        inventarioNavGraph(
            navController = navController,
            obtenerTienda = { tiendaActual },
            obtenerRol = { rolActual },
            obtenerUsuario = { usuarioActual }
        )

        // --- Gestión de Usuarios (Exclusivo Admin) ---
        composable(AppRoutes.ADMIN_USUARIOS) {
            AdminUsuariosScreen(
                onAgregarUsuario = {
                    navController.navigate(AppRoutes.REGISTRO)
                },
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // --- Gestión de Categorías (Exclusivo Admin) ---
        composable(AppRoutes.ADMIN_CATEGORIAS) {
            AdminCategoriasScreen(
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // --- Solicitudes de Movimientos y Reposición (Exclusivo Encargado de Bodega) ---
        composable(AppRoutes.SOLICITUDES_BODEGA) {
            SolicitudesBodegaScreen(
                usuarioActual = usuarioActual,
                sucursalActivaId = Branch.resolverIdDesdeNombre(tiendaActual),
                sucursalActivaNombre = tiendaActual,
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // --- Recursos Nativos, Scanner y Gerencial ---

        // Scanner con CameraX y Google ML Kit
        composable(AppRoutes.SCANNER) {
            ScannerScreen(
                onCodigoDetectado = { codigo ->
                    val codigoEncoded = Uri.encode(codigo)
                    navController.navigate("scan_result/$codigoEncoded") {
                        popUpTo(AppRoutes.SCANNER) { inclusive = true }
                    }
                },
                onNavigateToManual = {
                    navController.navigate("scanner_manual")
                },
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // Resultado de Escaneo con Vibración Háptica y Consulta Room
        composable(
            route = "scan_result/{codigo}",
            arguments = listOf(navArgument("codigo") { type = NavType.StringType })
        ) { backStackEntry ->
            val codigo = Uri.decode(backStackEntry.arguments?.getString("codigo") ?: "")
            ResultadoScannerScreen(
                codigo = codigo,
                rol = rolActual,
                tiendaActiva = tiendaActual,
                onAjustarStock = { cod ->
                    val codEncoded = Uri.encode(cod)
                    navController.navigate("ajuste/$codEncoded")
                },
                onModificarStockDirecto = { idProducto, sucursalId ->
                    navController.navigate(InventarioRoutes.modificarStock(idProducto, sucursalId))
                },
                onEscanearOtro = {
                    navController.navigate("scanner") {
                        popUpTo("scan_result/{codigo}") { inclusive = true }
                    }
                },
                onVolverMenu = {
                    navController.navigate(AppRoutes.MENU) {
                        popUpTo(AppRoutes.MENU) { inclusive = true }
                    }
                }
            )
        }

        // Entrada Manual de Código de Barras
        composable("scanner_manual") {
            EntradaManualCodigoScreen(
                onCodigoIngresado = { codigo ->
                    val codigoEncoded = Uri.encode(codigo)
                    navController.navigate("scan_result/$codigoEncoded") {
                        popUpTo("scanner_manual") { inclusive = true }
                    }
                },
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // Dashboard Gerencial (solo CLP + acceso a Exportar Reportes)
        composable(AppRoutes.DASHBOARD) {
            DashboardGerencialScreen(
                usuario = usuarioActual,
                rolActual = rolActual,
                onNavigateToExportar = {
                    navController.navigate(AppRoutes.EXPORTAR_REPORTES)
                },
                onVolver = {
                    navController.popBackStack()
                },
                onCerrarSesion = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // Alertas de Quiebre de Stock (por sucursal activa; Operador solicita reposición, Bodega/Admin modifica directo)
        composable("alertas") {
            val perfil = PerfilAcceso.desdeRol(rolActual)
            val sucursalActivaId = if (perfil.operaEnRedGlobal()) null else Branch.resolverIdDesdeNombre(tiendaActual)
            AlertasQuiebreScreen(
                sucursalActivaId = sucursalActivaId,
                sucursalActivaNombre = tiendaActual,
                onDeclararReposicion = { id, branchId ->
                    if (perfil.puedeModificarStockDirecto()) {
                        navController.navigate(InventarioRoutes.modificarStock(id, branchId))
                    } else {
                        navController.navigate("reposicion/$id")
                    }
                },
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // Solicitar Reposición (EXCLUSIVO Operador -> envía solicitud PENDIENTE a Bodega)
        composable(
            route = "reposicion/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val prodId = backStackEntry.arguments?.getInt("id") ?: 0
            val perfil = PerfilAcceso.desdeRol(rolActual)
            if (!perfil.puedeSolicitarMovimientos()) {
                val sucursalId = Branch.resolverIdDesdeNombre(tiendaActual)
                LaunchedEffect(Unit) {
                    navController.navigate(InventarioRoutes.modificarStock(prodId, sucursalId)) {
                        popUpTo("reposicion/{id}") { inclusive = true }
                    }
                }
            } else {
                DeclararReposicionScreen(
                    productoId = prodId,
                    tiendaActiva = tiendaActual,
                    solicitante = usuarioActual,
                    onVolver = {
                        navController.popBackStack()
                    }
                )
            }
        }

        // Administración de Tiendas (Exclusivo Admin)
        composable(AppRoutes.ADMIN_TIENDAS) {
            AdminTiendasScreen(
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // Exportar Reportes (Exclusivo Gerencial)
        composable(AppRoutes.EXPORTAR_REPORTES) {
            ExportarReportesScreen(
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        // Control de Diferencias de Inventario y Bajo Stock Mínimo (por sucursal activa)
        composable(AppRoutes.DIFERENCIAS_STOCK) {
            val perfil = PerfilAcceso.desdeRol(rolActual)
            val sucursalActivaId = if (perfil.operaEnRedGlobal()) null else Branch.resolverIdDesdeNombre(tiendaActual)
            DiferenciasStockScreen(
                sucursalActivaId = sucursalActivaId,
                sucursalActivaNombre = tiendaActual,
                onRectificar = { id, branchId ->
                    navController.navigate(InventarioRoutes.modificarStock(id, branchId))
                },
                onVolver = {
                    navController.popBackStack()
                }
            )
        }
    }
}

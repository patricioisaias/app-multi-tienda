package com.example.multitienda.ui.navigation

import android.net.Uri
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.PerfilAcceso
import com.example.multitienda.modelo.PerfilAdmin
import com.example.multitienda.modelo.PerfilOperador
import com.example.multitienda.ui.screens.inventario.CatalogoProductosScreen
import com.example.multitienda.ui.screens.inventario.ConfirmarEliminarScreen
import com.example.multitienda.ui.screens.inventario.ConteoFisicoScreen
import com.example.multitienda.ui.screens.inventario.CrearProductoScreen
import com.example.multitienda.ui.screens.inventario.DetalleProductoScreen
import com.example.multitienda.ui.screens.inventario.EditarProductoScreen
import com.example.multitienda.ui.screens.inventario.HistorialMovimientosScreen
import com.example.multitienda.ui.screens.inventario.ModificarStockScreen
import com.example.multitienda.util.BexFeedbackBus

object InventarioRoutes {
    const val CATALOGO = "inventario/catalogo"
    const val CREAR = "inventario/crear"
    const val HISTORIAL = "inventario/historial"
    const val DETALLE = "inventario/detalle/{id}"
    const val EDITAR = "inventario/editar/{id}"
    const val ELIMINAR = "inventario/eliminar/{id}"
    const val CONTEO = "inventario/conteo/{id}/{sucursalId}"
    const val MODIFICAR_STOCK = "inventario/modificar_stock/{id}/{sucursalId}"

    fun detalle(id: Int) = "inventario/detalle/$id"
    fun editar(id: Int) = "inventario/editar/$id"
    fun eliminar(id: Int) = "inventario/eliminar/$id"
    fun conteo(id: Int, sucursalId: String = Branch.ID_PUDAHUEL) =
        "inventario/conteo/$id/${Uri.encode(sucursalId.ifBlank { Branch.ID_PUDAHUEL })}"
    fun modificarStock(id: Int, sucursalId: String = Branch.ID_PUDAHUEL) =
        "inventario/modificar_stock/$id/${Uri.encode(sucursalId.ifBlank { Branch.ID_PUDAHUEL })}"
}

fun NavGraphBuilder.inventarioNavGraph(
    navController: NavHostController,
    obtenerTienda: () -> String,
    obtenerRol: () -> String,
    obtenerUsuario: () -> String
) {
    composable(InventarioRoutes.CATALOGO) {
        val rolActual = obtenerRol()
        val tiendaActual = obtenerTienda()
        val perfil = PerfilAcceso.desdeRol(rolActual)

        CatalogoProductosScreen(
            rol = rolActual,
            tiendaActiva = tiendaActual,
            onProductoClick = { item ->
                when {
                    // Operador: único perfil que envía solicitudes de movimiento al encargado de bodega
                    perfil is PerfilOperador -> {
                        navController.navigate(AppRoutes.ajuste(item.codigoBarras))
                    }
                    // Encargado de Bodega y Administrador: navegan directamente a Modificar Stock de esa sucursal
                    perfil.puedeModificarStockDirecto() -> {
                        navController.navigate(
                            InventarioRoutes.modificarStock(item.productoId, item.sucursalId)
                        )
                    }
                    else -> {
                        navController.navigate(InventarioRoutes.detalle(item.productoId))
                    }
                }
            },
            onVerDetalleProducto = if (perfil is PerfilAdmin) {
                { item -> navController.navigate(InventarioRoutes.detalle(item.productoId)) }
            } else {
                null
            },
            onCrearProducto = {
                navController.navigate(InventarioRoutes.CREAR)
            },
            onVerHistorial = {
                navController.navigate(InventarioRoutes.HISTORIAL)
            },
            onVolver = { navController.popBackStack() }
        )
    }

    composable(
        route = InventarioRoutes.MODIFICAR_STOCK,
        arguments = listOf(
            navArgument("id") { type = NavType.IntType },
            navArgument("sucursalId") { type = NavType.StringType }
        )
    ) { backStackEntry ->
        val id = backStackEntry.arguments?.getInt("id") ?: 0
        val sucursalId = Uri.decode(backStackEntry.arguments?.getString("sucursalId") ?: Branch.ID_PUDAHUEL)
        val rolActual = obtenerRol()
        val usuarioActual = obtenerUsuario()
        val perfil = PerfilAcceso.desdeRol(rolActual)

        // Guardia de autorización estricta: solo Encargado de Bodega y Administrador pueden modificar stock
        if (!perfil.puedeModificarStockDirecto()) {
            LaunchedEffect(Unit) {
                BexFeedbackBus.mostrarError("No tienes autorización para modificar stock directamente.")
                navController.popBackStack()
            }
        } else {
            ModificarStockScreen(
                productoId = id,
                sucursalId = sucursalId,
                rol = rolActual,
                usuarioActual = usuarioActual,
                onVerDetalleProducto = if (perfil is PerfilAdmin) {
                    { navController.navigate(InventarioRoutes.detalle(id)) }
                } else {
                    null
                },
                onGuardado = { navController.popBackStack() },
                onVolver = { navController.popBackStack() }
            )
        }
    }

    composable(
        route = InventarioRoutes.DETALLE,
        arguments = listOf(navArgument("id") { type = NavType.IntType })
    ) { backStackEntry ->
        val id = backStackEntry.arguments?.getInt("id") ?: 0
        val rolActual = obtenerRol()
        val tiendaActual = obtenerTienda()
        val sucursalDefault = Branch.resolverIdDesdeNombre(tiendaActual)

        DetalleProductoScreen(
            productoId = id,
            rol = rolActual,
            onEditar = { navController.navigate(InventarioRoutes.editar(it)) },
            onEliminar = { navController.navigate(InventarioRoutes.eliminar(it)) },
            onConteo = { navController.navigate(InventarioRoutes.conteo(it, sucursalDefault)) },
            onModificarStock = { prodId, branchId ->
                navController.navigate(InventarioRoutes.modificarStock(prodId, branchId))
            },
            onVolver = { navController.popBackStack() }
        )
    }

    composable(InventarioRoutes.CREAR) {
        CrearProductoScreen(
            tienda = obtenerTienda(),
            usuarioActual = obtenerUsuario(),
            onGuardado = { navController.popBackStack() },
            onVolver = { navController.popBackStack() }
        )
    }

    composable(
        route = InventarioRoutes.EDITAR,
        arguments = listOf(navArgument("id") { type = NavType.IntType })
    ) { backStackEntry ->
        val id = backStackEntry.arguments?.getInt("id") ?: 0
        EditarProductoScreen(
            productoId = id,
            tienda = obtenerTienda(),
            usuarioActual = obtenerUsuario(),
            onGuardado = { navController.popBackStack() },
            onVolver = { navController.popBackStack() }
        )
    }

    composable(
        route = InventarioRoutes.ELIMINAR,
        arguments = listOf(navArgument("id") { type = NavType.IntType })
    ) { backStackEntry ->
        val id = backStackEntry.arguments?.getInt("id") ?: 0
        ConfirmarEliminarScreen(
            productoId = id,
            onEliminado = {
                navController.popBackStack(InventarioRoutes.CATALOGO, inclusive = false)
            },
            onVolver = { navController.popBackStack() }
        )
    }

    composable(
        route = InventarioRoutes.CONTEO,
        arguments = listOf(
            navArgument("id") { type = NavType.IntType },
            navArgument("sucursalId") { type = NavType.StringType }
        )
    ) { backStackEntry ->
        val id = backStackEntry.arguments?.getInt("id") ?: 0
        val sucursalId = Uri.decode(backStackEntry.arguments?.getString("sucursalId") ?: Branch.ID_PUDAHUEL)
        val rolActual = obtenerRol()
        val esOperador = PerfilAcceso.desdeRol(rolActual) is PerfilOperador
        ConteoFisicoScreen(
            productoId = id,
            sucursalId = sucursalId,
            tienda = Branch.resolverNombreDesdeId(sucursalId),
            solicitante = obtenerUsuario(),
            requiereAprobacion = esOperador,
            onRegistrado = { navController.popBackStack() },
            onVolver = { navController.popBackStack() }
        )
    }

    composable(InventarioRoutes.HISTORIAL) {
        HistorialMovimientosScreen(
            onVolver = { navController.popBackStack() }
        )
    }
}

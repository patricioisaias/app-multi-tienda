package com.example.multitienda.ui.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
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
    const val CONTEO = "inventario/conteo/{id}"
    const val MODIFICAR_STOCK = "inventario/modificar_stock/{id}"

    fun detalle(id: Int) = "inventario/detalle/$id"
    fun editar(id: Int) = "inventario/editar/$id"
    fun eliminar(id: Int) = "inventario/eliminar/$id"
    fun conteo(id: Int) = "inventario/conteo/$id"
    fun modificarStock(id: Int) = "inventario/modificar_stock/$id"
}

fun NavGraphBuilder.inventarioNavGraph(
    navController: NavHostController,
    tienda: String = "",
    rol: String = "Bodega",
    usuario: String = ""
) {
    composable(InventarioRoutes.CATALOGO) {
        val perfil = PerfilAcceso.desdeRol(rol)
        CatalogoProductosScreen(
            rol = rol,
            onProductoClick = { producto ->
                when {
                    // Operador: único perfil que envía solicitudes de movimiento al encargado de bodega
                    perfil is PerfilOperador -> {
                        navController.navigate(AppRoutes.ajuste(producto.codigoBarras))
                    }
                    // Encargado de Bodega y Administrador: navegan directamente a Modificar Stock
                    perfil.puedeModificarStockDirecto() -> {
                        navController.navigate(InventarioRoutes.modificarStock(producto.id))
                    }
                    else -> {
                        navController.navigate(InventarioRoutes.detalle(producto.id))
                    }
                }
            },
            onVerDetalleProducto = if (perfil is PerfilAdmin) {
                { producto -> navController.navigate(InventarioRoutes.detalle(producto.id)) }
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
        arguments = listOf(navArgument("id") { type = NavType.IntType })
    ) { backStackEntry ->
        val id = backStackEntry.arguments?.getInt("id") ?: 0
        val perfil = PerfilAcceso.desdeRol(rol)
        // Guardia de autorización estricta: solo Encargado de Bodega y Administrador pueden modificar stock
        if (!perfil.puedeModificarStockDirecto()) {
            LaunchedEffect(Unit) {
                BexFeedbackBus.mostrarError("No tienes autorización para modificar stock directamente.")
                navController.popBackStack()
            }
        } else {
            ModificarStockScreen(
                productoId = id,
                tienda = tienda,
                rol = rol,
                usuarioActual = usuario,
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
        DetalleProductoScreen(
            productoId = id,
            rol = rol,
            onEditar = { navController.navigate(InventarioRoutes.editar(it)) },
            onEliminar = { navController.navigate(InventarioRoutes.eliminar(it)) },
            onConteo = { navController.navigate(InventarioRoutes.conteo(it)) },
            onModificarStock = { navController.navigate(InventarioRoutes.modificarStock(it)) },
            onVolver = { navController.popBackStack() }
        )
    }

    composable(InventarioRoutes.CREAR) {
        CrearProductoScreen(
            tienda = tienda,
            usuarioActual = usuario,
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
            tienda = tienda,
            usuarioActual = usuario,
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
        arguments = listOf(navArgument("id") { type = NavType.IntType })
    ) { backStackEntry ->
        val id = backStackEntry.arguments?.getInt("id") ?: 0
        val esOperador = PerfilAcceso.desdeRol(rol) is PerfilOperador
        ConteoFisicoScreen(
            productoId = id,
            tienda = tienda,
            solicitante = usuario,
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

package com.example.multitienda

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.example.multitienda.data.local.BranchDAO
import com.example.multitienda.data.local.BranchInventoryDAO
import com.example.multitienda.data.local.CategoriaDAO
import com.example.multitienda.data.local.MovimientoDAO
import com.example.multitienda.data.local.ProductoDAO
import com.example.multitienda.data.local.UsuarioDAO
import com.example.multitienda.data.remote.BranchInventoryRemotoDto
import com.example.multitienda.data.remote.BranchRemotoDto
import com.example.multitienda.data.remote.CategoriaApiService
import com.example.multitienda.data.remote.CategoriaRemotaDto
import com.example.multitienda.data.remote.CurrencyExchangeProvider
import com.example.multitienda.data.remote.ExternalCurrencyApiService
import com.example.multitienda.data.remote.ImagenUploadResponseDto
import com.example.multitienda.data.remote.InventarioSucursalApiService
import com.example.multitienda.data.remote.LoginRequestDto
import com.example.multitienda.data.remote.MindicadorDolarResponse
import com.example.multitienda.data.remote.MindicadorSerieDto
import com.example.multitienda.data.remote.MovimientoApiService
import com.example.multitienda.data.remote.MovimientoRequestDto
import com.example.multitienda.data.remote.OpenFoodFactsApiService
import com.example.multitienda.data.remote.OpenFoodFactsProductDto
import com.example.multitienda.data.remote.OpenFoodFactsResponseDto
import com.example.multitienda.data.remote.OpenFoodFactsSelectedImageVariantDto
import com.example.multitienda.data.remote.OpenFoodFactsSelectedImagesDto
import com.example.multitienda.data.remote.ProductoApiService
import com.example.multitienda.data.remote.ProductoRemotoDto
import com.example.multitienda.data.remote.TiendaRemotaDto
import com.example.multitienda.data.remote.UsuarioApiService
import com.example.multitienda.data.remote.UsuarioRemotoDto
import com.example.multitienda.data.repository.CategoriaRepository
import com.example.multitienda.data.repository.InventarioSucursalRepository
import com.example.multitienda.data.repository.MovimientoRepository
import com.example.multitienda.data.repository.ProductoExternoRepository
import com.example.multitienda.data.repository.ProductoRepository
import com.example.multitienda.data.repository.ResultadoAutenticacion
import com.example.multitienda.data.repository.ResultadoCategoria
import com.example.multitienda.data.repository.ResultadoProductoExterno
import com.example.multitienda.data.repository.TiendaRepository
import com.example.multitienda.data.repository.UsuarioRepository
import com.example.multitienda.modelo.Branch
import com.example.multitienda.modelo.BranchInventory
import com.example.multitienda.modelo.Categoria
import com.example.multitienda.modelo.InventarioSucursalDetalle
import com.example.multitienda.modelo.Movimiento
import com.example.multitienda.modelo.Producto
import com.example.multitienda.modelo.Usuario
import com.example.multitienda.util.MainDispatcherRule
import com.example.multitienda.viewmodel.AdminCategoriasViewModel
import com.example.multitienda.viewmodel.AdminUsuariosViewModel
import com.example.multitienda.viewmodel.CategoriaConConteo
import com.example.multitienda.viewmodel.AjusteViewModel
import com.example.multitienda.viewmodel.DashboardViewModel
import com.example.multitienda.viewmodel.EditarPerfilViewModel
import com.example.multitienda.viewmodel.FiltroDashboardBi
import com.example.multitienda.viewmodel.HistorialViewModel
import com.example.multitienda.viewmodel.PeriodoDashboard
import com.example.multitienda.viewmodel.ProductoViewModel
import com.example.multitienda.viewmodel.RecuperarPasswordViewModel
import com.example.multitienda.viewmodel.ReposicionViewModel
import com.example.multitienda.viewmodel.SolicitudesBodegaViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import retrofit2.Response

/**
 * Suite 3 (adaptada del DOCX 2): JUnit 4 + MockK + JaCoCo.
 *
 * Cubre la lógica de inventario, ajustes, reposición, autenticación y la
 * sincronización Offline-First de los repositorios. Es la suite que alimenta
 * el reporte de cobertura de ViewModel/Repository exigido por la rúbrica.
 *
 * Se organiza en 3 tests que agrupan 40 escenarios completos; cada escenario
 * conserva sus aserciones originales, por lo que JaCoCo ejecuta el mismo código.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class InventarioCoberturaTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // =========================================================================
    // Casos consolidados: cada helper conserva un escenario completo y sus
    // aserciones originales, de modo que JaCoCo sigue ejecutando el mismo codigo.
    // =========================================================================

    @Test
    fun productosInventarioYAjustes() = runTest {
        escenario01_crearProducto_conCamposInvalidos_marcaErroresYNoGuarda()
        escenario02_crearProducto_conCodigoDuplicado_bloqueaElAlta()
        escenario03_crearProducto_valido_persisteYRegistraEntradaDeInventario()
        escenario04_ajusteSalida_conCantidadMayorAlStock_reportaStockInsuficiente()
        escenario05_ajusteEntrada_valido_actualizaStockYRegistraMovimiento()
        escenario06_ajusteConteo_permiteCeroYCalculaDiferenciaNegativa()
        escenario07_ajuste_conProductoInexistenteYConTipoInvalido_reportaError()
        escenario08_reposicion_sumaStockYRegistraMovimientoDeAuditoria()
        escenario11_productoRepository_sincronizaAltasYActualizacionesDesdeLaApi()
        escenario12_productoRepository_siLaApiFalla_mantieneElProductoLocal()
        escenario21_historial_filtraMovimientosPorCodigoOTipo()
        escenario30_productoViewModel_cargaEdicionDetalleYRegistraConteo()
        escenario31_productoViewModel_conteoInvalidoEliminaYSincroniza()
        escenario32_ajuste_rechazaCantidadesInvalidasYCapturaExcepcion()
        escenario34_productoRepository_operacionesCrudYBusqueda()
        escenario35_productoRepository_insertaYResuelveConflicto409()
        escenario36_productoRepository_sembrarYErroresDeSincronizacion()
        escenario44_ajusteYProducto_consultaFichaYModificaStockDirecto()
        escenario46_categorias_crudYReasignacionSegura()
        escenario48_inventarioMultisucursalYOpenFoodFactsRegistro()
        escenario49_adminCategoriasViewModelYCategoriaRepositoryCompleto()
        escenario50_inventarioSucursalYProductoViewModelMultisucursalCompleto()
    }

    @Test
    fun usuariosPerfilesTiendasYClaves() = runTest {
        escenario09_recuperarPassword_conCorreoRegistrado_actualizaClave()
        escenario10_tiendas_impideDesactivarLaUltimaSucursalActiva()
        escenario13_usuarioRepository_loginRemotoExitoso_sincronizaEnRoom()
        escenario14_usuarioRepository_con401YUsuarioLocalIncorrecto_reportaPasswordIncorrecta()
        escenario15_usuarioRepository_sinRed_usaElRespaldoLocal()
        escenario22_editarPerfil_validaciones_noPersistenCambiosInvalidos()
        escenario23_editarPerfil_cambioValido_persisteYNotifica()
        escenario24_editarPerfil_sinPassword_yConErrorDeRed_igualCompletaLaSesion()
        escenario27_tiendas_sincronizaDesdeApiYUsaFallbackLocal()
        escenario28_tiendas_cambiaEstadoRemotoYResuelveTiendaActiva()
        escenario29_tiendas_siFallaLaApiMantieneElCambioLocal()
        escenario33_recuperarPassword_validaCamposYUsuarioInexistente()
        escenario37_usuarioRepository_obtenerPorEmailLocalYRemoto()
        escenario38_usuarioRepository_registrarYActualizarPassword()
        escenario39_usuarioRepository_actualizarPerfilYSembrarUsuarios()
        escenario40_usuarioRepository_autenticar401SinUsuarioYOfflineIncorrecto()
        escenario42_adminUsuarios_listaFiltraYModificaUsuario()
    }

    @Test
    fun dashboardReposicionMovimientosYApiExterna() = runTest {
        escenario16_movimientoRepository_siLaApiFalla_igualGuardaEnRoom()
        escenario17_dashboard_instancia_exponeMetricasCriticosYActualizaDolar()
        escenario18_reposicion_instancia_cargaProductoYConfirmaReposicion()
        escenario19_reposicion_instancia_conCantidadInvalida_noEjecutaCambios()
        escenario20_reposicion_instancia_siFallaLaPersistencia_reportaMensaje()
        escenario25_apiExterna_cargaDolarYReutilizaCache()
        escenario26_apiExterna_manejaRespuestaVaciaYErrorDeRed()
        escenario41_solicitudesBodega_acreditaModificaYRechazaSolicitudes()
        escenario43_movimientoRepository_resolverSolicitudAcreditadoYRechazado()
        escenario45_openFoodFacts_consultaExitosaNoEncontradoYError()
        escenario47_dashboardBi_calculaKpisSucursalesYFiltrosReales()
    }


    // =========================================================================
    // Catálogo de productos
    // =========================================================================

    private suspend fun TestScope.escenario01_crearProducto_conCamposInvalidos_marcaErroresYNoGuarda() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        every { prodRepo.productos } returns flowOf(emptyList())
        every { prodRepo.productosBajoStock() } returns flowOf(emptyList())
        val viewModel = ProductoViewModel(app, prodRepo, movRepo)

        viewModel.onCodigoBarrasChange("")
        viewModel.onNombreChange("Ab")
        viewModel.onPrecioChange("-500")
        viewModel.onStockChange("-1")
        viewModel.guardar()
        advanceUntilIdle()

        val form = viewModel.form.value
        assertEquals("El código es obligatorio", form.errorCodigoBarras)
        assertEquals("Mínimo 3 caracteres", form.errorNombre)
        assertEquals("Precio inválido", form.errorPrecio)
        assertEquals("Stock inválido", form.errorStock)
        coVerify(exactly = 0) { prodRepo.insertar(any()) }
    }

    private suspend fun TestScope.escenario02_crearProducto_conCodigoDuplicado_bloqueaElAlta() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        every { prodRepo.productos } returns flowOf(emptyList())
        every { prodRepo.productosBajoStock() } returns flowOf(emptyList())
        coEvery { prodRepo.obtenerPorCodigo("7801234567890") } returns Producto(
            id = 1,
            codigoBarras = "7801234567890",
            nombre = "Leche 1L",
            precio = 1290.0,
            stock = 10
        )
        val viewModel = ProductoViewModel(app, prodRepo, movRepo)

        viewModel.onCodigoBarrasChange("7801234567890")
        viewModel.onNombreChange("Leche Duplicada")
        viewModel.onCategoriaChange("Lácteos")
        viewModel.onPrecioChange("1500")
        viewModel.onStockChange("20")
        viewModel.onStockMinimoChange("5")
        viewModel.guardar()
        advanceUntilIdle()

        assertTrue(viewModel.form.value.errorCodigoBarras.orEmpty().contains("Ya existe un producto con este código"))
        assertFalse(viewModel.form.value.guardado)
        coVerify(exactly = 0) { prodRepo.insertar(any()) }
    }

    private suspend fun TestScope.escenario03_crearProducto_valido_persisteYRegistraEntradaDeInventario() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        every { prodRepo.productos } returns flowOf(emptyList())
        every { prodRepo.productosBajoStock() } returns flowOf(emptyList())
        coEvery { prodRepo.obtenerPorCodigo("7809998887776") } returns null
        coEvery { prodRepo.insertar(any()) } returns 99L
        coEvery { movRepo.registrar(any()) } returns 1L
        val viewModel = ProductoViewModel(app, prodRepo, movRepo)

        viewModel.onCodigoBarrasChange("7809998887776")
        viewModel.onNombreChange("Galletas de Avena")
        viewModel.onCategoriaChange("Abarrotes")
        viewModel.onPrecioChange("1990")
        viewModel.onStockChange("20")
        viewModel.onStockMinimoChange("5")
        viewModel.guardar(tienda = "Bodega Pudahuel")
        advanceUntilIdle()

        val productoGuardado = slot<Producto>()
        coVerify(exactly = 1) { prodRepo.insertar(capture(productoGuardado)) }
        assertEquals("Galletas de Avena", productoGuardado.captured.nombre)
        assertEquals(20, productoGuardado.captured.stock)
        assertTrue(viewModel.form.value.guardado)
        coVerify(exactly = 1) {
            movRepo.registrar(
                match {
                    it.tipo == "Entrada" &&
                        it.cantidad == 20 &&
                        it.codigoBarras == "7809998887776"
                }
            )
        }
    }

    // =========================================================================
    // Ajustes de stock
    // =========================================================================

    private suspend fun TestScope.escenario04_ajusteSalida_conCantidadMayorAlStock_reportaStockInsuficiente() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        coEvery { prodRepo.obtenerPorCodigo("780111") } returns Producto(
            id = 2,
            codigoBarras = "780111",
            nombre = "Aceite 900ml",
            precio = 2490.0,
            stock = 5
        )
        val viewModel = AjusteViewModel(app, prodRepo, movRepo)

        viewModel.registrar("780111", "Salida", 20, "Venta mayorista", "Bodega Pudahuel")
        advanceUntilIdle()

        val errorTexto = viewModel.estado.value.error.orEmpty()
        assertTrue(errorTexto.contains("Stock insuficiente"))
        assertTrue(errorTexto.contains("disponible 5"))
        assertFalse(viewModel.estado.value.confirmado)
        coVerify(exactly = 0) { prodRepo.actualizarStock(any(), any()) }
    }

    private suspend fun TestScope.escenario05_ajusteEntrada_valido_actualizaStockYRegistraMovimiento() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        coEvery { prodRepo.obtenerPorCodigo("780111") } returns Producto(
            id = 2,
            codigoBarras = "780111",
            nombre = "Aceite 900ml",
            precio = 2490.0,
            stock = 5
        )
        val viewModel = AjusteViewModel(app, prodRepo, movRepo)

        // Modo solicitud pendiente (Operador): no modifica stock hasta que Bodega acredite
        viewModel.registrar("780111", "Entrada", 7, "Compra", "Bodega Pudahuel", solicitante = "Operador")
        advanceUntilIdle()

        assertTrue(viewModel.estado.value.confirmado)
        coVerify(exactly = 0) { prodRepo.actualizarStock(any(), any()) }
        coVerify(exactly = 1) {
            movRepo.registrar(
                match {
                    it.tipo == "Entrada" &&
                        it.cantidad == 7 &&
                        it.estado == Movimiento.ESTADO_PENDIENTE &&
                        it.cantidadSolicitada == 7
                }
            )
        }

        // Modo acreditación directa (requiereAprobacion = false): actualiza stock de inmediato
        viewModel.registrar("780111", "Entrada", 7, "Compra directa", "Bodega Pudahuel", requiereAprobacion = false)
        advanceUntilIdle()
        coVerify(exactly = 1) { prodRepo.actualizarStock(2, 12) }
    }

    private suspend fun TestScope.escenario06_ajusteConteo_permiteCeroYCalculaDiferenciaNegativa() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        coEvery { prodRepo.obtenerPorCodigo("780222") } returns Producto(
            id = 3,
            codigoBarras = "780222",
            nombre = "Arroz",
            precio = 1590.0,
            stock = 10
        )
        val viewModel = AjusteViewModel(app, prodRepo, movRepo)

        viewModel.registrar("780222", "Ajuste / Conteo", 0, "Conteo físico", "Bodega", requiereAprobacion = false)
        advanceUntilIdle()

        assertTrue(viewModel.estado.value.confirmado)
        coVerify(exactly = 1) { prodRepo.actualizarStock(3, 0) }
        coVerify(exactly = 1) {
            movRepo.registrar(match { it.tipo == "Ajuste / Conteo" && it.cantidad == -10 })
        }
    }

    private suspend fun TestScope.escenario07_ajuste_conProductoInexistenteYConTipoInvalido_reportaError() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        coEvery { prodRepo.obtenerPorCodigo("000") } returns null
        coEvery { prodRepo.obtenerPorCodigo("780333") } returns Producto(
            id = 4,
            codigoBarras = "780333",
            nombre = "Detergente",
            precio = 7990.0,
            stock = 8
        )
        val viewModel = AjusteViewModel(app, prodRepo, movRepo)

        viewModel.registrar("000", "Entrada", 1, "", "Bodega")
        advanceUntilIdle()
        assertEquals(
            "No existe un producto con el código 000",
            viewModel.estado.value.error
        )

        viewModel.registrar("780333", "Tipo raro", 1, "", "Bodega")
        advanceUntilIdle()
        assertEquals("Tipo de movimiento no válido", viewModel.estado.value.error)
        coVerify(exactly = 0) { prodRepo.actualizarStock(any(), any()) }
    }

    // =========================================================================
    // Reposición y recuperación de contraseña
    // =========================================================================

    private suspend fun TestScope.escenario08_reposicion_sumaStockYRegistraMovimientoDeAuditoria() {
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        val productoCritico = Producto(
            id = 5,
            codigoBarras = "780444",
            nombre = "Agua 500ml",
            precio = 790.0,
            stock = 2,
            stockMinimo = 10
        )
        coEvery { movRepo.registrar(any()) } returns 1L

        val errorCantidad = ReposicionViewModel.validarCantidad("15")
        val stockSinAcreditar = ReposicionViewModel.ejecutarReposicion(
            producto = productoCritico,
            cantidad = 15,
            motivo = "Reposición urgente por quiebre",
            tienda = "Bodega Pudahuel (Central)",
            productoRepo = prodRepo,
            movimientoRepo = movRepo,
            solicitante = "Patricio",
            requiereAprobacion = true
        )
        assertNull(errorCantidad)
        assertEquals(2, stockSinAcreditar)
        coVerify(exactly = 0) { prodRepo.actualizarStock(any(), any()) }

        val nuevoStock = ReposicionViewModel.ejecutarReposicion(
            producto = productoCritico,
            cantidad = 15,
            motivo = "Reposición urgente por quiebre",
            tienda = "Bodega Pudahuel (Central)",
            productoRepo = prodRepo,
            movimientoRepo = movRepo,
            requiereAprobacion = false
        )

        assertEquals(17, nuevoStock)
        coVerify(exactly = 1) { prodRepo.actualizarStock(5, 17) }
        coVerify(exactly = 2) {
            movRepo.registrar(
                match {
                    it.tipo == ReposicionViewModel.TIPO_MOVIMIENTO_REPOSICION &&
                        it.cantidad == 15
                }
            )
        }
    }

    private suspend fun TestScope.escenario09_recuperarPassword_conCorreoRegistrado_actualizaClave() {
        val app = mockk<Application>(relaxed = true)
        val userRepo = mockk<UsuarioRepository>(relaxed = true)
        coEvery { userRepo.actualizarPassword("test2@bexai.cl", "9876") } returns true
        val viewModel = RecuperarPasswordViewModel(app, userRepo)

        viewModel.onEmailChange("test2@bexai.cl")
        viewModel.onNuevaPasswordChange("9876")
        viewModel.onConfirmarPasswordChange("9876")
        viewModel.recuperar()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.actualizado)
        coVerify(exactly = 1) { userRepo.actualizarPassword("test2@bexai.cl", "9876") }
    }

    private fun escenario10_tiendas_impideDesactivarLaUltimaSucursalActiva() {
        val almacenamiento = mutableMapOf<String, Boolean>()
        val context = mockk<Context>(relaxed = true)
        val prefs = mockk<SharedPreferences>(relaxed = true)
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { context.getSharedPreferences(any(), any()) } returns prefs
        every { prefs.edit() } returns editor
        every { prefs.getBoolean(any(), any()) } answers {
            almacenamiento[firstArg()] ?: secondArg()
        }
        every { editor.putBoolean(any(), any()) } answers {
            almacenamiento[firstArg()] = secondArg()
            editor
        }
        every { editor.apply() } returns Unit

        assertTrue(TiendaRepository.cambiarEstadoTienda(context, "T-02", false))
        assertTrue(TiendaRepository.cambiarEstadoTienda(context, "T-03", false))
        assertTrue(TiendaRepository.cambiarEstadoTienda(context, "T-04", false))
        val intentoUltima = TiendaRepository.cambiarEstadoTienda(context, "T-01", false)

        assertFalse(intentoUltima)
        val activas = TiendaRepository.cargarTiendas(context).filter { it.habilitada }
        assertEquals(1, activas.size)
        assertEquals("T-01", activas.first().id)
    }

    // =========================================================================
    // Repositorios Offline-First (cobertura de la capa de datos)
    // =========================================================================

    private suspend fun TestScope.escenario11_productoRepository_sincronizaAltasYActualizacionesDesdeLaApi() {
        val dao = mockk<ProductoDAO>(relaxed = true)
        val api = mockk<ProductoApiService>()
        coEvery { api.listarProductos() } returns Response.success(
            listOf(
                ProductoRemotoDto(
                    codigoBarras = "111",
                    nombre = "Nuevo",
                    categoria = "General",
                    precio = 1000.0,
                    stock = 4,
                    stockMinimo = 2
                ),
                ProductoRemotoDto(
                    codigoBarras = "222",
                    nombre = "Actualizado",
                    categoria = "General",
                    precio = 2000.0,
                    stock = 8,
                    stockMinimo = 3
                )
            )
        )
        coEvery { dao.obtenerPorCodigo("111") } returns null
        coEvery { dao.obtenerPorCodigo("222") } returns Producto(
            id = 7,
            codigoBarras = "222",
            nombre = "Viejo"
        )
        val repositorio = ProductoRepository(dao, api)

        repositorio.sincronizarDesdeServidor()

        coVerify(exactly = 1) {
            dao.agregarProducto(match { it.codigoBarras == "111" && it.nombre == "Nuevo" })
        }
        coVerify(exactly = 1) {
            dao.actualizarProducto(
                match { it.id == 7 && it.codigoBarras == "222" && it.nombre == "Actualizado" }
            )
        }
    }

    private suspend fun TestScope.escenario12_productoRepository_siLaApiFalla_mantieneElProductoLocal() {
        val dao = mockk<ProductoDAO>(relaxed = true)
        val api = mockk<ProductoApiService>()
        coEvery { dao.agregarProducto(any()) } returns 10L
        coEvery { api.crearProducto(any()) } throws IOException("sin red")
        val repositorio = ProductoRepository(dao, api)

        val idLocal = repositorio.insertar(
            Producto(
                codigoBarras = "780777",
                nombre = "Café",
                precio = 3990.0,
                stock = 11
            )
        )

        assertEquals(10L, idLocal)
        coVerify(exactly = 1) { dao.agregarProducto(any()) }
    }

    private suspend fun TestScope.escenario13_usuarioRepository_loginRemotoExitoso_sincronizaEnRoom() {
        val dao = mockk<UsuarioDAO>(relaxed = true)
        val api = mockk<UsuarioApiService>()
        coEvery { api.login(any()) } returns Response.success(
            UsuarioRemotoDto(
                id = 1,
                email = "test1@bexai.cl",
                nombre = "Patricio Céspedes",
                puesto = "Operador de Terreno",
                rol = "Operador"
            )
        )
        val repositorio = UsuarioRepository(dao, api)

        val resultado = repositorio.autenticar(" TEST1@BEXAI.CL ", "1234")

        assertTrue(resultado is ResultadoAutenticacion.Exito)
        assertEquals("test1@bexai.cl", (resultado as ResultadoAutenticacion.Exito).usuario.email)
        coVerify(exactly = 1) { api.login(LoginRequestDto("test1@bexai.cl", "1234")) }
        coVerify(exactly = 1) { dao.guardarOActualizar(any()) }
    }

    private suspend fun TestScope.escenario14_usuarioRepository_con401YUsuarioLocalIncorrecto_reportaPasswordIncorrecta() {
        val dao = mockk<UsuarioDAO>(relaxed = true)
        val api = mockk<UsuarioApiService>()
        coEvery { api.login(any()) } returns Response.error(
            401,
            "{}".toResponseBody("application/json".toMediaType())
        )
        coEvery { dao.obtenerPorEmail("test1@bexai.cl") } returns Usuario(
            email = "test1@bexai.cl",
            nombre = "Patricio",
            puesto = "Operador",
            rol = "Operador",
            password = "otra"
        )
        val repositorio = UsuarioRepository(dao, api)

        val resultado = repositorio.autenticar("test1@bexai.cl", "1234")

        assertEquals(ResultadoAutenticacion.PasswordIncorrecta, resultado)
    }

    private suspend fun TestScope.escenario15_usuarioRepository_sinRed_usaElRespaldoLocal() {
        val dao = mockk<UsuarioDAO>(relaxed = true)
        val api = mockk<UsuarioApiService>()
        coEvery { api.login(any()) } throws IOException("sin red")
        coEvery { dao.obtenerPorEmail("test2@bexai.cl") } returns Usuario(
            email = "test2@bexai.cl",
            nombre = "Daniel",
            puesto = "Bodega",
            rol = "Bodega",
            password = "1234"
        )
        val repositorio = UsuarioRepository(dao, api)

        val resultado = repositorio.autenticar("test2@bexai.cl", "1234")

        assertTrue(resultado is ResultadoAutenticacion.Exito)
        assertEquals("test2@bexai.cl", (resultado as ResultadoAutenticacion.Exito).usuario.email)
    }

    private suspend fun TestScope.escenario16_movimientoRepository_siLaApiFalla_igualGuardaEnRoom() {
        val dao = mockk<MovimientoDAO>(relaxed = true)
        val api = mockk<MovimientoApiService>()
        coEvery { dao.agregarMovimiento(any()) } returns 42L
        coEvery { api.registrarMovimiento(any()) } throws IOException("sin red")
        val repositorio = MovimientoRepository(dao, api)
        val movimiento = Movimiento(
            codigoBarras = "780111",
            tipo = "Entrada",
            cantidad = 5,
            motivo = "Prueba",
            tienda = "Bodega"
        )

        val idLocal = repositorio.registrar(movimiento)

        assertEquals(42L, idLocal)
        coVerify(exactly = 1) { dao.agregarMovimiento(movimiento) }
        val dto = slot<MovimientoRequestDto>()
        coVerify(exactly = 1) { api.registrarMovimiento(capture(dto)) }
        assertEquals(5, dto.captured.cantidad)
    }

    // =========================================================================
    // Dashboard, reposición, historial y edición de perfil
    // =========================================================================

    private suspend fun TestScope.escenario17_dashboard_instancia_exponeMetricasCriticosYActualizaDolar() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val productos = listOf(
            Producto(id = 1, codigoBarras = "111", nombre = "Leche", precio = 1000.0, stock = 20, stockMinimo = 10),
            Producto(id = 2, codigoBarras = "222", nombre = "Aceite", precio = 2000.0, stock = 2, stockMinimo = 5)
        )
        every { prodRepo.productos } returns flowOf(productos)
        every { prodRepo.productosBajoStock() } returns flowOf(listOf(productos[1]))
        var forzarRecibido: Boolean? = null

        val viewModel = DashboardViewModel(
            application = app,
            productoRepository = prodRepo,
            cargarDolar = { forzarRecibido = it }
        )
        val jobMetricas = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.metricas.collect()
        }
        val jobCriticos = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.productosCriticos.collect()
        }
        advanceUntilIdle()

        assertEquals(2, viewModel.metricas.value.totalSkus)
        assertEquals(1, viewModel.productosCriticos.value.size)
        assertEquals(false, forzarRecibido)

        viewModel.actualizarDolarObservado()
        advanceUntilIdle()
        assertEquals(true, forzarRecibido)

        jobMetricas.cancel()
        jobCriticos.cancel()
    }

    private suspend fun TestScope.escenario18_reposicion_instancia_cargaProductoYConfirmaReposicion() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        val producto = Producto(
            id = 6,
            codigoBarras = "780666",
            nombre = "Té",
            precio = 1500.0,
            stock = 2,
            stockMinimo = 5
        )
        coEvery { prodRepo.obtenerPorId(6) } returns producto
        coEvery { movRepo.registrar(any()) } returns 1L
        val viewModel = ReposicionViewModel(app, prodRepo, movRepo)

        viewModel.cargarProducto(6)
        advanceUntilIdle()
        assertEquals(producto, viewModel.estado.value.producto)

        viewModel.onCantidadChange("4")
        viewModel.onMotivoChange("Reposición de prueba")
        var exito = false
        viewModel.confirmarReposicion("Bodega Pudahuel", solicitante = "Operador") { exito = true }
        advanceUntilIdle()

        assertTrue(exito)
        assertTrue(viewModel.estado.value.confirmada)
        coVerify(exactly = 0) { prodRepo.actualizarStock(any(), any()) }
        coVerify(exactly = 1) {
            movRepo.registrar(match { it.estado == Movimiento.ESTADO_PENDIENTE && it.cantidadSolicitada == 4 })
        }

        viewModel.resetEstado()
        assertFalse(viewModel.estado.value.confirmada)
        assertFalse(viewModel.estado.value.cargando)
    }

    private suspend fun TestScope.escenario19_reposicion_instancia_conCantidadInvalida_noEjecutaCambios() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        coEvery { prodRepo.obtenerPorId(6) } returns Producto(
            id = 6,
            codigoBarras = "780666",
            nombre = "Té",
            stock = 2
        )
        val viewModel = ReposicionViewModel(app, prodRepo, movRepo)

        viewModel.cargarProducto(6)
        advanceUntilIdle()
        viewModel.onCantidadChange("0")
        viewModel.confirmarReposicion("Bodega") {}
        advanceUntilIdle()

        assertEquals(
            "Ingrese una cantidad válida mayor a 0",
            viewModel.estado.value.errorCantidad
        )
        coVerify(exactly = 0) { prodRepo.actualizarStock(any(), any()) }
        coVerify(exactly = 0) { movRepo.registrar(any()) }
    }

    private suspend fun TestScope.escenario20_reposicion_instancia_siFallaLaPersistencia_reportaMensaje() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        coEvery { prodRepo.obtenerPorId(6) } returns Producto(
            id = 6,
            codigoBarras = "780666",
            nombre = "Té",
            stock = 2
        )
        coEvery { movRepo.registrar(any()) } throws RuntimeException("db caída")
        val viewModel = ReposicionViewModel(app, prodRepo, movRepo)

        viewModel.cargarProducto(6)
        advanceUntilIdle()
        viewModel.onCantidadChange("4")
        viewModel.confirmarReposicion("Bodega") {}
        advanceUntilIdle()

        assertTrue(viewModel.estado.value.mensajeError.orEmpty().contains("Error al registrar reposición"))
        assertFalse(viewModel.estado.value.confirmada)
    }

    private suspend fun TestScope.escenario21_historial_filtraMovimientosPorCodigoOTipo() {
        val app = mockk<Application>(relaxed = true)
        val repo = mockk<MovimientoRepository>(relaxed = true)
        val movimientos = listOf(
            Movimiento(codigoBarras = "780111", tipo = "Entrada"),
            Movimiento(codigoBarras = "780222", tipo = "Salida")
        )
        every { repo.movimientos } returns flowOf(movimientos)
        val viewModel = HistorialViewModel(app, repo)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.movimientos.collect()
        }
        advanceUntilIdle()

        assertEquals(2, viewModel.movimientos.value.size)

        viewModel.onFiltroChange("salida")
        advanceUntilIdle()
        assertEquals(1, viewModel.movimientos.value.size)
        assertEquals("Salida", viewModel.movimientos.value.first().tipo)

        viewModel.onFiltroChange("780111")
        advanceUntilIdle()
        assertEquals(1, viewModel.movimientos.value.size)
        assertEquals("780111", viewModel.movimientos.value.first().codigoBarras)

        viewModel.onFiltroChange("")
        advanceUntilIdle()
        assertEquals(2, viewModel.movimientos.value.size)
        job.cancel()
    }

    private suspend fun TestScope.escenario22_editarPerfil_validaciones_noPersistenCambiosInvalidos() {
        val app = mockk<Application>(relaxed = true)
        val repo = mockk<UsuarioRepository>(relaxed = true)
        val viewModel = EditarPerfilViewModel(app, repo)

        viewModel.inicializar("Ana Pérez", "Bodega")
        assertEquals("Ana Pérez", viewModel.state.value.nombre)
        assertEquals("Bodega", viewModel.state.value.rolSeleccionado)

        viewModel.inicializar("Otro Nombre", "Gerencial")
        assertEquals("Ana Pérez", viewModel.state.value.nombre)

        viewModel.onNombreChange("A")
        viewModel.onNuevaPasswordChange("12")
        viewModel.onConfirmarPasswordChange("34")
        var callbackEjecutado = false
        viewModel.guardarCambios { _, _ -> callbackEjecutado = true }
        advanceUntilIdle()

        assertFalse(callbackEjecutado)
        assertEquals("Ingrese al menos 3 caracteres", viewModel.state.value.errorNombre)
        assertEquals("La contraseña debe tener mínimo 4 caracteres", viewModel.state.value.errorPassword)
        assertEquals("Las contraseñas no coinciden", viewModel.state.value.errorConfirmarPassword)
        coVerify(exactly = 0) { repo.actualizarPerfil(any(), any(), any(), any(), any(), any()) }
    }

    private suspend fun TestScope.escenario23_editarPerfil_cambioValido_persisteYNotifica() {
        val app = mockk<Application>(relaxed = true)
        val repo = mockk<UsuarioRepository>(relaxed = true)
        coEvery {
            repo.actualizarPerfil(any(), any(), any(), any(), any(), any())
        } returns true
        val viewModel = EditarPerfilViewModel(app, repo)

        viewModel.inicializar("Ana Pérez", "Operador")
        viewModel.onNombreChange("Ana María")
        // Protección de rol propio: aunque se intente cambiar, se conserva el rol original
        viewModel.onRolChange("Gerencial")
        viewModel.onNuevaPasswordChange("clave123")
        viewModel.onConfirmarPasswordChange("clave123")
        var callback: Pair<String, String>? = null
        viewModel.guardarCambios { nombre, puesto -> callback = nombre to puesto }
        advanceUntilIdle()

        assertEquals("Ana María" to "Operador de Terreno", callback)
        assertTrue(viewModel.state.value.guardadoExitoso)
        assertTrue(viewModel.state.value.mensajeResumen.contains("Contraseña actualizada"))

        viewModel.consumirGuardadoExitoso()
        assertFalse(viewModel.state.value.guardadoExitoso)
    }

    private suspend fun TestScope.escenario24_editarPerfil_sinPassword_yConErrorDeRed_igualCompletaLaSesion() {
        val app = mockk<Application>(relaxed = true)
        val repo = mockk<UsuarioRepository>(relaxed = true)
        coEvery {
            repo.actualizarPerfil(any(), any(), any(), any(), any(), any())
        } throws IOException("sin red")
        val viewModel = EditarPerfilViewModel(app, repo)

        viewModel.inicializar("Luis Soto", "Bodega")
        viewModel.onNombreChange("Luis Pérez")
        var callback: Pair<String, String>? = null
        viewModel.guardarCambios { nombre, puesto -> callback = nombre to puesto }
        advanceUntilIdle()

        assertEquals("Luis Pérez" to "Encargado de Bodega", callback)
        assertTrue(viewModel.state.value.guardadoExitoso)
        assertFalse(viewModel.state.value.mensajeResumen.contains("Contraseña actualizada"))
    }

    // =========================================================================
    // API externa y tiendas
    // =========================================================================

    private suspend fun TestScope.escenario25_apiExterna_cargaDolarYReutilizaCache() {
        CurrencyExchangeProvider.cargarDolar(
            forzar = true,
            servicio = servicioDolar(950.0)
        )

        assertEquals(950.0, CurrencyExchangeProvider.estado.value.valorDolar, 0.0)
        assertTrue(CurrencyExchangeProvider.estado.value.esDatoEnVivo)
        assertEquals("2026-12-05", CurrencyExchangeProvider.estado.value.fecha)
        assertTrue(CurrencyExchangeProvider.estado.value.mensajeEstado.contains("En vivo"))

        CurrencyExchangeProvider.cargarDolar(
            forzar = false,
            servicio = servicioConError()
        )

        assertTrue(CurrencyExchangeProvider.estado.value.esDatoEnVivo)
    }

    private suspend fun TestScope.escenario26_apiExterna_manejaRespuestaVaciaYErrorDeRed() {
        CurrencyExchangeProvider.cargarDolar(
            forzar = true,
            servicio = servicioDolar(null)
        )

        assertFalse(CurrencyExchangeProvider.estado.value.esDatoEnVivo)
        assertEquals(
            "Sin datos recientes · Valor referencial",
            CurrencyExchangeProvider.estado.value.mensajeEstado
        )

        CurrencyExchangeProvider.cargarDolar(
            forzar = true,
            servicio = servicioConError()
        )

        assertFalse(CurrencyExchangeProvider.estado.value.esDatoEnVivo)
        assertTrue(CurrencyExchangeProvider.estado.value.mensajeEstado.startsWith("Sin conexión"))
    }

    private suspend fun TestScope.escenario27_tiendas_sincronizaDesdeApiYUsaFallbackLocal() {
        val context = contextoConPrefs()
        val api = mockk<UsuarioApiService>()
        coEvery { api.listarTiendas() } returns Response.success(
            listOf(
                TiendaRemotaDto(
                    id = "T-99",
                    nombre = "Tienda Remota",
                    direccion = "Calle 1",
                    tipo = "Retail",
                    habilitada = true
                )
            )
        )

        val remotas = TiendaRepository.sincronizarDesdeServidor(context, api)
        assertEquals(1, remotas.size)
        assertEquals("T-99", remotas.first().id)

        coEvery { api.listarTiendas() } returns Response.success(emptyList())
        val fallback = TiendaRepository.sincronizarDesdeServidor(context, api)
        assertEquals(4, fallback.size)

        coEvery { api.listarTiendas() } throws IOException("sin red")
        val fallbackError = TiendaRepository.sincronizarDesdeServidor(context, api)
        assertEquals(4, fallbackError.size)
    }

    private suspend fun TestScope.escenario28_tiendas_cambiaEstadoRemotoYResuelveTiendaActiva() {
        val context = contextoConPrefs()
        val api = mockk<UsuarioApiService>()
        coEvery { api.actualizarTienda(any(), any()) } returns Response.success(
            TiendaRemotaDto(id = "T-02", habilitada = false)
        )
        coEvery { api.listarTiendas() } returns Response.success(
            listOf(TiendaRemotaDto(id = "T-02", nombre = "Sucursal Santiago Centro", habilitada = false))
        )

        val permitido = TiendaRepository.cambiarEstadoTiendaRemoto(
            context = context,
            id = "T-02",
            nuevoEstado = false,
            api = api
        )

        assertTrue(permitido)
        coVerify(exactly = 1) { api.actualizarTienda("T-02", any()) }
        TiendaRepository.cargarTiendas(context)
        assertEquals(
            "Bodega Pudahuel (Central)",
            TiendaRepository.obtenerTiendaActivaValida(context, "Sucursal Santiago Centro")
        )
    }

    private suspend fun TestScope.escenario29_tiendas_siFallaLaApiMantieneElCambioLocal() {
        val context = contextoConPrefs()
        val api = mockk<UsuarioApiService>()
        coEvery { api.actualizarTienda(any(), any()) } throws IOException("sin red")

        val permitido = TiendaRepository.cambiarEstadoTiendaRemoto(
            context = context,
            id = "T-02",
            nuevoEstado = false,
            api = api
        )

        assertTrue(permitido)
        assertEquals(
            "Bodega Pudahuel (Central)",
            TiendaRepository.obtenerTiendaActivaValida(context, "Sucursal Santiago Centro")
        )
    }

    // =========================================================================
    // Flujos adicionales de producto, ajuste y recuperación
    // =========================================================================

    private suspend fun TestScope.escenario30_productoViewModel_cargaEdicionDetalleYRegistraConteo() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        every { prodRepo.productos } returns flowOf(emptyList())
        every { prodRepo.productosBajoStock() } returns flowOf(emptyList())
        val producto = Producto(
            id = 5,
            codigoBarras = "780555",
            nombre = "Detergente",
            categoria = "Limpieza",
            precio = 7990.0,
            stock = 10,
            stockMinimo = 5
        )
        coEvery { prodRepo.obtenerPorId(5) } returns producto
        coEvery { movRepo.registrar(any()) } returns 1L
        val viewModel = ProductoViewModel(app, prodRepo, movRepo)

        viewModel.cargarParaEditar(5)
        advanceUntilIdle()
        assertEquals("Detergente", viewModel.form.value.nombre)
        assertEquals("7990.0", viewModel.form.value.precio)

        viewModel.cargarDetalle(5)
        advanceUntilIdle()
        assertEquals(5, viewModel.detalle.value?.id)

        viewModel.registrarConteo(5, "7", "Bodega", "Conteo físico")
        advanceUntilIdle()

        assertNull(viewModel.conteoError.value)
        assertTrue(viewModel.conteoGuardado.value)
        assertEquals(7, viewModel.detalle.value?.stock)
        coVerify(exactly = 1) { prodRepo.actualizarStock(5, 7) }
        coVerify(exactly = 1) {
            movRepo.registrar(match { it.tipo == "Conteo" && it.cantidad == -3 })
        }

        viewModel.consumirConteoGuardado()
        assertFalse(viewModel.conteoGuardado.value)
    }

    private suspend fun TestScope.escenario31_productoViewModel_conteoInvalidoEliminaYSincroniza() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        every { prodRepo.productos } returns flowOf(emptyList())
        every { prodRepo.productosBajoStock() } returns flowOf(emptyList())
        val viewModel = ProductoViewModel(app, prodRepo, movRepo)

        viewModel.registrarConteo(5, "abc", "Bodega", "Conteo")
        assertEquals("Ingrese un conteo válido (0 o más)", viewModel.conteoError.value)
        viewModel.limpiarErrorConteo()
        assertNull(viewModel.conteoError.value)

        val producto = Producto(id = 5, codigoBarras = "780555", nombre = "Detergente")
        viewModel.eliminar(producto)
        advanceUntilIdle()
        coVerify(exactly = 1) { prodRepo.eliminar(producto) }

        viewModel.sincronizarCatalogo()
        advanceUntilIdle()
        coVerify(atLeast = 1) { prodRepo.sincronizarDesdeServidor() }

        viewModel.onBusquedaChange("detergente")
        assertEquals("detergente", viewModel.busqueda.value)
        viewModel.limpiarFormulario()
        assertEquals("", viewModel.form.value.nombre)
    }

    private suspend fun TestScope.escenario32_ajuste_rechazaCantidadesInvalidasYCapturaExcepcion() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        coEvery { prodRepo.obtenerPorCodigo("780111") } throws RuntimeException("db caída")
        val viewModel = AjusteViewModel(app, prodRepo, movRepo)

        viewModel.registrar("780111", "Entrada", 0, "", "Bodega")
        assertEquals("Ingrese una cantidad válida mayor a 0", viewModel.estado.value.error)

        viewModel.registrar("780111", "Ajuste / Conteo", -1, "", "Bodega")
        assertEquals("Ingrese una cantidad válida (0 o más)", viewModel.estado.value.error)

        viewModel.registrar("780111", "Entrada", 1, "", "Bodega")
        advanceUntilIdle()
        assertTrue(
            viewModel.estado.value.error.orEmpty().contains("No se pudo registrar el ajuste")
        )
    }

    private suspend fun TestScope.escenario33_recuperarPassword_validaCamposYUsuarioInexistente() {
        val app = mockk<Application>(relaxed = true)
        val repo = mockk<UsuarioRepository>(relaxed = true)
        val viewModel = RecuperarPasswordViewModel(app, repo)

        viewModel.recuperar()
        assertEquals("El correo es obligatorio", viewModel.state.value.errorEmail)
        assertEquals("La nueva contraseña es obligatoria", viewModel.state.value.errorPassword)
        assertEquals("Confirme la nueva contraseña", viewModel.state.value.errorConfirmar)

        viewModel.onEmailChange("noexiste@bexai.cl")
        viewModel.onNuevaPasswordChange("1234")
        viewModel.onConfirmarPasswordChange("1234")
        coEvery { repo.actualizarPassword("noexiste@bexai.cl", "1234") } returns false
        viewModel.recuperar()
        advanceUntilIdle()

        assertEquals(
            "No existe una cuenta registrada con este correo",
            viewModel.state.value.errorEmail
        )
        assertFalse(viewModel.state.value.actualizado)

        viewModel.consumirActualizado()
        assertEquals("", viewModel.state.value.email)
    }

    // =========================================================================
    // Cobertura adicional de repositorios
    // =========================================================================

    private suspend fun TestScope.escenario34_productoRepository_operacionesCrudYBusqueda() {
        val dao = mockk<ProductoDAO>(relaxed = true)
        val api = mockk<ProductoApiService>()
        val producto = Producto(
            id = 5,
            codigoBarras = "780555",
            nombre = "Detergente",
            categoria = "Limpieza",
            precio = 7990.0,
            stock = 10
        )
        val remoto = ProductoRemotoDto(
            id = 8,
            codigoBarras = "780555",
            nombre = "Detergente",
            categoria = "Limpieza",
            precio = 7990.0,
            stock = 10,
            stockMinimo = 5
        )
        coEvery { dao.obtenerPorId(5) } returns producto
        coEvery { dao.obtenerPorCodigo("780555") } returns producto
        every { dao.listarProductosOrdenados() } returns flowOf(listOf(producto))
        every { dao.buscarPorNombre("detergente") } returns flowOf(listOf(producto))
        every { dao.buscarPorNombre("") } returns flowOf(listOf(producto))
        coEvery { api.obtenerProductoPorCodigo("780555") } returns Response.success(remoto)
        coEvery { api.actualizarProducto(8, any()) } returns Response.success(remoto)
        coEvery { api.actualizarStock(8, any()) } returns Response.success(remoto)
        coEvery { api.eliminarProducto(8) } returns Response.success(Unit)
        val repositorio = ProductoRepository(dao, api)

        assertEquals(1, repositorio.buscar("detergente").first().size)
        assertEquals(1, repositorio.buscar("").first().size)
        assertEquals(producto, repositorio.obtenerPorId(5))
        assertEquals(producto, repositorio.obtenerPorCodigo(" 780555 "))

        repositorio.actualizar(producto)
        coVerify(exactly = 1) { dao.actualizarProducto(producto) }
        coVerify(exactly = 1) { api.actualizarProducto(8, any()) }

        repositorio.actualizarStock(5, 20)
        coVerify(exactly = 1) { dao.actualizarStock(5, 20) }
        coVerify(exactly = 1) { api.actualizarStock(8, any()) }

        repositorio.eliminar(producto)
        coVerify(exactly = 1) { dao.eliminarProducto(producto) }
        coVerify(exactly = 1) { api.eliminarProducto(8) }
    }

    private suspend fun TestScope.escenario35_productoRepository_insertaYResuelveConflicto409() {
        val dao = mockk<ProductoDAO>(relaxed = true)
        val api = mockk<ProductoApiService>()
        val producto = Producto(
            id = 0,
            codigoBarras = "780555",
            nombre = "Detergente",
            precio = 7990.0,
            stock = 10
        )
        val remoto = ProductoRemotoDto(id = 8, codigoBarras = "780555", nombre = "Detergente")
        coEvery { dao.agregarProducto(any()) } returns 3L
        coEvery { api.crearProducto(any()) } returns Response.error(
            409,
            "{}".toResponseBody("application/json".toMediaType())
        )
        coEvery { api.obtenerProductoPorCodigo("780555") } returns Response.success(remoto)
        coEvery { api.actualizarProducto(8, any()) } returns Response.success(remoto)
        val repositorio = ProductoRepository(dao, api)

        val idLocal = repositorio.insertar(producto)

        assertEquals(3L, idLocal)
        coVerify(exactly = 1) { api.actualizarProducto(8, any()) }
    }

    private suspend fun TestScope.escenario36_productoRepository_sembrarYErroresDeSincronizacion() {
        val dao = mockk<ProductoDAO>(relaxed = true)
        val api = mockk<ProductoApiService>()
        coEvery { dao.contarProductos() } returns 0
        coEvery { api.listarProductos() } returns Response.error(
            500,
            "{}".toResponseBody("application/json".toMediaType())
        )
        val repositorio = ProductoRepository(dao, api)

        // En producción (permitirDatosPrueba = false) no inserta datos de prueba
        repositorio.sembrarSiVacio(permitirDatosPrueba = false)
        coVerify(exactly = 0) { dao.agregarProducto(any()) }

        // En debug/pruebas siembra los 21 productos sin duplicados
        repositorio.sembrarSiVacio(permitirDatosPrueba = true)
        coVerify(exactly = ProductoRepository.productosDeEjemplo.size) { dao.agregarProducto(any()) }

        repositorio.sincronizarDesdeServidor()
        coEvery { api.listarProductos() } throws IOException("sin red")
        repositorio.sincronizarDesdeServidor()
    }

    private suspend fun TestScope.escenario37_usuarioRepository_obtenerPorEmailLocalYRemoto() {
        val dao = mockk<UsuarioDAO>(relaxed = true)
        val api = mockk<UsuarioApiService>()
        val local = Usuario(
            email = "test1@bexai.cl",
            nombre = "Patricio",
            puesto = "Operador",
            rol = "Operador",
            password = "1234"
        )
        coEvery { dao.obtenerPorEmail("test1@bexai.cl") } returns local
        coEvery { dao.obtenerPorEmail("remoto@bexai.cl") } returns null
        coEvery { api.obtenerUsuarioPorEmail("remoto@bexai.cl") } returns Response.success(
            UsuarioRemotoDto(
                id = 2,
                email = "remoto@bexai.cl",
                nombre = "Remoto",
                puesto = "Bodega",
                rol = "Bodega"
            )
        )
        coEvery { dao.obtenerPorEmail("error@bexai.cl") } returns null
        coEvery { api.obtenerUsuarioPorEmail("error@bexai.cl") } throws IOException("sin red")
        val repositorio = UsuarioRepository(dao, api)

        assertEquals(local, repositorio.obtenerPorEmail(" TEST1@BEXAI.CL "))
        assertEquals("remoto@bexai.cl", repositorio.obtenerPorEmail("remoto@bexai.cl")?.email)
        assertNull(repositorio.obtenerPorEmail("error@bexai.cl"))
    }

    private suspend fun TestScope.escenario38_usuarioRepository_registrarYActualizarPassword() {
        val dao = mockk<UsuarioDAO>(relaxed = true)
        val api = mockk<UsuarioApiService>()
        val remoto = UsuarioRemotoDto(
            id = 3,
            email = "nuevo@bexai.cl",
            nombre = "Nuevo",
            puesto = "Operador",
            rol = "Operador"
        )
        coEvery { api.registrarUsuario(any()) } returns Response.success(remoto)
        coEvery { api.recuperarPassword(any()) } returns Response.success(remoto)
        coEvery { dao.actualizarPassword("nuevo@bexai.cl", "9999") } returns 1
        coEvery { dao.actualizarPassword("offline@bexai.cl", "9999") } returns 0
        val repositorio = UsuarioRepository(dao, api)

        repositorio.registrar(
            Usuario(
                email = " NUEVO@BEXAI.CL ",
                nombre = "Nuevo",
                puesto = "Operador",
                rol = "Operador",
                password = "1234"
            )
        )
        coVerify(exactly = 1) {
            dao.guardarOActualizar(match { it.email == "nuevo@bexai.cl" })
        }
        coVerify(exactly = 1) { api.registrarUsuario(any()) }

        assertTrue(repositorio.actualizarPassword(" NUEVO@BEXAI.CL ", "9999"))
        coVerify(exactly = 1) { dao.actualizarPassword("nuevo@bexai.cl", "9999") }

        coEvery { api.recuperarPassword(any()) } throws IOException("sin red")
        assertFalse(repositorio.actualizarPassword("offline@bexai.cl", "9999"))
    }

    private suspend fun TestScope.escenario39_usuarioRepository_actualizarPerfilYSembrarUsuarios() {
        val dao = mockk<UsuarioDAO>(relaxed = true)
        val api = mockk<UsuarioApiService>()
        coEvery {
            dao.actualizarPerfil(any(), any(), any(), any(), any(), any())
        } returns 1
        coEvery { api.listarUsuarios() } returns Response.success(
            listOf(
                UsuarioRemotoDto(
                    id = 9,
                    email = "ana@bexai.cl",
                    nombre = "Ana",
                    puesto = "Bodega",
                    rol = "Bodega"
                )
            )
        )
        coEvery { api.actualizarMiPerfil(any(), any()) } returns Response.success(
            UsuarioRemotoDto(id = 9)
        )
        coEvery { dao.contarUsuarios() } returns 0
        val repositorio = UsuarioRepository(dao, api)

        val actualizado = repositorio.actualizarPerfil(
            nombreOriginal = "Ana",
            rolOriginal = "Bodega",
            nuevoNombre = "Ana María",
            nuevoPuesto = "Encargado de Bodega",
            nuevoRol = "Bodega",
            nuevaPassword = "clave123"
        )

        assertTrue(actualizado)
        coVerify(exactly = 1) { api.actualizarMiPerfil(9, any()) }

        repositorio.sembrarSiVacio()
        coVerify(exactly = 1) { dao.insertarTodos(any()) }
    }

    private suspend fun TestScope.escenario40_usuarioRepository_autenticar401SinUsuarioYOfflineIncorrecto() {
        val dao = mockk<UsuarioDAO>(relaxed = true)
        val api = mockk<UsuarioApiService>()
        coEvery { api.login(any()) } returns Response.error(
            401,
            "{}".toResponseBody("application/json".toMediaType())
        )
        coEvery { dao.obtenerPorEmail("desconocido@bexai.cl") } returns null
        val repositorio = UsuarioRepository(dao, api)

        assertEquals(
            ResultadoAutenticacion.UsuarioNoRegistrado,
            repositorio.autenticar("desconocido@bexai.cl", "1234")
        )

        coEvery { api.login(any()) } throws IOException("sin red")
        coEvery { dao.obtenerPorEmail("test1@bexai.cl") } returns Usuario(
            email = "test1@bexai.cl",
            nombre = "Patricio",
            puesto = "Operador",
            rol = "Operador",
            password = "otra"
        )

        assertEquals(
            ResultadoAutenticacion.PasswordIncorrecta,
            repositorio.autenticar("test1@bexai.cl", "1234")
        )
    }

    private suspend fun TestScope.escenario41_solicitudesBodega_acreditaModificaYRechazaSolicitudes() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        val prod = Producto(
            id = 10,
            codigoBarras = "7801010",
            nombre = "Café 250g",
            stock = 12,
            stockMinimo = 5
        )
        val solicitudEntrada = Movimiento(
            id = 101,
            codigoBarras = "7801010",
            tipo = "Entrada / Reposición",
            cantidad = 8,
            cantidadSolicitada = 8,
            motivo = "Faltante en góndola",
            tienda = "Bodega Pudahuel",
            estado = Movimiento.ESTADO_PENDIENTE,
            solicitante = "Patricio"
        )
        val solicitudSalida = Movimiento(
            id = 102,
            codigoBarras = "7801010",
            tipo = "Salida",
            cantidad = -3,
            cantidadSolicitada = 3,
            motivo = "Despacho",
            tienda = "Bodega Pudahuel",
            estado = Movimiento.ESTADO_PENDIENTE,
            solicitante = "Patricio"
        )
        every { movRepo.movimientos } returns flowOf(listOf(solicitudEntrada, solicitudSalida))
        every { movRepo.solicitudesPendientes } returns flowOf(listOf(solicitudEntrada, solicitudSalida))
        every { movRepo.conteoPendientes } returns flowOf(2)
        coEvery { prodRepo.obtenerPorCodigo("7801010") } returns prod
        coEvery { movRepo.resolverSolicitud(any(), any(), any(), any(), any(), any()) } returns true

        val viewModel = SolicitudesBodegaViewModel(app, prodRepo, movRepo)
        val job1 = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.pendientes.collect() }
        val job2 = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.conteoPendientes.collect() }
        advanceUntilIdle()
        assertEquals(2, viewModel.conteoPendientes.value)

        // 1. Confirmar directamente
        viewModel.confirmarSolicitud(solicitudEntrada, "Daniel Aedo")
        advanceUntilIdle()
        coVerify(exactly = 1) { prodRepo.actualizarStock(10, 20) }
        coVerify(exactly = 1) {
            movRepo.resolverSolicitud(solicitudEntrada, Movimiento.ESTADO_ACREDITADO, 8, 8, "Faltante en góndola", "Daniel Aedo")
        }
        assertTrue(viewModel.uiState.value.mensaje.orEmpty().contains("Stock actualizado a 20"))
        viewModel.consumirMensajes()

        // 2. Modificar cantidad inválida y luego válida para acreditar
        viewModel.iniciarModificacion(solicitudSalida)
        viewModel.onCantidadEditadaChange("0")
        viewModel.confirmarModificacionYAcreditar("Daniel Aedo")
        assertEquals("Ingrese una cantidad válida mayor a 0", viewModel.uiState.value.errorCantidad)

        viewModel.onCantidadEditadaChange("5")
        viewModel.onMotivoEditadoChange("Despacho ajustado por bodega")
        viewModel.confirmarModificacionYAcreditar("Daniel Aedo")
        advanceUntilIdle()
        coVerify(exactly = 1) { prodRepo.actualizarStock(10, 7) }
        coVerify(exactly = 1) {
            movRepo.resolverSolicitud(solicitudSalida, Movimiento.ESTADO_ACREDITADO, -5, 5, "Despacho ajustado por bodega", "Daniel Aedo")
        }

        // 3. Rechazar sin tocar stock
        viewModel.rechazarSolicitud(solicitudSalida, "Daniel Aedo")
        advanceUntilIdle()
        coVerify(exactly = 1) {
            movRepo.resolverSolicitud(solicitudSalida, Movimiento.ESTADO_RECHAZADO, -3, 3, "Despacho", "Daniel Aedo")
        }
        assertTrue(viewModel.uiState.value.mensaje.orEmpty().contains("rechazada"))

        // 4. Error cuando producto no existe
        coEvery { prodRepo.obtenerPorCodigo("9999") } returns null
        viewModel.confirmarSolicitud(solicitudEntrada.copy(codigoBarras = "9999"), "Daniel Aedo")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.error.orEmpty().contains("No existe el producto"))

        viewModel.cerrarModificacion()
        job1.cancel()
        job2.cancel()
    }

    private suspend fun TestScope.escenario42_adminUsuarios_listaFiltraYModificaUsuario() {
        val app = mockk<Application>(relaxed = true)
        val dao = mockk<UsuarioDAO>(relaxed = true)
        val api = mockk<UsuarioApiService>(relaxed = true)
        val usuarioInicial = Usuario(
            email = "test1@bexai.cl",
            nombre = "Patricio Céspedes",
            puesto = "Operador de Terreno",
            rol = "Operador",
            password = "1234"
        )
        every { dao.listarUsuarios() } returns flowOf(listOf(usuarioInicial))
        coEvery { dao.contarUsuarios() } returns 1
        coEvery { dao.obtenerPorEmail("test1@bexai.cl") } returns usuarioInicial
        coEvery { dao.actualizarPorEmail(any(), any(), any(), any(), any()) } returns 1
        coEvery { api.listarUsuarios() } returns Response.success(
            listOf(
                UsuarioRemotoDto(id = 1, email = "test1@bexai.cl", nombre = "Patricio Céspedes", puesto = "Operador de Terreno", rol = "Operador"),
                UsuarioRemotoDto(id = 2, email = "nuevo@bexai.cl", nombre = "Nuevo Admin", puesto = "Administrador", rol = "Admin")
            )
        )
        coEvery { dao.obtenerPorEmail("nuevo@bexai.cl") } returns null
        coEvery { api.obtenerUsuarioPorEmail("test1@bexai.cl") } returns Response.success(
            UsuarioRemotoDto(id = 1, email = "test1@bexai.cl", nombre = "Patricio Céspedes", puesto = "Operador de Terreno", rol = "Operador")
        )
        coEvery { api.actualizarPerfil(eq(1L), any()) } returns Response.success(
            UsuarioRemotoDto(id = 1, email = "test1@bexai.cl", nombre = "Patricio Admin", puesto = "Administrador", rol = "Admin")
        )

        val repo = UsuarioRepository(dao, api)
        val viewModel = AdminUsuariosViewModel(app, repo)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.usuarios.collect() }
        advanceUntilIdle()

        assertEquals(1, viewModel.usuarios.value.size)
        viewModel.onBusquedaChange("patricio")
        advanceUntilIdle()
        assertEquals(1, viewModel.usuarios.value.size)
        viewModel.onBusquedaChange("inexistente")
        advanceUntilIdle()
        assertEquals(0, viewModel.usuarios.value.size)
        viewModel.onBusquedaChange("")

        viewModel.iniciarEdicion(usuarioInicial)
        viewModel.onNombreChange("Ab")
        viewModel.onNuevaPasswordChange("12")
        viewModel.guardarEdicion()
        assertEquals("Ingrese al menos 3 caracteres", viewModel.edicionState.value.errorNombre)
        assertEquals("La contraseña debe tener mínimo 4 caracteres", viewModel.edicionState.value.errorPassword)

        viewModel.onNombreChange("Patricio Admin")
        viewModel.onRolChange("Admin")
        viewModel.onNuevaPasswordChange("5678")
        viewModel.guardarEdicion()
        advanceUntilIdle()

        coVerify(exactly = 1) {
            dao.actualizarPorEmail("test1@bexai.cl", "Patricio Admin", "Administrador", "Admin", "5678")
        }
        assertTrue(viewModel.edicionState.value.mensajeExito.orEmpty().contains("Administrador"))
        viewModel.consumirMensajeExito()
        viewModel.sincronizar()
        advanceUntilIdle()
        viewModel.cerrarEdicion()
        job.cancel()
    }

    private suspend fun TestScope.escenario43_movimientoRepository_resolverSolicitudAcreditadoYRechazado() {
        val dao = mockk<MovimientoDAO>(relaxed = true)
        val api = mockk<MovimientoApiService>(relaxed = true)
        coEvery { dao.actualizarResolucion(any(), any(), any(), any(), any(), any()) } returns 1
        coEvery { api.registrarMovimiento(any()) } returns Response.success(mockk(relaxed = true))

        val repo = MovimientoRepository(dao, api)
        val mov = Movimiento(
            id = 50,
            codigoBarras = "780555",
            tipo = "Entrada",
            cantidad = 5,
            cantidadSolicitada = 5,
            motivo = "Ingreso",
            tienda = "Bodega",
            estado = Movimiento.ESTADO_PENDIENTE,
            solicitante = "Operador"
        )

        assertTrue(repo.resolverSolicitud(mov, Movimiento.ESTADO_ACREDITADO, 6, 6, "Ajustado", "Bodega"))
        coVerify(exactly = 1) { api.registrarMovimiento(any()) }

        assertTrue(repo.resolverSolicitud(mov, Movimiento.ESTADO_RECHAZADO, 5, 5, "Rechazado", "Bodega"))
        coVerify(exactly = 1) { api.registrarMovimiento(any()) }
    }

    private suspend fun TestScope.escenario44_ajusteYProducto_consultaFichaYModificaStockDirecto() {
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        val producto = Producto(
            id = 15,
            codigoBarras = "780555",
            nombre = "Jugo Naranja 1L",
            categoria = "Bebidas",
            precio = 1490.0,
            stock = 12,
            stockMinimo = 5
        )
        every { prodRepo.productos } returns flowOf(listOf(producto))
        every { prodRepo.productosBajoStock() } returns flowOf(emptyList())
        coEvery { prodRepo.obtenerPorCodigo("780555") } returns producto
        coEvery { prodRepo.obtenerPorId(15) } returns producto
        coEvery { movRepo.registrar(any()) } returns 1L

        val ajusteVm = AjusteViewModel(app, prodRepo, movRepo)
        ajusteVm.buscarProductoPorCodigo("780555")
        advanceUntilIdle()
        assertEquals("Jugo Naranja 1L", ajusteVm.estado.value.productoSeleccionado?.nombre)

        ajusteVm.buscarProductoPorCodigo("")
        assertNull(ajusteVm.estado.value.productoSeleccionado)

        val prodVm = ProductoViewModel(app, prodRepo, movRepo)
        prodVm.modificarStockDirecto(15, -1, "Salida", "Inválido", "Bodega", "Daniel")
        assertEquals("El stock resultante no puede ser negativo", prodVm.conteoError.value)

        prodVm.modificarStockDirecto(15, 20, "Entrada", "Reposición directa", "Bodega", "Daniel")
        advanceUntilIdle()
        assertTrue(prodVm.conteoGuardado.value)
        coVerify(exactly = 1) { prodRepo.actualizarStock(15, 20) }
        coVerify(exactly = 1) {
            movRepo.registrar(
                match {
                    it.estado == Movimiento.ESTADO_ACREDITADO &&
                        it.productoNombre == "Jugo Naranja 1L" &&
                        it.stockAnterior == 12 &&
                        it.stockNuevo == 20 &&
                        it.cantidad == 8 &&
                        it.solicitante == "Daniel" &&
                        it.aprobadoPor == "Daniel" &&
                        it.motivo == "Reposición directa" &&
                        it.fechaMillis > 0L
                }
            )
        }

        // Gestión de fotografía del producto (asignar, reemplazar y eliminar)
        prodVm.onImagenUrlChange("/api/productos/imagenes/prod_demo.jpg")
        assertEquals("/api/productos/imagenes/prod_demo.jpg", prodVm.form.value.imagenUrl)
        prodVm.actualizarImagenProducto(15, "/api/productos/imagenes/prod_nuevo.jpg")
        advanceUntilIdle()
        assertEquals("/api/productos/imagenes/prod_nuevo.jpg", prodVm.detalle.value?.imagenUrl)
        prodVm.actualizarImagenProducto(15, null)
        advanceUntilIdle()
        assertNull(prodVm.detalle.value?.imagenUrl)
    }

    private suspend fun TestScope.escenario45_openFoodFacts_consultaExitosaNoEncontradoYError() {
        val apiOk = mockk<OpenFoodFactsApiService>()
        coEvery { apiOk.consultarProductoPorCodigo("7801610001622", any()) } returns Response.success(
            OpenFoodFactsResponseDto(
                code = "7801610001622",
                status = 1,
                product = OpenFoodFactsProductDto(
                    code = "7801610001622",
                    productNameEs = "Leche Entera",
                    brands = "Soprole",
                    categories = "es:Lácteos, Leches",
                    quantity = "1 L"
                )
            )
        )
        val repoOk = ProductoExternoRepository { apiOk }
        val encontrado = repoOk.consultarPorCodigo("7801610001622")
        assertTrue(encontrado is ResultadoProductoExterno.Encontrado)
        val info = (encontrado as ResultadoProductoExterno.Encontrado).info
        assertEquals("Leche Entera 1 L", info.nombre)
        assertEquals("Soprole", info.marca)
        assertEquals("Lácteos", info.categoria)
        assertEquals("1 L", info.unidadMedida)

        val api404 = mockk<OpenFoodFactsApiService>()
        coEvery { api404.consultarProductoPorCodigo("000000", any()) } returns Response.error(
            404,
            "{}".toResponseBody("application/json".toMediaType())
        )
        val repo404 = ProductoExternoRepository { api404 }
        assertTrue(repo404.consultarPorCodigo("000000") is ResultadoProductoExterno.NoEncontrado)

        val apiErr = mockk<OpenFoodFactsApiService>()
        coEvery { apiErr.consultarProductoPorCodigo("780999", any()) } throws IOException("sin red")
        val repoErr = ProductoExternoRepository { apiErr }
        assertTrue(repoErr.consultarPorCodigo("780999") is ResultadoProductoExterno.Error)
    }

    private suspend fun TestScope.escenario46_categorias_crudYReasignacionSegura() {
        val catDao = mockk<CategoriaDAO>(relaxed = true)
        val prodDao = mockk<ProductoDAO>(relaxed = true)
        val catApi = mockk<CategoriaApiService>(relaxed = true)
        coEvery { catDao.obtenerPorNombre("Orgánicos") } returns null
        coEvery { catDao.obtenerPorNombre("Lácteos") } returns Categoria(id = 1, nombre = "Lácteos")
        coEvery { prodDao.contarPorCategoria("Lácteos") } returns 3
        val repo = CategoriaRepository(catDao, prodDao, catApi)

        val creada = repo.crear("Orgánicos", "Productos ecológicos")
        assertTrue(creada is ResultadoCategoria.Exito)
        coVerify(exactly = 1) { catDao.insertar(match { it.nombre == "Orgánicos" }) }

        val duplicada = repo.crear("Lácteos")
        assertTrue(duplicada is ResultadoCategoria.Error)

        // Bloquea eliminación directa si tiene productos sin reasignar
        val bloqueo = repo.eliminar(Categoria(id = 1, nombre = "Lácteos"), reasignarA = null)
        assertTrue(bloqueo is ResultadoCategoria.Error)

        // Permite eliminar cuando se reasignan productos de forma segura
        val okEliminar = repo.eliminar(Categoria(id = 1, nombre = "Lácteos"), reasignarA = "Abarrotes")
        assertTrue(okEliminar is ResultadoCategoria.Exito)
        coVerify(exactly = 1) { prodDao.renombrarCategoria("Lácteos", "Abarrotes") }
        coVerify(exactly = 1) { catDao.eliminar(match { it.id == 1 }) }
    }

    private fun escenario47_dashboardBi_calculaKpisSucursalesYFiltrosReales() {
        val ahora = System.currentTimeMillis()
        val productos = listOf(
            Producto(id = 1, codigoBarras = "101", nombre = "Leche", categoria = "Lácteos", precio = 1000.0, stock = 20, stockMinimo = 10, sucursal = "Bodega Pudahuel (Central)"),
            Producto(id = 2, codigoBarras = "102", nombre = "Agua", categoria = "Bebidas", precio = 500.0, stock = 0, stockMinimo = 10, sucursal = "Sucursal Santiago Centro"),
            Producto(id = 3, codigoBarras = "103", nombre = "Arroz", categoria = "Abarrotes", precio = 1500.0, stock = 4, stockMinimo = 8, sucursal = "Sucursal Santiago Centro")
        )
        val movimientos = listOf(
            Movimiento(id = 1, codigoBarras = "101", tipo = "Entrada", cantidad = 5, tienda = "Bodega Pudahuel (Central)", fechaMillis = ahora, estado = Movimiento.ESTADO_ACREDITADO),
            Movimiento(id = 2, codigoBarras = "102", tipo = "Salida", cantidad = -2, tienda = "Sucursal Santiago Centro", fechaMillis = ahora, estado = Movimiento.ESTADO_PENDIENTE)
        )

        val global = DashboardViewModel.calcularEstadoBi(productos, movimientos, FiltroDashboardBi(), ahora)
        assertEquals(3, global.totalProductos)
        assertEquals(26000.0, global.valorTotalInventarioClp, 0.01)
        assertEquals(2, global.productosBajoMinimo)
        assertEquals(1, global.productosSinStock)
        assertEquals(2, global.movimientosPeriodo)
        assertEquals(1, global.solicitudesPendientes)
        assertEquals("Bodega Pudahuel (Central)", global.sucursalMayorValor?.sucursal)
        assertEquals("Bodega Pudahuel (Central)", global.sucursalMejorDisponibilidad?.sucursal)
        assertEquals(100f, global.sucursalMejorDisponibilidad?.disponibilidadPorcentaje ?: 0f, 0.1f)

        val filtradoSuc = DashboardViewModel.calcularEstadoBi(
            productos,
            movimientos,
            FiltroDashboardBi(sucursal = "Sucursal Santiago Centro", periodo = PeriodoDashboard.ULTIMOS_7_DIAS),
            ahora
        )
        assertEquals(2, filtradoSuc.totalProductos)
        assertEquals(1, filtradoSuc.movimientosPeriodo)
    }

    private suspend fun TestScope.escenario48_inventarioMultisucursalYOpenFoodFactsRegistro() {
        // 1) Inventario independiente por sucursal: mismo producto con stock diferente en T-01 y T-02
        val registros = mutableMapOf<Pair<Int, String>, BranchInventory>(
            (1 to Branch.ID_PUDAHUEL) to BranchInventory(1, 1, Branch.ID_PUDAHUEL, stockActual = 30, stockMinimo = 10),
            (1 to Branch.ID_SANTIAGO_CENTRO) to BranchInventory(2, 1, Branch.ID_SANTIAGO_CENTRO, stockActual = 8, stockMinimo = 5)
        )
        val branchDao = mockk<BranchDAO>(relaxed = true)
        val invDao = mockk<BranchInventoryDAO>(relaxed = true)
        val prodDao = mockk<ProductoDAO>(relaxed = true)

        coEvery { invDao.obtenerRegistro(any(), any()) } answers {
            registros[firstArg<Int>() to secondArg<String>()]
        }
        coEvery { invDao.actualizarStockYMinimo(any(), any(), any(), any(), any()) } answers {
            val key = firstArg<Int>() to secondArg<String>()
            val prev = registros[key]
            if (prev != null) {
                registros[key] = prev.copy(stockActual = arg(2), stockMinimo = arg(3))
                1
            } else 0
        }
        coEvery { invDao.actualizarStock(any(), any(), any(), any()) } answers {
            val key = firstArg<Int>() to secondArg<String>()
            val prev = registros[key]
            if (prev != null) {
                registros[key] = prev.copy(stockActual = arg(2))
                1
            } else 0
        }
        coEvery { invDao.guardarOActualizar(any()) } answers {
            val item = firstArg<BranchInventory>()
            registros[item.productoId to item.sucursalId] = item
            item.id.toLong().coerceAtLeast(10L)
        }

        val invRepo = InventarioSucursalRepository(branchDao, invDao, prodDao, inventarioApi = null, productoApi = null)

        // Modificar stock en T-01 (30 -> 18) NO altera T-02 (sigue en 8)
        invRepo.guardarStockEnSucursal(1, Branch.ID_PUDAHUEL, nuevoStock = 18, nuevoStockMinimo = 10)
        assertEquals(18, registros[1 to Branch.ID_PUDAHUEL]?.stockActual)
        assertEquals(8, registros[1 to Branch.ID_SANTIAGO_CENTRO]?.stockActual)

        // Transferir 5 uds de T-01 -> T-02 (T-01: 13, T-02: 13)
        val resTransf = invRepo.transferirStock(1, Branch.ID_PUDAHUEL, Branch.ID_SANTIAGO_CENTRO, 5, "Reposición")
        assertTrue(resTransf.exito)
        assertEquals(13, registros[1 to Branch.ID_PUDAHUEL]?.stockActual)
        assertEquals(13, registros[1 to Branch.ID_SANTIAGO_CENTRO]?.stockActual)

        // 2) Open Food Facts: producto encontrado con imagen frontal + categoría manual (NO sobrescribe categoría)
        val apiOff = mockk<OpenFoodFactsApiService>()
        coEvery { apiOff.consultarProductoPorCodigo("7801610009999", any()) } returns Response.success(
            OpenFoodFactsResponseDto(
                code = "7801610009999",
                status = 1,
                product = OpenFoodFactsProductDto(
                    code = "7801610009999",
                    productNameEs = "Yogurt Griego",
                    brands = "Soprole",
                    categories = "es:Lácteos",
                    quantity = "150 g",
                    selectedImages = OpenFoodFactsSelectedImagesDto(
                        front = OpenFoodFactsSelectedImageVariantDto(
                            display = mapOf("es" to "https://images.openfoodfacts.org/yogurt.jpg")
                        )
                    )
                )
            )
        )
        coEvery { apiOff.consultarProductoPorCodigo("7800000001111", any()) } returns Response.success(
            OpenFoodFactsResponseDto(
                code = "7800000001111",
                status = 1,
                product = OpenFoodFactsProductDto(
                    code = "7800000001111",
                    productName = "Pan Sin Foto",
                    brands = ""
                )
            )
        )
        coEvery { apiOff.consultarProductoPorCodigo("7804290000000", any()) } returns Response.error(
            429,
            "{}".toResponseBody("application/json".toMediaType())
        )
        val offRepo = ProductoExternoRepository(
            apiProvider = { apiOff },
            ioDispatcher = UnconfinedTestDispatcher(testScheduler)
        )

        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        every { prodRepo.productos } returns flowOf(emptyList())
        every { prodRepo.productosBajoStock() } returns flowOf(emptyList())
        coEvery { prodRepo.obtenerPorCodigo("7801610009999") } returns null
        coEvery { prodRepo.obtenerPorCodigo("7800000001111") } returns null
        coEvery { prodRepo.obtenerPorCodigo("7801234567890") } returns Producto(
            id = 5,
            codigoBarras = "7801234567890",
            nombre = "Leche Existente"
        )

        val prodVm = ProductoViewModel(app, prodRepo, movRepo, offRepo)
        prodVm.consultarProductoExterno("7801610009999")
        advanceUntilIdle()
        assertEquals("Yogurt Griego 150 g", prodVm.form.value.nombre)
        assertEquals("Soprole", prodVm.form.value.marca)
        assertEquals("https://images.openfoodfacts.org/yogurt.jpg", prodVm.form.value.imagenUrl)
        // Categoría permanece vacía (selección manual obligatoria desde categorías BexAi)
        assertEquals("", prodVm.form.value.categoria)

        // Producto sin fotografía -> imagenUrl nula
        prodVm.limpiarFormulario()
        prodVm.consultarProductoExterno("7800000001111")
        advanceUntilIdle()
        assertEquals("Pan Sin Foto", prodVm.form.value.nombre)
        assertNull(prodVm.form.value.imagenUrl)

        // Prevención de duplicados: si el código ya existe localmente, no sobrescribe ni consulta API
        prodVm.consultarProductoExterno("7801234567890")
        advanceUntilIdle()
        assertTrue(prodVm.estadoExterno.value is ResultadoProductoExterno.DuplicadoLocal)
        assertTrue(prodVm.form.value.errorCodigoBarras.orEmpty().contains("Leche Existente"))

        // Error 429 rate-limit manejado explícitamente
        val res429 = offRepo.consultarPorCodigo("7804290000000")
        assertTrue(res429 is ResultadoProductoExterno.Error)

        // 3) Dashboard consolidado multisucursal: mismo SKU en 2 sucursales -> 1 SKU único + desglose de 2 sucursales
        val invMultisucursal = listOf(
            Producto(id = 1, codigoBarras = "7801234567890", nombre = "Leche 1L", categoria = "Lácteos", precio = 1000.0, stock = 20, stockMinimo = 10, sucursal = Branch.NOMBRE_PUDAHUEL),
            Producto(id = 1, codigoBarras = "7801234567890", nombre = "Leche 1L", categoria = "Lácteos", precio = 1000.0, stock = 4, stockMinimo = 8, sucursal = Branch.NOMBRE_SANTIAGO_CENTRO)
        )
        val biConsolidado = DashboardViewModel.calcularEstadoBi(invMultisucursal, emptyList(), FiltroDashboardBi())
        assertEquals(1, biConsolidado.totalProductos)
        assertEquals(24, biConsolidado.totalUnidades)
        assertEquals(24000.0, biConsolidado.valorTotalInventarioClp, 0.01)
        assertEquals(2, biConsolidado.resumenPorSucursal.size)
        assertEquals(1, biConsolidado.productosBajoMinimo)
    }

    private suspend fun TestScope.escenario49_adminCategoriasViewModelYCategoriaRepositoryCompleto() {
        val catDao = mockk<CategoriaDAO>(relaxed = true)
        val prodDao = mockk<ProductoDAO>(relaxed = true)
        val catApi = mockk<CategoriaApiService>(relaxed = true)
        val catLacteos = Categoria(id = 1, nombre = "Lácteos", descripcion = "Leches")
        val catAbarrotes = Categoria(id = 2, nombre = "Abarrotes", descripcion = "Básicos")

        every { catDao.listarCategorias() } returns flowOf(listOf(catLacteos, catAbarrotes))
        coEvery { catDao.contarCategorias() } returns 0
        coEvery { catDao.obtenerPorNombre("Lácteos") } returns catLacteos
        coEvery { catDao.obtenerPorNombre("Abarrotes") } returns catAbarrotes
        coEvery { catDao.obtenerPorNombre("Bebidas") } returns null
        coEvery { catDao.obtenerPorNombre("Lácteos Frescos") } returns null
        coEvery { prodDao.contarPorCategoria("Lácteos") } returns 2
        coEvery { prodDao.contarPorCategoria("Abarrotes") } returns 0
        coEvery { catApi.listarCategorias() } returns Response.success(
            listOf(
                CategoriaRemotaDto(id = 10, nombre = "Lácteos", descripcion = "Actualizada"),
                CategoriaRemotaDto(id = 11, nombre = "Bebidas", descripcion = "Jugos")
            )
        )
        coEvery { catApi.actualizarCategoria(any(), any()) } returns Response.success(
            CategoriaRemotaDto(id = 10, nombre = "Lácteos Frescos", descripcion = "Fresco")
        )
        coEvery { catApi.eliminarCategoria(any(), any()) } returns Response.success(Unit)

        val repo = CategoriaRepository(catDao, prodDao, catApi)
        repo.sembrarSiVacio()
        coVerify(atLeast = 1) { catDao.insertar(any()) }

        repo.sincronizarDesdeServidor()
        coVerify(atLeast = 1) { catDao.actualizar(any()) }

        assertTrue(repo.crear("A") is ResultadoCategoria.Error)
        assertTrue(repo.actualizar(catLacteos, "A", "") is ResultadoCategoria.Error)
        assertTrue(repo.actualizar(catLacteos, "Abarrotes", "") is ResultadoCategoria.Error)
        assertTrue(repo.actualizar(catLacteos, "Lácteos Frescos", "Fresco") is ResultadoCategoria.Exito)
        assertTrue(repo.eliminar(catLacteos, "Lácteos") is ResultadoCategoria.Error)
        assertTrue(repo.eliminar(catAbarrotes, null) is ResultadoCategoria.Exito)
        assertEquals(2, repo.contarProductosEnCategoria("Lácteos"))

        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        every { prodRepo.productos } returns flowOf(
            listOf(Producto(id = 1, codigoBarras = "111", nombre = "Leche", categoria = "Lácteos"))
        )
        val catRepoMock = mockk<CategoriaRepository>(relaxed = true)
        every { catRepoMock.categorias } returns flowOf(listOf(catLacteos, catAbarrotes))
        coEvery { catRepoMock.crear("Snacks", "Dulces") } returns ResultadoCategoria.Exito("Creada")
        coEvery { catRepoMock.crear("Duplicada", "") } returns ResultadoCategoria.Error("Ya existe")
        coEvery { catRepoMock.actualizar(catLacteos, "Lácteos Pro", "Desc") } returns ResultadoCategoria.Exito("Editada")
        coEvery { catRepoMock.eliminar(catLacteos, "Abarrotes") } returns ResultadoCategoria.Exito("Eliminada")
        coEvery { catRepoMock.eliminar(catAbarrotes, null) } returns ResultadoCategoria.Error("Error")

        val vm = AdminCategoriasViewModel(app, catRepoMock, prodRepo)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { vm.categoriasConConteo.collect() }
        advanceUntilIdle()
        assertEquals(2, vm.categoriasConConteo.value.size)

        vm.sincronizar()
        vm.abrirCrear()
        vm.onNombreChange("A")
        vm.guardar()
        assertNotNull(vm.uiState.value.errorNombre)

        vm.onNombreChange("Duplicada")
        vm.guardar()
        advanceUntilIdle()
        assertEquals("Ya existe", vm.uiState.value.errorNombre)

        vm.onNombreChange("Snacks")
        vm.onDescripcionChange("Dulces")
        vm.guardar()
        advanceUntilIdle()
        assertEquals("Creada", vm.uiState.value.mensajeExito)
        vm.consumirMensajes()
        assertNull(vm.uiState.value.mensajeExito)

        vm.abrirEditar(catLacteos)
        vm.onNombreChange("Lácteos Pro")
        vm.onDescripcionChange("Desc")
        vm.guardar()
        advanceUntilIdle()
        assertEquals("Editada", vm.uiState.value.mensajeExito)
        vm.cerrarDialogo()

        vm.solicitarEliminar(CategoriaConConteo(catLacteos, 1))
        vm.onCategoriaReasignacionChange("Abarrotes")
        vm.confirmarEliminar()
        advanceUntilIdle()
        assertEquals("Eliminada", vm.uiState.value.mensajeExito)

        vm.solicitarEliminar(CategoriaConConteo(catAbarrotes, 0))
        vm.cancelarEliminar()
        assertNull(vm.uiState.value.categoriaAEliminar)

        vm.solicitarEliminar(CategoriaConConteo(catAbarrotes, 0))
        vm.confirmarEliminar()
        advanceUntilIdle()
        assertEquals("Error", vm.uiState.value.mensajeError)

        job.cancel()
    }

    private suspend fun TestScope.escenario50_inventarioSucursalYProductoViewModelMultisucursalCompleto() {
        val branchDao = mockk<BranchDAO>(relaxed = true)
        val invDao = mockk<BranchInventoryDAO>(relaxed = true)
        val prodDao = mockk<ProductoDAO>(relaxed = true)
        val invApi = mockk<InventarioSucursalApiService>(relaxed = true)
        val prodApi = mockk<ProductoApiService>(relaxed = true)

        val prod1 = Producto(id = 1, codigoBarras = "7801610001622", nombre = "Leche 1L", marca = "Soprole", categoria = "Lácteos", precio = 1290.0, stock = 20, stockMinimo = 10, sucursal = Branch.NOMBRE_PUDAHUEL)
        val detalleT1 = InventarioSucursalDetalle(1, 1, prod1.codigoBarras, prod1.nombre, prod1.marca, prod1.categoria, prod1.precio, null, Branch.ID_PUDAHUEL, Branch.NOMBRE_PUDAHUEL, 20, 10)
        val detalleT2 = InventarioSucursalDetalle(2, 1, prod1.codigoBarras, prod1.nombre, prod1.marca, prod1.categoria, prod1.precio, null, Branch.ID_SANTIAGO_CENTRO, Branch.NOMBRE_SANTIAGO_CENTRO, 3, 8)

        every { branchDao.listarSucursales() } returns flowOf(Branch.predeterminadas)
        every { branchDao.listarHabilitadas() } returns flowOf(Branch.predeterminadas)
        every { invDao.listarTodoDetallado() } returns flowOf(listOf(detalleT1, detalleT2))
        every { invDao.listarPorSucursal(Branch.ID_PUDAHUEL) } returns flowOf(listOf(detalleT1))
        every { invDao.listarBajoMinimoGlobal() } returns flowOf(listOf(detalleT2))
        every { invDao.listarBajoMinimoPorSucursal(Branch.ID_SANTIAGO_CENTRO) } returns flowOf(listOf(detalleT2))
        every { invDao.listarSucursalesDeProducto(1) } returns flowOf(listOf(detalleT1, detalleT2))
        every { prodDao.listarProductosOrdenados() } returns flowOf(listOf(prod1))
        coEvery { prodDao.obtenerPorId(1) } returns prod1
        coEvery { prodDao.obtenerPorCodigo("7801610001622") } returns prod1
        coEvery { invDao.contarRegistros() } returns 0
        coEvery { invDao.obtenerRegistro(1, Branch.ID_PUDAHUEL) } returns BranchInventory(1, 1, Branch.ID_PUDAHUEL, 20, 10)
        coEvery { invDao.obtenerRegistro(1, Branch.ID_SANTIAGO_CENTRO) } returns null
        coEvery { invDao.obtenerRegistro(1, Branch.ID_PROVIDENCIA) } returns null
        coEvery { invDao.obtenerDetalle(1, Branch.ID_PUDAHUEL) } returns detalleT1
        coEvery { invDao.obtenerDetalle(1, Branch.ID_PROVIDENCIA) } returns null
        coEvery { invDao.obtenerDetallePorCodigo("7801610001622", Branch.ID_PUDAHUEL) } returns detalleT1
        coEvery { invDao.guardarOActualizar(any()) } returns 5L
        coEvery { prodApi.obtenerProductoPorCodigo("7801610001622") } returns Response.success(
            ProductoRemotoDto(id = 100L, codigoBarras = "7801610001622", nombre = "Leche 1L")
        )
        coEvery { invApi.listarSucursales() } returns Response.success(
            listOf(BranchRemotoDto(Branch.ID_PUDAHUEL, Branch.NOMBRE_PUDAHUEL, "Dir", "Bodega", true))
        )
        coEvery { invApi.listarTodoInventario() } returns Response.success(
            listOf(
                BranchInventoryRemotoDto(1L, 100L, "7801610001622", "Leche 1L", "Soprole", "Lácteos", 1290.0, null, Branch.ID_PUDAHUEL, Branch.NOMBRE_PUDAHUEL, 20, 10, 1000L),
                BranchInventoryRemotoDto(2L, 100L, "7801610001622", "Leche 1L", "Soprole", "Lácteos", 1290.0, null, Branch.ID_SANTIAGO_CENTRO, Branch.NOMBRE_SANTIAGO_CENTRO, 5, 5, 1000L)
            )
        )
        coEvery { invApi.actualizarStockSucursal(any(), any(), any()) } returns Response.success(
            BranchInventoryRemotoDto(1L, 100L, "7801610001622", "Leche 1L", "Soprole", "Lácteos", 1290.0, null, Branch.ID_PUDAHUEL, Branch.NOMBRE_PUDAHUEL, 25, 10, 1000L)
        )
        coEvery { invApi.transferirStock(any()) } returns Response.success(emptyList())

        val invRepo = InventarioSucursalRepository(branchDao, invDao, prodDao, invApi, prodApi)
        invRepo.inicializarYReconciliar(permitirDatosPrueba = true)
        invRepo.sincronizarDesdeServidor()
        assertNotNull(invRepo.obtenerDetalle(1, Branch.ID_PUDAHUEL))
        assertNotNull(invRepo.obtenerDetallePorCodigo("7801610001622", Branch.ID_PUDAHUEL))

        // Guardar nuevo registro en T-02 y actualizar existente en T-01
        invRepo.guardarStockEnSucursal(1, Branch.ID_SANTIAGO_CENTRO, 12, 4)
        invRepo.guardarStockEnSucursal(1, Branch.ID_PUDAHUEL, 25, 10)

        // Validaciones de transferencia (misma sucursal, cantidad inválida, origen inexistente, stock insuficiente, destino nuevo)
        assertFalse(invRepo.transferirStock(1, Branch.ID_PUDAHUEL, Branch.ID_PUDAHUEL, 5).exito)
        assertFalse(invRepo.transferirStock(1, Branch.ID_PUDAHUEL, Branch.ID_SANTIAGO_CENTRO, 0).exito)
        assertFalse(invRepo.transferirStock(1, Branch.ID_PROVIDENCIA, Branch.ID_PUDAHUEL, 2).exito)
        assertFalse(invRepo.transferirStock(1, Branch.ID_PUDAHUEL, Branch.ID_SANTIAGO_CENTRO, 50).exito)
        assertTrue(invRepo.transferirStock(1, Branch.ID_PUDAHUEL, Branch.ID_SANTIAGO_CENTRO, 5, "Envío").exito)

        // ProductoViewModel integrado con InventarioSucursalRepository y CategoriaRepository
        val app = mockk<Application>(relaxed = true)
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        val movRepo = mockk<MovimientoRepository>(relaxed = true)
        val catRepo = mockk<CategoriaRepository>(relaxed = true)
        every { prodRepo.productos } returns flowOf(listOf(prod1))
        every { prodRepo.productosBajoStock() } returns flowOf(emptyList())
        every { catRepo.categorias } returns flowOf(CategoriaRepository.categoriasIniciales)
        coEvery { prodRepo.obtenerPorId(1) } returns prod1
        coEvery { prodRepo.obtenerPorCodigo("7801610001622") } returns prod1
        coEvery { prodRepo.obtenerPorCodigo("7809990001111") } returns null
        coEvery { prodRepo.insertar(any()) } returns 9L
        coEvery { movRepo.registrar(any()) } returns 1L

        val apiOff = mockk<OpenFoodFactsApiService>()
        coEvery { apiOff.consultarProductoPorCodigo("7809990001111", any()) } returns Response.success(
            OpenFoodFactsResponseDto(
                code = "7809990001111",
                status = 1,
                product = OpenFoodFactsProductDto(
                    code = "7809990001111",
                    productNameEs = "Cereal Avena",
                    brands = "Quaker",
                    imageFrontUrl = "https://images.openfoodfacts.org/avena.jpg"
                )
            )
        )
        val offRepo = ProductoExternoRepository(UnconfinedTestDispatcher(testScheduler)) { apiOff }

        val vm = ProductoViewModel(app, prodRepo, movRepo, offRepo, catRepo, invRepo)
        val jobGlobal = launch(UnconfinedTestDispatcher(testScheduler)) { vm.inventarioGlobal.collect() }
        val jobSuc = launch(UnconfinedTestDispatcher(testScheduler)) { vm.inventarioPorSucursal(Branch.ID_PUDAHUEL).collect() }
        val jobBajoG = launch(UnconfinedTestDispatcher(testScheduler)) { vm.inventarioBajoMinimo(null).collect() }
        val jobBajoS = launch(UnconfinedTestDispatcher(testScheduler)) { vm.inventarioBajoMinimo(Branch.ID_SANTIAGO_CENTRO).collect() }
        val jobProdSuc = launch(UnconfinedTestDispatcher(testScheduler)) { vm.sucursalesDeProducto(1).collect() }
        advanceUntilIdle()

        vm.onBusquedaChange("Leche")
        advanceUntilIdle()
        vm.onBusquedaChange("")
        vm.sincronizarCatalogo()

        vm.cargarDetalleEnSucursal(1, Branch.ID_PUDAHUEL)
        advanceUntilIdle()
        assertEquals(20, vm.detalleSucursal.value?.stockActual)

        vm.cargarDetalleEnSucursal(1, Branch.ID_PROVIDENCIA)
        advanceUntilIdle()
        assertEquals(0, vm.detalleSucursal.value?.stockActual)

        vm.cargarParaEditar(1, Branch.ID_PUDAHUEL)
        advanceUntilIdle()
        vm.onMarcaChange("Soprole Chile")
        vm.onSucursalIdChange(Branch.ID_PUDAHUEL)
        vm.onStockChange("25")
        vm.guardar(Branch.NOMBRE_PUDAHUEL, "Sofía")
        advanceUntilIdle()
        assertTrue(vm.form.value.guardado)
        vm.consumirGuardado()

        vm.limpiarFormulario(Branch.ID_SANTIAGO_CENTRO)
        vm.consultarProductoExterno("7809990001111")
        advanceUntilIdle()
        vm.aplicarDatosExternosAlFormulario()
        vm.limpiarConsultaExterna()
        vm.onCategoriaChange("Abarrotes")
        vm.onPrecioChange("2990")
        vm.onStockChange("15")
        vm.onStockMinimoChange("5")
        vm.guardar(Branch.NOMBRE_SANTIAGO_CENTRO, "Sofía")
        advanceUntilIdle()

        vm.modificarStockDirecto(1, 10, "Ajuste / Conteo", "Conteo", Branch.NOMBRE_PUDAHUEL, "Daniel", Branch.ID_PUDAHUEL, -1)
        assertNotNull(vm.conteoError.value)
        vm.modificarStockDirecto(1, 16, "Ajuste / Conteo", "Conteo", Branch.NOMBRE_PUDAHUEL, "Daniel", Branch.ID_PUDAHUEL, 8)
        advanceUntilIdle()
        assertTrue(vm.conteoGuardado.value)
        vm.consumirConteoGuardado()

        vm.registrarConteo(1, "18", Branch.NOMBRE_PUDAHUEL, "Verificación", "Daniel", requiereAprobacion = false, sucursalId = Branch.ID_PUDAHUEL)
        advanceUntilIdle()
        vm.consumirConteoGuardado()

        vm.transferirStockEntreSucursales(1, Branch.ID_PUDAHUEL, Branch.ID_PUDAHUEL, 2, "Error", "Daniel")
        advanceUntilIdle()
        assertNotNull(vm.conteoError.value)
        vm.transferirStockEntreSucursales(1, Branch.ID_PUDAHUEL, Branch.ID_SANTIAGO_CENTRO, 4, "Traspaso", "Daniel")
        advanceUntilIdle()
        assertTrue(vm.conteoGuardado.value)

        // Subida real de archivo local en ProductoRepository
        val tempImg = java.io.File.createTempFile("bexai_test_", ".jpg")
        try {
            tempImg.writeBytes(byteArrayOf(1, 2, 3, 4))
            val prodApiUpload = mockk<ProductoApiService>(relaxed = true)
            coEvery { prodApiUpload.subirImagen(any()) } returns Response.success(
                ImagenUploadResponseDto("prod_test.jpg", "/api/productos/imagenes/prod_test.jpg")
            )
            coEvery { prodApiUpload.crearProducto(any()) } returns Response.success(
                ProductoRemotoDto(id = 55L, codigoBarras = "7805551112223", nombre = "Foto Test", imagenUrl = "/api/productos/imagenes/prod_test.jpg")
            )
            val prodDaoUpload = mockk<ProductoDAO>(relaxed = true)
            coEvery { prodDaoUpload.agregarProducto(any()) } returns 55L
            val prodRepoUpload = ProductoRepository(prodDaoUpload, prodApiUpload)
            prodRepoUpload.insertar(
                Producto(codigoBarras = "7805551112223", nombre = "Foto Test", imagenUrl = tempImg.absolutePath)
            )
            coVerify(exactly = 1) { prodApiUpload.subirImagen(any()) }
        } finally {
            tempImg.delete()
        }

        jobGlobal.cancel()
        jobSuc.cancel()
        jobBajoG.cancel()
        jobBajoS.cancel()
        jobProdSuc.cancel()
    }

    // =========================================================================
    // Helpers de prueba
    // =========================================================================

    private fun servicioDolar(valor: Double?): ExternalCurrencyApiService =
        object : ExternalCurrencyApiService {
            override suspend fun obtenerDolarObservado(): MindicadorDolarResponse {
                return MindicadorDolarResponse(
                    serie = if (valor == null) {
                        emptyList()
                    } else {
                        listOf(
                            MindicadorSerieDto(
                                fecha = "2026-12-05T12:00:00.000Z",
                                valor = valor
                            )
                        )
                    }
                )
            }
        }

    private fun servicioConError(): ExternalCurrencyApiService =
        object : ExternalCurrencyApiService {
            override suspend fun obtenerDolarObservado(): MindicadorDolarResponse {
                throw IOException("sin red")
            }
        }

    private fun contextoConPrefs(
        estados: MutableMap<String, Boolean> = mutableMapOf()
    ): Context {
        val context = mockk<Context>(relaxed = true)
        val prefs = mockk<SharedPreferences>(relaxed = true)
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { context.getSharedPreferences(any(), any()) } returns prefs
        every { prefs.edit() } returns editor
        every { prefs.getBoolean(any(), any()) } answers {
            estados[firstArg()] ?: secondArg()
        }
        every { editor.putBoolean(any(), any()) } answers {
            estados[firstArg()] = secondArg()
            editor
        }
        every { editor.apply() } returns Unit
        return context
    }
}

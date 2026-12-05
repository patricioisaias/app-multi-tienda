package com.example.multitienda

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.multitienda.modelo.ProductoFormModel
import com.example.multitienda.ui.components.ProductoFormulario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Suite 4 (adaptada del DOCX 3): prueba de interfaz con Compose UI + Robolectric.
 *
 * Se ejecuta en la JVM sin emulador y valida el contrato visual/funcional de
 * [ProductoFormulario]: render de valores, mensajes de error, callbacks de
 * edición, bloqueo durante el guardado y acciones de escanear, guardar y volver.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProductoFormularioComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun mostrarFormulario(
        form: ProductoFormModel = ProductoFormModel(),
        onCodigoBarrasChange: (String) -> Unit = {},
        onNombreChange: (String) -> Unit = {},
        onCategoriaChange: (String) -> Unit = {},
        onPrecioChange: (String) -> Unit = {},
        onStockChange: (String) -> Unit = {},
        onStockMinimoChange: (String) -> Unit = {},
        onEscanearCodigo: (() -> Unit)? = null,
        onGuardar: () -> Unit = {},
        onVolver: () -> Unit = {}
    ) {
        composeRule.setContent {
            MaterialTheme {
                ProductoFormulario(
                    form = form,
                    onCodigoBarrasChange = onCodigoBarrasChange,
                    onNombreChange = onNombreChange,
                    onCategoriaChange = onCategoriaChange,
                    onPrecioChange = onPrecioChange,
                    onStockChange = onStockChange,
                    onStockMinimoChange = onStockMinimoChange,
                    onEscanearCodigo = onEscanearCodigo,
                    onGuardar = onGuardar,
                    onVolver = onVolver
                )
            }
        }
    }

    @Test
    fun test01_renderizaTituloValoresYAccionesPrincipales() {
        mostrarFormulario(
            form = ProductoFormModel(
                codigoBarras = "7801234567890",
                nombre = "Leche entera 1L",
                categoria = "Lácteos",
                precio = "1290",
                stock = "20",
                stockMinimo = "5"
            )
        )

        composeRule.onNodeWithText("Complete los datos del producto").assertIsDisplayed()
        composeRule.onNodeWithTag("producto_codigo").assertTextContains("7801234567890")
        composeRule.onNodeWithTag("producto_nombre").assertTextContains("Leche entera 1L")
        composeRule.onNodeWithTag("producto_categoria").assertTextContains("Lácteos")
        composeRule.onNodeWithTag("producto_precio").assertTextContains("1290")
        composeRule.onNodeWithTag("producto_stock").assertTextContains("20")
        composeRule.onNodeWithTag("producto_stock_minimo").assertTextContains("5")
        composeRule.onNodeWithTag("producto_guardar")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
        composeRule.onNodeWithTag("producto_volver")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
    }

    @Test
    fun test02_muestraMensajesDeErrorDelModelo() {
        mostrarFormulario(
            form = ProductoFormModel(
                errorCodigoBarras = "El código es obligatorio",
                errorNombre = "Mínimo 3 caracteres",
                errorPrecio = "Precio inválido",
                errorStock = "Stock inválido"
            )
        )

        composeRule.onNodeWithText("El código es obligatorio").assertExists()
        composeRule.onNodeWithText("Mínimo 3 caracteres").assertExists()
        composeRule.onNodeWithText("Precio inválido").assertExists()
        composeRule.onNodeWithText("Stock inválido").assertExists()
    }

    @Test
    fun test03_propagaLosCambiosDeCadaCampoAlViewModel() {
        var form by mutableStateOf(ProductoFormModel())
        composeRule.setContent {
            MaterialTheme {
                ProductoFormulario(
                    form = form,
                    onCodigoBarrasChange = { form = form.copy(codigoBarras = it) },
                    onNombreChange = { form = form.copy(nombre = it) },
                    onCategoriaChange = { form = form.copy(categoria = it) },
                    onPrecioChange = { form = form.copy(precio = it) },
                    onStockChange = { form = form.copy(stock = it) },
                    onStockMinimoChange = { form = form.copy(stockMinimo = it) },
                    onGuardar = {},
                    onVolver = {}
                )
            }
        }

        composeRule.onNodeWithTag("producto_codigo").performTextReplacement("780999")
        composeRule.onNodeWithTag("producto_nombre").performTextReplacement("Arroz")
        composeRule.onNodeWithTag("producto_categoria").performTextReplacement("Abarrotes")
        composeRule.onNodeWithTag("producto_precio").performTextReplacement("1990")
        composeRule.onNodeWithTag("producto_stock").performTextReplacement("12")
        composeRule.onNodeWithTag("producto_stock_minimo").performTextReplacement("3")

        assertEquals("780999", form.codigoBarras)
        assertEquals("Arroz", form.nombre)
        assertEquals("Abarrotes", form.categoria)
        assertEquals("1990", form.precio)
        assertEquals("12", form.stock)
        assertEquals("3", form.stockMinimo)
    }

    @Test
    fun test04_duranteElGuardado_deshabilitaElBotonYAnunciaProcesando() {
        mostrarFormulario(form = ProductoFormModel(guardando = true))

        composeRule.onNodeWithTag("producto_guardar").assertIsNotEnabled()
        composeRule.onNodeWithText("Procesando...").assertExists()
    }

    @Test
    fun test05_botonEscanear_soloApareceCuandoHayCallbackYSePuedePulsar() {
        var escaneos = 0
        mostrarFormulario(onEscanearCodigo = { escaneos++ })

        composeRule.onNodeWithTag("producto_escanear").assertIsDisplayed().performClick()

        assertEquals(1, escaneos)
    }

    @Test
    fun test06_sinCallbackDeEscaneo_ocultaElBoton() {
        mostrarFormulario(onEscanearCodigo = null)

        composeRule.onNodeWithTag("producto_escanear").assertDoesNotExist()
    }

    @Test
    fun test07_guardarYVolver_invocanSusCallbacksUnaVez() {
        var guardados = 0
        var vueltas = 0
        mostrarFormulario(
            onGuardar = { guardados++ },
            onVolver = { vueltas++ }
        )

        composeRule.onNodeWithTag("producto_guardar").performScrollTo().performClick()
        composeRule.onNodeWithTag("producto_volver").performScrollTo().performClick()

        assertEquals(1, guardados)
        assertEquals(1, vueltas)
        assertTrue(guardados == 1 && vueltas == 1)
    }
}

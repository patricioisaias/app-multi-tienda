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
 * [ProductoFormulario]. Cada test agrupa escenarios relacionados usando estado
 * mutable para conservar todas las aserciones: render, errores, callbacks,
 * bloqueo durante el guardado y acciones de escanear, guardar y volver.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProductoFormularioComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun renderizaYPropagaCambios() {
        var form by mutableStateOf(
            ProductoFormModel(
                codigoBarras = "7801234567890",
                nombre = "Leche entera 1L",
                categoria = "Lácteos",
                precio = "1290",
                stock = "20",
                stockMinimo = "5"
            )
        )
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

        // Escenario: renderiza título, valores iniciales y acciones principales.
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

        // Escenario: cada campo propaga su cambio al estado del ViewModel (Categoría vía dropdown).
        composeRule.onNodeWithTag("producto_codigo").performTextReplacement("780999")
        composeRule.onNodeWithTag("producto_nombre").performTextReplacement("Arroz")
        composeRule.onNodeWithTag("producto_categoria").performClick()
        composeRule.onNodeWithText("Abarrotes").performClick()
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
    fun erroresYEstadoDeCarga() {
        var form by mutableStateOf(
            ProductoFormModel(
                errorCodigoBarras = "El código es obligatorio",
                errorNombre = "Mínimo 3 caracteres",
                errorPrecio = "Precio inválido",
                errorStock = "Stock inválido"
            )
        )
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

        // Escenario: muestra los mensajes de error del modelo.
        composeRule.onNodeWithText("El código es obligatorio").assertExists()
        composeRule.onNodeWithText("Mínimo 3 caracteres").assertExists()
        composeRule.onNodeWithText("Precio inválido").assertExists()
        composeRule.onNodeWithText("Stock inválido").assertExists()

        // Escenario: durante el guardado deshabilita el botón y anuncia el proceso.
        form = ProductoFormModel(guardando = true)

        composeRule.onNodeWithTag("producto_guardar")
            .performScrollTo()
            .assertIsNotEnabled()
        composeRule.onNodeWithText("Procesando...").assertExists()
    }

    @Test
    fun accionesEscaneoGuardarYVolver() {
        var escanear by mutableStateOf<(() -> Unit)?>(null)
        var escaneos = 0
        var guardados = 0
        var vueltas = 0

        composeRule.setContent {
            MaterialTheme {
                ProductoFormulario(
                    form = ProductoFormModel(),
                    onCodigoBarrasChange = {},
                    onNombreChange = {},
                    onCategoriaChange = {},
                    onPrecioChange = {},
                    onStockChange = {},
                    onStockMinimoChange = {},
                    onEscanearCodigo = escanear,
                    onGuardar = { guardados++ },
                    onVolver = { vueltas++ }
                )
            }
        }

        // Escenario: sin callback de escaneo, el botón no existe.
        composeRule.onNodeWithTag("producto_escanear").assertDoesNotExist()

        // Escenario: con callback, el botón aparece y se puede pulsar.
        escanear = { escaneos++ }
        composeRule.onNodeWithTag("producto_escanear").assertIsDisplayed().performClick()

        assertEquals(1, escaneos)

        // Escenario: guardar y volver invocan sus callbacks una vez.
        composeRule.onNodeWithTag("producto_guardar").performScrollTo().performClick()
        composeRule.onNodeWithTag("producto_volver").performScrollTo().performClick()

        assertEquals(1, guardados)
        assertEquals(1, vueltas)
        assertTrue(guardados == 1 && vueltas == 1)
    }
}

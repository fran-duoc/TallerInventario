package com.taller.inventario

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.taller.inventario.data.repository.ProductoRepository
import com.taller.inventario.ui.producto.ProductoFormScreen
import com.taller.inventario.ui.producto.ProductoViewModel
import com.taller.inventario.ui.theme.TallerInventarioTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProductoViewTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun verificarElementosFormulario() {

        val repository = mockk<ProductoRepository>(relaxed = true)

        every {
            repository.getAllProductos()
        } returns flowOf(emptyList())

        val viewModel = ProductoViewModel(repository)

        composeTestRule.setContent {
            TallerInventarioTheme {
                ProductoFormScreen(
                    viewModel = viewModel,
                    onNavigateBack = {}
                )
            }
        }

        composeTestRule
            .onNodeWithText("Nuevo Repuesto")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Código de Repuesto *")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Cancelar")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Guardar")
            .performScrollTo()
            .assertIsDisplayed()
    }
}

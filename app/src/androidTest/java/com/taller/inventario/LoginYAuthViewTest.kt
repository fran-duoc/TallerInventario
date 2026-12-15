package com.taller.inventario

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.taller.inventario.data.local.SesionLocalDao
import com.taller.inventario.data.repository.AuthRepository
import com.taller.inventario.ui.auth.AuthViewModel
import com.taller.inventario.ui.auth.LoginScreen
import com.taller.inventario.ui.auth.RegistroScreen
import com.taller.inventario.ui.theme.TallerInventarioTheme
import io.mockk.coEvery
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoginYAuthViewTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun loginScreen_muestraValidacionesYAutorrellenoDemo() {
        val sesionDao = mockk<SesionLocalDao>(relaxed = true)
        coEvery { sesionDao.getSesion() } returns null
        val repo = AuthRepository(sesionDao, mockk(relaxed = true), mockk(relaxed = true))
        val vm = AuthViewModel(repo)

        composeTestRule.setContent {
            TallerInventarioTheme {
                LoginScreen(
                    viewModel = vm,
                    onNavigateToRegistro = {},
                    onNavigateToRecuperar = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Iniciar Sesión").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ingresar").performClick()
        composeTestRule.onNodeWithText("El correo electrónico es obligatorio").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ingresa tu contraseña").assertIsDisplayed()

        // Probar chip de cuenta de demostración
        composeTestRule.onNodeWithText("Admin").performScrollTo().performClick()
        composeTestRule.onNodeWithText("admin@taller.cl").assertIsDisplayed()
    }

    @Test
    fun registroScreen_validaCamposObligatorios() {
        val sesionDao = mockk<SesionLocalDao>(relaxed = true)
        coEvery { sesionDao.getSesion() } returns null
        val repo = AuthRepository(sesionDao, mockk(relaxed = true), mockk(relaxed = true))
        val vm = AuthViewModel(repo)

        composeTestRule.setContent {
            TallerInventarioTheme {
                RegistroScreen(viewModel = vm, onNavigateBack = {})
            }
        }

        composeTestRule.onNodeWithText("Registro de Usuario").assertIsDisplayed()
        composeTestRule.onNodeWithText("Crear Cuenta").performScrollTo().performClick()
        composeTestRule.onNodeWithText("El nombre es obligatorio").assertIsDisplayed()
        composeTestRule.onNodeWithText("El correo electrónico es obligatorio").assertIsDisplayed()
    }
}

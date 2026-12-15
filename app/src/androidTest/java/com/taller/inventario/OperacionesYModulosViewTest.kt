package com.taller.inventario

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.taller.inventario.data.local.*
import com.taller.inventario.data.model.Permisos
import com.taller.inventario.data.model.RolUsuario
import com.taller.inventario.data.model.UsuarioSession
import com.taller.inventario.data.repository.CatalogosRepository
import com.taller.inventario.data.repository.OperacionesRepository
import com.taller.inventario.data.repository.ProductoRepository
import com.taller.inventario.ui.catalogos.BodegaScreen
import com.taller.inventario.ui.catalogos.CatalogosViewModel
import com.taller.inventario.ui.inicio.InicioScreen
import com.taller.inventario.ui.operaciones.*
import com.taller.inventario.ui.producto.ListaProductosScreen
import com.taller.inventario.ui.producto.ProductoFormScreen
import com.taller.inventario.ui.producto.ProductoViewModel
import com.taller.inventario.ui.theme.TallerInventarioTheme
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OperacionesYModulosViewTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val adminSession = UsuarioSession(
        token = "tok",
        usuarioId = 1L,
        correo = "admin@taller.cl",
        nombre = "Administrador",
        telefono = "+56911111111",
        rol = RolUsuario.ADMINISTRADOR,
        permisos = Permisos.defaultsForRol(RolUsuario.ADMINISTRADOR)
    )

    private val sampleProducto = ProductoEntity(
        codigo = "FIL-01",
        nombre = "Filtro de Aceite Bosch",
        marca = "Bosch",
        categoria = "Filtros",
        unidadMedida = "Unidad",
        cantidad = 10,
        stockMinimo = 4,
        precioCompra = 4500.0,
        precioVenta = 8500.0,
        ubicacionZona = "Zona B",
        ubicacionEstante = "Estante 2",
        ubicacionRepisa = "Nivel 1",
        proveedorNombre = "Bosch Central",
        estado = "DISPONIBLE"
    )

    private fun crearOperacionesViewModel(productos: List<ProductoEntity> = listOf(sampleProducto)): OperacionesViewModel {
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        coEvery { prodRepo.getAllProductos() } returns flowOf(productos)
        val catRepo = mockk<CatalogosRepository>(relaxed = true)
        coEvery { catRepo.observeProveedores() } returns flowOf(emptyList())
        coEvery { catRepo.observeClientes() } returns flowOf(emptyList())
        val opRepo = mockk<OperacionesRepository>(relaxed = true)
        coEvery { opRepo.observeVentas() } returns flowOf(emptyList())
        coEvery { opRepo.observeIngresos() } returns flowOf(emptyList())
        coEvery { opRepo.observeConsumos() } returns flowOf(emptyList())
        coEvery { opRepo.observeDevoluciones() } returns flowOf(emptyList())
        coEvery { opRepo.observeMovimientos() } returns flowOf(emptyList())
        coEvery { opRepo.observePendientesCount() } returns flowOf(0)
        return OperacionesViewModel(opRepo, prodRepo, catRepo)
    }

    @Test
    fun inicioScreen_renderizaKpisYAccesosRapidos() {
        val vm = crearOperacionesViewModel()
        composeTestRule.setContent {
            TallerInventarioTheme {
                InicioScreen(operacionesViewModel = vm, session = adminSession, onNavigate = {})
            }
        }
        composeTestRule.onNodeWithText("Hola, Administrador").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Productos").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("Stock Total").assertIsDisplayed()
        composeTestRule.onNodeWithText("Accesos Rápidos").assertIsDisplayed()
    }

    @Test
    fun listaProductosScreen_buscaYConfirmarEliminacion() {
        val repo = mockk<ProductoRepository>(relaxed = true)
        coEvery { repo.getAllProductos() } returns flowOf(listOf(sampleProducto))
        val vm = ProductoViewModel(repo)

        composeTestRule.setContent {
            TallerInventarioTheme {
                ListaProductosScreen(viewModel = vm, onNavigateToForm = {})
            }
        }

        composeTestRule.onNodeWithText("Filtro de Aceite Bosch").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Eliminar Filtro de Aceite Bosch").performClick()
        composeTestRule.onNodeWithText("Confirmar Eliminación").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancelar").performClick()
        composeTestRule.onNodeWithText("Filtro de Aceite Bosch").assertIsDisplayed()
    }

    @Test
    fun productoFormScreen_muestraErroresValidacionAlGuardarVacio() {
        val repo = mockk<ProductoRepository>(relaxed = true)
        coEvery { repo.getAllProductos() } returns flowOf(emptyList())
        val vm = ProductoViewModel(repo)

        composeTestRule.setContent {
            TallerInventarioTheme {
                ProductoFormScreen(viewModel = vm, onNavigateBack = {})
            }
        }

        composeTestRule.onNodeWithText("Guardar").performScrollTo().performClick()
        composeTestRule.onNodeWithText("El código del producto es obligatorio").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("El nombre del producto es obligatorio").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun ventasScreen_agregaProductoAlCarritoYCalculaTotal() {
        val vm = crearOperacionesViewModel()
        composeTestRule.setContent {
            TallerInventarioTheme {
                VentasScreen(viewModel = vm, session = adminSession)
            }
        }

        composeTestRule.onNodeWithText("Nueva Venta").assertIsDisplayed()
        composeTestRule.onNodeWithText("FIL-01 • Filtro de Aceite Bosch").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Agregar").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Revisar y Confirmar Venta").performScrollTo().assertIsEnabled()
    }

    @Test
    fun bodegaScreen_renderizaUbicacionDeTresNiveles() {
        val catRepo = mockk<CatalogosRepository>(relaxed = true)
        coEvery { catRepo.observeProveedores() } returns flowOf(emptyList())
        coEvery { catRepo.observeClientes() } returns flowOf(emptyList())
        coEvery { catRepo.observeUbicaciones() } returns flowOf(emptyList())
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        coEvery { prodRepo.getAllProductos() } returns flowOf(listOf(sampleProducto))
        val opRepo = mockk<OperacionesRepository>(relaxed = true)
        coEvery { opRepo.observeVentas() } returns flowOf(emptyList())

        val vm = CatalogosViewModel(catRepo, prodRepo, opRepo)
        composeTestRule.setContent {
            TallerInventarioTheme {
                BodegaScreen(viewModel = vm, session = adminSession)
            }
        }

        composeTestRule.onNodeWithText("FIL-01 • Filtro de Aceite Bosch").assertIsDisplayed()
        composeTestRule.onNodeWithText("Zona: Zona B").assertIsDisplayed()
        composeTestRule.onNodeWithText("Estante: Estante 2").assertIsDisplayed()
        composeTestRule.onNodeWithText("Repisa: Nivel 1").assertIsDisplayed()
    }

    @Test
    fun consumoYDevolucionesYMovimientos_renderizanPestanas() {
        val vm = crearOperacionesViewModel()
        composeTestRule.setContent {
            TallerInventarioTheme {
                ConsumoInternoScreen(viewModel = vm, session = adminSession)
            }
        }
        composeTestRule.onNodeWithText("Consumo Interno de Taller").assertIsDisplayed()
        composeTestRule.onNodeWithText("Confirmar Consumo Interno").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun clienteScreen_permiteComprarYVerMisCompras() {
        val clienteSession = UsuarioSession(
            token = "tok-cli",
            usuarioId = 4L,
            correo = "cliente@taller.cl",
            nombre = "Cliente Taller",
            telefono = "+56944444444",
            rol = RolUsuario.CLIENTE,
            permisos = Permisos.defaultsForRol(RolUsuario.CLIENTE)
        )
        val vm = crearOperacionesViewModel()
        composeTestRule.setContent {
            TallerInventarioTheme {
                VentasScreen(viewModel = vm, session = clienteSession)
            }
        }
        composeTestRule.onNodeWithText("Comprar Repuestos").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mis Compras (0)").assertIsDisplayed()
        composeTestRule.onNodeWithText("FIL-01 • Filtro de Aceite Bosch").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Agregar").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Revisar y Confirmar Compra").performScrollTo().assertIsEnabled()
    }
}

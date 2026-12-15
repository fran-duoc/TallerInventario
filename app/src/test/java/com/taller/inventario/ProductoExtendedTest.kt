package com.taller.inventario

import com.taller.inventario.data.local.OperacionPendienteDao
import com.taller.inventario.data.local.ProductoDao
import com.taller.inventario.data.local.ProductoEntity
import com.taller.inventario.data.remote.api.NhtsaApiService
import com.taller.inventario.data.remote.api.ProductoApiService
import com.taller.inventario.data.remote.dto.ProductoNetworkDto
import com.taller.inventario.data.repository.ProductoRepository
import com.taller.inventario.ui.producto.ProductoViewModel
import com.taller.inventario.ui.producto.ScannerTarget
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ProductoExtendedTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dao: ProductoDao = mockk(relaxed = true)
    private val api: ProductoApiService = mockk(relaxed = true)
    private val nhtsa: NhtsaApiService = mockk(relaxed = true)
    private val pendienteDao: OperacionPendienteDao = mockk(relaxed = true)

    private val sampleProduct = ProductoEntity(
        codigo = "LUB-001",
        nombre = "Aceite 5W30",
        marca = "Castrol",
        categoria = "Aceites y Lubricantes",
        unidadMedida = "Bidón 4L",
        cantidad = 3,
        stockMinimo = 5,
        precioCompra = 20000.0,
        precioVenta = 32000.0,
        ubicacionZona = "Zona A",
        ubicacionEstante = "E1",
        ubicacionRepisa = "N2",
        proveedorNombre = "Castrol Chile",
        estado = "BAJO_STOCK"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun repository_deleteAndSyncAndOfflineQueue() = runTest {
        val repo = ProductoRepository(dao, api, nhtsa, testDispatcher, pendienteDao)

        coEvery { api.deleteProducto("LUB-001") } throws IOException("Offline")
        val delRes = repo.delete(sampleProduct)
        assertTrue(delRes.isSuccess)
        coVerify { dao.delete(sampleProduct) }
        coVerify { pendienteDao.insert(any()) }

        coEvery { api.getProductoByCodigo("LUB-001") } throws IOException("Offline")
        repo.insertOrUpdate(sampleProduct)
        coVerify { dao.updateSyncStatus("LUB-001", "PENDIENTE_SYNC") }

        coEvery { dao.getAllProductos() } returns flowOf(listOf(sampleProduct.copy(syncStatus = "PENDIENTE_SYNC")))
        coEvery { api.getProductos() } returns Response.success(listOf(ProductoNetworkDto.fromEntity(sampleProduct)))
        val syncRes = repo.sincronizarConBackend()
        assertTrue(syncRes.isSuccess)
        assertEquals(1, syncRes.getOrNull())

        coEvery { api.getProductos() } returns Response.error(500, "Err".toResponseBody())
        assertTrue(repo.sincronizarConBackend().isFailure)
    }

    @Test
    fun viewModel_filtrosYValidacionesYGuardado() = runTest {
        val repo = mockk<ProductoRepository>(relaxed = true)
        coEvery { repo.getAllProductos() } returns flowOf(listOf(sampleProduct))
        val vm = ProductoViewModel(repo)
        advanceUntilIdle()

        vm.onSearchQueryChange("Castrol")
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.productos.size)

        vm.onCategoriaFilterChange("Bajo Stock / Crítico")
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.productos.size)

        vm.onProveedorFilterChange("Otro")
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.productos.size)
        vm.onProveedorFilterChange(null)
        vm.onCategoriaFilterChange(null)
        vm.onSearchQueryChange("")
        advanceUntilIdle()

        // Validar errores cuando campos vacíos
        vm.iniciarCreacion()
        var saved = false
        vm.validarYGuardar { saved = true }
        advanceUntilIdle()
        assertFalse(saved)
        assertTrue(vm.uiState.value.tieneErrores)

        // Validar regla precio venta < compra
        vm.onCodigoChange("NEW-1")
        vm.onNombreChange("Filtro")
        vm.onMarcaChange("Bosch")
        vm.onCategoriaChange("Filtros")
        vm.onUnidadMedidaChange("Unidad")
        vm.onCantidadChange("10")
        vm.onStockMinimoChange("2")
        vm.onPrecioCompraChange("5000")
        vm.onPrecioVentaChange("4000")
        vm.onUbicacionZonaChange("ZA")
        vm.onUbicacionEstanteChange("E1")
        vm.onUbicacionRepisaChange("N1")
        vm.onProveedorNombreChange("Bosch")
        coEvery { repo.getProductoByCodigo("NEW-1") } returns null
        vm.validarYGuardar { saved = true }
        advanceUntilIdle()
        assertFalse(saved)
        assertNotNull(vm.uiState.value.precioVentaError)

        // Corregir precio y guardar
        vm.onPrecioVentaChange("8000")
        coEvery { repo.insertOrUpdate(any()) } returns Result.success(Unit)
        vm.validarYGuardar { saved = true }
        advanceUntilIdle()
        assertTrue(saved)
        assertTrue(vm.uiState.value.guardadoExitosamente)

        // Cargar edición y eliminar
        coEvery { repo.getProductoByCodigo("LUB-001") } returns sampleProduct
        vm.cargarProductoParaEdicion("LUB-001")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isEditing)
        assertEquals("LUB-001", vm.uiState.value.codigo)

        vm.seleccionarProductoDetalle(sampleProduct)
        assertNotNull(vm.uiState.value.productoDetalle)

        vm.solicitarEliminacion(sampleProduct)
        assertTrue(vm.uiState.value.mostrarDialogoEliminar)
        vm.cancelarEliminacion()
        assertFalse(vm.uiState.value.mostrarDialogoEliminar)
        vm.solicitarEliminacion(sampleProduct)
        vm.confirmarEliminacion()
        advanceUntilIdle()
        coVerify { repo.delete(sampleProduct) }

        vm.abrirScanner(ScannerTarget.BUSQUEDA)
        vm.onCodigoEscaneado("FIL-1")
        assertEquals("FIL-1", vm.uiState.value.searchQuery)
        vm.resetGuardado()
        vm.limpiarMensajes()
        vm.limpiarVinResult()
    }
}

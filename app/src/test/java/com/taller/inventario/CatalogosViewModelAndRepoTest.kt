package com.taller.inventario

import com.taller.inventario.data.local.*
import com.taller.inventario.data.remote.api.CatalogosApiService
import com.taller.inventario.data.remote.dto.ClienteDto
import com.taller.inventario.data.remote.dto.ProductoNetworkDto
import com.taller.inventario.data.remote.dto.ProveedorDto
import com.taller.inventario.data.remote.dto.UbicacionBodegaDto
import com.taller.inventario.data.repository.CatalogosRepository
import com.taller.inventario.data.repository.OperacionesRepository
import com.taller.inventario.data.repository.ProductoRepository
import com.taller.inventario.ui.catalogos.CatalogosViewModel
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
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogosViewModelAndRepoTest {

    private val testDispatcher = StandardTestDispatcher()
    private val proveedorDao: ProveedorDao = mockk(relaxed = true)
    private val clienteDao: ClienteDao = mockk(relaxed = true)
    private val ubicacionDao: UbicacionDao = mockk(relaxed = true)
    private val productoDao: ProductoDao = mockk(relaxed = true)
    private val movimientoDao: MovimientoDao = mockk(relaxed = true)
    private val pendienteDao: OperacionPendienteDao = mockk(relaxed = true)
    private val catalogosApi: CatalogosApiService = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { proveedorDao.getAllProveedores() } returns flowOf(emptyList())
        coEvery { clienteDao.getAllClientes() } returns flowOf(emptyList())
        coEvery { ubicacionDao.getAllUbicaciones() } returns flowOf(emptyList())
        coEvery { productoDao.getAllProductos() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun catalogosViewModel_proveedoresClientesYBodega() = runTest {
        val catRepo = CatalogosRepository(
            proveedorDao, clienteDao, ubicacionDao, productoDao, movimientoDao, pendienteDao, catalogosApi, testDispatcher
        )
        val prodRepo = mockk<ProductoRepository>(relaxed = true)
        coEvery { prodRepo.getAllProductos() } returns flowOf(emptyList())
        val opRepo = mockk<OperacionesRepository>(relaxed = true)
        coEvery { opRepo.observeVentas() } returns flowOf(emptyList())

        val vm = CatalogosViewModel(catRepo, prodRepo, opRepo)
        advanceUntilIdle()

        // Validación correo proveedor
        var done = false
        vm.guardarProveedor("P1", "Prov 1", "correo-invalido", "", "", true, false) { done = true }
        assertFalse(done)
        assertNotNull(vm.uiState.value.errorMessage)

        // Guardar proveedor online
        coEvery { catalogosApi.crearProveedor(any()) } returns Response.success(
            ProveedorDto("P1", "Prov 1", "p1@prov.cl", "123", "Filtros", true)
        )
        vm.guardarProveedor("P1", "Prov 1", "p1@prov.cl", "123", "Filtros", true, false) { done = true }
        advanceUntilIdle()
        assertTrue(done)
        coVerify { proveedorDao.insertOrUpdate(any()) }

        // Guardar cliente offline fallback
        coEvery { catalogosApi.crearCliente(any()) } throws IOException("Offline")
        coEvery { clienteDao.insertOrUpdate(any()) } returns 1L
        var cliDone = false
        vm.guardarCliente(null, "11.111.111-1", "Juan Pérez", "juan@correo.cl", "999", "Dir 1") { cliDone = true }
        advanceUntilIdle()
        assertTrue(cliDone)
        coVerify { pendienteDao.insert(match { it.tipoOperacion == "CLIENTE_UPSERT" }) }

        // Reubicar producto
        val prod = ProductoEntity("REP-1", "Bujía", "NGK", "Encendido", "Un", 5, 2, 1000.0, 2000.0, "ZA", "E1", "N1", "Prov", "DISPONIBLE")
        coEvery { productoDao.getProductoByCodigo("REP-1") } returns prod
        coEvery { catalogosApi.asignarUbicacion(any()) } returns Response.success(
            ProductoNetworkDto.fromEntity(prod.copy(ubicacionZona = "ZB", ubicacionEstante = "E5", ubicacionRepisa = "N2"))
        )
        var ubDone = false
        vm.reubicarProducto("REP-1", "ZB", "E5", "N2", "Reorden", "Admin") { ubDone = true }
        advanceUntilIdle()
        assertTrue(ubDone)
        coVerify { productoDao.insertOrUpdate(match { it.ubicacionZona == "ZB" }) }

        // Reubicar offline + refrescar catálogos + asociar producto + filtros
        coEvery { catalogosApi.asignarUbicacion(any()) } throws IOException("Offline")
        var ubOff = false
        vm.reubicarProducto("REP-1", "ZC", "E2", "N3", "Offline", "Admin") { ubOff = true }
        advanceUntilIdle()
        assertTrue(ubOff)

        coEvery { catalogosApi.asociarProductoAProveedor("P1", "REP-1") } returns Response.success(ProductoNetworkDto.fromEntity(prod))
        coEvery { proveedorDao.getByCodigo("P1") } returns ProveedorEntity("P1", "Prov 1", "p1@prov.cl")
        vm.asociarProductoAProveedor("P1", "REP-1")
        advanceUntilIdle()

        coEvery { catalogosApi.listarProveedores(any()) } returns Response.success(listOf(ProveedorDto("P1", "Prov 1", "p1@prov.cl")))
        coEvery { catalogosApi.listarClientes(any()) } returns Response.success(listOf(ClienteDto(1L, "1-9", "Juan")))
        coEvery { catalogosApi.listarUbicaciones() } returns Response.success(listOf(UbicacionBodegaDto("U1", "ZA", "E1", "N1")))
        vm.refrescarCatalogos()
        advanceUntilIdle()

        vm.onBusquedaClienteChange("Juan")
        vm.onBusquedaBodegaChange("ZC")
        vm.onProveedorFiltroChange("P1")
        vm.ventasDeCliente(ClienteEntity(id = 1L, remoteId = 1L, nombre = "Juan"))
        vm.limpiarMensajes()
    }
}

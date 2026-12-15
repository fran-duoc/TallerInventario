package com.taller.inventario

import com.google.gson.Gson
import com.taller.inventario.data.local.*
import com.taller.inventario.data.remote.api.CatalogosApiService
import com.taller.inventario.data.remote.api.OperacionesApiService
import com.taller.inventario.data.remote.api.ProductoApiService
import com.taller.inventario.data.remote.dto.*
import com.taller.inventario.data.repository.CatalogosRepository
import com.taller.inventario.data.repository.OperacionesRepository
import com.taller.inventario.data.repository.ProductoRepository
import com.taller.inventario.ui.operaciones.OperacionesViewModel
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
class OperacionesViewModelAndRepoTest {

    private val testDispatcher = StandardTestDispatcher()
    private val productoDao: ProductoDao = mockk(relaxed = true)
    private val proveedorDao: ProveedorDao = mockk(relaxed = true)
    private val clienteDao: ClienteDao = mockk(relaxed = true)
    private val ubicacionDao: UbicacionDao = mockk(relaxed = true)
    private val ventaDao: VentaDao = mockk(relaxed = true)
    private val ingresoDao: IngresoDao = mockk(relaxed = true)
    private val consumoDao: ConsumoInternoDao = mockk(relaxed = true)
    private val devolucionDao: DevolucionDao = mockk(relaxed = true)
    private val movimientoDao: MovimientoDao = mockk(relaxed = true)
    private val pendienteDao: OperacionPendienteDao = mockk(relaxed = true)

    private val operacionesApi: OperacionesApiService = mockk(relaxed = true)
    private val productoApi: ProductoApiService = mockk(relaxed = true)
    private val catalogosApi: CatalogosApiService = mockk(relaxed = true)

    private val prod = ProductoEntity(
        codigo = "REP-20",
        nombre = "Filtro Aire",
        marca = "Bosch",
        categoria = "Filtros",
        unidadMedida = "Unidad",
        cantidad = 20,
        stockMinimo = 5,
        precioCompra = 4000.0,
        precioVenta = 8000.0,
        ubicacionZona = "ZA",
        ubicacionEstante = "E1",
        ubicacionRepisa = "N1",
        proveedorNombre = "Bosch Central",
        estado = "DISPONIBLE"
    )

    private val prov = ProveedorEntity("PROV-B", "Bosch Central", "ventas@bosch.cl", "+569", "Filtros", true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { productoDao.getAllProductos() } returns flowOf(listOf(prod))
        coEvery { proveedorDao.getAllProveedores() } returns flowOf(listOf(prov))
        coEvery { proveedorDao.getAllProveedoresOnce() } returns listOf(prov)
        coEvery { clienteDao.getAllClientes() } returns flowOf(emptyList())
        coEvery { ubicacionDao.getAllUbicaciones() } returns flowOf(emptyList())
        coEvery { ventaDao.getAllVentas() } returns flowOf(emptyList())
        coEvery { ingresoDao.getAllIngresos() } returns flowOf(emptyList())
        coEvery { consumoDao.getAllConsumos() } returns flowOf(emptyList())
        coEvery { devolucionDao.getAllDevoluciones() } returns flowOf(emptyList())
        coEvery { movimientoDao.getAllMovimientos() } returns flowOf(emptyList())
        coEvery { pendienteDao.observeCount() } returns flowOf(0)
        coEvery { pendienteDao.observePendientes() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun operacionesRepository_flujoOfflineDeVentaIngresoConsumoDevolucion() = runTest {
        val repo = OperacionesRepository(
            productoDao, proveedorDao, ventaDao, ingresoDao, consumoDao,
            devolucionDao, movimientoDao, pendienteDao, operacionesApi, productoApi, catalogosApi, testDispatcher
        )

        coEvery { productoDao.getProductoByCodigo("REP-20") } returns prod
        coEvery { operacionesApi.registrarVenta(any()) } throws IOException("Offline")
        coEvery { ventaDao.insertOrUpdate(any()) } returns 1L

        // Venta mayor al stock falla
        val failVenta = repo.registrarVenta(null, null, true, null, listOf(ItemVentaRequestDto("REP-20", 25)), "v@t.cl", "Vend")
        assertTrue(failVenta.isFailure)

        // Venta válida offline descuenta stock y encola operación pendiente
        val okVenta = repo.registrarVenta(null, "Mostrador", true, null, listOf(ItemVentaRequestDto("REP-20", 5)), "v@t.cl", "Vend")
        assertTrue(okVenta.isSuccess)
        coVerify { productoDao.insertOrUpdate(match { it.codigo == "REP-20" && it.cantidad == 15 }) }
        coVerify { pendienteDao.insert(match { it.tipoOperacion == "VENTA_CREAR" }) }

        // Ingreso offline suma stock
        coEvery { operacionesApi.registrarIngreso(any()) } throws IOException("Offline")
        coEvery { ingresoDao.insertOrUpdate(any()) } returns 2L
        val okIng = repo.registrarIngreso("PROV-B", "Bosch Central", "OC-1", null, listOf(ItemIngresoRequestDto("REP-20", 10, 4000.0)), "Bod")
        assertTrue(okIng.isSuccess)
        coVerify { productoDao.insertOrUpdate(match { it.codigo == "REP-20" && it.cantidad == 30 }) }

        // Consumo offline valida stock y descuenta
        coEvery { operacionesApi.registrarConsumo(any()) } throws IOException("Offline")
        val failCons = repo.registrarConsumo("REP-20", 30, "Taller", null, "Bod")
        assertTrue(failCons.isFailure)
        val okCons = repo.registrarConsumo("REP-20", 2, "Servicio", null, "Bod")
        assertTrue(okCons.isSuccess)
        coVerify { productoDao.insertOrUpdate(match { it.codigo == "REP-20" && it.cantidad == 18 }) }

        // Devolución offline: BUEN_ESTADO reincorpora, DANADO no reincorpora
        coEvery { operacionesApi.registrarDevolucion(any()) } throws IOException("Offline")
        val detalles = listOf(DetalleVentaDto(1L, "REP-20", "Filtro Aire", 5, 0, 8000.0, 40000.0))
        val ventaLocal = okVenta.getOrThrow().copy(id = 1L, detallesJson = Gson().toJson(detalles))

        val okDevBuena = repo.registrarDevolucion(ventaLocal, "REP-20", 1, "Cambio", "BUEN_ESTADO", "Bod")
        assertTrue(okDevBuena.isSuccess)
        assertTrue(okDevBuena.getOrThrow().reincorporadoAlStock)
        coVerify { productoDao.insertOrUpdate(match { it.codigo == "REP-20" && it.cantidad == 21 }) }

        val okDevDanada = repo.registrarDevolucion(ventaLocal, "REP-20", 1, "Roto", "DANADO", "Bod")
        assertTrue(okDevDanada.isSuccess)
        assertFalse(okDevDanada.getOrThrow().reincorporadoAlStock)
    }

    @Test
    fun operacionesViewModel_carritoDashboardYSincronizacion() = runTest {
        val opRepo = OperacionesRepository(
            productoDao, proveedorDao, ventaDao, ingresoDao, consumoDao,
            devolucionDao, movimientoDao, pendienteDao, operacionesApi, productoApi, catalogosApi, testDispatcher
        )
        val prodRepo = ProductoRepository(productoDao, productoApi, mockk(relaxed = true), testDispatcher, pendienteDao)
        val catRepo = CatalogosRepository(proveedorDao, clienteDao, ubicacionDao, productoDao, movimientoDao, pendienteDao, catalogosApi, testDispatcher)

        val vm = OperacionesViewModel(opRepo, prodRepo, catRepo)
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.totalProductos)
        assertEquals(20, vm.uiState.value.stockTotal)

        // Carrito venta
        vm.agregarProductoAVenta(prod, 25)
        assertNotNull(vm.uiState.value.errorMessage)
        vm.agregarProductoAVenta(prod, 2)
        assertEquals(16000.0, vm.uiState.value.totalCarritoVenta, 0.01)

        // Carrito ingreso
        vm.setIngresoProveedor(prov)
        vm.agregarProductoAIngreso(prod, 5, 4000.0)
        assertEquals(20000.0, vm.uiState.value.totalCarritoIngreso, 0.01)

        // Reposición fallback offline
        coEvery { productoDao.getProductosBajoStock() } returns flowOf(listOf(prod.copy(cantidad = 2)))
        coEvery { operacionesApi.getReposicionAgrupada() } throws IOException("Offline")
        vm.cargarReposicion()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.reposicionGrupos.size)
        assertEquals(8, vm.uiState.value.reposicionGrupos[0].productos[0].cantidadSugerida)

        // Sincronización con operaciones pendientes
        coEvery { pendienteDao.getAllPendientes() } returnsMany listOf(
            listOf(OperacionPendienteEntity(1L, "OP-1", "CONSUMO_CREAR", Gson().toJson(CrearConsumoRequestDto("OP-1", "REP-20", 1, "M")), "REP-20", "now")),
            emptyList()
        )
        coEvery { operacionesApi.registrarConsumo(any()) } returns Response.success(
            ConsumoInternoDto(1L, "OP-1", "REP-20", "Filtro Aire", 1, "M", "now", "Bod", "")
        )
        coEvery { productoApi.getProductos() } returns Response.success(emptyList())
        coEvery { operacionesApi.listarMovimientos(any(), any()) } returns Response.success(emptyList())
        coEvery { operacionesApi.listarVentas() } returns Response.success(emptyList())
        coEvery { operacionesApi.listarIngresos() } returns Response.success(emptyList())
        coEvery { operacionesApi.listarConsumos() } returns Response.success(emptyList())
        coEvery { operacionesApi.listarDevoluciones() } returns Response.success(emptyList())

        vm.sincronizarTodo()
        advanceUntilIdle()
        coVerify { pendienteDao.delete(any()) }
        assertTrue(vm.uiState.value.successMessage?.contains("1") == true)

        // Confirmar Venta, Ingreso, Consumo y Devolución desde ViewModel (online)
        val ventaDto = VentaDto(
            id = 10L, operationId = "OP-V", numeroBoleta = "BOL-10", clienteId = null,
            clienteNombre = "Mostrador", esMostrador = true, vendedorCorreo = "v@t.cl",
            vendedorNombre = "Vend", fecha = "2026-12-15", total = 16000.0, estado = "COMPLETADA",
            observaciones = "", detalles = listOf(DetalleVentaDto(1L, "REP-20", "Filtro Aire", 2, 0, 8000.0, 16000.0))
        )
        coEvery { operacionesApi.registrarVenta(any()) } returns Response.success(ventaDto)
        coEvery { ventaDao.insertOrUpdate(any()) } returns 10L
        var ventaConfirmada: VentaEntity? = null
        vm.setVentaEsMostrador(true)
        vm.setVentaMostradorNombre("Cliente Rápido")
        vm.setVentaObservaciones("Obs")
        vm.confirmarVenta("v@t.cl", "Vend") { ventaConfirmada = it }
        advanceUntilIdle()
        assertNotNull(ventaConfirmada)
        assertTrue(vm.uiState.value.carritoVenta.isEmpty())

        val ingresoDto = IngresoDto(
            id = 20L, operationId = "OP-I", numeroReferencia = "OC-20", proveedorCodigo = "PROV-B",
            proveedorNombre = "Bosch Central", fecha = "2026-12-15", usuarioResponsable = "Bod",
            costoTotal = 20000.0, observaciones = "", detalles = listOf(DetalleIngresoDto(1L, "REP-20", "Filtro Aire", 5, 4000.0, 20000.0))
        )
        coEvery { operacionesApi.registrarIngreso(any()) } returns Response.success(ingresoDto)
        coEvery { ingresoDao.insertOrUpdate(any()) } returns 20L
        vm.setIngresoReferencia("OC-20")
        vm.setIngresoObservaciones("Recepción")
        vm.confirmarIngreso("Bod")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.carritoIngreso.isEmpty())

        coEvery { operacionesApi.registrarConsumo(any()) } returns Response.success(
            ConsumoInternoDto(1L, "OP-C", "REP-20", "Filtro Aire", 2, "Servicio", "2026-12-15", "Bod", "")
        )
        var consOk = false
        vm.registrarConsumo(prod, "2", "Servicio", "", "Bod") { consOk = true }
        advanceUntilIdle()
        assertTrue(consOk)

        coEvery { operacionesApi.registrarDevolucion(any()) } returns Response.success(
            DevolucionDto(1L, "OP-D", 10L, "BOL-10", "REP-20", "Filtro Aire", 1, "Cambio", "BUEN_ESTADO", true, "2026-12-15", "Bod")
        )
        var devOk = false
        vm.registrarDevolucion(ventaConfirmada, ventaDto.detalles[0], "1", "Cambio", "BUEN_ESTADO", "Bod") { devOk = true }
        advanceUntilIdle()
        assertTrue(devOk)

        // Helpers de parsing, filtros y refrescarInicial
        assertEquals(1, vm.parseDetallesVenta(ventaConfirmada!!).size)
        vm.setFiltroTipoMovimiento("SALIDA_POR_VENTA")
        vm.setBusquedaMovimiento("REP-20")
        vm.quitarProductoDeVenta("NO-EXISTE")
        vm.quitarProductoDeIngreso("NO-EXISTE")
        coEvery { operacionesApi.getReposicionAgrupada() } returns Response.success(
            listOf(ReposicionProveedorGroupDto("PROV-B", "Bosch", "v@b.cl", "123", emptyList()))
        )
        coEvery { catalogosApi.listarProveedores(any()) } returns Response.success(listOf(ProveedorDto("PROV-B", "Bosch", "v@b.cl")))
        coEvery { catalogosApi.listarClientes(any()) } returns Response.success(listOf(ClienteDto(1L, "1-9", "Cli")))
        coEvery { catalogosApi.listarUbicaciones() } returns Response.success(listOf(UbicacionBodegaDto("U1", "ZA", "E1", "N1")))
        vm.refrescarInicial()
        advanceUntilIdle()
        vm.limpiarMensajes()

        // Sincronizar todos los tipos de OperacionPendienteEntity (procesarPendiente branches)
        val gson = Gson()
        val ops = listOf(
            OperacionPendienteEntity(1L, "O1", "PRODUCTO_UPSERT", gson.toJson(ProductoNetworkDto.fromEntity(prod)), "REP-20", "now"),
            OperacionPendienteEntity(2L, "O2", "PRODUCTO_DELETE", "REP-20", "REP-20", "now"),
            OperacionPendienteEntity(3L, "O3", "PROVEEDOR_UPSERT", gson.toJson(ProveedorDto("P1", "Prov", "p@p.cl")), "P1", "now"),
            OperacionPendienteEntity(4L, "O4", "CLIENTE_UPSERT", gson.toJson(ClienteDto(1L, "1-9", "Cli")), "Cli", "now"),
            OperacionPendienteEntity(5L, "O5", "UBICACION_ASIGNAR", gson.toJson(AsignarUbicacionRequestDto("REP-20", "ZA", "E1", "N1")), "REP-20", "now"),
            OperacionPendienteEntity(6L, "O6", "VENTA_CREAR", gson.toJson(CrearVentaRequestDto("O6", items = listOf(ItemVentaRequestDto("REP-20", 1)))), "BOL", "now"),
            OperacionPendienteEntity(7L, "O7", "INGRESO_CREAR", gson.toJson(CrearIngresoRequestDto("O7", "P1", items = listOf(ItemIngresoRequestDto("REP-20", 1, 100.0)))), "OC", "now"),
            OperacionPendienteEntity(8L, "O8", "DEVOLUCION_CREAR", gson.toJson(CrearDevolucionRequestDto("O8", 1L, "REP-20", 1, "M", "BUEN_ESTADO")), "DEV", "now")
        )
        coEvery { pendienteDao.getAllPendientes() } returnsMany listOf(ops, emptyList())
        coEvery { productoApi.getProductoByCodigo(any()) } returns Response.success(ProductoNetworkDto.fromEntity(prod))
        coEvery { productoApi.updateProducto(any(), any()) } returns Response.success(ProductoNetworkDto.fromEntity(prod))
        coEvery { productoApi.deleteProducto(any()) } returns Response.success(Unit)
        coEvery { catalogosApi.crearProveedor(any()) } returns Response.success(ProveedorDto("P1", "Prov", "p@p.cl"))
        coEvery { catalogosApi.actualizarCliente(any(), any()) } returns Response.success(ClienteDto(1L, "1-9", "Cli"))
        coEvery { catalogosApi.asignarUbicacion(any()) } returns Response.success(ProductoNetworkDto.fromEntity(prod))
        coEvery { operacionesApi.registrarVenta(any()) } returns Response.success(ventaDto)
        coEvery { operacionesApi.registrarIngreso(any()) } returns Response.success(ingresoDto)
        coEvery { operacionesApi.registrarDevolucion(any()) } returns Response.success(
            DevolucionDto(1L, "O8", 1L, "BOL", "REP-20", "Filtro", 1, "M", "BUEN_ESTADO", true, "now", "Bod")
        )
        val syncAll = opRepo.sincronizarTodo()
        assertTrue(syncAll.isSuccess)
        assertTrue(syncAll.getOrNull()?.contains("8") == true)
    }
}

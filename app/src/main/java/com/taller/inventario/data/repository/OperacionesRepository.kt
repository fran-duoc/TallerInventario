package com.taller.inventario.data.repository

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.taller.inventario.data.local.*
import com.taller.inventario.data.model.parseBackendError
import com.taller.inventario.data.remote.api.CatalogosApiService
import com.taller.inventario.data.remote.api.OperacionesApiService
import com.taller.inventario.data.remote.api.ProductoApiService
import com.taller.inventario.data.remote.api.RetrofitClient
import com.taller.inventario.data.remote.dto.*
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant
import java.util.UUID

class OperacionesRepository(
    private val productoDao: ProductoDao,
    private val proveedorDao: ProveedorDao,
    private val ventaDao: VentaDao,
    private val ingresoDao: IngresoDao,
    private val consumoDao: ConsumoInternoDao,
    private val devolucionDao: DevolucionDao,
    private val movimientoDao: MovimientoDao,
    private val pendienteDao: OperacionPendienteDao,
    private val operacionesApi: OperacionesApiService = RetrofitClient.operacionesApiService,
    private val productoApi: ProductoApiService = RetrofitClient.productoApiService,
    private val catalogosApi: CatalogosApiService = RetrofitClient.catalogosApiService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val gson = Gson()
    private val detalleVentaListType = object : TypeToken<List<DetalleVentaDto>>() {}.type
    private val detalleIngresoListType = object : TypeToken<List<DetalleIngresoDto>>() {}.type

    fun observeVentas(): Flow<List<VentaEntity>> = ventaDao.getAllVentas().flowOn(ioDispatcher)
    fun observeIngresos(): Flow<List<IngresoEntity>> = ingresoDao.getAllIngresos().flowOn(ioDispatcher)
    fun observeConsumos(): Flow<List<ConsumoInternoEntity>> = consumoDao.getAllConsumos().flowOn(ioDispatcher)
    fun observeDevoluciones(): Flow<List<DevolucionEntity>> = devolucionDao.getAllDevoluciones().flowOn(ioDispatcher)
    fun observeMovimientos(): Flow<List<MovimientoEntity>> = movimientoDao.getAllMovimientos().flowOn(ioDispatcher)
    fun observePendientesCount(): Flow<Int> = pendienteDao.observeCount().flowOn(ioDispatcher)
    fun observePendientes(): Flow<List<OperacionPendienteEntity>> = pendienteDao.observePendientes().flowOn(ioDispatcher)

    suspend fun registrarVenta(
        clienteId: Long?,
        clienteNombre: String?,
        esMostrador: Boolean,
        observaciones: String?,
        items: List<ItemVentaRequestDto>,
        vendedorCorreo: String,
        vendedorNombre: String
    ): Result<VentaEntity> = withContext(ioDispatcher) {
        if (items.isEmpty()) return@withContext Result.failure(Exception("Debe agregar al menos un producto"))
        val opId = "VTA-${UUID.randomUUID()}"
        val request = CrearVentaRequestDto(
            operationId = opId,
            clienteId = clienteId,
            clienteNombre = clienteNombre,
            esMostrador = esMostrador,
            observaciones = observaciones,
            items = items
        )
        try {
            val res = operacionesApi.registrarVenta(request)
            if (res.isSuccessful && res.body() != null) {
                val dto = res.body()!!
                val entity = dtoToVentaEntity(dto, "SINCRONIZADO")
                val rowId = ventaDao.insertOrUpdate(entity)
                refrescarProductosYMovimientosSilencioso()
                Result.success(entity.copy(id = rowId))
            } else {
                Result.failure(Exception(parseBackendError(res, "No se pudo registrar la venta")))
            }
        } catch (_: IOException) {
            // Modo Offline: validar reglas de stock localmente y encolar con operationId único
            val productos = mutableMapOf<String, ProductoEntity>()
            val detalles = mutableListOf<DetalleVentaDto>()
            var total = 0.0
            for (item in items) {
                val prod = productoDao.getProductoByCodigo(item.productoCodigo)
                    ?: return@withContext Result.failure(Exception("Producto no encontrado: ${item.productoCodigo}"))
                if (item.cantidad <= 0) {
                    return@withContext Result.failure(Exception("La cantidad debe ser mayor que 0"))
                }
                if (prod.cantidad < item.cantidad) {
                    return@withContext Result.failure(Exception("Stock insuficiente para ${prod.nombre} (Disponible: ${prod.cantidad})"))
                }
                productos[prod.codigo] = prod
                val subtotal = prod.precioVenta * item.cantidad
                total += subtotal
                detalles.add(
                    DetalleVentaDto(
                        productoCodigo = prod.codigo,
                        productoNombre = prod.nombre,
                        cantidad = item.cantidad,
                        cantidadDevuelta = 0,
                        precioUnitario = prod.precioVenta,
                        subtotal = subtotal
                    )
                )
            }
            val now = Instant.now().toString()
            val boleta = "BOL-OFF-${System.currentTimeMillis().toString().takeLast(6)}"
            val ventaLocal = VentaEntity(
                operationId = opId,
                numeroBoleta = boleta,
                clienteId = if (esMostrador) null else clienteId,
                clienteNombre = if (esMostrador) (clienteNombre?.ifBlank { "Cliente Mostrador" } ?: "Cliente Mostrador")
                else (clienteNombre ?: "Cliente"),
                esMostrador = esMostrador,
                vendedorCorreo = vendedorCorreo,
                vendedorNombre = vendedorNombre,
                fecha = now,
                total = total,
                estado = "COMPLETADA",
                observaciones = observaciones ?: "",
                detallesJson = gson.toJson(detalles),
                syncStatus = "PENDIENTE_SYNC"
            )
            val rowId = ventaDao.insertOrUpdate(ventaLocal)

            for (det in detalles) {
                val prod = productos[det.productoCodigo]!!
                val nuevoStock = prod.cantidad - det.cantidad
                productoDao.insertOrUpdate(
                    prod.copy(
                        cantidad = nuevoStock,
                        estado = calcularEstado(nuevoStock, prod.stockMinimo),
                        syncStatus = "PENDIENTE_SYNC"
                    )
                )
                movimientoDao.insert(
                    MovimientoEntity(
                        operationId = "$opId:${prod.codigo}",
                        fecha = now,
                        tipo = "SALIDA_POR_VENTA",
                        productoCodigo = prod.codigo,
                        productoNombre = prod.nombre,
                        cantidad = det.cantidad,
                        stockAnterior = prod.cantidad,
                        stockNuevo = nuevoStock,
                        usuarioResponsable = vendedorNombre,
                        referencia = boleta,
                        observaciones = "Venta offline a ${ventaLocal.clienteNombre}",
                        syncStatus = "PENDIENTE_SYNC"
                    )
                )
            }
            pendienteDao.insert(
                OperacionPendienteEntity(
                    operationId = opId,
                    tipoOperacion = "VENTA_CREAR",
                    payloadJson = gson.toJson(request),
                    referenciaLocal = boleta,
                    fechaCreacion = now
                )
            )
            Result.success(ventaLocal.copy(id = rowId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registrarIngreso(
        proveedorCodigo: String,
        proveedorNombre: String,
        numeroReferencia: String?,
        observaciones: String?,
        items: List<ItemIngresoRequestDto>,
        usuarioResponsable: String
    ): Result<IngresoEntity> = withContext(ioDispatcher) {
        if (items.isEmpty()) return@withContext Result.failure(Exception("Debe agregar al menos un producto"))
        val opId = "ING-${UUID.randomUUID()}"
        val request = CrearIngresoRequestDto(
            operationId = opId,
            proveedorCodigo = proveedorCodigo,
            numeroReferencia = numeroReferencia?.ifBlank { null },
            observaciones = observaciones,
            items = items
        )
        try {
            val res = operacionesApi.registrarIngreso(request)
            if (res.isSuccessful && res.body() != null) {
                val entity = dtoToIngresoEntity(res.body()!!, "SINCRONIZADO")
                val rowId = ingresoDao.insertOrUpdate(entity)
                refrescarProductosYMovimientosSilencioso()
                Result.success(entity.copy(id = rowId))
            } else {
                Result.failure(Exception(parseBackendError(res, "No se pudo registrar el ingreso")))
            }
        } catch (_: IOException) {
            val detalles = mutableListOf<DetalleIngresoDto>()
            val productos = mutableMapOf<String, ProductoEntity>()
            var costoTotal = 0.0
            for (item in items) {
                val prod = productoDao.getProductoByCodigo(item.productoCodigo)
                    ?: return@withContext Result.failure(Exception("Producto no encontrado: ${item.productoCodigo}"))
                if (item.cantidad <= 0) return@withContext Result.failure(Exception("La cantidad debe ser mayor que 0"))
                if (item.costoUnitario < 0) return@withContext Result.failure(Exception("El costo debe ser >= 0"))
                productos[prod.codigo] = prod
                val sub = item.cantidad * item.costoUnitario
                costoTotal += sub
                detalles.add(DetalleIngresoDto(null, prod.codigo, prod.nombre, item.cantidad, item.costoUnitario, sub))
            }
            val now = Instant.now().toString()
            val ref = numeroReferencia?.ifBlank { "OC-OFF-${System.currentTimeMillis().toString().takeLast(6)}" }
                ?: "OC-OFF-${System.currentTimeMillis().toString().takeLast(6)}"
            val ingresoLocal = IngresoEntity(
                operationId = opId,
                numeroReferencia = ref,
                proveedorCodigo = proveedorCodigo,
                proveedorNombre = proveedorNombre,
                fecha = now,
                usuarioResponsable = usuarioResponsable,
                costoTotal = costoTotal,
                observaciones = observaciones ?: "",
                detallesJson = gson.toJson(detalles),
                syncStatus = "PENDIENTE_SYNC"
            )
            val rowId = ingresoDao.insertOrUpdate(ingresoLocal)
            for (det in detalles) {
                val prod = productos[det.productoCodigo]!!
                val nuevoStock = prod.cantidad + det.cantidad
                productoDao.insertOrUpdate(
                    prod.copy(
                        cantidad = nuevoStock,
                        estado = calcularEstado(nuevoStock, prod.stockMinimo),
                        syncStatus = "PENDIENTE_SYNC"
                    )
                )
                movimientoDao.insert(
                    MovimientoEntity(
                        operationId = "$opId:${prod.codigo}",
                        fecha = now,
                        tipo = "INGRESO_POR_COMPRA",
                        productoCodigo = prod.codigo,
                        productoNombre = prod.nombre,
                        cantidad = det.cantidad,
                        stockAnterior = prod.cantidad,
                        stockNuevo = nuevoStock,
                        usuarioResponsable = usuarioResponsable,
                        referencia = ref,
                        observaciones = "Ingreso offline proveedor $proveedorNombre",
                        syncStatus = "PENDIENTE_SYNC"
                    )
                )
            }
            pendienteDao.insert(
                OperacionPendienteEntity(
                    operationId = opId,
                    tipoOperacion = "INGRESO_CREAR",
                    payloadJson = gson.toJson(request),
                    referenciaLocal = ref,
                    fechaCreacion = now
                )
            )
            Result.success(ingresoLocal.copy(id = rowId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registrarConsumo(
        productoCodigo: String,
        cantidad: Int,
        motivo: String,
        observaciones: String?,
        usuarioResponsable: String
    ): Result<ConsumoInternoEntity> = withContext(ioDispatcher) {
        val opId = "CON-${UUID.randomUUID()}"
        val request = CrearConsumoRequestDto(
            operationId = opId,
            productoCodigo = productoCodigo,
            cantidad = cantidad,
            motivo = motivo.trim(),
            observaciones = observaciones
        )
        try {
            val res = operacionesApi.registrarConsumo(request)
            if (res.isSuccessful && res.body() != null) {
                val entity = dtoToConsumoEntity(res.body()!!, "SINCRONIZADO")
                val rowId = consumoDao.insertOrUpdate(entity)
                refrescarProductosYMovimientosSilencioso()
                Result.success(entity.copy(id = rowId))
            } else {
                Result.failure(Exception(parseBackendError(res, "No se pudo registrar el consumo interno")))
            }
        } catch (_: IOException) {
            val prod = productoDao.getProductoByCodigo(productoCodigo)
                ?: return@withContext Result.failure(Exception("Producto no encontrado"))
            if (cantidad <= 0) return@withContext Result.failure(Exception("La cantidad debe ser mayor que 0"))
            if (prod.cantidad < cantidad) {
                return@withContext Result.failure(Exception("Stock insuficiente para consumo (Disponible: ${prod.cantidad})"))
            }
            val now = Instant.now().toString()
            val nuevoStock = prod.cantidad - cantidad
            productoDao.insertOrUpdate(
                prod.copy(cantidad = nuevoStock, estado = calcularEstado(nuevoStock, prod.stockMinimo), syncStatus = "PENDIENTE_SYNC")
            )
            val consumo = ConsumoInternoEntity(
                operationId = opId,
                productoCodigo = prod.codigo,
                productoNombre = prod.nombre,
                cantidad = cantidad,
                motivo = motivo.trim(),
                fecha = now,
                usuarioResponsable = usuarioResponsable,
                observaciones = observaciones ?: "",
                syncStatus = "PENDIENTE_SYNC"
            )
            val rowId = consumoDao.insertOrUpdate(consumo)
            movimientoDao.insert(
                MovimientoEntity(
                    operationId = opId,
                    fecha = now,
                    tipo = "SALIDA_POR_CONSUMO_INTERNO",
                    productoCodigo = prod.codigo,
                    productoNombre = prod.nombre,
                    cantidad = cantidad,
                    stockAnterior = prod.cantidad,
                    stockNuevo = nuevoStock,
                    usuarioResponsable = usuarioResponsable,
                    referencia = "CONSUMO-OFF",
                    observaciones = motivo.trim(),
                    syncStatus = "PENDIENTE_SYNC"
                )
            )
            pendienteDao.insert(
                OperacionPendienteEntity(
                    operationId = opId,
                    tipoOperacion = "CONSUMO_CREAR",
                    payloadJson = gson.toJson(request),
                    referenciaLocal = prod.codigo,
                    fechaCreacion = now
                )
            )
            Result.success(consumo.copy(id = rowId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registrarDevolucion(
        ventaLocal: VentaEntity,
        productoCodigo: String,
        cantidad: Int,
        motivo: String,
        estadoProducto: String, // BUEN_ESTADO | DANADO
        usuarioResponsable: String
    ): Result<DevolucionEntity> = withContext(ioDispatcher) {
        val opId = "DEV-${UUID.randomUUID()}"
        val ventaTargetId = ventaLocal.remoteId ?: ventaLocal.id
        val request = CrearDevolucionRequestDto(
            operationId = opId,
            ventaId = ventaTargetId,
            productoCodigo = productoCodigo,
            cantidad = cantidad,
            motivo = motivo.trim(),
            estadoProducto = estadoProducto
        )
        try {
            val res = operacionesApi.registrarDevolucion(request)
            if (res.isSuccessful && res.body() != null) {
                val entity = dtoToDevolucionEntity(res.body()!!, "SINCRONIZADO")
                val rowId = devolucionDao.insertOrUpdate(entity)
                refrescarVentasSilencioso()
                refrescarProductosYMovimientosSilencioso()
                Result.success(entity.copy(id = rowId))
            } else {
                Result.failure(Exception(parseBackendError(res, "No se pudo registrar la devolución")))
            }
        } catch (_: IOException) {
            val detalles: MutableList<DetalleVentaDto> = gson.fromJson(ventaLocal.detallesJson, detalleVentaListType)
            val detIdx = detalles.indexOfFirst { it.productoCodigo.equals(productoCodigo, ignoreCase = true) }
            if (detIdx == -1) return@withContext Result.failure(Exception("El producto no pertenece a la venta seleccionada"))
            val det = detalles[detIdx]
            val pendienteDevolver = det.cantidad - det.cantidadDevuelta
            if (cantidad <= 0 || cantidad > pendienteDevolver) {
                return@withContext Result.failure(Exception("Cantidad inválida. Máximo pendiente por devolver: $pendienteDevolver"))
            }
            val prod = productoDao.getProductoByCodigo(productoCodigo)
                ?: return@withContext Result.failure(Exception("Producto no encontrado"))
            detalles[detIdx] = det.copy(cantidadDevuelta = det.cantidadDevuelta + cantidad)
            val todoDevuelto = detalles.all { it.cantidadDevuelta >= it.cantidad }
            ventaDao.insertOrUpdate(
                ventaLocal.copy(
                    detallesJson = gson.toJson(detalles),
                    estado = if (todoDevuelto) "DEVUELTA_TOTAL" else "DEVUELTA_PARCIAL"
                )
            )
            val reincorporado = estadoProducto == "BUEN_ESTADO"
            val stockNuevo = if (reincorporado) prod.cantidad + cantidad else prod.cantidad
            if (reincorporado) {
                productoDao.insertOrUpdate(
                    prod.copy(cantidad = stockNuevo, estado = calcularEstado(stockNuevo, prod.stockMinimo), syncStatus = "PENDIENTE_SYNC")
                )
            }
            val now = Instant.now().toString()
            val dev = DevolucionEntity(
                operationId = opId,
                ventaId = ventaTargetId,
                numeroBoleta = ventaLocal.numeroBoleta,
                productoCodigo = prod.codigo,
                productoNombre = prod.nombre,
                cantidad = cantidad,
                motivo = motivo.trim(),
                estadoProducto = estadoProducto,
                reincorporadoAlStock = reincorporado,
                fecha = now,
                usuarioResponsable = usuarioResponsable,
                syncStatus = "PENDIENTE_SYNC"
            )
            val rowId = devolucionDao.insertOrUpdate(dev)
            movimientoDao.insert(
                MovimientoEntity(
                    operationId = opId,
                    fecha = now,
                    tipo = "INGRESO_POR_DEVOLUCION",
                    productoCodigo = prod.codigo,
                    productoNombre = prod.nombre,
                    cantidad = cantidad,
                    stockAnterior = prod.cantidad,
                    stockNuevo = stockNuevo,
                    usuarioResponsable = usuarioResponsable,
                    referencia = ventaLocal.numeroBoleta,
                    observaciones = if (reincorporado) "Devolución buen estado: $motivo" else "Devolución producto dañado (sin reingreso): $motivo",
                    syncStatus = "PENDIENTE_SYNC"
                )
            )
            pendienteDao.insert(
                OperacionPendienteEntity(
                    operationId = opId,
                    tipoOperacion = "DEVOLUCION_CREAR",
                    payloadJson = gson.toJson(request),
                    referenciaLocal = ventaLocal.numeroBoleta,
                    fechaCreacion = now
                )
            )
            Result.success(dev.copy(id = rowId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun obtenerReposicionAgrupada(): Result<List<ReposicionProveedorGroupDto>> = withContext(ioDispatcher) {
        try {
            val res = operacionesApi.getReposicionAgrupada()
            if (res.isSuccessful && res.body() != null) {
                return@withContext Result.success(res.body()!!)
            }
        } catch (_: Exception) {
        }
        // Fallback offline calculado desde Room
        val bajos = productoDao.getProductosBajoStock().first()
        val proveedores = proveedorDao.getAllProveedoresOnce()
        val agrupados = bajos.groupBy { it.proveedorNombre.ifBlank { "Proveedor General" } }
            .map { (provNombre, prods) ->
                val provMatch = proveedores.firstOrNull {
                    it.nombreComercial.equals(provNombre, ignoreCase = true) ||
                            prods.any { p -> p.proveedorCodigo != null && p.proveedorCodigo.equals(it.codigo, ignoreCase = true) }
                }
                ReposicionProveedorGroupDto(
                    proveedorCodigo = provMatch?.codigo ?: "PROV-GEN",
                    proveedorNombre = provMatch?.nombreComercial ?: provNombre,
                    proveedorCorreo = provMatch?.correo ?: "",
                    proveedorTelefono = provMatch?.telefono ?: "",
                    productos = prods.map { p ->
                        ReposicionProductoItemDto(
                            codigo = p.codigo,
                            nombre = p.nombre,
                            marca = p.marca,
                            unidadMedida = p.unidadMedida,
                            cantidadActual = p.cantidad,
                            stockMinimo = p.stockMinimo,
                            cantidadSugerida = p.cantidadSugeridaReposicion,
                            precioCompra = p.precioCompra,
                            estado = p.estadoInventario.name
                        )
                    }
                )
            }
        Result.success(agrupados)
    }

    suspend fun sincronizarTodo(): Result<String> = withContext(ioDispatcher) {
        try {
            val pendientes = pendienteDao.getAllPendientes()
            var procesadas = 0
            for (op in pendientes) {
                val ok = procesarPendiente(op)
                if (ok) {
                    pendienteDao.delete(op)
                    procesadas++
                }
            }
            refrescarProductosYMovimientosSilencioso()
            refrescarVentasSilencioso()
            refrescarIngresosConsumosDevoluciones()
            val restantes = pendienteDao.getAllPendientes().size
            val msg = if (restantes == 0) {
                if (procesadas > 0) "Sincronización completa ($procesadas operaciones enviadas)"
                else "Datos actualizados con el servidor"
            } else {
                "Sincronizado parcialmente ($restantes pendientes con conflicto)"
            }
            Result.success(msg)
        } catch (e: Exception) {
            Result.failure(Exception("Sin conexión con el servidor: modo offline activo"))
        }
    }

    suspend fun refrescarTodoDesdeBackend() = withContext(ioDispatcher) {
        try {
            refrescarProductosYMovimientosSilencioso()
            refrescarVentasSilencioso()
            refrescarIngresosConsumosDevoluciones()
        } catch (_: Exception) {
        }
    }

    private suspend fun procesarPendiente(op: OperacionPendienteEntity): Boolean {
        return try {
            when (op.tipoOperacion) {
                "PRODUCTO_UPSERT" -> {
                    val dto = gson.fromJson(op.payloadJson, ProductoNetworkDto::class.java)
                    val existe = productoApi.getProductoByCodigo(dto.codigo).isSuccessful
                    val res = if (existe) productoApi.updateProducto(dto.codigo, dto) else productoApi.createProducto(dto)
                    res.isSuccessful
                }
                "PRODUCTO_DELETE" -> {
                    val res = productoApi.deleteProducto(op.payloadJson)
                    res.isSuccessful || res.code() == 404
                }
                "PROVEEDOR_UPSERT" -> {
                    val dto = gson.fromJson(op.payloadJson, ProveedorDto::class.java)
                    val res = catalogosApi.crearProveedor(dto)
                    if (res.isSuccessful) true else catalogosApi.actualizarProveedor(dto.codigo, dto).isSuccessful
                }
                "CLIENTE_UPSERT" -> {
                    val dto = gson.fromJson(op.payloadJson, ClienteDto::class.java)
                    val res = if (dto.id != null) catalogosApi.actualizarCliente(dto.id, dto) else catalogosApi.crearCliente(dto)
                    res.isSuccessful
                }
                "UBICACION_ASIGNAR" -> {
                    val req = gson.fromJson(op.payloadJson, AsignarUbicacionRequestDto::class.java)
                    catalogosApi.asignarUbicacion(req).isSuccessful
                }
                "VENTA_CREAR" -> {
                    val req = gson.fromJson(op.payloadJson, CrearVentaRequestDto::class.java)
                    operacionesApi.registrarVenta(req).isSuccessful
                }
                "INGRESO_CREAR" -> {
                    val req = gson.fromJson(op.payloadJson, CrearIngresoRequestDto::class.java)
                    operacionesApi.registrarIngreso(req).isSuccessful
                }
                "CONSUMO_CREAR" -> {
                    val req = gson.fromJson(op.payloadJson, CrearConsumoRequestDto::class.java)
                    operacionesApi.registrarConsumo(req).isSuccessful
                }
                "DEVOLUCION_CREAR" -> {
                    val req = gson.fromJson(op.payloadJson, CrearDevolucionRequestDto::class.java)
                    operacionesApi.registrarDevolucion(req).isSuccessful
                }
                else -> true
            }
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun refrescarProductosYMovimientosSilencioso() {
        val prodRes = productoApi.getProductos()
        if (prodRes.isSuccessful && prodRes.body() != null) {
            val locales = productoDao.getAllProductos().first().associateBy { it.codigo }
            prodRes.body()!!.forEach { dto ->
                if (locales[dto.codigo]?.syncStatus != "PENDIENTE_SYNC") {
                    productoDao.insertOrUpdate(dto.toEntity())
                }
            }
        }
        val movRes = operacionesApi.listarMovimientos()
        if (movRes.isSuccessful && movRes.body() != null) {
            movimientoDao.clearSynced()
            movimientoDao.insertAll(movRes.body()!!.map {
                MovimientoEntity(
                    remoteId = it.id,
                    operationId = it.operationId,
                    fecha = it.fecha,
                    tipo = it.tipo,
                    productoCodigo = it.productoCodigo,
                    productoNombre = it.productoNombre,
                    cantidad = it.cantidad,
                    stockAnterior = it.stockAnterior,
                    stockNuevo = it.stockNuevo,
                    usuarioResponsable = it.usuarioResponsable,
                    referencia = it.referencia ?: "",
                    observaciones = it.observaciones ?: "",
                    syncStatus = "SINCRONIZADO"
                )
            })
        }
    }

    private suspend fun refrescarVentasSilencioso() {
        val res = operacionesApi.listarVentas()
        if (res.isSuccessful && res.body() != null) {
            ventaDao.clearSynced()
            ventaDao.insertAll(res.body()!!.map { dtoToVentaEntity(it, "SINCRONIZADO") })
        }
    }

    private suspend fun refrescarIngresosConsumosDevoluciones() {
        val ingRes = operacionesApi.listarIngresos()
        if (ingRes.isSuccessful && ingRes.body() != null) {
            ingresoDao.clearSynced()
            ingresoDao.insertAll(ingRes.body()!!.map { dtoToIngresoEntity(it, "SINCRONIZADO") })
        }
        val conRes = operacionesApi.listarConsumos()
        if (conRes.isSuccessful && conRes.body() != null) {
            consumoDao.clearSynced()
            consumoDao.insertAll(conRes.body()!!.map { dtoToConsumoEntity(it, "SINCRONIZADO") })
        }
        val devRes = operacionesApi.listarDevoluciones()
        if (devRes.isSuccessful && devRes.body() != null) {
            devolucionDao.clearSynced()
            devolucionDao.insertAll(devRes.body()!!.map { dtoToDevolucionEntity(it, "SINCRONIZADO") })
        }
    }

    fun parseDetallesVenta(json: String): List<DetalleVentaDto> =
        try { gson.fromJson(json, detalleVentaListType) ?: emptyList() } catch (_: Exception) { emptyList() }

    fun parseDetallesIngreso(json: String): List<DetalleIngresoDto> =
        try { gson.fromJson(json, detalleIngresoListType) ?: emptyList() } catch (_: Exception) { emptyList() }

    private fun dtoToVentaEntity(dto: VentaDto, sync: String) = VentaEntity(
        remoteId = dto.id,
        operationId = dto.operationId ?: "VTA-${dto.id ?: UUID.randomUUID()}",
        numeroBoleta = dto.numeroBoleta,
        clienteId = dto.clienteId,
        clienteNombre = dto.clienteNombre,
        esMostrador = dto.esMostrador,
        vendedorCorreo = dto.vendedorCorreo,
        vendedorNombre = dto.vendedorNombre,
        fecha = dto.fecha,
        total = dto.total,
        estado = dto.estado,
        observaciones = dto.observaciones ?: "",
        detallesJson = gson.toJson(dto.detalles),
        syncStatus = sync
    )

    private fun dtoToIngresoEntity(dto: IngresoDto, sync: String) = IngresoEntity(
        remoteId = dto.id,
        operationId = dto.operationId ?: "ING-${dto.id ?: UUID.randomUUID()}",
        numeroReferencia = dto.numeroReferencia,
        proveedorCodigo = dto.proveedorCodigo,
        proveedorNombre = dto.proveedorNombre,
        fecha = dto.fecha,
        usuarioResponsable = dto.usuarioResponsable,
        costoTotal = dto.costoTotal,
        observaciones = dto.observaciones ?: "",
        detallesJson = gson.toJson(dto.detalles),
        syncStatus = sync
    )

    private fun dtoToConsumoEntity(dto: ConsumoInternoDto, sync: String) = ConsumoInternoEntity(
        remoteId = dto.id,
        operationId = dto.operationId ?: "CON-${dto.id ?: UUID.randomUUID()}",
        productoCodigo = dto.productoCodigo,
        productoNombre = dto.productoNombre,
        cantidad = dto.cantidad,
        motivo = dto.motivo,
        fecha = dto.fecha,
        usuarioResponsable = dto.usuarioResponsable,
        observaciones = dto.observaciones ?: "",
        syncStatus = sync
    )

    private fun dtoToDevolucionEntity(dto: DevolucionDto, sync: String) = DevolucionEntity(
        remoteId = dto.id,
        operationId = dto.operationId ?: "DEV-${dto.id ?: UUID.randomUUID()}",
        ventaId = dto.ventaId,
        numeroBoleta = dto.numeroBoleta,
        productoCodigo = dto.productoCodigo,
        productoNombre = dto.productoNombre,
        cantidad = dto.cantidad,
        motivo = dto.motivo,
        estadoProducto = dto.estadoProducto,
        reincorporadoAlStock = dto.reincorporadoAlStock,
        fecha = dto.fecha,
        usuarioResponsable = dto.usuarioResponsable,
        syncStatus = sync
    )

    private fun calcularEstado(cantidad: Int, stockMinimo: Int): String = when {
        cantidad <= 0 -> "AGOTADO"
        cantidad <= stockMinimo -> "BAJO_STOCK"
        else -> "DISPONIBLE"
    }
}

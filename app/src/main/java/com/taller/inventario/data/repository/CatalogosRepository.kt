package com.taller.inventario.data.repository

import com.google.gson.Gson
import com.taller.inventario.data.local.*
import com.taller.inventario.data.model.parseBackendError
import com.taller.inventario.data.remote.api.CatalogosApiService
import com.taller.inventario.data.remote.api.RetrofitClient
import com.taller.inventario.data.remote.dto.*
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant
import java.util.UUID

class CatalogosRepository(
    private val proveedorDao: ProveedorDao,
    private val clienteDao: ClienteDao,
    private val ubicacionDao: UbicacionDao,
    private val productoDao: ProductoDao,
    private val movimientoDao: MovimientoDao,
    private val pendienteDao: OperacionPendienteDao,
    private val catalogosApi: CatalogosApiService = RetrofitClient.catalogosApiService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val gson = Gson()

    fun observeProveedores(): Flow<List<ProveedorEntity>> = proveedorDao.getAllProveedores().flowOn(ioDispatcher)
    fun observeClientes(): Flow<List<ClienteEntity>> = clienteDao.getAllClientes().flowOn(ioDispatcher)
    fun observeUbicaciones(): Flow<List<UbicacionEntity>> = ubicacionDao.getAllUbicaciones().flowOn(ioDispatcher)

    suspend fun refrescarProveedores(): Result<Unit> = withContext(ioDispatcher) {
        try {
            val res = catalogosApi.listarProveedores()
            if (res.isSuccessful && res.body() != null) {
                val locales = proveedorDao.getAllProveedoresOnce().associateBy { it.codigo }
                val list = res.body()!!.mapNotNull { dto ->
                    if (locales[dto.codigo]?.syncStatus == "PENDIENTE_SYNC") null
                    else ProveedorEntity(
                        codigo = dto.codigo,
                        nombreComercial = dto.nombreComercial,
                        correo = dto.correo,
                        telefono = dto.telefono ?: "",
                        categoriasAsociadas = dto.categoriasAsociadas ?: "",
                        activo = dto.activo,
                        syncStatus = "SINCRONIZADO"
                    )
                }
                proveedorDao.insertAll(list)
                Result.success(Unit)
            } else {
                Result.failure(Exception(parseBackendError(res)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun guardarProveedor(proveedor: ProveedorEntity, esEdicion: Boolean): Result<ProveedorEntity> =
        withContext(ioDispatcher) {
            val opId = "PROV-${proveedor.codigo}-${UUID.randomUUID()}"
            val dto = ProveedorDto(
                codigo = proveedor.codigo,
                nombreComercial = proveedor.nombreComercial,
                correo = proveedor.correo,
                telefono = proveedor.telefono,
                categoriasAsociadas = proveedor.categoriasAsociadas,
                activo = proveedor.activo
            )
            try {
                val res = if (esEdicion) catalogosApi.actualizarProveedor(proveedor.codigo, dto)
                else catalogosApi.crearProveedor(dto)

                if (res.isSuccessful && res.body() != null) {
                    val saved = proveedor.copy(syncStatus = "SINCRONIZADO")
                    proveedorDao.insertOrUpdate(saved)
                    Result.success(saved)
                } else {
                    Result.failure(Exception(parseBackendError(res, "Error al guardar proveedor")))
                }
            } catch (_: IOException) {
                val pending = proveedor.copy(syncStatus = "PENDIENTE_SYNC")
                proveedorDao.insertOrUpdate(pending)
                pendienteDao.insert(
                    OperacionPendienteEntity(
                        operationId = opId,
                        tipoOperacion = "PROVEEDOR_UPSERT",
                        payloadJson = gson.toJson(dto),
                        referenciaLocal = proveedor.codigo,
                        fechaCreacion = Instant.now().toString()
                    )
                )
                Result.success(pending)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun asociarProductoAProveedor(proveedorCodigo: String, productoCodigo: String): Result<Unit> =
        withContext(ioDispatcher) {
            val prov = proveedorDao.getByCodigo(proveedorCodigo)
                ?: return@withContext Result.failure(Exception("Proveedor no encontrado"))
            val prod = productoDao.getProductoByCodigo(productoCodigo)
                ?: return@withContext Result.failure(Exception("Producto no encontrado"))
            try {
                val res = catalogosApi.asociarProductoAProveedor(proveedorCodigo, productoCodigo)
                if (res.isSuccessful && res.body() != null) {
                    productoDao.insertOrUpdate(res.body()!!.toEntity())
                    Result.success(Unit)
                } else {
                    Result.failure(Exception(parseBackendError(res)))
                }
            } catch (_: IOException) {
                productoDao.insertOrUpdate(
                    prod.copy(
                        proveedorCodigo = prov.codigo,
                        proveedorNombre = prov.nombreComercial,
                        syncStatus = "PENDIENTE_SYNC"
                    )
                )
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun refrescarClientes(): Result<Unit> = withContext(ioDispatcher) {
        try {
            val res = catalogosApi.listarClientes()
            if (res.isSuccessful && res.body() != null) {
                clienteDao.clearSynced()
                val entities = res.body()!!.map { dto ->
                    ClienteEntity(
                        remoteId = dto.id,
                        rutODni = dto.rutODni ?: "",
                        nombre = dto.nombre,
                        correo = dto.correo ?: "",
                        telefono = dto.telefono ?: "",
                        direccion = dto.direccion ?: "",
                        activo = dto.activo,
                        syncStatus = "SINCRONIZADO"
                    )
                }
                clienteDao.insertAll(entities)
                Result.success(Unit)
            } else {
                Result.failure(Exception(parseBackendError(res)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun guardarCliente(cliente: ClienteEntity): Result<ClienteEntity> = withContext(ioDispatcher) {
        val opId = "CLI-${UUID.randomUUID()}"
        val dto = ClienteDto(
            id = cliente.remoteId,
            rutODni = cliente.rutODni,
            nombre = cliente.nombre,
            correo = cliente.correo,
            telefono = cliente.telefono,
            direccion = cliente.direccion,
            activo = cliente.activo
        )
        try {
            val res = if (cliente.remoteId != null) catalogosApi.actualizarCliente(cliente.remoteId, dto)
            else catalogosApi.crearCliente(dto)

            if (res.isSuccessful && res.body() != null) {
                val body = res.body()!!
                val saved = cliente.copy(remoteId = body.id, syncStatus = "SINCRONIZADO")
                val rowId = clienteDao.insertOrUpdate(saved)
                Result.success(saved.copy(id = if (saved.id == 0L) rowId else saved.id))
            } else {
                Result.failure(Exception(parseBackendError(res, "Error al guardar cliente")))
            }
        } catch (_: IOException) {
            val pending = cliente.copy(syncStatus = "PENDIENTE_SYNC")
            val rowId = clienteDao.insertOrUpdate(pending)
            pendienteDao.insert(
                OperacionPendienteEntity(
                    operationId = opId,
                    tipoOperacion = "CLIENTE_UPSERT",
                    payloadJson = gson.toJson(dto),
                    referenciaLocal = cliente.nombre,
                    fechaCreacion = Instant.now().toString()
                )
            )
            Result.success(pending.copy(id = if (pending.id == 0L) rowId else pending.id))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refrescarUbicaciones(): Result<Unit> = withContext(ioDispatcher) {
        try {
            val res = catalogosApi.listarUbicaciones()
            if (res.isSuccessful && res.body() != null) {
                val list = res.body()!!.map {
                    UbicacionEntity(
                        codigo = it.codigo,
                        zona = it.zona,
                        estante = it.estante,
                        repisa = it.repisa,
                        descripcion = it.descripcion ?: "",
                        activa = it.activa,
                        syncStatus = "SINCRONIZADO"
                    )
                }
                ubicacionDao.insertAll(list)
                Result.success(Unit)
            } else {
                Result.failure(Exception(parseBackendError(res)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun asignarUbicacionProducto(
        productoCodigo: String,
        zona: String,
        estante: String,
        repisa: String,
        observaciones: String,
        responsable: String
    ): Result<ProductoEntity> = withContext(ioDispatcher) {
        val prod = productoDao.getProductoByCodigo(productoCodigo)
            ?: return@withContext Result.failure(Exception("Producto no encontrado: $productoCodigo"))
        val req = AsignarUbicacionRequestDto(
            productoCodigo = productoCodigo,
            zona = zona.trim(),
            estante = estante.trim(),
            repisa = repisa.trim(),
            observaciones = observaciones.trim().ifBlank { null }
        )
        try {
            val res = catalogosApi.asignarUbicacion(req)
            if (res.isSuccessful && res.body() != null) {
                val updated = res.body()!!.toEntity()
                productoDao.insertOrUpdate(updated)
                Result.success(updated)
            } else {
                Result.failure(Exception(parseBackendError(res, "Error al asignar ubicación")))
            }
        } catch (_: IOException) {
            val updated = prod.copy(
                ubicacionZona = zona.trim(),
                ubicacionEstante = estante.trim(),
                ubicacionRepisa = repisa.trim(),
                syncStatus = "PENDIENTE_SYNC"
            )
            productoDao.insertOrUpdate(updated)
            val codUb = "${zona.trim()}-${estante.trim()}-${repisa.trim()}".uppercase().replace(Regex("[^A-Z0-9-]+"), "-").take(55)
            ubicacionDao.insertOrUpdate(
                UbicacionEntity(codUb, zona.trim(), estante.trim(), repisa.trim(), "Registrada offline", true, "PENDIENTE_SYNC")
            )
            movimientoDao.insert(
                MovimientoEntity(
                    fecha = Instant.now().toString(),
                    tipo = "AJUSTE_DE_INVENTARIO",
                    productoCodigo = prod.codigo,
                    productoNombre = prod.nombre,
                    cantidad = 0,
                    stockAnterior = prod.cantidad,
                    stockNuevo = prod.cantidad,
                    usuarioResponsable = responsable,
                    referencia = "REUBICACION",
                    observaciones = "Reubicación a ${zona.trim()} / ${estante.trim()} / ${repisa.trim()}",
                    syncStatus = "PENDIENTE_SYNC"
                )
            )
            pendienteDao.insert(
                OperacionPendienteEntity(
                    operationId = "UBI-${UUID.randomUUID()}",
                    tipoOperacion = "UBICACION_ASIGNAR",
                    payloadJson = gson.toJson(req),
                    referenciaLocal = productoCodigo,
                    fechaCreacion = Instant.now().toString()
                )
            )
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

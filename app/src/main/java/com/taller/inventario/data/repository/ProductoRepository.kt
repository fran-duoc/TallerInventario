package com.taller.inventario.data.repository

import com.google.gson.Gson
import com.taller.inventario.data.local.OperacionPendienteDao
import com.taller.inventario.data.local.OperacionPendienteEntity
import com.taller.inventario.data.local.ProductoDao
import com.taller.inventario.data.local.ProductoEntity
import com.taller.inventario.data.remote.api.NhtsaApiService
import com.taller.inventario.data.remote.api.ProductoApiService
import com.taller.inventario.data.remote.api.RetrofitClient
import com.taller.inventario.data.remote.dto.NhtsaModelItem
import com.taller.inventario.data.remote.dto.NhtsaVinItem
import com.taller.inventario.data.remote.dto.ProductoNetworkDto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID

/**
 * Repositorio unificado que orquesta:
 * 1. Persistencia local reactiva con Room (offline-first).
 * 2. Sincronización remota CRUD con el backend REST de Spring Boot mediante Retrofit.
 * 3. Consultas técnicas vehiculares a la API externa de la NHTSA.
 */
class ProductoRepository(
    private val productoDao: ProductoDao,
    private val apiService: ProductoApiService = RetrofitClient.productoApiService,
    private val nhtsaApiService: NhtsaApiService = RetrofitClient.nhtsaApiService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val operacionPendienteDao: OperacionPendienteDao? = null
) {

    private val gson = Gson()

    fun getAllProductos(): Flow<List<ProductoEntity>> {
        return productoDao.getAllProductos().flowOn(ioDispatcher)
    }

    suspend fun getProductoByCodigo(codigo: String): ProductoEntity? = withContext(ioDispatcher) {
        productoDao.getProductoByCodigo(codigo)
    }

    fun searchProductos(query: String): Flow<List<ProductoEntity>> {
        return productoDao.searchProductos(query).flowOn(ioDispatcher)
    }

    fun getProductosBajoStock(): Flow<List<ProductoEntity>> {
        return productoDao.getProductosBajoStock().flowOn(ioDispatcher)
    }

    suspend fun insertOrUpdate(producto: ProductoEntity): Result<Unit> = withContext(ioDispatcher) {
        val opId = "PROD-UPSERT-${producto.codigo}-${UUID.randomUUID()}"
        val dto = ProductoNetworkDto.fromEntity(producto)
        try {
            productoDao.insertOrUpdate(producto)
            val respuestaVerificacion = apiService.getProductoByCodigo(producto.codigo)
            val response = if (respuestaVerificacion.isSuccessful) {
                apiService.updateProducto(producto.codigo, dto)
            } else {
                apiService.createProducto(dto)
            }
            if (!response.isSuccessful && operacionPendienteDao != null) {
                productoDao.updateSyncStatus(producto.codigo, "PENDIENTE_SYNC")
                encolarPendiente(opId, "PRODUCTO_UPSERT", gson.toJson(dto), producto.codigo)
            }
            Result.success(Unit)
        } catch (_: Exception) {
            if (operacionPendienteDao != null) {
                productoDao.updateSyncStatus(producto.codigo, "PENDIENTE_SYNC")
                encolarPendiente(
                    opId,
                    "PRODUCTO_UPSERT",
                    gson.toJson(dto),
                    producto.codigo
                )
            }
            Result.success(Unit)
        }
    }

    suspend fun delete(producto: ProductoEntity): Result<Unit> = withContext(ioDispatcher) {
        val opId = "PROD-DEL-${producto.codigo}-${UUID.randomUUID()}"
        try {
            productoDao.delete(producto)
            val response = apiService.deleteProducto(producto.codigo)
            if (!response.isSuccessful && response.code() != 404) {
                encolarPendiente(opId, "PRODUCTO_DELETE", producto.codigo, producto.codigo)
            }
            Result.success(Unit)
        } catch (_: Exception) {
            encolarPendiente(opId, "PRODUCTO_DELETE", producto.codigo, producto.codigo)
            Result.success(Unit)
        }
    }

    suspend fun sincronizarConBackend(): Result<Int> = withContext(ioDispatcher) {
        try {
            val response = apiService.getProductos()
            if (response.isSuccessful && response.body() != null) {
                val remotos = response.body()!!
                val locales = productoDao.getAllProductos().first().associateBy { it.codigo }
                remotos.forEach { dto ->
                    val local = locales[dto.codigo]
                    if (local == null || local.syncStatus != "PENDIENTE_SYNC") {
                        productoDao.insertOrUpdate(dto.toEntity())
                    }
                }
                Result.success(remotos.size)
            } else {
                Result.failure(Exception("Error HTTP del backend: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun encolarPendiente(
        opId: String,
        tipo: String,
        payloadJson: String,
        referencia: String
    ) {
        operacionPendienteDao?.insert(
            OperacionPendienteEntity(
                operationId = opId,
                tipoOperacion = tipo,
                payloadJson = payloadJson,
                referenciaLocal = referencia,
                fechaCreacion = Instant.now().toString()
            )
        )
    }

    suspend fun decodificarVin(vin: String): Result<NhtsaVinItem> = withContext(ioDispatcher) {
        try {
            val response = nhtsaApiService.decodeVin(vin.trim().uppercase())
            if (response.isSuccessful && response.body()?.results?.isNotEmpty() == true) {
                val item = response.body()!!.results!!.first()
                Result.success(item)
            } else {
                Result.failure(Exception("No se encontraron datos para el VIN especificado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun obtenerModelosPorMarca(marca: String): Result<List<NhtsaModelItem>> = withContext(ioDispatcher) {
        try {
            val response = nhtsaApiService.getModelsForMake(marca.trim())
            if (response.isSuccessful && response.body()?.results != null) {
                Result.success(response.body()!!.results!!)
            } else {
                Result.failure(Exception("Error al consultar modelos de $marca"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

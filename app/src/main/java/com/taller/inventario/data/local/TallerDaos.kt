package com.taller.inventario.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SesionLocalDao {
    @Query("SELECT * FROM sesion_local WHERE id = 1 LIMIT 1")
    suspend fun getSesion(): SesionLocalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSesion(sesion: SesionLocalEntity)

    @Query("DELETE FROM sesion_local")
    suspend fun clearSesion()
}

@Dao
interface ProveedorDao {
    @Query("SELECT * FROM proveedores ORDER BY nombreComercial ASC")
    fun getAllProveedores(): Flow<List<ProveedorEntity>>

    @Query("SELECT * FROM proveedores ORDER BY nombreComercial ASC")
    suspend fun getAllProveedoresOnce(): List<ProveedorEntity>

    @Query("SELECT * FROM proveedores WHERE codigo = :codigo LIMIT 1")
    suspend fun getByCodigo(codigo: String): ProveedorEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(proveedor: ProveedorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(proveedores: List<ProveedorEntity>)
}

@Dao
interface ClienteDao {
    @Query("SELECT * FROM clientes ORDER BY nombre ASC")
    fun getAllClientes(): Flow<List<ClienteEntity>>

    @Query("SELECT * FROM clientes ORDER BY nombre ASC")
    suspend fun getAllClientesOnce(): List<ClienteEntity>

    @Query("SELECT * FROM clientes WHERE id = :id OR remoteId = :id LIMIT 1")
    suspend fun getByIdOrRemote(id: Long): ClienteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(cliente: ClienteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(clientes: List<ClienteEntity>)

    @Query("DELETE FROM clientes WHERE syncStatus = 'SINCRONIZADO'")
    suspend fun clearSynced()
}

@Dao
interface UbicacionDao {
    @Query("SELECT * FROM ubicaciones_bodega ORDER BY zona ASC, estante ASC, repisa ASC")
    fun getAllUbicaciones(): Flow<List<UbicacionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(ubicacion: UbicacionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(ubicaciones: List<UbicacionEntity>)
}

@Dao
interface MovimientoDao {
    @Query("SELECT * FROM movimientos_inventario ORDER BY id DESC")
    fun getAllMovimientos(): Flow<List<MovimientoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movimiento: MovimientoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(movimientos: List<MovimientoEntity>)

    @Query("DELETE FROM movimientos_inventario WHERE syncStatus = 'SINCRONIZADO'")
    suspend fun clearSynced()
}

@Dao
interface VentaDao {
    @Query("SELECT * FROM ventas ORDER BY id DESC")
    fun getAllVentas(): Flow<List<VentaEntity>>

    @Query("SELECT * FROM ventas WHERE id = :id OR remoteId = :id LIMIT 1")
    suspend fun getByIdOrRemote(id: Long): VentaEntity?

    @Query("SELECT * FROM ventas WHERE operationId = :opId LIMIT 1")
    suspend fun getByOperationId(opId: String): VentaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(venta: VentaEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(ventas: List<VentaEntity>)

    @Query("DELETE FROM ventas WHERE syncStatus = 'SINCRONIZADO'")
    suspend fun clearSynced()
}

@Dao
interface IngresoDao {
    @Query("SELECT * FROM ingresos ORDER BY id DESC")
    fun getAllIngresos(): Flow<List<IngresoEntity>>

    @Query("SELECT * FROM ingresos WHERE operationId = :opId LIMIT 1")
    suspend fun getByOperationId(opId: String): IngresoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(ingreso: IngresoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(ingresos: List<IngresoEntity>)

    @Query("DELETE FROM ingresos WHERE syncStatus = 'SINCRONIZADO'")
    suspend fun clearSynced()
}

@Dao
interface ConsumoInternoDao {
    @Query("SELECT * FROM consumos_internos ORDER BY id DESC")
    fun getAllConsumos(): Flow<List<ConsumoInternoEntity>>

    @Query("SELECT * FROM consumos_internos WHERE operationId = :opId LIMIT 1")
    suspend fun getByOperationId(opId: String): ConsumoInternoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(consumo: ConsumoInternoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(consumos: List<ConsumoInternoEntity>)

    @Query("DELETE FROM consumos_internos WHERE syncStatus = 'SINCRONIZADO'")
    suspend fun clearSynced()
}

@Dao
interface DevolucionDao {
    @Query("SELECT * FROM devoluciones ORDER BY id DESC")
    fun getAllDevoluciones(): Flow<List<DevolucionEntity>>

    @Query("SELECT * FROM devoluciones WHERE operationId = :opId LIMIT 1")
    suspend fun getByOperationId(opId: String): DevolucionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(devolucion: DevolucionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(devoluciones: List<DevolucionEntity>)

    @Query("DELETE FROM devoluciones WHERE syncStatus = 'SINCRONIZADO'")
    suspend fun clearSynced()
}

@Dao
interface OperacionPendienteDao {
    @Query("SELECT * FROM operaciones_pendientes ORDER BY id ASC")
    fun observePendientes(): Flow<List<OperacionPendienteEntity>>

    @Query("SELECT * FROM operaciones_pendientes ORDER BY id ASC")
    suspend fun getAllPendientes(): List<OperacionPendienteEntity>

    @Query("SELECT COUNT(*) FROM operaciones_pendientes")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(op: OperacionPendienteEntity): Long

    @Delete
    suspend fun delete(op: OperacionPendienteEntity)

    @Query("DELETE FROM operaciones_pendientes WHERE operationId = :opId")
    suspend fun deleteByOperationId(opId: String)
}

package com.taller.inventario

import android.app.Application
import com.taller.inventario.data.local.AppDatabase
import com.taller.inventario.data.repository.AuthRepository
import com.taller.inventario.data.repository.CatalogosRepository
import com.taller.inventario.data.repository.OperacionesRepository
import com.taller.inventario.data.repository.ProductoRepository

/**
 * Clase Application para inicializar de forma perezosa y segura
 * la persistencia Room y los repositorios desacoplados.
 */
class InventoryApplication : Application() {

    val database by lazy {
        AppDatabase.getDatabase(this)
    }

    val repository by lazy {
        ProductoRepository(
            productoDao = database.productoDao(),
            operacionPendienteDao = database.operacionPendienteDao()
        )
    }

    val authRepository by lazy {
        AuthRepository(sesionLocalDao = database.sesionLocalDao())
    }

    val catalogosRepository by lazy {
        CatalogosRepository(
            proveedorDao = database.proveedorDao(),
            clienteDao = database.clienteDao(),
            ubicacionDao = database.ubicacionDao(),
            productoDao = database.productoDao(),
            movimientoDao = database.movimientoDao(),
            pendienteDao = database.operacionPendienteDao()
        )
    }

    val operacionesRepository by lazy {
        OperacionesRepository(
            productoDao = database.productoDao(),
            proveedorDao = database.proveedorDao(),
            ventaDao = database.ventaDao(),
            ingresoDao = database.ingresoDao(),
            consumoDao = database.consumoInternoDao(),
            devolucionDao = database.devolucionDao(),
            movimientoDao = database.movimientoDao(),
            pendienteDao = database.operacionPendienteDao()
        )
    }
}

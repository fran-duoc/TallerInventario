package com.taller.inventario

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.taller.inventario.ui.auth.AuthViewModel
import com.taller.inventario.ui.auth.AuthViewModelFactory
import com.taller.inventario.ui.catalogos.CatalogosViewModel
import com.taller.inventario.ui.catalogos.CatalogosViewModelFactory
import com.taller.inventario.ui.navigation.TallerAppRoot
import com.taller.inventario.ui.operaciones.OperacionesViewModel
import com.taller.inventario.ui.operaciones.OperacionesViewModelFactory
import com.taller.inventario.ui.producto.ProductoViewModel
import com.taller.inventario.ui.producto.ProductoViewModelFactory
import com.taller.inventario.ui.theme.TallerInventarioTheme
import com.taller.inventario.util.NotificationHelper

class MainActivity : ComponentActivity() {

    private val viewModel: ProductoViewModel by viewModels {
        val app = application as InventoryApplication
        ProductoViewModelFactory(app.repository)
    }

    private val authViewModel: AuthViewModel by viewModels {
        val app = application as InventoryApplication
        AuthViewModelFactory(app.authRepository)
    }

    private val operacionesViewModel: OperacionesViewModel by viewModels {
        val app = application as InventoryApplication
        OperacionesViewModelFactory(app.operacionesRepository, app.repository, app.catalogosRepository)
    }

    private val catalogosViewModel: CatalogosViewModel by viewModels {
        val app = application as InventoryApplication
        CatalogosViewModelFactory(app.catalogosRepository, app.repository, app.operacionesRepository)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        NotificationHelper.crearCanalNotificaciones(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            TallerInventarioTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TallerAppRoot(
                        authViewModel = authViewModel,
                        productoViewModel = viewModel,
                        operacionesViewModel = operacionesViewModel,
                        catalogosViewModel = catalogosViewModel
                    )
                }
            }
        }
    }
}

package com.taller.inventario.data.remote.api

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Cliente Retrofit centralizado para la comunicación con:
 * 1. Backend REST Spring Boot (TallerInventario) con interceptor de autenticación Bearer.
 * 2. API Externa de la NHTSA (Especificaciones Vehiculares y Decodificación de VIN).
 */
object RetrofitClient {

    @Volatile
    var authToken: String? = null

    var backendBaseUrl: String = "http://10.0.2.2:8080/"
        set(value) {
            field = if (value.endsWith("/")) value else "$value/"
            backendRetrofit = null
            _productoApiService = null
            _authApiService = null
            _adminApiService = null
            _catalogosApiService = null
            _operacionesApiService = null
        }

    private const val NHTSA_BASE_URL = "https://vpic.nhtsa.dot.gov/api/"

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val token = authToken
        val request = if (!token.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        chain.proceed(request)
    }

    private val backendOkHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val publicOkHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private var backendRetrofit: Retrofit? = null

    private fun getBackendRetrofit(): Retrofit {
        if (backendRetrofit == null) {
            backendRetrofit = Retrofit.Builder()
                .baseUrl(backendBaseUrl)
                .client(backendOkHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }
        return backendRetrofit!!
    }

    private var _productoApiService: ProductoApiService? = null
    val productoApiService: ProductoApiService
        get() = _productoApiService ?: getBackendRetrofit().create(ProductoApiService::class.java).also {
            _productoApiService = it
        }

    private var _authApiService: AuthApiService? = null
    val authApiService: AuthApiService
        get() = _authApiService ?: getBackendRetrofit().create(AuthApiService::class.java).also {
            _authApiService = it
        }

    private var _adminApiService: AdminApiService? = null
    val adminApiService: AdminApiService
        get() = _adminApiService ?: getBackendRetrofit().create(AdminApiService::class.java).also {
            _adminApiService = it
        }

    private var _catalogosApiService: CatalogosApiService? = null
    val catalogosApiService: CatalogosApiService
        get() = _catalogosApiService ?: getBackendRetrofit().create(CatalogosApiService::class.java).also {
            _catalogosApiService = it
        }

    private var _operacionesApiService: OperacionesApiService? = null
    val operacionesApiService: OperacionesApiService
        get() = _operacionesApiService ?: getBackendRetrofit().create(OperacionesApiService::class.java).also {
            _operacionesApiService = it
        }

    val nhtsaApiService: NhtsaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(NHTSA_BASE_URL)
            .client(publicOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NhtsaApiService::class.java)
    }
}

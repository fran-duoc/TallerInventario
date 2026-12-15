package com.taller.inventario.data.remote.api

import com.taller.inventario.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

interface AuthApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<AuthResponseDto>

    @POST("api/auth/registro")
    suspend fun registrar(@Body request: RegistroRequestDto): Response<AuthResponseDto>

    @POST("api/auth/recuperar-password")
    suspend fun recuperarPassword(@Body request: RecuperarPasswordRequestDto): Response<MessageResponseDto>

    @POST("api/auth/logout")
    suspend fun logout(): Response<MessageResponseDto>

    @GET("api/auth/perfil")
    suspend fun getPerfil(): Response<UsuarioDto>

    @PUT("api/auth/perfil")
    suspend fun actualizarPerfil(@Body request: ActualizarPerfilRequestDto): Response<UsuarioDto>

    @PUT("api/auth/cambiar-password")
    suspend fun cambiarPassword(@Body request: CambiarPasswordRequestDto): Response<MessageResponseDto>
}

interface AdminApiService {
    @GET("api/admin/usuarios")
    suspend fun listarUsuarios(): Response<List<UsuarioDto>>

    @POST("api/admin/usuarios")
    suspend fun crearUsuario(@Body request: CrearUsuarioAdminRequestDto): Response<UsuarioDto>

    @PUT("api/admin/usuarios/{id}/rol-permisos")
    suspend fun actualizarRolYPermisos(
        @Path("id") id: Long,
        @Body request: ActualizarRolPermisosRequestDto
    ): Response<UsuarioDto>

    @PUT("api/admin/usuarios/{id}/estado")
    suspend fun actualizarEstadoUsuario(
        @Path("id") id: Long,
        @Body request: ActualizarEstadoUsuarioRequestDto
    ): Response<UsuarioDto>

    @GET("api/admin/roles-permisos")
    suspend fun getCatalogoRolesPermisos(): Response<CatalogoRolesPermisosDto>

    @GET("api/admin/configuracion")
    suspend fun listarConfiguraciones(): Response<List<ConfiguracionSistemaDto>>

    @PUT("api/admin/configuracion/{clave}")
    suspend fun actualizarConfiguracion(
        @Path("clave") clave: String,
        @Body request: ActualizarConfiguracionRequestDto
    ): Response<ConfiguracionSistemaDto>
}

interface CatalogosApiService {
    @GET("api/proveedores")
    suspend fun listarProveedores(@Query("soloActivos") soloActivos: Boolean = false): Response<List<ProveedorDto>>

    @POST("api/proveedores")
    suspend fun crearProveedor(@Body request: ProveedorDto): Response<ProveedorDto>

    @PUT("api/proveedores/{codigo}")
    suspend fun actualizarProveedor(@Path("codigo") codigo: String, @Body request: ProveedorDto): Response<ProveedorDto>

    @GET("api/proveedores/{codigo}/productos")
    suspend fun getProductosDeProveedor(@Path("codigo") codigo: String): Response<List<ProductoNetworkDto>>

    @POST("api/proveedores/{codigo}/productos/{productoCodigo}")
    suspend fun asociarProductoAProveedor(
        @Path("codigo") codigo: String,
        @Path("productoCodigo") productoCodigo: String
    ): Response<ProductoNetworkDto>

    @GET("api/clientes")
    suspend fun listarClientes(@Query("query") query: String? = null): Response<List<ClienteDto>>

    @POST("api/clientes")
    suspend fun crearCliente(@Body request: ClienteDto): Response<ClienteDto>

    @PUT("api/clientes/{id}")
    suspend fun actualizarCliente(@Path("id") id: Long, @Body request: ClienteDto): Response<ClienteDto>

    @GET("api/clientes/{id}/ventas")
    suspend fun getVentasDeCliente(@Path("id") id: Long): Response<List<VentaDto>>

    @GET("api/ubicaciones")
    suspend fun listarUbicaciones(): Response<List<UbicacionBodegaDto>>

    @POST("api/ubicaciones")
    suspend fun crearUbicacion(@Body request: UbicacionBodegaDto): Response<UbicacionBodegaDto>

    @PUT("api/ubicaciones/{codigo}")
    suspend fun actualizarUbicacion(@Path("codigo") codigo: String, @Body request: UbicacionBodegaDto): Response<UbicacionBodegaDto>

    @POST("api/ubicaciones/asignar")
    suspend fun asignarUbicacion(@Body request: AsignarUbicacionRequestDto): Response<ProductoNetworkDto>
}

interface OperacionesApiService {
    @GET("api/dashboard")
    suspend fun getDashboard(): Response<DashboardResumenDto>

    @GET("api/ventas")
    suspend fun listarVentas(): Response<List<VentaDto>>

    @POST("api/ventas")
    suspend fun registrarVenta(@Body request: CrearVentaRequestDto): Response<VentaDto>

    @GET("api/ingresos")
    suspend fun listarIngresos(): Response<List<IngresoDto>>

    @POST("api/ingresos")
    suspend fun registrarIngreso(@Body request: CrearIngresoRequestDto): Response<IngresoDto>

    @GET("api/consumos")
    suspend fun listarConsumos(): Response<List<ConsumoInternoDto>>

    @POST("api/consumos")
    suspend fun registrarConsumo(@Body request: CrearConsumoRequestDto): Response<ConsumoInternoDto>

    @GET("api/devoluciones")
    suspend fun listarDevoluciones(): Response<List<DevolucionDto>>

    @POST("api/devoluciones")
    suspend fun registrarDevolucion(@Body request: CrearDevolucionRequestDto): Response<DevolucionDto>

    @GET("api/movimientos")
    suspend fun listarMovimientos(
        @Query("tipo") tipo: String? = null,
        @Query("productoCodigo") productoCodigo: String? = null
    ): Response<List<MovimientoInventarioDto>>

    @GET("api/reposicion")
    suspend fun getReposicionAgrupada(): Response<List<ReposicionProveedorGroupDto>>
}

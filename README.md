# Sistema de Gestión de Inventario, Ventas y Bodega - Taller Mecánico Automotriz (Puente Alto)

**Asignatura:** Desarrollo de Aplicaciones Móviles (DSY1105)  
**Institución:** Duoc UC  
**Evaluación:** Evaluación Final (Full Stack Android + Spring Boot)  
**GitHub:** [https://github.com/fran-duoc/TallerInventario](https://github.com/fran-duoc/TallerInventario)

---

## 1. Descripción del Proyecto
Aplicación móvil Android (Kotlin + Jetpack Compose + MVVM + Room) integrada con un backend propio en **Spring Boot + JPA + H2**, diseñada para administrar de forma integral el inventario, ventas, compras/ingresos, consumos internos, devoluciones, ubicación en bodega (Zona, Estante, Repisa), reposición con solicitud por correo, proveedores, clientes, usuarios y roles del **Taller Mecánico Automotriz de Puente Alto**.

Además mantiene la integración con la API pública externa de la **NHTSA** (`https://vpic.nhtsa.dot.gov/api/`) para decodificación de números VIN y consulta de modelos por marca, junto con los recursos nativos del dispositivo (**CameraX + ML Kit**, **NotificationManager**, **Marcador telefónico `ACTION_DIAL`** y **Cliente de correo `ACTION_SENDTO`**).

---

## 2. Roles, Seguridad y Control de Acceso
El sistema implementa 4 roles reales con contraseñas hasheadas con **BCrypt** en backend y verificación de permisos tanto en el backend (`AuthInterceptor` + `@RequirePermission`) como en Android (`UsuarioSession`):

| Rol | Correo Demo | Contraseña Demo | Permisos Principales |
|---|---|---|---|
| `ADMINISTRADOR` | `admin@taller.cl` | `Admin123!` | Acceso total, gestión de usuarios, roles, permisos y configuración |
| `ENCARGADO_DE_BODEGA` | `bodega@taller.cl` | `Bodega123!` | Productos, ingresos, consumos internos, devoluciones, bodega, reposición, proveedores y movimientos |
| `VENDEDOR` | `vendedor@taller.cl` | `Vendedor123!` | Productos, ubicación, ventas y clientes |
| `CLIENTE` | `cliente@taller.cl` | `Cliente123!` | Consulta de productos, compra de repuestos (`Comprar`), historial propio (`Mis Compras`) y perfil |

---

## 3. Reglas de Negocio e Integridad de Stock
Todas las operaciones que alteran el inventario pasan por servicios transaccionales (`@Transactional`) con clave de idempotencia `operationId` para evitar procesamientos duplicados durante sincronizaciones:
* **Ingresos / Compras:** Aumentan el stock y registran `INGRESO_POR_COMPRA`.
* **Ventas:** Descuentan el stock, prohíben vender más que el stock disponible y registran `SALIDA_POR_VENTA`. Permiten cliente registrado o venta rápida de mostrador.
* **Consumo Interno:** Descuenta el stock, prohíbe superar existencias y registra `SALIDA_POR_CONSUMO_INTERNO`.
* **Devoluciones:** Vinculadas a una venta existente; validan no superar las cantidades vendidas pendientes. Si el producto está en `BUEN_ESTADO`, reingresa al stock; si está `DANADO`, no se reincorpora al stock disponible.
* **Ubicación en Bodega:** Control de Zona, Estante y Repisa sincronizado entre Room y backend con registro de reubicación en `AJUSTE_DE_INVENTARIO`.
* **Reposición:** Identifica productos bajo stock mínimo o agotados, calcula `maxOf(0, (stockMinimo * 2) - cantidad)`, agrupa por proveedor y abre borrador en el cliente de correo (`ACTION_SENDTO` `mailto:`) sin envío automático.

---

## 4. Arquitectura y Módulos
* **Android (`./app/`):**
  * **Persistencia Local (`data/local/`):** `AppDatabase` (Room v2) con entidades `ProductoEntity`, `SesionLocalEntity`, `ProveedorEntity`, `ClienteEntity`, `UbicacionEntity`, `MovimientoEntity`, `VentaEntity`, `IngresoEntity`, `ConsumoInternoEntity`, `DevolucionEntity` y `OperacionPendienteEntity`.
  * **Red (`data/remote/`):** `RetrofitClient` con interceptor Bearer hacia Spring Boot (`http://10.0.2.2:8080/`) y cliente independiente para NHTSA (`https://vpic.nhtsa.dot.gov/api/`).
  * **Navegación Jerárquica (`ui/navigation/`):** `ModalNavigationDrawer` + `NavigationBar` filtrados según permisos del usuario autenticado (`Inicio`, `Productos`, `Ventas`, `Ingresos`, `Consumo Interno`, `Devoluciones`, `Bodega`, `Reposición`, `Proveedores`, `Clientes`, `Movimientos`, `Perfil`, `Administración`, `Consulta VIN`).
* **Backend (`./backend/`):**
  * Spring Boot 3.4.0, Java 17+, Spring Data JPA, Hibernate, H2 (`./backend/data/tallerdb`), Jakarta Bean Validation, BCrypt (`spring-security-crypto`).
  * Endpoints REST: `/api/auth/**`, `/api/admin/**`, `/api/productos/**`, `/api/proveedores/**`, `/api/clientes/**`, `/api/ubicaciones/**`, `/api/ventas/**`, `/api/ingresos/**`, `/api/consumos/**`, `/api/devoluciones/**`, `/api/movimientos`, `/api/reposicion`, `/api/dashboard`.

---

## 5. Ejecución del Backend y Consultas REST (`localhost:8080`)

### Iniciar el Backend Spring Boot
Desde la raíz del proyecto:
```powershell
.\backend\gradlew.bat -p backend bootRun
```
O entrando primero a `backend`:
```powershell
cd backend
.\gradlew.bat bootRun
```
* **Consola H2:** `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/tallerdb`, Usuario: `sa`, Contraseña vacía).
* **Emulador Android:** se conecta automáticamente a `http://10.0.2.2:8080/`.

### Consultar Endpoints JSON Protegidos (PowerShell / Postman)
Los endpoints están protegidos mediante token `Bearer` y verificación de permisos por rol:
```powershell
$login = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" `
  -Method Post -ContentType "application/json" `
  -Body '{"correo":"admin@taller.cl","password":"Admin123!"}'

$headers = @{ Authorization = "Bearer $($login.token)" }

Invoke-RestMethod -Uri "http://localhost:8080/api/productos" -Headers $headers | ConvertTo-Json -Depth 5
Invoke-RestMethod -Uri "http://localhost:8080/api/clientes" -Headers $headers | ConvertTo-Json -Depth 5
Invoke-RestMethod -Uri "http://localhost:8080/api/proveedores" -Headers $headers | ConvertTo-Json -Depth 5
```

---

## 6. Pruebas, Cobertura y APK Firmado

### Backend Spring Boot
```powershell
.\backend\gradlew.bat -p backend test
```

### Android (Unitarias + JaCoCo + UI Instrumentadas en Emulador)
```powershell
.\gradlew.bat testDebugUnitTest jacocoTestReport
.\gradlew.bat connectedDebugAndroidTest
```
* **Cobertura lógica frontend (JaCoCo):** **88.6% de líneas** (95.2% de clases).
* **Pruebas UI Compose (`src/androidTest`):** `ProductoViewTest`, `LoginYAuthViewTest` y `OperacionesYModulosViewTest`.

### Generación del APK Firmado (Release)
```powershell
.\gradlew.bat assembleRelease
```
El APK firmado se genera en `app/build/outputs/apk/release/app-release.apk` utilizando el keystore `app/release.jks`.

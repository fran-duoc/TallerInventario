# Sistema de Gestión de Inventario, Ventas y Bodega – Taller Mecánico Automotriz (Puente Alto)

**Asignatura:** Desarrollo de Aplicaciones Móviles (DSY1105)  
**Institución:** Duoc UC  
**Evaluación:** Evaluación Final Transversal  
**Tipo de proyecto:** Full Stack – Android + Spring Boot  
**Repositorio:** [TallerInventario](https://github.com/fran-duoc/TallerInventario)

---

## 1. Integrantes

- **Guioinno Igor**
- **Francisca Velásquez**

---

## 2. Descripción del Proyecto

Sistema de gestión de inventario, ventas y bodega desarrollado para un taller mecánico automotriz ubicado en Puente Alto.

La solución consiste en una aplicación móvil Android desarrollada con Kotlin, Jetpack Compose, arquitectura MVVM y Room, integrada con un backend propio desarrollado en Spring Boot, Java 17, Spring Data JPA y base de datos H2 persistente.

El sistema permite administrar de manera centralizada los productos, ventas, ingresos de mercadería, consumos internos, devoluciones, ubicaciones en bodega, proveedores, clientes, usuarios y permisos.

Además, incorpora una integración con la API pública de la **National Highway Traffic Safety Administration (NHTSA)** para consultar información de vehículos mediante el número VIN y obtener modelos según la marca.

### Objetivos principales

- Digitalizar la gestión de inventario del taller.
- Mantener un registro de los movimientos de productos.
- Controlar las entradas y salidas de stock.
- Administrar las ventas y devoluciones.
- Gestionar proveedores, clientes y usuarios.
- Facilitar la ubicación física de los productos en bodega.
- Consultar información vehicular mediante números VIN.

---

## 3. Funcionalidades del Sistema

La aplicación dispone de los siguientes módulos:

| Módulo | Descripción |
|---|---|
| Inicio | Resumen general de información del sistema. |
| Productos | Registro, consulta, edición, eliminación y búsqueda de repuestos. |
| Ventas | Registro de ventas y descuento automático del stock. |
| Ingresos | Registro de compras e ingreso de mercadería. |
| Consumo interno | Registro de productos utilizados por el taller. |
| Devoluciones | Registro y validación de devoluciones asociadas a ventas. |
| Bodega | Administración de zonas, estantes, repisas y ubicaciones. |
| Reposición | Identificación de productos con stock bajo y generación de solicitudes por correo. |
| Proveedores | Administración de proveedores y asociación con productos. |
| Clientes | Registro y administración de clientes. |
| Movimientos | Consulta del historial de entradas y salidas de inventario. |
| Perfil | Consulta y actualización de información personal. |
| Administración | Gestión de usuarios, roles, permisos y configuración. |
| Consulta VIN | Decodificación de números VIN y consulta de modelos de vehículos. |

---

## 4. Roles, Seguridad y Control de Acceso

El sistema implementa cuatro roles con diferentes niveles de acceso.

Las contraseñas de los usuarios se almacenan mediante hash BCrypt en el backend. La autorización se controla mediante el interceptor de autenticación, las anotaciones `@RequirePermission` y la sesión del usuario en Android.

| Rol | Correo de demostración | Contraseña de demostración | Permisos principales |
|---|---|---|---|
| `ADMINISTRADOR` | `admin@taller.cl` | `Admin123!` | Acceso total, usuarios, roles, permisos y configuración. |
| `ENCARGADO_DE_BODEGA` | `bodega@taller.cl` | `Bodega123!` | Productos, ingresos, consumos, devoluciones, bodega, reposición, proveedores y movimientos. |
| `VENDEDOR` | `vendedor@taller.cl` | `Vendedor123!` | Productos, ubicación, ventas y clientes. |
| `CLIENTE` | `cliente@taller.cl` | `Cliente123!` | Consulta de productos, compras, historial propio y perfil. |

**Importante:** Las credenciales indicadas son de demostración. No deben utilizarse como credenciales reales de producción.

---

## 5. Reglas de Negocio e Integridad del Stock

Las operaciones que modifican el inventario se procesan mediante servicios transaccionales (`@Transactional`) y utilizan una clave de idempotencia denominada `operationId` para evitar procesamientos duplicados.

### Ingresos y compras
- Incrementan la cantidad disponible del producto.
- Registran el movimiento `INGRESO_POR_COMPRA`.

### Ventas
- Descuentan automáticamente el stock.
- Impiden vender cantidades superiores a las disponibles.
- Registran el movimiento `SALIDA_POR_VENTA`.
- Permiten ventas asociadas a un cliente o ventas rápidas de mostrador.

### Consumo interno
- Descuenta las unidades utilizadas por el taller.
- Impide consumir cantidades superiores al stock disponible.
- Registra `SALIDA_POR_CONSUMO_INTERNO`.

### Devoluciones
- Se vinculan a una venta existente.
- Validan que las cantidades devueltas no superen las cantidades vendidas pendientes.
- Si el producto está en buen estado, vuelve al inventario disponible.
- Si está dañado, no se reincorpora al stock disponible.

### Ubicación en bodega
- Permite organizar los productos por zona, estante y repisa.
- Sincroniza la información entre Room y el backend.
- Registra las reubicaciones como movimientos de ajuste de inventario.

### Reposición
- Identifica productos bajo el stock mínimo o agotados.
- Calcula la cantidad sugerida mediante la fórmula:

`maxOf(0, (stockMinimo * 2) - cantidad)`

- Agrupa las solicitudes por proveedor.
- Permite generar un borrador de correo mediante `ACTION_SENDTO` y `mailto:`.
- No realiza el envío automático del correo.

---

## 6. Arquitectura y Tecnologías

### Aplicación Android

Ubicación: `./app/`

Tecnologías utilizadas:

- Kotlin.
- Jetpack Compose.
- Arquitectura MVVM.
- Room para persistencia local.
- Retrofit para comunicación HTTP.
- OkHttp para configuración de solicitudes.
- CameraX para acceso a la cámara.
- ML Kit para lectura de códigos.
- NotificationManager para notificaciones.
- Intents de Android para llamadas telefónicas y correo electrónico.

**Persistencia local (`data/local/`):**

La base de datos Room administra entidades como:

- `ProductoEntity`
- `SesionLocalEntity`
- `ProveedorEntity`
- `ClienteEntity`
- `UbicacionEntity`
- `MovimientoEntity`
- `VentaEntity`
- `IngresoEntity`
- `ConsumoInternoEntity`
- `DevolucionEntity`
- `OperacionPendienteEntity`

**Comunicación remota (`data/remote/`):**

La aplicación utiliza Retrofit para conectarse al backend Spring Boot y a la API externa NHTSA.

Direcciones de conexión:

- Backend desde el emulador Android: `http://10.0.2.2:8080/`
- API externa: `https://vpic.nhtsa.dot.gov/api/`

### Backend Spring Boot

Ubicación: `./backend/`

Tecnologías utilizadas:

- Java 17.
- Spring Boot 3.4.0.
- Spring Web.
- Spring Data JPA.
- Hibernate.
- H2 Database.
- Jakarta Bean Validation.
- BCrypt mediante `spring-security-crypto`.
- Gradle.
- JUnit 5 y Mockito para pruebas.

El backend expone servicios REST para la gestión de usuarios, autenticación, productos, proveedores, clientes, ubicaciones, ventas, ingresos, consumos internos, devoluciones, movimientos y reposición.

---

## 7. API Externa NHTSA

El sistema integra la API pública de la National Highway Traffic Safety Administration (NHTSA).

**URL base:**

`https://vpic.nhtsa.dot.gov/api/`

La integración se realiza mediante Retrofit, a través del servicio `NhtsaApiService.kt`.

| Método HTTP | Endpoint | Funcionalidad |
|---|---|---|
| GET | `/vehicles/DecodeVinValues/{vin}?format=json` | Decodifica un número VIN y obtiene información del vehículo. |
| GET | `/vehicles/GetModelsForMake/{make}?format=json` | Consulta los modelos disponibles para una marca determinada. |

**Ejemplos de consulta:**

```text
GET https://vpic.nhtsa.dot.gov/api/vehicles/DecodeVinValues/NUMEROVIN?format=json

GET https://vpic.nhtsa.dot.gov/api/vehicles/GetModelsForMake/Toyota?format=json
```

Documentación oficial: [NHTSA vPIC API](https://vpic.nhtsa.dot.gov/api/)

---

## 8. Microservicios Propios y Endpoints REST

El backend expone una API REST bajo la dirección:

`http://localhost:8080`

Los endpoints se encuentran organizados en controladores y servicios de Spring Boot.

### 8.1. Autenticación y perfil – `/api/auth`

| Método | Endpoint | Funcionalidad |
|---|---|---|
| POST | `/api/auth/login` | Iniciar sesión. |
| POST | `/api/auth/registro` | Registrar un cliente. |
| POST | `/api/auth/recuperar-password` | Recuperar o restablecer contraseña. |
| POST | `/api/auth/logout` | Cerrar sesión. |
| GET | `/api/auth/perfil` | Consultar el perfil del usuario autenticado. |
| PUT | `/api/auth/perfil` | Actualizar los datos del perfil. |
| PUT | `/api/auth/cambiar-password` | Cambiar contraseña. |

### 8.2. Administración – `/api/admin`

| Método | Endpoint | Funcionalidad |
|---|---|---|
| GET | `/api/admin/usuarios` | Listar usuarios. |
| POST | `/api/admin/usuarios` | Crear usuarios desde administración. |
| PUT | `/api/admin/usuarios/{id}/rol-permisos` | Actualizar roles y permisos. |
| PUT | `/api/admin/usuarios/{id}/estado` | Activar o desactivar usuarios. |
| GET | `/api/admin/roles-permisos` | Consultar catálogo de roles y permisos. |
| GET | `/api/admin/configuracion` | Consultar configuración del sistema. |
| PUT | `/api/admin/configuracion/{clave}` | Actualizar una configuración. |

### 8.3. Productos – `/api/productos`

| Método | Endpoint | Funcionalidad |
|---|---|---|
| GET | `/api/productos` | Listar productos. |
| GET | `/api/productos/{codigo}` | Consultar un producto por código. |
| POST | `/api/productos` | Registrar un producto. |
| PUT | `/api/productos/{codigo}` | Actualizar un producto. |
| DELETE | `/api/productos/{codigo}` | Eliminar un producto. |
| GET | `/api/productos/buscar?query={texto}` | Buscar productos. |
| GET | `/api/productos/bajo-stock` | Consultar productos con stock bajo. |

El listado permite filtros opcionales por categoría y proveedor.

### 8.4. Proveedores – `/api/proveedores`

| Método | Endpoint | Funcionalidad |
|---|---|---|
| GET | `/api/proveedores` | Listar proveedores. |
| GET | `/api/proveedores/{codigo}` | Consultar un proveedor. |
| POST | `/api/proveedores` | Registrar un proveedor. |
| PUT | `/api/proveedores/{codigo}` | Actualizar un proveedor. |
| GET | `/api/proveedores/{codigo}/productos` | Consultar productos asociados. |
| POST | `/api/proveedores/{codigo}/productos/{productoCodigo}` | Asociar un producto a un proveedor. |

El listado admite el parámetro opcional `soloActivos`.

### 8.5. Clientes – `/api/clientes`

| Método | Endpoint | Funcionalidad |
|---|---|---|
| GET | `/api/clientes` | Listar clientes. |
| GET | `/api/clientes/{id}` | Consultar un cliente. |
| POST | `/api/clientes` | Registrar un cliente. |
| PUT | `/api/clientes/{id}` | Actualizar un cliente. |
| GET | `/api/clientes/{id}/ventas` | Consultar las ventas de un cliente. |

El listado admite el parámetro opcional `query` para búsqueda.

### 8.6.

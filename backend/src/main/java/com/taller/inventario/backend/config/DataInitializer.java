package com.taller.inventario.backend.config;

import com.taller.inventario.backend.model.entity.*;
import com.taller.inventario.backend.model.enums.RolUsuario;
import com.taller.inventario.backend.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner initDatabase(ProductoRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                List<Producto> productosIniciales = List.of(
                        new Producto(
                                "LUB-CAST-5W30",
                                "Aceite Sintético Castrol EDGE 5W-30",
                                "Castrol",
                                "Aceites y Lubricantes",
                                "Bidón 4L",
                                14,
                                5,
                                28990.0,
                                39990.0,
                                "Sector A - Lubricantes",
                                "Estante 01",
                                "Nivel 2",
                                "Castrol Chile Oficial",
                                "DISPONIBLE"
                        ),
                        new Producto(
                                "FIL-MANN-W712",
                                "Filtro de Aceite Blindado W712/22",
                                "Mann Filter",
                                "Filtros",
                                "Unidad",
                                3,
                                6,
                                4990.0,
                                8990.0,
                                "Sector B - Filtración",
                                "Estante 03",
                                "Nivel 1",
                                "Distribuidora Automotriz Sur",
                                "BAJO_STOCK"
                        ),
                        new Producto(
                                "FRE-BOSCH-DOT4",
                                "Líquido de Frenos DOT 4 Racing 500ml",
                                "Bosch",
                                "Frenos",
                                "Unidad",
                                8,
                                4,
                                6500.0,
                                10500.0,
                                "Sector C - Frenos",
                                "Estante 02",
                                "Nivel 3",
                                "Bosch Car Service Central",
                                "DISPONIBLE"
                        ),
                        new Producto(
                                "BUJ-DENSO-IK20",
                                "Bujías de Encendido Iridium Power IK20",
                                "Denso",
                                "Encendido",
                                "Juego 4 Unid",
                                0,
                                3,
                                18990.0,
                                27990.0,
                                "Sector D - Eléctrico",
                                "Estante 01",
                                "Nivel 4",
                                "Repuestos Puente Alto SpA",
                                "AGOTADO"
                        ),
                        new Producto(
                                "FRE-BREM-P060",
                                "Pastillas de Freno Cerámicas Delanteras Brembo",
                                "Brembo",
                                "Frenos",
                                "Kit",
                                5,
                                2,
                                34990.0,
                                49990.0,
                                "Sector C - Frenos",
                                "Estante 02",
                                "Nivel 1",
                                "Importadora Frenos Premium",
                                "DISPONIBLE"
                        )
                );
                repository.saveAll(productosIniciales);
            }
        };
    }

    @Bean
    public CommandLineRunner initUsuariosYCatalogos(
            UsuarioRepository usuarioRepository,
            ProveedorRepository proveedorRepository,
            ClienteRepository clienteRepository,
            UbicacionBodegaRepository ubicacionRepository,
            ConfiguracionSistemaRepository configRepository) {
        return args -> {
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

            if (usuarioRepository.count() == 0) {
                usuarioRepository.saveAll(List.of(
                        new Usuario("admin@taller.cl", "Administrador Taller", "+56911111111",
                                encoder.encode("Admin123!"), RolUsuario.ADMINISTRADOR, true),
                        new Usuario("bodega@taller.cl", "Encargado de Bodega", "+56922222222",
                                encoder.encode("Bodega123!"), RolUsuario.ENCARGADO_DE_BODEGA, true),
                        new Usuario("vendedor@taller.cl", "Vendedor Mostrador", "+56933333333",
                                encoder.encode("Vendedor123!"), RolUsuario.VENDEDOR, true),
                        new Usuario("cliente@taller.cl", "Cliente Taller", "+56944444444",
                                encoder.encode("Cliente123!"), RolUsuario.CLIENTE, true)
                ));
            } else {
                usuarioRepository.findByCorreoIgnoreCase("cliente@taller.cl").ifPresent(cli -> {
                    if (!cli.tienePermiso(com.taller.inventario.backend.model.enums.Permiso.VENTAS_CREAR)) {
                        cli.setPermisos(RolUsuario.CLIENTE.getPermisosPorDefectoCsv());
                        usuarioRepository.save(cli);
                    }
                });
            }

            if (proveedorRepository.count() == 0) {
                proveedorRepository.saveAll(List.of(
                        new Proveedor("PROV-CASTROL", "Castrol Chile Oficial", "pedidos@castrolchile.cl", "+56223334444", "Aceites y Lubricantes", true),
                        new Proveedor("PROV-SUR", "Distribuidora Automotriz Sur", "ventas@distsur.cl", "+56224445555", "Filtros, Encendido", true),
                        new Proveedor("PROV-BOSCH", "Bosch Car Service Central", "bodega@boschcentral.cl", "+56225556666", "Frenos, Encendido", true),
                        new Proveedor("PROV-PA", "Repuestos Puente Alto SpA", "contacto@repuestospuentealto.cl", "+56987654321", "Encendido, Suspensión y Dirección", true),
                        new Proveedor("PROV-FRENOS", "Importadora Frenos Premium", "compras@frenospremium.cl", "+56227778888", "Frenos", true)
                ));
            }

            if (clienteRepository.count() == 0) {
                clienteRepository.saveAll(List.of(
                        new Cliente("15.432.111-K", "Carlos Mendoza", "cmendoza@correo.cl", "+56955551111", "Av. Concha y Toro 1250, Puente Alto"),
                        new Cliente("18.765.432-1", "María José Soto", "mjsoto@correo.cl", "+56966662222", "Ejército Libertador 840, Puente Alto")
                ));
            }

            if (ubicacionRepository.count() == 0) {
                ubicacionRepository.saveAll(List.of(
                        new UbicacionBodega("ZA-E01-N2", "Sector A - Lubricantes", "Estante 01", "Nivel 2", "Lubricantes sintéticos y minerales", true),
                        new UbicacionBodega("ZB-E03-N1", "Sector B - Filtración", "Estante 03", "Nivel 1", "Filtros de aceite y aire", true),
                        new UbicacionBodega("ZC-E02-N3", "Sector C - Frenos", "Estante 02", "Nivel 3", "Líquidos y componentes hidráulicos", true),
                        new UbicacionBodega("ZD-E01-N4", "Sector D - Eléctrico", "Estante 01", "Nivel 4", "Bujías, sensores y bobinas", true)
                ));
            }

            if (configRepository.count() == 0) {
                configRepository.saveAll(List.of(
                        new ConfiguracionSistema("NOMBRE_TALLER", "Taller Mecánico Puente Alto", "Nombre comercial mostrado en boletas y app"),
                        new ConfiguracionSistema("FACTOR_REPOSICION", "2", "Multiplicador del stock mínimo para sugerencia de compra"),
                        new ConfiguracionSistema("PERMITIR_VENTA_MOSTRADOR", "true", "Permite ventas rápidas sin cliente registrado")
                ));
            }
        };
    }
}

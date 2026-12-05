-- ============================================================================
-- Intranet Agroindustrial - Cacao Premium del Perú S.A.C.
-- Script SQL completo: estructura relacional (12 tablas) + datos de prueba
-- Motor: MySQL 8.0+ / MySQL 9.7 (InnoDB, utf8mb4)
-- Nota: Script no destructivo (no ejecuta DROP DATABASE ni DROP TABLE).
-- Contraseñas cifradas con BCryptPasswordEncoder (Spring Security):
--   admin      -> admin123   (ADMIN)
--   gerente    -> gerente123 (GERENTE)
--   jefeplanta -> jefe123    (JEFE_PLANTA)
--   acopiador  -> acopio123  (ACOPIADOR)
--   vendedor   -> ventas123  (VENDEDOR)
--   calidad    -> calidad123 (SUPERVISOR_CALIDAD)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS cacao_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE cacao_db;

SET NAMES utf8mb4;

-- ============================================================================
-- 1. ESTRUCTURA DE TABLAS (ORDENADA POR DEPENDENCIAS REFERENCIALES)
-- ============================================================================

CREATE TABLE IF NOT EXISTS usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(255) NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    rol ENUM('ACOPIADOR','ADMIN','GERENTE','JEFE_PLANTA','SUPERVISOR_CALIDAD','VENDEDOR') NOT NULL,
    activo BIT(1) NOT NULL DEFAULT b'1',
    fecha_creacion DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_usuarios_username (username),
    UNIQUE KEY uk_usuarios_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS areas_planta (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(255) NULL,
    responsable VARCHAR(100) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_areas_planta_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS proveedores (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre_completo VARCHAR(150) NOT NULL,
    dni_ruc VARCHAR(20) NOT NULL,
    comunidad_sector VARCHAR(100) NOT NULL,
    parcela_origen VARCHAR(150) NULL,
    codigo_contrato_comunal VARCHAR(50) NULL,
    telefono VARCHAR(30) NULL,
    hectareas DOUBLE NULL,
    activo BIT(1) NOT NULL DEFAULT b'1',
    fecha_registro DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_proveedores_dni_ruc (dni_ruc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS clientes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre_empresa VARCHAR(150) NOT NULL,
    pais_destino VARCHAR(100) NOT NULL,
    persona_contacto VARCHAR(100) NULL,
    email VARCHAR(100) NOT NULL,
    telefono VARCHAR(30) NULL,
    direccion_fiscal VARCHAR(255) NULL,
    activo BIT(1) NOT NULL DEFAULT b'1',
    fecha_registro DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_clientes_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS cajones_fermentacion (
    id BIGINT NOT NULL AUTO_INCREMENT,
    codigo_cajon VARCHAR(30) NOT NULL,
    capacidad_kg DOUBLE NOT NULL,
    tipo_madera VARCHAR(60) NULL,
    estado ENUM('DISPONIBLE','EN_FERMENTACION','EN_USO','MANTENIMIENTO') NOT NULL DEFAULT 'DISPONIBLE',
    PRIMARY KEY (id),
    UNIQUE KEY uk_cajones_codigo (codigo_cajon)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS lotes_cacao (
    id BIGINT NOT NULL AUTO_INCREMENT,
    codigo_lote VARCHAR(50) NOT NULL,
    fecha_cosecha DATE NOT NULL,
    fecha_recepcion DATE NOT NULL,
    proveedor_id BIGINT NOT NULL,
    cajon_id BIGINT NULL,
    variedad VARCHAR(50) NOT NULL,
    peso_baba_kg DOUBLE NOT NULL,
    estado ENUM('EN_ALMACEN_GRANOS','EN_FERMENTACION','EN_PROCESAMIENTO','EN_SECADO','FERMENTADO','FINALIZADO','RECEPCIONADO','SECADO_COMPLETO') NOT NULL DEFAULT 'RECEPCIONADO',
    observaciones VARCHAR(255) NULL,
    fecha_creacion DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_lotes_codigo (codigo_lote),
    KEY idx_lotes_proveedor (proveedor_id),
    KEY idx_lotes_cajon (cajon_id),
    CONSTRAINT fk_lotes_proveedor FOREIGN KEY (proveedor_id) REFERENCES proveedores (id),
    CONSTRAINT fk_lotes_cajon FOREIGN KEY (cajon_id) REFERENCES cajones_fermentacion (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS monitoreo_fermentacion (
    id BIGINT NOT NULL AUTO_INCREMENT,
    lote_id BIGINT NOT NULL,
    dia_numero INT NOT NULL,
    fecha_registro DATE NOT NULL,
    temperatura_celsius DOUBLE NOT NULL,
    volteo_realizado BIT(1) NOT NULL DEFAULT b'0',
    alerta_temperatura BIT(1) NOT NULL DEFAULT b'0',
    observaciones VARCHAR(255) NULL,
    fecha_hora_creacion DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_monitoreo_lote_dia (lote_id, dia_numero),
    KEY idx_monitoreo_lote (lote_id),
    CONSTRAINT fk_monitoreo_lote FOREIGN KEY (lote_id) REFERENCES lotes_cacao (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS control_secado (
    id BIGINT NOT NULL AUTO_INCREMENT,
    lote_id BIGINT NOT NULL,
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE NULL,
    humedad_porcentaje DOUBLE NOT NULL,
    peso_seco_kg DOUBLE NOT NULL,
    dias_secado INT NULL,
    humedad_optima_alcanzada BIT(1) NOT NULL DEFAULT b'0',
    observaciones VARCHAR(255) NULL,
    fecha_registro DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_secado_lote (lote_id),
    CONSTRAINT fk_secado_lote FOREIGN KEY (lote_id) REFERENCES lotes_cacao (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pesajes_seccion_granos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    lote_id BIGINT NOT NULL,
    fecha_pesaje DATE NOT NULL,
    peso_granos_kg DOUBLE NOT NULL,
    peso_toneladas DOUBLE NOT NULL,
    sacos60kg INT NOT NULL,
    calidad_grado VARCHAR(50) NULL,
    stock_disponible_kg DOUBLE NOT NULL,
    observaciones VARCHAR(255) NULL,
    fecha_registro DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_pesaje_granos_lote (lote_id),
    CONSTRAINT fk_pesaje_granos_lote FOREIGN KEY (lote_id) REFERENCES lotes_cacao (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pesajes_seccion_polvo (
    id BIGINT NOT NULL AUTO_INCREMENT,
    lote_origen_id BIGINT NOT NULL,
    fecha_procesamiento DATE NOT NULL,
    peso_materia_prima_kg DOUBLE NOT NULL,
    peso_polvo_cacao_kg DOUBLE NOT NULL,
    peso_manteca_cacao_kg DOUBLE NOT NULL,
    peso_cascarilla_merma_kg DOUBLE NOT NULL,
    stock_disponible_polvo_kg DOUBLE NOT NULL,
    observaciones VARCHAR(255) NULL,
    fecha_registro DATETIME(6) NULL,
    PRIMARY KEY (id),
    KEY idx_pesaje_polvo_lote (lote_origen_id),
    CONSTRAINT fk_pesaje_polvo_lote FOREIGN KEY (lote_origen_id) REFERENCES lotes_cacao (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pedidos_ventas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    numero_pedido VARCHAR(50) NOT NULL,
    cliente_id BIGINT NOT NULL,
    fecha_pedido DATE NOT NULL,
    seccion_producto ENUM('SECCION_1_GRANOS','SECCION_2_POLVO') NOT NULL,
    cantidad_kg DOUBLE NOT NULL,
    precio_unitario_usd DOUBLE NOT NULL,
    total_usd DOUBLE NOT NULL,
    estado_pedido ENUM('CANCELADO','CONFIRMADO','DESPACHADO','EN_PREPARACION','PENDIENTE') NOT NULL DEFAULT 'PENDIENTE',
    destino_final VARCHAR(255) NULL,
    notas VARCHAR(255) NULL,
    fecha_creacion DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_pedidos_numero (numero_pedido),
    KEY idx_pedidos_cliente (cliente_id),
    CONSTRAINT fk_pedidos_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS packing_lists (
    id BIGINT NOT NULL AUTO_INCREMENT,
    codigo_packing_list VARCHAR(50) NOT NULL,
    pedido_id BIGINT NOT NULL,
    fecha_despacho DATE NOT NULL,
    puerto_origen VARCHAR(100) NOT NULL,
    puerto_destino VARCHAR(100) NOT NULL,
    naviera_buque VARCHAR(100) NULL,
    numero_contenedor VARCHAR(50) NULL,
    precinto_aduanero VARCHAR(50) NULL,
    total_sacos_yute INT NOT NULL,
    peso_neto_kg DOUBLE NOT NULL,
    peso_bruto_kg DOUBLE NOT NULL,
    observaciones VARCHAR(255) NULL,
    fecha_registro DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_packing_codigo (codigo_packing_list),
    UNIQUE KEY uk_packing_pedido (pedido_id),
    CONSTRAINT fk_packing_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos_ventas (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 2. REGISTROS DE PRUEBA COHERENTES (RESPETANDO ORDEN DE CLAVES FORÁNEAS)
-- ============================================================================

-- 2.1 Usuarios (6 roles con contraseñas cifradas en BCrypt)
INSERT IGNORE INTO usuarios (id, username, password, nombre, apellido, email, rol, activo, fecha_creacion) VALUES
(1, 'admin',      '$2a$10$p9OU78w0qmZq3igD5H376eW093Y2hJA14HmNYdRmOOAFzycx6FiNe', 'Marco Antonio', 'Zúñiga',      'admin@cacaopremium.pe',   'ADMIN',              b'1', NOW()),
(2, 'gerente',    '$2a$10$Ln6jG/v1V8OcSR5AGHN/6OtkEWYmuRHbWrAw/wd2aEwcE/AbRaKpW', 'Edward',        'Marticorena', 'gerente@cacaopremium.pe', 'GERENTE',            b'1', NOW()),
(3, 'jefeplanta', '$2a$10$Z4Dghq6noJGono3WxFFqMeS.errtVTZZ2CieHJF/HqJynk4.k.Ggu', 'Fabian',        'Morocho',     'planta@cacaopremium.pe',  'JEFE_PLANTA',        b'1', NOW()),
(4, 'acopiador',  '$2a$10$FUCqWz5Vty00Dw4TKGm/Ru.vx1TRT8RK7LhDkAY47GZ3bzc9QbBeO', 'Erickson',      'Ramírez',     'acopio@cacaopremium.pe',  'ACOPIADOR',          b'1', NOW()),
(5, 'vendedor',   '$2a$10$qroDLmKlJC7wKmlTaFJxqO6JYn5fzpZBcgnoSx8DdE7pqvKU123Ey', 'Fernando',      'Rivadeneira', 'ventas@cacaopremium.pe',  'VENDEDOR',           b'1', NOW()),
(6, 'calidad',    '$2a$10$PWbcSarlzzuGF2OtM/BQlu0kM4JdhgjRkOFJRqwroNe6SKbagsp/e', 'Carlos',        'Paredes',     'calidad@cacaopremium.pe', 'SUPERVISOR_CALIDAD', b'1', NOW());

-- 2.2 Áreas de Planta
INSERT IGNORE INTO areas_planta (id, nombre, descripcion, responsable) VALUES
(1, 'Acopio y Recepción',               'Recepción y pesaje de cacao en baba de agricultores',                          'Erickson Ramírez'),
(2, 'Cajones de Fermentación',          'Etapa bioquímica crítica en cajones de madera (4-6 días)',                     'Fabian Morocho'),
(3, 'Patio de Secadores Solares',       'Reducción de humedad hasta el 7%',                                             'Carlos Paredes'),
(4, 'Almacén de Granos (Sección 1)',    'Almacén y pesaje de granos secos en sacos de 60 kg',                           'Fabian Morocho'),
(5, 'Molienda y Derivados (Sección 2)', 'Tostado, prensado y pulverización para polvo de cacao',                        'Fabian Morocho'),
(6, 'Logística y Despacho Marítimo',    'Consolidación de contenedores y Packing List para exportación',                'Fernando Rivadeneira');

-- 2.3 Proveedores / Agricultores Asociados y Contratos Comunales
INSERT IGNORE INTO proveedores (id, nombre_completo, dni_ruc, comunidad_sector, parcela_origen, codigo_contrato_comunal, telefono, hectareas, activo, fecha_registro) VALUES
(1, 'Carlos Huamán Tanchiva',               '45879632',    'Sector Juanjuí - Mariscal Cáceres',  'Parcela El Edén',          'CONTR-COM-01', '942112233',  8.5, b'1', NOW()),
(2, 'Asociación de Productores de Tocache', '20548796321', 'Comunidad Santa Lucía - Tocache',    'Parcelas Valle del Sol',   'CONTR-COM-02', '942556677', 25.0, b'1', NOW()),
(3, 'Rosa Melina Delgado Salas',            '41258963',    'Sector Huicungo - San Martín',       'Fundo La Esperanza',       'CONTR-COM-03', '942998811', 12.0, b'1', NOW());

-- 2.4 Clientes Internacionales
INSERT IGNORE INTO clientes (id, nombre_empresa, pais_destino, persona_contacto, email, telefono, direccion_fiscal, activo, fecha_registro) VALUES
(1, 'Schoko Import GmbH',           'Alemania',       'Hans Weber',    'contact@schoko-import.de',     '+49 40 1234567',  'Hafenstrasse 45, Hamburgo',          b'1', NOW()),
(2, 'Pacific Cacao Traders LLC',    'Estados Unidos', 'Sarah Miller',  'orders@pacificcacao.com',      '+1 415 555 0199', '789 Market St, San Francisco, CA',   b'1', NOW()),
(3, 'Swiss Artisan Chocolatiers AG','Suiza',          'Laurent Blanc', 'achats@swissartisanchoc.ch',   '+41 22 888 4400', 'Rue du Rhône 12, Ginebra',           b'1', NOW());

-- 2.5 Cajones de Fermentación
INSERT IGNORE INTO cajones_fermentacion (id, codigo_cajon, capacidad_kg, tipo_madera, estado) VALUES
(1, 'CAJ-01', 3000.0, 'Laurel',   'DISPONIBLE'),
(2, 'CAJ-02', 2500.0, 'Tornillo', 'DISPONIBLE'),
(3, 'CAJ-03', 2000.0, 'Cedro',    'EN_FERMENTACION');

-- 2.6 Lotes de Cacao (Cosecha y Recepción)
INSERT IGNORE INTO lotes_cacao (id, codigo_lote, fecha_cosecha, fecha_recepcion, proveedor_id, cajon_id, variedad, peso_baba_kg, estado, observaciones, fecha_creacion) VALUES
(1, 'LOTE-2026-001', DATE_SUB(CURDATE(), INTERVAL 15 DAY), DATE_SUB(CURDATE(), INTERVAL 15 DAY), 1, 1, 'Cacao Criollo Fino de Aroma', 2500.0, 'EN_ALMACEN_GRANOS', 'Cacao de excelente fermentación y aroma frutal', NOW()),
(2, 'LOTE-2026-002', DATE_SUB(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 12 DAY), 2, 2, 'Trinitario',                  2000.0, 'EN_PROCESAMIENTO',  'Destinado parcialmente a molienda de polvo',     NOW()),
(3, 'LOTE-2026-003', DATE_SUB(CURDATE(), INTERVAL 2 DAY),  DATE_SUB(CURDATE(), INTERVAL 2 DAY),  3, 3, 'Cacao Criollo Fino de Aroma', 1800.0, 'EN_FERMENTACION',   'Lote activo en cajón CAJ-03',                    NOW());

-- 2.7 Monitoreo de Fermentación (12 registros diarios)
INSERT IGNORE INTO monitoreo_fermentacion (id, lote_id, dia_numero, fecha_registro, temperatura_celsius, volteo_realizado, alerta_temperatura, observaciones, fecha_hora_creacion) VALUES
(1,  1, 1, DATE_SUB(CURDATE(), INTERVAL 15 DAY), 35.0, b'0', b'1', 'Inicio de fermentación en cajón CAJ-01',       NOW()),
(2,  1, 2, DATE_SUB(CURDATE(), INTERVAL 14 DAY), 42.0, b'1', b'1', 'Primer volteo realizado',                      NOW()),
(3,  1, 3, DATE_SUB(CURDATE(), INTERVAL 13 DAY), 47.5, b'1', b'0', 'Temperatura óptima alcanzada (47.5 °C)',       NOW()),
(4,  1, 4, DATE_SUB(CURDATE(), INTERVAL 12 DAY), 48.0, b'1', b'0', 'Tercer volteo. Fase acética controlada',       NOW()),
(5,  1, 5, DATE_SUB(CURDATE(), INTERVAL 11 DAY), 46.5, b'0', b'0', 'Descenso gradual de temperatura',              NOW()),
(6,  1, 6, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 45.0, b'0', b'0', 'Fermentación completada con éxito',            NOW()),
(7,  2, 1, DATE_SUB(CURDATE(), INTERVAL 12 DAY), 36.0, b'0', b'1', 'Recepción en cajón CAJ-02',                    NOW()),
(8,  2, 2, DATE_SUB(CURDATE(), INTERVAL 11 DAY), 43.0, b'1', b'1', 'Volteo',                                       NOW()),
(9,  2, 3, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 47.0, b'1', b'0', 'Fase acética',                                 NOW()),
(10, 2, 4, DATE_SUB(CURDATE(), INTERVAL 9 DAY),  48.5, b'1', b'0', 'Pico de temperatura',                          NOW()),
(11, 3, 1, DATE_SUB(CURDATE(), INTERVAL 2 DAY),  37.0, b'0', b'1', 'Primer día en fermentador',                    NOW()),
(12, 3, 2, DATE_SUB(CURDATE(), INTERVAL 1 DAY),  46.0, b'1', b'0', 'Segundo día volteo ok',                        NOW());

-- 2.8 Control de Secado
INSERT IGNORE INTO control_secado (id, lote_id, fecha_inicio, fecha_fin, humedad_porcentaje, peso_seco_kg, dias_secado, humedad_optima_alcanzada, observaciones, fecha_registro) VALUES
(1, 1, DATE_SUB(CURDATE(), INTERVAL 9 DAY), DATE_SUB(CURDATE(), INTERVAL 4 DAY), 7.0, 1000.0, 5, b'1', 'Secado solar óptimo completado', NOW()),
(2, 2, DATE_SUB(CURDATE(), INTERVAL 8 DAY), DATE_SUB(CURDATE(), INTERVAL 3 DAY), 7.2,  800.0, 5, b'1', 'Secado finalizado',              NOW());

-- 2.9 Pesaje Sección 1 (Granos Secos) - Stock coherente con despacho (300 kg) y molienda (300 kg)
INSERT IGNORE INTO pesajes_seccion_granos (id, lote_id, fecha_pesaje, peso_granos_kg, peso_toneladas, sacos60kg, calidad_grado, stock_disponible_kg, observaciones, fecha_registro) VALUES
(1, 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY), 1000.0, 1.0, 16, 'Grado 1 (Exportación)', 700.0, 'Granos homogéneos listos para exportación', NOW()),
(2, 2, DATE_SUB(CURDATE(), INTERVAL 3 DAY),  800.0, 0.8, 13, 'Grado 1',               500.0, 'Materia prima para molienda y exportación', NOW());

-- 2.10 Pesaje Sección 2 (Molienda, Polvo y Derivados: 160 + 105 + 35 = 300 kg)
INSERT IGNORE INTO pesajes_seccion_polvo (id, lote_origen_id, fecha_procesamiento, peso_materia_prima_kg, peso_polvo_cacao_kg, peso_manteca_cacao_kg, peso_cascarilla_merma_kg, stock_disponible_polvo_kg, observaciones, fecha_registro) VALUES
(1, 2, DATE_SUB(CURDATE(), INTERVAL 2 DAY), 300.0, 160.0, 105.0, 35.0, 160.0, 'Molienda y prensado de polvo fino de cacao', NOW());

-- 2.11 Pedidos y Ventas Internacionales
INSERT IGNORE INTO pedidos_ventas (id, numero_pedido, cliente_id, fecha_pedido, seccion_producto, cantidad_kg, precio_unitario_usd, total_usd, estado_pedido, destino_final, notas, fecha_creacion) VALUES
(1, 'PED-2026-001', 1, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 'SECCION_1_GRANOS', 300.0, 8.50, 2550.00, 'DESPACHADO', 'Puerto de Hamburgo, Alemania', 'Cacao fino de aroma grado 1', NOW());

-- 2.12 Packing List Marítimo
INSERT IGNORE INTO packing_lists (id, codigo_packing_list, pedido_id, fecha_despacho, puerto_origen, puerto_destino, naviera_buque, numero_contenedor, precinto_aduanero, total_sacos_yute, peso_neto_kg, peso_bruto_kg, observaciones, fecha_registro) VALUES
(1, 'PKL-2026-001', 1, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'Puerto del Callao, Perú', 'Puerto de Hamburgo, Alemania', 'Hapag-Lloyd Express', 'HL-CONT-984512', 'PERU-ADUANA-7841', 5, 300.0, 310.0, '5 sacos de yute de 60 kg debidamente paletizados', NOW());

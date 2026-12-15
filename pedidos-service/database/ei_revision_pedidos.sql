-- ============================================================
-- EI DAEA 4622 - Migracion de revision de pedidos (MySQL 8)
-- Reproducible e idempotente: se puede ejecutar mas de una vez.
-- Requisito: el esquema pedidosdb y la tabla pedido ya existen
-- (pedidos-service o Hibernate la crean al iniciar).
-- ============================================================
USE pedidosdb;

-- 1) Columna pedido.revisado (FALSE por defecto) solo si no existe.
SET @existe_col := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'pedido' AND COLUMN_NAME = 'revisado');
SET @ddl := IF(@existe_col = 0,
    'ALTER TABLE pedido ADD COLUMN revisado BOOLEAN NOT NULL DEFAULT FALSE',
    'SELECT ''pedido.revisado ya existe'' AS info');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2) Tabla de trazabilidad: una sola revision por pedido (UNIQUE + FK).
CREATE TABLE IF NOT EXISTS pedido_revision (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    pedido_id      BIGINT       NOT NULL,
    observacion    VARCHAR(500) NOT NULL,
    fecha_revision DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_pedido_revision_pedido UNIQUE (pedido_id),
    CONSTRAINT fk_pedido_revision_pedido FOREIGN KEY (pedido_id) REFERENCES pedido (id)
) ENGINE = InnoDB;

-- 3) Permisos del usuario de pedidos-service (ajustar el host si no es localhost).
--    Descomentar solo si el usuario no tiene permisos sobre el esquema completo:
-- GRANT SELECT, INSERT, UPDATE ON pedidosdb.pedido TO 'spedidos_app'@'localhost';
-- GRANT SELECT, INSERT ON pedidosdb.pedido_revision TO 'spedidos_app'@'localhost';
-- FLUSH PRIVILEGES;

-- Datos controlados para pruebas manuales (opcional, NO usar datos reales):
-- INSERT INTO pedido (cliente, producto_codigo, producto_nombre, precio_unitario, cantidad, total, fecha)
-- VALUES ('Prueba EI pendiente', 'LAP-001', 'Laptop', 100.00, 1, 100.00, NOW());

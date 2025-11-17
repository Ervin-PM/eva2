-- scripts/unify_clientes.sql
-- Script seguro para unificar clientes por email (Postgres)
-- RECOMENDACIÓN: Hacer BACKUP antes de ejecutar.
-- Ejecutar en psql o desde tu herramienta de base de datos preferida.

BEGIN;

-- 1) Normalizar emails en una vista temporal (lowercase)
CREATE TEMP TABLE tmp_clientes AS
SELECT id, lower(email) AS email_lc
FROM cliente
WHERE email IS NOT NULL;

-- 2) Determinar el id canonical por email (mantener el id mínimo)
CREATE TEMP TABLE tmp_keep AS
SELECT email_lc, min(id) AS keep_id
FROM tmp_clientes
GROUP BY email_lc;

-- 3) Mapear ids a reemplazar
CREATE TEMP TABLE tmp_replace AS
SELECT c.id AS old_id, k.keep_id
FROM tmp_clientes c
JOIN tmp_keep k ON c.email_lc = k.email_lc
WHERE c.id <> k.keep_id;

-- 4) Reasignar reservas que apunten a clientes duplicados
UPDATE reserva r
SET cliente_id = t.keep_id
FROM tmp_replace t
WHERE r.cliente_id = t.old_id;

-- 5) Reasignar app_user references
UPDATE app_user u
SET cliente_id = t.keep_id
FROM tmp_replace t
WHERE u.cliente_id = t.old_id;

-- 6) Eliminar filas de cliente duplicadas
DELETE FROM cliente c
USING tmp_replace t
WHERE c.id = t.old_id;

-- 7) Opcional: index/constraint cleanup no necesario aquí

COMMIT;

-- Verificación sugerida:
-- SELECT * FROM cliente ORDER BY email;
-- SELECT cliente_id, count(*) FROM reserva GROUP BY cliente_id ORDER BY count DESC;

-- NOTA: Este script asume que la columna cliente_id en reserva y app_user permite la reasignación.
-- Si tienes FK con cascade restrict, ejecuta los pasos en transacción después de ajustar temporalmente las constraints o usa el DataSynchronizer en la app.

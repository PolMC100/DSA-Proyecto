-- =====================================================================
-- DSA-Proyecto · Esquema de la base de datos (iteración 2, issue #50)
-- Ejecutar como root UNA vez:   sudo mariadb < sql/schema.sql
-- Después la aplicación se conecta con el usuario "dsa" (nunca con root).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS dsa
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- Usuario propio de la aplicación, sin privilegios fuera de la BD dsa.
-- CAMBIA la contraseña antes de ejecutarlo en la máquina dsaN.upc.edu
-- y ponla también en src/main/resources/db.properties (que no se sube a git).
CREATE USER IF NOT EXISTS 'dsa'@'localhost' IDENTIFIED BY 'cambia_esta_contrasena';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX
  ON dsa.* TO 'dsa'@'localhost';
FLUSH PRIVILEGES;

USE dsa;

-- Tabla de usuarios registrados.
-- id: UUID generado en Java (36 caracteres). No usamos un entero autoincremental
--     porque el profesor avisó de que los ids correlativos (1, 2, 3...) son predecibles.
-- email: opcional (el registro de la app solo pide usuario y contraseña), pero único si se pone.
-- password: hash PBKDF2 con sal, nunca la contraseña en claro.
CREATE TABLE IF NOT EXISTS usuarios (
  id              VARCHAR(64)  NOT NULL,
  nombre          VARCHAR(100) NOT NULL,
  email           VARCHAR(150) NULL,
  password        VARCHAR(255) NOT NULL,
  fecha_registro  TIMESTAMP    NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_usuarios_email (email)
) ENGINE = InnoDB;

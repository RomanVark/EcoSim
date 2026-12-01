-- Ejecutar con psql como administrador, una sola vez.
-- El comando \password solicita la contraseña sin escribirla en el archivo.
CREATE ROLE ecosim_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
\password ecosim_app
CREATE DATABASE ecosim OWNER ecosim_app;
\connect ecosim
REVOKE CREATE ON SCHEMA public FROM PUBLIC;

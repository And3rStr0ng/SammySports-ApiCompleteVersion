-- =====================================================================
-- V2__admin_inicial.sql — cuenta de administrador BLOQUEADA
-- El hash '!' no es un BCrypt valido: nadie puede iniciar sesion con esta
-- cuenta hasta que el backend, al arrancar, le ponga la contraseña real
-- (variable de entorno SAMMY_ADMIN_PASSWORD) con:
--   UPDATE usuario SET PasswordHash = ? WHERE Correo = ? AND PasswordHash = '!'
-- Asi no queda ninguna contraseña conocida dentro del repositorio.
-- =====================================================================
INSERT INTO usuario (NombreCompleto, Correo, PasswordHash, Rol, Estado)
VALUES ('Administrador', 'admin@sammysports.com', '!', 'ADMIN', 'ACTIVO');

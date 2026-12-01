-- Ejecutar conectado a ecosim después de iniciar la aplicación por primera vez.
-- No conserva datos de prueba. Si una restricción falta, genera un error.
BEGIN;
INSERT INTO simulation(owner_username,model_code,model_version,profile,label,inputs,outputs)
VALUES ('integrity_test','water',1,'INDIVIDUAL','prueba','{"area":70}','{"liters":8400}');
DO $$
BEGIN
  BEGIN
    INSERT INTO simulation(owner_username,model_code,model_version,profile,label,inputs,outputs)
    VALUES ('integrity_test','water',1,'INVALID','prueba','{"area":70}','{"liters":8400}');
    RAISE EXCEPTION 'ERROR: perfil inválido aceptado';
  EXCEPTION WHEN check_violation THEN RAISE NOTICE 'OK: perfil rechazado';
  END;
  BEGIN
    INSERT INTO simulation(owner_username,model_code,model_version,profile,label,inputs,outputs)
    VALUES ('integrity_test','inexistente',1,'INDIVIDUAL','prueba','{"area":70}','{"liters":8400}');
    RAISE EXCEPTION 'ERROR: modelo inexistente aceptado';
  EXCEPTION WHEN foreign_key_violation THEN RAISE NOTICE 'OK: clave foránea';
  END;
  BEGIN
    INSERT INTO simulation(owner_username,model_code,model_version,profile,label,inputs,outputs)
    VALUES ('integrity_test','water',1,'INDIVIDUAL','prueba','[]','{}');
    RAISE EXCEPTION 'ERROR: JSON inválido aceptado';
  EXCEPTION WHEN check_violation THEN RAISE NOTICE 'OK: forma JSON';
  END;
  BEGIN
    DELETE FROM simulator_model WHERE code='water' AND version=1;
    RAISE EXCEPTION 'ERROR: eliminación de modelo referenciado';
  EXCEPTION WHEN foreign_key_violation THEN RAISE NOTICE 'OK: borrado restringido';
  END;
END $$;
ROLLBACK;

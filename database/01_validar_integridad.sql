-- Ejecutar conectado a ecosim después de iniciar la aplicación por primera vez.
-- No conserva datos de prueba. Si una restricción falta, genera un error.
BEGIN;
INSERT INTO app_user(username) VALUES ('integrity_test') ON CONFLICT DO NOTHING;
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
  BEGIN
    INSERT INTO simulation(owner_username,model_code,model_version,profile,label,inputs,outputs)
    VALUES ('missing_integrity_user','water',1,'INDIVIDUAL','prueba','{"area":70}','{"liters":8400}');
    RAISE EXCEPTION 'ERROR: propietario inexistente';
  EXCEPTION WHEN foreign_key_violation THEN RAISE NOTICE 'OK: propietario obligatorio';
  END;
END $;
DO $
DECLARE org_id bigint;
BEGIN
  INSERT INTO organization(name,profile) VALUES ('Prueba de integridad','INSTITUTION') RETURNING id INTO org_id;
  BEGIN
    INSERT INTO simulation(owner_username,model_code,model_version,profile,label,inputs,outputs,organization_id)
    VALUES ('integrity_test','water',1,'INSTITUTION','prueba','{"area":70}','{"liters":8400}',org_id);
    RAISE EXCEPTION 'ERROR: se aceptó usuario sin membresía';
  EXCEPTION WHEN foreign_key_violation THEN RAISE NOTICE 'OK: membresía obligatoria';
  END;
  INSERT INTO organization_member(organization_id,username,role) VALUES (org_id,'integrity_test','OWNER');
  BEGIN
    INSERT INTO simulation(owner_username,model_code,model_version,profile,label,inputs,outputs,organization_id)
    VALUES ('integrity_test','water',1,'COMPANY','prueba','{"area":70}','{"liters":8400}',org_id);
    RAISE EXCEPTION 'ERROR: perfil de organización inconsistente';
  EXCEPTION WHEN foreign_key_violation THEN RAISE NOTICE 'OK: perfil de organización';
  END;
END $;
ROLLBACK;

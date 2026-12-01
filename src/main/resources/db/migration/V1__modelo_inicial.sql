-- Flyway aplica esta migración automáticamente en una base vacía.
CREATE TABLE simulator_model (
    code varchar(30) NOT NULL,
    version integer NOT NULL CHECK (version > 0),
    name varchar(100) NOT NULL CHECK (length(trim(name)) > 0),
    PRIMARY KEY (code, version)
);
CREATE TABLE simulation (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_username varchar(100) NOT NULL CHECK (length(trim(owner_username)) > 0),
    model_code varchar(30) NOT NULL,
    model_version integer NOT NULL,
    profile varchar(20) NOT NULL CHECK (profile IN ('INDIVIDUAL','INSTITUTION','COMPANY')),
    label varchar(120) NOT NULL CHECK (length(trim(label)) > 0),
    inputs jsonb NOT NULL CHECK (jsonb_typeof(inputs) = 'object' AND inputs <> '{}'::jsonb),
    outputs jsonb NOT NULL CHECK (jsonb_typeof(outputs) = 'object' AND outputs <> '{}'::jsonb),
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_simulation_model FOREIGN KEY (model_code, model_version)
       REFERENCES simulator_model(code, version) ON DELETE RESTRICT ON UPDATE RESTRICT
);
CREATE INDEX ix_simulation_owner_created ON simulation(owner_username, created_at DESC, id DESC);
-- Los JSON son instantáneas de entradas/resultados de un modelo versionado.
-- La API valida variables, rangos y calcula resultados; nunca acepta resultados del cliente.

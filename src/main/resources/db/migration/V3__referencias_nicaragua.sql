CREATE TABLE reference_parameter (
    code varchar(40) NOT NULL,
    version integer NOT NULL CHECK (version > 0),
    label varchar(160) NOT NULL CHECK (length(trim(label)) > 0),
    value numeric(18,8) NOT NULL CHECK (value >= 0),
    unit varchar(50) NOT NULL,
    source varchar(300) NOT NULL,
    period varchar(80) NOT NULL,
    limitation text NOT NULL,
    PRIMARY KEY (code, version)
);
INSERT INTO reference_parameter VALUES
('electric_home',1,'Electricidad residencial T-0',8.3895,'C$/kWh','INE, pliego DISNORTE-DISSUR','abril 2026','Referencia lineal del bloque 151–500 kWh; verificar factura, subsidios y cargos.'),
('electric_company',1,'Electricidad comercial T-1',8.7228,'C$/kWh','INE, pliego DISNORTE-DISSUR','abril 2026','Referencia para consumo superior a 150 kWh; verificar contrato.'),
('electric_institution',1,'Electricidad general mayor T-2',6.5386,'C$/kWh','INE, pliego DISNORTE-DISSUR','abril 2026','Componente de energía; no incluye demanda máxima.'),
('water_home',1,'Agua residencial promedio',10.60,'C$/m³','BCN, Anuario de estadísticas macroeconómicas, cuadro II-12; ENACAL','2024','Promedio histórico, no tarifa universal vigente.'),
('water_company',1,'Agua comercial promedio',26,'C$/m³','BCN, Anuario de estadísticas macroeconómicas, cuadro II-12; ENACAL','2024','Promedio histórico, no tarifa universal vigente.'),
('gasoline_price',1,'Gasolina regular en Managua',47.82,'C$/L','INE, monitoreo de combustibles en Managua','16/11/2026','Precio de referencia fechado; puede cambiar.'),
('grid_factor',1,'Intensidad de generación eléctrica Nicaragua',0.295,'kg CO₂e/kWh','Ember, Yearly Electricity Data, reproducido por Interva','2024','Aproximación redondeada, no factor oficial de alcance 2.'),
('gasoline_factor',1,'CO₂ directo de combustión de gasolina',2.35,'kg CO₂/L','US EPA, Greenhouse Gas Equivalencies Calculator','factor metodológico','8.887 kg CO₂/galón estadounidense; no incluye otros gases ni ciclo de vida.'),
('campus_waste',1,'Residuos por usuario de campus',0.07,'kg/persona/día','UNAN FAREM-Estelí, caracterización del recinto Leonel Rugama','campo 2022','Estudio local; no generalizar a otros campus sin pesar.'),
('urban_waste',1,'Residuos por habitante en Managua',1,'kg/persona/día','Vos TV, declaración de Gestión Ambiental municipal','2026','Promedio municipal, no medición de un hogar.'),
('rain_annual_low',1,'Precipitación anual de referencia inferior',1100,'mm/año','UNA, condiciones climáticas de Managua, datos INETER','2021','Rango histórico, no pronóstico ni lluvia mensual.'),
('rain_annual_high',1,'Precipitación anual de referencia superior',1600,'mm/año','UNA, condiciones climáticas de Managua, datos INETER','2021','Rango histórico, no pronóstico ni lluvia mensual.');

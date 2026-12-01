# EcoSim Nicaragua

**Responsable del proyecto:** Roman ([@RomanVark](https://github.com/RomanVark)).

Laboratorio ambiental digital para hogares, instituciones educativas, comunidades y pequeñas empresas. Permite estimar efectos ambientales, comparar escenarios y evaluar inversiones antes de ejecutarlas. Proyecto académico desarrollado con asistencia de IA; los resultados deben validarse con datos reales.

## Estado de la primera versión (0.1.0)

- Interfaz web adaptable en español con ocho simuladores, comparación base/propuesta y exportación CSV.
- API REST centralizada, historial persistente y privado por cuenta autenticada.
- PostgreSQL con migraciones versionadas de Flyway y pruebas de integridad.
- Manifiesto y service worker para PWA. El navegador puede ofrecer instalación; la disponibilidad depende de su compatibilidad. Sin servidor solo se puede cargar la interfaz pública previamente almacenada, no calcular ni guardar.
- Pruebas unitarias e integración y configuración de GitHub Actions.

**Pendiente:** registro multiusuario, roles y organizaciones persistentes, gestión de proyectos/mediciones, inventario de alcance 3 y otras fuentes de emisiones, factores oficiales versionados por fuente, gráficos Chart.js, reportes PDF/Excel, Bootstrap, accesibilidad avanzada y despliegue seguro. Esta versión usa CSS propio y una sola cuenta de demostración configurada por variables de entorno. No es un servicio listo para producción ni un inventario certificado.

## Arquitectura

Navegador / PWA → HTML, CSS y JavaScript → API REST Spring Boot (Java 21) → motor de simulación y JDBC → PostgreSQL.

La interfaz y la API se sirven desde el mismo origen. No se conecta el navegador directamente a la base de datos. Las fórmulas están en Java, no duplicadas en JavaScript. Se utiliza Maven y Spring Security con sesión de servidor, no JWT en esta primera versión.

## Requisitos

- JDK 21 y Maven 3.9 o compatible; verificar con `java -version` y `mvn -version`.
- PostgreSQL (se recomienda 16), psql o pgAdmin.
- Git y navegador moderno (Edge o Chrome).
- IntelliJ IDEA opcional.

## 1. Descargar y abrir

```powershell
git clone https://github.com/RomanVark/EcoSim.git
cd EcoSim
```

En IntelliJ: File > Open > seleccionar la carpeta o pom.xml; importar como Maven y configurar el SDK 21.

## 2. Crear la base PostgreSQL

Desde PowerShell, con psql disponible en PATH:

```powershell
psql -U postgres -d postgres -v ON_ERROR_STOP=1 -f database/00_crear_base.sql
```

El script crea el rol limitado ecosim_app, solicita su contraseña interactivamente y crea la base ecosim. Ejecutarlo **una sola vez** en una instalación nueva. No contiene contraseñas. Si el rol o la base ya existen, revisar sus permisos en lugar de borrarlos.

Alternativa pgAdmin: en Query Tool conectado a postgres, ejecutar separadamente:

```sql
CREATE ROLE ecosim_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
```

Configurar la contraseña del rol desde sus propiedades (no guardarla en el repositorio). Ejecutar en otra consulta, con autocommit:

```sql
CREATE DATABASE ecosim OWNER ecosim_app;
```

Conectarse a ecosim y ejecutar:

```sql
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
```

Flyway crea las tablas y carga el catálogo automáticamente cuando arranca la aplicación. No ejecutar manualmente V1/V2 ni modificar migraciones ya aplicadas; para cambios posteriores crear V3, V4, etc.

## 3. Configurar credenciales locales

En PowerShell, desde la carpeta del proyecto:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/ecosim"
$env:DB_USER = "ecosim_app"
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "Contraseña PostgreSQL" -AsSecureString)).Password
$env:ECOSIM_USER = "roman"
$env:ECOSIM_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "Contraseña EcoSim" -AsSecureString)).Password
```

Usar contraseñas diferentes y fuertes. No publicar variables ni capturas con credenciales. Para ejecutar desde IntelliJ, configurar las mismas variables en Run > Edit Configurations > Environment variables. Mantener el usuario de aplicación estable para acceder a su historial. No utilizar este prototipo de cuenta única para usuarios reales múltiples.

## 4. Ejecutar

```powershell
mvn spring-boot:run
```

Abrir http://localhost:8080. El servidor escucha en 127.0.0.1 por defecto. Para detenerlo, Ctrl+C. Para generar un JAR y ejecutarlo sin IntelliJ:

```powershell
mvn clean package
java -jar target/ecosim-0.1.0-SNAPSHOT.jar
```

Mantener las variables de entorno y PostgreSQL activos. El JAR es el servidor; la interfaz se abre en el navegador.

## 5. Uso

1. Elegir perfil: individual, institución o empresa.
2. Seleccionar simulador, modificar las entradas y pulsar Calcular impacto.
3. Fijar un escenario base, cambiar los valores y calcular nuevamente para comparar.
4. Descargar CSV si se desea conservar los indicadores.
5. Iniciar sesión con ECOSIM_USER / ECOSIM_PASSWORD para guardar escenarios con nombre y consultar el historial privado.
6. En Edge o Chrome, buscar la opción de instalar EcoSim en el menú del navegador, si está disponible. La instalación depende del navegador y de los requisitos PWA. localhost es contexto seguro; en producción usar HTTPS.

## 6. Modelos y ejemplos

| Modelo | Cálculo de ejemplo | Resultado |
|---|---|---|
| Agua | 70 m² × 150 mm × 80% | 8,400 L/mes |
| Energía | 100 equipos × (60−10 W) × 8 h × 20 días / 1000 | 800 kWh/mes |
| Reciclaje | 500 personas × 0.5 kg × 20 días × 40% | 2,000 kg/mes |
| Compostaje | 25 kg/día × 20 días × 35% | 175 kg de compost potencial |
| Reforestación | 100 × 85% × 15 kg × 5 años | 6,375 kg CO₂ hipotéticos |
| Transporte | 20 km × 20 días × 0.20 kg/km × 40% | 32 kg CO₂e/mes evitados |
| Empresa | 1500 kWh × 0.4 + 100 L × 2.31 | 831 kg CO₂e/mes base |
| Inversión | C$15,000 / (C$1,800 − C$200) | 9.375 meses |

En empresas, reducir 30% la electricidad y 35% el combustible del ejemplo evita 260.85 kg CO₂e/mes (31.39%). Es un inventario parcial de alcances 1 y 2. No representa todas las emisiones de una organización. Los factores y tarifas son **ilustrativos**; validar con INETER, INE, GHG Protocol, IPCC y fuentes locales pertinentes. No sumar magnitudes de unidades diferentes ni confundir captura de carbono con emisiones evitadas. La recuperación de lluvia no equivale automáticamente a consumo de agua potable sustituido.

## 7. API REST

| Método | Ruta | Acceso |
|---|---|---|
| POST | /api/calculate | Público, sin persistencia |
| GET | /api/csrf | Autenticado; devuelve token y nombre de cabecera |
| POST | /api/history | Autenticado + CSRF |
| GET | /api/history | Autenticado; máximo 100 entradas propias |

Ejemplo PowerShell:

```powershell
$body = @{model="water";profile="INDIVIDUAL";inputs=@{area=70;rain=150;efficiency=80;tariff=25}} | ConvertTo-Json -Depth 4
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/calculate" -ContentType "application/json" -Body $body
```

El resultado incluye model, profile, version, inputs y outputs. Se espera outputs.liters = 8400 y outputs.potentialSaving = 210. Los porcentajes se introducen de 0 a 100. El servidor rechaza variables faltantes, adicionales, negativas, no finitas y fuera de rango. Se permite ahorro negativo si una alternativa consume más.

## 8. Modelo de datos e integridad

- simulator_model: PK compuesta (code, version); catálogo versionado.
- simulation: PK identity, FK compuesta a simulator_model, perfil restringido, campos requeridos, fecha de servidor, instantáneas JSONB de entradas y resultados.
- DELETE/UPDATE RESTRICT para modelos referenciados; índice por propietario y fecha.
- La API identifica al propietario por la sesión y recalcula resultados; el cliente no puede indicar otro propietario ni enviar resultados para guardar.
- Consultas parametrizadas con JdbcTemplate; protección CSRF en escritura privada; credenciales externas.
- Las instantáneas JSONB son una decisión de diseño para modelos de entradas heterogéneas. La BD controla estructura de objeto y referencias; los rangos y fórmulas se validan en Java. La cuenta local de Spring Security aún no tiene tabla de usuarios ni FK de propietario. La normalización del futuro modelo multiusuario y organizacional está pendiente. No conceder acceso SQL a clientes ni exponer la BD.
- Las migraciones Flyway tienen historial y checksums. El script de creación no elimina datos existentes.

## 9. Pruebas

```powershell
mvn test
```

Pruebas unitarias de ocho modelos y casos inválidos. Para ejecutar también la integración, iniciar PostgreSQL y configurar las credenciales del paso 3 con una base **de pruebas**:

```powershell
$env:ECOSIM_INTEGRATION = "true"
mvn verify
Remove-Item Env:ECOSIM_INTEGRATION
```

Las pruebas de integración verifican cálculo público, CSRF, aislamiento del historial y FK. Usan transacciones con rollback. GitHub Actions ejecuta mvn verify con PostgreSQL desechable. Ver estado en la pestaña Actions; un workflow configurado no garantiza una ejecución exitosa.

Validación SQL tras el primer arranque:

```powershell
psql -U ecosim_app -d ecosim -v ON_ERROR_STOP=1 -f database/01_validar_integridad.sql
```

El script verifica rechazo de perfil y JSON inválidos, FK y eliminación de modelo referenciado, y termina con ROLLBACK. Se pueden consultar tablas en pgAdmin:
```sql
SELECT * FROM simulator_model ORDER BY code;
SELECT id, owner_username, model_code, profile, label, created_at FROM simulation ORDER BY id DESC;
```

## 10. Estructura

```text
EcoSim/
  pom.xml
  database/
    00_crear_base.sql
    01_validar_integridad.sql
  src/main/java/ni/ecosim/
    EcoSimApplication.java
    SimulationEngine.java
    SimulationController.java
    SecurityConfig.java
  src/main/resources/
    application.properties
    db/migration/
    static/
  src/test/java/ni/ecosim/
  .github/workflows/ci.yml
  README.md
```

## 11. Próximas etapas

1. Usuarios persistentes, roles, organizaciones y separación de datos institucionales.
2. Catálogo de fuentes y factores oficiales, inventario organizacional y mediciones reales.
3. Proyectos, metas, dashboard, gráficos y seguimiento.
4. Reportes PDF/Excel con vista previa.
5. Mejorar PWA, pruebas de navegadores, despliegue HTTPS, respaldo y endurecimiento de seguridad.

Para los siguientes cambios usar commits descriptivos por funcionalidad, no subir secretos y evitar modificar migraciones aplicadas. Revisar la pestaña Commits para las evidencias de desarrollo.

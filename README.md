# Capital Humano – Evaluación de perfiles

Trabajo práctico de **Desarrollo de Software 2026** (UTN-FRSF). Implementa sobre el diseño del TP de
*Diseño de Sistemas* los casos de uso **01, 06, 09, 13, 17, 20, 21, 22, 23, 24, 25, 26, 28, 29** y el opcional **33**
(generar pregunta con IA, simulado).

| Carpeta | Contenido |
| --- | --- |
| `/api` | Backend Spring Boot 4 (Java 21) – API REST, JPA/Hibernate, patrón DAO |
| `/frontend` | Frontend Next.js 15 (App Router, TypeScript) |
| `/db` | `esquema_capital.sql` (tablas) y `datos_prueba.sql` (seed) |
| `/docs` | Diagrama de clases final (`.puml`), diagramas de secuencia (CU020, 021, 025, 026, 028) y DER |

## Arquitectura

```
Next.js  ──HTTP/JSON──►  Controladores (@RestController)  ──►  Gestores (@Service, lógica de negocio)  ──►  DAO  ──►  PostgreSQL
                                   ▲                                   │ lanza DominioException
                                   └────── GlobalExceptionHandler ◄────┘  (@RestControllerAdvice → ResultadoValidacionDTO)
```

* **Presentación independiente de la lógica**: los controladores solo traducen HTTP ↔ DTO; las reglas viven en los gestores.
* **Manejo de excepciones**: los gestores validan y lanzan `ReglaNegocioException` (400), `RecursoNoEncontradoException` (404) o
  `AutenticacionException` (401), todas hijas de `DominioException`. `GlobalExceptionHandler` las convierte en un
  `ResultadoValidacionDTO { exitoso, codigo, mensaje, detalles[], status, timestamp }`. También maneja `@Valid` (400),
  JSON mal formado (400), violaciones de integridad (409) y errores inesperados (500).
* **DAO**: interfaces en `dao/` con implementaciones sobre `EntityManager` o Spring Data (`*DAOImpl`).
* **Polimorfismo / herencia**: `Competencia` (abstracta, `SINGLE_TABLE`) → `CompetenciaTecnica` / `CompetenciaActitudinal`.

### Patrones de diseño (además de DAO)

| Patrón | Dónde | Para qué |
| --- | --- | --- |
| **State** | `patrones/state/*` + `Cuestionario.iniciar()/registrarRespuesta()/vencer()/finalizar()` | El ciclo ACTIVO → EN_PROCESO → COMPLETO / INCOMPLETO / SIN_CONTESTAR define qué operaciones son válidas |
| **Strategy** | `patrones/strategy/*` | Importación de candidatos (`ImportadorCandidatosCSV`) y exportación de reportes (`ExportadorOrdenMerito` CSV/HTML, `ExportadorExcelClaves`) |
| **Adapter** | `patrones/adapter/AdaptadorLDAP` | Adapta `ServicioLDAP.bind(dn, pass)` a la interfaz `ProveedorAutenticacion` |
| **Builder** | `patrones/builder/CuestionarioBuilder` | Arma el cuestionario: candidato, evaluación, tiempo, bloques aleatorios y clave única |

Además: lambdas/streams/`Optional`/`Predicate` en los gestores, `java.time` en entidades y DTO, javadoc en clases clave.

## Requisitos

* Java 21, Maven (o el wrapper `./mvnw`), PostgreSQL 14+ (con la extensión `unaccent`, incluida en `postgresql-contrib`)
* Node.js 20+ y npm

## 1. Base de datos

```bash
# crea la base capital_humano, el esquema y los datos de prueba
./db/init.sh
# o manualmente
createdb -U postgres capital_humano
psql -U postgres -d capital_humano -f db/esquema_capital.sql   # tablas
psql -U postgres -d capital_humano -f db/datos_prueba.sql      # seed
```

**Comando del seed**: `psql -U postgres -d capital_humano -f db/datos_prueba.sql` (ejecutar después del esquema).

Datos que deja el seed:

* Consultores: `jperez / 1234` y `admin / admin` (LDAP simulado)
* 3 empresas, 6 competencias (técnicas y actitudinales), 10 factores, 30 preguntas, 2 escalas de respuesta
* 4 puestos (`DEV_BACK`, `DEV_FULL`, `ANALISTA` y `SIN_EVAL`, que no es evaluable) y 12 candidatos
* Una evaluación de `DEV_BACK` con **4 cuestionarios completos** (para probar el orden de mérito) y **1 cuestionario ACTIVO**:
  candidato **DNI 30111222**, clave **`DEMO0001`** (para probar el CU26)

## 2. Backend (`/api`)

```bash
cd api
export SPRING_DATASOURCE_PASSWORD=postgres        # y, si hace falta, SPRING_DATASOURCE_URL / SPRING_DATASOURCE_USERNAME
./mvnw spring-boot:run                            # http://localhost:8080
```

Configuración en `api/src/main/resources/application.properties` (`CORS_ORIGENES` por defecto `http://localhost:3000`).
Documentación Swagger opcional: `./mvnw spring-boot:run -Pswagger` → <http://localhost:8080/swagger-ui.html>.

### Tests unitarios y cobertura

```bash
cd api
./mvnw test                      # JUnit 5 + Mockito
# reporte de cobertura (JaCoCo): api/target/site/jacoco/index.html
```

Los tests cubren la capa de servicio con mocks de los DAO: `GestorAutenticacion`, `GestorCompetencias`, `GestorFactores`,
`GestorOpcionesRespuesta`, `GestorPuestos`, `GestorPreguntas`, `GestorEvaluaciones`, `GestorCuestionario`, `GestorReportes`,
`GestorCandidatos`, y los patrones (`ImportadorCandidatosCSV`, `CuestionarioBuilder`, estados, adaptador, exportadores).

## 3. Frontend (`/frontend`)

```bash
cd frontend
cp .env.example .env.local        # NEXT_PUBLIC_API_URL=http://localhost:8080
npm install
npm run dev                       # http://localhost:3000
```

Pantallas: login (consultor / candidato), puestos, competencias, factores, preguntas (alta, modificación, baja), opciones de
respuesta, candidatos (importación CSV), evaluar, orden de mérito y cuestionario del candidato. Todas validan en el cliente,
muestran los errores del backend (`mensaje` + `detalles`), estados de carga y confirmaciones antes de dar de baja.

## Endpoints por caso de uso

Todos los errores responden con `ResultadoValidacionDTO`. Usuario para auditoría de bajas: `idUsuario=jperez`.

| CU | Método y ruta | Descripción |
| --- | --- | --- |
| 01 | `POST /api/auth/consultor` `{usuario, clave}` | Login de consultor → `SesionDTO` |
| 01 | `POST /api/auth/candidato` `{tipoDocumento, nroDocumento, clave}` | Login de candidato (clave de acceso) |
| 06 | `POST /api/candidatos/importar` (multipart `archivo`) | Importa/sincroniza candidatos desde CSV |
| 06 | `GET /api/candidatos?apellido=&nombre=&nroCandidato=` | Busca candidatos |
| 09 | `POST /api/puestos` · `PUT /api/puestos/{codigo}` · `DELETE /api/puestos/{codigo}?idUsuario=` | Alta, modificación y baja de puesto |
| 09 | `GET /api/puestos?codigo=&nombre=&empresa=` · `GET /api/puestos/{codigo}` · `GET /api/puestos/empresas` | Consultas |
| 13 | `POST /api/competencias` · `PUT /{codigo}` · `DELETE /{codigo}?idUsuario=` · `GET ?nombre=` | Competencias |
| 17 | `POST /api/factores` · `PUT /{codigo}` · `DELETE /{codigo}?idUsuario=` · `GET ?competencia=&nombre=` | Factores |
| 20 | `GET /api/preguntas?competencia=&factor=&nombre=` | Gestionar (buscar) preguntas |
| 21 | `POST /api/preguntas` | Alta de pregunta (ponderaciones suman 10) |
| 22 | `PUT /api/preguntas/{idPregunta}` | Modificación |
| 23 | `DELETE /api/preguntas/{idPregunta}?idUsuario=` | Baja lógica |
| 24 / 29 | `GET /api/opciones-respuesta?nombre=` · `POST /api/opciones-respuesta` · `PUT /{id}` · `DELETE /{id}?idUsuario=` | Opciones de respuesta |
| 33 | `POST /api/preguntas/generar-ia` `{competencia, factor, descripcion, opciones}` | Pregunta sugerida por IA (simulada) |
| 25 | `POST /api/evaluaciones` `{nrosCandidatos, codigoPuesto, idUsuarioConsultor}` | Genera cuestionarios y claves |
| 25 | `GET /api/evaluaciones?codigoPuesto=` · `POST /api/reportes/claves` `{idsEvaluaciones}` | Evaluaciones y planilla de claves |
| 26 | `POST /api/cuestionarios/iniciar` `{claveAcceso}` | Inicia/retoma el cuestionario |
| 26 | `GET /api/cuestionarios/{id}/bloque-actual` | Preguntas del bloque pendiente |
| 26 | `POST /api/cuestionarios/respuestas` `{idPreguntaSeleccionada, idOpcion}` | Guarda una respuesta |
| 26 | `POST /api/cuestionarios/{id}/avanzar` · `POST /api/cuestionarios/{id}/finalizar` | Cierra bloque / finaliza y calcula el resultado |
| 28 | `GET /api/reportes/orden-merito?codigoPuesto=` | Orden de mérito (JSON) |
| 28 | `POST /api/reportes/orden-merito` `{codigoPuesto, formato: "CSV"\|"HTML"}` | Documento descargable (`contenido` en base64) |

### Ejemplos con curl
```bash
# CU01 – login consultor
'{"usuario":"jperez","clave":"1234"}' | curl.exe -i -X POST http://localhost:8080/api/auth/consultor -H "Content-Type: application/json" -d "@-"

# CU13 – alta de competencia
'{"codigo":"TEC_DOCKER","nombre":"Contenedores","tipoCompetencia":"TECNICA","tecnologia":"Docker"}' | curl.exe -i -X POST http://localhost:8080/api/competencias -H "Content-Type: application/json" -d "@-"

# CU17 – alta de factor
'{"codigo":"DOCK_IMG","nombre":"Im\u00e1genes","numeroOrden":1,"codigoCompetencia":"TEC_DOCKER"}' | curl.exe -i -X POST http://localhost:8080/api/factores -H "Content-Type: application/json" -d "@-"

# CU09 – alta de puesto
'{"codigo":"DEVOPS","nombre":"DevOps","empresa":"Tecnosoft SRL","caracteristicas":[{"codigoCompetencia":"TEC_DOCKER","puntajeMinimo":3}]}' | curl.exe -i -X POST http://localhost:8080/api/puestos -H "Content-Type: application/json" -d "@-"

# CU24/29 – alta de opción de respuesta
'{"nombre":"Si/No","opciones":[{"descripcion":"No","orden":1},{"descripcion":"Si","orden":2}]}' | curl.exe -i -X POST http://localhost:8080/api/opciones-respuesta -H "Content-Type: application/json" -d "@-"

# CU25 – evaluar candidatos de un puesto
'{"nrosCandidatos":["1006","1007"],"codigoPuesto":"DEV_BACK","idUsuarioConsultor":"jperez"}' | curl.exe -i -X POST http://localhost:8080/api/evaluaciones -H "Content-Type: application/json" -d "@-"

# CU26 – iniciar el cuestionario de demo y pedir el primer bloque
'{"claveAcceso":"DEMO0001"}' | curl.exe -i -X POST http://localhost:8080/api/cuestionarios/iniciar -H "Content-Type: application/json" -d "@-"
curl.exe -i http://localhost:8080/api/cuestionarios/5/bloque-actual

# CU28 – orden de mérito
curl.exe -i "http://localhost:8080/api/reportes/orden-merito?codigoPuesto=DEV_BACK"
```

**Formato del CSV de candidatos** (UTF-8, `;` o `,`, con encabezado):
`nroCandidato;apellido;nombre;tipoDocumento;nroDocumento;fechaNacimiento;genero;nacionalidad;email;escolaridad`
(tipo: `DNI|LE|LC|PP`; género: `H|M`; fecha `yyyy-MM-dd` o `dd/MM/yyyy`). La pantalla *Candidatos* permite descargar un ejemplo.
La importación **sincroniza**: crea nuevos, actualiza existentes y da de baja los candidatos ausentes (salvo los que tienen un
cuestionario ACTIVO o EN_PROCESO). Las filas inválidas se rechazan y se informan sin cortar el proceso.

## Reglas de negocio destacadas

* **Pregunta**: las ponderaciones de los ítems de su opción de respuesta deben **sumar 10**; nombre y enunciado únicos por factor
  (se guardan en mayúsculas).
* **Puesto evaluable**: cada competencia requerida debe tener factores activos con al menos 2 preguntas activas.
* **Cuestionario**: 2 preguntas al azar por factor, en bloques de 3; clave de acceso de 8 caracteres única; máximo 3 accesos;
  60 minutos desde el inicio; 7 días de vigencia mientras está ACTIVO. Una tarea programada (`@Scheduled`, cada 60 s) vence los
  cuestionarios fuera de plazo (ACTIVO → SIN_CONTESTAR, EN_PROCESO → INCOMPLETO).
* **Resultado**: puntaje de factor = suma de ponderaciones elegidas / 2; competencia = promedio de sus factores; total = promedio
  de competencias. Aprueba si cada competencia alcanza el mínimo del puesto.
* **Bajas**: lógicas; se rechazan si el elemento está en uso (competencia con factores o puestos, factor con preguntas activas,
  puesto con evaluaciones, opción de respuesta usada por preguntas). Quedan registradas en `auditoria`.

## Limitaciones conocidas

* La sesión devuelve un token con vencimiento, pero **el backend no lo exige en cada request** (no hay Spring Security): el
  control de acceso es del lado del frontend. CU01 solo pide autenticar.
* LDAP e IA son simulados (`ServicioLDAP`, `ServicioIA`).
* `Competencia` agrega las columnas `tipo_competencia`, `tecnologia` y `comportamiento` respecto del DER original para soportar
  la jerarquía del diagrama de clases.

## Flujo de trabajo Git

* Ramas: `main` (estable) ← `develop` ← `feature/<tema>` (p. ej. `feature/frontend`, `feature/cu025-evaluar`).
* Commits con **Conventional Commits** (`feat:`, `fix:`, `test:`, `docs:`, `refactor:`), ej.:
  `feat(api): agrega GlobalExceptionHandler y ResultadoValidacionDTO`.
* Cada feature entra por Pull Request a `develop` con al menos una revisión.

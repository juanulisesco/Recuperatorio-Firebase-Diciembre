# Tasks: Despliegue de Ulicut en Policloud

**Input**: Documentos de diseño en `/specs/002-despliegue-policloud/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/estado-backend.openapi.yaml, contracts/configuracion-entorno.md, quickstart.md

**Tests**: INCLUIDOS. La constitución (Principio V, NON-NEGOTIABLE) exige pruebas para reglas críticas.
Aquí se prueban con JUnit/Vitest (estado del backend, CORS, configuración obligatoria), scripts de
humo con Docker Compose y pruebas de los scripts de despliegue.

**Organization**: Tareas agrupadas por historia de usuario.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: se puede ejecutar en paralelo (archivos distintos, sin dependencias pendientes)
- **[Story]**: historia de usuario de `spec.md` (US1 a US6)
- **(manual)**: acción en Policloud o GitHub que requiere acceso humano; el resultado y los pasos
  quedan documentados en `docs/despliegue-policloud.md` sin incluir secretos.
- Rutas relativas a la raíz del repositorio. Paquete base del backend: `ar.edu.ipm.ulicut`
  (`backend/src/main/java/ar/edu/ipm/ulicut/`).
- "`data-model.md` `Entidad.atributo`" cita el atributo canónico del modelo de despliegue.

**Orden de las fases**: las historias se ordenan por dependencia técnica y no solo por prioridad: US5
(imágenes, página de estado y configuración, prioridad P2) es prerrequisito de publicar algo (US1),
por lo que va primero.

## Phase 1: Setup (Shared Infrastructure)

- [ ] T001 Enmendar la constitución para reemplazar el estado PENDIENTE de infraestructura por Policloud (Dokploy), Docker multistage, GitHub Container Registry, GitHub Actions y nginx (FR-014), en `.specify/memory/constitution.md` mediante `/speckit-constitution`; debe coordinarse en una sola enmienda con las dependencias que piden `001` y `003`
- [ ] T002 [P] Crear el ADR `docs/adr/0001-despliegue-policloud.md` con contexto, decisión, consecuencias y alternativas descartadas de `research.md` (D1 a D6)
- [ ] T003 Verificar que existe la base de `001-reserva-turnos` (`backend/`, `frontend/`, `SeguridadConfig.java`, `PropiedadesUlicut.java`, `AdministradorInicialInicializador.java`, `frontend/src/services/clienteApi.ts` y `frontend/index.html`); si falta, implementar `001` primero: esta feature empaqueta esa aplicación
- [ ] T004 [P] Crear el esqueleto de `docs/despliegue-policloud.md` en español con las secciones: verificaciones previas, publicación inicial, datos y persistencia, cuenta de administrador inicial, publicación automática, actualizar, volver a una versión anterior, logs y diagnóstico, y registrar allí el resultado de las verificaciones previas de `quickstart.md` (accesos, dominios `<URL_FRONTEND>` y `<URL_BACKEND>`, clave de API y nombres de endpoints de "fijar imagen" y "desplegar", descarga de GHCR, volumen, visibilidad del repositorio) (manual con el responsable de Policloud)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Configuración compartida que usan varias historias.

**CRITICAL**: Ninguna historia puede comenzar hasta completar esta fase.

- [ ] T005 Extender `backend/src/main/java/ar/edu/ipm/ulicut/config/PropiedadesUlicut.java` con `ULICUT_CORS_ORIGENES` (obligatoria con el perfil `prod`, sin comodín `*`) y `ULICUT_VERSION` (opcional, por defecto `desconocida`), según `contracts/configuracion-entorno.md` (depende de T003)
- [ ] T006 [P] Crear `.env.example` en la raíz con todas las variables del contrato de configuración (backend, frontend y base) con valores de ejemplo y sin secretos reales

**Checkpoint**: base lista; las historias pueden comenzar.

---

## Phase 3: User Story 5 - Frontend y backend como componentes independientes (Priority: P2, prerrequisito técnico)

**Goal**: Dos imágenes Docker (frontend multistage), cada una con su configuración; el backend ofrece una página de verificación real y el frontend sirve el sitio con configuración en tiempo de ejecución.

**Independent Test**: `quickstart.md` "Validación local": `docker compose up --build` y `./scripts/humo-imagenes.sh` pasan todas las verificaciones.

### Tests for User Story 5 ⚠️ (escribir primero; deben fallar antes de implementar)

- [ ] T007 [P] [US5] Prueba de `EstadoController` en `backend/src/test/java/ar/edu/ipm/ulicut/controller/EstadoControllerTest.java`: `GET /` devuelve HTML en español "funcionando correctamente" con `200` cuando la base responde y aviso de problema con `503` cuando falla; `GET /health` devuelve `{"estado","version"}` con `200`/`503`; ninguna respuesta incluye credenciales ni parámetros internos; ambas rutas son accesibles sin autenticación
- [ ] T008 [P] [US5] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/CorsIT.java`: el origen configurado en `ULICUT_CORS_ORIGENES` recibe cabeceras CORS (incluida la solicitud previa `OPTIONS` con `Authorization`), otro origen es rechazado y no se acepta `*`
- [x] T009 [P] [US5] Prueba `frontend/tests/configuracion.test.ts`: lee `window.__CONFIG__`, falla con mensaje claro si falta `API_URL` y `clienteApi.ts` usa esa URL base
- [ ] T010 [P] [US5] Crear `scripts/humo-imagenes.sh` con las verificaciones de `quickstart.md`: backend `/health` `200` y `/` con el texto esperado; con la base detenida `503` sin datos sensibles; backend sin una variable obligatoria termina con error que nombra la variable; frontend sirve la SPA y `/config.js` con `API_URL` y `VERSION`; frontend sin `API_URL` termina con error; la imagen del frontend no contiene Node (`command -v node` falla) ni código fuente (FR-018)

### Implementation for User Story 5

- [ ] T011 [P] [US5] Crear `backend/src/main/java/ar/edu/ipm/ulicut/repository/EstadoRepository.java` con `verificarConexion()` (consulta mínima `SELECT 1`)
- [ ] T012 [US5] Crear `backend/src/main/java/ar/edu/ipm/ulicut/service/EstadoService.java` que devuelve el estado (`ok`/`error`) y la versión de `PropiedadesUlicut`, sin propagar detalles internos (depende de T005, T011)
- [ ] T013 [US5] Crear `backend/src/main/java/ar/edu/ipm/ulicut/controller/EstadoController.java` con `GET /` (HTML en español, `200`/`503`) y `GET /health` (JSON, `200`/`503`) según `contracts/estado-backend.openapi.yaml` (depende de T012)
- [ ] T014 [US5] Modificar `backend/src/main/java/ar/edu/ipm/ulicut/config/SeguridadConfig.java` para permitir sin autenticación solo `GET /` y `GET /health` y habilitar CORS con los orígenes de `PropiedadesUlicut`, los métodos y las cabeceras necesarias (depende de T005, T013)
- [ ] T015 [P] [US5] Crear `backend/Dockerfile` multistage: etapa de compilación (JDK 21 y Maven) y etapa final con JRE 21 Alpine, usuario sin privilegios, `ARG VERSION` convertido en `ULICUT_VERSION`, puerto interno 8080 (`data-model.md` `Componente publicado.puerto_interno`) y `HEALTHCHECK` sobre `/health` con `wget`
- [ ] T016 [P] [US5] Crear `backend/.dockerignore` (excluye `target/`, `.git`, archivos de IDE y cualquier `.env`)
- [x] T017 [P] [US5] Crear `frontend/src/services/configuracion.ts` (lee `window.__CONFIG__`, falla si falta `API_URL`), `frontend/public/config.js` con valores de desarrollo local (`http://localhost:8080/api`) y agregar `<script src="/config.js">` antes del bundle en `frontend/index.html`
- [x] T018 [US5] Modificar `frontend/src/services/clienteApi.ts` para usar la URL base de `configuracion.ts` en vez de una constante (depende de T017)
- [ ] T019 [P] [US5] Crear `frontend/nginx/default.conf`: puerto 8080, `try_files` con respaldo a `index.html` para la SPA, compresión, `config.js` sin caché y cabeceras `X-Content-Type-Options`, `X-Frame-Options` y `Referrer-Policy`
- [ ] T020 [P] [US5] Crear `frontend/docker/40-config-runtime.sh`: genera `/usr/share/nginx/html/config.js` con `API_URL` y `VERSION` escapando valores, y termina con error y mensaje claro si falta `API_URL`
- [ ] T021 [US5] Crear `frontend/Dockerfile` multistage: etapa `construccion` (Node LTS: `npm ci` y `npm run build`) y etapa final `ejecucion` con `nginx-unprivileged` que solo copia `dist/`, `default.conf` y el script de T020; `ARG VERSION`; puerto 8080 (`data-model.md` `Componente publicado.puerto_interno`); usuario sin privilegios y `HEALTHCHECK` con `wget` (depende de T019, T020)
- [ ] T022 [P] [US5] Crear `frontend/.dockerignore` (excluye `node_modules/`, `dist/`, `.git` y `.env`)
- [ ] T023 [US5] Crear `docker-compose.yml` en la raíz con `db` (PostgreSQL 16 con volumen nombrado), `backend` (build de `./backend`, puerto 8080) y `frontend` (build de `./frontend`, puerto 8081), variables desde `.env` y `healthcheck` en cada servicio (depende de T006, T015, T021)
- [ ] T024 [US5] Ejecutar `docker compose up --build -d` y `./scripts/humo-imagenes.sh` y corregir hasta que todas las verificaciones pasen (depende de T010, T023)

**Checkpoint**: las dos imágenes funcionan por separado y localmente; la página de estado y la configuración en tiempo de ejecución verificadas.

---

## Phase 4: User Story 1 - Sistema publicado y accesible en Policloud (Priority: P1) 🎯 MVP

**Goal**: Cualquier persona abre la URL del frontend y ve Ulicut; el backend tiene su propia URL con la página de verificación.

**Independent Test**: `quickstart.md` "Publicación inicial": las comprobaciones `curl` y abrir el sitio desde otro equipo o celular.

### Tests for User Story 1 ⚠️

- [ ] T025 [P] [US1] Crear `scripts/verificar-version.sh` (uso: `<url_frontend> <url_backend> [sha] [segundos_espera]`): comprueba `200` del frontend y de `/config.js`, `200` de `/health` y de `/` del backend, que `http://` redirige a `https://`, y si se indica `sha`, espera hasta el plazo a que `/health` y `/config.js` informen esa versión; sale con error y mensaje claro si algo falla

### Implementation for User Story 1

- [ ] T026 [US1] (manual) En Policloud crear el proyecto "Ulicut" y el servicio PostgreSQL 16 con volumen persistente; anotar el host interno, la base y el usuario (la contraseña solo vive en Policloud) (`data-model.md` `Entorno publicado.componentes`)
- [ ] T027 [US1] (manual) En Policloud configurar el registro de GHCR con un token de solo lectura de paquetes y crear la aplicación `ulicut-backend` con la imagen `ghcr.io/<propietario>/ulicut-backend`, puerto 8080, variables según `contracts/configuracion-entorno.md`, dominio HTTPS `<URL_BACKEND>` con redirección y autodespliegue de GitHub desactivado (`data-model.md` `Componente publicado.url`)
- [ ] T028 [US1] (manual) En Policloud crear la aplicación `ulicut-frontend` con la imagen `ghcr.io/<propietario>/ulicut-frontend`, puerto 8080, variable `API_URL=https://<URL_BACKEND>/api`, dominio HTTPS `<URL_FRONTEND>` y autodespliegue desactivado
- [ ] T029 [US1] (manual) Publicar a mano la primera versión: construir ambas imágenes con `--build-arg VERSION=<sha>`, subirlas a GHCR con la etiqueta `<sha>` (`data-model.md` `Versión publicada`) y desplegarlas desde Policloud (primero backend, luego frontend)
- [ ] T030 [US1] Completar las secciones "Verificaciones previas" y "Publicación inicial" de `docs/despliegue-policloud.md` con los pasos exactos de T026 a T029, los comandos de construcción y publicación, y las comprobaciones de `quickstart.md`, sin incluir secretos (depende de T026, T027, T028, T029)
- [ ] T031 [US1] (manual) Ejecutar `scripts/verificar-version.sh` contra las URLs reales, abrir el sitio desde otro equipo o celular, y confirmar en el panel de Policloud que el proyecto aparece listado con su estado (escenarios 1 a 3 de la historia) (depende de T025, T029)

**Checkpoint**: Ulicut accesible públicamente con dos URLs.

---

## Phase 5: User Story 2 - Funcionalidad completa y datos persistentes (Priority: P1)

**Goal**: Los flujos de `001` funcionan igual en el entorno publicado y los datos sobreviven a reinicios y a nuevas publicaciones.

**Independent Test**: `quickstart.md`: flujos de `001` en la URL real y comprobación de persistencia tras reiniciar.

### Tests for User Story 2 ⚠️

- [ ] T032 [P] [US2] Crear `scripts/humo-persistencia.sh`: con Docker Compose crea un administrador, un peluquero, un cliente y un turno por la API; reinicia el backend y la base (`docker compose restart`, y `down` sin eliminar volúmenes seguido de `up`); verifica que usuarios y turno siguen y que un cliente recibe `403` en rutas de administración
- [ ] T033 [P] [US2] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/MigracionesPersistenciaIT.java`: arrancar dos veces sobre la misma base PostgreSQL de Testcontainers no repite ni destruye migraciones ni pierde los datos insertados

### Implementation for User Story 2

- [ ] T034 [US2] Revisar `backend/src/main/resources/db/migration/` para que las migraciones existentes y futuras sean compatibles hacia atrás (solo agregar), y documentar la regla en `docs/modelo-datos.md` (research D6) (depende de T003)
- [ ] T035 [US2] (manual) En Policloud verificar que el volumen de PostgreSQL está habilitado y que el backend usa el host interno; ejecutar los flujos de `quickstart.md` de `001` (registro, reserva, agenda, historial, panel) en `<URL_FRONTEND>`; reiniciar el backend y la base desde Policloud y confirmar que los datos persisten (FR-002, FR-003)
- [ ] T036 [US2] Completar la sección "Datos y persistencia" de `docs/despliegue-policloud.md` (volumen, reinicios, migraciones compatibles hacia atrás, respaldos opcionales si Policloud los ofrece) (depende de T034, T035)

**Checkpoint**: US1 y US2 funcionan por separado en el entorno publicado.

---

## Phase 6: User Story 3 - Cuenta de administrador inicial y datos de arranque (Priority: P2)

**Goal**: Al poner en marcha una instancia vacía existe un administrador listo para usar, sin duplicarse ni pisarse en reinicios; el arranque falla si falta configuración obligatoria; no hay secretos en el repositorio.

**Independent Test**: Instancia recién publicada: iniciar sesión con el administrador inicial y crear un peluquero; reiniciar y verificar un único administrador.

### Tests for User Story 3 ⚠️

- [ ] T037 [P] [US3] Prueba de arranque en `backend/src/test/java/ar/edu/ipm/ulicut/config/ConfiguracionObligatoriaTest.java`: con el perfil `prod` y sin `ULICUT_JWT_SECRETO`, `ULICUT_ADMIN_EMAIL`, `ULICUT_ADMIN_CONTRASENIA` o `ULICUT_CORS_ORIGENES` el contexto no arranca y el mensaje nombra la propiedad faltante sin mostrar valores; también rechaza un secreto de menos de 32 bytes y una contraseña de administrador de menos de 8 caracteres
- [ ] T038 [P] [US3] Crear `scripts/buscar-secretos.sh`: falla si encuentra contraseñas, claves o tokens (patrones como `password=`, `secret`, `ghp_`, `Bearer`) en archivos versionados distintos de `.env.example` y en el sistema de archivos y variables de las imágenes construidas (SC-006)
- [ ] T039 [US3] Extender `scripts/humo-persistencia.sh` para comprobar que tras reiniciar sigue existiendo exactamente un administrador y que su contraseña no cambió (FR-007) (depende de T032)

### Implementation for User Story 3

- [ ] T040 [P] [US3] Crear `backend/src/main/resources/application-prod.properties`: sin valores por defecto para secretos, sin detalles de error ni trazas hacia el cliente (`server.error.include-message=never`, `include-stacktrace=never`) y registros sin datos sensibles
- [ ] T041 [US3] Agregar a `backend/src/main/java/ar/edu/ipm/ulicut/config/PropiedadesUlicut.java` las validaciones de T037 (secreto de al menos 32 bytes, email válido y contraseña de administrador de al menos 8 caracteres) para que el arranque falle con mensaje claro (FR-008) (depende de T005, T037)
- [ ] T042 [US3] (manual) Cargar en la aplicación backend de Policloud `ULICUT_ADMIN_EMAIL`, `ULICUT_ADMIN_CONTRASENIA` y `ULICUT_JWT_SECRETO` (valores fuertes, solo en Policloud), reiniciar, iniciar sesión como administrador y crear un peluquero; documentar en la sección "Cuenta de administrador inicial" de `docs/despliegue-policloud.md` cómo cambiar la contraseña desde la aplicación sin tocar la configuración (depende de T041)
- [ ] T043 [US3] Ejecutar `scripts/buscar-secretos.sh` sobre el repositorio y sobre las imágenes del paso T029 y corregir cualquier hallazgo (depende de T038, T029)

**Checkpoint**: US1 a US3 funcionan por separado.

---

## Phase 7: User Story 6 - Publicación automática al hacer push en GitHub (Priority: P2)

**Goal**: Un push a `main` con todo en verde construye, publica y despliega automáticamente; con fallas no se publica nada.

**Independent Test**: `quickstart.md` "Publicación automática": cambio visible en el frontend, push a `main` y verificación sin intervención manual; push con prueba rota no publica.

### Tests for User Story 6 ⚠️

- [ ] T044 [P] [US6] Crear `scripts/pruebas/desplegar-policloud.test.sh` con `curl` simulado: verifica que se llaman los endpoints de fijar imagen y desplegar con el identificador de aplicación y la etiqueta, que ante una respuesta no `2xx` termina con error, que falla si faltan variables y que nunca imprime `POLICLOUD_API_KEY`

### Implementation for User Story 6

- [ ] T045 [US6] Crear `scripts/desplegar-policloud.sh` (`<id_aplicacion> <imagen>`): usa `POLICLOUD_URL` y `POLICLOUD_API_KEY`, fija la imagen de la aplicación y ejecuta el despliegue con los endpoints confirmados en T004, `curl` con fallo ante errores HTTP, sin eco de secretos y con reintentos acotados (depende de T044)
- [ ] T046 [US6] Crear `.github/workflows/ci-cd.yml` con: disparadores `push` (todas las ramas), `pull_request` y `workflow_dispatch`; `permissions: contents: read`; `concurrency` con grupo único de despliegue y sin cancelar en curso; job `pruebas-backend` (Java 21, `./mvnw verify`) y job `pruebas-frontend` (Node LTS, `npm ci`, `npm test`, `npm run build`) (`data-model.md` `Ejecución automática.disparador`)
- [ ] T047 [US6] Agregar a `.github/workflows/ci-cd.yml` el job `verificar-imagenes` (construye las imágenes con Docker Compose y ejecuta `scripts/humo-imagenes.sh`, `scripts/humo-persistencia.sh`, `scripts/buscar-secretos.sh` y `scripts/pruebas/desplegar-policloud.test.sh`) y un paso de validación del propio workflow con `actionlint` (depende de T046, T010, T032, T038, T044)
- [ ] T048 [US6] Agregar a `.github/workflows/ci-cd.yml` el job `publicar-imagenes`: solo en `push` a `main` y tras los jobs anteriores; `permissions: packages: write`; inicia sesión en GHCR con `GITHUB_TOKEN`; construye y publica `ulicut-backend` y `ulicut-frontend` con `--build-arg VERSION=${{ github.sha }}` y etiquetas `<sha>` y `latest` (FR-015, FR-020) (depende de T047, T015, T021)
- [ ] T049 [US6] Agregar a `.github/workflows/ci-cd.yml` el job `desplegar` (entorno `produccion`, solo `push` a `main`): despliega primero el backend con `scripts/desplegar-policloud.sh` y espera con `scripts/verificar-version.sh` a que `/health` informe el SHA; si no responde en el plazo falla sin desplegar el frontend; luego despliega el frontend y verifica `/config.js` con el mismo script; los resultados quedan visibles en Actions (FR-021, FR-022, FR-023) (depende de T048, T045, T025)
- [ ] T050 [US6] (manual) Crear en GitHub el entorno `produccion` con las variables `POLICLOUD_URL`, `POLICLOUD_ID_APP_BACKEND`, `POLICLOUD_ID_APP_FRONTEND`, `URL_BACKEND`, `URL_FRONTEND` y el secreto `POLICLOUD_API_KEY` según `contracts/configuracion-entorno.md`; confirmar que el autodespliegue de GitHub está desactivado en ambas aplicaciones de Policloud; recomendado: proteger `main` exigiendo que pasen las pruebas
- [ ] T051 [US6] Completar la sección "Publicación automática" de `docs/despliegue-policloud.md` (etapas, secretos necesarios, cómo leer el resultado en Actions y cómo reintentar con "Re-run jobs") (depende de T049, T050)
- [ ] T052 [US6] (manual) Validar los escenarios de `quickstart.md`: un pull request prueba y no publica; un push a `main` con cambio visible se publica y se ve en `<URL_FRONTEND>` (`/config.js` informa el SHA nuevo) en menos de 15 minutos; un push con una prueba rota no publica ni despliega y deja la versión anterior; dos push seguidos se procesan en orden (SC-007, SC-008) (depende de T051)

**Checkpoint**: US1 a US3 y US5 a US6 funcionan por separado.

---

## Phase 8: User Story 4 - Actualización de versiones y recuperación ante fallos (Priority: P3)

**Goal**: Publicar versiones nuevas sin perder datos y volver a una anterior en minutos; una publicación fallida no interrumpe la versión vigente.

**Independent Test**: `quickstart.md` "Volver a una versión anterior": ejecutar el workflow con una etiqueta anterior y verificar versión y datos.

### Tests for User Story 4 ⚠️

- [ ] T053 [P] [US4] Crear `scripts/pruebas/verificar-version.test.sh` con `curl` simulado: `scripts/verificar-version.sh` termina bien cuando `/health` y `/config.js` informan el SHA esperado, y falla tras el plazo cuando informan otro, cuando el backend responde `503` o cuando falta la redirección a HTTPS

### Implementation for User Story 4

- [ ] T054 [US4] Agregar a `.github/workflows/ci-cd.yml` el trigger `workflow_dispatch` con la entrada `etiqueta` y el job `restaurar`: verifica que ambas imágenes con esa etiqueta existen en GHCR, despliega backend y luego frontend con `scripts/desplegar-policloud.sh`, verifica con `scripts/verificar-version.sh` y no reconstruye ni ejecuta pruebas; comparte el grupo de concurrencia y el entorno `produccion` (FR-009) (depende de T049, T053)
- [ ] T055 [US4] (manual) En cada aplicación de Policloud configurar la verificación de salud (con `wget`, sobre `/health` en el backend y `/` en el frontend) y la actualización con `Parallelism 1`, `FailureAction rollback` y `Order start-first`, de modo que una versión que no pase el chequeo no reemplace a la vigente (FR-012)
- [ ] T056 [US4] Completar las secciones "Actualizar", "Volver a una versión anterior" (cómo elegir la etiqueta y ejecutar el workflow manual) y "Logs y diagnóstico" (logs en Policloud y en Actions, `/` y `/health` del backend) de `docs/despliegue-policloud.md`, con los fragmentos de configuración de T055 (depende de T054, T055)
- [ ] T057 [US4] (manual) Verificar desde el panel de Policloud que se ve el estado (en funcionamiento o detenido) de cada aplicación, que se pueden iniciar, detener y reiniciar, y que se consultan sus registros (FR-010, FR-011)
- [ ] T058 [US4] (manual) Simular una versión defectuosa (imagen con chequeo de salud fallido): comprobar que la versión anterior sigue sirviendo y que el pipeline termina en fallo visible; luego ejecutar el workflow manual con una etiqueta anterior y confirmar versión, datos intactos y tiempo total menor a 10 minutos (SC-005) (depende de T054, T055)

**Checkpoint**: las seis historias funcionan por separado.

---

## Phase 9: Polish & Cross-Cutting Concerns

- [ ] T059 [P] Actualizar `README.md` con las dos URLs publicadas, cómo levantar el proyecto con `docker compose` y el enlace a `docs/despliegue-policloud.md`
- [ ] T060 [P] Revisar la seguridad de `.github/workflows/ci-cd.yml`: permisos mínimos por job, secretos solo en `desplegar` y `restaurar` sobre `main`, enmascarado de valores sensibles, versiones de acciones fijadas por versión mayor y sin secretos para pull requests de forks
- [ ] T061 [P] (manual) Pedir a un integrante que publique el sistema desde cero siguiendo solo `docs/despliegue-policloud.md`, medir el tiempo (menor a 30 minutos, SC-004) y corregir la documentación con lo que falte
- [ ] T062 Ejecutar toda la suite: `cd backend && ./mvnw verify`, `cd frontend && npm test` y los scripts `humo-imagenes.sh`, `humo-persistencia.sh`, `buscar-secretos.sh` y `pruebas/*.test.sh`; corregir fallas
- [ ] T063 Ejecutar la validación completa de `specs/002-despliegue-policloud/quickstart.md` y registrar discrepancias
- [ ] T064 Verificar que la constitución quedó enmendada (infraestructura ya no PENDIENTE, versión y fecha actualizadas) y que el ADR y `docs/despliegue-policloud.md` son consistentes con ella (FR-013, FR-014)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: T001 y T003 primero; T002 y T004 en paralelo.
- **Foundational (Phase 2)**: depende de Setup; T005 tras T003; T006 en paralelo.
- **User Stories (Phase 3+)**: dependen de Foundational y se recomienda el orden US5 → US1 → US2 → US3 → US6 → US4:
  - US1 necesita las imágenes de US5.
  - US2 y US3 se validan sobre el entorno de US1.
  - US6 automatiza lo que US1 hizo a mano y necesita `scripts/humo-*.sh` de US5 a US3.
  - US4 extiende el workflow de US6.
- **Polish (Phase 9)**: depende de las historias deseadas.

### User Story Dependencies

- **US5 (P2)**: tras Foundational; sin otras historias.
- **US1 (P1)**: tras US5 (imágenes y configuración).
- **US2 (P1)**: tras US1 (entorno publicado) y US5 (scripts de humo).
- **US3 (P2)**: tras US5 y US1; extiende `humo-persistencia.sh` de US2.
- **US6 (P2)**: tras US5 (Dockerfiles, humo), US3 (`buscar-secretos.sh`) y US1 (aplicaciones en Policloud).
- **US4 (P3)**: tras US6 (workflow y script de despliegue).

### Within Each User Story

- Pruebas primero y verificar que fallan; luego repositorio → servicio → controlador (backend) o servicio → script → imagen (despliegue); las acciones (manual) siguen a los artefactos que usan.

## Parallel Opportunities

- Setup: T002 y T004.
- US5: pruebas T007 a T010; T011, T015, T016, T017, T019, T020 y T022 en archivos distintos.
- Las pruebas de cada historia marcadas [P] pueden correr en paralelo.
- Backend (T011 a T014) y frontend (T017 a T022) de US5 avanzan en paralelo.

### Parallel Example: User Story 5

```bash
# Pruebas de US5 en paralelo:
Task: "T007 EstadoControllerTest"
Task: "T008 CorsIT"
Task: "T009 configuracion.test.ts"
Task: "T010 scripts/humo-imagenes.sh"

# Artefactos de imágenes en paralelo:
Task: "T015 backend/Dockerfile"
Task: "T019 frontend/nginx/default.conf"
Task: "T020 frontend/docker/40-config-runtime.sh"
```

---

## Implementation Strategy

### MVP First (US5 y US1)

1. Phase 1 (T001 a T004) y Phase 2 (T005 a T006).
2. Phase 3: US5 (T007 a T024): imágenes y página de estado verificadas en local.
3. Phase 4: US1 (T025 a T031): primera publicación manual en Policloud.
4. **Detenerse y validar**: abrir las dos URLs desde otro equipo y ejecutar `scripts/verificar-version.sh`.

### Incremental Delivery

1. + US2: los flujos de `001` y la persistencia comprobados en producción.
2. + US3: administrador inicial, configuración obligatoria y ausencia de secretos.
3. + US6: publicación automática con pruebas como condición.
4. + US4: actualización y vuelta a versión anterior en minutos.
5. Polish (T059 a T064).

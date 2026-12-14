# Implementation Plan: Despliegue de Ulicut en Policloud

**Branch**: `002-despliegue-policloud` | **Date**: 2026-12-14 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/002-despliegue-policloud/spec.md`

## Summary

Publicar Ulicut en Policloud (instancia de Dokploy) como dos aplicaciones independientes, backend y
frontend, cada una con su imagen Docker (el frontend multistage) y su URL HTTPS, más un servicio
PostgreSQL con volumen persistente. El backend expone una página de verificación real de su estado y
el frontend sirve la SPA con configuración en tiempo de ejecución. Un workflow de GitHub Actions
prueba, publica las imágenes en GHCR con el SHA del commit y despliega por API de Policloud solo
cuando un push a `main` pasa todas las pruebas; permite volver a una versión anterior sin
reconstruir. Ver [research.md](research.md).

**Dependencias**: empaqueta la aplicación de `001-reserva-turnos` (y la de `003` cuando se
implemente); requiere la enmienda de la constitución que hoy deja la infraestructura como PENDIENTE
(FR-014).

## Technical Context

**Language/Version**: Dockerfile, YAML (GitHub Actions y Docker Compose), shell POSIX; las
aplicaciones son Java 21 (Spring Boot 3.x) y TypeScript/React 18 definidas en `001`

**Primary Dependencies**: Docker, GitHub Actions, GitHub Container Registry, nginx
(`nginx-unprivileged`, Alpine), API de Policloud (Dokploy), Traefik (proveído por la plataforma)

**Storage**: PostgreSQL 16 gestionado por Policloud con volumen persistente; las imágenes no
guardan datos

**Testing**: JUnit 5 (estado del backend y configuración obligatoria), Vitest (lectura de
`config.js`), script de humo con Docker Compose en CI, verificación posterior al despliegue contra
las URLs reales

**Target Platform**: Policloud (`https://policloud.ipm.edu.ar`), sobre Docker Swarm; cliente:
navegador

**Project Type**: despliegue de aplicación web (backend + frontend + base de datos)

**Performance Goals**: publicación completa tras un push en menos de 15 minutos (SC-007);
vuelta a versión anterior en menos de 10 minutos (SC-005); sitio visible en menos de 10 segundos
(SC-001)

**Constraints**: un único entorno (producción); solo HTTPS; ningún secreto en el repositorio ni en las
imágenes (SC-006); solo `main` publica y solo con pruebas en verde; el backend no arranca con
configuración obligatoria faltante; backend y frontend con imagen y URL propias

**Scale/Scope**: una réplica por aplicación; 2 imágenes, 1 base de datos, 1 workflow, 2 Dockerfiles,
1 documento de despliegue

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Evaluación | Estado |
|-----------|------------|--------|
| I. Idioma y nomenclatura en español | Página de estado, mensajes, variables `ULICUT_*`, documentación y ADR en español; palabras clave de Docker/YAML se mantienen | Cumple |
| II. Convención de nomenclatura | `EstadoController`, `EstadoService`, `EstadoRepository`; hooks/archivos del frontend en camelCase/PascalCase | Cumple |
| III. Capas y SOLID | La ruta de estado sigue Controller → Service → Repository; la lectura de `config.js` queda en `services/` del frontend | Cumple |
| IV. DRY | El mismo script de humo y las mismas imágenes se usan en local, CI y producción | Cumple |
| V. Pruebas (NON-NEGOTIABLE) | Pruebas del estado y de la configuración obligatoria, humo de imágenes en CI y verificación post-despliegue | Cumple |
| VI. Estructura y decisiones documentadas | ADR `0001-despliegue-policloud` y `docs/despliegue-policloud.md` | Cumple |
| VII. Gobernanza del modelo de datos | Sin cambios de esquema | No aplica |
| Pila tecnológica / infraestructura | Estado PENDIENTE: no se puede fijar Policloud, Docker, GHCR ni GitHub Actions sin enmienda | Requiere enmienda previa (primera tarea) |
| Modelo de permisos (deny-by-default) | `GET /` y `GET /health` son públicas por diseño y sin datos sensibles; todo lo demás sigue restringido | Cumple con excepción documentada |

**Re-evaluación post-diseño**: sin cambios. La única condición es completar la enmienda antes de
implementar; las excepciones están justificadas en Complexity Tracking.

## Project Structure

### Documentation (this feature)

```text
specs/002-despliegue-policloud/
├── plan.md              # Este archivo
├── research.md          # Fase 0
├── data-model.md        # Fase 1 (modelo de despliegue)
├── quickstart.md        # Fase 1
├── contracts/
│   ├── estado-backend.openapi.yaml
│   └── configuracion-entorno.md
└── tasks.md             # Fase 2 (/speckit-tasks; no creado por /speckit-plan)
```

### Source Code (repository root)

```text
.github/workflows/
└── ci-cd.yml                              # pruebas, humo, publicación y despliegue

backend/
├── Dockerfile                             # multistage: JDK 21 + Maven → JRE 21 Alpine, usuario sin privilegios
├── .dockerignore
├── src/main/java/ar/edu/ipm/ulicut/
│   ├── controller/EstadoController.java   # GET / (HTML) y GET /health (JSON)
│   ├── service/EstadoService.java
│   ├── repository/EstadoRepository.java   # SELECT 1
│   └── config/
│       ├── PropiedadesUlicut.java         # propiedades obligatorias validadas
│       └── SeguridadConfig.java           # modifica 001: rutas públicas de estado y CORS
├── src/main/resources/application-prod.properties
└── src/test/java/ar/edu/ipm/ulicut/
    ├── controller/EstadoControllerTest.java
    └── config/ConfiguracionObligatoriaTest.java

frontend/
├── Dockerfile                             # multistage: Node (construccion) → nginx-unprivileged (ejecucion)
├── .dockerignore
├── nginx/default.conf                     # SPA con fallback a index.html y cabeceras de seguridad
├── docker/40-config-runtime.sh            # genera /config.js; falla sin API_URL
├── public/config.js                       # valores de desarrollo local
├── src/services/configuracion.ts          # lee window.__CONFIG__
└── tests/configuracion.test.ts

docker-compose.yml                         # local y verificación de humo (db + backend + frontend)
.env.example                               # solo valores de ejemplo
scripts/humo-imagenes.sh                   # verificaciones de humo
scripts/verificar-version.sh               # espera a que una URL informe el SHA esperado

docs/
├── despliegue-policloud.md                # publicar, actualizar, volver atrás, logs (FR-013)
└── adr/0001-despliegue-policloud.md       # decisión de infraestructura (Principio VI)

.specify/memory/constitution.md            # enmienda de infraestructura (FR-014)
```

**Structure Decision**: se mantiene la estructura `backend/` + `frontend/` de `001` y se agregan en la
raíz los elementos de despliegue (`.github/workflows`, `docker-compose.yml`, `scripts/`, `docs/`).
Cada componente es dueño de su Dockerfile.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Docker, GHCR, GitHub Actions y nginx fuera de la pila de la constitución | Son la forma de cumplir FR-015, FR-018 y FR-020 (imágenes propias, multistage, despliegue desde GitHub) | Construir y desplegar a mano o con el autodespliegue de la plataforma no permite exigir pruebas en verde ni volver atrás rápido |
| Rutas públicas `GET /` y `GET /health` | La spec exige una página de verificación accesible desde la URL del backend y la plataforma necesita un chequeo de salud | Protegerlas impediría la verificación pública y el rollback automático; no devuelven datos sensibles |
| Dos imágenes y dos dominios en lugar de uno | FR-015 y la User Story 5 piden componentes independientes con URL propia | Servir el frontend desde el backend acopla actualizaciones; implica además CORS configurado en vez de un único origen |

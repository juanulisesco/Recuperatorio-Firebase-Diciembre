# Investigación (Fase 0): Despliegue de Ulicut en Policloud

Policloud (`https://policloud.ipm.edu.ar`) muestra la pantalla de acceso de **Dokploy**, una
plataforma de despliegue sobre Docker (Swarm + Traefik). Las decisiones se apoyan en su
documentación oficial (auto deploy, tipos de build, rollbacks). No quedan `NEEDS CLARIFICATION`
abiertos; lo que depende de la configuración concreta de la instancia se lista como verificación
previa en [quickstart.md](quickstart.md).

## D1. Modelo de servicios en Policloud

- **Decisión**: un proyecto "Ulicut" con tres servicios: (1) PostgreSQL 16 gestionado por la
  plataforma con volumen persistente, (2) aplicación `ulicut-backend` y (3) aplicación
  `ulicut-frontend`, estas dos de tipo "imagen Docker" tomada de un registro, cada una con su
  dominio con HTTPS.
- **Justificación**: FR-001, FR-003 y FR-015 (componentes independientes con imagen y URL propias).
- **Alternativa**: un único Docker Compose con todo: acopla reinicios y actualizaciones, contra el
  objetivo de la User Story 5.

## D2. Imágenes Docker

- **Decisión**: un `Dockerfile` por componente (`backend/Dockerfile`, `frontend/Dockerfile`), ambos
  multistage.
  - Backend: etapa de compilación con JDK 21 y Maven; etapa final con JRE 21 Alpine, usuario sin
    privilegios y `HEALTHCHECK`.
  - Frontend (FR-018): etapa `construccion` con Node LTS que ejecuta `npm ci` y `npm run build`;
    etapa final con `nginx-unprivileged` (Alpine) que solo recibe la carpeta compilada y la
    configuración de nginx; sin Node, sin código fuente ni `node_modules`.
- **Justificación**: imagen final mínima y sin herramientas de compilación; procesos sin root.
- **Alternativas**: tipo de build "Nixpacks/Railpack/Static" de la plataforma: no cumple la
  exigencia de un Dockerfile multistage propio y dificulta reproducir la imagen en CI.

## D3. Registro y etiquetado de imágenes

- **Decisión**: GitHub Container Registry (`ghcr.io/<propietario>/ulicut-backend` y
  `ulicut-frontend`), con etiqueta inmutable `<sha del commit>` y `latest`. Policloud descarga
  con un token de solo lectura de paquetes.
- **Justificación**: el repositorio ya está en GitHub; las imágenes quedan guardadas por commit, lo
  que permite volver a una versión anterior sin reconstruir (FR-009, SC-005). Las imágenes no
  contienen secretos (la configuración llega por variables de entorno).
- **Alternativas**: Docker Hub (cuenta y límites externos adicionales); construir en Policloud desde
  el repositorio (no permite un portón de pruebas ni rollback rápido).

## D4. Pipeline: GitHub Actions con portón de pruebas

- **Decisión**: un workflow `.github/workflows/ci-cd.yml` que:
  1. En cada push y pull request: pruebas del backend (`./mvnw verify`, Testcontainers),
     pruebas y compilación del frontend (`npm ci`, `npm test`, `npm run build`) y verificación de
     que ambas imágenes se construyen y arrancan (script de humo con Docker Compose).
  2. Solo en push a `main` y si todo lo anterior pasó: construir y publicar las dos imágenes
     (`sha` y `latest`) y desplegar en Policloud.
  3. Despliegue coordinado: primero backend, espera a que `/health` informe la versión nueva;
     luego frontend, y verifica `config.js` con la versión nueva. Si el backend no responde en el
     plazo, el job falla y no se despliega el frontend.
  4. `concurrency` con un grupo único de despliegue y sin cancelar en curso: dos push seguidos se
     procesan en orden y queda una única versión coherente.
- **Justificación**: FR-020 a FR-023. La opción de autodespliegue de GitHub de la plataforma
  despliega en cada push sin esperar pruebas, lo que contradice FR-021; por eso se deja desactivada.
- **Seguridad del pipeline**: permisos mínimos por job (`contents: read`; `packages: write` solo al
  publicar), secretos solo en el job de despliegue sobre `main` (entorno `produccion` de GitHub),
  versiones de acciones fijadas por versión mayor, sin secretos para pull requests de forks.

## D5. Cómo se despliega en Policloud

- **Decisión**: el job de despliegue llama a la API de Policloud con una clave de API: fija la imagen
  `ghcr.io/...:<sha>` de la aplicación y ejecuta el despliegue. La clave, la URL de Policloud y los
  identificadores de aplicación son secretos del entorno `produccion` de GitHub.
- **Justificación**: el despliegue por API está pensado para integrarse con CI/CD según la
  documentación de la plataforma. Los nombres exactos de los endpoints (por ejemplo,
  `application.deploy`) se confirman contra la documentación de la propia instancia al
  implementar (ver verificaciones previas).
- **Alternativa**: webhook de Docker Hub (solo disponible para Docker Hub, no para GHCR).

## D6. Volver a una versión anterior y fallas de despliegue

- **Decisión**:
  - Rollback manual (FR-009): el workflow admite ejecución manual (`workflow_dispatch`) con la
    etiqueta de una versión ya publicada; despliega esa imagen sin reconstruir ni ejecutar pruebas.
  - Rollback automático (FR-012): en la configuración de cada aplicación se define `HEALTHCHECK`
    efectivo, actualización con `order: start-first` y `FailureAction: rollback`, de modo que si la
    nueva versión no pasa el chequeo de salud, la plataforma mantiene/restaura la versión anterior.
  - Los datos no se tocan en ningún rollback: viven en el volumen de PostgreSQL.
- **Justificación**: SC-005 (menos de 10 minutos, sin pérdida de datos) y FR-012.
- **Limitación conocida**: las migraciones de base de datos son solo hacia adelante; una versión
  anterior del backend debe ser compatible con el esquema vigente, por lo que las migraciones deben
  ser compatibles hacia atrás (agregar, no eliminar/renombrar, en un mismo despliegue).

## D7. Página de verificación del backend (FR-016, FR-017)

- **Decisión**: el backend expone `GET /` (página HTML en español: "Ulicut backend: funcionando
  correctamente" o "problema de conexión con los datos") y `GET /health` (JSON con `estado` y
  `version`, usado por el `HEALTHCHECK`). Ambas hacen una comprobación real de acceso a PostgreSQL
  (`SELECT 1`), devuelven `200` si funciona y `503` si no, y no incluyen credenciales ni parámetros
  internos. Son las únicas rutas públicas además de registro e inicio de sesión de `001`.
- **Justificación**: la spec exige que solo diga "correcto" si puede operar con sus datos.
- **Alternativa**: Spring Boot Actuator: agrega una dependencia fuera de la pila (enmienda
  adicional) y expone más información de la necesaria.

## D8. Frontend: configuración en tiempo de ejecución (FR-019)

- **Decisión**: la SPA lee `/config.js` (`window.__CONFIG__ = { API_URL, VERSION }`). En el contenedor,
  un script de arranque de nginx genera ese archivo desde las variables `API_URL` y `VERSION` y
  **falla el arranque si `API_URL` falta**. En desarrollo, `public/config.js` apunta a
  `http://localhost:8080/api`.
- **Justificación**: la misma imagen sirve para cualquier entorno sin reconstruir; las variables de
  Vite se incrustan en tiempo de compilación y obligarían a una imagen por entorno.
- **CORS**: como frontend y backend tienen dominios distintos, el backend permite solo el origen
  configurado en `ULICUT_CORS_ORIGENES` (nunca `*`).

## D9. Configuración y secretos

- **Decisión**: toda la configuración del entorno publicado vive en las variables de entorno de cada
  aplicación en Policloud (backend: base de datos, `ULICUT_JWT_SECRETO`, administrador inicial,
  orígenes CORS, versión; frontend: `API_URL`). El repositorio solo contiene `.env.example` con
  valores de ejemplo. El backend valida las propiedades obligatorias al arrancar
  (`@ConfigurationProperties` validadas) y no inicia si falta alguna, nombrando la propiedad
  faltante, sin mostrar valores (FR-005, FR-008).
- **Alternativa**: variables con valores por defecto: arriesga iniciar un sistema inseguro.

## D10. Base de datos y datos persistentes (FR-003)

- **Decisión**: servicio PostgreSQL de Policloud con volumen persistente; el backend la alcanza por
  la red interna del proyecto. Flyway aplica las migraciones al arrancar el backend. Los backups
  automáticos se configuran solo si Policloud ofrece destino de respaldo (Assumptions de la spec).
- **Justificación**: la persistencia no depende de las imágenes de las aplicaciones, por lo que
  actualizar o volver atrás no pierde datos.

## D11. HTTPS (FR-004)

- **Decisión**: cada dominio se publica con HTTPS y redirección automática desde HTTP, gestionado por
  el proxy de la plataforma (Traefik) con certificado automático. nginx agrega cabeceras de
  seguridad (`X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`).
- **Verificación previa**: tipo de certificado disponible para el dominio institucional.

## D12. Pruebas (Principio V)

- **Decisión**: JUnit para `EstadoService`/`EstadoController` (200 con datos, 503 sin ellos, sin
  información sensible) y para el arranque fallido con configuración faltante; Vitest para la lectura
  de `config.js`; en CI, un script de humo con Docker Compose que verifica: backend `/health` y `/`
  responden `200`; el contenedor del frontend sirve la SPA y `config.js`; el frontend falla sin
  `API_URL`; la imagen del frontend no contiene Node (`command -v node` falla) ni código fuente.

## D13. Documentación y gobierno (FR-013, FR-014)

- **Decisión**: `docs/despliegue-policloud.md` (en español) con publicación inicial, actualización,
  rollback, logs y diagnóstico; ADR `docs/adr/0001-despliegue-policloud.md`; y enmienda de la
  constitución que reemplaza el estado PENDIENTE de infraestructura por: Policloud (Dokploy), Docker
  multistage, GHCR y GitHub Actions (versión 1.1.0, MINOR), a la vez que se incorporan las
  dependencias indicadas por los planes de `001` y `003`.

## D14. Fuera de alcance (según la spec)

Entornos de preproducción, alta disponibilidad, escalado automático, SLA, monitoreo avanzado y
backups obligatorios.

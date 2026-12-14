# Guía de validación: Despliegue de Ulicut en Policloud

Valida de punta a punta las seis historias de `spec.md`. Contratos:
[contracts/estado-backend.openapi.yaml](contracts/estado-backend.openapi.yaml) y
[contracts/configuracion-entorno.md](contracts/configuracion-entorno.md). Estados y reglas:
[data-model.md](data-model.md).

## Verificaciones previas (las confirma el responsable de Policloud)

- Acceso con credenciales a `https://policloud.ipm.edu.ar` y permiso para crear proyecto, base de
  datos, aplicaciones y dominios.
- Dos direcciones web asignadas con HTTPS: `<URL_FRONTEND>` y `<URL_BACKEND>`.
- Clave de API para desplegar; confirmar en la documentación de la propia instancia los nombres de
  los endpoints de "fijar imagen" y "desplegar" que usa el workflow.
- Policloud puede descargar imágenes de `ghcr.io` (registro con token de solo lectura de paquetes).
- El volumen persistente de la base de datos está habilitado.
- Visibilidad y permisos del repositorio en GitHub (necesarios para el entorno `produccion` y Actions).

## Validación local (antes de publicar)

Requisitos: Docker y Docker Compose. Copiar `.env.example` a `.env` y completar valores locales.

```bash
docker compose up --build -d
./scripts/humo-imagenes.sh        # verificaciones de humo (ver abajo)
docker compose down
```

El script de humo debe confirmar:

1. Backend: `GET http://localhost:8080/health` devuelve `200` con `{"estado":"ok", ...}` y
   `GET http://localhost:8080/` muestra la página "funcionando correctamente".
2. Con la base detenida (`docker compose stop db`): `/health` devuelve `503` y la página indica
   problema (FR-017); sin credenciales ni parámetros en la respuesta.
3. Backend sin `ULICUT_JWT_SECRETO` (o sin otra obligatoria): el contenedor termina con error que
   nombra la variable faltante (FR-008).
4. Frontend: `GET http://localhost:8081/` sirve la SPA y `GET /config.js` contiene `API_URL`; sin
   `API_URL` el contenedor termina con error.
5. La imagen del frontend no contiene Node ni código fuente (`docker run --rm --entrypoint sh <imagen> -c 'command -v node'` falla) (FR-018).

Pruebas automatizadas: `cd backend && ./mvnw verify` y `cd frontend && npm test`.

## Publicación inicial en Policloud (User Stories 1, 2, 3 y 5)

Seguir `docs/despliegue-policloud.md`, que resume:

1. Crear el proyecto y el servicio PostgreSQL 16 con volumen persistente.
2. Crear las aplicaciones `ulicut-backend` y `ulicut-frontend` (origen: imagen de GHCR), con sus
   variables según el contrato, su dominio con HTTPS y el autodespliegue de GitHub desactivado.
3. Configurar en cada aplicación la verificación de salud y la actualización con
   `start-first` y rollback automático.
4. Crear el entorno `produccion` en GitHub con las variables y secretos del contrato.
5. Hacer push a `main` y observar la ejecución en GitHub Actions.

Comprobaciones tras el primer despliegue:

```bash
curl -i https://<URL_BACKEND>/health     # 200, {"estado":"ok","version":"<sha>"}
curl -i https://<URL_BACKEND>/           # 200, página de verificación en español
curl -i https://<URL_FRONTEND>/          # 200, sitio de Ulicut
curl -s https://<URL_FRONTEND>/config.js # API_URL del backend y VERSION = sha
curl -i http://<URL_FRONTEND>/           # redirección a HTTPS (FR-004)
```

Funcionalidad: en `https://<URL_FRONTEND>` iniciar sesión con la cuenta de administrador inicial,
crear un peluquero, registrar un cliente y reservar un turno (flujos de `001`); verificar el turno
en la agenda y el panel. Reiniciar la aplicación backend desde Policloud y confirmar que usuarios y
turnos siguen (FR-003). Reiniciar de nuevo y verificar que no aparece un segundo administrador
(FR-007). Un cliente que abre `/admin/...` es rechazado.

## Publicación automática (User Story 6)

1. Cambiar un texto visible del frontend, hacer push a una rama distinta de `main` y abrir un pull
   request: el workflow corre pruebas y no publica nada (FR-022).
2. Fusionar a `main`: el workflow prueba, publica imágenes con el SHA, despliega backend y luego
   frontend, y termina en éxito; el cambio se ve en `<URL_FRONTEND>` en menos de 15 minutos (SC-007)
   y `/config.js` informa el SHA nuevo.
3. Hacer push a `main` de un cambio que rompa una prueba: el workflow falla, no publica ni despliega y
   la versión anterior sigue sirviendo (FR-021, SC-008). El motivo se ve en la pestaña Actions
   (FR-023).

## Volver a una versión anterior (User Story 4)

1. En GitHub Actions ejecutar manualmente el workflow indicando la etiqueta (SHA) de una versión
   ya publicada.
2. Confirmar que `/health` y `/config.js` informan ese SHA y que los datos siguen intactos; el
   proceso debe llevar menos de 10 minutos (SC-005).
3. Simular una versión defectuosa (imagen cuyo chequeo de salud falle): la plataforma debe conservar
   la versión anterior sirviendo (FR-012) y el pipeline debe terminar en fallo visible.

## Casos de borde

- Dos push seguidos a `main`: se procesan en orden y queda una única versión coherente.
- Clave de API o token inválido: el despliegue falla de forma visible sin publicar.
- Policloud no disponible durante el push: el despliegue falla visiblemente y puede reintentarse con
  "Re-run jobs" sin nuevo commit.
- Buscar credenciales en el repositorio y en las imágenes: no debe haber ninguna (SC-006).

## Criterios de la spec cubiertos

SC-001 a SC-003 con la publicación inicial; SC-004 siguiendo solo `docs/despliegue-policloud.md`
desde cero; SC-005 con el rollback manual; SC-006 con la búsqueda de credenciales; SC-007 y SC-008
con la publicación automática; SC-009 abriendo la URL del backend.

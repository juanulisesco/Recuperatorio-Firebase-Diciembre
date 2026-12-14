# Contrato de configuración del entorno

Define qué variables y secretos necesita cada pieza. Nunca se guardan en el repositorio; el archivo
`.env.example` solo trae valores de ejemplo. Las marcadas como secreto no deben aparecer en logs,
imágenes ni respuestas de la API.

## Backend (variables de entorno de la aplicación en Policloud)

| Variable | Obligatoria | Secreto | Descripción |
|----------|-------------|---------|-------------|
| `SPRING_PROFILES_ACTIVE` | Sí | No | `prod` en Policloud |
| `SPRING_DATASOURCE_URL` | Sí | No | `jdbc:postgresql://<host interno de la base>:5432/ulicut` |
| `SPRING_DATASOURCE_USERNAME` | Sí | No | Usuario de la base |
| `SPRING_DATASOURCE_PASSWORD` | Sí | Sí | Contraseña de la base |
| `ULICUT_JWT_SECRETO` | Sí | Sí | Clave de firma de tokens (32 bytes o más, aleatoria) |
| `ULICUT_ADMIN_EMAIL` | Sí | No | Email de la cuenta de administrador inicial |
| `ULICUT_ADMIN_CONTRASENIA` | Sí | Sí | Contraseña del administrador inicial (mínimo 8 caracteres) |
| `ULICUT_ADMIN_NOMBRE` / `ULICUT_ADMIN_APELLIDO` | No | No | Por defecto `Administrador` / `Ulicut` |
| `ULICUT_CORS_ORIGENES` | Sí | No | Origen del frontend, p. ej. `https://<URL_FRONTEND>` (nunca `*`) |
| `ULICUT_VERSION` | No | No | SHA del commit; la imagen la fija en la construcción (`desconocida` si falta) |

Comportamiento: si falta una variable obligatoria, el backend no arranca y el mensaje indica el nombre
de la propiedad faltante, sin mostrar valores.

## Frontend (variables de entorno de la aplicación en Policloud)

| Variable | Obligatoria | Secreto | Descripción |
|----------|-------------|---------|-------------|
| `API_URL` | Sí | No | URL base de la API, p. ej. `https://<URL_BACKEND>/api` |
| `VERSION` | No | No | SHA del commit; la imagen la fija en la construcción |

Comportamiento: el contenedor genera `/config.js` con estos valores al arrancar. Si falta `API_URL`,
el contenedor termina con error y mensaje claro. No hay secretos en el frontend (todo lo servido es
público).

## Base de datos (servicio PostgreSQL de Policloud)

| Dato | Secreto | Descripción |
|------|---------|-------------|
| Base `ulicut`, usuario y contraseña | Contraseña sí | Creados al dar de alta el servicio; la contraseña solo vive en Policloud |
| Volumen persistente | No | Debe estar habilitado; garantiza FR-003 |

## GitHub (entorno `produccion` de Actions)

| Nombre | Tipo | Descripción |
|--------|------|-------------|
| `POLICLOUD_URL` | Variable | `https://policloud.ipm.edu.ar` |
| `POLICLOUD_API_KEY` | Secreto | Clave de API de la cuenta de Policloud usada solo para desplegar |
| `POLICLOUD_ID_APP_BACKEND` | Variable | Identificador de la aplicación backend |
| `POLICLOUD_ID_APP_FRONTEND` | Variable | Identificador de la aplicación frontend |
| `URL_BACKEND` | Variable | Dirección pública del backend (para verificar `/health`) |
| `URL_FRONTEND` | Variable | Dirección pública del frontend (para verificar `/config.js`) |

`GITHUB_TOKEN` (automático) publica las imágenes en GHCR. Policloud descarga las imágenes con un
token de solo lectura de paquetes configurado en su registro, que no se guarda en GitHub.

## Ejecución local y en CI

`.env.example` (versionado, sin secretos reales) alimenta `docker-compose.yml`; el archivo `.env`
real está ignorado por Git.

# Despliegue en Policloud

Guía para publicar Ulicut en `https://policloud.ipm.edu.ar` (instancia de Dokploy). Se completa por
etapas: base de datos, backend y frontend. No guardar acá contraseñas ni tokens.

## 1. Base de datos (PostgreSQL)

Servicio PostgreSQL gestionado por Policloud con volumen persistente. Los datos viven en el volumen,
no en las imágenes de las aplicaciones: reiniciar o volver a publicar el backend no los borra.

### Datos del servicio

| Dato | Valor |
|------|-------|
| Proyecto | `ulicut` |
| Nombre del servicio | `ulicut-db` |
| App Name (nombre interno) | `ulicut-db` (Policloud le agrega un sufijo; el nombre final es el "Internal Host") |
| Imagen | `postgres:16` |
| Base de datos | `ulicut` |
| Usuario | `ulicut` |
| Contraseña | generada por el equipo; solo se guarda en Policloud y en un gestor de contraseñas |
| Puerto externo | ninguno (la base no se expone a Internet) |

El usuario del servicio es superusuario de su base, lo que permite que la migración `V3` ejecute
`CREATE EXTENSION btree_gist`.

### Pasos en Policloud

1. Generar una contraseña fuerte en tu terminal: `openssl rand -base64 24`.
2. **Projects → Create Project**: nombre `ulicut`.
3. Dentro del proyecto: **Create Service → Database → PostgreSQL** con los datos de la tabla.
   Cambiar la imagen por defecto a `postgres:16`.
4. Guardar y presionar **Deploy**. Esperar el estado "Running".
5. En la pestaña **General** anotar el **Internal Host** (por ejemplo `ulicut-db-abc123`) y el puerto
   interno (5432). Dejar vacío **External Port**.
6. (Opcional) En **Backups**, configurar un destino S3 y una programación diaria si Policloud lo ofrece.

### Verificación

En el servicio, pestaña **Terminal** (o **Logs**):

```bash
psql -U ulicut -d ulicut -c "select version();"
```

Debe responder `PostgreSQL 16.x`. Tras el primer despliegue del backend, las migraciones crean las
tablas:

```bash
psql -U ulicut -d ulicut -c "\dt"      # usuarios, servicios, turnos, tokens_revocados, horarios_excepcionales
psql -U ulicut -d ulicut -c "\dx"      # incluye btree_gist
```

### Cómo lo usa el backend

Variables de la aplicación `ulicut-backend` (ver `specs/002-despliegue-policloud/contracts/configuracion-entorno.md`):

```text
SPRING_DATASOURCE_URL=jdbc:postgresql://<Internal Host>:5432/ulicut
SPRING_DATASOURCE_USERNAME=ulicut
SPRING_DATASOURCE_PASSWORD=<la contraseña del servicio>
```

El backend y la base deben estar en el mismo proyecto de Policloud (misma red interna).

Notas del servicio creado: usa PostgreSQL 18.7. La suite de pruebas del backend (107 tests) también se
ejecutó contra PostgreSQL 18.7 y pasa; Flyway 11 muestra el aviso "support has not been tested" (la
última versión que prueba es la 17), que no impide migrar. Si en algún momento falla una migración
por la versión, la alternativa es recrear el servicio con `postgres:16`.

Persistencia: la imagen de PostgreSQL 18 cambió la ruta de datos. Tras el primer despliegue del
backend, hacer **Deploy** del servicio de base de datos (recrea el contenedor) y comprobar con
`psql -U ulicut -d ulicut -c "\dt"` que las tablas siguen; si desaparecen, el volumen no está
montado en la ruta correcta (revisar en **Advanced → Volumes**).

## 2. Pipeline: GitHub Actions + GHCR + Policloud

Como Policloud no puede conectarse a GitHub, las imágenes se construyen en GitHub Actions y Policloud
solo las descarga y las ejecuta.

```text
push a main -> pruebas -> construir imagen -> publicar en ghcr.io (etiqueta = sha corto) -> API de Policloud: fijar imagen + desplegar -> esperar a que la versión nueva responda
```

| Componente | Repositorio | Workflow | Imagen |
|------------|-------------|----------|--------|
| Backend | `Recuperatorio-Firebase-Diciembre` | `.github/workflows/backend.yml` | `ghcr.io/juanulisesco/ulicut-backend:<sha>` |
| Frontend | `Recuperatorio-Firebase-Front` | `.github/workflows/ci-cd.yml` | `ghcr.io/juanulisesco/ulicut-frontend:<sha>` |

- En pull requests solo se prueba y se construye (no se publica ni se despliega).
- Una versión que no pasa las pruebas no se publica.
- La versión (sha corto de 7 caracteres) se incrusta en la imagen: el backend la informa en `/health` y
  el frontend en `/config.js`. El pipeline espera hasta 10 minutos a que aparezca; si no aparece, falla.
- Despliegue de a un componente por vez (cola, sin cancelar el que está en curso).
- Orden recomendado cuando un cambio toca ambos: publicar primero el backend y después el frontend.
  El pipeline del frontend no despliega si el backend no responde en `/health`.

### Configuración única en GitHub (en cada repositorio)

1. **Settings -> Environments -> New environment**: `produccion`.
2. En ese entorno, **Variables**:

   | Variable | Valor | Repositorio |
   |----------|-------|-------------|
   | `POLICLOUD_URL` | `https://policloud.ipm.edu.ar` (sin barra final) | ambos |
   | `POLICLOUD_APP_BACKEND` | id de la aplicación `ulicut-backend` | backend |
   | `POLICLOUD_APP_FRONTEND` | id de la aplicación `ulicut-frontend` | frontend |
   | `URL_BACKEND` | `https://<dirección del backend>` | ambos |
   | `URL_FRONTEND` | `https://<dirección del frontend>` | frontend |

3. En ese entorno, **Secrets**: `POLICLOUD_API_KEY` (clave de API de Policloud).
4. Recomendado: en el entorno `produccion`, limitar las ramas de despliegue a `main`.

El id de una aplicación está en su URL dentro de Policloud
(`.../application/<applicationId>`) o en la respuesta de `application.search`.

### Clave de API de Policloud

En Policloud: `/dashboard/settings/profile` -> **API/CLI Keys** -> **Generate New Key**. Si no aparece
esa opción, un administrador debe habilitarla. La clave se guarda solo como secreto de GitHub.

### Visibilidad de las imágenes (una vez)

La primera vez que se publica, GitHub crea el paquete como privado. En
**GitHub -> perfil -> Packages -> `ulicut-backend` -> Package settings -> Change visibility -> Public**
(ídem `ulicut-frontend`). Las imágenes no contienen secretos: la configuración llega por variables de
entorno. Alternativa privada: crear un token clásico con `read:packages` y cargarlo como usuario y
contraseña en el registro de Policloud.

### Volver a una versión anterior

**Actions -> (workflow) -> Run workflow** con la etiqueta (sha corto) de una versión ya publicada. Fija esa
imagen y la despliega sin reconstruir ni probar. Los datos no se tocan: viven en el volumen de PostgreSQL.
Las migraciones solo avanzan: una versión anterior del backend debe ser compatible con el esquema vigente.

## 3. Backend (`ulicut-backend`)

Imagen multistage (`backend/Dockerfile`): JDK 21 + Maven compilan; JRE 21 Alpine ejecuta con un
usuario sin privilegios.

### Crear la aplicación en Policloud (una vez)

1. Publicar una primera imagen: subir el código a `main` y esperar que el workflow termine hasta
   "imagen" (el despliegue fallará hasta que la aplicación exista y se configure; es esperado).
2. Hacer público el paquete `ulicut-backend` (ver arriba).
3. En el proyecto `ulicut`: **Create Service -> Application**, nombre `ulicut-backend`.
4. **Provider -> Docker**: imagen `ghcr.io/juanulisesco/ulicut-backend:latest` (el pipeline la cambia
   por la etiqueta de cada versión). Sin usuario ni contraseña si el paquete es público.
5. **Environment** (variables de abajo) y **Domains**: dominio con HTTPS, puerto 8080.
6. **Deploy**. Anotar el id de la aplicación en la variable `POLICLOUD_APP_BACKEND` de GitHub.

### Variables de entorno (pestaña Environment)

```text
SPRING_DATASOURCE_URL=jdbc:postgresql://recuperatoriofirebase-bdd-suqczq:5432/ulicut
SPRING_DATASOURCE_USERNAME=ulicut
SPRING_DATASOURCE_PASSWORD=<la contraseña de la base>
ULICUT_JWT_SECRETO=<cadena aleatoria de 32 caracteres o más: openssl rand -base64 48>
ULICUT_ADMIN_EMAIL=<email del dueño>
ULICUT_ADMIN_CONTRASENIA=<contraseña del administrador, mínimo 8 caracteres>
ULICUT_CORS_ORIGENES=https://<dirección del frontend>
```

Opcionales: `ULICUT_ADMIN_NOMBRE` y `ULICUT_ADMIN_APELLIDO`. `ULICUT_VERSION` la fija la imagen; no
definirla en Policloud. Sin alguna de las obligatorias el backend no arranca y el log nombra la
propiedad faltante.

### Verificación

- `https://<dirección del backend>/` muestra "Ulicut backend: funcionando correctamente".
- `https://<dirección del backend>/health` devuelve `{"estado":"ok","version":"<sha>"}`. Si no llega a la
  base devuelve 503 y la página lo indica.
- Swagger no está disponible en producción (solo con el perfil `dev`).
- En el log de arranque aparece "Cuenta de administrador inicial creada" la primera vez.

## 4. Frontend (`ulicut-frontend`)

Imagen multistage (`Dockerfile` del repositorio del frontend): Node compila; la imagen final es
`nginx-unprivileged` con solo la carpeta compilada. Al arrancar genera `/config.js` desde las variables
`API_URL` y `VERSION`; si falta `API_URL` o tiene un formato inválido, el contenedor no arranca.

### Crear la aplicación en Policloud (una vez)

1. Publicar una primera imagen desde el repositorio del frontend y hacer público el paquete
   `ulicut-frontend`.
2. **Create Service -> Application**, nombre `ulicut-frontend`; **Provider -> Docker**:
   `ghcr.io/juanulisesco/ulicut-frontend:latest`.
3. **Environment**: `API_URL=https://<dirección del backend>/api`.
4. **Domains**: dominio con HTTPS, puerto 8080.
5. **Deploy**. Anotar el id en `POLICLOUD_APP_FRONTEND` y la dirección en `URL_FRONTEND` (GitHub).
6. Volver al backend y fijar `ULICUT_CORS_ORIGENES=https://<dirección del frontend>`; redesplegar.

### Verificación

- `https://<dirección del frontend>/` carga la aplicación y `/config.js` muestra `API_URL` y la versión.
- Iniciar sesión y reservar un turno de punta a punta.

## 5. Recuperación automática (opcional)

En cada aplicación: **Advanced -> Cluster Settings -> Swarm Settings**.

- Health Check (backend): `{"Test":["CMD","wget","-q","--spider","http://localhost:8080/health"],"Interval":30000000000,"Timeout":10000000000,"StartPeriod":90000000000,"Retries":3}`
- Health Check (frontend): igual con `http://127.0.0.1:8080/` y `StartPeriod` de `10000000000`.
- Update Config (ambas): `{"Parallelism":1,"Delay":10000000000,"FailureAction":"rollback","Order":"start-first"}`

Con esto, una versión que no pasa el chequeo de salud no reemplaza a la anterior.

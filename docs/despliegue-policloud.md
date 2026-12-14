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

## 2. Backend (`ulicut-backend`)

Aplicación que Policloud construye desde GitHub con `backend/Dockerfile` (multistage: JDK 21 + Maven
para compilar, JRE 21 Alpine para ejecutar, usuario sin privilegios). Un push a `main` la vuelve a
construir y publicar si el autodespliegue está activo.

### Configuración en Policloud

| Campo | Valor |
|-------|-------|
| Nombre | `ulicut-backend` |
| Fuente | GitHub, repositorio `juanulisesco/Recuperatorio-Firebase-Diciembre`, rama `main` |
| Tipo de build | Dockerfile |
| Dockerfile Path | `backend/Dockerfile` |
| Docker Context Path | `backend` |
| Puerto | 8080 |
| Dominio | el que asigne Policloud, con HTTPS, apuntando al puerto 8080 |
| Auto Deploy | activado |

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

Opcionales: `ULICUT_ADMIN_NOMBRE`, `ULICUT_ADMIN_APELLIDO` y `ULICUT_VERSION`. Sin alguna de las
obligatorias el backend no arranca y el log nombra la propiedad faltante.

### Verificación

- `https://<dirección del backend>/` muestra "Ulicut backend: funcionando correctamente".
- `https://<dirección del backend>/health` devuelve `{"estado":"ok","version":"..."}`. Si no llega a la
  base devuelve 503 y la página lo indica.
- Swagger no está disponible en producción (solo con el perfil `dev`).
- En el log de arranque aparece "Cuenta de administrador inicial creada" la primera vez.

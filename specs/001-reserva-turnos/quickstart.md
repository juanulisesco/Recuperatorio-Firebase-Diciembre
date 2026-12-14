# Guía de validación: Reserva de Turnos para Peluquería

Valida de punta a punta las cinco historias de usuario. Contrato en
[contracts/reserva-turnos.openapi.yaml](contracts/reserva-turnos.openapi.yaml); reglas y entidades
en [data-model.md](data-model.md).

## Requisitos previos

- JDK 21, Node.js LTS y Docker (PostgreSQL local y pruebas con Testcontainers).
- Variables de entorno del backend (no se guardan en el repositorio):

  ```bash
  export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ulicut
  export SPRING_DATASOURCE_USERNAME=ulicut
  export SPRING_DATASOURCE_PASSWORD=<contraseña local>
  export ULICUT_JWT_SECRETO=<cadena aleatoria de 32 bytes o más>
  export ULICUT_ADMIN_EMAIL=dueno@ulicut.local
  export ULICUT_ADMIN_CONTRASENIA=<contraseña del administrador>
  ```

- Base local: `docker run -d --name ulicut-db -e POSTGRES_DB=ulicut -e POSTGRES_USER=ulicut -e POSTGRES_PASSWORD=<contraseña local> -p 5432:5432 postgres:16`

## Arranque

```bash
cd backend && ./mvnw spring-boot:run     # API en http://localhost:8080 (migraciones V1 y V2 automáticas)
cd frontend && npm install && npm run dev # SPA en http://localhost:5173
```

Con `$BASE=http://localhost:8080/api` y un `$FECHA` de lunes a sábado futuro (`YYYY-MM-DD`).

## Pruebas automatizadas

```bash
cd backend && ./mvnw verify    # unitarias + integración (PostgreSQL con Testcontainers)
cd frontend && npm test        # Vitest + React Testing Library
```

## Escenarios manuales

1. **Registro e inicio de sesión (US1)**
   - `POST $BASE/clientes` con nombre, apellido, email y contraseña: `201`, `esPeluquero=false`, `esAdmin=false`.
   - Repetir el mismo email: `409 EMAIL_DUPLICADO`. Enviar `"esPeluquero":true` no tiene efecto (el campo se ignora o se rechaza).
   - `POST $BASE/sesiones` con credenciales correctas: `200` con `token`; con contraseña errónea y con email inexistente: `401 CREDENCIALES_INVALIDAS` con el mismo mensaje.
   - El inicio de sesión del administrador (variables `ULICUT_ADMIN_*`) devuelve `esAdmin=true`.
2. **Alta de peluqueros (US5)**: con el token del administrador, `POST $BASE/peluqueros` crea dos peluqueros (`201`); con token de cliente: `403`. Esos peluqueros pueden iniciar sesión con `esPeluquero=true`.
3. **Disponibilidad (US2)**: `GET $BASE/peluqueros/{id}/horarios-disponibles?fecha=$FECHA` devuelve inicios 10, 11, 14, 15, 16, 17 y 18 h; un domingo o una fecha pasada devuelve `[]`.
4. **Reserva (US2)**: `POST $BASE/turnos` con `peluqueroId`, `fechaHoraInicio` y `servicioId` devuelve `201` con el precio del servicio (20000, 15000 o 25000). Repetir con otro cliente: `409 HORARIO_NO_DISPONIBLE`; el mismo cliente con otro peluquero a la misma hora: `409 CLIENTE_CON_TURNO_SIMULTANEO`; hora fuera de jornada (13:00, 19:00): `400 FUERA_DE_JORNADA`; fecha pasada: `400 FECHA_PASADA`; sin token: `401`.
5. **Agenda del peluquero (US3)**: `GET $BASE/turnos/agenda` con token del peluquero muestra solo sus turnos reservados; sin turnos devuelve `[]`; no muestra turnos de otros peluqueros.
6. **Historial y cancelación (US4)**: `GET $BASE/turnos/mios` lista turnos vigentes, pasados y cancelados con `estado` y `esPasado`. `POST $BASE/turnos/{id}/cancelacion` sobre un turno futuro propio: `200 CANCELADO` y el horario reaparece en el paso 3; sobre un turno ajeno o pasado: `403`; repetido: `409 TURNO_YA_CANCELADO`. No existe endpoint para modificar un turno.
7. **Cierre de sesión (US4)**: `DELETE $BASE/sesiones/actual` devuelve `204`; usar el mismo token después devuelve `401`.
8. **Panel del administrador (US5)**: `GET $BASE/usuarios`, `GET $BASE/clientes` y `GET $BASE/turnos?peluqueroId=&fecha=&estado=` con filtros; un cliente recibe `403`. `POST $BASE/turnos` con `clienteId` crea un turno en nombre del cliente con las mismas reglas; `POST .../cancelacion` cancela el turno de cualquier cliente.
9. **Frontend**: en `http://localhost:5173` completar registro, inicio de sesión, reserva (peluquero, día, horario y servicio), historial y cierre de sesión como cliente; agenda como peluquero; panel como administrador. Cada rol solo ve sus opciones.
10. **Concurrencia**: dos reservas simultáneas del mismo peluquero, día y hora (prueba de integración): una devuelve `201` y la otra `409`.

## Criterios de la spec cubiertos

SC-001 (registro a primera reserva en menos de 3 minutos) se mide con el paso 9; SC-002 con los pasos
4 y 10; SC-003 con el paso 5; SC-004 con el paso 8; SC-005 con la creación de un tercer peluquero
sin cambios de código; SC-006 con el paso 6.

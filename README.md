# Recuperatorio-Firebase-Diciembre

Ulicut: sistema de reserva de turnos para una peluquería (backend Spring Boot, frontend React, PostgreSQL).

## Backend en local

Requisitos: Java 21 y una base PostgreSQL 16 (`docker compose up -d db` la levanta con los datos del perfil `dev`).

```bash
cd backend
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

- API: `http://localhost:8080/api`
- Swagger UI (solo perfil `dev`): `http://localhost:8080/swagger-ui/index.html`. Iniciá sesión con `POST /api/sesiones` y pegá el token en **Authorize**.
- Administrador de desarrollo: `admin@ulicut.local` / `AdminDev1234` (solo para uso local).
- Pruebas: `./mvnw verify` (usa un PostgreSQL embebido, no necesita Docker).

## Frontend en local

Está en [Recuperatorio-Firebase-Front/](Recuperatorio-Firebase-Front/) (repositorio propio). Con el backend en marcha:

```bash
cd Recuperatorio-Firebase-Front
npm install
npm run dev        # http://localhost:5173
```

Pruebas: `npm test`. Más detalles en su [README](Recuperatorio-Firebase-Front/README.md).

Modelo de datos en [docs/modelo-datos.md](docs/modelo-datos.md); especificaciones en [specs/](specs/).
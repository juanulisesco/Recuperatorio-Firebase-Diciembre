# Investigación (Fase 0): Reserva de Turnos para Peluquería

Las decisiones respetan `.specify/memory/constitution.md` (Java + Spring Boot, React SPA, PostgreSQL).
No quedan `NEEDS CLARIFICATION` abiertos. Estas decisiones son la base que reutiliza
`003-abm-turnos-disponibles` (mismas versiones, paquetes y convenciones).

## D1. Autenticación y sesión

- **Decisión**: inicio de sesión con email y contraseña que devuelve un token JWT firmado (HS256) con
  `sub` = id de usuario, claim `roles` (`ADMIN`, `PELUQUERO`, `CLIENTE`) y `jti`; expira a las 8 horas.
  Se valida con Spring Security OAuth2 Resource Server. El cierre de sesión (FR-005) registra el
  `jti` en la tabla `tokens_revocados` (hasta su expiración) y el validador rechaza tokens
  revocados.
- **Justificación**: la constitución pide API sin estado y roles con Spring Security; el cierre de
  sesión debe impedir seguir accediendo a los datos (User Story 4, escenario 3), lo que un JWT puro
  no garantiza.
- **Alternativas**: sesión HTTP con cookie (estado en servidor, contradice "API sin estado");
  JWT sin lista de revocados (el token seguiría válido tras cerrar sesión).

## D2. Roles y permisos

- **Decisión**: el rol se deriva de `es_admin` y `es_peluquero`; sin ninguno de los dos, es `CLIENTE`.
  Una cuenta no puede ser admin y peluquero a la vez (`CHECK`). Deny-by-default: cada endpoint
  declara sus roles. Solo `CLIENTE` reserva para sí; `ADMIN` crea turnos en nombre de un cliente
  existente; los peluqueros no reservan.
- **Justificación**: FR-013 y el modelo de permisos de la constitución.

## D3. Administrador inicial y unicidad

- **Decisión**: un inicializador al arrancar crea el administrador a partir de configuración del
  entorno (`ULICUT_ADMIN_EMAIL`, `ULICUT_ADMIN_CONTRASENIA`, nombre y apellido) solo si no existe
  ninguno; nunca pisa uno existente. Un índice único parcial sobre `es_admin` garantiza una única
  cuenta administradora. Falta de configuración obligatoria hace fallar el arranque.
- **Justificación**: una única cuenta admin por instancia (Assumptions) y requisitos FR-005 a FR-008
  de `002-despliegue-policloud` (credenciales fuera del repositorio, sin duplicar el admin al
  reiniciar).

## D4. Contraseñas y credenciales

- **Decisión**: contraseña de al menos 8 caracteres, almacenada con BCrypt; email normalizado a
  minúsculas y único sin distinguir mayúsculas; el inicio de sesión fallido siempre responde con un
  mensaje genérico (`CREDENCIALES_INVALIDAS`) sin indicar cuál dato falló (escenario 5 de User
  Story 1).
- **Justificación**: OWASP (almacenamiento de contraseñas, mensajes que no filtran información). El
  largo mínimo no está en la spec: se adopta como práctica estándar.

## D5. Jornada habitual y disponibilidad

- **Decisión**: la jornada (lunes a sábado; `[10:00,12:00)` y `[14:00,19:00)`; turnos de 1 hora, es
  decir inicios 10, 11, 14, 15, 16, 17 y 18 h) vive en una clase de configuración `JornadaHabitual`
  usada solo por `DisponibilidadService`. La disponibilidad de un peluquero para un día es la grilla
  habitual menos los turnos reservados, sin horarios pasados.
- **Justificación**: Principio IV (DRY): una única fuente para reservar, mostrar disponibilidad y
  para que `003` valide solapamientos.
- **Zona horaria**: `America/Argentina/Buenos_Aires` con un bean `Clock` inyectable (pruebas con
  reloj fijo).

## D6. Concurrencia en reservas

- **Decisión**: índices únicos parciales sobre turnos reservados: `(peluquero_id, fecha_hora_inicio)`
  y `(cliente_id, fecha_hora_inicio)`. El servicio valida primero para dar mensajes claros y
  captura la violación de unicidad para responder `409` si dos solicitudes compiten.
- **Justificación**: garantiza SC-002 (cero solapamientos del peluquero) y FR-024 (cliente sin dos
  turnos simultáneos) aun con solicitudes simultáneas. `003` reemplaza el índice del cliente por una
  comparación de intervalos al admitir horarios con minutos arbitrarios.
- **Alternativa**: solo validación en servicio (no es segura ante carreras).

## D7. Cancelación

- **Decisión**: cancelar cambia `estado` a `CANCELADO` (no se borra). El cliente cancela solo sus
  turnos `RESERVADO` cuyo inicio es futuro. El administrador cancela cualquier turno `RESERVADO`.
  `@Version` en `Turno` evita doble cancelación concurrente (`409`). Al salir del índice parcial, el
  horario queda libre (FR-018) sin trabajo adicional. No hay endpoint de modificación (FR-015, FR-022).
- **Interpretación**: la spec dice que el administrador cancela "cualquier turno"; se permite también
  sobre turnos ya pasados (sin efecto sobre disponibilidad), pero el cliente no.

## D8. Pasado/futuro y servicios

- **Decisión**: no existe estado "realizado" (FR-023): las respuestas incluyen `esPasado`, calculado
  con el reloj del servidor al armar el DTO. El catálogo de servicios (Corte de pelo $20.000, Barba
  $15.000, Corte y Barba $25.000) es una tabla sembrada por migración, de solo lectura en esta
  versión; el precio se copia al turno al reservar (FR-011, FR-017).

## D9. Vistas por rol

- **Peluquero**: solo sus turnos `RESERVADO`, ordenados por día y hora, con nombre y apellido del
  cliente y servicio (nunca email ni contraseña) para poder atenderlo. La spec exige día y horario;
  mostrar el nombre del cliente es un agregado mínimo necesario para operar.
- **Cliente**: solo sus turnos, todos los estados, más recientes primero.
- **Administrador**: todos los usuarios y turnos, con filtros por peluquero, cliente, día y estado.

## D10. Endpoints

- **Decisión**: sustantivos en plural, español, minúsculas (constitución): `/api/clientes`,
  `/api/sesiones`, `/api/usuarios`, `/api/peluqueros`, `/api/turnos`. El registro público es
  `POST /api/clientes`; el alta de peluquero es `POST /api/peluqueros` (solo `ADMIN`); iniciar y
  cerrar sesión son `POST /api/sesiones` y `DELETE /api/sesiones/actual`. Errores con código de
  negocio en español.

## D11. Frontend

- **Decisión**: React 18 + TypeScript + Vite, React Router, `fetch` para la API. Estructura
  `pages/`, `components/`, `hooks/`, `services/`, `context/`, `types/`. Un `AutenticacionContext`
  guarda el token en `sessionStorage` (sobrevive a recargar la pestaña y se borra al cerrarla) y
  rutas protegidas por rol. El frontend no replica reglas de negocio (Principio IV): muestra lo que
  devuelve la API.
- **Alternativa**: `localStorage` (token persistente más expuesto a robo por XSS).

## D12. Versiones y herramientas nuevas

- **Decisión**: Java 21, Spring Boot 3.x, PostgreSQL 16, Maven, Flyway (migraciones V1 y V2),
  `spring-boot-starter-validation`, `spring-boot-starter-oauth2-resource-server`, React Router, Vite
  y TypeScript.
- **Impacto**: la constitución no los lista y exige enmienda para tecnologías nuevas; se registra en
  Complexity Tracking del plan (junto con la enmienda ya requerida por `003` para Flyway).

## D13. Pruebas

- **Decisión**: JUnit 5 + Mockito para reglas de negocio con `Clock` fijo; pruebas de integración
  de endpoints y persistencia con un PostgreSQL real embebido (zonky; los índices parciales y las
  restricciones no existen igual en H2). Se eligió sobre Testcontainers porque corre sin Docker, lo que
  permite ejecutar la suite en equipos sin permisos de Docker y en CI. Los roles se aplican en un
  único lugar (`SeguridadConfig`), antes de validar el cuerpo de la solicitud. Swagger UI
  (springdoc-openapi) se habilita solo con el perfil `dev`. Pruebas de seguridad por rol; Vitest +
  React Testing Library para los
  flujos de usuario (registro, reserva, historial, agenda, panel).
- **Justificación**: Principio V (NON-NEGOTIABLE).

## D14. Fuera de alcance (según la spec)

Notificaciones, OAuth/SSO/2FA, limitación de tasa, multi-idioma, accesibilidad formal, SLA de
disponibilidad, horarios por peluquero, edición del catálogo de servicios y alta de clientes desde el
panel del administrador.

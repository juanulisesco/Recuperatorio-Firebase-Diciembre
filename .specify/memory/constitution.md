<!--
Sync Impact Report
- Version change: 1.1.0 → 1.2.0 (enmienda MINOR, 2026-12-14)
- Pila del frontend ampliada: TypeScript, Vite, React Router, Vitest, React Testing Library y jsdom.
  El frontend vive en `Recuperatorio-Firebase-Front/` (repositorio propio).
- Version change: 1.0.0 → 1.1.0 (enmienda MINOR, 2026-12-14)
- Pila tecnológica ampliada para la etapa de backend: Flyway (migraciones versionadas, Principio VII),
  Bean Validation, Spring Security OAuth2 Resource Server (JWT), springdoc-openapi (Swagger UI, solo
  fuera de producción), Maven y PostgreSQL embebido (zonky) para pruebas de integración sin Docker.
- Pendiente de futuras enmiendas: frontend (React Router, Vite, TypeScript) e infraestructura.
- Version change: (sin ratificar / plantilla en blanco) → 1.0.0
- Ratificación inicial de la constitución del proyecto Ulicut.
- Principios añadidos:
  - I. Idioma y Nomenclatura en Español
  - II. Convención de Nomenclatura Consistente (NON-NEGOTIABLE)
  - III. Arquitectura en Capas y Separación de Responsabilidades (SOLID)
  - IV. Reutilización y No Duplicación (DRY)
  - V. Calidad Garantizada por Pruebas (NON-NEGOTIABLE)
  - VI. Estructura de Carpetas Clara y Documentación de Decisiones
  - VII. Gobernanza del Modelo de Datos
- Secciones añadidas: Pila Tecnológica y Restricciones Técnicas; Arquitectura del Sistema (Propuesta);
  Modelo de Usuarios y Permisos; Estrategia de Testing y Calidad; Flujo de Desarrollo; Governance.
- Secciones eliminadas: ninguna (primera versión sustantiva del documento).
- Pendientes de seguimiento (TODO):
  - TODO(INFRAESTRUCTURA): proveedor de hosting, servicios cloud, servidores y herramientas de
    despliegue/CI-CD no están definidos. No se fija ninguna decisión de infraestructura en este
    documento; debe resolverse mediante una enmienda futura o un ADR específico.
  - La "Arquitectura del Sistema" se documenta explícitamente como PROPUESTA (no ratificada por el
    equipo/responsable del proyecto todavía); ver nota al inicio de esa sección.
- Nota de proceso: el usuario mencionó que proporcionaría un "documento de referencia" para alinear
  estilo/estructura/profundidad, pero el mensaje recibido no incluyó ningún adjunto. Se utilizó como
  referencia de formato la plantilla oficial `.specify/templates/constitution-template.md` de Spec Kit.
  Si se provee el documento de referencia más adelante, esta constitución debe revisarse en una
  enmienda (probable bump MINOR o PATCH según el alcance del ajuste de formato).
-->
# Ulicut Constitution

## Core Principles

### I. Idioma y Nomenclatura en Español
Todo el dominio de negocio del proyecto (nombres de entidades, atributos, métodos de negocio,
mensajes al usuario, documentación funcional, especificaciones y nombres de ramas/commits
relacionados con funcionalidades) DEBE expresarse en español. Los términos técnicos universales del
lenguaje de programación, las anotaciones de los frameworks (Spring, React) y las palabras
reservadas de la tecnología se mantienen en su idioma original (inglés), ya que forman parte del
estándar de la plataforma y traducirlos generaría confusión.
**Justificación**: el equipo, los usuarios finales (la peluquería y sus clientes) y la documentación
funcional operan en español; unificar el idioma reduce la ambigüedad y facilita la incorporación de
nuevos integrantes.

### II. Convención de Nomenclatura Consistente (NON-NEGOTIABLE)
- Backend (Java): clases e interfaces en PascalCase (`Turno`, `TurnoService`, `TurnoRepository`);
  métodos y variables en camelCase (`reservarTurno`, `fechaHoraInicio`); constantes en
  UPPER_SNAKE_CASE.
- Entidades de dominio y sus atributos se nombran en español (`Turno`, `Peluquero`, `Cliente`,
  `Administrador`, `horarioInicio`), conservando el sufijo técnico en inglés cuando corresponde a un
  patrón reconocido (`Repository`, `Service`, `Controller`, `DTO`).
- Base de datos (PostgreSQL): tablas y columnas en snake_case y en español (`turnos`, `peluqueros`,
  `fecha_hora_inicio`).
- Frontend (React): componentes en PascalCase (`GrillaTurnos`), hooks personalizados en camelCase
  con prefijo `use` (`useTurnos`), archivos de test y estilos con el mismo nombre base que el
  componente que prueban/estilizan.
- Endpoints REST: sustantivos en plural, en español y en minúsculas, separados por guiones cuando
  sea necesario (`/api/turnos`, `/api/peluqueros/{id}/turnos`).
**Justificación**: una convención única y documentada evita ambigüedad entre capas y agentes
(humanos o IA) que trabajen sobre el código, y permite auditar el proyecto de forma predecible.

### III. Arquitectura en Capas y Separación de Responsabilidades (SOLID)
El backend se organiza en capas (Controller → Service → Repository → Entity) sin saltar capas: un
Controller NUNCA accede directamente a un Repository. El frontend separa componentes de
presentación, lógica de estado (hooks) y acceso a la API (servicios). Toda clase o módulo nuevo DEBE
tener una responsabilidad única (SRP); las dependencias se inyectan (Spring DI) y se favorece la
programación contra interfaces para respetar OCP/DIP cuando corresponda.
**Justificación**: mantiene el código testeable, reemplazable y evita acoplamientos que dificulten el
mantenimiento a medida que crece el sistema de turnos.

### IV. Reutilización y No Duplicación (DRY)
Antes de escribir una nueva función, componente o validación, se DEBE verificar si ya existe una
pieza reutilizable equivalente. La lógica de negocio compartida (por ejemplo, la validación de
superposición de turnos o el cálculo de disponibilidad) vive en una única capa de servicio; no se
replica en controladores, repositorios ni en el frontend.
**Justificación**: reduce el costo de mantenimiento y el riesgo de inconsistencias entre módulos
(turnos, usuarios, servicios) que comparten reglas de negocio.

### V. Calidad Garantizada por Pruebas (NON-NEGOTIABLE)
Toda regla de negocio crítica (reserva de turnos, validación de superposición de horarios, permisos
por rol) DEBE contar con pruebas automatizadas antes de integrarse a la rama principal. Los
endpoints expuestos por la API y su persistencia DEBEN contar con pruebas de integración.
**Justificación**: Ulicut reemplaza un proceso manual (coordinación por WhatsApp); errores de reserva
(turnos duplicados, pérdida de datos, acceso indebido) impactan directamente el negocio real de la
peluquería y la confianza de sus clientes.

### VI. Estructura de Carpetas Clara y Documentación de Decisiones
El proyecto mantiene una estructura de carpetas explícita y conocida por todo el equipo (ver
"Arquitectura del Sistema"). Toda decisión arquitectónica relevante (elección de patrón, librería
estructural, cambio de capa) se documenta antes o junto con su implementación.
**Justificación**: facilita la incorporación de nuevos integrantes y la trazabilidad de por qué se
tomó cada decisión técnica.

### VII. Gobernanza del Modelo de Datos
Toda modificación al modelo de datos (nueva entidad, cambio de columna, nueva relación) DEBE
acompañarse de: (a) un script de migración versionado, y (b) la actualización de la documentación
del modelo de datos correspondiente. Ningún cambio de esquema se fusiona sin ambos elementos.
**Justificación**: PostgreSQL es la fuente de verdad del negocio (turnos, usuarios, servicios); los
cambios sin documentar generan desincronización entre el equipo y el sistema real.

## Pila Tecnológica y Restricciones Técnicas

- **Backend**: Java con Spring Boot (incluye Spring Web, Spring Data JPA y Spring Security para el
  control de acceso por rol). Decisión ya tomada para el proyecto.
- **Frontend**: React (aplicación de página única — SPA), consumiendo la API exclusivamente vía
  HTTP/JSON. Decisión ya tomada para el proyecto. Herramientas (enmienda 1.2.0): React 18,
  TypeScript, Vite, React Router, CSS propio sin librería de UI, y para pruebas Vitest, React Testing
  Library y jsdom. Vive en `Recuperatorio-Firebase-Front/` (repositorio propio).
- **Persistencia**: PostgreSQL como única base de datos relacional del sistema. Decisión ya tomada
  para el proyecto. Las migraciones se versionan con Flyway (`backend/src/main/resources/db/migration`).
- **Herramientas del backend (enmienda 1.1.0)**: Java 21, Maven, Spring Boot 3.5.x, Bean Validation,
  Spring Security OAuth2 Resource Server (JWT HS256), springdoc-openapi (Swagger UI, habilitado solo
  fuera de producción) y, para pruebas de integración sin Docker, PostgreSQL embebido de zonky
  (`io.zonky.test:embedded-postgres`), equivalente a Testcontainers en cuanto a usar PostgreSQL real.
- **Infraestructura y despliegue**: **PENDIENTE.** Aún no se ha definido proveedor de hosting,
  servicio cloud, servidor, contenedores ni herramientas de CI/CD. Esta constitución
  deliberadamente NO fija ninguna tecnología de infraestructura como decisión definitiva; debe
  resolverse en una enmienda futura de este documento o en un ADR específico antes de comprometerse
  con un proveedor.
- Toda tecnología adicional no listada aquí (librerías de UI, ORMs alternativos, colas de mensajes,
  etc.) requiere incorporarse a esta sección mediante una enmienda antes de adoptarse como estándar
  del proyecto.

## Arquitectura del Sistema (Propuesta)

> **Nota de estado**: la arquitectura detallada a continuación es una **PROPUESTA** derivada de las
> tecnologías ya decididas y de los principios anteriores. Todavía no fue formalmente validada por
> el responsable del proyecto; rige como guía de trabajo hasta su ratificación o ajuste explícito
> en una futura enmienda.

- Backend en arquitectura por capas: Controller (API REST) → Service (reglas de negocio) →
  Repository (Spring Data JPA) → Entity/PostgreSQL. Los DTO son el único contrato que cruza la capa
  de Controller hacia el exterior; las entidades JPA no se exponen directamente en la API.
- Separación estricta entre frontend (React, SPA) y backend (Spring Boot, API REST sin estado); la
  comunicación se realiza exclusivamente vía HTTP/JSON autenticado.
- Autenticación/autorización basada en roles (Administrador, Empleado, Cliente registrado) mediante
  Spring Security, validando el rol en cada endpoint sensible.
- Estructura de carpetas propuesta (orientativa, ajustable por enmienda):
  - Backend: `controller/`, `service/`, `repository/`, `entity/`, `dto/`, `config/`, `exception/`.
  - Frontend: `components/`, `pages/`, `hooks/`, `services/`, `context/` (o store de estado),
    `types/`.
- El núcleo funcional gira en torno a la entidad `Turno`, vinculada a `Cliente`, `Peluquero`
  (Empleado) y, opcionalmente, un `Servicio` ofrecido; la grilla de turnos por día y horario se
  resuelve mediante consultas de disponibilidad en la capa de servicio, no en el frontend ni en el
  controlador.

## Modelo de Usuarios y Permisos

- **Administrador**: dueño de la peluquería; gestiona empleados y servicios, y tiene visibilidad
  total sobre todos los turnos del sistema.
- **Empleado (Peluquero)**: visualiza y gestiona su propia grilla de turnos (organizada por día y
  horario).
- **Cliente registrado**: reserva, visualiza y cancela sus propios turnos. El sistema no contempla
  reservas sin registro previo, salvo que una futura enmienda lo redefina explícitamente.
- Toda funcionalidad nueva DEBE declarar explícitamente qué rol(es) puede acceder a ella; el acceso
  por defecto es restrictivo (deny-by-default) salvo declaración expresa.

## Estrategia de Testing y Calidad

- **Backend**: JUnit 5 y Mockito para pruebas unitarias de servicios y reglas de negocio; pruebas de
  integración (contra una base de datos de pruebas, p. ej. una instancia PostgreSQL dedicada o
  Testcontainers) para endpoints REST y persistencia.
- **Frontend**: Vitest y React Testing Library para componentes, hooks y flujos de usuario (por
  ejemplo, reservar un turno o visualizar la grilla).
- Toda regla de negocio (superposición de turnos, permisos por rol, validación de datos) DEBE tener
  al menos un caso de prueba que falle sin su implementación correspondiente (ver Principio V).
- Los flujos críticos de punta a punta (reserva de turno por el cliente, visualización de la grilla
  por el peluquero, gestión de empleados/servicios por el administrador) DEBEN contar con al menos
  una prueba de flujo (integración o end-to-end), a incorporar progresivamente a medida que el
  proyecto avanza.

## Flujo de Desarrollo

- Toda contribución pasa por revisión de código antes de integrarse a la rama principal; la
  revisión verifica el cumplimiento de esta constitución (nomenclatura, capas, pruebas, idioma).
- Cualquier complejidad adicional (nuevas dependencias, patrones no contemplados aquí) debe
  justificarse explícitamente en la propuesta o pull request correspondiente.
- Los cambios de modelo de datos deben incluir su migración y documentación antes de fusionarse (ver
  Principio VII); no se aceptan cambios de esquema "silenciosos".

## Governance

Esta constitución prevalece sobre cualquier práctica, plantilla o convención del proyecto Ulicut que
esté en conflicto con ella.

- **Enmiendas**: cualquier integrante puede proponer una enmienda documentando el cambio, su
  justificación y su impacto. La enmienda se incorpora mediante `/speckit-constitution` (o edición
  directa de este archivo) y requiere la aprobación del Administrador/responsable del proyecto antes
  de fusionarse.
- **Versionado**: esta constitución sigue versionado semántico (MAJOR.MINOR.PATCH). MAJOR:
  eliminación o redefinición incompatible de uno o más principios. MINOR: incorporación de un nuevo
  principio o sección, o expansión material de una guía existente. PATCH: aclaraciones, correcciones
  de redacción o ajustes no semánticos.
- **Cumplimiento**: toda especificación (`/speckit-specify`), plan (`/speckit-plan`) y conjunto de
  tareas (`/speckit-tasks`) debe verificarse contra esta constitución antes de su implementación;
  cualquier desviación debe quedar documentada y justificada explícitamente.
- Las decisiones marcadas como **PENDIENTE** o **PROPUESTA** en este documento (infraestructura y
  arquitectura detallada, respectivamente) NO deben tratarse como aprobadas hasta que se resuelvan
  mediante una enmienda explícita que actualice esta constitución.

**Version**: 1.2.0 | **Ratified**: 2026-12-13 | **Last Amended**: 2026-12-14

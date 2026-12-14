# Feature Specification: ABM de Turnos Disponibles (Horarios Excepcionales)

**Feature Branch**: `003-abm-turnos-disponibles`

**Created**: 2026-12-14

**Status**: Draft

**Input**: User description: "el usuario administrador tendra la posibilidad de realizar un abm de los turnos disponibles, para poder crear nuevos turnos en horarios exepcionales fuera de los definidos como jornada laboral."

## Clarifications

### Session 2026-12-14

- Q: Cuando se cancela un turno reservado sobre un horario excepcional, ¿ese horario vuelve a quedar disponible o desaparece? → A: Vuelve a quedar libre y se ofrece de nuevo a los clientes, hasta que el administrador lo elimine o pase su fecha.
- Q: ¿Los turnos en horarios excepcionales se cobran al mismo precio que los habituales? → A: Sí; se aplica el precio del servicio elegido, sin recargo ni precio propio por horario.
- Q: ¿A qué horas de inicio puede el administrador crear un horario excepcional? → A: A cualquier minuto (por ejemplo 20:17), siempre que el turno de 1 hora no se solape con otros turnos o con la jornada habitual del peluquero.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Alta de turnos disponibles en horarios excepcionales (Priority: P1)

El administrador (dueño de la peluquería) crea, desde su panel, un turno disponible para un
peluquero en un día y horario que quedan fuera de la jornada laboral habitual (lunes a sábado,
10:00 a 12:00 y 14:00 a 19:00), por ejemplo un domingo, un feriado o un horario nocturno. Ese
horario excepcional pasa a ofrecerse a los clientes como cualquier otro horario disponible.

**Why this priority**: Es el núcleo de la funcionalidad pedida: sin la posibilidad de crear
disponibilidad excepcional, el negocio no puede atender fuera de la jornada fija y vuelve a
coordinar esos casos por fuera del sistema.

**Independent Test**: Puede probarse de forma aislada iniciando sesión como administrador, creando
un turno disponible un domingo para un peluquero y verificando que un cliente lo vea como horario
reservable al elegir a ese peluquero y ese día.

**Acceptance Scenarios**:

1. **Given** el administrador autenticado, **When** crea un turno disponible indicando peluquero,
   día y horario fuera de la jornada laboral habitual, **Then** el sistema lo registra y lo ofrece
   como horario disponible a los clientes.
2. **Given** un turno disponible excepcional creado, **When** un cliente selecciona ese peluquero
   y ese día, **Then** el cliente ve ese horario junto con los horarios habituales y puede
   reservarlo siguiendo las mismas reglas de una reserva normal.
3. **Given** el administrador autenticado, **When** intenta crear un turno disponible en un día y
   horario que ya forma parte de la jornada laboral habitual del peluquero, **Then** el sistema lo
   rechaza e informa que ese horario ya está disponible por la jornada habitual.
4. **Given** el administrador autenticado, **When** intenta crear un turno disponible excepcional
   en un día y horario que ya pasaron, **Then** el sistema lo rechaza.
5. **Given** el administrador autenticado, **When** intenta crear un turno disponible excepcional
   que ya existe (mismo peluquero, día y horario), **Then** el sistema lo rechaza e informa que ya
   existe.
6. **Given** un usuario que no es administrador, **When** intenta crear un turno disponible
   excepcional, **Then** el sistema le deniega el acceso.

---

### User Story 2 - Consulta de turnos disponibles excepcionales (Priority: P2)

El administrador consulta desde su panel el listado de turnos disponibles excepcionales creados,
con su peluquero, día, horario y si ya fueron reservados o siguen libres.

**Why this priority**: Es necesario para saber qué horarios excepcionales existen antes de
modificarlos o eliminarlos, pero el sistema ya genera valor con solo poder crearlos (User Story 1).

**Independent Test**: Puede probarse de forma aislada creando varios turnos disponibles
excepcionales, reservando uno como cliente y verificando que el listado del administrador muestre
todos con su estado correcto.

**Acceptance Scenarios**:

1. **Given** el administrador autenticado con turnos disponibles excepcionales creados, **When**
   accede al listado, **Then** el sistema los muestra con peluquero, día, horario y estado (libre o
   reservado).
2. **Given** el administrador autenticado sin turnos disponibles excepcionales, **When** accede al
   listado, **Then** el sistema le indica que todavía no hay ninguno.
3. **Given** el administrador autenticado, **When** filtra el listado por peluquero o por día,
   **Then** el sistema muestra únicamente los que coinciden con el filtro.

---

### User Story 3 - Modificación de un turno disponible excepcional libre (Priority: P3)

El administrador cambia el día, horario o peluquero de un turno disponible excepcional que todavía
no fue reservado por ningún cliente.

**Why this priority**: Evita tener que eliminar y volver a crear un horario ante un error de carga,
pero es una comodidad sobre la funcionalidad básica de alta y consulta.

**Independent Test**: Puede probarse de forma aislada creando un turno disponible excepcional libre,
modificándolo y verificando que los clientes vean el horario actualizado y no el original.

**Acceptance Scenarios**:

1. **Given** un turno disponible excepcional libre, **When** el administrador cambia su día,
   horario o peluquero, **Then** el sistema guarda el cambio y los clientes dejan de ver el horario
   anterior y ven el nuevo.
2. **Given** un turno disponible excepcional que ya fue reservado por un cliente, **When** el
   administrador intenta modificarlo, **Then** el sistema lo rechaza e informa que primero debe
   cancelar el turno reservado.
3. **Given** el administrador modificando un turno disponible excepcional, **When** el nuevo día y
   horario coinciden con uno ya existente o con la jornada habitual, **Then** el sistema rechaza
   el cambio.

---

### User Story 4 - Baja de un turno disponible excepcional (Priority: P3)

El administrador elimina un turno disponible excepcional que ya no desea ofrecer, de modo que
deje de mostrarse a los clientes.

**Why this priority**: Completa el ABM y permite corregir o retirar horarios excepcionales, pero
no es necesario para que la disponibilidad excepcional empiece a funcionar.

**Independent Test**: Puede probarse de forma aislada creando un turno disponible excepcional
libre, eliminándolo y verificando que ningún cliente lo vea como reservable.

**Acceptance Scenarios**:

1. **Given** un turno disponible excepcional libre, **When** el administrador lo elimina, **Then**
   el sistema lo quita y deja de ofrecerse a los clientes.
2. **Given** un turno disponible excepcional que ya fue reservado, **When** el administrador
   intenta eliminarlo, **Then** el sistema lo rechaza e informa que primero debe cancelar el turno
   reservado; una vez cancelado, el horario excepcional puede eliminarse.
3. **Given** un turno disponible excepcional eliminado, **When** un cliente consulta los horarios
   del peluquero, **Then** ese horario ya no aparece.

### Edge Cases

- ¿Qué sucede si un cliente está por reservar un horario excepcional justo cuando el administrador
  lo elimina o lo modifica? El sistema debe garantizar que la reserva solo se confirme si el horario
  sigue disponible en ese momento; de lo contrario informa que ya no está disponible.
- ¿Qué sucede con un turno ya reservado cuyo horario excepcional se intenta eliminar? Se impide la
  baja hasta que el turno reservado se cancele (ver User Story 4).
- ¿Qué sucede cuando se cancela un turno reservado sobre un horario excepcional? El horario
  excepcional vuelve a quedar libre y se ofrece nuevamente a los clientes, hasta que el
  administrador lo elimine o pase su fecha.
- ¿Qué sucede si el administrador crea un turno disponible excepcional que se solapa parcialmente
  con otro horario del mismo peluquero (por ejemplo 18:30 cuando hay turnos de 1 hora a las
  18:00)? El sistema debe rechazarlo para evitar solapamientos; un horario que comienza en un
  minuto no exacto (por ejemplo 20:17) es válido siempre que su hora de duración no se solape con
  ningún otro turno o con la jornada habitual del mismo peluquero.
- ¿Qué sucede con los turnos excepcionales cuyo día y horario ya pasaron? Permanecen en el
  historial de turnos (si fueron reservados), pero ya no se ofrecen como disponibles.
- ¿Qué sucede si el peluquero asociado a un turno disponible excepcional deja de existir o es
  dado de baja? Los turnos disponibles excepcionales libres de ese peluquero dejan de ofrecerse.
- ¿Qué sucede si el administrador intenta crear un horario excepcional con duración distinta de 1
  hora? El sistema siempre trabaja con turnos de 1 hora; no se permite otra duración.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema DEBE permitir únicamente al administrador crear turnos disponibles
  excepcionales, indicando peluquero, día y horario de inicio, fuera de la jornada laboral habitual
  definida en `001-reserva-turnos` (FR-016).
- **FR-002**: Todo turno disponible excepcional DEBE tener una duración de 1 hora, igual que los
  turnos habituales, y puede comenzar en cualquier minuto (no solo en hora en punto), siempre que
  cumpla FR-008. El precio de un turno reservado sobre un horario excepcional es el del
  servicio elegido (`001-reserva-turnos` FR-017), sin recargo ni precio propio por horario.
- **FR-003**: El sistema DEBE ofrecer los turnos disponibles excepcionales libres a los clientes
  (y al administrador al crear turnos en nombre de un cliente) como horarios disponibles del
  peluquero correspondiente, sujetos a las mismas reglas de reserva que los horarios habituales
  (`001-reserva-turnos` FR-007, FR-008, FR-024).
- **FR-004**: El sistema DEBE permitir al administrador consultar el listado de turnos disponibles
  excepcionales con peluquero, día, horario y estado (libre o reservado), con posibilidad de
  filtrar por peluquero y por día.
- **FR-005**: El sistema DEBE permitir al administrador modificar el día, horario o peluquero de un
  turno disponible excepcional únicamente mientras esté libre (sin reserva).
- **FR-006**: El sistema DEBE permitir al administrador eliminar un turno disponible excepcional
  únicamente mientras esté libre (sin reserva).
- **FR-007**: El sistema DEBE rechazar la modificación o eliminación de un turno disponible
  excepcional que tenga una reserva vigente, informando que primero debe cancelarse el turno
  reservado.
- **FR-008**: El sistema DEBE rechazar la creación o modificación de un turno disponible
  excepcional que coincida o se solape con un horario de la jornada habitual, o con otro turno
  disponible excepcional del mismo peluquero.
- **FR-009**: El sistema DEBE rechazar la creación o modificación de un turno disponible
  excepcional en un día y horario que ya pasaron.
- **FR-010**: El sistema DEBE restringir el alta, consulta, modificación y baja de turnos
  disponibles excepcionales al administrador; ningún otro tipo de cuenta puede realizarlas.
- **FR-011**: El sistema DEBE dejar de ofrecer inmediatamente a los clientes un turno disponible
  excepcional que fue eliminado o modificado, y DEBE impedir que se confirme una reserva sobre un
  horario que ya no está disponible.
- **FR-012**: La modificación o baja de turnos disponibles excepcionales NO DEBE alterar el
  catálogo de servicios, la jornada laboral habitual ni los turnos ya reservados fuera de lo
  indicado en FR-005 a FR-007.
- **FR-013**: Al cancelarse un turno reservado sobre un turno disponible excepcional (por el
  cliente o por el administrador), el sistema DEBE devolver ese horario excepcional al estado libre
  y ofrecerlo nuevamente a los clientes, salvo que su día y horario ya hayan pasado.

### Key Entities *(include if feature involves data)*

- **Turno disponible excepcional**: horario ofrecido de forma extraordinaria por el administrador,
  fuera de la jornada laboral habitual. Atributos: peluquero, día, horario de inicio (duración
  fija de 1 hora), estado derivado (libre o reservado). Se relaciona con un Usuario-peluquero y,
  cuando es reservado, con el Turno (reserva) correspondiente de `001-reserva-turnos`.
- **Turno (reserva)**: entidad definida en `001-reserva-turnos`; puede originarse tanto en un
  horario habitual como en un turno disponible excepcional.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El administrador puede crear un turno disponible excepcional en menos de 1 minuto
  desde que abre su panel.
- **SC-002**: Un horario excepcional recién creado es visible para los clientes en menos de 1
  minuto, y uno eliminado deja de verse en el mismo plazo.
- **SC-003**: El 100% de los intentos de modificar o eliminar un turno disponible excepcional con
  reserva vigente son rechazados, sin pérdida de turnos reservados.
- **SC-004**: El 100% de los turnos excepcionales creados respetan la regla de no solapamiento por
  peluquero.
- **SC-005**: El negocio puede atender fuera de su jornada habitual (por ejemplo un domingo)
  gestionando todas las reservas desde el sistema, sin coordinación por fuera de él.

## Assumptions

- El ABM aplica únicamente a turnos disponibles excepcionales (fuera de la jornada habitual); la
  jornada laboral habitual (lunes a sábado, 10:00–12:00 y 14:00–19:00) sigue siendo fija y no se
  edita desde esta funcionalidad. Bloquear horarios habituales (por ejemplo por feriados o
  licencias) queda fuera de alcance de esta versión.
- Cada turno disponible excepcional pertenece a un peluquero específico (no es global para todos).
- Los turnos excepcionales usan el mismo catálogo de servicios y precios que los turnos habituales,
  sin recargo (confirmado en clarificaciones); el servicio se elige al reservar.
- La regla de `001-reserva-turnos` (FR-022) de que el administrador no modifica turnos
  reservados se mantiene; lo que esta funcionalidad permite modificar es la disponibilidad
  excepcional libre, no una reserva existente.
- Se mantienen la autenticación, los roles y el resto de las reglas definidas en
  `001-reserva-turnos`; esta funcionalidad depende de esa especificación.
- Los turnos disponibles excepcionales pasados permanecen almacenados para conservar el historial
  de las reservas asociadas.

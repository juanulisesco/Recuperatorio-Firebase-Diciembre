# Feature Specification: Reserva de Turnos para Peluquería

**Feature Branch**: `001-reserva-turnos`

**Created**: 2026-12-13

**Status**: Draft

**Input**: User description: "mi proyecto consiste en un sistema para una peluqueria. Por el momento vamos a tener 2 peluqueros (en un futuro puede crecer) a los cuales los clientes les podran reservar turnos para cortarse el pelo en un dia y horario en especifico. los clientes deberan iniciar sesion con su nombre, apellido, email y contrasenia. mientras que los peluqueros tendrna que iniciar con lo mism pero ambos usuarios tendran un atributo que sea \"espeluquero\" y en el caso de los clientes sera false y de los peluqueros sera true. a su vez tendremos un usuario admin (duenio de la peluqueria) que podra controlar todo desde su panel de admin. los clientes al iniciar sesion, podran ver un historial de sus turnos, podran cerrar sesion y podran sacar un nuevo turno. Para sacar un nuevo turno deberan seleccionar a uno de los peluqueros, elegir un dia, un horario de ese dia y reservar el turno. Los peluqueros podran ver los turnos que tiene ocupados. Los turnos consistiran en un dia, un horario, y un precio. Para definir al usuario administrador hagamos lo mismo que los clientes y los peluqueros pero con un atributo que diga \"esadmin\""

## Clarifications

### Session 2026-12-13

- Q: ¿Quién puede crear una cuenta de peluquero en el sistema? → A: Solo los clientes se registran
  públicamente; los peluqueros son dados de alta exclusivamente por el administrador desde su
  panel.
- Q: ¿Qué puede hacer el administrador con los turnos desde su panel, más allá de visualizarlos? →
  A: El administrador puede ver, crear turnos en nombre de un cliente y cancelar cualquier turno,
  pero no modificar (reprogramar) un turno ya creado.
- Q: ¿Un turno cambia de estado automáticamente cuando pasa su día y horario? → A: No; el turno
  permanece como "reservado" (no existe un estado "realizado"); el sistema distingue pasado de
  futuro comparando el día/horario del turno con la fecha y hora actual.
- Q: ¿El historial del cliente debe incluir los turnos cancelados? → A: Sí; el historial muestra
  todos los turnos del cliente (vigentes, pasados y cancelados), indicando claramente cuáles están
  cancelados.
- Q: ¿Puede un cliente tener dos turnos reservados al mismo día y horario con peluqueros
  distintos? → A: No; el sistema impide que un mismo cliente tenga dos turnos reservados en el
  mismo día y horario, sin importar el peluquero.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Registro e inicio de sesión de usuarios (Priority: P1)

Una persona interesada se registra públicamente como cliente en el sistema indicando su nombre,
apellido, email y contraseña, y luego puede iniciar sesión con esas credenciales. Las cuentas de
peluquero NO se crean mediante este registro público: son dadas de alta exclusivamente por el
administrador desde su panel (ver User Story 5). Toda cuenta (cliente o peluquero) tiene un
atributo `esPeluquero` (falso para clientes, verdadero para peluqueros), y existe además una cuenta
de administrador (dueño de la peluquería) identificada mediante un atributo `esAdmin`.

**Why this priority**: Es la base sin la cual ninguna otra funcionalidad (reservar, visualizar
agenda, administrar) puede operar: todo usuario debe poder identificarse en el sistema antes de
usarlo.

**Independent Test**: Puede probarse de forma aislada registrando una cuenta de cliente nueva,
iniciando sesión con sus credenciales y verificando que el sistema la reconozca correctamente, sin
necesidad de que exista ninguna otra funcionalidad implementada.

**Acceptance Scenarios**:

1. **Given** una persona sin cuenta, **When** se registra públicamente como cliente completando
   nombre, apellido, email y contraseña, **Then** el sistema crea la cuenta (con `esPeluquero =
   false`) y la persona puede iniciar sesión con ese email y contraseña.
2. **Given** una cuenta registrada como cliente, **When** inicia sesión, **Then** el sistema la
   reconoce con `esPeluquero = false` y `esAdmin = false`, y le muestra las opciones propias de un
   cliente.
3. **Given** una cuenta de peluquero creada por el administrador, **When** inicia sesión, **Then**
   el sistema la reconoce con `esPeluquero = true`, y le muestra las opciones propias de un
   peluquero.
4. **Given** la cuenta de administrador (dueño de la peluquería), **When** inicia sesión, **Then**
   el sistema la reconoce con `esAdmin = true` y le da acceso a su panel de administración.
5. **Given** un intento de inicio de sesión con email o contraseña incorrectos, **When** se envía el
   formulario, **Then** el sistema rechaza el acceso e informa que las credenciales son inválidas,
   sin indicar cuál de los dos datos es incorrecto.
6. **Given** una persona sin cuenta, **When** intenta registrarse públicamente indicando que es
   peluquero, **Then** el sistema no ofrece esa opción: el registro público solo permite crear
   cuentas de cliente.

---

### User Story 2 - Reserva de un nuevo turno (Priority: P1)

Un cliente que ya inició sesión selecciona uno de los peluqueros disponibles, elige un día, un
horario disponible de ese peluquero para ese día, y un servicio (Corte de pelo, Barba, o Corte y
Barba), y confirma la reserva del turno.

**Why this priority**: Es el valor central del sistema: reemplaza la coordinación manual de turnos
por WhatsApp, que es el problema principal que este proyecto busca resolver.

**Independent Test**: Puede probarse de forma aislada iniciando sesión como cliente, reservando un
turno con un peluquero, día y horario disponibles, y verificando que el turno quede registrado y
visible para el peluquero correspondiente.

**Acceptance Scenarios**:

1. **Given** un cliente autenticado, **When** selecciona un peluquero, un día, un horario
   disponible de ese día y un servicio (Corte de pelo, Barba, o Corte y Barba), y confirma la
   reserva, **Then** el sistema crea el turno con ese día, ese horario y el precio correspondiente
   al servicio elegido, y lo asocia tanto al cliente como al peluquero elegido.
2. **Given** un cliente autenticado que intenta reservar un horario de un peluquero que ya está
   ocupado por otro turno, **When** intenta confirmar la reserva, **Then** el sistema rechaza la
   reserva e informa que ese horario ya no está disponible.
3. **Given** un cliente autenticado que ya tiene un turno propio reservado en un día y horario
   determinados, **When** intenta reservar otro turno (con cualquier peluquero) para ese mismo día
   y horario, **Then** el sistema rechaza la nueva reserva e informa que ya tiene un turno en ese
   horario.
4. **Given** un cliente autenticado, **When** selecciona un peluquero, **Then** el sistema le
   muestra únicamente los días (lunes a sábado) y horarios de atención de ese peluquero (10:00 a
   12:00 y 14:00 a 19:00, en turnos de 1 hora) que todavía no están reservados.
5. **Given** un cliente sin sesión iniciada, **When** intenta acceder a la reserva de turnos,
   **Then** el sistema se lo impide y lo redirige a iniciar sesión.
6. **Given** un cliente autenticado, **When** intenta reservar un horario fuera de la franja de
   atención (por ejemplo domingo, antes de las 10:00, entre las 12:00 y las 14:00, o después de las
   19:00), **Then** el sistema no ofrece ese horario como disponible.

---

### User Story 3 - Visualización de la agenda del peluquero (Priority: P2)

Un peluquero que ya inició sesión visualiza los turnos que tiene ocupados, incluyendo el día y el
horario de cada uno.

**Why this priority**: Permite que el peluquero organice su jornada de trabajo a partir de las
reservas realizadas por los clientes; sin esta vista, las reservas hechas en la User Story 2 no
generan valor operativo real para el peluquero.

**Independent Test**: Puede probarse de forma aislada iniciando sesión como peluquero con turnos ya
reservados a su nombre y verificando que la agenda muestre exactamente esos turnos, con su día y
horario.

**Acceptance Scenarios**:

1. **Given** un peluquero autenticado con turnos reservados, **When** accede a su agenda, **Then**
   el sistema le muestra todos sus turnos ocupados organizados por día y horario.
2. **Given** un peluquero autenticado sin turnos reservados, **When** accede a su agenda, **Then**
   el sistema le indica que no tiene turnos ocupados.
3. **Given** un peluquero autenticado, **When** accede a su agenda, **Then** el sistema NO le
   muestra los turnos ocupados de otros peluqueros.

---

### User Story 4 - Historial y cancelación de turnos del cliente (Priority: P3)

Un cliente que ya inició sesión consulta el historial completo de sus propios turnos (reservados
previamente), puede cancelar un turno propio que todavía no se haya realizado, y puede cerrar su
sesión cuando lo desee.

**Why this priority**: Aporta valor de seguimiento, confianza y flexibilidad para el cliente (puede
confirmar qué reservó y liberar un horario si ya no lo necesita), pero el sistema ya es
funcionalmente útil sin esta vista si las User Stories 1 y 2 están implementadas.

**Independent Test**: Puede probarse de forma aislada iniciando sesión como un cliente que ya tiene
turnos reservados y verificando que su historial los liste correctamente, que pueda cancelar un
turno futuro y que la acción de cerrar sesión finalice la sesión activa.

**Acceptance Scenarios**:

1. **Given** un cliente autenticado con turnos reservados previamente, **When** accede a su
   historial, **Then** el sistema le muestra todos sus turnos (vigentes, pasados y cancelados),
   indicando día, horario, peluquero, servicio, precio y si el turno está cancelado.
2. **Given** un cliente autenticado sin turnos reservados, **When** accede a su historial, **Then**
   el sistema le indica que todavía no tiene turnos.
3. **Given** un cliente autenticado, **When** selecciona cerrar sesión, **Then** el sistema finaliza
   la sesión y le impide seguir accediendo a sus datos hasta que vuelva a iniciar sesión.
4. **Given** un cliente autenticado, **When** accede a su historial, **Then** el sistema NO le
   muestra turnos de otros clientes.
5. **Given** un cliente autenticado con un turno propio aún no realizado, **When** cancela ese
   turno, **Then** el sistema lo marca como cancelado, libera ese día y horario para que otro
   cliente pueda reservarlo, y dicho turno ya no cuenta como ocupado en la agenda del peluquero.
6. **Given** un cliente autenticado, **When** intenta cancelar un turno que ya se realizó (día y
   horario pasados) o un turno de otro cliente, **Then** el sistema rechaza la acción.
7. **Given** un cliente autenticado con un turno propio, **When** intenta modificar (en lugar de
   cancelar) el día, horario, peluquero o servicio de ese turno, **Then** el sistema no ofrece esa
   opción; para cambiarlo debe cancelar el turno existente y reservar uno nuevo.

---

### User Story 5 - Panel de administración (Priority: P4)

El administrador (dueño de la peluquería) inicia sesión y accede a un panel desde el cual puede
controlar la totalidad del sistema: ver y gestionar usuarios (clientes y peluqueros) y turnos.
Sobre los turnos, el administrador puede visualizar todos, crear un turno en nombre de un cliente
(por ejemplo, ante una reserva recibida por teléfono) y cancelar cualquier turno existente; no
puede modificar (reprogramar) un turno ya creado, al igual que un cliente (debe cancelarlo y crear
uno nuevo si hace falta un cambio).

**Why this priority**: Brinda supervisión y control administrativo del negocio, pero el sistema ya
resuelve el problema principal (coordinar turnos sin usar WhatsApp) sin esta funcionalidad; es
valiosa pero no bloqueante para el uso diario de clientes y peluqueros.

**Independent Test**: Puede probarse de forma aislada iniciando sesión como administrador y
verificando que, desde su panel, pueda ver la lista completa de usuarios y de turnos del sistema,
sin depender de que ninguna otra User Story esté implementada.

**Acceptance Scenarios**:

1. **Given** el administrador autenticado, **When** accede a su panel, **Then** el sistema le
   muestra la totalidad de los turnos reservados en el sistema, sin importar el peluquero o el
   cliente.
2. **Given** el administrador autenticado, **When** accede a su panel, **Then** el sistema le
   muestra la totalidad de los usuarios registrados (clientes y peluqueros).
3. **Given** un usuario que no es administrador, **When** intenta acceder al panel de
   administración, **Then** el sistema le deniega el acceso.
4. **Given** el administrador autenticado, **When** crea una nueva cuenta de peluquero indicando
   nombre, apellido, email y contraseña desde su panel, **Then** el sistema crea esa cuenta con
   `esPeluquero = true` y esa persona puede iniciar sesión como peluquero.
5. **Given** el administrador autenticado, **When** crea un turno en nombre de un cliente
   seleccionando cliente, peluquero, día, horario disponible y servicio, **Then** el sistema crea
   ese turno igual que si lo hubiera reservado el propio cliente.
6. **Given** el administrador autenticado, **When** cancela un turno existente (propio de
   cualquier cliente), **Then** el sistema lo cancela y libera ese día y horario del peluquero
   correspondiente.
7. **Given** el administrador autenticado con un turno existente, **When** intenta modificar
   (reprogramar) ese turno en lugar de cancelarlo, **Then** el sistema no ofrece esa opción; debe
   cancelarlo y crear uno nuevo.

### Edge Cases

- ¿Qué sucede si dos clientes intentan reservar el mismo horario del mismo peluquero
  simultáneamente? El sistema debe garantizar que solo una de las dos reservas se confirme.
- ¿Qué sucede si un cliente intenta reservar un turno en un día u horario que ya pasó? El sistema
  debe impedirlo.
- ¿Qué sucede si un cliente intenta reservar fuera de la franja de atención (domingo, antes de las
  10:00, entre las 12:00 y las 14:00, o después de las 19:00)? El sistema no debe ofrecer esos
  horarios como disponibles.
- ¿Qué sucede si se intenta registrar una cuenta con un email que ya está en uso? El sistema debe
  rechazar el registro e informar que el email ya existe.
- ¿Qué sucede si un peluquero o administrador intenta registrarse como si fuera un cliente nuevo (o
  viceversa) usando el mismo email? El sistema debe tratar el email como identificador único de una
  única cuenta.
- ¿Qué sucede si el número de peluqueros crece más allá de los 2 iniciales? El sistema debe seguir
  funcionando sin cambios, ya que el número de peluqueros no es un límite fijo del diseño.
- ¿Qué sucede cuando un cliente cancela un turno? Ese día y horario deben quedar disponibles
  nuevamente para que cualquier cliente (incluido el mismo) pueda reservarlos.
- ¿Qué sucede si un cliente intenta cancelar un turno que ya se realizó o que pertenece a otro
  cliente? El sistema debe rechazar la cancelación.
- ¿Qué sucede si una persona intenta registrarse públicamente indicando que es peluquero? El
  sistema no debe ofrecerle esa opción: el registro público solo crea cuentas de cliente; las
  cuentas de peluquero las crea exclusivamente el administrador.
- ¿Qué sucede si el administrador intenta crear un turno para una persona que todavía no tiene
  cuenta de cliente registrada? El sistema debe exigir que el cliente ya tenga una cuenta
  existente; no se contempla la creación de clientes "al vuelo" desde esa pantalla en esta versión.
- ¿Qué sucede si un cliente que ya tiene un turno reservado a las 10:00 con un peluquero intenta
  reservar otro turno a las 10:00 con un peluquero distinto? El sistema debe rechazar la segunda
  reserva, ya que un cliente no puede tener dos turnos simultáneos.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema DEBE permitir que una persona se registre públicamente como cliente
  indicando nombre, apellido, email y contraseña. El registro público NO DEBE permitir crear
  cuentas de peluquero ni de administrador.
- **FR-002**: El sistema DEBE asignar a toda cuenta registrada un atributo `esPeluquero`, con valor
  falso para clientes y verdadero para peluqueros.
- **FR-003**: El sistema DEBE contar con una cuenta de administrador (dueño de la peluquería)
  definida con el mismo esquema de datos que clientes y peluqueros (nombre, apellido, email,
  contraseña), distinguida mediante un atributo `esAdmin` con valor verdadero.
- **FR-004**: El sistema DEBE permitir a cualquier cuenta registrada (cliente, peluquero o
  administrador) iniciar sesión con su email y contraseña.
- **FR-005**: El sistema DEBE permitir a un cliente autenticado cerrar su sesión en cualquier
  momento.
- **FR-006**: El sistema DEBE permitir a un cliente autenticado consultar el historial completo de
  los turnos que reservó (vigentes, pasados y cancelados), mostrando día, horario, peluquero,
  servicio, precio y si el turno está cancelado.
- **FR-007**: El sistema DEBE permitir a un cliente autenticado reservar un nuevo turno
  seleccionando un peluquero, un día, un horario disponible de ese peluquero para ese día, y un
  servicio (Corte de pelo, Barba, o Corte y Barba).
- **FR-008**: El sistema DEBE impedir que se reserve un turno para un peluquero, día y horario que
  ya se encuentra ocupado por otro turno.
- **FR-009**: El sistema DEBE soportar un número variable de peluqueros (al menos 2 al momento de
  lanzamiento), permitiendo agregar más peluqueros en el futuro sin rediseñar el sistema.
- **FR-010**: El sistema DEBE permitir a un peluquero autenticado visualizar únicamente los turnos
  que tiene ocupados (día y horario de cada uno).
- **FR-011**: Todo turno gestionado por el sistema DEBE registrar un día, un horario, un servicio y
  un precio.
- **FR-012**: El sistema DEBE permitir al administrador acceder a un panel desde el cual pueda ver y
  controlar la totalidad de los usuarios (clientes y peluqueros) y la totalidad de los turnos del
  sistema.
- **FR-013**: El sistema DEBE restringir las acciones disponibles según el tipo de cuenta autenticada
  (cliente, peluquero o administrador), de modo que ningún tipo de usuario pueda realizar acciones
  reservadas a otro tipo sin la autorización correspondiente.
- **FR-014**: El sistema DEBE rechazar el registro de una nueva cuenta si el email indicado ya
  pertenece a una cuenta existente.
- **FR-015**: El sistema DEBE permitir a un cliente autenticado cancelar un turno propio que todavía
  no se haya realizado. El sistema NO DEBE permitir modificar un turno ya reservado (día, horario,
  peluquero o servicio); para cambiar cualquiera de esos datos, el cliente debe cancelar el turno
  existente y reservar uno nuevo.
- **FR-016**: El sistema DEBE ofrecer turnos de 1 hora de duración, de lunes a sábado, en dos
  franjas horarias diarias iguales para todos los peluqueros: de 10:00 a 12:00 y de 14:00 a 19:00
  (sin atención de 12:00 a 14:00 ni los domingos).
- **FR-017**: El sistema DEBE calcular el precio de cada turno según el servicio elegido por el
  cliente al reservar, tomándolo de un catálogo fijo de servicios: Corte de pelo ($20.000), Barba
  ($15.000), y Corte y Barba ($25.000).
- **FR-018**: Al cancelar un turno (FR-015), el sistema DEBE liberar automáticamente ese día y
  horario del peluquero correspondiente para que vuelva a estar disponible para cualquier cliente.
- **FR-019**: El sistema DEBE permitir únicamente al administrador crear cuentas de peluquero
  (nombre, apellido, email, contraseña, `esPeluquero = true`) desde su panel; estas cuentas no se
  crean mediante el registro público.
- **FR-020**: El sistema DEBE permitir al administrador crear un turno en nombre de un cliente
  (seleccionando cliente, peluquero, día, horario disponible y servicio), sujeto a las mismas
  reglas de disponibilidad que una reserva hecha por el propio cliente (FR-007, FR-008, FR-016).
- **FR-021**: El sistema DEBE permitir al administrador cancelar cualquier turno del sistema
  (de cualquier cliente), liberando el día y horario correspondiente (ver FR-018).
- **FR-022**: El sistema NO DEBE permitir al administrador modificar (reprogramar) un turno ya
  creado; para cambiarlo, el administrador debe cancelarlo y crear uno nuevo.
- **FR-023**: El sistema DEBE determinar si un turno es pasado o futuro comparando su día y
  horario con la fecha y hora actual, sin requerir un estado adicional de "realizado" en el
  modelo de datos.
- **FR-024**: El sistema DEBE impedir que un mismo cliente tenga dos turnos reservados para el
  mismo día y horario, sin importar si son con peluqueros distintos (ver FR-008 para la regla
  equivalente del lado del peluquero).

### Key Entities *(include if feature involves data)*

- **Usuario**: representa a toda persona con cuenta en el sistema (cliente, peluquero o
  administrador). Atributos: nombre, apellido, email (único), contraseña, `esPeluquero`
  (true/false), `esAdmin` (true/false). Las cuentas con `esPeluquero = true` solo las crea el
  administrador; el resto de las cuentas de cliente se crean mediante registro público.
- **Turno**: representa una reserva concreta. Atributos: día, horario (de 1 hora de duración),
  precio (tomado del servicio elegido al momento de reservar), estado (reservado/cancelado; no
  existe un estado adicional para turnos ya realizados — un turno "reservado" cuyo día y horario ya
  pasaron se considera parte del historial simplemente por comparación de fecha/hora, sin cambiar
  de estado). Se relaciona con un Usuario-cliente (quien reservó), un Usuario-peluquero (quien lo
  atiende) y un Servicio (qué se realiza en ese turno).
- **Servicio**: representa el tipo de trabajo que se realiza en un turno, con un catálogo fijo para
  esta versión: Corte de pelo ($20.000), Barba ($15.000), Corte y Barba ($25.000). Atributos:
  nombre, precio.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Un cliente nuevo puede registrarse, iniciar sesión y reservar su primer turno en
  menos de 3 minutos, sin asistencia externa.
- **SC-002**: El 100% de los turnos reservados en el sistema no presentan solapamiento de día y
  horario para un mismo peluquero.
- **SC-003**: Un peluquero puede conocer la totalidad de sus turnos ocupados del día consultando una
  única pantalla, sin necesidad de comunicarse por fuera del sistema (reemplazo total de la
  coordinación manual por WhatsApp).
- **SC-004**: El administrador puede obtener una visión completa de todos los turnos y usuarios del
  sistema sin necesidad de solicitar esa información a los peluqueros o clientes.
- **SC-005**: El sistema sigue funcionando sin cambios de diseño al incorporar un tercer peluquero o
  más, más allá de los 2 iniciales.
- **SC-006**: Un cliente puede cancelar un turno propio y ese horario queda disponible para otro
  cliente en menos de 1 minuto.

## Assumptions

- La autenticación es por email y contraseña (sesión estándar); no se especificaron mecanismos
  adicionales (OAuth, SSO, verificación en dos pasos), por lo que quedan fuera de alcance de esta
  versión.
- Las reservas pueden cancelarse (no modificarse) por el propio cliente; no se especificó una
  anticipación mínima para cancelar, por lo que se asume que puede cancelarse en cualquier momento
  antes del inicio del turno.
- El horario de atención (lunes a sábado, 10:00–12:00 y 14:00–19:00, turnos de 1 hora) es el mismo
  para todos los peluqueros en esta versión; no se contempla horario individual por peluquero ni
  configuración de horarios desde el panel de administración todavía.
- El catálogo de servicios y sus precios (Corte de pelo $20.000, Barba $15.000, Corte y Barba
  $25.000) se asume fijo para esta versión; agregar, quitar o modificar servicios/precios desde el
  panel de administración queda fuera de alcance salvo que se indique lo contrario en una futura
  iteración.
- Se asume que el email es el identificador único de cada cuenta (no puede haber dos cuentas con el
  mismo email, sin importar si una es cliente y otra peluquero).
- Se asume que existe una única cuenta de administrador por instancia del sistema (el dueño de la
  peluquería), sin un flujo de alta de múltiples administradores en esta versión.
- Las cuentas de peluquero las crea el administrador indicando directamente nombre, apellido,
  email y una contraseña inicial (no se contempla un flujo de invitación por email en esta
  versión); el peluquero puede cambiar esa contraseña luego de iniciar sesión por primera vez.
- Cuando el administrador crea un turno en nombre de un cliente, se asume que selecciona a un
  cliente ya registrado en el sistema; no se contempla el alta de un cliente nuevo desde esa misma
  pantalla en esta versión.
- Esta especificación no define proveedores de hosting, infraestructura ni tecnología de
  implementación, en línea con la constitución del proyecto (`.specify/memory/constitution.md`),
  que deja esas decisiones pendientes de una futura enmienda.
- **Volumen y escala**: se asume el volumen típico de un negocio pequeño (2 peluqueros iniciales,
  pocas decenas de turnos por día en total); no se definen requisitos de volumen masivo de datos
  ni de arquitectura distribuida para esta versión.
- **Rendimiento y carga**: se asume una cantidad de usuarios concurrentes típica de un negocio
  pequeño (clientes, 2 peluqueros y 1 administrador); no se definen metas numéricas de rendimiento
  (tiempo de respuesta, throughput) más allá de que el sistema responda con fluidez en un uso
  normal. No se requiere diseño para alta concurrencia ni picos de tráfico masivos.
- **Disponibilidad y observabilidad**: no se define un acuerdo de nivel de servicio (SLA) de
  disponibilidad ni requisitos formales de monitoreo/alertas para esta versión; alcanza con el
  comportamiento estándar de una aplicación web, sin garantías adicionales de uptime.
- **Accesibilidad y localización**: no se definen requisitos de accesibilidad (por ejemplo,
  pautas WCAG) ni soporte multi-idioma para esta versión; el sistema es exclusivamente en español
  (ver Principio I de la constitución), orientado a un uso estándar en navegador de escritorio y
  celular.
- **Notificaciones**: el sistema no envía recordatorios ni notificaciones automáticas (email, SMS,
  push) al reservar, cancelar o acercarse la fecha de un turno en esta versión; toda la
  información se consulta dentro del propio sistema (historial del cliente, agenda del peluquero,
  panel del administrador).
- **Limitación de tasa de uso (rate limiting)**: no se define un mecanismo específico de
  limitación de solicitudes para esta versión, más allá de buenas prácticas estándar de seguridad
  básica (por ejemplo, limitar intentos de inicio de sesión fallidos no es un requisito obligatorio
  de esta versión).

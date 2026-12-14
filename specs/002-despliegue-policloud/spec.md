# Feature Specification: Despliegue de Ulicut en Policloud

**Feature Branch**: `002-despliegue-policloud`

**Created**: 2026-12-14

**Status**: Draft

**Input**: User description: "para levantar el proyecto utilizaremos: https://policloud.ipm.edu.ar"

**Input (ampliación 2026-12-14)**: "el frontend de nuestro proyecto debera ser multistage. tanto el front como el back deberan tener sus propias imagenes docker y sus propias url en policloud. el backend te debera llevar a una pagina para verificar que esta corriendo correctamente, mientras que el front te debera llevar al front del sitio. todo el proycto estara alojado en github. por ende si se realiza un push, se deberan realizar los cambios automaticamente"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Sistema publicado y accesible en Policloud (Priority: P1)

El equipo del proyecto publica el sistema de reserva de turnos (Ulicut) en la plataforma
institucional Policloud (`https://policloud.ipm.edu.ar`), de modo que cualquier persona con la
dirección web asignada pueda abrir el sistema desde un navegador, sin necesidad de que alguien lo
ejecute en su computadora personal.

**Why this priority**: Sin una instancia publicada y accesible, la funcionalidad de reserva de
turnos (spec `001-reserva-turnos`) no llega a ningún usuario real ni puede evaluarse; es el
requisito mínimo para "levantar el proyecto".

**Independent Test**: Puede probarse de forma aislada abriendo la dirección web asignada al sistema
desde un navegador en un equipo distinto al que se usó para publicarlo y verificando que se
muestre la pantalla inicial de Ulicut.

**Acceptance Scenarios**:

1. **Given** el sistema publicado en Policloud, **When** una persona abre la dirección web del
   frontend desde un navegador, **Then** se muestra la pantalla inicial de Ulicut (inicio de sesión
   / registro) en español.
2. **Given** el sistema publicado, **When** el equipo accede al panel de Policloud con sus
   credenciales institucionales, **Then** puede ver el proyecto Ulicut listado con su estado de
   ejecución (en funcionamiento o detenido).
3. **Given** el sistema publicado, **When** una persona accede desde un equipo distinto al del
   equipo de desarrollo (por ejemplo, desde un celular o desde otra computadora de la red
   institucional), **Then** el sistema responde igual que para cualquier otro usuario.

---

### User Story 2 - Funcionalidad completa operando en el entorno publicado (Priority: P1)

Una vez publicado, el sistema permite completar los flujos principales de negocio definidos en
`001-reserva-turnos` (registro e inicio de sesión, reserva de turno, agenda del peluquero, historial
y cancelación del cliente, panel del administrador) con el mismo comportamiento que en el entorno de
desarrollo, y los datos registrados se conservan entre usos.

**Why this priority**: Un sistema accesible pero que no persiste datos o que se comporta distinto no
cumple el objetivo de reemplazar la coordinación manual por WhatsApp; la publicación solo es útil
si el sistema funciona de punta a punta.

**Independent Test**: Puede probarse de forma aislada, en la instancia publicada, registrando un
cliente, reservando un turno, iniciando sesión como peluquero para ver ese turno y como
administrador para verlo en el panel.

**Acceptance Scenarios**:

1. **Given** el sistema publicado, **When** un cliente se registra, inicia sesión y reserva un
   turno, **Then** el turno queda registrado y es visible para el peluquero correspondiente y para
   el administrador.
2. **Given** datos ya cargados (usuarios y turnos) en el sistema publicado, **When** el sistema se
   reinicia o se vuelve a publicar una nueva versión, **Then** los usuarios y turnos previos
   siguen disponibles sin pérdida.
3. **Given** el sistema publicado, **When** se intenta acceder a una funcionalidad reservada a otro
   tipo de cuenta (por ejemplo, un cliente intenta abrir el panel de administración), **Then** el
   acceso es denegado igual que en el entorno de desarrollo.

---

### User Story 3 - Cuenta de administrador inicial y datos de arranque (Priority: P2)

Al poner en marcha el sistema por primera vez en Policloud, existe una cuenta de administrador (dueño
de la peluquería) lista para usar, de modo que el dueño pueda iniciar sesión, dar de alta a los
peluqueros y comenzar a operar sin intervención técnica adicional.

**Why this priority**: Las cuentas de peluquero solo las crea el administrador (spec
`001-reserva-turnos`); sin un administrador inicial, la instancia publicada no puede ponerse en
marcha de forma autónoma.

**Independent Test**: Puede probarse de forma aislada en una instancia recién publicada y sin datos
previos: iniciar sesión con la cuenta de administrador inicial y crear una cuenta de peluquero.

**Acceptance Scenarios**:

1. **Given** una instancia recién publicada sin datos previos, **When** el dueño inicia sesión con
   las credenciales de administrador inicial, **Then** accede a su panel de administración.
2. **Given** el administrador autenticado en la instancia publicada, **When** crea una cuenta de
   peluquero, **Then** esa persona puede iniciar sesión como peluquero.
3. **Given** una instancia que ya tiene una cuenta de administrador, **When** el sistema se vuelve a
   publicar o reiniciar, **Then** no se crea una segunda cuenta de administrador ni se pisan las
   credenciales existentes.

---

### User Story 4 - Actualización de versiones y recuperación ante fallos (Priority: P3)

El equipo puede publicar una nueva versión del sistema en Policloud cuando corrige errores o agrega
funcionalidades, y puede volver a la versión anterior si la nueva presenta fallas, sin perder los
datos del negocio.

**Why this priority**: Aporta mantenibilidad y tranquilidad operativa, pero el sistema ya genera
valor con una primera publicación estable (User Stories 1 a 3).

**Independent Test**: Puede probarse de forma aislada publicando una segunda versión con un cambio
visible, verificándolo en la dirección web, y luego volviendo a la versión anterior y
verificando que los datos de usuarios y turnos permanecen intactos.

**Acceptance Scenarios**:

1. **Given** el sistema publicado, **When** el equipo publica una nueva versión, **Then** la
   dirección web pasa a mostrar la nueva versión sin que los usuarios deban hacer nada y sin
   pérdida de datos.
2. **Given** una nueva versión con fallas, **When** el equipo decide volver a la versión anterior,
   **Then** el sistema vuelve a funcionar como antes y conserva los datos registrados.
3. **Given** una publicación que falla durante su puesta en marcha, **When** el equipo consulta el
   estado en Policloud, **Then** ve claramente que la publicación falló y la versión anterior (si
   existe) sigue disponible para los usuarios.

---

### User Story 5 - Frontend y backend como componentes independientes (Priority: P2)

El frontend (sitio web que ven los usuarios) y el backend (lógica y datos del sistema) se publican
como dos componentes separados en Policloud: cada uno con su propia imagen Docker y su propia
dirección web. La dirección del frontend lleva al sitio de Ulicut; la dirección del backend lleva a
una página de verificación que confirma que el backend está corriendo correctamente.

**Why this priority**: Permite actualizar, reiniciar y diagnosticar cada componente por separado, y
verificar rápidamente si una falla está en el sitio o en el backend, sin depender de la pantalla de
login.

**Independent Test**: Puede probarse de forma aislada abriendo la dirección del backend y
verificando que muestre la página de verificación, y luego abriendo la dirección del frontend y
verificando que muestre el sitio.

**Acceptance Scenarios**:

1. **Given** el backend publicado, **When** una persona abre su dirección web en un navegador,
   **Then** se muestra una página de verificación que indica que el backend está corriendo
   correctamente.
2. **Given** el backend publicado pero sin poder comunicarse con el almacenamiento de datos,
   **When** se abre la página de verificación, **Then** indica claramente que hay un problema en
   lugar de informar que todo funciona.
3. **Given** el frontend publicado, **When** una persona abre su dirección web, **Then** se muestra
   el sitio de Ulicut y no la página de verificación del backend.
4. **Given** ambos componentes publicados, **When** el equipo reinicia o actualiza solo uno de
   ellos, **Then** el otro sigue funcionando sin interrupciones.
5. **Given** ambos componentes publicados, **When** un usuario opera en el sitio (por ejemplo
   reserva un turno), **Then** el frontend se comunica correctamente con el backend a través de su
   dirección propia.
6. **Given** la construcción de la imagen del frontend, **When** finaliza, **Then** la imagen
   resultante contiene únicamente lo necesario para servir el sitio ya compilado, sin las
   herramientas ni el código fuente usados para construirlo (construcción en múltiples etapas).

---

### User Story 6 - Publicación automática al hacer push en GitHub (Priority: P2)

Todo el proyecto está alojado en GitHub. Cuando un integrante del equipo hace un push a la rama
principal, el sistema construye las imágenes del frontend y del backend, ejecuta las pruebas y
publica automáticamente las nuevas versiones en Policloud, sin pasos manuales.

**Why this priority**: Elimina el trabajo manual y los errores al publicar, y garantiza que lo que
está en la rama principal es lo que está publicado.

**Independent Test**: Puede probarse de forma aislada haciendo un push de un cambio visible en el
frontend a la rama principal y verificando, sin intervención manual, que la dirección del frontend
muestre el cambio.

**Acceptance Scenarios**:

1. **Given** el proyecto en GitHub, **When** se hace un push a la rama principal con un cambio
   válido, **Then** se construyen las imágenes y se publican las nuevas versiones en Policloud
   automáticamente.
2. **Given** un push cuyas pruebas fallan, **When** se ejecuta el proceso automático, **Then** NO
   se publica la nueva versión y el equipo puede ver el motivo del fallo en GitHub; la versión
   anterior sigue sirviendo a los usuarios.
3. **Given** un push que solo modifica el frontend (o solo el backend), **When** termina el proceso
   automático, **Then** el sistema publicado refleja ese cambio y ambos componentes siguen
   funcionando de forma coherente.
4. **Given** un push a una rama distinta de la principal, **When** se ejecuta el proceso, **Then**
   no se publica nada en Policloud.

### Edge Cases

- ¿Qué sucede si la construcción de una imagen falla? No se publica ninguna versión y la anterior
  se mantiene.
- ¿Qué sucede si el frontend se publica antes que el backend y las versiones son incompatibles? El
  proceso automático debe publicar ambos componentes de manera coordinada para evitar un periodo
  prolongado de incompatibilidad.
- ¿Qué sucede si las credenciales de GitHub hacia Policloud (o viceversa) caducan o son inválidas?
  El proceso automático debe fallar de forma visible sin publicar.
- ¿Qué sucede si Policloud no está disponible en el momento del push? El proceso falla de forma
  visible y puede reintentarse sin hacer un nuevo cambio.
- ¿Qué sucede si el sistema publicado se detiene? Los usuarios no
  podrán acceder; el equipo debe poder detectar el estado (en funcionamiento / detenido) desde el
  panel de Policloud y volver a iniciarlo.
- ¿Qué sucede si la publicación se hace sin las credenciales o parámetros de configuración
  requeridos? La puesta en marcha debe fallar de forma visible e informar qué falta, en lugar de
  iniciar un sistema incompleto o inseguro.
- ¿Qué sucede si se vuelve a publicar el sistema con una instancia que ya tiene datos? Los datos
  existentes (usuarios y turnos) deben conservarse.
- ¿Qué sucede si una persona intenta acceder a la dirección web mediante una conexión no cifrada?
  El sistema debe atenderla únicamente de forma segura o redirigirla a la dirección segura, para
  proteger las contraseñas que se envían al iniciar sesión.
- ¿Qué sucede si las credenciales de administrador inicial quedan expuestas (por ejemplo, en el
  repositorio de código)? No deben almacenarse en texto plano dentro del repositorio; se
  proporcionan solo en la configuración del entorno publicado.
- ¿Qué sucede si dos publicaciones se lanzan casi al mismo tiempo? Debe quedar activa una única
  versión coherente del sistema.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema DEBE poder publicarse y ejecutarse en la plataforma institucional Policloud
  (`https://policloud.ipm.edu.ar`) y quedar accesible desde un navegador mediante direcciones web
  asignadas (una para el frontend y otra para el backend, ver FR-015 y FR-016).
- **FR-002**: El sistema publicado DEBE ofrecer todas las funcionalidades de la especificación
  `001-reserva-turnos` con el mismo comportamiento que en el entorno de desarrollo.
- **FR-003**: El sistema publicado DEBE conservar los datos del negocio (usuarios, turnos y
  servicios) entre reinicios y entre publicaciones de nuevas versiones.
- **FR-004**: El sistema publicado DEBE atenderse únicamente mediante conexión segura (cifrada), o
  redirigir automáticamente las conexiones no cifradas a la versión segura.
- **FR-005**: Las credenciales y parámetros sensibles del entorno publicado (por ejemplo, la
  contraseña de la cuenta de administrador inicial y los accesos a los datos) NO DEBEN almacenarse
  en el repositorio de código; DEBEN proporcionarse únicamente como configuración del entorno
  publicado.
- **FR-006**: Al ponerse en marcha por primera vez, el sistema DEBE crear la cuenta de administrador
  inicial (dueño de la peluquería) a partir de la configuración del entorno, sin intervención
  manual sobre los datos.
- **FR-007**: El sistema NO DEBE crear una cuenta de administrador adicional ni modificar las
  credenciales del administrador existente al reiniciarse o volver a publicarse.
- **FR-008**: El sistema DEBE negarse a iniciar, informando qué configuración falta, cuando falten
  parámetros obligatorios del entorno.
- **FR-009**: El equipo DEBE poder publicar una nueva versión del sistema y volver a la versión
  anterior desde Policloud, sin pérdida de datos.
- **FR-010**: El equipo DEBE poder consultar desde Policloud si el sistema está en funcionamiento o
  detenido, y poder iniciarlo o detenerlo.
- **FR-011**: El equipo DEBE poder consultar los registros de funcionamiento (logs) del sistema
  publicado desde Policloud para diagnosticar fallas.
- **FR-012**: Una publicación fallida NO DEBE interrumpir la versión anterior que esté sirviendo a
  los usuarios.
- **FR-013**: Los pasos para publicar, actualizar y volver a una versión anterior DEBEN quedar
  documentados en español dentro del repositorio, de forma que cualquier integrante del equipo pueda
  repetirlos.
- **FR-014**: Las decisiones de infraestructura y despliegue adoptadas (uso de Policloud) DEBEN
  registrarse en la constitución del proyecto mediante una enmienda, ya que actualmente figuran como
  pendientes.

- **FR-015**: El frontend y el backend DEBEN publicarse como componentes independientes, cada uno
  con su propia imagen Docker y su propia dirección web en Policloud.
- **FR-016**: La dirección web del frontend DEBE llevar al sitio de Ulicut, y la dirección web del
  backend DEBE llevar a una página de verificación de estado.
- **FR-017**: La página de verificación del backend DEBE indicar que el backend está corriendo
  correctamente solo cuando puede operar con sus datos, y DEBE indicar un problema en caso
  contrario; NO DEBE exponer información sensible (credenciales, parámetros internos).
- **FR-018**: La imagen Docker del frontend DEBE construirse en múltiples etapas (multistage): una
  etapa de compilación y una etapa final que solo contenga lo necesario para servir el sitio
  compilado.
- **FR-019**: El frontend DEBE comunicarse con el backend usando la dirección web propia del
  backend, configurable por entorno sin recompilar el código fuente del repositorio.
- **FR-020**: El proyecto DEBE alojarse en GitHub, y un push a la rama principal DEBE disparar
  automáticamente la construcción de las imágenes, la ejecución de las pruebas y la publicación en
  Policloud, sin pasos manuales.
- **FR-021**: El proceso automático NO DEBE publicar una nueva versión si las pruebas o la
  construcción fallan, y DEBE mantener la versión anterior sirviendo a los usuarios.
- **FR-022**: El proceso automático DEBE ejecutarse solo ante cambios en la rama principal; los
  push a otras ramas no DEBEN publicar nada.
- **FR-023**: El resultado de cada ejecución automática (éxito o fallo y su motivo) DEBE ser
  consultable por el equipo en GitHub.

### Key Entities *(include if feature involves data)*

- **Entorno publicado**: la instancia del sistema ejecutándose en Policloud. Atributos: dirección
  web, estado (en funcionamiento / detenido / falló la publicación), versión activa.
- **Configuración del entorno**: conjunto de parámetros propios del entorno publicado (credenciales
  de administrador inicial, accesos a los datos, dirección web pública). Se mantiene fuera del
  repositorio de código.
- **Componente publicado**: cada una de las dos partes del sistema (frontend, backend). Atributos:
  imagen Docker propia, dirección web propia, estado. Se relaciona con una Versión publicada.
- **Ejecución automática**: corrida del proceso de construcción, prueba y publicación disparada por
  un push en GitHub. Atributos: cambio que la originó, resultado (éxito/fallo), motivo.
- **Versión publicada**: una edición concreta del sistema desplegada en el entorno. Se relaciona con
  el Entorno publicado (una versión activa a la vez) y permite volver a una versión anterior.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Una persona que no participó del desarrollo puede abrir el sitio desde su navegador
  con la dirección web del frontend y ver la pantalla inicial en menos de 10 segundos.
- **SC-002**: El 100% de los flujos principales de `001-reserva-turnos` (registro, inicio de
  sesión, reserva, agenda del peluquero, historial/cancelación y panel del administrador) pueden
  completarse en el entorno publicado.
- **SC-003**: El 100% de los usuarios y turnos cargados antes de un reinicio o de una nueva
  publicación siguen disponibles después.
- **SC-004**: Un integrante del equipo, siguiendo únicamente la documentación del repositorio,
  puede publicar el sistema desde cero en Policloud en menos de 30 minutos.
- **SC-005**: El equipo puede volver a la versión anterior ante una publicación defectuosa en
  menos de 10 minutos, sin pérdida de datos.
- **SC-006**: Ninguna credencial ni parámetro sensible del entorno publicado aparece en el
  repositorio de código.
- **SC-007**: Un cambio válido en la rama principal de GitHub queda publicado y visible en Policloud
  en menos de 15 minutos desde el push, sin intervención manual.
- **SC-008**: El 100% de los push con pruebas o construcción fallidas resultan en cero
  publicaciones nuevas, manteniéndose la versión anterior.
- **SC-009**: Cualquier persona puede confirmar en menos de 10 segundos, abriendo la dirección del
  backend, si este está corriendo correctamente.

## Assumptions

- Policloud (`https://policloud.ipm.edu.ar`) es una plataforma institucional del IPM para alojar
  aplicaciones; su pantalla de acceso muestra una consola de administración de despliegues
  (aparenta ser una instancia de Dokploy). Se asume que el equipo cuenta o puede obtener
  credenciales para usarla.
- Se asume que Policloud permite publicar aplicaciones web con almacenamiento persistente de datos,
  asignar una dirección web y proveer conexión segura; si alguna de estas capacidades no estuviera
  disponible, deberá revisarse esta especificación.
- La dirección web pública concreta del sistema (subdominio o ruta) la asigna o confirma el
  responsable de Policloud; esta especificación no la fija.
- El alcance es un único entorno publicado (el de uso real); no se contemplan entornos separados de
  pruebas o preproducción en esta versión.
- Se asume una cuenta única de administrador inicial, consistente con `001-reserva-turnos`.
- El volumen y la carga esperados son los de un negocio pequeño (2 peluqueros iniciales, pocas
  decenas de turnos por día); no se definen requisitos de alta disponibilidad, escalado automático
  ni SLA formal.
- Las copias de seguridad automáticas de los datos no son obligatorias en esta versión, salvo que
  Policloud las ofrezca de forma nativa; conservar los datos entre reinicios y publicaciones (FR-003)
  sí es obligatorio.
- Los detalles técnicos de cómo se empaqueta y publica el sistema (contenedores, pipelines,
  variables concretas) quedan para la fase de planificación (`/speckit-plan`) y no forman parte de
  esta especificación.
- Esta funcionalidad depende de `001-reserva-turnos` y de la constitución del proyecto
  (`.specify/memory/constitution.md`), que hoy deja la infraestructura como PENDIENTE y requerirá
  una enmienda (FR-014).

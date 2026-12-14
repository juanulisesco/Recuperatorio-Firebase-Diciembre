# Guía de validación: ABM de Turnos Disponibles

Valida de punta a punta la funcionalidad. Contratos en
[contracts/horarios-excepcionales.openapi.yaml](contracts/horarios-excepcionales.openapi.yaml);
reglas y entidades en [data-model.md](data-model.md).

## Requisitos previos

- Funcionalidad base de `001-reserva-turnos` implementada (usuarios, turnos, login, disponibilidad
  habitual).
- JDK 21, Node.js LTS, sin Docker: las pruebas usan PostgreSQL embebido.
- Un administrador, un peluquero y dos clientes cargados. Se usan `$TOKEN_ADMIN` y `$TOKEN_CLIENTE`
  obtenidos con el inicio de sesión de `001`, y `$BASE=http://localhost:8080/api`.

## Pruebas automatizadas

```bash
cd backend && ./mvnw verify      # unitarias + integración (PostgreSQL embebido)
cd frontend && npm test          # Vitest + React Testing Library
```

Resultado esperado: todo en verde, incluidos los casos de solapamiento, concurrencia y permisos.

## Escenarios manuales

Usar una fecha futura que sea domingo (`$DOMINGO`, formato `YYYY-MM-DD`).

1. **Alta (US1)**
   `curl -X POST $BASE/horarios-excepcionales -H "Authorization: Bearer $TOKEN_ADMIN" -H "Content-Type: application/json" -d '{"peluqueroId":2,"fechaHoraInicio":"'$DOMINGO'T20:17:00"}'`
   Esperado: `201`, `estado = LIBRE`, `fechaHoraFin` = `20:17 + 1 h` del mismo día.
2. **Visibilidad para clientes (US1)**
   `curl "$BASE/peluqueros/2/horarios-disponibles?fecha=$DOMINGO" -H "Authorization: Bearer $TOKEN_CLIENTE"`
   Esperado: aparece el horario con `origen = EXCEPCIONAL`.
3. **Rechazos (US1)**: repetir el alta (`409 SOLAPAMIENTO_HORARIO_EXCEPCIONAL`); crear un lunes
   a las `10:30` (`409 SOLAPAMIENTO_JORNADA_HABITUAL`); crear en una fecha pasada
   (`400 FECHA_PASADA`); usar `$TOKEN_CLIENTE` (`403`).
4. **Listado y filtros (US2)**: `GET $BASE/horarios-excepcionales?peluqueroId=2&fecha=$DOMINGO`
   muestra el horario; sin datos devuelve `[]`.
5. **Reserva y bloqueo (US3, US4)**: reservar el horario como cliente con el flujo de `001`;
   luego `PUT` y `DELETE` sobre el horario devuelven `409 HORARIO_RESERVADO`.
6. **Liberación (FR-013)**: cancelar el turno; el horario vuelve a `estado = LIBRE` y reaparece en
   el paso 2.
7. **Modificación y baja (US3, US4)**: `PUT` con otro inicio libre devuelve `200`;
   `DELETE` devuelve `204` y el horario deja de aparecer en el paso 2 y en el listado.
8. **Pantalla del administrador**: en `http://localhost:5173/admin/horarios-excepcionales` crear,
   filtrar, modificar y eliminar; un cliente que abre esa ruta es redirigido o recibe acceso
   denegado.

## Criterios de aceptación cubiertos

SC-001 a SC-005 de la spec se verifican con los pasos 1 a 8 y con las pruebas de integración de
concurrencia (dos altas simultáneas del mismo intervalo: solo una se confirma).

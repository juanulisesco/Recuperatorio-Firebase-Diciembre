# Modelo de despliegue (Fase 1): Despliegue de Ulicut en Policloud

Esta funcionalidad no cambia el modelo de datos del negocio (sin migraciones nuevas). Este documento
describe las entidades operativas de la spec, sus relaciones y sus estados. La lista completa de
variables y secretos está en [contracts/configuracion-entorno.md](contracts/configuracion-entorno.md).

## Entidades

### Entorno publicado

El proyecto "Ulicut" en Policloud (único entorno: producción).

| Atributo | Descripción |
|----------|-------------|
| `componentes` | Backend, frontend y base de datos |
| `url_frontend` / `url_backend` | Direcciones HTTPS asignadas por Policloud |
| `estado` | En funcionamiento, detenido o falló la publicación (derivado del estado de sus componentes) |

### Componente publicado

| Atributo | Descripción |
|----------|-------------|
| `nombre` | `ulicut-backend`, `ulicut-frontend` o la base de datos |
| `imagen` | `ghcr.io/<propietario>/ulicut-backend:<sha>` o `ulicut-frontend:<sha>` (la base usa la imagen oficial de PostgreSQL 16) |
| `url` | Dirección HTTPS propia (el backend lleva a la página de verificación; el frontend, al sitio) |
| `puerto_interno` | Backend: 8080; frontend: 8080 (nginx sin privilegios) |
| `estado` | Ver transiciones abajo |
| `configuracion` | Variables de entorno propias (ver contrato) |

### Versión publicada

Edición concreta de un componente, identificada por el SHA del commit que la originó (etiqueta de
imagen inmutable). Una sola versión activa por componente; las anteriores se conservan en el
registro. Backend y frontend de un mismo push comparten SHA.

### Configuración del entorno

Variables y secretos fuera del repositorio: en Policloud (por aplicación) y en GitHub (entorno
`produccion`). Obligatorias o no según el contrato.

### Ejecución automática

Corrida del workflow `ci-cd.yml`.

| Atributo | Descripción |
|----------|-------------|
| `disparador` | push a `main`, pull request o ejecución manual con etiqueta (rollback) |
| `commit` | SHA de origen |
| `etapas` | pruebas backend, pruebas frontend, verificación de imágenes, publicación, despliegue, verificación |
| `resultado` | éxito o fallo con motivo (visible en GitHub Actions) |

## Relaciones

```mermaid
erDiagram
    ENTORNO_PUBLICADO ||--|{ COMPONENTE_PUBLICADO : "tiene"
    COMPONENTE_PUBLICADO ||--o{ VERSION_PUBLICADA : "historial (una activa)"
    COMPONENTE_PUBLICADO ||--|| CONFIGURACION_ENTORNO : "usa"
    EJECUCION_AUTOMATICA ||--o{ VERSION_PUBLICADA : "produce y despliega"
```

## Estados y transiciones

### Componente (backend o frontend)

```mermaid
stateDiagram-v2
    [*] --> DESPLEGANDO: nueva versión (push a main o rollback manual)
    DESPLEGANDO --> EN_FUNCIONAMIENTO: chequeo de salud correcto
    DESPLEGANDO --> VERSION_ANTERIOR_ACTIVA: chequeo de salud fallido (rollback automático)
    VERSION_ANTERIOR_ACTIVA --> EN_FUNCIONAMIENTO: la anterior sigue sirviendo
    EN_FUNCIONAMIENTO --> DETENIDO: detención manual o caída
    DETENIDO --> DESPLEGANDO: inicio manual
```

### Ejecución automática

```mermaid
stateDiagram-v2
    [*] --> PRUEBAS
    PRUEBAS --> FALLIDA: pruebas o construcción fallan (no se publica nada)
    PRUEBAS --> PUBLICANDO_IMAGENES: todo correcto en main
    PUBLICANDO_IMAGENES --> DESPLEGANDO_BACKEND
    DESPLEGANDO_BACKEND --> FALLIDA: no responde con la versión nueva (frontend no se despliega)
    DESPLEGANDO_BACKEND --> DESPLEGANDO_FRONTEND
    DESPLEGANDO_FRONTEND --> VERIFICANDO
    VERIFICANDO --> EXITOSA: versiones nuevas visibles
    VERIFICANDO --> FALLIDA: versión nueva no visible en el plazo
```

## Reglas

| Regla | Requisito |
|-------|-----------|
| Solo `main` publica; el resto de ramas y los pull requests solo prueban | FR-022 |
| Sin pruebas verdes no hay publicación ni despliegue | FR-021 |
| Una sola ejecución de despliegue a la vez | Edge case de la spec |
| Ningún secreto en el repositorio ni en la imagen | FR-005, SC-006 |
| Falta de configuración obligatoria impide el arranque con mensaje claro | FR-008 |
| Los datos viven en el volumen de PostgreSQL, no en las imágenes | FR-003 |
| Backend y frontend usan imagen y URL propias | FR-015 |

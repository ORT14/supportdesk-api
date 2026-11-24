# SupportDesk API

[![CI](https://github.com/ORT14/supportdesk-api/actions/workflows/ci.yml/badge.svg)](https://github.com/ORT14/supportdesk-api/actions/workflows/ci.yml)

API REST de ticketing/helpdesk con **Java 21** y **Spring Boot 4**. Los clientes abren incidencias, los agentes las asignan, las trabajan y las resuelven, y todos pueden comentar. Los agentes también pueden dejar notas internas que el cliente no ve.

## Funcionalidades

- **Autenticación JWT** sin estado: registro público de clientes y login con token firmado (HS256).
- **Roles** `CUSTOMER`, `AGENT` y `ADMIN`, con permisos por endpoint (`@PreAuthorize`) y reglas en la capa de servicio.
- **Ciclo de vida de las incidencias** con transiciones validadas en el dominio.
- **Asignación** a agentes. Un agente que empieza a trabajar en una incidencia sin asignar se la queda.
- **Búsqueda** con filtros (estado, prioridad, agente, sin asignar, texto libre), paginación y ordenación limitada a campos permitidos.
- **Comentarios públicos y notas internas.**
- **Estadísticas** por estado para el equipo de soporte.
- **Gestión de usuarios** por administradores: alta de agentes y activación o desactivación de cuentas. Un token emitido antes de desactivar al usuario deja de funcionar.
- **Errores homogéneos** en formato [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457), con mensajes en español.
- **Documentación OpenAPI** interactiva con Swagger UI.

## Stack

| Área | Tecnología |
| --- | --- |
| Lenguaje | Java 21 |
| Framework | Spring Boot 4 (Web MVC, Data JPA, Security, OAuth2 Resource Server, Validation, Actuator) |
| Persistencia | PostgreSQL 17, Hibernate 7, Flyway |
| Seguridad | JWT (Nimbus), BCrypt |
| Documentación | springdoc-openapi (Swagger UI) |
| Tests | JUnit 5, Mockito, AssertJ, MockMvc, Testcontainers, JaCoCo |
| Infraestructura | Docker (build multi-etapa), Docker Compose, GitHub Actions |
| Pruebas manuales | Colección de [Bruno](https://www.usebruno.com/) incluida |

## Puesta en marcha

### Con Docker Compose (recomendado)

```bash
docker compose up --build
```

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health check: http://localhost:8080/actuator/health

Se arranca con el perfil `dev`, que carga estos usuarios de demostración:

| Rol | Email | Contraseña |
| --- | --- | --- |
| Administrador | `admin@supportdesk.local` | `Admin123!` |
| Agente | `agent@supportdesk.local` | `Agent123!` |
| Cliente | `customer@supportdesk.local` | `Customer123!` |

### En local con Maven

Hace falta un PostgreSQL. Puedes levantar solo la base de datos con Docker:

```bash
docker compose up -d db
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Variables de entorno

| Variable | Descripción | Por defecto |
| --- | --- | --- |
| `JWT_SECRET` | Secreto para firmar los tokens (mínimo 32 caracteres). **Obligatoria** fuera del perfil `dev`. | — |
| `DB_URL` | URL JDBC de PostgreSQL | `jdbc:postgresql://localhost:5432/supportdesk` |
| `DB_USERNAME` / `DB_PASSWORD` | Credenciales de la base de datos | `supportdesk` / `supportdesk` |
| `API_DOCS_ENABLED` | Activa Swagger UI y `/v3/api-docs` | `true` |

## Ejemplo rápido

```bash
# 1. Login como cliente
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"customer@supportdesk.local","password":"Customer123!"}' | jq -r .accessToken)

# 2. Abrir una incidencia
curl -s -X POST localhost:8080/api/tickets \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"title":"No puedo descargar la factura","description":"Error 500 al pulsar Descargar","priority":"HIGH"}'

# 3. Ver mis incidencias
curl -s localhost:8080/api/tickets -H "Authorization: Bearer $TOKEN"
```

La carpeta [`bruno/`](bruno) contiene una colección con el flujo completo: login, alta, trabajo del agente, comentarios, resolución y cierre. Ábrela en Bruno, elige el entorno `local` y ejecútala en orden.

## Endpoints

| Método | Ruta | Quién | Descripción |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Público | Registro de un cliente |
| `POST` | `/api/auth/login` | Público | Login, devuelve el JWT |
| `GET` | `/api/users/me` | Autenticado | Perfil del usuario actual |
| `GET` | `/api/users?role=AGENT` | Agente, admin | Lista de usuarios (p. ej. para asignar) |
| `POST` | `/api/users` | Admin | Alta de usuario con cualquier rol |
| `PATCH` | `/api/users/{id}/status` | Admin | Activar o desactivar un usuario |
| `POST` | `/api/tickets` | Autenticado | Abrir una incidencia |
| `GET` | `/api/tickets` | Autenticado | Buscar con filtros: `status`, `priority`, `assigneeId`, `unassigned`, `q`, `page`, `size`, `sort` |
| `GET` | `/api/tickets/{id}` | Autenticado | Detalle |
| `PATCH` | `/api/tickets/{id}/status` | Autenticado | Cambiar el estado (según las reglas de abajo) |
| `PUT` | `/api/tickets/{id}/assignee` | Agente, admin | Asignar a un agente |
| `PATCH` | `/api/tickets/{id}/priority` | Agente, admin | Cambiar la prioridad |
| `GET` | `/api/tickets/stats` | Agente, admin | Número de incidencias por estado |
| `GET` | `/api/tickets/{id}/comments` | Autenticado | Comentarios (el cliente no ve las notas internas) |
| `POST` | `/api/tickets/{id}/comments` | Autenticado | Comentar. `"internal": true` solo para agentes |

## Reglas de negocio

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> IN_PROGRESS: agente
    OPEN --> CANCELLED: cliente o agente
    IN_PROGRESS --> RESOLVED: agente
    IN_PROGRESS --> CANCELLED: agente
    RESOLVED --> CLOSED: cliente o agente
    RESOLVED --> IN_PROGRESS: reapertura
    CLOSED --> [*]
    CANCELLED --> [*]
```

- Un cliente solo ve sus propias incidencias. Si pide una ajena recibe **404** y no 403, para no revelar qué identificadores existen.
- Para pasar a `IN_PROGRESS` la incidencia tiene que estar asignada. Si un agente la empieza sin asignar, se le asigna a él.
- `CLOSED` y `CANCELLED` son estados finales: ya no admiten cambios ni comentarios.
- Solo se puede asignar a agentes o administradores activos.

## Decisiones técnicas

- **Lógica de dominio en la entidad.** `Ticket` valida sus propias transiciones (`TicketStatus.canTransitionTo`), así las reglas no se pueden saltar desde ningún servicio.
- **Bloqueo optimista** (`@Version`): si dos agentes modifican la misma incidencia a la vez, el segundo recibe un 409 en lugar de pisar los cambios del primero.
- **Sin N+1.** Los listados cargan solicitante y agente con `@EntityGraph` en una sola consulta. `open-in-view` está desactivado.
- **Esquema versionado con Flyway** y `ddl-auto=validate`: Hibernate nunca modifica la base de datos. Los datos de demostración están en una ubicación aparte que solo carga el perfil `dev`.
- **DTOs como `record`.** Las entidades nunca se exponen, y la contraseña cifrada no sale de la capa de persistencia.
- **Ordenación con lista blanca.** Evita ordenar por campos internos como `requester.passwordHash`.
- **Búsqueda de texto segura.** Los comodines `%` y `_` se escapan en las consultas `LIKE`.

## Tests

```bash
./mvnw verify
```

Ejecuta **51 tests** y genera el informe de cobertura en `target/site/jacoco/index.html` (cobertura de instrucciones superior al 90 %):

- **Unitarios:** transiciones de estado, reglas de la entidad `Ticket` y `TicketService` con Mockito.
- **De integración:** levantan la aplicación completa contra un PostgreSQL real con Testcontainers y prueban los endpoints con MockMvc (autenticación, permisos por rol, ciclo de vida, filtros, paginación, validaciones y comentarios).

Para los tests de integración hace falta tener Docker en marcha.

## Estructura

```
src/main/java/com/ort14/supportdesk
├── auth/        Login, emisión de JWT y usuario actual
├── comment/     Comentarios y notas internas
├── common/      Errores (Problem Details) y paginación
├── config/      Seguridad, JWT y OpenAPI
├── ticket/      Incidencias: entidad, reglas, búsqueda y API
└── user/        Usuarios y roles
src/main/resources/db
├── migration/   Esquema (Flyway)
└── seed/        Datos de demostración (solo perfil dev)
```

## Próximos pasos

- Refresh tokens y cierre de sesión.
- Adjuntos en las incidencias.
- Notificaciones por email al cambiar de estado.
- SLA por prioridad, con alertas de incidencias vencidas.

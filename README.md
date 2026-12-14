# API de Gestión de Eventos — Seguridad JWT, Flyway y OpenAPI

API REST en Spring Boot 4.0.5 y Java 25 para gestionar eventos, organizadores y participantes, protegida con autenticación JWT sin estado, control de acceso por roles, CORS configurado para cliente Angular, migraciones Flyway y contrato OpenAPI 3.1 versionado.

## Requisitos y arranque

Solo hace falta tener instalado Java 25. El proyecto incluye el wrapper de Gradle (`9.1.0`), así que no depende de tener Gradle instalado globalmente.

```bash
# Ejecutar toda la batería de tests (26 pruebas)
bash gradlew test

# Arrancar en perfil de desarrollo (H2 en memoria + migraciones Flyway + datos semilla)
bash gradlew bootRun --args='--spring.profiles.active=dev'
```

En el perfil `prod` (`application-prod.properties`), la conexión a PostgreSQL, la clave de firma JWT y los orígenes CORS se leen por variables de entorno (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`), con `spring.jpa.hibernate.ddl-auto=validate` para que Hibernate nunca cree ni modifique tablas automáticamente.

## Seguridad aplicada (JWT, roles y CORS)

La seguridad está configurada en `daw2a.gestioneventos.security.SecurityConfig` sin sesiones HTTP (`SessionCreationPolicy.STATELESS`):

- **Contraseñas:** hasheadas con `BCryptPasswordEncoder` al registrar el usuario. Ningún endpoint devuelve entidades JPA ni expone hashes de contraseña.
- **Tokens JWT (`jjwt 0.12.5`):** firmados con `HS256`, incluyendo `sub` (username), `iss` (`gestioneventos-api`), `roles` (`ROLE_PARTICIPANTE` o `ROLE_ORGANIZADOR`), `iat`, `exp` y un identificador único `jti`.
- **Filtro y revocación (`JwtAuthenticationFilter` + `TokenBlacklistService`):** en cada petición con cabecera `Authorization: Bearer <token>`, valida firma, emisor y fecha de expiración, comprueba que el `jti` no haya sido revocado en `/auth/logout` y carga el `Authentication` mediante `UsuarioDetailsService`.
- **Errores 400 / 401 / 403 / 404 / 409:** centralizados en `ApiExceptionHandler` (`@RestControllerAdvice`) devolviendo siempre el DTO `ApiError`.
- **CORS:** configurado en el `CorsConfigurationSource` de `SecurityConfig` para `/api/**` y `/auth/**`, permitiendo el origen del frontend Angular (`http://localhost:4200` por defecto, configurable en `app.cors.allowed-origins`), métodos `GET`, `POST`, `PUT`, `DELETE`, `OPTIONS` y cabeceras `Authorization`, `Content-Type` y `Accept`.

### Roles y permisos por ruta

Existen dos roles en el enum `Rol`: `PARTICIPANTE` (asignado por defecto en el registro si no se indica otro) y `ORGANIZADOR`.

| Ruta | Método | Acceso |
|---|---|---|
| `/auth/register`, `/auth/login` | `POST` | Público |
| `/api-docs/gestioneventos-v1.yaml` | `GET` | Público (contrato OpenAPI) |
| `/auth/me` | `GET` | Usuario autenticado |
| `/auth/logout` | `POST` | Usuario autenticado |
| `/api/v1/eventos/**`, `/api/v1/organizadores`, `/api/v1/participantes` | `GET` | Usuario autenticado (`PARTICIPANTE` u `ORGANIZADOR`) |
| `/api/v1/eventos/**`, `/api/v1/organizadores`, `/api/v1/participantes` | `POST`, `PUT`, `DELETE` | Solo `ORGANIZADOR` |

## Endpoints de autenticación y ejemplos de uso

### 1. Registro (`POST /auth/register`)

```json
// Request
{
  "username": "carlos_org",
  "email": "carlos@ejemplo.es",
  "password": "<TU_PASSWORD>",
  "rol": "ORGANIZADOR"
}

// Response (201 Created)
{
  "id": 1,
  "username": "carlos_org",
  "email": "carlos@ejemplo.es",
  "rol": "ORGANIZADOR"
}
```

### 2. Login (`POST /auth/login`)

```json
// Request
{
  "username": "carlos_org",
  "password": "<TU_PASSWORD>"
}

// Response (200 OK)
{
  "token": "<JWT_FIRMADO>",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "username": "carlos_org",
  "rol": "ORGANIZADOR"
}
```

### 3. Usar el token en peticiones protegidas (`/auth/me`, eventos y `/auth/logout`)

En todas las rutas protegidas hay que enviar la cabecera `Authorization: Bearer <token>`:

```bash
# Consultar perfil actual (200 OK)
curl -H "Authorization: Bearer <TOKEN>" http://localhost:8080/auth/me

# Crear un evento como ORGANIZADOR (201 Created; devuelve 403 si el token es de PARTICIPANTE)
curl -X POST http://localhost:8080/api/v1/eventos \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Jornadas DAW","descripcion":"Charla de APIs seguras","organizadorId":1}'

# Cerrar sesión invalidando el jti actual en memoria hasta su expiración
curl -X POST -H "Authorization: Bearer <TOKEN>" http://localhost:8080/auth/logout
```

## Migraciones Flyway y contrato OpenAPI

- `src/main/resources/db/migration/V1__esquema_inicial.sql`: crea secuencias y tablas del modelo base (`organizador`, `evento`, `participante`) respetando nulabilidad, unicidad y claves foráneas.
- `src/main/resources/db/migration/V2__usuarios_seguridad.sql`: añade la secuencia `usuario_seq` y la tabla `usuario` para autenticación y roles.
- `src/main/resources/static/api-docs/gestioneventos-v1.yaml`: contrato OpenAPI 3.1 versionado junto al código y comprobado con `MockMvc` en `OpenApiContractMockMvcTest`.

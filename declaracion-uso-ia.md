# Declaración de uso de IA

## 1. Resumen

| Campo | Respuesta |
|---|---|
| Ejercicio/Proyecto | Seguridad JWT en API de Gestión de Eventos |
| Alumno/a o grupo | David Muñoz Valdés |
| Fecha | 14/12/2026 |
| ¿Se ha usado IA? | Sí (solo como apoyo puntual de consulta) |
| Herramientas | Gemini |
| Ámbitos de uso | Consulta puntual de sintaxis (`jjwt 0.12.5`) y repaso de configuración |

## 2. Registro de usos materiales

| # | Herramienta y propósito | Resultado usado, modificado o rechazado | Verificación realizada y evidencia | Fuentes o criterio de contraste | Archivo, decisión o prueba afectada |
|---|---|---|---|---|---|
| 1 | Gemini: consulta rápida sobre los métodos actuales de parseo y firma en `jjwt 0.12.5` (`verifyWith` / `parseSignedClaims` frente a la API antigua deprecada `setSigningKey` / `parseClaimsJws`) | Solo apoyo de referencia para usar el builder actualizado; la lógica del servicio, los claims (`sub`, `roles`, `jti`, `exp`) y la integración con mi filtro los escribí y ajusté al proyecto | Comprobado pasando la batería completa con `bash gradlew test` (26 tests en verde), incluyendo `AuthSecurityIntegrationTest` | Documentación de `io.jsonwebtoken:jjwt 0.12.5` y apuntes de la unidad (Battleship sesión 7) | `JwtService.java`, `AuthSecurityIntegrationTest.java` |

## 3. Explicación y defensa

El desarrollo de la práctica (estructura de capas, endpoints de autenticación, control de roles `PARTICIPANTE`/`ORGANIZADOR`, lista de `jti` revocados en logout, migraciones `V1`/`V2` de Flyway, contrato OpenAPI y pruebas `MockMvc`) responde a mi propio planteamiento siguiendo el material de clase.

Únicamente usé la IA como apoyo puntual para confirmar la sintaxis exacta no deprecada de `jjwt 0.12.5` al reconstruir `JwtService` (`Jwts.parser().requireIssuer(...).verifyWith(signingKey).build().parseSignedClaims(token)`), evitando métodos antiguos de versiones `0.11.x`. Lo verifiqué ejecutando `bash gradlew test`, comprobando en `AuthSecurityIntegrationTest` tanto la generación y validación de claims como el rechazo `401` ante tokens inválidos o cerrados con `/auth/logout`.

## 4. Declaración

Declaro que:

- he registrado el uso material de IA o he indicado expresamente que no la usé;
- he verificado y comprendo cualquier resultado incorporado;
- puedo localizar, explicar y defender las decisiones, código y pruebas afectados;
- no he introducido secretos, datos personales ni datos privados del proyecto en las consultas a IA.

Firma: David Muñoz Valdés

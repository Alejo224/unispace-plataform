# DEVELOPMENT_PLAN

> Descripción
>> Plan de desarrollo de Unispace para un plazo de diez días. Define el orden de implementación, las dependencias entre tareas, las prioridades, los entregables y la verificación de cada etapa.

## Objetivo
**Objetivo principal:** Entregar un sistema funcional, desplegable con `docker compose up --build` y documentado, priorizando los criterios de evaluación y reduciendo el riesgo de integración mediante etapas verificables.

## Contenido Principal

### 1. Principios de ejecución

- Trabajo por etapas. Cada etapa se valida antes de iniciar la siguiente.
- Backend primero; el frontend se desarrolla cuando las APIs funcionan.
- Cada servicio se integra a Docker Compose en el mismo día en que se crea, en lugar de hacerlo al final.
- Al cerrar cada etapa se genera un resumen técnico en Markdown con archivos creados y modificados, funcionalidades, dependencias, configuraciones, pruebas realizadas y tareas pendientes.
- El código no se considera terminado hasta ejecutarse en contenedor y verificarse el resultado esperado.
- Decisiones de referencia: [[DECISIONS]]. Modelo de datos: [[DATABASE]]. Arquitectura: [[ARCHITECTURE]].

### 2. Prerrequisito: verificación del entorno local (Día 0)

Cierra la decisión D5 (versión de Java). Se ejecuta en `eureka-server/`:

| Verificación | Comando | Resultado esperado |
|---|---|---|
| Versión de Java instalada | `java -version` | Versión coherente con `java.version` del pom |
| Pruebas | `./mvnw test` | `BUILD SUCCESS` |
| Ejecución | `./mvnw spring-boot:run` | Panel en `http://localhost:8761` |
| Imagen Docker de Java | Descarga de la imagen base elegida | Imagen disponible en un registro oficial |

Resultado:

- Si todo funciona con Java 27, se mantiene Java 27 en todos los servicios.
- Si algo falla, se usa Java 25 LTS en todos los servicios. El único cambio en código existente es la propiedad `java.version` del `pom.xml` de Eureka.

### 3. Mapa de dependencias

```mermaid
flowchart TD
    D0[Dia 0: verificar entorno y D5] --> D1[Dia 1: Eureka en Docker + PostgreSQL + init SQL]
    D1 --> D2[Dia 2: api-gateway]
    D1 --> D3[Dia 3: user-service]
    D1 --> D4[Dia 4: resource-service]
    D2 --> D3
    D2 --> D4
    D3 --> D5[Dias 5-6: booking-service]
    D4 --> D5
    D5 --> D7[Dia 7: integracion y prueba en entorno limpio]
    D7 --> D8[Dia 8: frontend minimo]
    D7 --> D9[Dia 9: documento PDF y capturas]
    D8 --> D9
    D9 --> D10[Dia 10: buffer y entrega]
```

Dependencias clave:

- `booking-service` requiere `user-service` y `resource-service` operativos, porque los consulta por REST.
- El script SQL de `db/init/` se crea el Día 1 con las cuatro tablas y sus llaves foráneas, porque estas condicionan a los tres servicios de dominio.
- Las rutas del Gateway se agregan a medida que cada servicio queda disponible.
- El frontend depende de que los contratos de la API sean estables (Día 7).

### 4. Plan por día

#### Día 1. Infraestructura base

- Dockerfile de `eureka-server` (sin reescribir el código existente).
- `docker-compose.yml` con `postgres` y `eureka-server`, red interna, volumen persistente, healthchecks y variables de entorno con valores predeterminados.
- `.env.example`.
- `db/init/` con `01-schema.sql` (schemas, tablas, llaves foráneas, restricciones, índices) y `02-seed.sql` (datos iniciales).
- Verificación: `docker compose up --build`; Eureka responde en `http://localhost:8761`; las tablas existen en los tres schemas; las llaves foráneas están creadas.
- Entregable: resumen de etapa 1.

#### Día 2. API Gateway

- Proyecto `api-gateway` con Spring Cloud Gateway (WebFlux), cliente de Eureka y Dockerfile.
- Configuración de rutas por prefijo, timeouts de conexión y respuesta, y errores 503 y 504 con el manejador de errores de Spring Boot.
- Incorporación al compose con dependencia de Eureka saludable.
- Verificación: el Gateway aparece registrado en Eureka; una ruta sin servicio disponible devuelve el error JSON definido.
- Starter confirmado en la documentación oficial (P2 cerrado).

#### Día 3. user-service

- Entidad `User`, DTO de entrada y salida, repositorio, servicio, controlador, validaciones y manejo de excepciones.
- CRUD completo; 409 al eliminar un usuario con reservas; 409 por correo o código duplicado.
- Pruebas de servicio y de controlador; Dockerfile; ruta en el Gateway.
- Verificación: CRUD completo a través de `http://localhost:8080/api/users`; el servicio figura en Eureka.

#### Día 4. resource-service

- Estructura equivalente a `user-service` para `Resource`.
- Filtros por `category` y `status` en el listado.
- CRUD completo; 409 al eliminar un recurso con reservas.
- Verificación: CRUD y filtros a través de `http://localhost:8080/api/resources`.

#### Días 5 y 6. booking-service

Día 5:

- Entidades `Booking` e `Incident` (con `userId` y `resourceId` como `Long`, sin relaciones JPA entre servicios).
- Cliente `RestClient` con balanceo de carga hacia `user-service` y `resource-service`.
- Creación de reserva con validación de usuario, recurso y estado del recurso; detección de solapamiento.
- CRUD de reservas; `DELETE` implementado como baja lógica (estado CANCELADA, solo desde RESERVADA).

Día 6:

- Transiciones de estado: recogida (RESERVADA a EN_PRESTAMO) y devolución (EN_PRESTAMO a DEVUELTA con `fecha_devolucion`), sin eliminar la reserva.
- Consulta de disponibilidad por franja horaria.
- Incidentes: crear, consultar y listar.
- Traducción de fallos de servicios dependientes a 503; rutas en el Gateway; Dockerfile.
- Verificación: flujo completo reserva, recogida, devolución e incidente; solapamiento rechazado; con `user-service` detenido, la creación de reservas responde 503.

#### Día 7. Integración y entorno limpio

- Revisión de rutas, contratos y manejo de errores entre servicios.
- Documentación de API con springdoc por servicio.
- Prueba desde un clon limpio del repositorio, sin `.env` y con volúmenes eliminados: `docker compose down -v` y `docker compose up --build`.
- Decisión de la tecnología del frontend (P8).
- Verificación: Eureka, Gateway, los tres servicios de dominio y PostgreSQL arrancan sin intervención manual; el Gateway y los tres servicios figuran en Eureka.

#### Día 8. Frontend mínimo

- Listado, formulario de registro y menú de navegación, que consumen únicamente el Gateway.
- Inclusión en el compose según la tecnología elegida.

#### Día 9. Documento y evidencias

- Documento PDF con las siete secciones exigidas: problema, objetivo general, objetivos específicos, justificación, patrón de microservicio, arquitectura con diagrama y conclusiones.
- Capturas del sistema funcionando (Eureka, Gateway, respuestas de la API, frontend).
- Reutilización de [[ARCHITECTURE]] y [[DATABASE]] como base del documento.

#### Día 10. Buffer y entrega

- Corrección de fallos detectados.
- Última prueba desde un clon limpio.
- Entrega por Moodle y GitHub: repositorio con código, `docker-compose.yml` funcionando, PDF y capturas.

### 5. Prioridades

| Prioridad | Alcance |
|---|---|
| P0 (obligatorio, no se recorta) | Arranque completo con `docker compose up --build`; Eureka y Gateway; CRUD de users, resources y bookings; modelo con llaves foráneas físicas; Dockerfile por servicio; script SQL con datos iniciales |
| P1 (requerido por la evaluación) | Flujo de recogida y devolución; incidentes (crear, consultar, listar); validaciones y manejo centralizado de excepciones; documentación de API; frontend mínimo; documento PDF y capturas |
| P2 (si sobra tiempo) | Pruebas adicionales de repositorio; restricción de exclusión para solapamientos (P11); usuarios de base de datos por servicio (P10) |

Si hay retraso, se recorta de abajo hacia arriba dentro de P2 y P1, comenzando por: pulido de Swagger, pruebas adicionales y refuerzos opcionales de base de datos. Fuera de alcance por decisión: JWT y autorización por roles (D2), Circuit Breaker, update y delete de incidentes.

### 6. Alineación con los criterios de evaluación (5.0)

| Criterio | Puntaje | Dónde se cubre |
|---|---|---|
| Diseño de entidades y relaciones JPA | 1.0 | Días 1, 3, 4, 5 y 6 ([[DATABASE]]) |
| API REST y CRUD | 1.0 | Días 3 a 6 |
| Arquitectura en microservicios | 1.0 | Días 1, 2 y 7 ([[ARCHITECTURE]]) |
| Docker y docker-compose | 1.0 | Todos los días; validación final el Día 7 y el Día 10 |
| Documento PDF y entregables completos | 1.0 | Días 9 y 10 |

### 7. Verificaciones transversales

| Verificación | Cuándo | Resultado esperado |
|---|---|---|
| Registro en Eureka | Al terminar cada servicio | La instancia aparece con estado UP |
| Healthchecks del compose | Día 1 en adelante | Todos los contenedores en estado healthy |
| Pruebas automatizadas | Antes de cerrar cada servicio | `./mvnw test` con `BUILD SUCCESS` |
| Inicio desde cero | Días 7 y 10 | `docker compose down -v` y `docker compose up --build` sin pasos manuales |
| Persistencia | Día 7 | Los datos sobreviven a `docker compose restart` y se pierden solo con `down -v` |

### 8. Riesgos con impacto en el plan

| Riesgo | Mitigación |
|---|---|
| Versiones recientes (Spring Boot 4.2, Spring Cloud 2026.0) con menos referencias | Verificar en documentación oficial antes de crear cada pom (P2, P3, P4) |
| Código no compilado por el asistente | El desarrollador ejecuta cada etapa y reporta únicamente los errores |
| Consumo de memoria con seis contenedores | Límite de memoria de JVM por contenedor |
| Primer build lento de cinco imágenes | Dockerfile multietapa con caché de dependencias; construir de forma incremental desde el Día 1 |
| Retraso acumulado en booking-service | Los Días 5 y 6 son el mayor riesgo; el Día 10 funciona como buffer |

### 9. Continuidad entre conversaciones

Al cierre de cada etapa se genera un resumen Markdown. Para continuar en otra conversación se prepara un documento de continuidad con: decisiones vigentes ([[DECISIONS]]), estado de cada día, archivos existentes, pendientes abiertos y el siguiente paso.

## Véase También
- [[ARCHITECTURE]]
- [[DATABASE]]
- [[DECISIONS]]

**Última modificación:** 2026-12-06
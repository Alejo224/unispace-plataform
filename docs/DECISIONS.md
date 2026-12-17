# DECISIONS

> Descripción
>> Registro de las decisiones arquitectónicas de Unispace (D1 a D8). Cada decisión incluye su estado, motivo, alternativas descartadas y consecuencias. Incluye además las condiciones aprobadas y el registro de pendientes de verificación.

## Objetivo
**Objetivo principal:** Mantener una única fuente de verdad sobre qué se decidió, por qué y qué compromisos técnicos se asumieron, evitando reabrir decisiones ya tomadas.

## Contenido Principal

### 1. Resumen

| Id | Tema | Decisión | Estado |
|---|---|---|---|
| D1 | Base de datos | Una base PostgreSQL con un schema por microservicio y llaves foráneas físicas entre schemas | Aprobada |
| D2 | Autenticación | Sin JWT ni autorización por roles; el rol es un atributo del usuario | Aprobada |
| D3 | Comunicación entre servicios | `RestClient` con balanceo de carga de Spring Cloud | Aprobada |
| D4 | API Gateway | Spring Cloud Gateway con WebFlux | Aprobada |
| D5 | Versión de Java | Java 27 si se verifica entorno e imágenes Docker; si no, Java 25 LTS | Aprobada: Java 27 |
| D6 | Credenciales | Variables de entorno con valores predeterminados de desarrollo y `.env.example` | Aprobada |
| D7 | Reservas | Se conserva el historial; la devolución actualiza el estado a DEVUELTA | Aprobada |
| D8 | Convenciones de nombres | Código en inglés; columnas de PostgreSQL en español mediante `@Column(name)` | Aprobada |

### 2. Decisiones

#### D1. Estrategia de base de datos

- **Estado:** Aprobada (alternativa B).
- **Contexto:** El requisito académico exige llaves foráneas entre las tablas principales (reservas hacia usuarios y recursos). La buena práctica de microservicios recomienda una base de datos por servicio sin llaves foráneas cruzadas.
- **Decisión:** Una base PostgreSQL (`unispace`) con schemas `users`, `resources` y `bookings`, cada uno propiedad de un microservicio, y llaves foráneas físicas entre schemas cuando corresponde.
- **Motivo:** Es la alternativa que cumple el requisito de llaves foráneas conservando propiedad lógica de datos y sin la complejidad de múltiples instancias.
- **Alternativas descartadas:**
    - Base de datos por servicio sin llaves foráneas cruzadas: no cumple el requisito literal.
    - Base compartida con tablas mezcladas: elimina la propiedad por servicio.
- **Compromiso arquitectónico:** Es un compromiso para cumplir los requisitos académicos y no representa un aislamiento completo de datos.
- **Consecuencias:**
    - Los schemas quedan acoplados por las llaves foráneas; no se puede desplegar ni migrar un servicio de forma totalmente independiente.
    - Hibernate no puede crear esas llaves foráneas: el DDL y los datos iniciales viven en `db/init/` y los servicios usan `ddl-auto=validate`.
    - Los scripts de inicialización solo corren con volumen vacío (`docker compose down -v` para reiniciar).
    - Sin relaciones JPA entre entidades de servicios distintos.
    - Eliminar un usuario o recurso con reservas responde 409 (`ON DELETE RESTRICT`).
- **Referencias:** [[DATABASE]], [[ARCHITECTURE]].

#### D2. Autenticación y autorización

- **Estado:** Aprobada.
- **Decisión:** No se implementa JWT ni autorización basada en roles por ahora. El rol (`ESTUDIANTE`, `DOCENTE`, `ADMIN`) es un atributo del usuario.
- **Motivo:** El plazo es de diez días y el documento de requerimientos no exige autenticación formal; la seguridad no aporta puntaje frente a Docker, CRUD y arquitectura.
- **Consecuencias:**
    - Los endpoints son accesibles sin credenciales; el sistema no es apto para producción en este estado.
    - Agregar seguridad después implicaría incorporar Spring Security y un esquema de tokens, con impacto en el Gateway y en el frontend.
    - Alcance futuro, fuera del plan actual.

#### D3. Comunicación entre servicios

- **Estado:** Aprobada.
- **Decisión:** `RestClient` con balanceo de carga mediante Spring Cloud, direccionando servicios por nombre lógico de Eureka.
- **Motivo:** No requiere dependencias adicionales a las ya necesarias para el balanceo de carga y resulta simple de mantener y probar.
- **Alternativa descartada:** OpenFeign, por añadir una dependencia que no es necesaria.
- **Consecuencias:**
    - La comunicación es síncrona: si un servicio dependiente falla, `booking-service` responde 503.
    - Solo `booking-service` consulta a otros servicios.
    - No se incorpora Circuit Breaker en el alcance actual.

#### D4. API Gateway

- **Estado:** Aprobada.
- **Decisión:** Spring Cloud Gateway con WebFlux, como único punto de entrada, con rutas `lb://` descubiertas vía Eureka.
- **Motivo:** Es la variante más documentada de Spring Cloud Gateway.
- **Consecuencias:**
    - El Gateway es reactivo mientras los demás servicios usan Spring Web (servlet), lo cual es compatible porque el Gateway es un proceso independiente.
    - Starter confirmado: `spring-cloud-starter-gateway-server-webflux` (P2, cerrado).

#### D5. Versión de Java

- **Estado:** Cerrada. Java 27 confirmado: las pruebas locales y la construcción y ejecución de la imagen Docker de Eureka funcionan con esta versión.
- **Situación actual:** `eureka-server/pom.xml` declara `java.version` 27 con Spring Boot 4.2.0 y Spring Cloud 2026.0.0. Spring Boot 4.2 es compatible con Java 17 hasta 27. Java 27 no es versión LTS; Java 25 sí lo es.
- **Criterio de decisión:**
    - Se mantiene Java 27 si `./mvnw test` y `./mvnw spring-boot:run` funcionan en el entorno local y existe una imagen Docker de Java 27 utilizable.
    - En caso contrario se usa Java 25 LTS en todos los servicios.
- **Consecuencias:**
    - Todos los servicios deben usar la misma versión de Java.
    - Si se adopta Java 25, el único cambio sobre código existente es la propiedad `java.version` del pom de Eureka.
    - La versión de Java se declara en un solo punto por servicio de aplicación (`java.version` del pom) y en `JAVA_VERSION` (`.env.example` y `docker-compose.yml`), que deben coincidir. Pasar a Java 25 implica cambiar ambos valores.
    - Existen imágenes oficiales `eclipse-temurin:27-jdk` y `27-jre` (Ubuntu 26.04). Los registros del repositorio de imágenes indicaban que los binarios arm64 de Temurin 27 aún no estaban publicados en esa versión (P14).
    - El resultado de la verificación se registrará aquí al cerrarse (Día 0 del [[DEVELOPMENT_PLAN]]).

#### D6. Gestión de credenciales y configuración

- **Estado:** Aprobada.
- **Decisión:** Toda la configuración sensible se define con variables de entorno con valores predeterminados de desarrollo en el `docker-compose.yml` (`${VARIABLE:-valor}`), más un archivo `.env.example` versionado. El `.env` real permanece fuera del control de versiones.
- **Motivo:** Cumple a la vez que el sistema arranque desde un clon limpio sin configuración manual y que no se versionen contraseñas reales.
- **Consecuencias:**
    - Los valores predeterminados son exclusivamente de desarrollo y deben sobrescribirse en cualquier entorno distinto.
    - Los nombres de variables se definen en la etapa de infraestructura.

#### D7. Ciclo de vida de las reservas

- **Estado:** Aprobada.
- **Decisión:** Estados `RESERVADA`, `EN_PRESTAMO`, `DEVUELTA` y `CANCELADA`, sin flujo de aprobación. Se conserva el historial: una devolución actualiza el estado a `DEVUELTA` y registra `fecha_devolucion`, sin eliminar la reserva.
- **Motivo:** El historial es necesario para trazabilidad y para asociar incidentes; mantiene el modelo simple.
- **Consecuencias:**
    - La columna `fecha_devolucion` se agrega a `bookings`.
    - Eliminar usuarios o recursos con reservas asociadas responde 409. Las reservas no se eliminan físicamente.
    - La disponibilidad se calcula con las reservas en estado RESERVADA y EN_PRESTAMO.
    - Cancelación (P6, cerrado): `DELETE /api/bookings/{id}` es una baja lógica que cambia el estado a CANCELADA y conserva el registro; solo es válida desde RESERVADA y responde 409 desde cualquier otro estado.
    - Cumplimiento del CRUD: Create (`POST`), Read (`GET`), Update (`PUT`, `pickup`, `return`) y Delete (baja lógica). El detalle está en [[ARCHITECTURE]].

#### D8. Convenciones de nombres

- **Estado:** Aprobada.
- **Decisión:** Clases, métodos, variables, DTO y endpoints en inglés siguiendo las convenciones de Java. Las columnas de PostgreSQL conservan los nombres en español mediante `@Column(name = "...")`, para mantener correspondencia con los requerimientos académicos.
- **Consecuencias:**
    - Existe una tabla de correspondencia entre campos Java y columnas (ver [[DATABASE]]).
    - Los nombres de columnas de llave foránea siguen el documento de requerimientos: `fk_user_id`, `fk_resource_id`, `fk_booking_id`.
    - Los valores de las enumeraciones (roles, categorías, estados) se mantienen en español, tanto en base de datos como en la API y en las constantes Java (`RESERVADA`, `EN_PRESTAMO`, `DEVUELTA`, `ESTUDIANTE`, `ADMIN`), evitando conversores (P12, cerrado). Es la única excepción al uso de inglés.

### 3. Condiciones adicionales aprobadas

- CRUD completo para `users`, `resources` y `bookings`.
- `incidents` con creación, consulta y listado únicamente.
- Sin relaciones JPA entre entidades de microservicios distintos.
- Sin tecnologías adicionales que no sean necesarias.
- Código sencillo y profesional.

### 4. Aspectos de la arquitectura general aprobados

- Componentes: `eureka-server`, `api-gateway`, `user-service`, `resource-service`, `booking-service` y PostgreSQL.
- Se reutiliza el `eureka-server` existente; solo se completan Dockerfile e integración con Docker Compose.
- Monorepo con proyectos Maven independientes, sin POM padre.
- `resource-service` es dueño del estado permanente del recurso; `booking-service` calcula la disponibilidad por franja horaria.
- Backend primero; frontend después de que las APIs funcionen.

### 5. Decisiones de implementación (Días 1 a 3)

Decisiones técnicas menores tomadas al implementar la infraestructura. Son revisables sin afectar D1 a D8.

| Id | Decisión | Motivo |
|---|---|---|
| I1 | Imagen `postgres:17-alpine`, con volumen nombrado `postgres_data` montado en `/var/lib/postgresql/data` | Versión estable y de montaje convencional. Si se migra a PostgreSQL 18 o superior cambia el punto de montaje del volumen |
| I2 | Dos scripts en `db/init/`: `01-schema.sql` y `02-seed.sql`. La base la crea `POSTGRES_DB` | Separa estructura y datos; los scripts solo se ejecutan con volumen vacío |
| I3 | Dockerfile de Eureka multietapa: compilación con `./mvnw` dentro de la imagen (misma versión de Maven que en local), ejecución sobre imagen JRE, usuario sin privilegios, caché de BuildKit para `~/.m2` | Build reproducible desde un clon limpio sin Maven ni Java en el host |
| I4 | Credenciales mediante variables con valores predeterminados de desarrollo solo en `docker-compose.yml` (D6); ningún archivo de configuración de aplicación contiene credenciales; `.env` está ignorado por Git | Cumple D6 y el arranque sin configuración manual |
| I5 | Eureka no depende de PostgreSQL. El healthcheck de PostgreSQL usa TCP (`127.0.0.1`) | Eureka no usa base de datos. Con el socket local, `pg_isready` respondería saludable durante la fase de inicialización temporal, antes de terminar los scripts |
| I6 | Un único usuario de base de datos (`POSTGRES_USER`) para todos los servicios | Simplicidad; los usuarios por servicio siguen abiertos (P10) |
| I7 | Eureka con `mem_limit` de 512 MB y `-XX:MaxRAMPercentage=75` | Limitar la memoria total de seis contenedores |
| I8 | Una ruta por servicio con predicado `Path` y destino `lb://<nombre>`; `booking-service` atiende `/api/bookings/**` y `/api/incidents/**`; sin `StripPrefix` | Los servicios exponen `/api/...` directamente, sin reescritura de rutas |
| I9 | Errores del Gateway mediante el manejador de Spring Boot con `server.error.include-message=always`, sin código propio | Entrega JSON con estado, mensaje y ruta a clientes de API sin añadir clases. Un navegador que pide `text/html` recibe la página HTML. Un manejador propio queda como alternativa si el frontend lo requiere |
| I10 | Timeouts del Gateway: conexión 2 s y respuesta 10 s (`spring.cloud.gateway.server.webflux.httpclient.*`) | Sin timeout de respuesta, el Gateway no responde 504 ante un servicio colgado. Valores ajustables |
| I11 | Dependencias del Gateway: `gateway-server-webflux`, `netflix-eureka-client`, `loadbalancer`, `actuator`. El starter de balanceo se declara explícitamente porque `lb://` lo requiere | No depender de una dependencia transitiva para una función esencial |
| I12 | Prefijo `spring.cloud.gateway.server.webflux.*` en toda la configuración, con una prueba que verifica que las tres rutas se cargan | El prefijo anterior ya no se soporta desde 2026.0.0 y una propiedad con prefijo erróneo se ignora en silencio. Parte de la documentación oficial aún muestra el prefijo antiguo |
| I13 | Puerto del Gateway publicado en el host mediante `GATEWAY_PORT` (8080 por defecto) | Único punto de entrada de clientes |
| I14 | Lombok se usa desde `resource-service` y en los servicios siguientes, limitado a `@Getter`, `@Setter`, `@NoArgsConstructor` y `@RequiredArgsConstructor`, sin `@Data` en entidades. El desarrollador convierte `user-service` por su cuenta | Reduce código repetitivo. Los DTO siguen como `record` |
| I15 | La conexión a la base de datos se define solo con variables de entorno (`SPRING_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD`) en `docker-compose.yml`; `application.yaml` no contiene datasource | Sin credenciales en archivos de configuración de aplicación. Para ejecutar fuera de Docker deben definirse esas variables |
| I16 | Normalización en el DTO: se recortan espacios y un `studentCode` vacío pasa a nulo | Evita duplicados invisibles y permite varios usuarios sin código (UNIQUE admite múltiples NULL) |
| I17 | La unicidad de correo y código se comprueba antes de modificar la entidad y responde 409. La restricción UNIQUE de la base queda como respaldo (también 409) | Con el flush automático de Hibernate, modificar primero dispararía la violación de la base antes de la comprobación |
| I18 | `deleteUser` ejecuta `delete` y `flush` dentro del servicio y convierte la violación de llave foránea en `UserInUseException` (409) | La violación ocurre dentro del método y es verificable en pruebas, en lugar de producirse al confirmar la transacción |
| I19 | Manejador global de excepciones sin captura genérica de `Exception`; los errores no previstos (405, ruta inexistente, 500) usan la respuesta de error de Spring Boot | Un manejador genérico convertiría errores del framework, como 405, en 500 |
| I20 | Pruebas unitarias de servicio (Mockito) y de controlador (MockMvc independiente); sin pruebas de repositorio ni `contextLoads` | Requerirían base de datos (Testcontainers o H2, no aprobados). La integración con PostgreSQL se valida con `ddl-auto=validate` al arrancar y con pruebas HTTP en Docker Compose |
| I21 | `user-service` no publica puertos al host; se accede solo mediante el Gateway | Arquitectura aprobada: el Gateway es el único punto de entrada |
| I22 | Lombok fijado en 1.18.48 mediante `<lombok.version>` en el pom, con `annotationProcessorPaths` en `maven-compiler-plugin` y exclusión de Lombok en `spring-boot-maven-plugin` | 1.18.48 es la primera versión con soporte para JDK 27 y no se pudo confirmar qué versión gestiona Boot 4.2.0. Desde JDK 23, `javac` ya no ejecuta procesadores de anotaciones implícitamente, por lo que deben declararse |
| I23 | Los filtros de `GET /api/resources` (`category`, `status`) usan métodos derivados de Spring Data (cuatro combinaciones) en lugar de una consulta JPQL con parámetros nulos | Evita problemas de tipado de parámetros nulos en PostgreSQL, que solo se detectarían en ejecución |
| I24 | `status` es obligatorio al crear y al actualizar un recurso; no se aplica un valor por defecto implícito | Un único DTO para `POST` y `PUT`, con contrato explícito. El nombre del recurso no es único (no existe esa restricción en la base) |
| I25 | Enumeraciones de `resource-service`: `ResourceCategory` y `ResourceStatus`, con valores en español (P12) | Evita ambigüedad con los estados de reserva |
| I26 | `studentCode` obligatorio cuando `role` es ESTUDIANTE: restricción de clase `@StudentCodeRequiredForStudents` en `UserRequest` (error 400 asociado al campo `studentCode`) y CHECK `ck_users_estudiante_codigo` en la base | Integridad a ambos niveles. Aplica a `POST` y `PUT`. Requiere `docker compose down -v` para aplicar el CHECK en volúmenes existentes |

### 6. Registro de pendientes de verificación

| Id | Pendiente | Relacionado | Estado | Cuándo se resuelve |
|---|---|---|---|---|
| P1 | Verificar entorno local (`java -version`, `./mvnw test`, `./mvnw spring-boot:run`) | D5 | Cerrado: Java 27 funciona | Día 1 |
| P2 | Nombre del starter de Spring Cloud Gateway WebFlux para el train 2026.0.0 | D4 | Cerrado: `spring-cloud-starter-gateway-server-webflux` | Día 2 |
| P3 | Versión de springdoc-openapi compatible con Spring Boot 4.2 | Documentación de API | Abierto | Día 7, al documentar la API |
| P4 | Compatibilidad de Lombok con la versión de Java definitiva | D5 | Cerrado: Lombok 1.18.48 añade soporte para JDK 27; versión fijada en el pom (I22) | Día 4 |
| P5 | Healthcheck de Eureka con `curl` dentro de la imagen | D6 | Cerrado: healthcheck con `curl` funciona | Día 1 |
| P6 | Cancelación de reservas y `DELETE` | D7 | Cerrado: baja lógica a CANCELADA | 2026-12-06 |
| P7 | Códigos HTTP cuando el usuario o recurso referenciado no existe | D3 | Abierto | Día 5 |
| P8 | Tecnología del frontend (Thymeleaf o React, Vue, Angular) | | Abierto | Día 7 |
| P9 | Tipo de dato de fechas | D1 | Cerrado: `TIMESTAMP` con `LocalDateTime`, según [[DATABASE]] | 2026-12-06 |
| P10 | Usuarios de base de datos por servicio (refuerzo opcional, no aprobado) | D1 | Abierto | Si sobra tiempo |
| P11 | Constraint de exclusión para impedir solapamientos de forma atómica (opcional, no aprobado) | D7 | Abierto | Si sobra tiempo |
| P12 | Idioma de las constantes de enumeraciones | D8 | Cerrado: valores en español | 2026-12-06 |
| P13 | Ajustes opcionales de Eureka en contenedores: `prefer-ip-address` y autopreservación en desarrollo | D6 | Cerrado: `prefer-ip-address` adoptado en los clientes; autopreservación sin cambios | Día 2 |
| P14 | Disponibilidad de imágenes `eclipse-temurin:27` para arm64 | D5 | Cerrado: la imagen se construyó y ejecutó en el equipo de desarrollo | Día 1 |
| P15 | Configuración CORS del Gateway para el frontend | D4 | Abierto | Día 7, junto con la elección del frontend (P8) |
| P16 | Si `studentCode` debe ser obligatorio cuando el rol es ESTUDIANTE | D2 | Cerrado: obligatorio para ESTUDIANTE, opcional para DOCENTE y ADMIN (I26) | Día 4 |

### 7. Registro de cambios

| Fecha | Cambio |
|---|---|
| 2026-12-06 | Creación del registro. D1, D2, D3, D4, D6, D7 y D8 aprobadas; D5 pendiente de verificación |
| 2026-12-06 | Se cierran P6, P9 y P12. D5 queda provisional en Java 27. Se registran las decisiones de implementación I1 a I7 del Día 1 y se agrega P14 |
| 2026-12-13 | Día 1 verificado: PostgreSQL y Eureka funcionan con Docker Compose. Se cierran D5 (Java 27), P1, P5 y P14 |
| 2026-12-13 | Día 2: se cierran P2 y P13; se registran I8 a I13 y se agrega P15 |
| 2026-12-13 | Día 3: `user-service` implementado; se cierra P4; se registran I14 a I21 y se agrega P16 |
| 2026-12-13 | Día 4: `resource-service` implementado con Lombok (reabre y cierra P4, I14 e I22 revisados); se cierra P16 con la regla de `studentCode`; se registran I22 a I26 |

## Véase También
- [[ARCHITECTURE]]
- [[DATABASE]]
- [[DEVELOPMENT_PLAN]]

**Última modificación:** 2026-12-06
# UniSpace

Plataforma web para reservar espacios y equipos universitarios, construida con microservicios en Spring Boot y desplegada con Docker Compose.

**Universidad del Valle, Sede Tuluá**
Programa: Tecnología en Sistemas · Materia: Desarrollo de Software III
Docente: Mg(c). Juan Pablo Pinillos Reina
Autores: Alejandro ([@Alejo224](https://github.com/Alejo224)) y [NOMBRE DEL COMPAÑERO]

---

## Cómo ejecutarlo

Requisitos: Docker y Docker Compose. No hace falta tener Java, Maven ni Node instalados.

```bash
git clone https://github.com/Alejo224/unispace-plataform.git
cd unispace-plataform
docker compose up --build -d
docker compose ps        # esperar a que todos estén "healthy" (1 a 3 minutos)
```

| Servicio | Dirección |
|---|---|
| Interfaz web | http://localhost:3000 |
| API Gateway (única entrada a la API) | http://localhost:8080 |
| Panel de Eureka | http://localhost:8761 |

Reiniciar la base de datos desde cero: `docker compose down -v` y luego `docker compose up --build -d`.
Si el puerto 5432, 8080, 8761 o 3000 está ocupado, hay que liberarlo antes de levantar.

> 📸 **Captura 01: `docker compose ps` con todos los contenedores en `healthy`**
> Guardar como `docs/capturas/01-docker-compose-ps.png`

![docker compose ps](docs/capturas/01-docker-compose-ps.png)

---

## 1. Descripción del problema

Las universidades prestan laboratorios, salas de estudio y equipos, y con frecuencia el control se lleva en hojas de cálculo o de forma verbal. Eso genera reservas que se cruzan, recursos que se prestan estando en mantenimiento, devoluciones sin registro y daños sin responsable.

El usuario final son estudiantes, docentes y administradores. UniSpace permite registrar usuarios y recursos, reservar un recurso en una franja horaria sin solapamientos, controlar el préstamo y la devolución, y dejar registro de los incidentes de daño asociados a cada reserva.

## 2. Objetivo general

Desarrollar una aplicación web basada en microservicios que permita gestionar usuarios, recursos, reservas e incidentes de una universidad, con persistencia de datos y despliegue mediante Docker.

## 3. Objetivos específicos

- Diseñar la estructura de base de datos en PostgreSQL con cuatro tablas, llaves foráneas y restricciones de integridad.
- Implementar una API REST con Spring Boot y Spring Data JPA, con CRUD completo para usuarios, recursos y reservas.
- Integrar los microservicios con los patrones API Gateway y Service Discovery (Eureka).
- Construir una interfaz web en React con menú de navegación, listados y formularios de registro.
- Contenerizar los servicios con Docker y orquestarlos con docker-compose, de modo que todo se ejecute con un solo comando.

## 4. Justificación

**Por qué esta temática.** La gestión de recursos compartidos tiene reglas de negocio claras (estados, horarios, disponibilidad, daños) que permiten aplicar relaciones entre entidades y separar el sistema en servicios con responsabilidades distintas: usuarios, recursos y reservas.

**Qué problema real resuelve.** Evita los cruces de reservas, impide reservar recursos que no están disponibles, conserva el historial de préstamos y vincula cada daño a una reserva concreta.

**Quién lo usaría.** El personal de laboratorios y bibliotecas universitarias, los docentes que reservan espacios y los estudiantes que piden recursos.

## 5. Patrones de microservicios utilizados

| Patrón | Implementación |
|---|---|
| API Gateway | `api-gateway` con Spring Cloud Gateway: único punto de entrada para la API |
| Service Registry | `eureka-server`: cada servicio se registra y se descubre por nombre |
| Balanceo del lado del cliente | Rutas `lb://` en el Gateway y `RestClient` balanceado en `booking-service` |
| DTO + Service + Repository | En los tres servicios de dominio, con capas `controller`, `service`, `repository`, `entity`, `dto`, `mapper` y `exception` |
| Proxy inverso | nginx sirve el front y reenvía `/api/` al Gateway, por lo que no se necesita CORS |

### Servicios

| Servicio | Puerto | Responsabilidad |
|---|---|---|
| `user-service` | 8081 | CRUD de usuarios (estudiante, docente, administrador) |
| `resource-service` | 8082 | CRUD de recursos (laboratorio, sala de estudio, equipo) |
| `booking-service` | 8083 | Reservas, préstamo, devolución, disponibilidad e incidentes |
| `api-gateway` | 8080 | Enrutamiento de `/api/**` |
| `eureka-server` | 8761 | Registro y descubrimiento |
| `postgres` | 5432 (interno) | Base de datos |
| `frontend` | 3000 | Interfaz React servida por nginx |

> 📸 **Captura 02: Panel de Eureka con los cuatro servicios registrados**
> (`API-GATEWAY`, `USER-SERVICE`, `RESOURCE-SERVICE`, `BOOKING-SERVICE`)
> Guardar como `docs/capturas/02-eureka.png`

![Panel de Eureka](docs/capturas/02-eureka.png)

## 6. Arquitectura general

```mermaid
flowchart LR
    B[Navegador] -->|:3000| FE[frontend<br/>nginx + React]
    FE -->|/api/* proxy| GW[api-gateway :8080]
    GW -->|/api/users| US[user-service :8081]
    GW -->|/api/resources| RS[resource-service :8082]
    GW -->|/api/bookings<br/>/api/incidents| BS[booking-service :8083]
    BS -->|REST| US
    BS -->|REST| RS
    US --> DB[(PostgreSQL<br/>base unispace)]
    RS --> DB
    BS --> DB
    GW -.registro.-> EU[eureka-server :8761]
    US -.-> EU
    RS -.-> EU
    BS -.-> EU
```

**Recorrido de una petición.** El navegador llama a `/api/bookings`; nginx la reenvía al Gateway; el Gateway aplica la ruta `Path=/api/bookings/**` hacia `lb://booking-service` y obtiene la dirección desde Eureka; `booking-service` valida los datos, consulta por REST a `user-service` y `resource-service`, y guarda en su schema.

### Base de datos

Una instancia de PostgreSQL con un schema por servicio. Los scripts `db/init/01-schema.sql` (estructura) y `db/init/02-seed.sql` (datos iniciales) se ejecutan automáticamente al crear el volumen.

```mermaid
erDiagram
    USERS ||--o{ BOOKINGS : fk_user_id
    RESOURCES ||--o{ BOOKINGS : fk_resource_id
    BOOKINGS ||--o{ INCIDENTS : fk_booking_id
```

| Schema | Tabla | Servicio propietario |
|---|---|---|
| `users` | `users` | user-service |
| `resources` | `resources` | resource-service |
| `bookings` | `bookings`, `incidents` | booking-service |

Restricciones principales: valores válidos en rol, categoría y estados (CHECK), `fecha_fin > fecha_inicio`, correo y código de estudiante únicos, y llaves foráneas con `ON DELETE RESTRICT`.

**Decisión de diseño.** El enunciado exige llaves foráneas entre las tablas principales, mientras que la práctica habitual de microservicios recomienda una base por servicio. Se eligió una base con un schema por servicio y llaves foráneas físicas entre schemas. Cada servicio solo escribe en su schema y en JPA no hay relaciones entre entidades de servicios distintos: la existencia de usuario y recurso se valida por REST. Es un compromiso asumido: la separación es lógica, no física.

> 📸 **Captura 03: Tablas en PostgreSQL**
> Comando: `docker compose exec postgres psql -U unispace -d unispace -c "\dt *.*"`
> Guardar como `docs/capturas/03-postgres-tablas.png`

![Tablas en PostgreSQL](docs/capturas/03-postgres-tablas.png)

### Reglas de negocio de las reservas

- La fecha de fin debe ser posterior a la de inicio.
- El usuario debe existir y el recurso debe existir y estar `DISPONIBLE`.
- No puede haber dos reservas activas (`RESERVADA` o `EN_PRESTAMO`) del mismo recurso con horarios que se crucen. Las reservas contiguas sí se permiten.
- Ciclo de vida: `RESERVADA` → `EN_PRESTAMO` → `DEVUELTA`, o `RESERVADA` → `CANCELADA`. Cualquier otra transición responde 409.
- Las reservas no se borran: `DELETE` las cancela, para conservar el historial.

### API REST

Todas las rutas se consumen a través del Gateway (`http://localhost:8080`).

| Recurso | Método y ruta | Descripción |
|---|---|---|
| Usuarios | `POST /api/users` | Crear |
| | `GET /api/users`, `GET /api/users/{id}` | Listar y consultar |
| | `PUT /api/users/{id}` | Actualizar |
| | `DELETE /api/users/{id}` | Eliminar (409 si tiene reservas) |
| Recursos | `POST /api/resources` | Crear |
| | `GET /api/resources` | Listar, con filtros opcionales `category` y `status` |
| | `GET /api/resources/{id}` | Consultar |
| | `PUT /api/resources/{id}` | Actualizar |
| | `DELETE /api/resources/{id}` | Eliminar (409 si tiene reservas) |
| Reservas | `POST /api/bookings` | Crear (estado `RESERVADA`) |
| | `GET /api/bookings`, `GET /api/bookings/{id}` | Listar y consultar |
| | `PUT /api/bookings/{id}` | Cambiar recurso y fechas (solo en `RESERVADA`) |
| | `DELETE /api/bookings/{id}` | Cancelar |
| | `PATCH /api/bookings/{id}/pickup` | Registrar recogida |
| | `PATCH /api/bookings/{id}/return` | Registrar devolución |
| | `GET /api/bookings/availability?resourceId&from&to` | Consultar disponibilidad |
| Incidentes | `POST /api/incidents` | Crear |
| | `GET /api/incidents`, `GET /api/incidents/{id}` | Listar y consultar |

Códigos de error: 400 datos inválidos (con el campo afectado), 404 no encontrado, 409 conflicto (duplicado, solapamiento, estado inválido, llave foránea), 503 servicio dependiente no disponible y 504 si no responde a tiempo.

> 📸 **Captura 04: Respuesta de la API a través del Gateway**
> Comando: `curl -s http://localhost:8080/api/resources`
> Guardar como `docs/capturas/04-api-gateway.png`

![API vía Gateway](docs/capturas/04-api-gateway.png)

### Interfaz web

React 19 con Vite y `react-router-dom`, compilada y servida con nginx. Cada sección (Usuarios, Recursos, Reservas, Incidentes) tiene menú de navegación, listado y formulario de registro. Está construida a partir de una configuración (`frontend/src/config.js`) que describe los campos de cada entidad, y un único componente genérico las dibuja.

> 📸 **Captura 05: Pantalla de Usuarios con datos**
> Guardar como `docs/capturas/05-front-usuarios.png`

<img width="1680" height="685" alt="image" src="https://github.com/user-attachments/assets/46eefb7f-2303-42c7-a7a4-e3a0bce11781" />



> 📸 **Captura 06: Pantalla de Recursos con datos**
> Guardar como `docs/capturas/06-front-recursos.png`

<img width="1568" height="761" alt="image" src="https://github.com/user-attachments/assets/b171e41d-09f9-4867-bda0-66fc2f9dace6" />



> 📸 **Captura 07: Pantalla de Reservas con datos**
> Guardar como `docs/capturas/07-front-reservas.png`

<img width="1568" height="761" alt="image" src="https://github.com/user-attachments/assets/1d185848-0820-469f-bdaf-6cc42b6db21f" />



> 📸 **Captura 08: Pantalla de Incidentes con datos**
> Guardar como `docs/capturas/08-front-incidentes.png`

<img width="1680" height="685" alt="image" src="https://github.com/user-attachments/assets/5c2d0421-3026-444f-9856-76b65b76c667" />


> 📸 **Captura 09: Editar con un registro **
> Guardar como `docs/capturas/09-front-registro.png`
<img width="1475" height="808" alt="image" src="https://github.com/user-attachments/assets/b6c0dbd6-0d85-487e-b18a-b758bad2e72e" />




### Pruebas de reglas de negocio

> 📸 **Captura 10: Error al crear una reserva que se solapa (409)**
> Guardar como `docs/capturas/10-error-solapamiento.png`

<img width="1680" height="685" alt="image" src="https://github.com/user-attachments/assets/3c26a06a-071d-4d67-a21f-659c05aea56b" />

<img width="770" height="952" alt="image" src="https://github.com/user-attachments/assets/61540671-b0ef-46d1-9a86-ab2253ed1e3e" />



### Docker

- Un `Dockerfile` por servicio, en dos etapas: compilación con el JDK y ejecución solo con el JRE, con un usuario sin privilegios.
- Un único `docker-compose.yml` que levanta los siete contenedores en una red interna `unispace-net`.
- Los servicios esperan a sus dependencias con healthchecks y `depends_on` con `condition: service_healthy`.
- Solo se publican al host el frontend (3000), el Gateway (8080) y Eureka (8761). PostgreSQL y los servicios de dominio solo son accesibles dentro de la red.
- La configuración sensible se recibe por variables de entorno con valores de desarrollo por defecto (`env.example`), sin credenciales en los archivos de la aplicación.
- Los datos de PostgreSQL persisten en el volumen `postgres_data`.

## 7. Conclusiones finales

### Dificultades

- Coordinar el trabajo en equipo sobre un mismo `docker-compose.yml`, con cambios simultáneos en ramas distintas.
- Resolver el compromiso entre las llaves foráneas exigidas por el enunciado y la independencia de datos propia de los microservicios.
- Lograr el orden de arranque correcto de los contenedores, que requirió healthchecks.
- Configurar que los servicios encuentren a Eureka y a la base de datos dentro de Docker, donde `localhost` ya no apunta al servicio esperado.
- Conflictos de puertos y de red en el entorno local de desarrollo.

### Aprendizajes

- Cómo cooperan un API Gateway, un registro de servicios y el balanceo por nombre lógico.
- Aplicar el patrón DTO + Service + Repository y manejar errores de forma centralizada.
- Diseñar contenedores reproducibles con Dockerfiles multietapa y variables de entorno.
- Separar las reglas de negocio del servicio de reservas de la validación de datos.
- Documentar las decisiones de diseño y sus consecuencias.

### Limitaciones y recomendaciones

- Añadir autenticación y autorización (por ejemplo, JWT validado en el Gateway).
- Impedir los solapamientos de forma atómica con una restricción de exclusión en PostgreSQL, ya que hoy la verificación y el guardado son dos operaciones separadas.
- Incorporar un Circuit Breaker (Resilience4j) para la comunicación entre servicios.
- Documentar la API con OpenAPI.
- Ampliar la interfaz con edición, eliminación y acciones de reserva, y las pruebas del servicio de reservas.
- Configurar la zona horaria de los contenedores.

---

## Estructura del repositorio

```
unispace-plataform/
├── api-gateway/
├── booking-service/
├── resource-service/
├── user-service/
├── eureka-server/
├── frontend/
├── db/init/            # 01-schema.sql y 02-seed.sql
├── docs/               # decisiones, arquitectura, base de datos y capturas
│   └── capturas/
├── docker-compose.yml
├── env.example
└── README.md
```

Documentación adicional en `docs/`: `ARCHITECTURE.md`, `DATABASE.md`, `DECISIONS.md` y `DEVELOPMENT_PLAN.md`.<img width="1778" height="809" alt="Captura desde 2026-12-17 20-06-28" src="https://github.com/user-attachments/assets/e945210a-e9b6-42ae-bfff-5f5f3bdbf347" />

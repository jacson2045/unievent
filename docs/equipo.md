# Equipo y aporte individual

## Datos del proyecto

| Campo | Valor |
|---|---|
| Curso | Desarrollo de Aplicaciones Distribuidas |
| Producto | Unidad 3 — Producto final |
| Universidad | Universidad Peruana Unión |
| Integrante | **Yacson Carrizales Chuquimamani** |
| Repositorio | <https://github.com/jacson2045/unievent> (`jacson2045`) |

## Integrante y responsabilidades

El proyecto fue desarrollado de forma **individual** por **Yacson Carrizales Chuquimamani**, responsable
de todas las capas del sistema:

| Área | Aporte |
|---|---|
| Arquitectura | Diseño de los microservicios, sus responsabilidades y la comunicación síncrona y asíncrona |
| Backend | auth-service, event-service, enrollment-service, notification-service, API Gateway y Discovery Server (Spring Boot 4, Java 21) |
| Seguridad | Autenticación JWT, autorización por rol y por dueño de cada recurso, administración de usuarios |
| Mensajería y consistencia | Eventos de negocio en Kafka, consumidores idempotentes y compensación de pagos rechazados |
| Resiliencia | Circuit breaker con Resilience4j, balanceo con Eureka, reintentos y timeouts en el gateway |
| Integraciones | Pagos con Mercado Pago (sandbox), mapa de Google Maps, asistencia con código QR |
| Frontend | Interfaz React para estudiante, organizador y administrador, conectada al backend por el gateway |
| Infraestructura | Configuración centralizada por ambiente, Docker Compose con healthchecks, imágenes multi-etapa |
| Observabilidad | Health checks, métricas con Prometheus, panel de Grafana, logs correlacionados y trazas con Zipkin |
| Validación | 27 pruebas integrales E2E, bitácora de 16 hallazgos corregidos |
| Documentación | Este sitio MkDocs, README y guía de ejecución |

## Microservicios del integrante

Al ser un proyecto individual, el integrante es responsable de las cinco dimensiones de la
[matriz de trazabilidad](trazabilidad.md). Sus dos microservicios principales son:

| Microservicio | Tipo | Por qué |
|---|---|---|
| `enrollment-service` | **Transaccional** | Crea la inscripción, reserva el cupo, inicia el pago con Mercado Pago y, si el pago se rechaza, compensa anulando la inscripción. Cada operación es idempotente y publica eventos de negocio en Kafka. |
| `event-service` | De dominio | Administra los eventos y sus cupos; responde a enrollment-service por Feign y mantiene el contador de inscritos consumiendo Kafka de forma idempotente. |

Los demás servicios (`auth-service`, `notification-service`, API Gateway, Discovery Server y
Config Server) también fueron desarrollados por el integrante.

## Decisión técnica propia

**Notificaciones y contador de inscritos por eventos en Kafka, no por llamadas síncronas.**

Al confirmarse o cancelarse una inscripción, enrollment-service no llama a event-service ni a
notification-service: publica un evento en el tópico `unievent.inscripciones` y cada servicio lo
consume por su cuenta.

| Lo que gana | Lo que cuesta |
|---|---|
| La inscripción no depende de que notification-service esté arriba: si cae, los eventos esperan en Kafka y se procesan al volver (demostrable en vivo). | **Consistencia eventual:** el contador de inscritos y la notificación se actualizan unos instantes después, no en la misma transacción. |
| Servicios desacoplados: se puede agregar otro consumidor (por ejemplo, correos) sin tocar enrollment-service. | Más infraestructura que operar (Kafka) y más difícil de depurar; se mitigó con trazas en Zipkin que cruzan Kafka. |
| Se puede escalar cada consumidor por separado (el tópico tiene 3 particiones). | Un mensaje puede llegar más de una vez: obligó a hacer **consumidores idempotentes** con la tabla `eventos_procesados` (CP-14, CP-15). |

## Evidencia del aporte

La autoría se verifica en el historial del repositorio: todos los commits son de `jacson2045`.

```bash
git shortlog -sn --all              # commits por autor
git log --stat --author="Yacson"    # archivos modificados en cada commit
```

Hitos principales, en orden:

| Etapa | Commits |
|---|---|
| Base del sistema | Estado inicial; Feign + circuit breaker en enrollment-service; Swagger con JWT; secretos en variables de entorno |
| Mensajería | Notificaciones con Kafka |
| Frontend conectado al backend | Eventos, inscripción y pago con Mercado Pago, inscripciones, notificaciones, pagos, panel del organizador, asistencia con QR, perfil y administración |
| Plataforma distribuida | Eureka y balanceo, Docker Compose, pruebas integrales, trazas y paneles |
| Cierre | Bitácora, documentación, limpieza del repositorio, mapa de ubicación |

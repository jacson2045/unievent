# Matriz de trazabilidad

La matriz relaciona la **variable** (el sistema) con sus **dimensiones** (los módulos), y cada dimensión
con el indicador que la mide, el componente y la técnica que la cubren, y la evidencia que se puede
verificar en el repositorio o en vivo.

- **Variable:** UniEvent Pay — sistema distribuido de gestión de eventos universitarios.
- **Integrante responsable de todas las dimensiones:** Yacson Carrizales Chuquimamani (proyecto individual).

Los casos `CP-xx` son las pruebas integrales de [Pruebas integrales](pruebas.md) y los `H-xx` son los
hallazgos de la [Bitácora de validación](bitacora.md).

## Dimensiones

| Dimensión (módulo) | Microservicio | Qué resuelve del problema |
|---|---|---|
| D1. Identidad y acceso | `auth-service` | Quién es cada usuario y qué puede hacer |
| D2. Gestión de eventos | `event-service` | Publicación de eventos y control de cupos |
| D3. Inscripción, pago y asistencia (**transaccional**) | `enrollment-service` | Inscribir, cobrar y registrar asistencia sin listas en papel |
| D4. Notificaciones | `notification-service` | Confirmaciones al estudiante sin intervención del organizador |
| D5. Plataforma distribuida | `api-gateway`, `discovery-server`, `config-server`, observabilidad | Que el sistema funcione, escale y se pueda operar |

## Matriz

| Dimensión | Indicador | Componente y técnica | Evidencia |
|---|---|---|---|
| D1 | Login válido devuelve JWT; credenciales inválidas se rechazan | Spring Security, JWT HS512 firmado con secreto compartido | CP-03 (200 + JWT), CP-04 (401) |
| D1 | 100 % de rutas protegidas rechazan peticiones sin token | Filtro JWT en cada servicio, validación local del token | CP-06 (401/403), H-03 |
| D1 | Nadie obtiene el rol ADMIN por registro público | Validación del rol en el registro; admin inicial por variable de entorno | CP-05 (400), H-02 |
| D1 | Solo el administrador gestiona usuarios; una cuenta desactivada no inicia sesión | Autorización por rol (`ADMIN`) | CP-26 (403), CP-27 |
| D2 | Solo el organizador crea eventos y solo el dueño los modifica | Autorización por rol y **por objeto** (correo del dueño tomado del JWT) | CP-07, CP-08, CP-10 (dos usuarios: 403 ×3), CP-11, H-01 |
| D2 | No se publican eventos con datos inválidos o en el pasado | Bean Validation + reglas de negocio | CP-09 (400), H-07 |
| D2 | El contador de inscritos coincide con las inscripciones confirmadas | Consumidor Kafka **idempotente** (tabla `eventos_procesados`) con incremento atómico | CP-14 (`inscritos = 1`), H-05 |
| D3 | Un estudiante no se inscribe dos veces ni excede el cupo | Restricción única + verificación de cupos vía Feign | CP-13 (409), CP-24 (409), CP-25 |
| D3 | La inscripción falla de forma controlada si event-service cae | OpenFeign + **circuit breaker** Resilience4j (`eventoService`) | H-12 (503 con mensaje claro), panel "circuit breaker" en Grafana |
| D3 | Repetir la inscripción o el checkout no crea duplicados | Operaciones **idempotentes** (misma inscripción, mismo checkout) | CP-21, CP-23 |
| D3 | Ningún pago queda aprobado sin haberse pagado | Referencia externa UUID por pago, consulta a Mercado Pago | CP-23 (pago `PENDING`), H-04 |
| D3 | Un pago rechazado anula la inscripción y se informa al estudiante | **Compensación** (saga simplificada) + evento `INSCRIPCION_CANCELADA` | [Datos y consistencia](datos.md#compensacion-patron-saga-simplificado), H-06 |
| D3 | Solo el dueño ve su inscripción y su pago; solo el organizador del evento ve participantes y registra asistencia | Autorización **por objeto** | CP-16, CP-17, CP-18, CP-22 (dos usuarios: 403) |
| D3 | La asistencia se registra una sola vez por código QR válido | Código único por inscripción | CP-19 (404), CP-20 (200 y luego 409) |
| D4 | Cada inscripción confirmada genera exactamente una notificación | Consumidor Kafka idempotente (`eventos_procesados`) | CP-15, demo: bajar y levantar notification-service |
| D4 | Un usuario no ve ni modifica notificaciones ajenas | Autorización por objeto (correo del JWT) | CP-16 (no aparecen / 404) |
| D5 | Los 5 servicios están registrados y sanos | Eureka + Actuator health vía gateway | CP-01, CP-02, `docker compose ps` (`healthy`) |
| D5 | Al caer una réplica no hay errores para el usuario | Gateway con `lb://`, reintentos, timeouts y caché del balanceador de 5 s | H-10, H-11, demo con `--scale event-service=2` |
| D5 | Configuración distinta por ambiente sin cambiar código | Config Server con perfiles `dev` y `docker` | `infra/unievent-config/config-repo`, H-09 |
| D5 | Una petición se sigue de punta a punta entre servicios | Micrometer Tracing + Zipkin, cabecera `X-Trace-Id`, logs con `traceId` | [Observabilidad](observabilidad.md), traza de 16 spans en Zipkin |
| D5 | Métricas y estado visibles en un panel | Prometheus (descubrimiento por Eureka) + panel de Grafana versionado | `infra/grafana/dashboards/unievent-overview.json` |
| D5 | Otra persona levanta el sistema desde una copia limpia | Docker Compose con healthchecks e imágenes multi-etapa | [Instalación y ejecución](ejecucion.md), suite E2E en contenedor (27/27) |

## Cómo verificar la matriz en vivo

```bash
docker compose up -d --build        # sistema completo
pnpm test:e2e                       # CP-01 a CP-27 contra el sistema real
docker compose stop event-service   # D3: circuit breaker (503 al inscribirse)
docker compose start event-service
```

Después se abren Grafana (<http://localhost:3000>) y Zipkin (<http://localhost:9411>) para las
evidencias de la dimensión D5.

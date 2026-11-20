# UniEvent Pay

**UniEvent Pay** es una plataforma web distribuida para gestionar eventos universitarios:
publicación de eventos, inscripciones, pagos en línea con Mercado Pago, control de asistencia con
código QR y notificaciones.

Producto final del curso **Desarrollo de Aplicaciones Distribuidas** — Universidad Peruana Unión.

## Problema

En la universidad, los eventos (congresos, talleres, charlas, actividades culturales) se difunden por
canales dispersos, las inscripciones se hacen en formularios sueltos, los pagos se verifican a mano y la
asistencia se controla con listas en papel. El organizador no sabe en tiempo real cuántos cupos quedan
ni quién pagó, y el estudiante no recibe confirmaciones.

## Solución

Un sistema de **microservicios** detrás de un **API Gateway**, cada uno con su propia base de datos,
que se comunican de forma **síncrona** (REST + Feign con circuit breaker) y **asíncrona** (eventos de
negocio en **Kafka**):

| Rol | Qué puede hacer |
|---|---|
| Estudiante | Explorar eventos, inscribirse, pagar con Mercado Pago, ver su código QR de asistencia, recibir notificaciones |
| Organizador | Crear y administrar *sus* eventos, ver participantes y pagos, registrar asistencia escaneando el QR, ver estadísticas |
| Administrador | Gestionar usuarios y roles, ver métricas globales y el estado de los servicios |

## Qué gana el negocio

Cada valor está anclado a una dimensión de la [matriz de trazabilidad](trazabilidad.md) y declara
hasta dónde está comprobado:

- **Prueba automática:** lo verifica la suite E2E contra el sistema real.
- **Demostrable en vivo:** se muestra en la demo, pero no tiene prueba automática.
- **Supuesto:** beneficio esperado que este proyecto no midió.

| Valor para la universidad | Dimensión | Grado de comprobación | Evidencia |
|---|---|---|---|
| Inscripción y cobro en línea, sin formularios sueltos ni verificación manual de pagos | D3 | Prueba automática | CP-12, CP-21, CP-23 |
| El organizador sabe en todo momento cuántos cupos quedan; no se sobrevende un evento | D2, D3 | Prueba automática | CP-14, CP-24 |
| Asistencia con código QR en lugar de listas en papel, sin registros duplicados | D3 | Prueba automática | CP-19, CP-20 |
| El estudiante recibe la confirmación sin que el organizador intervenga | D4 | Prueba automática | CP-15 |
| Cada usuario solo ve y modifica lo suyo (datos y pagos protegidos) | D1, D2, D3 | Prueba automática | CP-06, CP-10, CP-16, CP-22 |
| Un pago rechazado libera el cupo y se informa al estudiante | D3 | Demostrable en vivo | H-06, [compensación](datos.md#compensacion-patron-saga-simplificado) |
| La caída de una réplica o de un servicio no detiene toda la plataforma | D3, D5 | Demostrable en vivo | H-10, H-11, H-12 |
| Los problemas se diagnostican rápido con métricas, paneles y trazas | D5 | Demostrable en vivo | Grafana, Zipkin |
| Menos horas del personal en difusión, inscripción y control de pagos | D2, D3 | Supuesto | No se midió con usuarios reales |

## Tecnologías

| Capa | Tecnologías |
|---|---|
| Frontend | React 19, TypeScript, Vite, Tailwind CSS, Recharts |
| Backend | Java 21, Spring Boot 4, Spring Cloud 2025.1 (Gateway, Config, Eureka, OpenFeign, LoadBalancer), Resilience4j |
| Datos y mensajería | PostgreSQL 16 (una base por servicio), Flyway, Apache Kafka 4 |
| Seguridad | Spring Security, JWT |
| Pagos | Mercado Pago (sandbox) |
| Observabilidad | Actuator, Micrometer, Prometheus, Grafana, Zipkin |
| Despliegue | Docker y Docker Compose |

## Inicio rápido

```bash
git clone https://github.com/jacson2045/unievent.git && cd unievent
cp .env.example .env        # completar las claves
docker compose up -d --build
```

Luego abre <http://localhost:8443>. Detalles en [Instalación y ejecución](ejecucion.md).

## Contenido de esta documentación

| Sección | Contenido |
|---|---|
| [Instalación y ejecución](ejecucion.md) | Requisitos, configuración y comandos |
| [Uso del sistema](uso.md) | Flujo principal por rol y guía rápida de la API |
| [Matriz de trazabilidad](trazabilidad.md) | Dimensiones, indicadores, técnicas y evidencias |
| [Arquitectura](arquitectura.md) | Componentes, comunicación y decisiones técnicas |
| [Microservicios y API](microservicios.md) | Responsabilidad y endpoints de cada servicio |
| [Datos y consistencia](datos.md) | Modelo por servicio, eventos, idempotencia y compensación |
| [Observabilidad](observabilidad.md) | Health checks, métricas, paneles y trazas |
| [Pruebas integrales](pruebas.md) y [Bitácora](bitacora.md) | Casos, resultados y hallazgos corregidos |
| [Equipo](equipo.md) · [Repositorio](repositorio.md) · [Limitaciones](limitaciones.md) | Autoría, estándares y mejoras |

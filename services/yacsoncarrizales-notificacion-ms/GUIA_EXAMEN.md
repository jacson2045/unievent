# Guía paso a paso: yacsoncarrizales-notificacion-ms

Orden en que se construyó, qué hace cada archivo y qué mostrar al docente.
Todo se probó funcionando en UniEvent Pay (Docker + microservicio en la PC).

---

## 0. Antes de empezar: 3 cambios en la infraestructura (¡lo que más puntos salva!)

Tu sistema corre en Docker, pero el microservicio nuevo corre en la PC (perfil `dev`).
Desde la PC no se ve ni Kafka ni el Config Server, y desde Docker no se ve `localhost` de la PC.

| Problema | Archivo | Cambio |
|---|---|---|
| Config Server no visible desde la PC | `docker-compose.yml` → `config-server` | `ports: ["18888:18888"]` |
| Kafka solo anuncia `kafka:9092` | `docker-compose.yml` → `kafka` | listener `EXTERNAL://localhost:29092` + `ports: ["29092:29092"]` |
| Gateway y Prometheus (en Docker) no llegan a `localhost:8088` | `yacsoncarrizales-notificacion-ms-dev.yml` | `eureka.instance.hostname: host.docker.internal` |

Bloque de Kafka (las 4 líneas que cambian):
```yaml
      KAFKA_LISTENERS: PLAINTEXT://:9092,CONTROLLER://:9093,EXTERNAL://:29092
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092,EXTERNAL://localhost:29092
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: PLAINTEXT:PLAINTEXT,CONTROLLER:PLAINTEXT,EXTERNAL:PLAINTEXT
      KAFKA_INTER_BROKER_LISTENER_NAME: PLAINTEXT
    ports: ["29092:29092"]
```
Luego: `docker compose up -d`.

> Si el docente pregunta por `hostname: localhost`: "Mi Gateway y mi Prometheus corren en
> contenedores; para ellos localhost es su propio contenedor. host.docker.internal es la PC".

---

## Pregunta 1 — Base (3 pts)

### 1.1 Proyecto (Initializr o copiando otro servicio)
- Group `pe.edu.upeu`, Artifact `yacsoncarrizales-notificacion-ms`, Java 21, Spring Boot 4.0.x.
- Dependencias: Spring Web, Data JPA, PostgreSQL, Flyway, Validation, Actuator, Prometheus,
  Eureka Discovery Client, Config Client, **Spring for Apache Kafka**, Lombok.
- **Sin Spring Security.**
- **Sin internet:** copia otro servicio tuyo (ej. `notification-service`), cambia `artifactId`/`name`
  en el `pom.xml`, borra security/jjwt/zipkin y compila con `./mvnw -o clean package -DskipTests`
  (`-o` = offline, usa lo que ya está en `C:\Users\USER\.m2`).

### 1.2 Postgres → `compose-dev.yml`
Contenedor `yacsoncarrizales-postgres-notificacion-dev`, BD `pagatu_notificacion_db`,
usuario/clave `pagatu`, puerto `15437:5432`.
```powershell
docker compose -f compose-dev.yml up -d
```

### 1.3 Migración → `src/main/resources/db/migration/V1__crear_notificaciones.sql`
El script del examen tal cual. El `UNIQUE (referencia)` es la red de seguridad de la idempotencia.

### 1.4 `src/main/resources/application.yml` (mínimo)
```yaml
spring:
  application:
    name: yacsoncarrizales-notificacion-ms
  profiles:
    active: dev
  config:
    import: configserver:http://localhost:18888
```

### 1.5 Config Server → `infra/unievent-config/config-repo/yacsoncarrizales-notificacion-ms-dev.yml`
Puerto 8088, datasource, `ddl-auto: validate`, Flyway, Actuator
(`health,info,metrics,prometheus`), Eureka y Kafka (ver Pregunta 2). El Config Server lee la carpeta
montada: **no hay que reiniciarlo**.

### 1.6 Gateway → `services/api-gateway/src/main/resources/application.yml`
```yaml
            - id: yacsoncarrizales-notificacion-ms
              uri: lb://yacsoncarrizales-notificacion-ms
              predicates:
                - Path=/api/v1/notificaciones/**
```
Reconstruir: `docker compose up -d --build api-gateway`.
**permitAll no aplica**: tu Gateway no tiene Spring Security (cada servicio valida su JWT).

**Demostrar:** `docker ps` · el yml · Eureka (http://localhost:8761) · http://localhost:8000/api/v1/notificaciones → 200.

---

## Pregunta 2 — Kafka (5 pts)

### 2.1 En el `-dev.yml`
```yaml
spring:
  kafka:
    bootstrap-servers: localhost:29092
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JacksonJsonSerializer
    consumer:
      group-id: yacsoncarrizales-notificacion-ms
      auto-offset-reset: earliest
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.ErrorHandlingDeserializer
      properties:
        spring.deserializer.value.delegate.class: org.springframework.kafka.support.serializer.JacksonJsonDeserializer
        spring.json.value.default.type: pe.edu.upeu.yacsoncarrizales.notificacion.messaging.NotificacionEvento
        spring.json.trusted.packages: pe.edu.upeu.yacsoncarrizales.notificacion.messaging
        spring.json.use.type.headers: false
app:
  kafka:
    topic:
      eventos: notificacion-eventos
```
- **Spring Boot 4 usa Jackson 3** → `JacksonJsonSerializer`/`JacksonJsonDeserializer`
  (los viejos `JsonSerializer`/`JsonDeserializer` están deprecados).
- `ErrorHandlingDeserializer`: un mensaje mal formado se registra y se salta; el consumidor no se cae.
- `use.type.headers: false` + `default.type`: un mensaje escrito a mano en Kafka UI (sin cabeceras)
  se convierte igual a `NotificacionEvento`.

### 2.2 Crear el topic (Kafka UI http://localhost:8085 → Topics → Add a Topic)
Nombre `notificacion-eventos`, 1 partición. O por comando:
```powershell
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --topic notificacion-eventos --partitions 1 --replication-factor 1
```

**Demostrar:** Kafka UI → Consumers → grupo `yacsoncarrizales-notificacion-ms` **Stable**;
Topics → `notificacion-eventos` → Messages → `notificacion.solicitada`.

---

## Pregunta 3 — Saga (6 pts)

### Código (5 clases + el evento), en este orden
| Archivo | Qué hace |
|---|---|
| `entity/Notificacion.java` | La fila (`@Entity @Table("notificaciones")`), estado PENDIENTE/ENVIADA/CANCELADA |
| `repository/NotificacionRepository.java` | `JpaRepository` + `existsByReferencia` (idempotencia) |
| `messaging/NotificacionEvento.java` | `tipo, referencia, destinatario, canal, mensaje` + constantes de los 3 tipos |
| `messaging/NotificacionProductor.java` | `kafkaTemplate.send(topic, referencia, evento)` → la **llave es la referencia** |
| `controller/NotificacionController.java` | `POST` publica `notificacion.solicitada` y responde **202** (no guarda); `GET` lista |
| `messaging/NotificacionConsumidor.java` | `@KafkaListener` + la saga |

### La saga (NotificacionConsumidor)
1. Si `tipo` no es `notificacion.solicitada` → ignorar (**clave**: enviada/fallida llegan al mismo topic).
2. Si `existsByReferencia` → ignorar (idempotencia).
3. Guardar en `PENDIENTE`.
4. Si `destinatario` es `INVALIDO` → `CANCELADA` + publicar `notificacion.fallida` (compensación).
5. Si no → `ENVIADA` + publicar `notificacion.enviada`.

### Probar (directo al 8088)
```powershell
cd pruebas
curl.exe -X POST http://localhost:8088/api/v1/notificaciones -H "Content-Type: application/json" --data-binary "@valido.json"
curl.exe -X POST http://localhost:8088/api/v1/notificaciones -H "Content-Type: application/json" --data-binary "@fallo.json"
curl.exe http://localhost:8088/api/v1/notificaciones
```
> ⚠️ Si escribes el JSON con "ó" directo en la terminal de Windows sale **400** (codificación).
> Usa los archivos `pruebas/*.json`, Postman, o escribe "salio" sin tilde.

**Idempotencia:** Kafka UI → topic → *Produce Message* → Key `NOT-001`, Value:
```json
{"tipo":"notificacion.solicitada","referencia":"NOT-001","destinatario":"ana@correo.com","canal":"EMAIL","mensaje":"Tu pedido salio"}
```
Luego en la BD sigue una sola fila:
```powershell
docker exec yacsoncarrizales-postgres-notificacion-dev psql -U pagatu -d pagatu_notificacion_db -c "select * from notificaciones"
```

Resultado probado: NOT-001 → ENVIADA, NOT-002 → CANCELADA, NOT-001 repetido → sigue 1 fila
(log: "mensaje repetido ignorado").

---

## Pregunta 4 — Grafana (6 pts)

- **Prometheus** (http://localhost:9090 → Status → Targets): aparece solo, porque tu Prometheus usa
  `eureka_sd_configs`. Debe estar **UP** con URL `http://host.docker.internal:8088/actuator/prometheus`.
- **Panel a mano** (http://localhost:3000 → Dashboards → New → Add visualization → Prometheus):
  1. Tipo **Stat**.
  2. Query (modo Code): `max(up{application=~"(?i)yacsoncarrizales-notificacion-ms"}) or vector(0)`
  3. Value mappings: `1` → texto **ACTIVO**, color verde; `0` → texto **CAÍDO**, color rojo.
  4. Stat styles → Color mode: **Background solid**. Título: "Estado de yacsoncarrizales-notificacion-ms".
  5. Save dashboard.
- Ya está también guardado como archivo: `infra/grafana/dashboards/yacsoncarrizales-notificacion-ms.json`
  (carpeta *UniEvent Pay* en Grafana).
- **Apagar:** Ctrl+C en la terminal del microservicio → CAÍDO (en la prueba bajó en ~5 s;
  el examen dice que puede tardar hasta 2 min).
- **Encender:** `./mvnw spring-boot:run` → ACTIVO (en la prueba volvió en ~15 s).

---

## Orden de arranque el día del examen
```powershell
docker compose up -d
```
```powershell
cd services\yacsoncarrizales-notificacion-ms; docker compose -f compose-dev.yml up -d
```
```powershell
.\mvnw -o spring-boot:run
```
(Crear el topic antes de arrancar el microservicio.)

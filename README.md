# Sumip

Suite de **microservicios de contabilidad y facturación electrónica** (Argentina · AFIP/ARCA), en **Java 21 + Spring Boot 3.5 / Spring Cloud 2025.0**.

El microservicio de **Pedidos** registra una venta y publica un evento; el de **Contabilidad**
lo consume, calcula el IVA, selecciona y numera el comprobante, obtiene el CAE, genera el
**asiento contable de ingresos** y emite la **factura electrónica** (XML estilo WSFEv1 + PDF).

---

## Arquitectura

```
                         ┌──────────────────┐
                         │   API Gateway     │  :8080   (Spring Cloud Gateway)
                         └─────────┬────────┘
                    /api/pedidos/**│   /api/facturas/**  /api/asientos/**
                 ┌─────────────────┴───────────────────┐
                 ▼                                       ▼
        ┌─────────────────┐   VentaRegistrada   ┌────────────────────┐
        │  sumip-pedidos   │ ───(RabbitMQ)────▶  │ sumip-contabilidad  │
        │      :8081       │   ventas.exchange   │       :8082         │
        └────────┬────────┘                     └─────────┬──────────┘
                 │ JPA                                     │ JPA
          ┌──────▼───────┐                          ┌─────▼────────┐
          │ sumip_pedidos │                          │sumip_contabil.│   PostgreSQL host:5433
          └──────────────┘                          └──────────────┘

   Infra transversal:  Eureka (discovery) :8761   ·   Config Server :8888
```

### Módulos

| Módulo               | Puerto | Rol |
|----------------------|:------:|-----|
| `sumip-discovery`    | 8761   | Service discovery (Eureka Server) |
| `sumip-config`       | 8888   | Configuración centralizada (Config Server, modo nativo) |
| `sumip-gateway`      | 8080   | API Gateway — punto único de entrada |
| `sumip-pedidos`      | 8081   | Registra ventas y publica el evento `VentaRegistrada` |
| `sumip-contabilidad` | 8082   | Calcula IVA, factura (CAE + XML + PDF) y genera el asiento contable |
| `sumip-common`       |   —    | Librería: eventos, enums y contratos compartidos |

---

## Requisitos

- **JDK 21+** (probado con JDK 25 ejecutando bytecode _target_ 21).
- **Docker** (para PostgreSQL y RabbitMQ) — opcional si usás el perfil `local` con H2.
- No hace falta instalar Maven: usá el wrapper `./mvnw` (`mvnw.cmd` en Windows).

> **Nota sobre la versión de Java:** el empaquetador de Spring Boot 3.5 **no soporta
> bytecode de Java 25** (major 69). El proyecto compila a _target_ 21 (LTS); el JDK 25 igual
> sirve para compilar y ejecutar. Si cambiás el _target_, corré siempre `clean` para no
> dejar clases stale de una compilación previa.

### Versiones

| Componente     | Versión    |
|----------------|------------|
| Java (target)  | 21 (LTS)   |
| Spring Boot    | 3.5.16     |
| Spring Cloud   | 2025.0.3   |
| springdoc      | 2.9.0      |
| OpenPDF        | 2.0.3      |

---

## Puesta en marcha

### Opción A — Todo en Docker (recomendado)

Un solo comando construye las imágenes de los 6 servicios y levanta la suite completa
(PostgreSQL + RabbitMQ + discovery + config + gateway + pedidos + contabilidad):

```bash
docker compose up -d --build
```

La primera vez tarda unos minutos (compila cada servicio con Maven dentro del contenedor).
Después, para parar todo: `docker compose down` (agregá `-v` para borrar también los datos).

Una vez arriba:

| Qué | URL |
|-----|-----|
| **Panel web** (operar todo) | http://localhost:8080 |
| Swagger Pedidos | http://localhost:8081/swagger-ui.html |
| Swagger Contabilidad | http://localhost:8082/swagger-ui.html |
| Eureka (discovery) | http://localhost:8761 |
| RabbitMQ (consola) | http://localhost:15672 · guest/guest |

> **PostgreSQL se publica en el host en `5433`** (no 5432) para no chocar con un
> PostgreSQL nativo que suele estar instalado en 5432. Dentro de la red de Docker los
> servicios usan `sumip-postgres:5432`.

### Opción B — Servicios a mano (solo infra en Docker)

```bash
docker compose up -d sumip-postgres sumip-rabbitmq   # solo la infraestructura
./mvnw clean install -DskipTests
./mvnw -pl sumip-discovery    spring-boot:run
./mvnw -pl sumip-config       spring-boot:run
./mvnw -pl sumip-gateway      spring-boot:run
./mvnw -pl sumip-pedidos      spring-boot:run
./mvnw -pl sumip-contabilidad spring-boot:run
```

O ejecutando los jars: `java -jar sumip-contabilidad/target/sumip-contabilidad-0.1.0-SNAPSHOT.jar`.
Con servicios a mano, apuntá el datasource a `localhost:5433` (ya es el default).

### Sin Docker (perfil `local` con H2)

Cada servicio de datos acepta `--spring.profiles.active=local` para usar una base H2 en
memoria. RabbitMQ sigue siendo necesario para el flujo por eventos.

---

## Panel web

En http://localhost:8080 hay un panel (servido por el gateway) para operar todo con clicks:

- **Registrar venta**: formulario con cliente, condición IVA e ítems (con su alícuota). Al
  confirmarla se publica el evento y Contabilidad la factura automáticamente.
- **Facturas emitidas**: tabla con tipo/letra, número, importes, CAE y estado, más acciones
  para ver/descargar el **PDF**, el **XML** y el **asiento contable** de cada comprobante.

---

## Flujo de ejemplo

Registrar una venta (a través del gateway):

```bash
curl -X POST http://localhost:8080/api/pedidos \
  -H "Content-Type: application/json" \
  -d '{
    "fechaEmision": "2026-08-19",
    "puntoDeVenta": 3,
    "cliente": { "razonSocial": "Distribuidora Norte SA", "cuit": "30712345678",
                 "condicionIva": "RESPONSABLE_INSCRIPTO", "domicilio": "Calle 1 123" },
    "items": [
      { "descripcion": "Teclado mecánico", "cantidad": 2, "precioUnitarioNeto": 15000.00, "alicuotaIva": "IVA_21" },
      { "descripcion": "Mouse", "cantidad": 1, "precioUnitarioNeto": 8000.00, "alicuotaIva": "IVA_105" }
    ]
  }'
```

Pedidos publica `VentaRegistrada` → Contabilidad factura automáticamente. Luego:

```bash
curl http://localhost:8080/api/facturas            # listar comprobantes
curl http://localhost:8080/api/facturas/1          # detalle
curl http://localhost:8080/api/facturas/1/xml      # XML (WSFEv1)
curl http://localhost:8080/api/facturas/1/pdf -o factura.pdf
curl http://localhost:8080/api/asientos/factura/1  # asiento contable
```

También podés facturar **directo** (sin mensajería, útil para probar) con
`POST http://localhost:8082/facturas` y el mismo payload que el evento.

Swagger UI: `http://localhost:8081/swagger-ui.html` y `http://localhost:8082/swagger-ui.html`.

---

## Reglas de negocio implementadas

- **Cálculo de IVA** por renglón sobre el precio neto, con subtotales por alícuota
  (21 %, 10,5 %, 27 %, 0 %) y redondeo a 2 decimales (HALF_UP). Ver
  [`CalculadoraImpuestos`](sumip-contabilidad/src/main/java/com/sumip/contabilidad/calculo/CalculadoraImpuestos.java).
- **Selección de comprobante** según condición IVA del emisor y receptor
  (A / B / C). Ver [`SelectorComprobante`](sumip-contabilidad/src/main/java/com/sumip/contabilidad/service/SelectorComprobante.java).
- **Numeración correlativa** por punto de venta + tipo, con bloqueo pesimista.
- **CAE** simulado detrás de la interfaz [`AutorizadorAfip`](sumip-contabilidad/src/main/java/com/sumip/contabilidad/afip/AutorizadorAfip.java)
  (reemplazable por una implementación WSFEv1 real con certificado + WSAA).
- **Asiento contable** de partida doble (Deudores por ventas → Ventas + IVA Débito Fiscal),
  con verificación de balanceo.
- **Idempotencia** por pedido y **dead-letter queue** para mensajes fallidos.

---

## Datos del emisor

Se configuran en `sumip-contabilidad` bajo el prefijo `sumip.emisor` (CUIT, razón social,
condición IVA, Ingresos Brutos, etc.). Ver `application.yml`.

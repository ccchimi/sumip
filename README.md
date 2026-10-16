# Sumip

[![CI](https://github.com/ccchimi/sumip/actions/workflows/ci.yml/badge.svg)](https://github.com/ccchimi/sumip/actions/workflows/ci.yml)

Sumip es una suite de **microservicios** que modela un problema real y nada trivial: la
**facturación electrónica y la contabilidad** de una empresa argentina, siguiendo la lógica
del circuito de AFIP/ARCA.

Lo armé para practicar y mostrar cómo diseño un sistema distribuido de punta a punta con
**Java + Spring**, pero eligiendo a propósito un dominio que no es un "to-do list": hay
reglas fiscales, cálculo de IVA, selección y numeración legal de comprobantes, obtención de
CAE y asientos contables de partida doble. Me interesaba que el desafío estuviera tanto en la
**arquitectura** como en el **modelado del negocio**.

> Es un proyecto de portfolio. La autorización ante AFIP (el CAE) está **simulada** detrás de
> una interfaz, así que el sistema funciona de punta a punta sin depender de certificados ni
> del web service real —pero está diseñado para que enchufar la implementación real sea
> cambiar una sola clase (ver más abajo).

---

## Qué muestra este proyecto

- Diseño de una arquitectura de **microservicios** con comunicación **asíncrona por eventos**.
- Un dominio de negocio modelado con cuidado (impuestos, comprobantes, contabilidad).
- Decisiones de ingeniería concretas y justificadas (idempotencia, numeración concurrente,
  abstracción de dependencias externas, manejo de transacciones).
- Todo **dockerizado**: un solo comando levanta la suite completa.
- Un **panel web** propio para operar el sistema sin tocar la consola.

---

## Cómo funciona

El circuito arranca cuando se registra una venta y termina con una factura legal emitida y su
asiento contable, todo de forma automática:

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
          │ sumip_pedidos │                          │sumip_contabil.│   PostgreSQL
          └──────────────┘                          └──────────────┘

   Infra transversal:  Eureka (discovery) :8761   ·   Config Server :8888
```

1. **Pedidos** recibe la venta por REST, la persiste y publica el evento `VentaRegistrada`.
2. **Contabilidad** consume ese evento y hace todo el trabajo fiscal-contable:
   calcula el IVA, decide qué comprobante corresponde (A/B/C), lo numera, pide el CAE,
   guarda la factura y genera el **asiento de partida doble**.
3. El **PDF** y el **XML** (estilo WSFEv1) de la factura se generan a demanda.

Elegí **mensajería** entre ambos servicios en vez de una llamada HTTP directa porque
facturar no debería frenar ni romper el registro de la venta: si Contabilidad está caída, el
evento espera en la cola y se procesa cuando vuelve.

### Módulos

| Módulo               | Puerto | Rol |
|----------------------|:------:|-----|
| `sumip-gateway`      | 8080   | API Gateway y punto único de entrada; además sirve el panel web |
| `sumip-pedidos`      | 8081   | Registra ventas y publica el evento `VentaRegistrada` |
| `sumip-contabilidad` | 8082   | Calcula IVA, factura (CAE + XML + PDF) y genera el asiento contable |
| `sumip-discovery`    | 8761   | Service discovery (Eureka Server) |
| `sumip-config`       | 8888   | Configuración centralizada (Config Server) |
| `sumip-common`       |   —    | Librería compartida: eventos, enums y contratos entre servicios |

---

## Stack

**Java 21** · **Spring Boot 3.5** · **Spring Cloud 2025** (Gateway, Eureka, Config) ·
**Spring Data JPA** · **RabbitMQ** (Spring AMQP) · **PostgreSQL** · **OpenPDF** ·
**springdoc/OpenAPI** · **Docker / Docker Compose**.

---

## Cómo levantarlo

Con Docker corriendo, un solo comando construye y levanta toda la suite:

```bash
docker compose up -d --build
```

La primera vez tarda unos minutos (compila cada servicio dentro de su contenedor). Después:

| Qué | URL |
|-----|-----|
| **Panel web** (operar todo) | http://localhost:8080 |
| Swagger — Pedidos | http://localhost:8081/swagger-ui.html |
| Swagger — Contabilidad | http://localhost:8082/swagger-ui.html |
| Eureka (discovery) | http://localhost:8761 |
| RabbitMQ (consola) | http://localhost:15672 · guest/guest |

Para frenar todo: `docker compose down` (con `-v` borra también los datos de PostgreSQL).

> No hace falta tener Java ni Maven instalados: la compilación pasa dentro de Docker. Si querés
> correr los servicios a mano, hay un wrapper `./mvnw` y también un perfil `local` con H2 en
> memoria.

---

## El panel

En **http://localhost:8080** hice un panel simple (lo sirve el gateway) para usar el sistema
sin curl ni Postman:

- **Registrar venta**: un formulario con los datos del cliente, su condición frente al IVA y
  los ítems con su alícuota. Al confirmar, se dispara todo el circuito por detrás.
- **Facturas emitidas**: una tabla con el comprobante, número, importes, CAE y estado, con
  botones para ver/descargar el **PDF**, el **XML** y el **asiento contable** de cada una.

---

## Las reglas de negocio (la parte de dominio)

Esto es lo que más me interesaba resolver bien:

- **Cálculo de IVA** por renglón sobre el precio neto, agrupando subtotales por alícuota
  (21 %, 10,5 %, 27 %, 0 %) y redondeando a 2 decimales.
  → [`CalculadoraImpuestos`](sumip-contabilidad/src/main/java/com/sumip/contabilidad/calculo/CalculadoraImpuestos.java)
- **Tipo de comprobante** (A / B / C) según la condición frente al IVA del emisor y del
  receptor, como lo pide AFIP.
  → [`SelectorComprobante`](sumip-contabilidad/src/main/java/com/sumip/contabilidad/service/SelectorComprobante.java)
- **Numeración correlativa** por punto de venta y tipo de comprobante.
  → [`NumeradorComprobante`](sumip-contabilidad/src/main/java/com/sumip/contabilidad/service/NumeradorComprobante.java)
- **Asiento de partida doble** (Deudores por ventas → Ventas + IVA Débito Fiscal), con
  verificación de que el debe iguale al haber.
  → [`AsientoContableService`](sumip-contabilidad/src/main/java/com/sumip/contabilidad/service/AsientoContableService.java)

---

## Tests

```bash
./mvnw test      # 35 tests unitarios, sin Docker (~segundos)
./mvnw verify    # + 8 tests de integracion contra PostgreSQL y RabbitMQ reales (Testcontainers)
```

- **Unitarios**: la calculadora de IVA (alícuotas, redondeo por renglón, subtotales que cuadran
  con el total), el selector A/B/C para cada combinación emisor/receptor, el asiento de partida
  doble (incluido el rechazo de uno desbalanceado), el orden del circuito de facturación, el XML
  para AFIP y la validación de la API de pedidos.
- **Integración**: el circuito completo por RabbitMQ, un mensaje entregado dos veces, un mensaje
  inválido que termina en la DLQ, 25 ventas simultáneas que reciben los números 1..25 sin huecos
  ni repetidos, y cuatro réplicas facturando el mismo pedido a la vez.

El CI de GitHub Actions corre la suite completa y construye la imagen de cada servicio en cada push.

---

## Decisiones técnicas que me parecen las más interesantes

- **Idempotencia**: si el mismo evento de venta llega dos veces (algo normal en mensajería),
  no se emite una factura duplicada; se detecta por el pedido de origen. El chequeo en código
  cubre las reentregas; una **restricción única sobre `pedido_id`** cubre el caso en que dos
  réplicas procesan el mismo evento a la vez. Los mensajes que fallan de forma permanente
  terminan en una **dead-letter queue**.
- **Numeración segura ante concurrencia**: el correlativo se entrega con un **bloqueo
  pesimista** sobre el contador, para que dos ventas simultáneas nunca reciban el mismo número.
  El contador se crea con `INSERT ... ON CONFLICT DO NOTHING` antes de bloquearlo: sin eso, la
  primera ráfaga de ventas de un punto de venta nuevo no tiene fila que bloquear y las
  transacciones chocan por clave duplicada (lo encontró el test de integración de concurrencia).
- **El CAE detrás de una interfaz** ([`AutorizadorAfip`](sumip-contabilidad/src/main/java/com/sumip/contabilidad/afip/AutorizadorAfip.java)):
  hoy hay una implementación simulada, pero pasar a la integración real con WSFEv1 + WSAA es
  escribir otra implementación de esa interfaz, sin tocar el resto del sistema.
- **Transacciones y JPA**: con `open-in-view` desactivado, el mapeo a DTO se hace dentro de la
  transacción para evitar `LazyInitializationException`; una decisión chica pero que refleja
  entender cómo funciona el ciclo de vida de las entidades.
- **Contratos compartidos** en `sumip-common`: los servicios se comunican con eventos y enums
  versionados en un módulo aparte, para que el acoplamiento sea explícito.

---

## Qué haría a continuación

Cosas que dejé afuera a propósito para acotar el alcance, pero que serían los próximos pasos:

- Integración **real con AFIP** (WSFEv1 + autenticación WSAA con certificado).
- **Seguridad** (autenticación/autorización en el gateway).
- **Transactional outbox** en Pedidos: hoy el evento se publica dentro de la transacción, antes
  del commit; si el commit fallara, Contabilidad recibiría una venta que no existe.
- Migraciones con **Flyway** en lugar de `ddl-auto: update`.

---

Cualquier duda sobre alguna decisión de diseño, con gusto la charlamos. — Franco

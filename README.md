# MiniTPV Java

Aplicacion de terminal en Java para simular una caja registradora basica con PostgreSQL.

## Requisitos

- Java 17
- Maven 3.9+
- PostgreSQL 14+

## Configuracion

Editar `src/main/resources/application.properties`:

- `db.url`
- `db.user`
- `db.password`
- `tax.rate`

## Inicializar base de datos

1. Crear la base de datos `minitpv`.
2. Ejecutar `database/schema.sql`.
3. Ejecutar `database/data.sql`.

## Ejecutar

```bash
mvn clean compile
mvn exec:java
```

## Funcionalidades

- Registro y actualizacion de productos
- Listado y busqueda por codigo
- Proceso de venta con carrito
- Transaccion atomica para guardar venta y actualizar stock
- Historial de ventas
- Ticket en consola y guardado opcional en `tickets/`

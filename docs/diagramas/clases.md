# Diagrama de clases del dominio - Horneo

Las ocho entidades del dominio y sus cuatro enumeraciones (paquete `entity` del backend). Movimiento es
la clase central: toda variación de existencias genera uno, que apunta a una materia prima o a un
producto (nunca a los dos) y, cuando procede, a la producción o a la venta que lo originó. Produccion,
Venta y DetalleVenta no tienen métodos de modificación, porque el historial no se altera.

Para exportarlo como imagen: copiar el bloque en https://mermaid.live

```mermaid
classDiagram
    direction LR

    class Usuario {
        -Long id
        -String nombre
        -String username
        -String passwordHash
        -Rol rol
        -boolean activo
    }
    class MateriaPrima {
        -Long id
        -String nombre
        -Unidad unidad
        -BigDecimal stockActual
        -BigDecimal stockMinimo
        -BigDecimal precioUnitario
        -boolean activo
    }
    class Producto {
        -Long id
        -String nombre
        -TipoProducto tipo
        -BigDecimal precioVenta
        -BigDecimal precioCompra
        -int stockActual
        -boolean activo
    }
    class Ingrediente {
        -Long id
        -BigDecimal cantidad
    }
    class Produccion {
        -Long id
        -LocalDateTime fecha
        -int cantidad
    }
    class Venta {
        -Long id
        -LocalDateTime fecha
        -BigDecimal total
    }
    class DetalleVenta {
        -Long id
        -int cantidad
        -BigDecimal precioUnitario
    }
    class Movimiento {
        -Long id
        -LocalDateTime fecha
        -TipoMovimiento tipo
        -BigDecimal cantidad
        -String motivo
        +deMateriaPrima(tipo, materiaPrima, cantidad, usuario)$ Movimiento
        +deProducto(tipo, producto, cantidad, usuario)$ Movimiento
        +conMotivo(motivo) Movimiento
        +conProduccion(produccion) Movimiento
        +conVenta(venta) Movimiento
    }

    class Rol {
        <<enumeration>>
        ADMIN
        EMPLEADO
    }
    class Unidad {
        <<enumeration>>
        GRAMO
        MILILITRO
        UNIDAD
    }
    class TipoProducto {
        <<enumeration>>
        ELABORADO
        REVENTA
    }
    class TipoMovimiento {
        <<enumeration>>
        ENTRADA
        PRODUCCION
        VENTA
        MERMA
        AJUSTE
    }

    Ingrediente "0..*" --> "1" Producto : receta de
    Ingrediente "0..*" --> "1" MateriaPrima : usa
    Produccion "0..*" --> "1" Producto : fabrica
    Produccion "0..*" --> "1" Usuario : registrada por
    Venta "0..*" --> "1" Usuario : registrada por
    DetalleVenta "1..*" --> "1" Venta : línea de
    DetalleVenta "0..*" --> "1" Producto : vende
    Movimiento "0..*" --> "0..1" MateriaPrima : afecta a
    Movimiento "0..*" --> "0..1" Producto : afecta a
    Movimiento "0..*" --> "1" Usuario : registrado por
    Movimiento "0..*" --> "0..1" Produccion : generado por
    Movimiento "0..*" --> "0..1" Venta : generado por

    Usuario ..> Rol
    MateriaPrima ..> Unidad
    Producto ..> TipoProducto
    Movimiento ..> TipoMovimiento
```

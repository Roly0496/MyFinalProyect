# Diagrama de secuencia: registrar una venta - Horneo

La venta es la operación que mejor resume el funcionamiento del sistema. El servidor identifica al
usuario a partir de su token, calcula el total, guarda la venta y, por cada línea, bloquea las
existencias del producto, comprueba que alcanzan, las descuenta y registra el movimiento. Al terminar,
devuelve el tique. Si un solo producto no tiene existencias suficientes, la transacción se deshace
entera.

Para exportarlo como imagen: copiar el bloque en https://mermaid.live

```mermaid
sequenceDiagram
    actor E as Empleado
    participant APP as Aplicación Android
    participant INT as Interceptor de autenticación
    participant VC as VentaController
    participant VS as VentaService
    participant MS as MovimientoService
    participant BD as MySQL

    E->>APP: Pulsa «Cobrar»
    APP->>INT: POST /api/ventas (token y líneas)
    INT->>BD: Lee el usuario del token
    BD-->>INT: Usuario activo y su rol
    INT->>VC: Petición con el usuario
    VC->>VS: registrar(líneas, usuario)
    Note over VS,BD: Una sola transacción
    VS->>BD: Lee los productos
    VS->>VS: Valida y ordena las líneas, calcula el total
    VS->>BD: Guarda la venta
    loop Por cada línea
        VS->>BD: Guarda el detalle con el precio actual
        VS->>MS: aplicar(movimiento de venta)
        MS->>BD: Bloquea la fila del producto y relee las existencias
        alt Existencias suficientes
            MS->>BD: Descuenta las existencias y guarda el movimiento
        else Existencias insuficientes
            MS-->>VS: ReglaNegocioException
            Note over VS,BD: Se deshace toda la transacción (respuesta 409)
        end
    end
    VS-->>VC: Venta registrada
    VC->>BD: Lee la venta con sus líneas
    VC-->>APP: 201 Created y tique
    APP-->>E: Muestra el tique
```

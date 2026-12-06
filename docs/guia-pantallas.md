# Guía de pantallas de Horneo

Cómo llegar a cada pantalla de la app y quién puede verla. Hay dos roles: **administrador** (A) y
**empleado** (E). Si una pantalla o un botón es solo del administrador, el empleado no lo ve.

## Navegación general

- **Barra inferior**, siempre visible con la sesión iniciada: Inicio, Almacén, Producción y Ventas.
  Al cambiar de pestaña se vuelve a la lista de esa pestaña.
- **Icono de cuenta** (arriba a la derecha en las cuatro pestañas): abre Cuenta.
- **Atrás** (flecha de arriba o botón del móvil): vuelve a la pantalla anterior. En los formularios,
  la **X** cierra sin guardar.

## Mapa

```
Login
└── Inicio ─────────────── atajos «Nueva venta» y «Producir», avisos, producción y caja del día
    ├── Almacén
    │   ├── Materias primas ── Detalle de materia prima ── Entrada / Merma / Ajuste (A)
    │   │   │                                          ├── Editar materia prima (A)
    │   │   │                                          ├── Producción #… (desde el historial)
    │   │   │                                          └── Ticket de venta #… (desde el historial)
    │   │   ├── Nueva materia prima (A)
    │   │   └── Materias primas desactivadas (A)
    │   └── Productos ──────── Detalle de producto ──── Entrada (reventa) / Merma / Ajuste (A)
    │       │                                       ├── Producir (elaborados)
    │       │                                       ├── Editar producto (A)
    │       │                                       ├── Añadir o cambiar ingrediente (A)
    │       │                                       ├── Producción #… (desde el historial)
    │       │                                       └── Ticket de venta #… (desde el historial)
    │       ├── Nuevo producto (A)
    │       └── Productos desactivados (A)
    ├── Producción ─────────── Registrar producción
    │                      └── Producción #… (detalle)
    ├── Ventas ─────────────── Nueva venta ── Ticket
    │                      └── Ticket de una venta anterior
    └── Cuenta ─────────────── Cambiar contraseña
                           └── Usuarios (A) ── Nuevo usuario / Editar usuario (A)
```

## Pantallas una a una

### Acceso

| Pantalla | Cómo llegar | Rol | Qué se hace |
|---|---|---|---|
| Login | Al abrir la app sin sesión, al cerrar sesión o si la sesión caduca | — | Escribir usuario y contraseña. El ojo muestra la contraseña. |

### Inicio

| Pantalla | Cómo llegar | Rol | Qué se hace |
|---|---|---|---|
| Inicio | Pestaña **Inicio** (es la primera al entrar) | A, E | Saludo y fecha; avisos de materias primas bajo mínimo y productos agotados; producción de hoy sumada por producto; caja del día. Tocar un aviso abre su detalle; tocar la producción o la caja abre su pestaña. Atajos fijos abajo: **Nueva venta** y **Producir**. |

### Almacén

| Pantalla | Cómo llegar | Rol | Qué se hace |
|---|---|---|---|
| Almacén · Materias primas | Pestaña **Almacén**, solapa *Materias primas* | A, E | Lista con stock, mínimo y aviso «Bajo mínimo». Las cantidades se ven en kg o l desde 1000 g o ml. |
| Almacén · Productos | Pestaña **Almacén**, solapa *Productos* | A, E | Lista con tipo, precio de venta, stock y aviso «Agotado». |
| Detalle de materia prima | Tocar una materia prima | A, E | Stock, mínimo, precio por kg/l/ud (solo A) e historial de movimientos. Botones **Entrada**, **Merma** y **Ajuste** (A). |
| Detalle de producto | Tocar un producto | A, E | Precio, stock, coste y margen (solo A), receta (elaborados), historial. Botones **Entrada** (solo reventa), **Merma**, **Ajuste** (A) y **Producir** (elaborados con receta). |
| Entrada | Detalle → **Entrada** | A, E | Cantidad que entra (en g o kg, ml o l) y motivo opcional. Muestra cómo quedará el stock. |
| Merma | Detalle → **Merma** | A, E | Cantidad perdida y motivo obligatorio. No puede superar el stock. |
| Ajuste | Detalle → **Ajuste** | A | Stock real contado y motivo obligatorio. |
| Producción #… (detalle) | Detalle → historial → tocar una fila **Producción #…** | A, E | Producto, unidades, fecha, quién la hizo y materias primas gastadas. |
| Ticket de venta #… | Detalle → historial → tocar una fila **Venta #…** | A, E | El ticket de esa venta. |
| Nueva materia prima | Solapa *Materias primas* → botón **Nueva materia prima** | A | Nombre, unidad (g / kg, ml / l o unidades; no se puede cambiar después), stock mínimo y precio de compra. |
| Editar materia prima | Detalle de materia prima → **lápiz** | A | Cambiar nombre, stock mínimo y precio. Abajo, **Desactivar materia prima** (no se deja si la usa un producto activo). |
| Materias primas desactivadas | Final de la lista de materias primas → **Ver materias primas desactivadas** | A | Lista de desactivadas con su stock y botón **Activar**. |
| Nuevo producto | Solapa *Productos* → botón **Nuevo producto** | A | Nombre, tipo (elaborado o reventa; no se puede cambiar después), precio de venta y, en reventa, precio de compra. |
| Editar producto | Detalle de producto → **lápiz** | A | Cambiar nombre y precios. Abajo, **Desactivar producto**. |
| Añadir ingrediente | Detalle de un elaborado → **Añadir ingrediente** | A | Elegir materia prima y cantidad por unidad de producto. |
| Cambiar ingrediente | Detalle de un elaborado → tocar un ingrediente de la receta | A | Cambiar la cantidad o quitarlo de la receta. |
| Productos desactivados | Final de la lista de productos → **Ver productos desactivados** | A | Lista de desactivados y botón **Activar**. No deja activar un producto cuya receta usa una materia prima desactivada. |

### Producción

| Pantalla | Cómo llegar | Rol | Qué se hace |
|---|---|---|---|
| Producción | Pestaña **Producción** | A, E | Producciones del día elegido (flechas para cambiar de día), con su número, hora y usuario. |
| Registrar producción | Producción → **Registrar producción**; Inicio → **Producir**; detalle de un elaborado → **Producir** | A, E | Elegir producto y cantidad. Muestra lo que se consumirá y avisa si falta alguna materia prima. |
| Producción #… (detalle) | Producción → tocar una fila | A, E | Igual que desde el historial del Almacén. |

### Ventas

| Pantalla | Cómo llegar | Rol | Qué se hace |
|---|---|---|---|
| Ventas | Pestaña **Ventas**; Inicio → tocar la caja | A, E | Caja del día y ventas del día elegido (flechas para cambiar de día). |
| Nueva venta | Ventas → **Nueva venta**; Inicio → **Nueva venta** | A, E | Añadir productos con stock y cantidades; total al momento; botón **Cobrar**. |
| Ticket (recién cobrado) | Nueva venta → **Cobrar** | A, E | Ticket de la venta. Botón **Nueva venta** para la siguiente. |
| Ticket (venta anterior) | Ventas → tocar una venta | A, E | Ticket guardado de esa venta. |

### Cuenta y usuarios

| Pantalla | Cómo llegar | Rol | Qué se hace |
|---|---|---|---|
| Cuenta | **Icono de cuenta** en cualquier pestaña | A, E | Nombre y rol de quien está dentro. **Cambiar contraseña**, **Usuarios** (A) y **Cerrar sesión** (pide confirmación). |
| Cambiar contraseña | Cuenta → **Cambiar contraseña** | A, E | Contraseña actual y la nueva dos veces. |
| Usuarios | Cuenta → **Usuarios** | A | Todos los usuarios; los desactivados se ven atenuados. Botón **Nuevo usuario**. |
| Nuevo usuario | Usuarios → **Nuevo usuario** | A | Nombre, nombre de usuario, contraseña y rol. |
| Editar usuario | Usuarios → tocar un usuario | A | Cambiar nombre y rol, **Poner contraseña nueva**, **Desactivar** o **Activar**. Nadie puede desactivarse a sí mismo y siempre queda al menos un administrador activo. |

## Recorrido sugerido para la demostración

1. Entrar como **empleado**: Inicio con avisos, una venta desde el atajo, el ticket y la caja
   actualizada.
2. Registrar una producción y ver cómo baja el stock de las materias primas en el Almacén.
3. Cerrar sesión y entrar como **administrador**: lo que el empleado no veía (costes, ajustes,
   formularios, usuarios).
4. Registrar la entrada de un saco de 25 kg y ver cómo desaparece el aviso «Bajo mínimo».
5. Desde el historial de una materia prima, abrir una producción y ver lo que gastó.

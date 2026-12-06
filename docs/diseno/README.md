# Diseño - Horneo

Material de diseño de la memoria (apartado 5): la maqueta de baja fidelidad que se dibujó antes de
programar las pantallas y las variantes del icono.

## Maqueta

Nueve pantallas, ya con la paleta, la tipografía y el logotipo elegidos y con los mismos datos que
devuelve la API. La aplicación final la sigue de cerca; las capturas reales están en
[`docs/capturas`](../capturas).

![Maqueta: acceso, inicio y almacén](maqueta-acceso-inicio-almacen.png)

![Maqueta: detalle de materia prima, registro de una merma y detalle de producto](maqueta-materia-prima-merma-producto.png)

![Maqueta: registro de producción, nueva venta y tique](maqueta-produccion-venta-tique.png)

Diferencias con la aplicación final:

- La caja del día de Inicio era «Solo administrador»; desde el 17/11/2026 la ve también el empleado.
- Las cantidades grandes salen ahora en kilos y litros («12,5 kg» en lugar de «12.500 g»).

## Icono

El monograma H con un pan como trazo horizontal, con dos formas de recorte y en la versión de un solo
color que usan los iconos temáticos de Android.

![Icono con dos formas de recorte y en su versión de un solo color](icono-variantes.png)

## Paleta y tipografía

| Rol | Modo claro | Modo oscuro | Uso |
| --- | --- | --- | --- |
| Primario | `#8B4F26` | `#FFB68A` | Botones principales, pestaña activa, fondo del icono |
| Fondo | `#FFF8F5` | `#1A120D` | Fondo de las pantallas |
| Error | `#BA1A1A` | `#FFB4AB` | Avisos «Bajo mínimo» y «Agotado», errores, salidas |
| Entrada | `#1D6B3A` | `#8BD79C` | Cantidades que entran en el almacén |

Paleta generada con Material 3 a partir del color semilla `#8C4A1A`. Tipografía: Atkinson Hyperlegible
Next (SIL Open Font License 1.1).

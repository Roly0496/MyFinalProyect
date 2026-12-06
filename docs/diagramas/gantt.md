# Diagrama de Gantt - Horneo

Fases del proyecto con las fechas reales, sacadas del historial de commits y del diario. Las barras
marcadas como `crit` son las que aún están en curso o pendientes. La primera entrega de la memoria
(15/11/2026) tenía la planificación de entonces: la fase 6 se preveía del 16 al 29 de noviembre y se
terminó el 18; la fase 7 se preveía del 30 de noviembre al 6 de diciembre y se hizo el 5 y el 6.

Para exportarlo como imagen: copiar el bloque en https://mermaid.live. En los nombres de las tareas se
usa «·» en lugar de dos puntos, porque en un Gantt de Mermaid los dos puntos separan el nombre de las
fechas.

```mermaid
gantt
    title Proyecto Horneo, de septiembre a diciembre de 2026
    dateFormat YYYY-MM-DD
    axisFormat %d %b

    section Desarrollo
    1. Análisis, reglas de negocio y anteproyecto              :done, f1, 2026-09-12, 2026-10-05
    2. Base de datos y servidor (API REST)                     :done, f2, 2026-10-06, 2026-10-11
    3. Aplicación · arquitectura, acceso y sesión               :done, f3, 2026-10-11, 2026-10-15
    4. Diseño · maqueta, color, tipografía y logotipo           :done, f4, 2026-10-16, 2026-11-04
    5. Aplicación · almacén, producción y ventas                :done, f5, 2026-11-04, 2026-11-09
    6. Aplicación · gestión del administrador, inicio y cuenta  :done, f6, 2026-11-16, 2026-11-18
    7. Pruebas finales, mejoras y despliegue                   :done, f7, 2026-12-05, 2026-12-06

    section Documentación y defensa
    8. Memoria                                                 :active, crit, f8, 2026-10-07, 2026-12-11
    9. Presentación y demostración                             :crit, f9, 2026-12-07, 2026-12-13

    section Hitos
    Entrega del borrador de la memoria                         :milestone, m1, 2026-11-15, 0d
```

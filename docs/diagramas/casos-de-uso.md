# Casos de uso - Horneo

El empleado realiza las operaciones del día a día. El administrador puede hacer todo lo que hace el
empleado (generalización: la flecha con el triángulo hueco) y, además, gestiona el catálogo y los
usuarios y consulta la información económica.

![Diagrama de casos de uso](imagenes/casos-de-uso.png)

El diagrama está hecho con PlantUML, porque Mermaid no tiene diagramas de casos de uso con la notación
UML (actores y óvalos). El código fuente es [`casos-de-uso.puml`](casos-de-uso.puml). Para volver a
generar la imagen, desde esta carpeta y con Docker:

```bash
docker run --rm -v "$PWD:/data" -w /data plantuml/plantuml -tpng -o imagenes casos-de-uso.puml
```

Cambio respecto a la primera entrega de la memoria: «Consultar la caja del día» pasa al empleado (desde
el 17/11/2026), porque es quien cobra y cierra la caja y ya ve el importe de cada venta.

# Diagramas - Horneo

Los diagramas de la memoria (apartados 4 y 8). Están escritos como texto (Mermaid y PlantUML), así que
se pueden editar y su historia queda en Git. GitHub dibuja los de Mermaid directamente; en
[`imagenes/`](imagenes) están todos exportados en PNG para la memoria.

| Diagrama | Archivo | Imagen |
| --- | --- | --- |
| Arquitectura general | [arquitectura.md](arquitectura.md) | [PNG](imagenes/arquitectura.png) |
| Casos de uso | [casos-de-uso.md](casos-de-uso.md) ([fuente PlantUML](casos-de-uso.puml)) | [PNG](imagenes/casos-de-uso.png) |
| Diagrama de clases del dominio | [clases.md](clases.md) | [PNG](imagenes/clases.png) |
| Secuencia: registrar una venta | [secuencia-venta.md](secuencia-venta.md) | [PNG](imagenes/secuencia-venta.png) |
| Modelo entidad-relación | [modelo-er.md](modelo-er.md) | [PNG](imagenes/modelo-er.png) |
| Diagrama de Gantt | [gantt.md](gantt.md) | [PNG](imagenes/gantt.png) |

## Volver a generar las imágenes

Con Docker, desde esta carpeta (no hace falta instalar Node ni Java):

```bash
# Un diagrama de Mermaid: primero se saca el bloque a un archivo .mmd
awk '/^```mermaid/{f=1;next} /^```/{f=0} f' clases.md > /tmp/clases.mmd
docker run --rm -v /tmp:/data minlag/mermaid-cli -i /data/clases.mmd -o /data/clases.png -s 3 -b white -t neutral

# El de casos de uso (PlantUML)
docker run --rm -v "$PWD:/data" -w /data plantuml/plantuml -tpng -o imagenes casos-de-uso.puml
```

También se puede copiar un bloque de Mermaid en https://mermaid.live y descargar la imagen.

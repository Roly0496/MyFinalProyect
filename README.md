<p align="center">
  <img src="docs/imagenes/icono.png" alt="Icono de Horneo" width="112">
</p>

<h1 align="center">Horneo</h1>

<p align="center"><strong>Gestión del obrador desde el teléfono</strong></p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin y Jetpack Compose">
  <img src="https://img.shields.io/badge/Spring%20Boot-Java%2021-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot y Java 21">
  <img src="https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white" alt="MySQL 8">
  <img src="https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white" alt="Docker Compose">
</p>

Horneo es una aplicación Android para llevar el almacén, la producción y las ventas de una panadería: qué hay, qué falta, cuánto se ha hecho hoy y cuánto se ha vendido.

Las existencias nunca se escriben a mano. Solo cambian con movimientos (entrada, producción, venta, merma o ajuste), y cada uno guarda su fecha, su cantidad y quién lo hizo. Por eso el almacén y su historial siempre cuadran.

## Capturas

<table>
  <tr>
    <td align="center"><img src="docs/capturas/inicio.png" alt="Inicio" width="230"><br><sub><b>Inicio</b>: avisos, producción y caja del día</sub></td>
    <td align="center"><img src="docs/capturas/almacen.png" alt="Almacén" width="230"><br><sub><b>Almacén</b>: existencias y mínimos</sub></td>
    <td align="center"><img src="docs/capturas/materia-prima.png" alt="Detalle de materia prima" width="230"><br><sub><b>Materia prima</b>: movimientos e historial</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/capturas/produccion.png" alt="Registrar producción" width="230"><br><sub><b>Producción</b>: consumo antes de guardar</sub></td>
    <td align="center"><img src="docs/capturas/nueva-venta.png" alt="Nueva venta" width="230"><br><sub><b>Nueva venta</b>: carrito y total</sub></td>
    <td align="center"><img src="docs/capturas/tique.png" alt="Tique de venta" width="230"><br><sub><b>Tique</b>: detalle de la venta</sub></td>
  </tr>
</table>

## Qué se puede hacer

| Área | Funciones |
| --- | --- |
| **Inicio** | Resumen del día: avisos de materias primas bajo mínimo y productos agotados, producción de hoy y caja. Atajos a «Nueva venta» y «Producir». |
| **Almacén** | Materias primas y productos con sus existencias. Las cantidades grandes se muestran y se escriben en kg o litros. Historial de movimientos de cada artículo, desde el que se abre la producción o el tique que lo originó. |
| **Producción** | Al registrar una hornada se descuentan los ingredientes según la receta. Antes de guardar se ve lo que se va a gastar y, si falta algo, cuánto falta y cuántas unidades se pueden hacer. Cada producción guarda el detalle de lo que consumió. |
| **Ventas** | Carrito con varios productos, total siempre a la vista y tique al cobrar. Lista de ventas del día con la caja y acceso a los tiques anteriores. |
| **Mermas y ajustes** | Las pérdidas se registran con su motivo. Los ajustes tras un recuento son solo del administrador. |
| **Catálogo** *(administrador)* | Crear, editar y desactivar materias primas y productos, editar recetas y volver a activar lo desactivado. No se puede desactivar una materia prima que usa una receta activa. |
| **Usuarios y cuenta** | Cada persona puede cambiar su contraseña. El administrador crea usuarios, cambia su rol, les pone una contraseña nueva y los desactiva o reactiva. |

Hay dos roles. El **administrador** gestiona el catálogo y los usuarios y ve precios de compra, costes y márgenes. El **empleado** hace el trabajo diario: entradas, producciones, ventas y mermas. Los permisos se comprueban siempre en el servidor, y los datos económicos ni siquiera se envían al teléfono del empleado.

La [guía de pantallas](docs/guia-pantallas.md) explica cómo llegar a cada pantalla y qué ve cada rol.

## Cómo está hecho

```mermaid
flowchart LR
    A["App Android<br/>Kotlin · Jetpack Compose"] -- "HTTP · JSON · token JWT" --> B["API REST<br/>Java 21 · Spring Boot"]
    B -- "Spring Data JPA" --> C[("MySQL<br/>esquema con Flyway")]
```

- **Aplicación:** Kotlin y Jetpack Compose con Material 3, arquitectura MVVM, Retrofit y kotlinx.serialization (con un serializador propio para que cantidades y precios no pierdan decimales).
- **Servidor:** Java 21 y Spring Boot, organizado en controladores, servicios y repositorios. Autenticación con JWT y contraseñas cifradas con BCrypt. Antes de cambiar unas existencias se bloquea su fila, para que dos ventas simultáneas no vendan la misma última unidad.
- **Base de datos:** MySQL. El esquema lo crea Flyway a partir de migraciones SQL versionadas; Hibernate solo comprueba que coincide.
- **Despliegue:** Docker y Docker Compose.
- **Pruebas:** JUnit en el servidor y en la aplicación, y Postman para probar la API a mano.

La API tiene 46 operaciones repartidas en siete recursos: `login`, `materias-primas`, `productos`, `movimientos`, `producciones`, `ventas` y `usuarios`, todos bajo `/api`.

## Estructura del repositorio

| Ruta | Contenido |
| --- | --- |
| `android/` | Aplicación Android. |
| `backend/` | API REST, migraciones de la base de datos (`src/main/resources/db/migration`) y `Dockerfile`. |
| `backend/datos-ejemplo.sql` | Catálogo pequeño de prueba. |
| `backend/demo/` | Seis semanas de actividad simulada y el script que la genera. |
| `docs/` | Diario del proyecto, guía de pantallas y modelo entidad-relación. |
| `docker-compose.yml` | Servidor y base de datos en contenedores. |

## Puesta en marcha

Hay dos formas de arrancar el servidor. **Con Docker** es lo más rápido, porque no hace falta instalar Java ni MySQL. **En local** es como se trabaja durante el desarrollo. En los dos casos la API queda en `http://localhost:8080` y la aplicación se conecta igual.

### Opción A: con Docker

Requisitos: Docker Desktop (ábrelo una vez después de instalarlo; hasta entonces el comando `docker compose` no está disponible).

```bash
cp .env.example .env
# Abre .env y escribe las contraseñas
docker compose up -d --build
```

En `.env` van la contraseña de MySQL, la del administrador inicial (8 caracteres o más) y la clave de los tokens (32 caracteres o más; se puede generar con `openssl rand -base64 32`). Ese archivo no se sube al repositorio.

Al arrancar, el servidor espera a que MySQL responda, Flyway crea las tablas y se crea el administrador con los datos de `.env`. Algunos detalles:

- La imagen del servidor se construye en dos etapas: se compila con el JDK y la imagen final solo lleva el JRE y el `.jar`. Se ejecuta con un usuario sin privilegios.
- MySQL no se publica fuera de Docker: solo lo ve el servidor, así que no choca con otro MySQL instalado en el ordenador.
- Los dos contenedores usan la hora de España (`TZ: Europe/Madrid`); si no, las ventas se guardarían en UTC.
- Los datos se guardan en el volumen `datos-mysql` y se conservan al parar (`docker compose down`) y volver a arrancar (`docker compose up -d`). `docker compose down -v` borra también el volumen y, con él, todos los datos.

### Opción B: en local

Requisitos: JDK 21 y MySQL 8.

**1. Base de datos.** Crea la base de datos y el usuario del servidor (cambia la contraseña por la tuya):

```sql
CREATE DATABASE horneo CHARACTER SET utf8mb4;
CREATE USER 'horneo'@'localhost' IDENTIFIED BY 'tu_contraseña';
GRANT ALL PRIVILEGES ON horneo.* TO 'horneo'@'localhost';
```

Las tablas no hay que crearlas: lo hace Flyway la primera vez que arranca el servidor.

**2. Servidor.**

```bash
cd backend
cp secrets.properties.example secrets.properties
# Abre secrets.properties y escribe las contraseñas
./mvnw spring-boot:run
```

`secrets.properties` lleva los mismos datos que el `.env` de Docker y tampoco se sube al repositorio. Si una contraseña tiene ñ, tildes o €, hay que escribir esos caracteres con su código Unicode (por ejemplo, `\u00f1` para la ñ), porque Spring lee el archivo en ISO-8859-1.

### Aplicación Android

Requisitos: Android Studio y un emulador con Android 8.0 (API 26) o superior.

Abre la carpeta `android/` en Android Studio y ejecuta la aplicación. Busca el servidor en `http://10.0.2.2:8080/`, que es la dirección con la que el emulador ve el ordenador donde corre la API. Entra con el usuario administrador que has definido en `.env` o en `secrets.properties`.

Para usarla en un teléfono real habría que cambiar la dirección en `AppContainer.kt` y permitirla en `res/xml/network_security_config.xml`, porque Android solo admite conexiones sin cifrar hacia `10.0.2.2`.

## Datos de prueba

Hay dos juegos de datos. Los dos se cargan una sola vez, con la base de datos recién creada (todas las tablas vacías salvo `usuario`) y después de arrancar el servidor al menos una vez, para que exista el administrador. Elige uno de los dos.

| Archivo | Qué contiene |
| --- | --- |
| `backend/datos-ejemplo.sql` | Catálogo pequeño: materias primas, productos y recetas, con su inventario inicial. Necesita que el administrador se llame `admin`. |
| `backend/demo/datos-demo.sql` | Seis semanas de actividad realista que terminan el día en que se carga: más de 5.000 ventas, producciones, pedidos y mermas. Añade cuatro empleados (`brais`, `sara`, `iago` y `noa`, esta última desactivada) con la contraseña `horneo2026`. |

En local:

```bash
mysql -u horneo -p horneo < backend/demo/datos-demo.sql
```

Con Docker:

```bash
docker compose exec -T mysql sh -c 'mysql -u horneo -p"$MYSQL_PASSWORD" horneo' < backend/demo/datos-demo.sql
```

`datos-demo.sql` se genera con `python3 backend/demo/generar_datos_demo.py`. La semilla es fija, así que el resultado siempre es el mismo, y las fechas son relativas al día de la carga.

## Pruebas

```bash
# Servidor: 28 pruebas (ciclo principal contra la base de datos y permisos por rol)
cd backend && ./mvnw test

# Aplicación: 105 pruebas unitarias (lectura del JSON, formato de cantidades y reglas de cada pantalla)
cd android && ./gradlew test
```

Las pruebas del servidor necesitan MySQL en marcha y usan la base de datos de desarrollo, pero cada una deshace sus cambios al terminar.

## Documentación

- [Diario de desarrollo](docs/diario.md): decisiones técnicas y problemas resueltos, en orden cronológico.
- [Guía de pantallas](docs/guia-pantallas.md): mapa de navegación y qué puede hacer cada rol en cada pantalla.
- [Diagramas](docs/diagramas/README.md): arquitectura, casos de uso, clases, secuencia de una venta, modelo entidad-relación y Gantt.
- [Diseño](docs/diseno/README.md): maqueta, icono y paleta de colores.

## Autor

Desarrollado por Rolando Raúl Ocaña Parra.

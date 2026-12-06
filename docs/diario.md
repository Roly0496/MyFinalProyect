# Diario del proyecto - Horneo

Registro de lo que se hace cada día, decisiones tomadas y problemas encontrados.
Sirve como base para redactar la memoria.

---

## 06/10/2026

### Organización del proyecto
- Se reinicia el proyecto desde la plantilla de Android Studio para construirlo desde cero.
- Se reorganiza el repositorio en un único repositorio (monorepo) con dos carpetas:
  - `android/` → aplicación móvil (Android Studio)
  - `backend/` → API REST (IntelliJ IDEA)
- Motivo: un solo historial de Git para todo el proyecto, más fácil de entregar y de seguir.

### Reglas del negocio acordadas
1. Unidades fijas: gramos, mililitros y unidades. Se guarda siempre en la unidad base.
2. No se puede producir si falta algún ingrediente.
3. El stock nunca puede ser negativo.
4. Las recetas se pueden modificar; el historial no cambia porque los movimientos guardan lo gastado.
5. Las pérdidas se registran como movimiento de tipo MERMA.
6. Las producciones y ventas no se anulan (se corrige con un AJUSTE). Anular → línea futura.
7. Coste de un producto = suma de (cantidad de cada ingrediente × precio unitario).
8. Una venta puede tener varios productos (cabecera + detalle).

### Decisión: productos ELABORADO y REVENTA
- Idea propia: una panadería también vende productos que no fabrica (zumos, agua, bollería comprada).
- ELABORADO: tiene receta, su stock sube con una PRODUCCIÓN.
- REVENTA: sin receta, su stock sube con una ENTRADA (compra), tiene precio de compra obligatorio.

### Tecnologías elegidas
- Backend: Java 21 + Spring Boot 4.1.1 (proyecto Maven, creado con Spring Initializr).
- Base de datos: MySQL. Se descarta PostgreSQL porque MySQL ya se conoce del ciclo.
- Flyway para crear las tablas con SQL escrito a mano y versionado (migraciones).
- Hibernate en modo `validate`: no crea tablas, solo comprueba que las clases coinciden con ellas.
- No se usa Lombok: se escriben getters y setters a mano para entender todo el código.

### Base de datos
- Se crea la base de datos `horneo` (utf8mb4) y un usuario `horneo` solo con permisos sobre ella
  (principio de mínimo privilegio). No se usa `root` desde la aplicación.
- La contraseña va en `secrets.properties`, que está en `.gitignore` (no se sube a GitHub).
  Se sube una plantilla `secrets.properties.example`.
- Migración V1: 8 tablas (usuario, materia_prima, producto, ingrediente, produccion, venta,
  detalle_venta, movimiento), 12 claves foráneas, 16 CHECK, 5 UNIQUE.
- Prueba: insertar una materia prima con stock negativo → MySQL lo rechaza
  (`Check constraint 'ck_materia_prima_stock_actual' is violated`).

### Entidades JPA
- 8 entidades + 4 enums (Unidad, TipoProducto, Rol, TipoMovimiento) en el paquete `entity`.
- Relaciones `@ManyToOne` con carga LAZY, en una sola dirección.
- Produccion, Venta y DetalleVenta sin setters: el historial no se modifica.
- Movimiento se crea con métodos de fábrica (`deMateriaPrima` / `deProducto`) para que no pueda
  tener a la vez materia prima y producto.

### Problemas encontrados
- `git push` desde la terminal fallaba (no pedía usuario/contraseña).
  → Solución: instalar GitHub CLI (`gh auth login` + `gh auth setup-git`).
- Aviso de Flyway: MySQL 26.7 más nuevo que la versión verificada (9.4). No afecta.

---

## 07/10/2026

### Documentación
- Se crea la carpeta `docs/` con este diario y los diagramas.
- Diagrama E/R generado a partir del script `V1__crear_tablas.sql` (`docs/diagramas/modelo-er.md`).

### Repositorios (Spring Data JPA)
- 8 repositorios en el paquete `repository`, uno por entidad. Son interfaces que extienden
  `JpaRepository`: Spring genera la implementación al arrancar.
- Consultas derivadas del nombre del método (*query methods*): `findByNombre`,
  `existsByNombre`, `findByActivoTrueOrderByNombreAsc`, `findByFechaBetween...`, etc.
- `Optional` en las búsquedas que pueden no encontrar nada, para tratar ese caso de forma explícita.
- `@EntityGraph` en las consultas que siempre necesitan una relación (receta con sus materias
  primas, historial con su usuario): se cargan en una sola consulta con `JOIN` y se evita el
  problema N+1 (una consulta extra por cada fila).
- Historiales limitados a los 100 registros más recientes (`Top100`). La paginación queda como
  posible mejora.
- Orden por fecha y, en caso de empate, por id (`OrderByFechaDescIdDesc`): una producción genera
  varios movimientos con la misma fecha y así el orden es siempre el mismo.
- Comprobación: el test de arranque de Spring valida que todos los nombres de método son correctos.

### Servicios
- Paquete `exception` con dos excepciones propias (heredan de `RuntimeException`):
  - `RecursoNoEncontradoException` → el recurso pedido no existe (futuro error 404).
  - `ReglaNegocioException` → la operación no está permitida (nombre repetido, tipo incorrecto...).
- Inyección de dependencias por constructor, sin `@Autowired` en atributos.
- `@Transactional(readOnly = true)` en la clase y `@Transactional` solo en los métodos que modifican
  datos. Si se lanza una `RuntimeException`, se deshacen todos los cambios (*rollback*).
- *Dirty checking*: al modificar una entidad dentro de una transacción no hace falta llamar a
  `save()`; Hibernate detecta el cambio y hace el `UPDATE` al terminar.
- `MateriaPrimaService`: listar, obtener, crear, actualizar y desactivar.
  - El nombre se limpia con `trim()` y no se puede repetir. Al actualizar se ignora la propia
    materia prima, porque MySQL compara sin distinguir mayúsculas ("harina" = "Harina").
  - La unidad no se puede cambiar: dejaría sin sentido el historial y las recetas.
  - El stock no se edita a mano: empieza en 0 y solo cambia con movimientos.
  - Borrado lógico (`activo = false`): los movimientos antiguos siguen apuntando a ella.
- `ProductoService`:
  - REVENTA necesita precio de compra; ELABORADO no puede tenerlo (su coste sale de la receta).
    La primera regla también está en MySQL (`CHECK`); la segunda solo en Java.
  - El tipo de producto no se puede cambiar una vez creado.
  - Recetas: ver, añadir ingrediente, cambiar cantidad y quitar ingrediente. Solo productos
    ELABORADO, sin materias primas desactivadas ni repetidas.
  - Se comprueba que el ingrediente pertenece al producto indicado: no se confía en los ids
    que llegan desde fuera.
  - Coste = Σ cantidad × precio unitario, con `BigDecimal` (no `double`, por los errores de
    redondeo) y redondeo a 2 decimales (`HALF_UP`) solo al final.
- `MovimientoService`: único punto donde cambia el stock.
  - Método `aplicar(Movimiento)`: valida el signo según el tipo, comprueba que el stock no queda
    negativo, cambia el stock y guarda el movimiento. Producción, ventas, entradas, mermas y
    ajustes pasan siempre por él, así ninguna operación puede saltarse estas reglas.
  - Signo según el tipo (igual que el `CHECK` de MySQL): ENTRADA siempre suma, VENTA y MERMA
    siempre restan, PRODUCCION y AJUSTE pueden sumar o restar pero nunca valer 0.
  - Bloqueo pesimista: antes de cambiar el stock se relee la fila con
    `entityManager.refresh(..., PESSIMISTIC_WRITE)` (`SELECT ... FOR UPDATE`). Evita que dos
    operaciones simultáneas (por ejemplo, dos ventas del último croissant) dejen el stock mal
    (*lost update*). Se descarta poner `@Lock` en el repositorio: si la entidad ya estaba cargada
    en memoria, Hibernate no vuelve a leer el stock. Se prefiere al bloqueo optimista (`@Version`)
    porque es mejor esperar unos milisegundos que obligar a repetir la venta.
  - Entradas: de materias primas o de productos de REVENTA (los ELABORADO suben con producción).
  - Mermas: el usuario indica la cantidad en positivo y el servicio le cambia el signo. Motivo
    obligatorio.
  - Ajustes tras un recuento: el usuario indica el stock real y el servicio calcula la diferencia
    (se guarda la diferencia, no el valor final). La diferencia se calcula después de bloquear la
    fila. Motivo obligatorio.
  - Por ahora los métodos reciben el `Usuario`; cuando exista el login lo obtendrá el controlador.
  - Pendiente: en producción y en ventas, bloquear las filas siempre en el mismo orden (por id)
    para evitar interbloqueos (*deadlocks*).
- Validaciones de formato (nombres vacíos, números negativos) pendientes para los controladores
  (`@NotBlank`, `@PositiveOrZero`). MySQL mantiene los `CHECK` como última barrera.

### Problemas encontrados
- `git add .` ejecutado desde la carpeta `android/` solo añadía esa carpeta (y un archivo de
  configuración de Android Studio que no tocaba).
  → Solución: `git restore --staged` para quitarlo y `git add ../backend/` para añadir los cambios
  correctos. Revisar siempre con `git status` antes de hacer commit.

---

## 10/10/2026

### Servicios
- `ProduccionService`: registrar una producción y consultar las producciones (las 100 últimas o
  las de un día concreto).
  - Comprobaciones previas: cantidad mayor que 0, producto activo, de tipo ELABORADO y con receta.
    La cantidad se comprueba en el propio servicio: con una cantidad negativa las materias primas
    subirían y el producto bajaría, y la regla del signo no lo detectaría.
  - Se guarda primero la producción, porque cada movimiento debe apuntar a ella.
  - La receta es para 1 unidad: por cada ingrediente se resta cantidad × unidades producidas.
    Después se suma el producto.
  - Los ingredientes se ordenan por el id de su materia prima antes de bloquearlos, y el producto
    se bloquea el último. Así dos producciones nunca se bloquean en orden cruzado (*deadlock*).
  - Todo en una sola transacción: si falta stock de cualquier ingrediente, se deshace la
    producción entera. Tras un *rollback* el `AUTO_INCREMENT` no retrocede (quedan huecos en la
    numeración, es normal).
- `VentaService`: registrar una venta con varias líneas, consultar ventas, ver las líneas de una
  venta y calcular la caja del día.
  - Cada línea se recibe como un `record` (`Linea(productoId, cantidad)`): una clase inmutable
    solo para llevar datos. No se usan `record` en las entidades porque JPA necesita modificarlas.
  - Se valida que haya al menos una línea, que todas indiquen producto, que las cantidades sean
    mayores que 0 y que no se repita un producto (se detecta con un `Set`).
  - Las líneas se ordenan por id de producto antes de bloquear (mismo motivo que en producción).
  - El total se calcula antes de crear la venta, porque la entidad `Venta` no se puede modificar.
  - Cada línea guarda una copia del precio de venta: si el precio cambia después, los tickets
    antiguos conservan el precio al que se vendió.
  - Si falta stock de un producto, se deshace la venta completa (no se vende "medio ticket").
- `UsuarioService`: listar, crear, actualizar, cambiar contraseña, activar, desactivar y login.
  - Contraseñas con BCrypt mediante la librería `spring-security-crypto`. Se descarta Spring
    Security completo por ahora: es más complejo y el MVP solo necesita un login sencillo.
    Pasar a Spring Security con JWT queda como posible mejora.
  - BCrypt es un *hash* irreversible, con sal (la misma contraseña da resultados distintos) y
    lento a propósito para dificultar los ataques de fuerza bruta. En el login no se descifra
    nada: se vuelve a calcular el *hash* y se compara (`matches`).
  - Clase `SeguridadConfig` con `@Configuration` y `@Bean` para que Spring gestione el
    `PasswordEncoder` (una clase de librería a la que no se le pueden poner anotaciones).
  - Nueva excepción `CredencialesIncorrectasException` (futuro error 401). Usuario inexistente,
    desactivado o contraseña incorrecta dan el mismo mensaje, para no revelar qué usuarios existen.
  - Contraseña de al menos 8 caracteres. El nombre de usuario no se puede cambiar.
  - Siempre debe quedar al menos un administrador activo: no se puede desactivar ni pasar a
    EMPLEADO al último.

### Administrador inicial
- Problema: para crear usuarios hay que ser administrador, pero al principio la tabla `usuario`
  está vacía.
- Se descarta una migración Flyway `V2` con el administrador: su contraseña inicial quedaría en
  el repositorio.
- Se elige una clase `AdminInicial` que implementa `ApplicationRunner` (se ejecuta una vez al
  arrancar). Si no hay ningún administrador activo, crea uno con el usuario y la contraseña de
  `horneo.admin.username` y `horneo.admin.password`, que están en `secrets.properties` (fuera de
  Git, como la contraseña de MySQL).
  - Si ya hay administrador, no hace nada. Si falta la contraseña, muestra un aviso en el log y la
    aplicación sigue arrancando.
  - Reutiliza `UsuarioService.crear`, así se aplican las mismas reglas (longitud mínima, BCrypt).
  - Las propiedades se leen con `@Value`. Los mensajes se escriben con un *logger* (SLF4J) en vez
    de `System.out.println`.
- Comprobación: el primer arranque crea el usuario `admin`; el segundo no crea ninguno más.

### Pruebas de integración
- Clase `CicloPrincipalTest` con 8 pruebas que usan los servicios reales contra MySQL:
  entradas, producción, producción sin stock, coste de la receta, venta con varias líneas, venta
  sin stock, ajuste por recuento y login.
- `@SpringBootTest` arranca la aplicación completa. `@Transactional` en la clase de prueba deshace
  todos los cambios al terminar cada prueba: la base de datos queda como estaba (comprobado con
  una consulta: 0 registros de prueba). Los nombres de prueba empiezan por `TEST`.
- `@BeforeEach` prepara el mismo escenario antes de cada prueba (empleado, harina, mantequilla y
  croissant con receta), para que las pruebas no dependan unas de otras.
- Comprobaciones con AssertJ (`assertThat`, `assertThatThrownBy`). Los `BigDecimal` se comparan
  con `isEqualByComparingTo`, porque `equals` considera distintos `7.6` y `7.60`.
- Limitación: al ir cada prueba en una sola transacción, no se puede comprobar el *rollback* real
  de una producción fallida. Para ello haría falta una base de datos solo para pruebas
  (posible mejora: Testcontainers con Docker).

### Controladores REST (primer controlador)
- Paquete `dto` con `record` para los datos que entran y salen de la API. No se devuelven las
  entidades: se controla qué campos salen (nunca el *hash* de la contraseña), se evitan errores
  con las relaciones LAZY fuera de la transacción y la API no depende de la base de datos.
- DTOs de entrada con validación (`@NotBlank`, `@NotNull`, `@Size`, `@PositiveOrZero`) y `@Valid`
  en el controlador. Tres capas de validación: DTO (formato), servicio (reglas de negocio) y
  MySQL (`CHECK` y `UNIQUE` como última barrera).
- Un DTO para crear y otro para actualizar: el de actualizar no tiene `unidad`, porque no se
  puede cambiar.
- DTO de salida con un método de fábrica `de(...)` y un campo calculado `bajoMinimo` (stock por
  debajo del mínimo) para que la app no tenga que calcularlo.
- `MateriaPrimaController` en `/api/materias-primas` siguiendo el estilo REST: `GET` listar y ver,
  `POST` crear (201), `PUT` actualizar, `DELETE` desactivar (204, borrado lógico).
- `GestorErrores` (`@RestControllerAdvice`): convierte las excepciones en respuestas con el
  formato estándar `ProblemDetail` (RFC 9457). 404 no encontrado, 409 regla de negocio,
  401 no autenticado, 403 sin permiso, 400 datos no válidos (con el error de cada campo).
  Los errores de MySQL dan un mensaje genérico para no mostrar detalles internos.
- Comprobado con peticiones HTTP reales (`curl`) que no guardan datos.

### Autenticación con JWT
- Se descartan: enviar el id del usuario en una cabecera (cualquiera podría suplantar a otro),
  sesiones guardadas en el servidor y Spring Security completo (demasiado complejo para el MVP).
- Se elige JWT con la librería jjwt 0.13.0: estándar en apps móviles y tecnología no vista en el
  ciclo.
- Un JWT tiene cabecera, contenido y firma. El contenido (id, rol, fecha de creación y de
  caducidad) se puede leer pero no modificar: la firma se calcula con una clave secreta que solo
  conoce el backend. No hace falta guardar sesiones.
- `TokenService` genera y comprueba los tokens. La clave (`horneo.jwt.secreto`, mínimo 32
  caracteres) está en `secrets.properties` y no tiene valor por defecto: sin ella la aplicación
  no arranca. Los tokens duran 12 horas.
- `POST /api/login` devuelve el token, el id, el nombre y el rol (para que la app muestre u oculte
  opciones).
- `AutenticacionInterceptor` (`HandlerInterceptor`) se ejecuta antes de cada petición a `/api/**`
  salvo el login: lee la cabecera `Authorization: Bearer ...`, comprueba el token, carga el
  usuario de la base de datos y lo deja en la petición para los controladores.
  - En cada petición se comprueba que el usuario sigue activo: un usuario desactivado pierde el
    acceso al momento aunque su token no haya caducado.
  - El rol se toma de la base de datos, no del token: si se le quita el rol de administrador a
    alguien, lo nota al instante.
- Anotación propia `@SoloAdmin` (`@Target(METHOD)`, `@Retention(RUNTIME)`) que se pone en los
  métodos de los controladores. El interceptor la lee con reflexión (`hasMethodAnnotation`) y
  responde 403 si el usuario no es administrador.
  - Diseño "permitido por defecto": lo que no lleva `@SoloAdmin` está abierto a cualquier usuario
    conectado. Riesgo: olvidar la anotación. Se cubrirá con pruebas que comprueben el 403.
- 401 = no se sabe quién eres (sin token, token falso o caducado). 403 = se sabe quién eres pero
  no tienes permiso.
- Permisos de materias primas: el empleado solo puede consultarlas.
- Comprobado con 10 casos (sin token, firma falsa, token caducado, usuario inexistente, empleado,
  administrador...). Para las pruebas se fabricaron tokens firmados con la clave, lo que demuestra
  que la clave debe mantenerse secreta.

### Problemas encontrados
- Las pruebas detectaron un error en `MovimientoService`: dos entradas seguidas de 1000 g y 500 g
  daban un stock de 500 en vez de 1500.
  - Causa: con el *dirty checking*, el primer cambio de stock solo estaba en memoria. El
    `refresh` del bloqueo pesimista volvía a leer la fila de MySQL (todavía con el valor antiguo)
    y descartaba ese cambio.
  - En la aplicación real no llegaba a ocurrir (cada operación es su propia transacción y no se
    repiten filas), pero era un error escondido que podía aparecer con cualquier cambio futuro.
  - Solución: método `bloquearYReleer`, que hace `flush()` (escribe en MySQL los cambios
    pendientes, sin confirmarlos) antes del `refresh` con bloqueo. Se usa en los 4 sitios donde
    se bloquea una fila.
  - Commits separados: primero la corrección (`fix:`) y después las pruebas (`test:`).
- El login del administrador fallaba (401) con la contraseña correcta.
  - Causa: la contraseña tenía un carácter especial (ñ, tilde...). El archivo se guarda en UTF-8,
    pero Spring Boot lee los `.properties` en ISO-8859-1, así que el carácter se leyó mal
    (por ejemplo, `ñ` → `Ã±`) y se guardó el *hash* de esa versión estropeada.
  - Solución: escribir ese carácter con su código Unicode (`ñ` = `\u00f1`) en
    `secrets.properties`, borrar el administrador (no tenía movimientos) y dejar que
    `AdminInicial` lo vuelva a crear. Se añade un aviso en `secrets.properties.example`.

### Resto de controladores (productos, movimientos, producción y ventas)
- Permisos acordados con el criterio de "el empleado hace el trabajo diario, el administrador
  gestiona y ve la información del negocio":

  | Operación | ADMIN | EMPLEADO |
  |---|---|---|
  | Ver materias primas, productos, recetas e historiales | Sí | Sí |
  | Crear, editar o desactivar materias primas y productos; editar recetas | Sí | No |
  | Ver el coste de un producto | Sí | No |
  | Registrar entradas y mermas | Sí | Sí |
  | Ajustar el stock tras un recuento | Sí | No |
  | Producir, vender, ver producciones y tickets | Sí | Sí |
  | Caja del día | Sí | No (abierta al empleado el 17/11/2026) |

  - El empleado puede registrar entradas y mermas porque cada movimiento guarda quién lo hizo y
    no se puede borrar. Los ajustes quedan para el administrador: mal usados podrían ocultar
    pérdidas.
- `ProductoController`: filtro opcional por tipo (`?tipo=ELABORADO`, `@RequestParam`), rutas
  anidadas para la receta (`/api/productos/{id}/receta/{ingredienteId}`) y el coste en una ruta
  aparte (`/api/productos/{id}/coste`) para poder protegerlo con `@SoloAdmin`.
- `MovimientoController`: primer controlador que recibe el usuario del token
  (`@RequestAttribute`). El usuario nunca se envía en el cuerpo de la petición, así nadie puede
  registrar movimientos en nombre de otro. Historiales en `/api/materias-primas/{id}/movimientos`
  y `/api/productos/{id}/movimientos`.
- `ProduccionController` y `VentaController`: filtro por día (`?fecha=2026-10-10`, formato
  ISO 8601 con `@DateTimeFormat`). La venta recibe una lista de líneas validada elemento a
  elemento (`List<@Valid LineaVentaPeticion>`) y devuelve el ticket completo (cabecera, líneas y
  subtotales). La caja del día devuelve el número de ventas y el total.
- Los DTOs de la API se convierten a los tipos del servicio (`VentaService.Linea`): el servicio no
  depende de cómo llegan los datos por HTTP.
- `GestorErrores` también responde 400 con mensaje cuando un parámetro de la URL no es válido
  (una fecha mal escrita, un tipo de producto que no existe).
- Problema evitado varias veces: los DTOs leen datos de relaciones LAZY (nombre de la materia
  prima, del producto, del usuario) después de cerrarse la transacción
  (`open-in-view=false`). Se añadieron búsquedas con `@EntityGraph`
  (`findConMateriaPrimaById`, `findConDetalleById`, `findConUsuarioById`) para traer esos datos
  en la misma consulta.
- Pruebas con la aplicación arrancada y peticiones HTTP reales (13 a 16 casos por controlador),
  usando datos temporales que se borran al terminar.
  - Se comprobó el *rollback* real: una venta de 1 croissant y 4 zumos (solo quedaban 3) falló
    por el zumo, y el stock del croissant, que ya se había restado, volvió a su valor. No se vende
    "medio ticket". Esto cubre la limitación de las pruebas de integración.

### Repositorio
- `git add ../` desde la carpeta `android/` añadió archivos de configuración de Android Studio
  (entre ellos `workspace.xml`, que es personal). Se quitaron con `git restore --staged` y se
  añadieron al `.gitignore`: `/.idea/` y `/.gradle/` en la raíz y `/.idea/inspectionProfiles` en
  `android/`. La `/` inicial hace que la regla solo afecte a esa carpeta, para no ignorar los
  archivos de `android/.idea/` que sí se suben.

---

## 11/10/2026

### API de usuarios
- `UsuarioController`: todas las operaciones son solo para el administrador (listar, crear,
  cambiar nombre o rol, poner contraseña nueva, desactivar y reactivar), salvo dos que puede usar
  cualquier usuario:
  - `GET /api/usuarios/yo`: ver mis datos.
  - `PUT /api/usuarios/yo/password`: cambiar mi contraseña. Exige la contraseña actual, para que
    nadie pueda cambiarla si se deja la sesión abierta.
- Las rutas `/yo` no llevan id: el usuario sale del token. Cuando una ruta fija (`/yo`) y una con
  variable (`/{id}`) coinciden, Spring elige la fija.
- Si la contraseña actual es incorrecta se responde 409 y no 401: la app interpretará el 401 como
  sesión caducada y cerraría la sesión por un simple error al escribir.
- Contraseñas entre 8 y 72 caracteres: BCrypt solo usa los primeros 72 bytes.
- La respuesta nunca incluye el *hash* de la contraseña.

### Pruebas de los controladores (MockMvc)
- `UsuarioControllerTest` con MockMvc: simula peticiones HTTP sin arrancar un servidor, pasando
  por el interceptor, la validación, el controlador y el gestor de errores. Los tokens se generan
  con `TokenService`.
- Comprueba que un empleado recibe 403 en las 7 operaciones de administración de usuarios
  (incluidos intentos de ascenderse a administrador o cambiar la contraseña de otro), que sin
  token se recibe 401, que `/yo` no devuelve el *hash* y que cambiar la contraseña exige la actual.
- Para comprobar que la prueba sirve, se quitó a propósito un `@SoloAdmin`: la prueba falló
  ("expected 403 but was 201"). Después se volvió a poner. Así se cubre el riesgo del diseño
  "permitido por defecto".
- Total: 14 pruebas automáticas, todas correctas.

### App Android: decisiones
- Paquete `com.horneo.app` (el de la plantilla era genérico).
- Arquitectura MVVM: pantallas en Jetpack Compose, un `ViewModel` por pantalla que guarda el
  estado, y repositorios que hablan con la API. Las pantallas no saben nada de HTTP.
- Conexión con la API: Retrofit + OkHttp, y kotlinx.serialization para convertir el JSON.
- Inyección de dependencias manual con una clase `AppContainer` (sin Hilt): para una app de este
  tamaño es suficiente y se entiende mejor qué objeto se crea y dónde.
- El token JWT se guarda con DataStore, para que la sesión siga abierta al cerrar la app.
- Navegación con Navigation Compose.
- Solo funciona con conexión (sin base de datos local). Trabajar sin conexión con Room queda como
  línea futura.
- Durante el desarrollo el backend está en el propio ordenador. Desde el emulador se llega a él con
  la dirección `10.0.2.2:8080`.
- Antes de hacer más pantallas hay que hacer una maqueta de diseño (colores, fuente, logo,
  accesibilidad), como pide la rúbrica.

### App Android: primeros pasos
- Paso 1: cambio del paquete de la plantilla a `com.horneo.app`.
- Paso 2: dependencias en el catálogo de versiones (`libs.versions.toml`): Retrofit, OkHttp,
  kotlinx.serialization, DataStore, Navigation Compose y Lifecycle. También:
  - Permiso `INTERNET`.
  - `network_security_config.xml`: Android solo permite HTTPS por defecto. Se permite HTTP
    únicamente hacia `10.0.2.2`, no hacia cualquier dirección.
- Paso 3: capa de datos del login.
  - `data/remote`: DTOs del login, interfaz `HorneoApi` (Retrofit), `ErroresApi` (saca el mensaje
    del `ProblemDetail` que devuelve el backend para mostrarlo al usuario) y un interceptor que
    añade la cabecera `Authorization: Bearer <token>` a cada petición.
  - `data/local/SesionStore`: guarda en DataStore el token, el id, el nombre y el rol.
  - `data/repository/AuthRepository`: login y cierre de sesión. Devuelve `Result`, así quien lo
    usa tiene que tratar el caso de error.
  - `AppContainer` y `HorneoApplication`: crean estos objetos una sola vez para toda la app.
- Se probó con una prueba temporal contra el backend arrancado: login correcto, contraseña
  incorrecta (401 con su mensaje), error de validación y servidor apagado. Todos muestran un
  mensaje claro.
- Los modelos (DTOs) existen en los dos lados (Java y Kotlin) porque lo que se comparte es el
  contrato JSON, no el código. Así cada parte puede cambiar por dentro sin romper la otra. Línea
  futura: generar los modelos automáticamente con OpenAPI.

### Estado
- Backend terminado: 6 controladores, login con JWT, permisos por rol, gestión de errores y
  14 pruebas.
- App Android: arquitectura decidida y capa de datos del login hecha.

### Pendiente
- Pantallas de login e inicio.
- Posible mejora: base de datos de pruebas con Testcontainers (Docker).

---

## 14/10/2026

### Pantallas de login e inicio
- `LoginViewModel`: guarda el estado de la pantalla en un `StateFlow<LoginUiState>` (usuario,
  contraseña, cargando, error). El botón solo se activa si los dos campos tienen texto y no hay
  una petición en curso. El error se borra en cuanto el usuario vuelve a escribir.
- `LoginScreen`: solo dibuja el estado y avisa al `ViewModel` de lo que hace el usuario.
- Los `ViewModel` se crean con una `Factory` que toma el repositorio del `AppContainer`.
- `MainActivity` decide qué pantalla mostrar según la sesión guardada en DataStore:
  - Cargando (todavía se está leyendo): indicador de progreso.
  - Sin sesión: pantalla de login.
  - Con sesión: pantalla de inicio.

  Al hacer login no se navega a mano: se guarda la sesión, DataStore avisa del cambio y la pantalla
  cambia sola. Al cerrar sesión pasa lo mismo al revés.
- `InicioScreen` (provisional): saluda al usuario, tiene un botón para comprobar la conexión
  (`GET /api/usuarios/yo`, que confirma que el servidor acepta el token) y otro para cerrar sesión.

### Problemas encontrados
- En el emulador con Android 17 (API 37) todas las peticiones al backend fallaban por tiempo de
  espera agotado (`SocketTimeoutException`), aunque el backend estaba funcionando y respondía con
  `curl`. Causa: desde Android 17 las apps necesitan el permiso `ACCESS_LOCAL_NETWORK` (grupo
  "Dispositivos cercanos") para conectarse a la red local, y `10.0.2.2` cuenta como red local.
  - Solución: el permiso se declara solo en `app/src/debug/AndroidManifest.xml`, que solo se usa en
    la versión de desarrollo. La versión final usará un servidor en Internet y no lo necesita. Se
    comprobó en los manifests generados: la versión de desarrollo lo tiene y la final no.
  - Se concede una vez en el emulador o el móvil: Ajustes > Aplicaciones > Horneo > Permisos >
    Dispositivos cercanos (o con `adb shell pm grant`).

### Pruebas
- Probado en el emulador con un usuario temporal (borrado después):
  - Contraseña incorrecta: aparece el mensaje de error.
  - Login correcto: la petición lleva la cabecera `Bearer` (comprobado en el registro de OkHttp).
  - La sesión sigue abierta después de forzar el cierre de la app.
  - Cerrar sesión vuelve al login.

### Demo de la defensa
- La demo se hará en local: backend, MySQL y emulador en el portátil (o un móvil real por USB con
  `adb reverse`). Como plan B, un vídeo explicado de 2-3 minutos. No hace falta pagar un servidor
  (pendiente de confirmar con el tutor).
- En la memoria se compararán las opciones de despliegue. Está previsto Docker Compose como
  tecnología nueva.

### Pendiente
- Maqueta de diseño (colores, fuente, logo, accesibilidad) antes de seguir con las pantallas.
- Resto de pantallas: materias primas, productos y recetas, movimientos, producción, ventas,
  usuarios.

## 29/10/2026

### Diseño: paleta de colores
- Se compararon tres paletas con los roles de color de Material 3 (`primary`, `onPrimary`,
  `surface`…), en modo claro y oscuro, y se calculó el contraste de cada combinación según WCAG 2.1
  (nivel AA: 4,5:1 para texto normal, 3:1 para texto grande):
  - A. Corteza tostada: marrón y naranja tostado, como la corteza del pan.
  - B. Trigo y oliva: verde oliva y dorado de trigo.
  - C. Frutos rojos: granate de frambuesa y miel.
- Elegida: **A, Corteza tostada**. En una app de inventario los colores tienen significado: el rojo
  indica un problema (stock bajo, error) y el verde, que todo va bien. Con la B, el verde de la marca
  se confundiría con «stock correcto». Con la C, el granate se parecería al rojo de error. El marrón
  anaranjado no choca con ninguno de los dos, así que las alertas destacan.
- Colores principales (claro / oscuro): `primary` #8C4A1A / #FFB68C, `background` #FFF8F5 /
  #1A120D, `error` #BA1A1A / #FFB4AB.
- Pendiente al pasarlo al código: desactivar `dynamicColor` en el tema. Si se deja activado, en
  Android 12 y posteriores la app coge los colores del fondo de pantalla del móvil (Material You) y no
  los de la marca.

### Diseño: tipografía
- Opciones comparadas: Roboto (la del sistema), Nunito en títulos con Roboto en el texto, y Atkinson
  Hyperlegible Next. Se probaron con caracteres que se confunden con facilidad (0 y O, 1, l e I) y
  con la letra del sistema al 100 % y al 130 %.
- Elegida: **Atkinson Hyperlegible Next**, diseñada por el Braille Institute para personas con baja
  visión. La app muestra muchas cantidades y códigos (por ejemplo, «T55», «10 ud», «1.000 g»), y una
  fuente en la que cada carácter se distingue claramente reduce los errores de lectura.
- Los tamaños se definen en `sp` con los roles de `Typography` de Material 3 (`titleLarge` para la
  barra superior, `labelLarge` para los botones…). Los `sp` respetan el tamaño de letra que elige el
  usuario en el sistema.
- La fuente se incluirá dentro de la app (archivos `.ttf` en `res/font`) y no se descargará al
  abrirla, para que funcione sin internet y no dependa de Google Play Services durante la demo.

### Diseño: logo
- El icono de una app Android es un icono adaptativo con dos capas de 108×108 dp: fondo y primer
  plano. El launcher solo enseña los 72 dp centrales y los recorta con su forma (círculo, squircle,
  cuadrado redondeado…). Por eso el dibujo tiene que caber en la zona segura, un círculo de 66 dp en el
  centro. Desde Android 13 hay además una capa monocroma para los iconos temáticos.
- Se compararon tres conceptos (boca del horno, hogaza con greñas y monograma H), con las tres
  formas de launcher, a tamaño real (48, 32 y 20 px) y en monocromo.
- Elegido: **monograma H**. Es la inicial de Horneo, con dos trazos verticales en crema y, como trazo
  horizontal, un pan dorado con tres pequeños cortes. Fondo marrón `primary` de la paleta. Es sobrio,
  como corresponde a una herramienta de trabajo, y el pan lo relaciona con el obrador.
- El mismo dibujo, junto al nombre «Horneo», se usará como logotipo en la pantalla de login.

### Repositorio
- Se ignora `.idea/deviceManager.xml`, un archivo de configuración local de Android Studio.

### Pendiente
- Diseño: boceto de las pantallas principales con la navegación entre ellas.
- Pasar la paleta y la tipografía al tema de la app (`ui/theme`).
- Resto de pantallas: materias primas, productos y recetas, movimientos, producción, ventas,
  usuarios.

## 04/11/2026

### Diseño: navegación
- Barra inferior con las cuatro tareas del día a día: **Inicio**, **Almacén**, **Producción** y
  **Ventas**. El resto de pantallas se abre desde ellas.
- Los movimientos no tienen pestaña propia. Las entradas, mermas y ajustes se registran desde la
  ficha de cada materia prima o producto, que es donde el usuario está mirando el stock.
- Un icono de cuenta en la barra superior lleva a cambiar la contraseña, cerrar sesión y, solo para el
  administrador, la gestión de usuarios.
- Las opciones de administrador (botón de añadir, ajuste, editar, coste, caja (hasta el 17/11/2026), usuarios) se
  **ocultan** al empleado en lugar de mostrarse desactivadas, porque un botón que no se puede pulsar
  confunde. La API sigue rechazando esas peticiones con 403, así que la seguridad no depende de la app.

### Diseño: bocetos de pantallas
- Se dibujaron nueve pantallas de baja fidelidad con la paleta, la fuente y el logo elegidos, y con
  los mismos campos que devuelve la API:
  1. Login: logotipo, usuario, contraseña con botón para mostrarla, «Entrar».
  2. Inicio: primero las alertas de materias primas bajo mínimo (campo `bajoMinimo`), después la
     producción del día, la caja del día (solo administrador) y atajos a «Nueva venta» y
     «Registrar producción».
  3. Almacén: pestañas «Materias primas» y «Productos», con el stock y la unidad en cada fila.
  4. Detalle de materia prima: stock en grande, botones Entrada / Merma / Ajuste e historial de
     movimientos.
  5. Registrar merma: cantidad en positivo (la app la envía en negativo), unidad fija junto al
     campo, motivo obligatorio y stock que quedará después.
  6. Detalle de producto: precio, stock y receta por unidad. Coste y margen solo para el
     administrador. Un producto de reventa muestra «Entrada» en lugar de receta.
  7. Registrar producción: antes de enviar, la app multiplica la receta por la cantidad, la compara
     con el stock y avisa de lo que falta (por ejemplo, «produce como máximo 34 ud»). El backend lo
     vuelve a comprobar, porque es quien tiene el stock real.
  8. Nueva venta: lista de productos con botones + y − grandes, pensada para el mostrador, y el
     total siempre visible.
  9. Ticket: confirmación con el detalle que devuelve `POST /api/ventas`.
- Las listas de producción y ventas y los formularios de alta y edición siguen los mismos patrones
  y no se dibujaron aparte.
- Criterios de accesibilidad aplicados en los bocetos:
  - Los avisos llevan texto además de color («Bajo mínimo», cantidades con signo + y −), para que
    se entiendan aunque no se distinga el color.
  - Los errores aparecen debajo de cada campo y dicen cómo arreglarlos.
  - Los botones del mostrador son grandes.
  - Los bocetos se probaron también con la letra del sistema al 130 %.

### Tema de la app: colores
- Un `ColorScheme` de Material 3 tiene 47 roles de color (`surfaceContainer`, `outlineVariant`,
  `inverseSurface`…), no solo los que se usaron en los bocetos. En lugar de inventarlos, se generaron
  con el algoritmo oficial de Material 3 (el mismo que usa la web Material Theme Builder) a partir del
  color semilla `#8C4A1A`, en la variante por defecto, *Tonal Spot*. Se descartó la variante
  *Fidelity* porque cambiaba el terciario a azul y ya no era la paleta elegida.
- El algoritmo ajusta el `primary` a `#8B4F26`, prácticamente igual al color semilla.
- `Color.kt` contiene los 47 roles en claro y oscuro, con los nombres que exporta Theme Builder
  (`primaryLight`, `primaryDark`…). `Theme.kt` los asigna todos en `lightColorScheme` y
  `darkColorScheme`. Si se deja uno sin asignar, Compose usa el morado por defecto.
- Se quitó el color dinámico (`dynamicColor`), así que la app mantiene siempre los colores de la
  marca.
- Se comprobó el contraste de 20 combinaciones de texto y fondo con los colores generados, y todas
  cumplen WCAG AA. La más justa es `onPrimary` sobre `primary` en modo claro, con 6,47:1.
- Verificado en el emulador, en modo claro y oscuro, con la pantalla de login.

### Tema de la app: tipografía
- Atkinson Hyperlegible Next solo se publica como fuente variable: un único archivo con un eje de
  grosor de 200 a 800. Compose solo aplica el grosor de una fuente variable desde Android 8 (API 26), y
  la app admite desde Android 7 (`minSdk` 24). Por eso se generaron con `fontTools` tres archivos
  estáticos (Regular 400, Medium 500, Bold 700) en `res/font`, de unos 48 KB cada uno.
- La licencia es SIL OFL 1.1, que permite incluir la fuente en la app y generar versiones derivadas,
  porque no tiene «nombre reservado». Una copia de la licencia va dentro de la app, en
  `assets/licencias`.
- Se comprobó con `fontTools` que la fuente incluye todos los caracteres del español (ñ, tildes, ¿,
  ¡, €). Por defecto sus cifras son proporcionales (el «1» es más estrecho que el «0»), pero tiene la
  característica `tnum` (cifras de ancho fijo). Se activa en todos los estilos para que las cantidades
  queden alineadas en columnas.
- `Type.kt` mantiene los tamaños de Material 3 (en `sp`) y solo cambia la fuente de los 15 estilos,
  con una función de extensión `conAtkinson()`.
- Verificado en el emulador: el login ya usa la fuente nueva.

### Icono de la app
- El robot verde de la plantilla se sustituyó por el monograma H, en dos formatos:
  - Icono adaptativo (Android 8 y posteriores): tres *vector drawables* de 108×108 dp en
    `res/drawable` (`ic_launcher_background`, `ic_launcher_foreground` e `ic_launcher_monochrome`),
    referenciados desde `mipmap-anydpi-v26/ic_launcher.xml` e `ic_launcher_round.xml`. Al ser
    vectores, se ven nítidos en cualquier pantalla.
  - Imágenes `.webp` en `mipmap-mdpi` … `mipmap-xxxhdpi` (de 48 a 192 px), para Android 7, que no
    tiene iconos adaptativos y que la app admite (`minSdk` 24). Se generaron con un script en Python
    (Pillow) con la misma geometría que los vectores.
- Los colores son los del tema: fondo `primary` (#8B4F26), H en `primaryContainer` (#FFDBC8) y pan en
  `inversePrimary` (#FFB68A).
- Los tres cortes del pan se dibujan como huecos (`fillType="evenOdd"`), no como líneas encima. Así
  funcionan igual en la capa de color, donde por el hueco se ve el fondo, y en la monocroma, donde el
  sistema solo usa la forma. Si fueran líneas de color, en monocromo desaparecerían.
- La plantilla usaba el primer plano también como capa monocroma. Ahora tiene su propia capa.
- Verificado en el emulador (ficha de la app en Ajustes, recorte circular). La capa monocroma no
  se pudo comprobar porque el emulador sin ventana no permite activar los iconos temáticos.

### Logotipo en el login
- Nuevo componente reutilizable `LogoHorneo` en el paquete `ui/componentes`. Dibuja el monograma
  con las mismas capas del icono (`ic_launcher_background` e `ic_launcher_foreground`), así el dibujo
  existe en un solo sitio.
- Como las capas miden 108 dp y el launcher solo enseña los 72 dp centrales, el componente dibuja las
  capas a 108/72 de su tamaño (`requiredSize`) y recorta lo que sobra con una forma redondeada
  (`clip`). Así queda igual que el icono del móvil.
- Las imágenes son decorativas (`contentDescription = null`): el logo siempre va junto al nombre
  «Horneo» en texto, y el lector de pantalla ya lee ese texto. Si las imágenes tuvieran descripción,
  lo diría dos veces.
- El login sigue el boceto 01: logo, «Horneo» en negrita y el subtítulo «Gestión del obrador» en
  `onSurfaceVariant`. El logo mantiene sus colores de marca también en modo oscuro.
- Verificado en el emulador en modo claro y oscuro.

### Iconos
- Desde la versión 1.4, Material 3 ya no incluye la librería de iconos (`material-icons-core`),
  así que la app no tenía ningún icono disponible.
- Se descartó `material-icons-extended`: añade miles de iconos que no se usarían, y Google ya no la
  mantiene y recomienda Material Symbols.
- Decisión: iconos sueltos de **Material Symbols** (estilo Outlined, 24 px), descargados del
  repositorio oficial de Google como *vector drawables* y copiados a `res/drawable` con el prefijo
  `ic_`. Solo se incluyen los que se usan. Son los mismos iconos de los bocetos. Licencia Apache 2.0
  (copia en `assets/licencias`).
- Problema encontrado: los XML de Google traen `android:tint="?attr/colorControlNormal"`, un
  atributo de la librería AppCompat, que una app hecha solo con Compose no incluye. La compilación
  falla con «resource attr/colorControlNormal not found». Solución: quitar esa línea de cada icono
  nuevo. En Compose no hace falta, porque el componente `Icon` pinta el icono con el color del tema.

### Mostrar u ocultar la contraseña
- El campo de contraseña del login tiene un botón con un ojo (`trailingIcon`) que alterna entre
  `PasswordVisualTransformation` y `VisualTransformation.None`.
- El estado «se ve / no se ve» se guarda en la propia pantalla con `rememberSaveable`, no en el
  `ViewModel`, porque es solo visual y no afecta a la lógica del login. `rememberSaveable` lo
  conserva al girar la pantalla.
- Accesibilidad: el icono es un botón, así que lleva `contentDescription` con lo que hace
  («Mostrar contraseña» / «Ocultar contraseña»). Es lo contrario que el logo, que es decorativo.
- Verificado en el emulador: el botón se encontró por su nombre accesible en el árbol de
  accesibilidad (`uiautomator`), y al pulsarlo la contraseña se ve y el nombre cambia. Con la
  contraseña visible se aprecia la fuente: `Pan0l1lI` se lee sin confundir el 0 con la O ni el 1 con
  la l o la I.

### Barra de navegación inferior
- Navigation Compose (ya añadida en el paso 2) con **rutas con tipos** (*type-safe*, disponibles
  desde la versión 2.8): cada pantalla es un `@Serializable data object` (`InicioRuta`,
  `AlmacenRuta`, `ProduccionRuta`, `VentasRuta`) en lugar de un texto, así el compilador avisa si
  una ruta está mal escrita. Están en `ui/navegacion/Destinos.kt`, junto con una `enum class Pestana`
  que reúne la ruta, el texto y el icono de cada pestaña.
- `ui/navegacion/PantallaPrincipal.kt`: `Scaffold` con una `NavigationBar` abajo y un `NavHost` en
  el centro, donde se dibuja la pantalla de la pestaña activa.
  - `currentBackStackEntryAsState()` hace que la barra se vuelva a dibujar cuando cambia la
    pantalla, para marcar la pestaña activa. Se comprueba con `hierarchy` para que la pestaña siga
    marcada cuando más adelante se abran pantallas «dentro» de ella (por ejemplo, el detalle de una
    materia prima dentro de Almacén).
  - Al cambiar de pestaña se usa `popUpTo(inicio) { saveState = true }`, `launchSingleTop` y
    `restoreState`. Así no se van apilando pantallas, «Atrás» desde cualquier pestaña vuelve a Inicio y
    cada pestaña recuerda dónde estaba el usuario.
  - Los iconos de las pestañas llevan `contentDescription = null`, porque el texto ya las nombra.
- Inicio usa la `InicioScreen` que ya existía. Almacén, Producción y Ventas muestran de momento
  `PantallaProvisional` («Próximamente»).
- `MainActivity`: con sesión iniciada se muestra `PantallaPrincipal` fuera del `Scaffold` de la
  actividad, porque dos `Scaffold` anidados dejarían dos veces el hueco de las barras del sistema.
- Nuevos iconos de Material Symbols: `ic_home`, `ic_inventory_2`, `ic_bakery_dining` e
  `ic_point_of_sale`.
- Probado en el emulador desde Android Studio, con el backend en marcha y en modo claro y oscuro:
  las cuatro pestañas cambian y se marcan, «Atrás» vuelve a Inicio y «Cerrar sesión» lleva al login.

### Pendiente
- Pantallas de cada pestaña siguiendo los bocetos: Almacén (materias primas y productos), Inicio
  definitivo, Producción y Ventas.
- Menú de cuenta (contraseña, cerrar sesión, usuarios para el administrador).

## 09/11/2026

### Almacén: datos de las materias primas
- Primera pantalla que pide datos reales al backend: `GET /api/materias-primas`. Sigue el mismo
  camino que el login: `HorneoApi` (Retrofit) → `MateriaPrimaRepository` (devuelve un `Result`) →
  `ViewModel` → pantalla. El repositorio se crea una sola vez en `AppContainer`.
- `MateriaPrimaDtos.kt`: el modelo `MateriaPrimaRespuesta` con los mismos campos que el JSON del
  backend, y la `enum class Unidad` (`GRAMO`, `MILILITRO`, `UNIDAD`) con el símbolo que se muestra
  (g, ml, ud).
- **Problema: los decimales.** kotlinx.serialization no sabe leer `BigDecimal`, y leer las
  cantidades como `Double` no es exacto (por ejemplo, 0,1 + 0,2 da 0,30000000000000004). En una
  aplicación que maneja stock y dinero eso no vale, y el backend ya usa `BigDecimal` por la misma
  razón.
- Solución: `data/remote/BigDecimalSerializer`, un serializador propio que lee el número tal y como
  viene escrito en el JSON (el texto `"12500.00"`) y crea el `BigDecimal` directamente, sin pasar
  nunca por `Double`. Al enviar, escribe el número sin comillas, que es lo que espera el backend.
- Pruebas unitarias (`MateriaPrimaDtosTest`, 4 pruebas): lee una materia prima de un JSON de
  ejemplo, conserva los decimales exactos, suma sin errores de redondeo y escribe el número sin
  comillas. Se ejecutan en el ordenador, sin emulador (`./gradlew testDebugUnitTest`).

### Almacén: lista de materias primas
- `AlmacenViewModel` expone el estado de la lista como un `StateFlow` de una `sealed interface`
  con tres casos: `Cargando`, `Error(mensaje)` y `Listo(lista)`. Así la pantalla está obligada a
  tratar los tres, y no puede quedarse en un estado a medias (por ejemplo, «cargando» y con error a
  la vez).
- `AlmacenScreen` sigue el boceto: barra superior «Almacén» y dos pestañas, Materias primas y
  Productos (`PrimaryTabRow`). La pestaña elegida se guarda con `rememberSaveable`, porque es solo
  visual (igual que el botón de la contraseña). Productos sigue siendo provisional.
- Cada estado tiene su pantalla: un indicador circular mientras carga, el mensaje de error con un
  botón **Reintentar**, un texto si la lista está vacía y, si hay datos, una `LazyColumn` (solo
  dibuja las filas que se ven, como el `RecyclerView` de las vistas clásicas).
- Cada fila (`ListItem`) muestra el nombre, el stock mínimo y, a la derecha, el stock actual.
- **Aviso de bajo mínimo:** el backend ya envía el campo `bajoMinimo`, así que la regla está en un
  solo sitio. La app solo lo muestra, con una etiqueta en los colores `errorContainer` /
  `onErrorContainer` del tema. Accesibilidad: la etiqueta lleva el texto «Bajo mínimo» además del
  color, para que se entienda aunque no se distinga el rojo.
- **Formato de las cantidades:** `ui/Formato.kt`, función `formatearCantidad`. Usa el formato
  español (punto para los miles, coma para los decimales) y quita los ceros sobrantes: 12500.00 se
  muestra como «12.500 g» y 0.10 como «0,1 g». Tiene sus pruebas unitarias (`FormatoTest`, 3 pruebas).
- Problema encontrado: la barra superior del Almacén dejaba un hueco de más arriba, porque volvía a
  reservar el espacio de la barra de estado que el `Scaffold` de `PantallaPrincipal` ya había
  reservado. Solución: `consumeWindowInsets(innerPadding)` en el `NavHost`, que avisa a las
  pantallas de dentro de que ese espacio ya está cubierto.

### Datos de ejemplo
- `backend/datos-ejemplo.sql`: datos de una panadería de ejemplo para el desarrollo y para la demo
  de la defensa. No es una migración de Flyway: se ejecuta a mano, una sola vez, con
  `mysql -u horneo -p horneo < datos-ejemplo.sql`.
- Contenido: 8 materias primas (Mantequilla y Huevos por debajo del mínimo, para que se vea el
  aviso), 6 productos (4 elaborados con su receta y 2 de reventa; la Ensaimada con stock 0) y los
  movimientos de «Inventario inicial».
- Se respeta la regla del proyecto de que el stock solo cambia mediante movimientos: cada stock
  inicial tiene su movimiento (`ENTRADA` para materias primas y reventa, `AJUSTE` para elaborados),
  para que el stock y el historial cuadren.
- Todo va dentro de una transacción (`START TRANSACTION` … `COMMIT`): si una sentencia falla, no se
  guarda nada a medias.
- Problema encontrado: la consola de base de datos de IntelliJ necesita la edición Ultimate, que es
  de pago. Se ejecutó desde la terminal con el cliente `mysql`, que además deshace la transacción
  automáticamente si algo falla.
- Problema encontrado: al ejecutar el script, MySQL respondía «contraseña incorrecta». La contraseña
  del usuario `horneo` no está en `application.properties`, sino en `backend/secrets.properties`
  (`spring.datasource.password`), que no se sube a GitHub. Con esa contraseña funcionó.
- Probado en el emulador desde Android Studio: aparecen las 8 materias primas con su stock y su
  unidad, Mantequilla y Huevos con el aviso, y las cantidades con el formato español.

### Almacén: datos de los productos
- Mismo camino que las materias primas: `ProductoDtos.kt` (`enum class TipoProducto` y
  `ProductoRespuesta`), `HorneoApi.productos()` (`GET /api/productos`), `ProductoRepository` y
  su instancia en `AppContainer`.
- Dos diferencias con las materias primas:
  - `precioCompra` es opcional (`BigDecimal?`): los productos elaborados no tienen precio de
    compra, porque su coste sale de la receta. Sin el `?`, la app fallaría al leer un elaborado.
  - `stockActual` es un `Int` y no un `BigDecimal`: los productos se cuentan por unidades enteras
    (en la base de datos es `INT`), mientras que las materias primas llevan decimales.
- Pruebas unitarias (`ProductoDtosTest`, 2 pruebas): un elaborado sin precio de compra y un
  producto de reventa con precio de compra.

### Seguridad: el empleado no recibe costes
- **Problema encontrado:** al revisar qué devolvía el backend para preparar la pantalla de productos,
  se vio que `GET /api/productos` enviaba el `precioCompra` a cualquier usuario, también al empleado.
  En un producto de reventa, el precio de compra es su coste, y se había acordado que el empleado no
  ve costes. Lo mismo pasaba con el `precioUnitario` de las materias primas: con la receta de un
  producto y esos precios, el empleado podía calcular el coste igualmente.
- Se plantearon dos opciones: esconder el dato solo en la pantalla de la app, o que el backend no
  lo enviara. Se eligió la segunda: si solo se esconde en la app, el dato sigue llegando al móvil y
  cualquiera que mire las peticiones (por ejemplo, con un proxy) lo ve. La seguridad tiene que estar
  en el servidor; la app solo decide qué se muestra.
- Solución en el backend:
  - `ProductoRespuesta` y `MateriaPrimaRespuesta` tienen un segundo método de construcción,
    `sinCostes()`, que deja el precio a `null`.
  - En `ProductoController` y `MateriaPrimaController`, los `GET` que usan los dos roles reciben el
    usuario de la petición (`@RequestAttribute`, igual que en movimientos y ventas) y un método
    privado `responder()` elige la respuesta según el rol. Así la regla está en un solo sitio.
    Crear y actualizar no se tocan, porque ya son `@SoloAdmin`.
  - En `MateriaPrimaRespuesta`, las dos versiones usan un método privado `construir()`, para que el
    cálculo de `bajoMinimo` no esté repetido.
- **Problema encontrado:** en la app, `precioUnitario` estaba declarado como no nulo. Con el cambio
  del backend, la app habría fallado al abrir el Almacén con un empleado. Se cambió a `BigDecimal?`
  en el mismo commit que el backend, porque los dos lados forman un mismo contrato.
- Pruebas:
  - Backend: `ProductoControllerTest` y `MateriaPrimaControllerTest` (MockMvc, 2 pruebas cada uno).
    El empleado recibe el precio a `null` (en un elemento y en toda la lista) y sigue recibiendo el
    resto de datos, como el stock y el aviso de bajo mínimo. El administrador sí recibe el precio.
    18 pruebas del backend en total, todas correctas.
  - Se comprobó que las pruebas sirven: al quitar el arreglo de forma temporal, fallan (el empleado
    recibía `"precioCompra":0.95`); al restaurarlo, vuelven a pasar.
  - App: nueva prueba en `MateriaPrimaDtosTest` que lee una respuesta con el precio a `null`.
    11 pruebas unitarias en total, todas correctas.
- Lección: revisar el contrato de la API antes de hacer cada pantalla sirve también para encontrar
  fallos de seguridad que no se vieron al hacer el backend.

### Almacén: lista de productos
- La segunda pestaña del Almacén sigue el boceto 03: debajo del nombre, el tipo y el precio de
  venta («Elaborado · 1,20 €»); a la derecha, el stock en unidades. Si el stock es 0, aparece la
  etiqueta «Agotado», con el mismo estilo que «Bajo mínimo».
- El precio de compra no se muestra en la lista. Según los bocetos, el coste va en el detalle del
  producto y solo para el administrador. Por eso esta pantalla no necesita saber el rol.
- **Decisión de diseño: una sola lógica para las dos listas.** Las dos pestañas tienen los mismos
  estados (cargando, error con «Reintentar», vacía y con datos). En lugar de copiar el código de
  materias primas para productos:
  - El estado pasa a ser genérico, `ListaUiState<T>` (antes `MateriasPrimasUiState`). La `<T>`
    funciona como en `List<T>` de Java: el mismo tipo vale para cualquier lista.
  - El componente `ContenidoLista` dibuja cualquier lista según su estado. Cada pestaña solo le
    pasa cómo se dibuja una fila (`FilaMateriaPrima` o `FilaProducto`).
  - La etiqueta roja pasa a ser `EtiquetaAviso(texto)`, que sirve para los dos avisos.
  - Así, cualquier cambio en cómo se muestran la carga o los errores se hace en un solo sitio.
- El `ViewModel` pide las dos listas al abrir el Almacén, para que al cambiar de pestaña los
  productos ya estén cargados. Cada pestaña tiene su propio «Reintentar».
- Precios: nueva función `formatearPrecio` en `Formato.kt`. Los precios llevan siempre dos
  decimales (1,20 €, 15,00 €), a diferencia de las cantidades, que quitan los ceros sobrantes. Con
  su prueba en `FormatoTest` (12 pruebas unitarias en total, todas correctas).
- Probado en el emulador desde Android Studio: aparecen los 6 productos de los datos de ejemplo,
  con su tipo y su precio, y la Ensaimada con «Agotado».

### Repositorio
- Problema encontrado: un `git add` con varias rutas, pegado en varias líneas, se ejecutó como
  varios comandos. Solo se añadió el primer archivo, y el commit salió con 1 archivo en vez de 5.
  Como ese commit aún no estaba subido, se completó con `git commit --amend --no-edit`.
  Desde entonces se añade cada archivo con su propio `git add` y se revisa `git status` antes de
  cada commit. `--amend` solo se usa con commits que no se han subido a GitHub.
- Mensajes de commit: `feat:` para funcionalidades nuevas, `fix:` para correcciones (los dos
  arreglos de costes) y `build:` para cambios de configuración de la compilación (`minSdk`).

### Detalle de materia prima: plan
- Siguiendo el boceto 04, se hizo en cuatro pasos con un commit cada uno: capa de datos,
  navegación, pantalla de detalle y formularios de movimientos.

### Detalle de materia prima: capa de datos
- `MovimientoDtos.kt`: `enum class TipoMovimiento` (ENTRADA, PRODUCCION, VENTA, MERMA, AJUSTE) y
  `MovimientoRespuesta`. Varios campos son opcionales (`?`): un movimiento es de una materia prima o
  de un producto, el motivo solo existe en mermas y ajustes, y `produccionId` / `ventaId` solo si el
  movimiento viene de una producción o de una venta.
- `HorneoApi`: `GET /api/materias-primas/{id}` y `GET /api/materias-primas/{id}/movimientos`.
  `@Path("id")` sustituye el `{id}` de la URL por el valor del parámetro.
- **Problema encontrado: las fechas y la versión mínima de Android.** Para manejar fechas lo normal
  es `java.time` (`LocalDateTime`), pero solo existe desde Android 8.0 (API 26) y la app tenía
  `minSdk 24` (Android 7.0). En un móvil con Android 7 la app se habría cerrado al mostrar el
  historial. Opciones:
  - A. Subir `minSdk` a 26.
  - B. Activar el *desugaring* de Java, que añade `java.time` a versiones antiguas (más
    configuración y una dependencia más).
  - C. Tratar la fecha como texto (frágil).
- Decisión: **A**. Android 7 tiene casi diez años y prácticamente ningún móvil en uso lo lleva.
  Se hizo en un commit aparte (`build:`).
- `LocalDateTimeSerializer`: misma idea que `BigDecimalSerializer`. El backend envía las fechas
  como texto ISO 8601 (`"2026-11-09T09:39:35.123456"`) y `LocalDateTime` lo lee directamente.
- Pruebas (`MovimientoDtosTest`): una merma con su fecha y su cantidad negativa, y una fecha sin
  fracciones de segundo (Spring Boot no las escribe cuando los segundos son exactos).

### Detalle de materia prima: navegación
- El Almacén pasa a ser un subgrafo de navegación (`AlmacenGrafo`) con la lista, el detalle y el
  formulario. La pestaña apunta al subgrafo, así sigue marcada en cualquiera de esas pantallas.
- Primera ruta con datos: `DetalleMateriaPrimaRuta(id, nombre)`, una `data class` en lugar de un
  `data object`. Lleva el id para pedir los datos y el nombre para que el título se vea al instante.
- `AlmacenScreen` recibe `onMateriaPrimaClick` y no sabe adónde se navega: solo avisa de qué fila se
  ha tocado y decide `PantallaPrincipal`. Así la pantalla no depende de la navegación.
- Accesibilidad: las filas son `clickable` con `onClickLabel = "Ver detalle"` (lo anuncia TalkBack)
  y la flecha de volver lleva `contentDescription = "Volver"`.
- Nuevo icono `ic_arrow_back` (Material Symbols, sin la línea `tint`; se mantiene `autoMirrored`
  para los idiomas que se escriben de derecha a izquierda).
- Probado en el emulador: se abre el detalle, la pestaña Almacén sigue marcada y se vuelve con la
  flecha y con el botón atrás del sistema.

### Detalle de materia prima: pantalla
- `DetalleMateriaPrimaViewModel` recupera el id de la ruta con `SavedStateHandle.toRoute()` y pide la
  materia prima y su historial **a la vez** con `async`, en lugar de uno detrás de otro.
- Tarjeta de stock: stock actual, aviso de bajo mínimo y mínimo. El precio solo aparece si llega
  (solo al administrador, por el arreglo de costes), así que la pantalla no necesita saber el rol.
  Se muestra por kilo, litro o unidad (`formatearPrecioUnitario`): 0,009 €/g se lee mejor como
  9,00 €/kg.
- Historial: tipo del movimiento («Producción #12», «Merma»…), fecha y hora, usuario, motivo y la
  cantidad con signo (`+1.000 g`, `-150 g`) y en color: verde si entra y rojo si sale. Así se lee de
  dos formas, también sin distinguir colores.
- **Color verde añadido:** Material 3 no tiene un color de «éxito». Se añadieron `entradaLight`
  (#1D6B3A) y `entradaDark` (#8BD79C), y `colorScheme.entrada` elige uno según lo oscuro que sea el
  fondo del tema. Contraste comprobado: 6,2:1 en claro y 10,8:1 en oscuro (WCAG AA pide 4,5:1).
- `EtiquetaAviso` se movió a `ui/componentes` para usarla en la lista y en el detalle.
- Toda la pantalla es una sola `LazyColumn` (tarjeta, botones, título e historial se desplazan
  juntos).
- Probado en el emulador con los datos de ejemplo: la tarjeta y el historial se ven bien y las
  fechas reales del backend se leen correctamente.

### Detalle de materia prima: movimientos
- Capa de datos: `MovimientoMateriaPrimaPeticion` (entrada y merma; la cantidad va siempre en
  positivo y en la merma la resta el backend) y `AjusteMateriaPrimaPeticion` (se envía el stock real
  contado y el backend calcula la diferencia). Nuevo `MovimientoRepository` con las tres llamadas
  `POST`. Pruebas que comprueban el JSON exacto que se envía, porque un nombre de campo distinto del
  backend provocaría un error de validación.
- **Decisión de diseño: un solo formulario para los tres movimientos.** Entrada, merma y ajuste
  tienen los mismos campos (cantidad y motivo); cambian los textos, si el motivo es obligatorio y la
  dirección a la que se envía. `TipoFormularioMovimiento` guarda esas diferencias y viaja en la ruta
  (`FormularioMovimientoRuta(id, nombre, tipo)`).
- Las reglas están en `ReglasMovimiento.kt`, en funciones de Kotlin sin Compose ni Android, para
  probarlas con pruebas unitarias rápidas (`ReglasMovimientoTest`, 9 pruebas):
  - Se acepta coma o punto como separador decimal.
  - «1.000» no se guarda como 1: tiene tres decimales y se rechaza («Como mucho dos decimales»), en
    lugar de guardar 1 cuando el usuario quería decir mil.
  - Las mismas reglas que el backend: cantidad mayor que 0, la merma no puede superar el stock, el
    ajuste no puede dejar el mismo stock y el motivo es obligatorio en mermas y ajustes. La app las
    repite para avisar al momento y al lado del campo; quien decide de verdad es el backend.
- Formulario (boceto 05): X para cerrar sin guardar, la unidad fija al lado del número, teclado
  numérico, el error o una ayuda debajo de cada campo, vista previa «Después de guardar» y sitio para
  el teclado (`imePadding`). El `ViewModel` vuelve a pedir la materia prima al abrirse, borra el error
  de un campo al escribir en él, evita enviar dos veces y muestra el mensaje del backend si lo rechaza.
- Botones en el detalle con distinto peso visual: Entrada (relleno, la más habitual), Merma (tonal)
  y Ajuste (con borde). El ajuste no aparece para el empleado; aun así, el backend responde 403 si un
  empleado lo intenta.
- **Problema encontrado: el historial no se actualizaba.** Después de guardar un movimiento, el
  detalle seguía mostrando el stock y el historial de antes, y la lista del Almacén también. Causa:
  cada `ViewModel` pedía los datos una sola vez, en su `init`, y al volver del formulario seguía vivo
  con los datos viejos. El movimiento sí se guardaba: al volver a abrir el detalle aparecía.
- Solución: se quitó la carga del `init` y cada pantalla usa `LifecycleResumeEffect`, que se ejecuta
  cada vez que la pantalla pasa a estar visible y activa (al abrirla y al volver de otra). Si ya hay
  datos, se siguen mostrando mientras llegan los nuevos, para que no parpadee.
- Probado en el emulador: los movimientos se guardan y, al volver, el detalle muestra el stock
  nuevo y el movimiento en el historial sin salir de la pantalla.

### Detalle de producto: decisiones
- Siguiendo el boceto 06, en tres pasos: capa de datos, pantalla de detalle y movimientos.
- Diferencias con las materias primas, vistas en el backend antes de empezar: el stock de los
  productos son unidades enteras (`Integer`), la entrada solo vale para productos de reventa (los
  elaborados suben su stock con una producción) y el coste de un elaborado sale de su receta,
  mientras que el de uno de reventa es su precio de compra.
- Decisión 1: ampliar el formulario de movimientos que ya existía para que sirva también con
  productos, en lugar de hacer otro casi igual.
- Decisión 2: la edición de recetas (el botón «+» del boceto) se deja para más adelante, junto con
  las demás pantallas de gestión del administrador (altas y edición de materias primas y productos).
  Los datos de ejemplo ya traen las recetas, y así se llega antes a Producción y Ventas, que son el
  centro de la app y lo que más se verá en la demo.

### Detalle de producto: capa de datos
- `IngredienteRespuesta` (una línea de la receta, con la unidad de la materia prima para mostrar
  «50 g» sin otra petición) y `CosteRespuesta` (coste de una unidad, solo administrador).
- `MovimientoProductoPeticion` y `AjusteProductoPeticion`: como las de materias primas, pero con
  `Int`. Una prueba comprueba que se envía `12` y no `12.00`, porque el backend espera un `Integer`.
- `HorneoApi`: producto, receta, coste e historial, y las tres llamadas `POST` de movimientos de
  productos.

### Detalle de producto: pantalla
- Las filas de la pestaña Productos se pueden tocar y abren `DetalleProductoRuta(id, nombre)`.
- Tarjeta: tipo, precio de venta y stock (con «Agotado» si es 0). Debajo, solo para el
  administrador, «Coste 0,32 € · margen 0,88 €» (el margen es el precio menos el coste: lo que se
  gana con cada unidad).
- El coste ni siquiera se pide si el usuario es empleado, porque el backend respondería 403. Por eso
  la fábrica de este `ViewModel` recibe un dato: `DetalleProductoViewModel.factory(esAdmin)`.
- Receta por unidad, solo en los elaborados.
- El historial se sacó a `Historial.kt` (una función de extensión de `LazyListScope`) para que lo
  usen los dos detalles sin copiarlo. Lo único que cambia es la unidad: en productos siempre «ud».
- Probado en el emulador: el croissant muestra su coste, su margen y su receta.

### Detalle de producto: movimientos
- `ElementoMovimiento` (MATERIA_PRIMA o PRODUCTO) viaja en la ruta del formulario. El `ViewModel`
  carga el elemento que toque y lo convierte siempre en lo mismo, `StockElemento` (stock y unidad),
  así la pantalla no necesita saber si es una materia prima o un producto.
- Productos: solo unidades enteras («Solo unidades enteras, sin decimales», también para «1.000») y
  teclado solo numérico. Los huevos también se cuentan en «ud», pero son materia prima y sí admiten
  decimales (una receta puede usar 0,1 huevos), así que la regla depende de si es un producto y no de
  la unidad. Hay una prueba para cada caso (11 pruebas de reglas, 34 pruebas unitarias en total).
- `BotonesMovimiento` se sacó a su propio archivo con dos opciones: `mostrarEntrada` (en productos,
  solo los de reventa) y `mostrarAjuste` (solo administrador).
- **Problema encontrado: la receta de los productos de reventa.** Al abrir el zumo de naranja salía
  «Zumo de naranja es de reventa: no tiene receta». Causa: la app pedía siempre la receta, y el
  backend responde 409 a la de un producto de reventa. Se había supuesto que devolvería una lista
  vacía, y en el paso anterior solo se probó con el croissant, así que el fallo no se vio.
- Solución: el `ViewModel` espera a que llegue el producto y solo pide la receta si es elaborado. Se
  hizo en un commit aparte (`fix:`), separado de los movimientos.
- Lección: comprobar cómo responde el backend en lugar de suponerlo, y probar todos los casos
  (aquí, los dos tipos de producto) y no solo el primero.
- Probado en el emulador: el zumo se abre sin receta y con Entrada, Merma y Ajuste; el croissant
  solo muestra Merma y Ajuste y rechaza los decimales.

### Producción: plan y decisiones
- Siguiendo el boceto 07, en tres pasos: capa de datos, lista del día y formulario para registrar.
- Lo que hace el backend al registrar (revisado antes de empezar): descuenta la receta × cantidad
  de cada materia prima y suma la cantidad al stock del producto, todo o nada; rechaza productos de
  reventa, productos sin receta y producciones sin stock suficiente. Lo pueden hacer los dos roles.
- Decisión sobre cómo elegir el día de la lista: flechas ‹ › (lo más rápido para hoy y ayer, que es
  el uso habitual) y, además, un calendario al tocar la fecha para saltar a cualquier día.

### Producción: capa de datos
- `ProduccionRespuesta` y `RegistrarProduccionPeticion` (solo producto y cantidad entera: el resto
  lo calcula el backend).
- `@Query("fecha")`: a diferencia de `@Path`, que pone el dato dentro de la ruta, añade un parámetro
  al final de la URL (`api/producciones?fecha=2026-11-09`). `LocalDate.toString()` ya da el formato
  ISO que espera el backend.

### Producción: lista del día
- `ListaUiState` y `ContenidoLista` se movieron del Almacén a `ui/componentes`, porque ahora también
  los usa Producción. Se añadió `margenInferior` para que el botón flotante no tape la última fila.
- Selector de día «‹ Hoy, 9 nov ›»: la flecha de la derecha se desactiva en hoy (no se puede mirar el
  futuro) y al tocar la fecha se abre el `DatePickerDialog` de Material, con los días futuros
  bloqueados. El calendario trabaja con milisegundos en UTC, así que la conversión con `LocalDate` se
  hace siempre en UTC para no equivocarse de día por la diferencia horaria.
- `formatearDia` («Hoy, 9 nov», «Ayer, 8 nov», «lun, 2 nov», con el año si es de otro año): los nombres
  de meses y días se escribieron a mano, porque Java devuelve «nov.» (con punto) en las pruebas y
  Android «nov», y así el resultado es siempre el mismo. Recibe «hoy» como parámetro para poder
  probarla con cualquier fecha.
- Si se cambia de día rápido, una respuesta lenta del día anterior podría llegar después y pisar la
  lista correcta. Para evitarlo, al cambiar de día se cancela la petición anterior (`Job.cancel()`).
- Botón flotante «Registrar producción». Producción es un subgrafo de navegación, como el Almacén.
- Problema encontrado: al descargar los iconos nuevos (`ic_add`, `ic_chevron_left`,
  `ic_chevron_right`), el comando que borraba la línea `android:tint` borró también el `>` que cerraba
  la etiqueta en `ic_add.xml`, porque en ese archivo iban en la misma línea. Se reescribió el archivo
  y se comprobó con `xmllint` que los tres iconos eran XML válido antes de compilar.
- Probado en el emulador: las flechas cambian de día, la de la derecha se desactiva en hoy y el
  calendario permite elegir un día pasado.

### Producción: registrar
- Las cuentas están en `ReglasProduccion.kt`, en funciones de Kotlin sin Compose (6 pruebas):
  - `calcularConsumo`: receta × cantidad comparada con el stock de cada materia prima (cuánto hace
    falta, cuánto hay y cuánto falta). Una materia prima que no aparece cuenta como stock 0.
  - `maximoProducible`: para cada ingrediente, stock ÷ cantidad por unidad redondeado hacia abajo;
    el máximo es el menor de todos, porque manda el ingrediente que menos alcanza. Ejemplo del
    boceto: con 850 g de mantequilla y 25 g por croissant, como máximo 34.
- Formulario (boceto 07): desplegable con los productos elaborados (`ExposedDropdownMenuBox`),
  cantidad entera y vista previa «Se consumirá». Las materias primas que no alcanzan van con fondo
  de error y el texto «faltan 150 g» (texto además de color). Si falta algo, el aviso dice cómo
  arreglarlo («No hay suficiente mantequilla. Registra una entrada o produce como máximo 34 ud.») y
  el botón se desactiva. El backend lo vuelve a comprobar, porque es quien tiene el stock real.
- El `ViewModel` pide a la vez los productos y las materias primas, y al elegir un producto pide su
  receta (cancelando la anterior si se cambia de producto).
- Botón «Producir» en el detalle de los productos elaborados: abre el formulario con el producto ya
  elegido (`RegistrarProduccionRuta(productoId)`; -1 significa «ninguno»).
- Probado en el emulador: con una cantidad grande aparecen las faltas y el aviso con el máximo; con
  una cantidad que alcanza, la producción se registra y aparece en la lista del día.
- Con esto funciona el ciclo principal de la app: materias primas → receta → producción → stock del
  producto.

### Ventas: plan
- Siguiendo los bocetos 08 y 09, en cuatro pasos: capa de datos, lista del día con la caja, nueva
  venta y ticket. Los bocetos aprobados ya lo dejaban claro, así que no hizo falta ninguna decisión
  nueva.
- Lo que hace el backend (revisado antes de empezar): `POST /api/ventas` recibe las líneas (producto
  y cantidad) y devuelve el ticket con el precio de cada producto copiado en el momento de la venta;
  es todo o nada (si falta stock de un producto, no se guarda ninguna línea). La caja del día
  (`GET /api/ventas/caja`) es solo para el administrador.

### Ventas: capa de datos
- `VentaRespuesta`, `LineaVentaRespuesta`, `TicketRespuesta`, `CajaRespuesta` y las peticiones.
  La petición solo lleva productos y cantidades: el precio y el total los pone el backend, así nadie
  puede enviar un precio inventado desde el móvil.
- `LocalDateSerializer` para la fecha de la caja (sin hora).
- `VentaRepository.registrar` recibe un mapa producto → cantidad, que es justo lo que lleva el carrito.

### Ventas: lista del día
- El selector de día y el calendario se sacaron de Producción a `ui/componentes/SelectorDia.kt`, con
  una sola función `onCambiarDia`, y ahora lo usan las dos pestañas.
- Para el administrador, una tarjeta «Caja del día» con el total y el número de ventas. Para el
  empleado ni siquiera se pide (el backend respondería 403): la fábrica del `ViewModel` recibe el rol,
  como en el detalle de producto.
- Cada venta abre su ticket al tocarla. Botón flotante «Nueva venta».
- Probado en el emulador: sale la caja y funcionan las flechas.

### Ventas: nueva venta
- Las reglas del carrito están en `ReglasVenta.kt` (7 pruebas). El carrito es un mapa inmutable
  producto → unidades: cada operación devuelve uno nuevo.
  - No se puede pasar del stock y un producto agotado no se puede añadir.
  - Al llegar a 0, el producto sale del carrito: nunca se envía una línea con cantidad 0.
  - El total (Σ precio × cantidad) es orientativo: el de verdad lo calcula el backend al cobrar.
  - `ajustarAlStock`: si el stock cambia mientras se prepara la venta (otra persona vende a la vez),
    el carrito se recorta y quita lo agotado. Se usa si el backend rechaza la venta: se muestra su
    mensaje y se vuelve a pedir el stock.
- Pantalla (boceto 08), pensada para el mostrador: botones − / + de 48 dp (el mínimo recomendado para
  tocar con el dedo), con descripción para TalkBack que nombra el producto («Añadir un Croissant»).
  Los agotados salen atenuados. Abajo, los artículos, el total y el botón Cobrar.
- Al cobrar, el ticket sustituye a la pantalla de venta (`popUpTo`), para que al salir se vuelva a
  la lista y no a una venta ya cobrada.
- Icono `ic_remove`: esta vez se quitó solo el atributo `android:tint` (con una expresión regular)
  y no la línea entera, para no repetir el problema de `ic_add`, y se validó con `xmllint`.
- Probado en el emulador: se cobra y se vuelve a la lista de ventas.

### Ventas: ticket
- El ticket siempre se pide al backend por su id, al cobrar y al abrirlo desde la lista: una sola
  forma de cargarlo, y lo que se ve es lo que está guardado.
- Si se acaba de cobrar (`TicketRuta(ventaId, recienCobrada = true)`), muestra «Venta registrada» con
  una marca verde y los botones «Nueva venta» y «Volver a ventas»; desde la lista, solo el ticket.
- Se borró `PantallaProvisional.kt`: era el hueco temporal de las pestañas sin hacer y ya no lo usaba
  ninguna pantalla.
- Probado en el emulador: el ticket sale bien.
- Con esto la app cubre el ciclo completo de la panadería: comprar materia prima, producir y vender.

### Pendiente
- Comprobar la vista del empleado (sin el botón Ajuste, el coste ni la caja) cuando exista la
  pantalla de usuarios.
- Gestión del administrador: altas y edición de materias primas y productos, y edición de recetas.
- Inicio definitivo.
- Menú de cuenta (contraseña, cerrar sesión, usuarios para el administrador).

## 17/11/2026

### Menú de cuenta: plan
- En cinco pasos, cada uno en su commit: capa de datos (y arreglo del 401), pantalla Cuenta con cerrar
  sesión, cambiar la contraseña propia, gestión de usuarios (lista, formulario y acciones) y comprobar
  la vista del empleado.
- Cada botón u opción se añadió en el mismo commit que la pantalla a la que lleva, para que la app
  nunca tuviera botones que no hacen nada.

### Menú de cuenta: capa de datos
- `UsuarioDtos.kt` con `UsuarioRespuesta` (sacada de `LoginDtos.kt`) y las peticiones de crear,
  actualizar, cambiar mi contraseña y poner una contraseña nueva. Pruebas del JSON que se envía.
- `HorneoApi`: los endpoints de usuarios. Los que responden 204 sin cuerpo devuelven `Unit` en
  Retrofit.
- `UsuarioRepository`, que devuelve `Result` como los demás. Quita los espacios de los extremos del
  nombre y del nombre de usuario, pero no de la contraseña: un espacio puede formar parte de ella.

### Problema: la app se quedaba atascada con el token caducado
- **Problema:** cuando el token caducaba (o se desactivaba al usuario), todas las pantallas mostraban
  un error y la única salida era cerrar sesión a mano.
- **Causa:** la app no hacía nada con la respuesta 401. La sesión seguía guardada en DataStore con un
  token que el backend ya no aceptaba.
- **Solución:** en `AutenticacionInterceptor`, si una respuesta es 401, se borra la sesión.
  `MainActivity` ya observaba la sesión, así que al borrarla aparece el login sin más código.
  - Solo se borra si el token guardado sigue siendo el que se envió. Si no, una respuesta lenta de
    una sesión anterior podría cerrar la sesión nueva recién iniciada.
  - Aquí se aprovechó una decisión del 11/10: una contraseña actual incorrecta responde 409 y no
    401. Si fuera 401, equivocarse al escribirla cerraría la sesión.
- **Comprobado con un caso real:** nada más instalar el cambio, la app saltó al login al abrirse. Al
  principio parecía un fallo, pero en logcat se veía `<-- 401 .../api/ventas`: el token guardado ya
  había caducado, y el arreglo hizo justo lo que debía.

### Menú de cuenta: pantalla Cuenta
- Icono de cuenta (`BotonCuenta`) en la barra superior de las cuatro pestañas. Inicio, que aún es
  provisional, gana su barra superior y pierde el botón de cerrar sesión.
- Muestra el nombre y el rol, y las opciones «Cambiar contraseña», «Usuarios» (solo el administrador)
  y «Cerrar sesión» en rojo, con un diálogo para confirmar.
- **Problema repetido con los iconos:** los XML de Material Symbols traían otra vez
  `android:tint="?attr/colorControlNormal"`, que no compila sin AppCompat. La expresión regular lo
  quitó en tres iconos, pero no en `ic_logout`, porque ahí los atributos están en otro orden
  (`autoMirrored` en la línea siguiente). Se quitó línea a línea y los cuatro se validaron con
  `xmllint`. Lección: después de cada cambio automático, comprobar todos los archivos, no solo el
  primero.

### Menú de cuenta: cambiar la contraseña propia
- Componente `CampoPassword` (con el botón del ojo para mostrarla), que ahora usan también el login
  y el formulario de usuario.
- Reglas en `ReglasPassword.kt` (7 pruebas): entre 8 y 72 caracteres (como el backend, por el límite
  de BCrypt), repetir la nueva y que no sea igual a la actual.
- Si la contraseña actual es incorrecta, se muestra el mensaje del backend debajo del campo.

### Menú de cuenta: gestión de usuarios
- Lista: activos primero y después por nombre sin distinguir mayúsculas. «(tú)» junto al propio
  usuario. Los desactivados, atenuados y con la etiqueta «Desactivado».
  - **Problema de coherencia:** al principio solo se cambió el color del texto de los desactivados,
    mientras que los productos agotados de Nueva venta se atenúan con `alpha`. Se cambió a
    `alpha(0.5f)` para que la app atenúe siempre de la misma manera.
- Un solo formulario para crear y editar (`FormularioUsuarioRuta(id)`, con `-1` para «nuevo», como en
  Registrar producción). Al editar no se puede cambiar el nombre de usuario (es con lo que se entra),
  y la contraseña solo se pide al crear. El rol por defecto es Empleado, por prudencia.
- Reglas en `ReglasUsuario.kt` (8 pruebas): campos obligatorios, máximos del backend (100 y 50) y
  nombre de usuario sin espacios en medio.
- Acciones sobre otro usuario: «Poner contraseña nueva» (diálogo), «Desactivar usuario» (en rojo y con
  confirmación, porque deja al usuario sin poder entrar; sus ventas y movimientos se conservan) y
  «Activar usuario» (sin confirmación, porque no hace daño).
- Los avisos («Usuario desactivado») se borran después de mostrarse, para que no se repitan al girar
  el móvil.
- **Decisión:** el administrador no puede cambiarse su propio rol ni desactivarse a sí mismo desde la
  app. Las dos cosas dejarían su sesión con unos permisos que ya no tiene, y el backend ya exige que
  quede al menos un administrador activo. Su propio nombre sí puede cambiarlo, y se actualiza también en
  la sesión para que Cuenta muestre el nuevo.

### Menú de cuenta: pruebas
- 73 pruebas unitarias en total.
- Probado en el emulador: Cuenta y cerrar sesión, cambiar la contraseña (errores de la app, contraseña
  actual incorrecta y cambio correcto), crear usuario (incluido el error de usuario repetido), editar,
  la ficha propia con el rol bloqueado y sin acciones, poner contraseña nueva, desactivar y activar.
- Vista del empleado comprobada entrando como empleado: no ve «Usuarios», el botón Ajuste ni el coste.
  Esta prueba es la que descubrió el problema de la caja de la entrada siguiente.
- Sin probar todavía: que la app vuelva sola al login si se desactiva al usuario con la sesión abierta.

### Cambio de permisos: el empleado también ve la caja
- **Problema:** al probar la app como empleado, la lista de ventas mostraba el importe de cada venta,
  pero la tarjeta «Caja del día» estaba oculta. No tenía lógica: bastaba con sumar los importes para
  saber el total. Ocultar un dato que se puede deducir de lo que ya se muestra no protege nada.
- **Causa:** al decidir los permisos (10/10/2026) la caja se trató como "información del negocio",
  sin tener en cuenta que la lista de ventas ya enseña los importes al empleado.
- **Solución:** la caja pasa a estar abierta a los dos roles.
  - Es el empleado quien cobra y cierra la caja al final del día: necesita saber cuánto debería
    haber en el cajón.
  - Lo que de verdad es información del negocio es el **coste** (con él se sabe cuánto se gana con
    cada producto), y ese sigue siendo solo para el administrador.
  - El criterio queda así: el empleado ve todo lo que necesita para trabajar (stock, producción,
    ventas y caja); el administrador además ve el coste y puede corregir y gestionar (ajustes,
    edición, usuarios).
- Backend: se quitó `@SoloAdmin` de `GET /api/ventas/caja`. Es el cambio importante, porque los
  permisos los decide el backend, no la app.
- Android: `VentasViewModel` pide siempre la caja, así que ya no necesita el rol. Se quitaron el
  parámetro `esAdmin` de `VentasScreen` y la fábrica con parámetro (ahora es un `Factory` fijo, como en
  el resto de pantallas).
- Los dos cambios tenían que ir juntos: si la app pidiera la caja como empleado con el backend antiguo,
  el 403 haría fallar la carga de toda la lista de ventas.

### Pendiente
- Probar el 401 con un usuario desactivado: entrar como empleado en el emulador, desactivarlo desde
  Postman con el token del administrador y tocar cualquier pestaña.
- Gestión del administrador: altas y edición de materias primas y productos, y edición de recetas.
- Inicio definitivo.

## 18/11/2026

### Gestión del administrador: plan
- En seis pasos, cada uno en su commit: una regla nueva en el backend, capa de datos en Android,
  materias primas, productos, recetas y este diario. Todo lo que se añade es `@SoloAdmin` en el
  backend, y en la app los botones solo aparecen al administrador.
- Decisiones tomadas antes de empezar, a partir de lo que ya permitía el backend:
  - El stock no se escribe al crear: empieza en 0 y sube con una entrada o una producción, para que
    todo cambio de stock quede registrado como movimiento.
  - La unidad de una materia prima y el tipo de un producto no se pueden cambiar después de crearlos
    (romperían el historial y las recetas). En el formulario de edición salen bloqueados.
  - Desde la app no se puede reactivar una materia prima o un producto: el backend no tiene ese
    endpoint ni lista los desactivados. La confirmación al desactivar lo deja claro. Queda como línea
    futura.

### Problema: desactivar una materia prima que usa una receta
- **Problema (encontrado al revisar el backend antes de hacer las pantallas):** se podía desactivar una
  materia prima que estaba en la receta de un producto activo. La producción no comprueba si los
  ingredientes están activos, así que la seguía gastando; pero ya no salía en el almacén, y nadie
  veía bajar su stock ni registraba entradas para reponerla.
- **Causa:** `MateriaPrimaService.desactivar` solo cambiaba el campo `activo`, sin mirar las recetas.
- **Solución:** antes de desactivar, el servicio busca las recetas de productos activos que la usan
  (`findByMateriaPrimaIdAndProductoActivoTrue`, una consulta generada a partir del nombre del método,
  con `@EntityGraph` para traer el producto en la misma consulta). Si hay alguna, responde 409:
  «Harina se usa en la receta de Croissant, Pan: quítala de esas recetas antes de desactivarla».
  - La receta de un producto desactivado no cuenta, porque ese producto ya no se puede producir.
  - `MateriaPrimaService` usa el repositorio de ingredientes y no `ProductoService`, que ya depende de
    él: así no se crea una dependencia circular entre los dos servicios.
- Dos pruebas nuevas en `CicloPrincipalTest` (20 pruebas del backend en total): la que comprueba el
  mensaje exacto y que la materia prima sigue activa, y la que desactiva el producto primero.

### Gestión del administrador: capa de datos
- Peticiones de crear y actualizar materias primas y productos, y de añadir, cambiar y quitar
  ingredientes. Las de actualizar no llevan la unidad ni el tipo: el propio tipo de dato impide
  enviarlos.
- 9 endpoints nuevos en `HorneoApi` y sus métodos en los repositorios. Pruebas del JSON enviado: la
  unidad como texto del enum, `"precioCompra":null` en un elaborado y una cantidad de `0.1` sin
  redondear.

### Gestión del administrador: materias primas
- Botón flotante en el Almacén (solo administrador), lápiz «Editar» en el detalle y un formulario para
  crear y editar, con «Desactivar» en rojo y confirmación. El 409 de la receta sale debajo del botón.
- **Decisión: el precio se escribe por kilo, por litro o por unidad.** El backend lo guarda por gramo
  o mililitro (0,0008 €/g), pero en una factura pone 0,80 €/kg, y el detalle ya lo mostraba así. El
  formulario divide entre 1000 al enviar y multiplica al editar. Por eso el precio admite 3 decimales:
  la columna tiene 6 y al dividir entre 1000 se gastan 3.
- Reglas en `ReglasMateriaPrima.kt` (8 pruebas), reutilizando `leerCantidad` de Movimientos.
- Icono `ic_edit`: se quitó el `android:tint` al copiarlo y se validó con `xmllint`, para no repetir
  el problema de los iconos anteriores.

### Problema evitado: el título del detalle con el nombre antiguo
- **Problema:** el título del detalle sale del nombre que viaja en la ruta. Si se cambiaba el nombre
  en el formulario y se volvía atrás sin más, el detalle seguiría mostrando el nombre anterior (y lo
  pasaría a los formularios de movimientos).
- **Causa:** la ruta es fija; recargar los datos del detalle no cambia lo que lleva la ruta.
- **Solución:** al guardar, el formulario devuelve lo que ha guardado el backend y se abre un detalle
  nuevo con ese nombre. Al editar se sustituye el detalle antiguo
  (`popUpTo<DetalleMateriaPrimaRuta> { inclusive = true }`); al crear, solo el formulario, y así el
  detalle de lo recién creado queda listo para registrar la primera entrada. Se hizo igual en
  productos.

### Gestión del administrador: productos
- El mismo esquema. El precio de compra solo aparece en los de reventa y la app no lo envía nunca en
  un elaborado, aunque se hubiera escrito antes de cambiar el tipo (con su prueba).
- Aviso, no error, si un producto de reventa se vende por menos de lo que cuesta: puede ser una
  oferta, pero también un número mal escrito.
- Los textos «Elaborado» y «Reventa» estaban repetidos en dos pantallas; ahora están en un solo sitio
  (`TipoProducto.texto`). Reglas en `ReglasProducto.kt` (6 pruebas).

### Gestión del administrador: recetas
- En el detalle de un elaborado, el administrador toca un ingrediente para cambiar su cantidad o
  quitarlo, y tiene el botón «Añadir ingrediente». Al volver, el detalle se recarga y el coste y el
  margen se actualizan solos.
- Al añadir, el desplegable solo ofrece las materias primas activas que aún no están en la receta
  (el backend rechazaría repetirlas). La cantidad admite decimales aunque se cuente en unidades
  (0,1 huevos). Reglas en `ReglasReceta.kt` (4 pruebas).
- El backend no tiene un endpoint para un solo ingrediente: el formulario pide la receta y lo busca
  en ella. Si ya no está (otra persona lo quitó), lo dice.
- **Problema de usabilidad:** el botón «Producir» aparecía también en un elaborado sin receta y
  llevaba a una pantalla donde no se podía producir nada. Ahora no aparece hasta que el producto
  tiene receta, y el detalle invita a añadir los ingredientes.

### Gestión del administrador: pruebas
- 94 pruebas unitarias en Android y 20 en el backend, todas correctas.
- Probado en el emulador:
  - Materias primas: crear, errores de validación y de nombre repetido, editar con cambio de nombre,
    desactivar (el 409 de la receta y una desactivación correcta).
  - Productos: crear elaborado y de reventa, el aviso de pérdida, editar y desactivar.
  - Recetas: añadir, cambiar cantidad, quitar, errores de cantidad y que el coste se actualiza.
  - Como empleado: no aparecen los botones de añadir ni el lápiz, y la receta no se puede tocar.

### Líneas futuras anotadas
- Coste de cada ingrediente en la receta (para ver qué encarece un producto) y valor del stock del
  almacén.
- Reactivar materias primas y productos desactivados.

### Inicio definitivo: plan
- En cuatro pasos: datos (reglas y `ViewModel`), pantalla, navegación, y pruebas con este diario. No
  hizo falta tocar el backend: las materias primas (campo `bajoMinimo`), la producción del día y la
  caja ya existían.
- Se quitó el botón provisional «Comprobar conexión», y con él `comprobarSesion` de `AuthRepository`
  y `yo()` de `HorneoApi`, que solo usaba ese botón (el endpoint sigue en el backend).
- **Cambio respecto al boceto:** además de las materias primas bajo mínimo, los avisos incluyen los
  productos agotados. Para el mostrador es tan importante saber que no queda ensaimada (hay que
  hornear o comprar) como que falta harina, y son datos que la app ya tenía.

### Inicio definitivo: datos
- Reglas en `ReglasInicio.kt` (5 pruebas):
  - `resumirProduccion`: agrupa las producciones del día por producto (`groupBy` y `sumOf`). Tres
    hornadas de 24 croissants salen como una línea de 72. Primero lo más producido.
  - `materiasBajoMinimo`: de la más urgente a la menos, según el stock en proporción a su mínimo
    (un 10 % del mínimo va antes que un 90 %). Ordenadas por nombre, la más grave podía quedar la
    última.
  - `productosAgotados`: stock 0, por nombre.
- `formatearFechaLarga` («Miércoles, 18 de noviembre») con los nombres escritos a mano, como en
  `formatearDia`, para que no dependa de la versión de Java. Se comprobó aparte qué día de la semana
  eran las fechas de la prueba, para no escribir una prueba con una fecha equivocada.
- `InicioViewModel` pide las cuatro cosas a la vez (materias primas, productos, producción y caja de
  hoy). «Hoy» se calcula en cada carga, por si la app sigue abierta al pasar la medianoche.

### Inicio definitivo: pantalla
- Saludo y fecha, avisos, producción de hoy y caja. Cada sección tiene su mensaje cuando está vacía;
  el de los avisos, en positivo («Todo en orden: no falta nada en el almacén»).
- La tarjeta de la caja se movió de `VentasScreen` a `componentes/TarjetaCaja.kt`: la usan Ventas e
  Inicio y así no hay dos copias.
- **Problema evitado: claves repetidas en la lista.** En una `LazyColumn` cada fila necesita una clave
  única, y una materia prima y un producto pueden tener el mismo id. Mezclados en los avisos, la app
  fallaría. Solución: claves con prefijo (`"materia-3"`, `"producto-3"`).

### Inicio definitivo: navegación
- **Decisión:** los atajos cambian a la pestaña de la pantalla que abren, en lugar de abrirla encima
  de Inicio. Si «Nueva venta» se abriera encima de Inicio, la barra inferior marcaría Ventas (la
  pantalla pertenece a ese grupo) pero Atrás llevaría a Inicio. Con el cambio de pestaña, la barra
  marca siempre dónde se está y Atrás lleva a la lista de esa pestaña.
- Función `abrirEnPestana` en `PantallaPrincipal`: navega a la pestaña con las mismas opciones que la
  barra inferior y, si hace falta, abre encima una de sus pantallas. A diferencia de la barra, no usa
  `restoreState`: si en Ventas se había dejado un ticket abierto, el atajo «Nueva venta» se abriría
  encima de él. Así el atajo abre siempre lo que dice.
- Desde Inicio se llega a todo: «Nueva venta» y «Producir», el detalle de cada aviso (para registrar
  la entrada), la pestaña Producción desde el resumen y la pestaña Ventas desde la caja.
- Los atajos van fijos abajo, fuera de la lista, para que sigan a la vista aunque haya muchos avisos.
  «Nueva venta», relleno; «Producir», tonal: en el mostrador vender es lo más frecuente.

### Inicio definitivo: pruebas
- 100 pruebas unitarias en Android, todas correctas.
- Probado en el emulador: saludo y fecha, avisos (bajo mínimo y agotados), producción sumada por
  producto, caja actualizada al volver de vender, los dos atajos con la pestaña correcta en la barra,
  el atajo con un ticket abierto en Ventas, los accesos desde avisos, producción y caja, y la vista del
  empleado.
- Con esto la app tiene todas las funciones previstas.

### Prueba del 401 con un usuario desactivado
- Con carmen dentro de la app en el emulador, se desactivó desde Postman con el token del
  administrador (`DELETE /api/usuarios/{id}`, respuesta 204). Al tocar una pestaña, la app volvió sola
  al login: el arreglo del 401 del menú de cuenta funciona también en este caso, no solo con el token
  caducado.

### Problema: el login se quedaba «cargando» después de cerrar sesión
- **Problema:** al volver al login (por el 401 o al cerrar sesión desde Cuenta), el botón «Entrar»
  salía con la animación de carga y no se podía pulsar. Solo se arreglaba reiniciando la app. No se
  había visto en las pruebas anteriores del menú de cuenta.
- **Causa:** al entrar, `LoginViewModel` pone `cargando = true` y, si el login sale bien, no lo vuelve
  a quitar, porque `MainActivity` cambia de pantalla en cuanto hay sesión. El problema es cuánto vive
  ese `ViewModel`: el login no está dentro de la navegación (`NavHost`), sino directamente en
  `MainActivity`, así que su `ViewModel` pertenece a la Activity y sigue vivo aunque el login
  desaparezca. Al volver a mostrarse, era el mismo `ViewModel`, todavía «cargando».
- **Consecuencia más seria:** por lo mismo, el login conservaba el usuario y la contraseña de la
  persona anterior. En una tienda con un solo móvil, el siguiente empleado los encontraría escritos
  (y con el botón del ojo podría ver la contraseña).
- **Solución:** cuando el login sale bien, el formulario vuelve a su estado inicial
  (`_estado.value = LoginUiState()`): sin usuario, sin contraseña y sin `cargando`.
- **Confusión durante la prueba:** la primera prueba del arreglo pareció fallar. La app instalada en el
  emulador era la anterior (según `adb shell dumpsys package`, instalada el día antes). Al instalar la
  versión actual con `./gradlew installDebug`, el login salió vacío. Lección: antes de dar un arreglo
  por fallido, comprobar que lo que se prueba es la versión nueva.
- Las pruebas unitarias no podían encontrar este fallo, porque depende de cuánto vive el `ViewModel`
  dentro de la app real. Lo encontró una prueba manual.
- Probado en el emulador: después de cerrar sesión desde Cuenta, el login sale vacío y se puede entrar
  con otro usuario sin reiniciar.

### Pendiente
- Decidir si se hace el despliegue con Docker Compose o solo se comparan opciones en la memoria.
- Repaso general de la app como administrador y como empleado.
- Memoria y presentación.

## 05/12/2026

Cinco cuestiones de Rolando al probar la app: las unidades de medida, el mensaje de los números,
el stock mínimo 0, cómo funciona «Desactivar producto» y dónde se ven las producciones.

### Mensaje de los números no válidos
- Si se escribía `-5`, salía «Escribe solo números, por ejemplo…», que no dice cuál es el problema
  (`leerCantidad` no acepta el signo menos).
- **Decisión:** dos mensajes según el campo. Donde el 0 no vale (cantidad de la receta, entradas y
  mermas): «Escribe solo números positivos». Donde el 0 sí vale (stock mínimo, precios y el stock real
  de un ajuste): «Escribe solo números, sin signo menos», porque el 0 no es positivo y el mensaje
  mentiría.

### Stock mínimo 0
- Pregunta: por qué no se puede poner 0. Revisado en las tres capas: la app lo acepta (incluso dice
  «puede ser 0»), el backend tiene `@PositiveOrZero` y la base de datos `CHECK (stock_minimo >= 0)`.
  Los avisos de Inicio también lo tienen en cuenta (no dividen entre 0).
- Probado en el emulador: se guarda y sale «Mínimo 0 g». No era un fallo; no se sabe qué se vio.

### Unidades en kilos y litros
- Hay tres unidades (`GRAMO`, `MILILITRO`, `UNIDAD`) y todo se guarda en la unidad base, para que las
  recetas y el stock resten siempre en la misma unidad. Se decidió **no tocar la base de datos**.
- **Corrección de un error mío al explicarlo:** dije que «25 000 g se ven como 25 kg», pero solo el
  precio se mostraba por kilo; las cantidades salían siempre en gramos («25.000 g»).
- **Decisión:** se muestra y se escribe en kg o l, pero se sigue guardando en g o ml.
  - Mostrar (`Formato.kt`): desde 1000 y solo si son gramos enteros («25 kg», «1,25 kg»). 1234,5 g se
    queda en gramos: en kilos serían 1,2345 kg y se perdería información al redondear.
  - Escribir: selector «g | kg» (o «ml | l») al lado del campo en entradas, mermas, ajustes y stock
    mínimo (componente `SelectorUnidadGrande`). En kg se admiten tres decimales (1,250 kg = 1250 g).
  - El selector de unidad de la materia prima pasa a decir «g / kg», «ml / l» y «Unidades».
- **Detalle técnico:** para pasar de kg a g se usa `movePointRight(3)` y no `multiply(1000)`.
  `1.250 × 1000` da `1250.000` (tres decimales, más de los que admite la columna), mientras que mover
  la coma da `1250`.
- Probado en el emulador: entrada de 25 kg (el stock pasa de 100 g a 25,1 kg y se quita «Bajo
  mínimo»), historial en kg y stock mínimo cambiado de g a kg en la edición.

### Desactivar y volver a activar productos
- Cómo funciona desactivar: es un **borrado lógico** (`activo = false`). El producto deja de salir en
  las listas y no se puede vender ni producir, pero sus ventas, producciones y movimientos se
  conservan, porque siguen apuntando a él.
- **Problema encontrado: no había forma de volver a activarlo.** Y peor: el nombre sigue ocupado. Si se
  desactivaba «Croissant» y se intentaba crear otra vez, salía «Ya existe un producto llamado
  Croissant», pero no se veía en ninguna parte. Un callejón sin salida.
- **Solución:**
  - Backend: `GET /api/productos/desactivados` y `POST /api/productos/{id}/activar` (`@SoloAdmin`),
    como en usuarios. `/desactivados` no choca con `/{id}` porque Spring prefiere la ruta fija.
  - El mensaje del nombre repetido dice dónde encontrarlo si el otro está desactivado: «…pero está
    desactivado. Puedes activarlo desde Productos desactivados.». Pasa también al renombrar, así que
    las dos comprobaciones se juntan en `comprobarNombreLibre`.
  - App: enlace «Ver productos desactivados» al final de la lista de productos (donde lo buscaría
    quien no encuentra uno) y pantalla con un botón «Activar» en cada uno. `ContenidoLista` recibe un
    `pie` opcional para poner el enlace después de la última fila.
- Probado en el emulador: desactivar el zumo, intentar crearlo otra vez (sale el mensaje nuevo) y
  activarlo desde la lista (vuelve con su stock de 10 ud).

### Materias primas: también se pueden volver a activar
- Tenían el mismo problema que los productos y se resuelve igual: `/api/materias-primas/desactivadas`,
  `.../{id}/activar` y el mensaje del nombre repetido.
- **Problema evitado: un producto activo con una materia prima desactivada.** No se puede desactivar una
  materia prima si la usa un producto activo, pero sí si solo la usan productos desactivados. Si
  después se activaba uno de esos productos, al producirlo se gastaría una materia prima que no sale
  en el almacén: justo lo que la regla de desactivar quiere evitar. **Solución:** al activar un
  producto se comprueba su receta: «No se puede activar Croissant: su receta usa Harina, que está
  desactivada. Actívala antes.».
- En la app, en lugar de copiar las pantallas de productos, se hace una **pantalla genérica**
  (`DesactivadosScreen<T>` y `DesactivadosViewModel<T>`, como `ContenidoLista<T>`). Lo que cambia entre
  los dos casos (cómo se pide la lista, cómo se activa y el texto de cada fila) llega como funciones.
- El aviso al activar dice «Se ha activado Harina» y no «Harina activado»: vale para los dos géneros.
- **Problema: el error se cortaba.** Al probarlo, el error de activar un producto salía en un Toast y se
  cortaba en «…que está de…»: desde Android 12 un Toast solo enseña dos líneas, y se perdía justo lo
  que hay que hacer («Actívala antes»). **Solución:** los errores van en un diálogo, entero y hasta
  que se pulsa «Entendido». El aviso corto de éxito sigue siendo un Toast.
- Probado en el emulador con datos de prueba («Canela prueba» y «Rollo prueba», que la usa en su
  receta): desactivar el producto y luego la canela, intentar activar el producto (sale el diálogo),
  activar la canela y después el producto, que ya se puede.
- Al abrir «Materias primas desactivadas» apareció **Maicena (9 kg)**, desactivada antes y que hasta
  ahora no se podía ver. Es justo el problema que esto resuelve.

### Detalle de cada producción
- Pregunta: dónde se ve la «Producción #45» del historial. Cada producción se guardaba, pero ninguna
  pantalla llevaba a ella y la pestaña Producción no mostraba el número.
- Lo que gastó cada producción ya estaba guardado: son sus movimientos de tipo `PRODUCCION`. Nuevo
  endpoint `GET /api/producciones/{id}/consumos` (para los dos roles: son cantidades, sin precios).
- **Decisión:** los consumos salen de los movimientos y no de la receta actual. Si la receta cambia
  después, el detalle sigue diciendo lo que se gastó de verdad. Hay una prueba que lo comprueba
  cambiando la receta después de producir.
- App: pantalla «Producción #135» con el producto, las unidades, quién, cuándo y las materias primas
  gastadas. Se abre al tocar «Producción #…» en un historial o una fila de la pestaña Producción, que
  ahora muestra el número.
- **Decisión de navegación:** la ruta va fuera de las pestañas (como Cuenta), porque se abre desde dos.
  Dentro de una, al abrirla desde la otra la barra marcaría la pestaña equivocada (el problema que se
  resolvió en Inicio). Fuera, Atrás vuelve siempre a donde se estaba.
- «Venta #…» en el historial tampoco abre el ticket. Queda pendiente de decidir: el ticket está en la
  pestaña Ventas y abrirlo desde Almacén tiene el mismo problema con la barra.
- Probado en el emulador: desde el historial de la harina y desde la pestaña Producción (al volver se
  conserva el día elegido).

### Problema con git al separar dos commits
- Para separar «reactivar productos» y «detalle de producción», que compartían tres archivos, se
  preparó solo una parte y se comprobó que compilaba sola apartando el resto con `git stash
  --keep-index`. Al recuperarlo (`git stash pop`) hubo un conflicto en `Destinos.kt`, porque la versión
  preparada a mano y la completa tocaban las mismas líneas.
- No se perdió nada: git deja el stash guardado si hay conflicto. Se resolvió con la versión completa
  del stash, se comprobó archivo por archivo que todo coincidía y después se borró el stash.
- Lección: antes de borrar un stash, comprobar que lo recuperado es idéntico.

### Pruebas
- Android: 105 pruebas unitarias. Backend: 28 (tres nuevas en productos, tres en materias primas y
  dos en el ciclo principal). Todas correctas.

### Pendiente
- Decidir si «Venta #…» del historial abre el ticket.
- Decidir si se hace el despliegue con Docker Compose o solo se comparan opciones en la memoria.
- Repaso general de la app como administrador y como empleado.
- Memoria y presentación.

## 06/12/2026

### «Venta #…» del historial abre el ticket
- Igual que «Producción #…», la fila de una venta en el historial de una materia prima o de un
  producto abre ahora su ticket.
- **Decisión:** nueva ruta `TicketDesdeHistorialRuta`, fuera de las pestañas, en lugar de abrir la
  `TicketRuta` de Ventas. Si se abriera esa, la barra marcaría Ventas aunque Atrás volviera al
  Almacén (el mismo problema que en Inicio y en el detalle de producción).
- `TicketViewModel` leía el id con `toRoute<TicketRuta>()`, que solo vale para una ruta. Ahora lo lee
  por su nombre (`savedStateHandle["ventaId"]`), que es el mismo en las dos.
- Se abre sin el botón «Nueva venta», que solo tiene sentido al acabar de cobrar.

### Guía de pantallas
- `docs/guia-pantallas.md`: cómo llegar a cada pantalla, qué rol la ve y qué se hace en ella, con un
  mapa y un recorrido para la demostración. Sirve de base para el manual de usuario de la memoria.

### Imágenes de productos: línea futura
- Se valoró poner una foto a cada producto (en materias primas no aporta nada). Hace falta una
  migración, subir y servir archivos en el backend y elegir y mostrar la foto en la app. Se deja para
  la sección de líneas futuras de la memoria.

### Datos con actividad simulada
- Objetivo: tener datos realistas para la defensa y para seguir trabajando con ellos.
- Generador `backend/demo/generar_datos_demo.py`: simula seis semanas de la panadería día a día y escribe
  `backend/demo/datos-demo.sql`.
  - **Semilla fija**: el azar sale siempre igual; dos ejecuciones dan el mismo archivo byte a byte.
  - **Fechas relativas** en el SQL: `TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '08:15:00')`. MySQL las calcula
    al cargarlo, así que la actividad termina el día de la carga.
  - Respeta las reglas del backend: no produce sin materias primas, no vende sin stock y todo cambio de
    stock es un movimiento. Al final comprueba que el stock de cada elemento es la suma de sus
    movimientos y que el total de cada venta es la suma de sus líneas.
  - Historia: pedidos al proveedor dos veces por semana (motivo «Albarán nº»), pan sobrante cada noche
    y bollería caducada como mermas, recuento semanal (ajustes), el croissant sube de 1,20 € a 1,30 € a
    mitad (los tickets antiguos conservan su precio), la Ensaimada se deja de hacer y la empleada Noa
    deja de trabajar. En el último pedido el proveedor no sirve mantequilla ni huevos, para que haya
    avisos de «Bajo mínimo» en Inicio.
- **Problema 1: el historial podía enseñar stock negativo.** Algunas operaciones se aplicaban en la
  simulación en un orden distinto al de su hora (la reposición de bebidas se aplicaba antes de las
  ventas, pero tenía hora 8:45, después de las primeras ventas). Se añadió una comprobación que recorre
  los movimientos por orden de fecha, como el historial, y la encontró. Solución: cada operación a una
  hora coherente con el orden de la simulación (la reposición, a las 7:15, antes de abrir).
- **Problema 2: la panadería se quedaba sin nada.** Los mínimos puestos a ojo eran de medio día de
  consumo (harina T55: mínimo 10 kg y gasto de 21,8 kg al día), así que había siete materias primas bajo
  mínimo y casi no se podía vender. Solución: calcular el consumo diario con las recetas, poner mínimos
  de unos tres días y pedir dos veces por semana cuando quedan menos de seis días.
- **Decisiones descartadas, por complicadas para el día de la defensa:** primero una base de datos
  aparte (`horneo_demo`) con un perfil de Spring `demo`, y después un script para recargar la demo antes
  de cada ensayo. Las dos funcionaban, pero añadían pasos que pueden fallar ese día. **Decisión final:**
  cargar los datos una sola vez en la base de datos de trabajo y seguir trabajando sobre ellos.
- Carga (06/12/2026):
  - Antes, copia de seguridad con `mysqldump` en `backend/demo/copia-datos-propios.sql` (fuera de Git:
    tiene datos y contraseñas cifradas). Hizo falta `--no-tablespaces` (sin él, MySQL 8 pide un permiso
    que el usuario `horneo` no tiene) y `--set-gtid-purged=OFF` (para que la copia se pueda restaurar
    sin permisos de administrador).
  - Se vaciaron todas las tablas **salvo `usuario`** y `flyway_schema_history`, para seguir entrando con
    el mismo usuario y que Flyway no note nada.
  - Lo que hace la dueña en la simulación queda a nombre del administrador que ya existía (el SQL lo
    busca: `SET @admin := (SELECT id FROM usuario WHERE rol = 'ADMIN' ...)`). Se añadieron los empleados
    brais, sara, iago y noa (desactivada), con la contraseña horneo2026.
  - **Problema:** el primer intento de vaciar las tablas falló sin borrar nada. La terminal es zsh, que
    no separa en palabras una variable sin comillas como hace bash, así que la lista de tablas llegó a
    MySQL como un solo nombre. Se repitió con bash.
  - Resultado: 5.397 ventas, 375 producciones y unos 10.000 movimientos; ese día, 54 ventas y 190,80 €.
- **Problema 3: huevos con decimales.** Al revisar los datos en el emulador, Inicio enseñaba «Huevos:
  74,4 ud». Las recetas gastan fracciones de huevo (0,4 por magdalena, 0,1 por croissant) y al
  multiplicar por las unidades producidas el stock queda con decimales; pasaría igual con producciones
  reales. **Solución:** la materia prima pasa a ser «Huevo líquido pasteurizado», en gramos (briks de
  1 kg, que es lo que usan los obradores), con las recetas en gramos (1 huevo ≈ 50 g: 5 g por croissant,
  20 g por magdalena). Se regeneraron los datos y se volvieron a cargar del mismo modo, sin tocar los
  usuarios; antes se comprobó que no había cambios hechos desde la carga anterior. Ahora: 5.448 ventas;
  ese día, 57 ventas y 154,90 €.

- Revisión en el emulador con los datos cargados: Inicio (avisos, producción y caja), Ventas, un ticket de
  hace 23 días con el croissant a 1,20 € y «Venta #…» desde el historial, que abre el ticket y vuelve
  atrás con la X.

### Despliegue con Docker Compose
- Opciones comparadas (para la memoria):
  | Opción | Ventajas | Inconvenientes |
  |---|---|---|
  | En local (como en desarrollo) | Sin coste ni pasos nuevos; no depende de internet. | Hay que instalar Java y MySQL a mano en cada máquina; solo funciona en ese ordenador. |
  | Docker Compose | Servidor y base de datos con un solo comando, iguales en cualquier máquina; sirve para un servidor propio o en la nube. | Hay que instalar Docker; las imágenes ocupan espacio (unos 590 MB la del servidor). |
  | Servidor en la nube | La app funciona en cualquier móvil sin el portátil. | Coste mensual, HTTPS obligatorio, cambiar la dirección de la app y depender de internet el día de la defensa. |
- **Decisión:** Docker Compose como forma de desplegar el servidor, **sin cambiar la defensa**: la demo se
  sigue haciendo en local, como hasta ahora. Docker queda como «así se instalaría en un servidor».
- `backend/Dockerfile`, en dos etapas: con el JDK se compila el `.jar` y la imagen final solo lleva el
  JRE y el `.jar` (sin código fuente ni Maven). Primero se copian `pom.xml` y el wrapper y se descargan
  las dependencias, y después el código: Docker guarda cada paso en caché y, si solo cambia el código, no
  vuelve a descargar las dependencias (la segunda compilación tardó 2 segundos). Se ejecuta con un
  usuario sin privilegios (`horneo`).
- `docker-compose.yml`: MySQL 8.4 y el servidor. El servidor espera a que MySQL responda
  (`healthcheck` + `depends_on: service_healthy`). MySQL no publica su puerto: solo lo ve el servidor y no
  choca con el MySQL instalado en el ordenador. Los datos van en un volumen.
- Las contraseñas van en `.env` (fuera de Git; en el repositorio solo `.env.example`) y llegan al servidor
  como variables de entorno. Spring las traduce solas a las mismas propiedades de `secrets.properties`
  (`HORNEO_JWT_SECRETO` → `horneo.jwt.secreto`), así que no hubo que cambiar el código.
- **Problema: hora en UTC.** El registro del servidor mostraba las 13:13 cuando eran las 14:13: dentro del
  contenedor no hay zona horaria y se usa UTC. Como las ventas y movimientos se guardan con la hora del
  servidor, una venta de las 9:00 se habría guardado a las 8:00 y «hoy» empezaría una hora tarde.
  **Solución:** `TZ: Europe/Madrid` en los dos contenedores.
- Al instalar Docker Desktop, `docker compose` no existía hasta abrir la aplicación por primera vez (ahí
  se termina de configurar).
- Pruebas: la configuración es válida; Flyway creó las tablas en la base de datos nueva; se creó el
  administrador con la contraseña de `.env`; login y peticiones con la API; la app del emulador se
  conectó sin cambios (la sesión anterior no valía en la base de datos nueva y volvió sola al login);
  y una materia prima creada siguió ahí después de `docker compose down` y `up -d`.

### Pendiente
- Ensayar el recorrido y grabar el vídeo de reserva.
- Memoria y presentación.

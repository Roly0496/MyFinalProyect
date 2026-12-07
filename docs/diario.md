# Diario del proyecto - Horneo

Lo que he ido haciendo cada día, las decisiones que he tomado y los problemas que me he encontrado
por el camino. Me sirve de base para la memoria.

---

## 06/10/2026

Hoy he empezado de verdad. He reiniciado el proyecto desde la plantilla de Android Studio para
construirlo desde cero y he juntado todo en un solo repositorio con dos carpetas: `android/` para la
app y `backend/` para la API. Así tengo un único historial y es más fácil de entregar.

Antes de escribir código he dejado claras las reglas del negocio:

- Las cantidades se guardan siempre en gramos, mililitros o unidades.
- No se puede producir si falta algún ingrediente, y el stock nunca puede quedar en negativo.
- Las recetas se pueden cambiar sin estropear el historial, porque cada movimiento guarda lo que se
  gastó en su momento.
- Las pérdidas son mermas. Las producciones y ventas no se anulan: si hay un error, se corrige con un
  ajuste.
- El coste de un producto es la suma de lo que cuesta cada ingrediente de su receta.

Una idea que he añadido yo: una panadería no solo vende lo que fabrica, también zumos, agua o bollería
comprada. Por eso hay dos tipos de producto: los elaborados, que tienen receta y suben con una
producción, y los de reventa, que se compran hechos y suben con una entrada.

Para el backend he elegido Java 21 con Spring Boot y MySQL, que ya conozco del ciclo. Las tablas las
escribo yo en SQL con Flyway, en lugar de dejar que las cree Hibernate, para tener el esquema a la vista
y versionado. He creado la base de datos con un usuario que solo tiene permisos sobre ella, y la
contraseña va en un archivo que no se sube a GitHub. El esquema tiene 8 tablas, y he probado que MySQL
rechaza, por ejemplo, un stock negativo.

Tampoco uso Lombok: prefiero escribir los getters y setters y entender todo el código.

**Problema:** `git push` desde la terminal no funcionaba porque no me pedía usuario ni contraseña. Lo
arreglé instalando GitHub CLI y autenticándome con ella.

---

## 07/10/2026

He creado la carpeta `docs/` con este diario y el diagrama entidad-relación, generado a partir del SQL.

Después, los repositorios y los servicios del backend. Lo más importante del día:

- Las consultas que siempre necesitan otra tabla (una receta con sus materias primas, un historial con
  su usuario) las cargo de una vez, para no hacer una consulta por cada fila.
- La unidad de una materia prima no se puede cambiar después de crearla, porque dejaría sin sentido su
  historial y sus recetas. Y el stock no se escribe a mano: empieza en 0 y solo cambia con movimientos.
- Al desactivar algo no se borra, solo se marca como inactivo, para no romper el historial.
- Para el dinero y las cantidades uso `BigDecimal` y no `double`, que da errores de redondeo.

La pieza central es el servicio de movimientos: es el único sitio donde cambia el stock. Producción,
ventas, entradas, mermas y ajustes pasan siempre por él, así ninguna operación puede saltarse las
reglas. Antes de cambiar un stock bloqueo esa fila, para que dos ventas a la vez del último croissant no
dejen el stock mal. Preferí esperar unos milisegundos a obligar a repetir la venta.

**Problema:** hice `git add .` desde la carpeta `android/` y solo se añadió esa carpeta, más un archivo
de configuración que no debía subir. Lo deshice y desde entonces reviso siempre `git status` antes de
cada commit.

---

## 10/10/2026

Día largo. He terminado los servicios de producción, ventas y usuarios:

- Una producción descuenta cada ingrediente según la receta y suma el producto. Va todo en una sola
  transacción: si falta algo, no se guarda nada.
- Una venta puede tener varias líneas y guarda el precio de cada producto en ese momento, para que un
  cambio de precio no altere los tickets antiguos. Si falta stock de un producto, se deshace la venta
  entera.
- Las contraseñas se guardan con BCrypt. Si el usuario no existe o la contraseña está mal, el mensaje
  es el mismo, para no revelar qué usuarios hay.
- Siempre tiene que quedar al menos un administrador activo.

**El administrador inicial.** Para crear usuarios hay que ser administrador, pero al principio no hay
ninguno. No quería meterlo en una migración porque su contraseña acabaría en el repositorio. Al final
lo crea el propio backend al arrancar, si no hay ninguno, con los datos del archivo de secretos.

He escrito las primeras pruebas de integración contra MySQL: entradas, producción, ventas, ajustes y
login. Cada prueba deshace sus cambios al terminar, así que la base de datos queda como estaba.

También he hecho los controladores REST. No devuelvo nunca las entidades tal cual, sino objetos propios
con los campos justos (nunca la contraseña), y valido los datos en tres sitios: al recibirlos, en las
reglas de negocio y, como última barrera, en MySQL. Los errores salen siempre con el mismo formato.

Para identificar al usuario he elegido JWT: al entrar recibe un token firmado que manda en cada
petición. En cada petición compruebo además que el usuario sigue activo y cuál es su rol, así una baja
o un cambio de rol se nota al momento. Los métodos que solo puede usar el administrador llevan una
anotación propia, `@SoloAdmin`.

Los permisos los he decidido con un criterio sencillo: el empleado hace el trabajo diario y el
administrador gestiona y ve la información económica. El empleado puede registrar entradas y mermas,
porque cada movimiento guarda quién lo hizo, pero los ajustes son solo del administrador, porque mal
usados podrían tapar pérdidas.

**Problema: dos entradas seguidas daban mal el stock.** Las pruebas detectaron que una entrada de 1000 g
y otra de 500 g dejaban 500 en vez de 1500. Al bloquear la fila volvía a leerla de la base de datos, y
el primer cambio todavía no estaba escrito, así que se perdía. En la app real no llegaba a pasar, pero
era un fallo escondido. Lo arreglé escribiendo los cambios pendientes antes de bloquear.

**Problema: el login del administrador fallaba con la contraseña correcta.** La contraseña tenía una ñ.
Spring lee el archivo de secretos con otra codificación y la ñ se leyó mal, así que se guardó la
contraseña estropeada. Lo solucioné escribiendo la ñ con su código Unicode y he dejado un aviso en la
plantilla.

---

## 11/10/2026

He terminado la API de usuarios. Casi todo es solo para el administrador, menos ver mis datos y cambiar
mi contraseña, que exige la actual. Un detalle: si la contraseña actual está mal respondo con un error
409 y no con un 401, porque la app entenderá el 401 como «sesión caducada» y cerraría la sesión por un
simple error al escribir.

Las pruebas de permisos comprueban que un empleado no puede hacer nada de administración. Para estar
seguro de que la prueba sirve, quité a propósito una anotación `@SoloAdmin`: la prueba falló, que era lo
que tenía que pasar, y la volví a poner.

Con el backend terminado, he empezado la app. Decisiones:

- Arquitectura MVVM: las pantallas solo dibujan, el `ViewModel` guarda el estado y los repositorios
  hablan con la API.
- Retrofit para la API y DataStore para guardar la sesión, que sigue abierta al cerrar la app.
- Sin Hilt: para una app de este tamaño me basta una clase que crea los objetos una vez.
- Solo funciona con conexión. Trabajar sin conexión queda para el futuro.

Hoy solo he hecho la capa de datos del login y la he probado contra el backend: login correcto,
contraseña incorrecta, datos no válidos y servidor apagado dan todos un mensaje claro.

Antes de seguir con pantallas, toca hacer la maqueta de diseño.

---

## 14/10/2026

Pantallas de login y de un inicio provisional. La app decide qué enseñar según haya sesión guardada o
no: al entrar se guarda la sesión y la pantalla cambia sola, y al cerrar sesión, igual.

**Problema: el emulador no llegaba al backend.** Con Android 17 todas las peticiones daban tiempo de
espera agotado, aunque el backend respondía bien desde el ordenador. Desde Android 17 las apps necesitan
un permiso para conectarse a la red local, y la dirección que usa el emulador para llegar al ordenador
cuenta como red local. Lo añadí solo en la versión de desarrollo, porque la versión final usará un
servidor en internet.

He decidido que la demo de la defensa será en local, con todo en el portátil, y un vídeo como plan B.
En la memoria compararé las opciones de despliegue.

---

## 29/10/2026

Hoy, diseño. Para cada cosa he comparado tres opciones.

**Colores.** Me quedo con la paleta «corteza tostada», marrón y naranja como la corteza del pan. En una
app de inventario el rojo significa problema y el verde que todo va bien, así que descarté una paleta
verde (se confundiría con «stock correcto») y una granate (se parecería al rojo de error). El marrón no
choca con ninguno de los dos y los avisos destacan. He comprobado el contraste de todas las
combinaciones.

**Tipografía.** Atkinson Hyperlegible Next, diseñada para personas con baja visión. La app enseña
muchas cantidades y en esta letra no se confunden el 0 con la O ni el 1 con la l. Irá dentro de la app,
para no depender de internet en la demo.

**Logo.** Un monograma H: la inicial de Horneo, con un pan dorado como trazo horizontal, sobre el
marrón de la paleta. Es sobrio y lo relaciona con el obrador.

---

## 04/11/2026

He cerrado la navegación y la maqueta. La app tiene una barra inferior con las cuatro tareas del día:
Inicio, Almacén, Producción y Ventas. Las entradas, mermas y ajustes no tienen pestaña propia: se
registran desde la ficha de cada producto o materia prima, que es donde se está mirando el stock. Las
opciones de administrador se ocultan al empleado en lugar de salir desactivadas, porque un botón que no
se puede pulsar confunde. De todas formas, el backend las rechaza.

He dibujado nueve pantallas de baja fidelidad con la paleta, la letra y el logo, usando los mismos datos
que devuelve la API, y las he probado también con la letra del sistema al 130 %.

Después lo he pasado a la app:

- Los colores completos de Material 3 los he generado con su algoritmo oficial a partir del marrón, en
  lugar de inventarlos, y he quitado el color dinámico para que la app use siempre los de la marca.
- La fuente solo existe como fuente variable, y en la versión mínima de Android de entonces no se podía
  aplicar el grosor. Generé tres archivos con los grosores que uso. He comprobado que tiene todos los
  caracteres del español y he activado las cifras de ancho fijo para que las cantidades queden alineadas.
- He sustituido el icono de la plantilla por el monograma, que funciona también en la versión de un solo
  color de Android.
- En el login, el campo de contraseña tiene un botón para mostrarla.

**Problema: los iconos no compilaban.** Desde una versión reciente, Material 3 ya no trae iconos, así que
descargué solo los que uso de Material Symbols. Traían un atributo de una librería que no uso y la
compilación fallaba. Tuve que quitarlo de cada icono.

Para terminar el día, la barra de navegación inferior funcionando con las cuatro pestañas (tres de ellas
todavía vacías).

---

## 09/11/2026

El día más productivo hasta ahora: Almacén, Producción y Ventas.

**Almacén.** Primera pantalla con datos reales. Cada lista tiene tres estados: cargando, error con un
botón para reintentar, y datos. El aviso de «Bajo mínimo» lo calcula el backend y la app solo lo
enseña, con texto además de color. Como las dos pestañas (materias primas y productos) funcionan igual,
hice un único componente de lista para las dos en lugar de copiar el código.

**Problema: los decimales.** La librería que convierte el JSON no sabe leer `BigDecimal`, y leerlo como
`double` no es exacto (0,1 + 0,2 no da 0,3). Escribí un conversor propio que lee el número tal cual
viene escrito.

He preparado un script con datos de ejemplo de una panadería para el desarrollo, respetando que cada
stock tenga su movimiento para que el stock y el historial cuadren.

**Problema de seguridad: el empleado recibía los costes.** Al preparar la pantalla de productos vi que el
backend enviaba el precio de compra a cualquier usuario. La app no lo enseñaba, pero el dato llegaba al
móvil y cualquiera que mirara las peticiones lo vería. Lo corregí en el backend, que ahora no lo envía
al empleado, y añadí pruebas. Para comprobar que servían, quité el arreglo un momento y fallaron. La
lección: la seguridad tiene que estar en el servidor, la app solo decide qué se enseña.

**Detalles de materia prima y de producto.** Stock, aviso, historial y los botones de entrada, merma y
ajuste. Para los tres movimientos hice un solo formulario que cambia los textos y las reglas. Las reglas
están aparte para poder probarlas sin emulador; por ejemplo, «1.000» no se guarda como 1, sino que se
rechaza, porque el usuario seguramente quería decir mil.

**Problema: las fechas en Android antiguo.** La forma normal de trabajar con fechas solo existe desde
Android 8, y la app admitía desde Android 7. Subí la versión mínima a Android 8, porque Android 7 ya
prácticamente no se usa.

**Problema: el historial no se actualizaba.** Al guardar un movimiento y volver, el detalle seguía
enseñando lo de antes. Cada pantalla cargaba los datos una sola vez al crearse. Ahora los vuelve a
pedir cada vez que se vuelve a ella.

**Problema: la receta de los productos de reventa.** Al abrir el zumo salía un error, porque la app pedía
siempre la receta y el backend responde con error a la de un producto de reventa. Yo había supuesto que
devolvería una lista vacía, y solo lo había probado con el croissant. Ahora solo la pide si el producto
es elaborado. La lección: comprobar en lugar de suponer, y probar todos los casos.

**Producción.** Lista del día con un selector de día (flechas y calendario) y un formulario para
registrar. Antes de guardar, la app calcula lo que se va a gastar, avisa de lo que falta y dice cuánto
se puede producir como máximo. El backend lo vuelve a comprobar, porque es quien tiene el stock real.

**Ventas.** Lista del día con la caja (entonces solo para el administrador), nueva venta con botones + y −
grandes pensados para el mostrador, y el ticket. El precio y el total los pone el backend, para que nadie
pueda mandar un precio inventado desde el móvil.

Con esto ya funciona el ciclo completo de la panadería: comprar materia prima, producir y vender.

**Problema con git:** pegué un `git add` con varias rutas en varias líneas y solo se añadió el primer
archivo. Como no había subido el commit, lo completé. Desde entonces añado los archivos uno a uno.

---

## 17/11/2026

Menú de cuenta y gestión de usuarios. Desde un icono arriba a la derecha se cambia la contraseña, se
cierra sesión y, si eres administrador, se gestionan los usuarios: crearlos, cambiar su rol, ponerles
una contraseña nueva y desactivarlos. El administrador no puede cambiarse su propio rol ni desactivarse
a sí mismo, porque se quedaría con una sesión con permisos que ya no tiene.

**Problema: la app se quedaba atascada con el token caducado.** Cuando el token caducaba, todas las
pantallas daban error y había que cerrar sesión a mano. La app no hacía nada con la respuesta 401. Ahora,
si llega un 401, borra la sesión y vuelve sola al login. Lo comprobé nada más instalarlo: la app saltó
al login porque mi token había caducado de verdad.

**Cambio de permisos: el empleado también ve la caja.** Al probar la app como empleado me di cuenta de
algo sin sentido: veía el importe de cada venta pero no la caja del día, que es solo la suma. Ocultar
un dato que se puede calcular no protege nada, y además es el empleado quien cobra y cierra la caja. Lo
que de verdad es información del negocio es el coste, y eso sigue siendo solo del administrador. Cambié
el permiso en el backend y la app a la vez.

**Problema repetido con los iconos:** el atributo que no compilaba volvió a aparecer en los iconos
nuevos, y en uno de ellos no se quitó porque los atributos estaban en otro orden. Desde entonces reviso
todos los archivos después de cada cambio automático, no solo el primero.

---

## 18/11/2026

Gestión del administrador: crear, editar y desactivar materias primas y productos, y editar recetas.

- El stock no se escribe al crear: empieza en 0 y sube con una entrada o una producción.
- La unidad y el tipo no se pueden cambiar después de crearlos.
- El precio de las materias primas se escribe por kilo o por litro, como en una factura, aunque el
  backend lo guarde por gramo.
- Si un producto de reventa se vende por menos de lo que cuesta, la app avisa, porque puede ser una
  oferta o un error al escribir.

**Problema: se podía desactivar una materia prima que usaba una receta.** Lo vi al revisar el backend
antes de hacer las pantallas. La producción la seguía gastando, pero ya no salía en el almacén y nadie
vería bajar su stock. Ahora no se deja desactivar si la usa algún producto activo, y el mensaje dice en
qué recetas está.

**Problema evitado:** al cambiar el nombre de un producto y volver, el detalle seguía enseñando el
nombre viejo, porque el título venía de la navegación. Ahora, al guardar, se abre el detalle de nuevo con
el nombre que ha guardado el backend.

**Inicio definitivo.** Saludo, avisos (materias primas bajo mínimo y, aunque no estaba en la maqueta,
productos agotados, porque en el mostrador es igual de importante saber que no queda ensaimada), la
producción del día sumada por producto, la caja y atajos a «Nueva venta» y «Producir». Los atajos
cambian a la pestaña correspondiente en lugar de abrir la pantalla encima de Inicio; si no, la barra
marcaría una pestaña y Atrás llevaría a otra.

Con esto la app ya tiene todas las funciones previstas.

**Problema: el login se quedaba «cargando» después de cerrar sesión.** Al volver al login, el botón de
entrar seguía con la animación de carga y no se podía pulsar. Lo peor es que además conservaba el usuario
y la contraseña de la persona anterior, y en una tienda con un solo móvil el siguiente empleado los
encontraría escritos. El estado del login seguía vivo porque la pantalla de login no forma parte de la
navegación. Ahora, al entrar bien, el formulario se vacía. Al probar el arreglo me pareció que no
funcionaba, pero era porque tenía instalada la versión anterior. Lección: antes de dar un arreglo por
malo, comprobar que estoy probando la versión nueva. Este fallo no lo podía encontrar ninguna prueba
automática; lo encontré usando la app.

---

## 05/12/2026

Tras varios días probando la app como si fuera un usuario, me he apuntado varias cosas para mejorar.

**Mensaje de los números.** Si se escribía un número negativo, el mensaje solo decía «escribe solo
números», sin explicar el problema. Ahora dice «números positivos» donde el 0 no vale y «sin signo menos»
donde sí vale, como en el stock mínimo.

**El stock mínimo 0.** Me pareció que no dejaba ponerlo, pero lo revisé en la app, el backend y la base
de datos y sí se puede. No era un fallo.

**Kilos y litros.** Las cantidades salían siempre en gramos («25.000 g»), que se lee mal. Ahora, desde
1000, se muestran en kg o litros, y al escribir hay un selector «g | kg». En la base de datos se sigue
guardando todo en gramos, así que no hizo falta tocarla. Si la cantidad tiene decimales de gramo se
queda en gramos, para no perder precisión al redondear.

**Volver a activar lo desactivado.** Al desactivar un producto, no había forma de recuperarlo. Y peor:
su nombre seguía ocupado, así que si intentabas crearlo de nuevo te decía que ya existía, pero no lo
veías en ninguna parte. Ahora, al final de cada lista del almacén, hay un enlace a los desactivados con
un botón para activarlos, y el mensaje del nombre repetido dice dónde encontrarlo. Al probarlo apareció
una materia prima, Maicena, que había desactivado hacía tiempo y que no se podía ver.

**Problema evitado:** una materia prima se podía desactivar si solo la usaban productos desactivados. Si
después se activaba uno de esos productos, gastaría una materia prima invisible. Ahora, antes de activar
un producto, se comprueba que su receta no use nada desactivado.

**Problema: el aviso se cortaba.** Ese error salía en un aviso pequeño de Android que solo enseña dos
líneas, y se cortaba justo antes de «actívala antes». Ahora los errores salen en un diálogo que se lee
entero.

**Detalle de cada producción.** En el historial aparecía «Producción #45», pero no había forma de verla.
Ahora se puede abrir y enseña qué se fabricó, quién, cuándo y qué materias primas gastó. Lo gastado sale
de los movimientos guardados y no de la receta actual, así que es lo que se gastó de verdad aunque la
receta cambie después.

**Problema con git:** al separar dos cambios en commits distintos, recuperar lo que había apartado dio un
conflicto. No se perdió nada, porque git lo guarda hasta que se resuelve, pero lo comprobé archivo por
archivo antes de borrarlo.

---

## 06/12/2026

Ahora también «Venta #…» abre su ticket desde el historial, igual que las producciones. He escrito una
guía con todas las pantallas, cómo llegar a ellas y qué ve cada rol, que me servirá para el manual de
usuario.

Valoré añadir fotos a los productos, pero supone bastante trabajo (subir y guardar imágenes en el
servidor y mostrarlas en la app). Lo dejo como línea futura.

**Datos realistas.** Para la defensa quería datos que parecieran de una panadería de verdad. Escribí un
pequeño programa en Python que simula seis semanas de actividad: producción cada mañana, más de 5.000
ventas, pedidos al proveedor, pan que sobra cada noche, recuentos semanales, una subida de precio del
croissant a mitad (los tickets antiguos conservan el precio viejo) y una empleada que deja de trabajar.
Las fechas son relativas al día en que se cargan, así que la actividad siempre termina «hoy».

Al principio quise preparar una base de datos aparte solo para la demo, pero añadía pasos que podían
fallar el día de la defensa. Al final cargué los datos una sola vez en mi base de datos de siempre,
conservando mi usuario, y sigo trabajando sobre ellos.

Por el camino hubo varios problemas:

- **El historial podía enseñar stock negativo**, porque en la simulación algunas operaciones tenían una
  hora que no cuadraba con el orden en que se hacían. Lo detecté con una comprobación que recorre los
  movimientos por orden de fecha y lo corregí.
- **La panadería se quedaba sin nada.** Los mínimos que había puesto a ojo eran de medio día de consumo.
  Los calculé a partir de las recetas y los ajusté a unos tres días.
- **La primera carga falló sin borrar nada**, por una diferencia entre la terminal que uso y bash al
  tratar una lista. La repetí y fue bien. Antes había hecho una copia de seguridad de mis datos.
- **Huevos con decimales.** Al revisar los datos vi «74,4 ud» de huevos, porque las recetas usan
  fracciones de huevo. Lo cambié a huevo líquido en gramos, que además es lo que usan los obradores.

**Despliegue con Docker.** Comparé tres opciones: dejarlo en local, Docker Compose o un servidor en la
nube. Elegí Docker Compose como forma de instalar el servidor, pero sin cambiar la defensa, que seguirá
en local. Con un solo comando se arrancan MySQL y el backend, cada uno en su contenedor, y las
contraseñas van en un archivo que no se sube. Lo probé entero: se crean las tablas y el administrador,
la app se conecta sin cambios y los datos se conservan al reiniciar.

**Problema: la hora en Docker.** Dentro de los contenedores la hora era una menos que aquí. Las ventas se
habrían guardado con la hora mal y «hoy» empezaría tarde. Lo arreglé indicando la zona horaria de Madrid.

Para terminar, hice las capturas de las pantallas principales y rehíce el README con ellas.

---

## 07/12/2026

He pasado los diagramas de la memoria al repositorio, escritos como texto para poder editarlos, y
exportados en imagen para la memoria. Los he actualizado al estado final: en los casos de uso la caja ya
es también del empleado, y el Gantt tiene las fechas reales. El de casos de uso lo hice con PlantUML,
porque con Mermaid salía ilegible y sin la notación UML correcta. También guardé la maqueta y el icono.

Después repasé la memoria entera con la app delante. Encontré datos de la primera entrega que ya no eran
ciertos (pantallas «en desarrollo», cifras antiguas, Docker «previsto»), dos fuentes que se habían
perdido al pegar el texto y un par de frases que no coincidían con cómo funciona la app. Las cifras del
presupuesto las revisé una a una y cuadran.

Últimas pruebas antes de entregar: todas correctas, tanto las del servidor como las de la app.

Versión entregada: `V1.0_EntregaFinal`.

### Pendiente

- Ensayar la demostración y grabar el vídeo de reserva.
- Preparar la presentación.

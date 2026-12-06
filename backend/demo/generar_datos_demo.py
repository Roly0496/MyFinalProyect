"""
Genera datos-demo.sql: seis semanas de actividad simulada de la panadería.

datos-demo.sql se cargó una sola vez en la base de datos de trabajo (con todas las tablas vacías salvo
usuario) y desde entonces se trabaja sobre esos datos. Este archivo queda como documentación de cómo
se generaron. Para volver a generar el SQL:

    python3 generar_datos_demo.py

Ideas principales:
- Semilla fija: el azar siempre sale igual, así que el resultado es siempre el mismo.
- Fechas relativas: el SQL no lleva fechas fijas sino «hace N días a tal hora»
  (TIMESTAMP(CURDATE() - INTERVAL N DAY, 'hh:mm:ss')). MySQL las calcula al cargar el archivo, así
  que la actividad termina siempre el día en que se carga, y el contenido es idéntico cada vez.
- Se respetan las reglas del backend: el stock solo cambia con movimientos, nunca queda en negativo,
  no se produce sin materias primas ni se vende sin stock, y el stock final de cada materia prima y
  de cada producto es la suma de sus movimientos.
"""

import random
from decimal import Decimal, ROUND_HALF_UP
from pathlib import Path

SEMILLA = 2026
DIAS = 42  # seis semanas; el último día es «hoy»
HOY = DIAS - 1
# El día de hoy solo tiene la producción de la mañana y ventas hasta esta hora, para que Inicio
# enseñe siempre lo mismo cargue a la hora que se cargue.
HORA_FIN_HOY = 10 * 60

# Contraseña de todos los usuarios de la demo: horneo2026 (BCrypt, generada una vez con htpasswd).
HASH_DEMO = "$2a$10$tVX9u7hxUYmAtKWWHqVC7eYjGHeq7A4AjBgsVe.Jqz3sF8vdIn6Py"

azar = random.Random(SEMILLA)
D = Decimal
DOS = D("0.01")


def dec(valor):
    return D(str(valor)).quantize(DOS, ROUND_HALF_UP)


# ---------------------------------------------------------------------------------------------------
# Catálogo
# ---------------------------------------------------------------------------------------------------

# Lo que hace la dueña (pedidos, recuentos, cubrir libranzas) queda a nombre del administrador que ya
# existe en la base de datos, para seguir entrando con el usuario de siempre. Los empleados se añaden.
# (clave, nombre, username, activo)
EMPLEADOS = [
    (2, "Brais Otero", "brais", True),      # obrador: produce cada mañana
    (3, "Sara Vázquez", "sara", True),      # mostrador de mañana
    (4, "Iago Pereira", "iago", True),      # mostrador de tarde (desde la semana 3)
    (5, "Noa Castro", "noa", False),        # tarde las dos primeras semanas; ya no está
]
LUCIA, BRAIS, SARA, IAGO, NOA = 1, 2, 3, 4, 5
# En el SQL, cada usuario es una variable con su id real, que se busca al cargar.
VARIABLE_USUARIO = {LUCIA: "@admin", BRAIS: "@brais", SARA: "@sara", IAGO: "@iago", NOA: "@noa"}

# nombre: (id, unidad, mínimo, precio por unidad base, envase del proveedor, activa)
# El mínimo es más o menos lo que se gasta en tres días.
MATERIAS = {
    "Harina de trigo T55": (1, "GRAMO", 60000, "0.000780", 25000, True),
    "Harina de fuerza":    (2, "GRAMO", 30000, "0.000950", 25000, True),
    "Mantequilla":         (3, "GRAMO", 9000, "0.008500", 5000, True),
    "Azúcar":              (4, "GRAMO", 7500, "0.001100", 10000, True),
    "Sal":                 (5, "GRAMO", 1500, "0.000400", 5000, True),
    "Levadura fresca":     (6, "GRAMO", 1500, "0.004500", 1000, True),
    # Huevo líquido en briks de 1 kg, como en los obradores: en gramos, las recetas no gastan fracciones
    # de huevo (con huevos enteros saldría un stock de «74,4 ud»). 1 huevo son unos 50 g.
    "Huevo líquido pasteurizado": (7, "GRAMO", 5000, "0.004200", 1000, True),
    "Leche entera":        (8, "MILILITRO", 3000, "0.000950", 12000, True),
    "Chocolate negro":     (9, "GRAMO", 2000, "0.012000", 5000, True),
    "Almendra molida":     (10, "GRAMO", 2000, "0.011000", 5000, True),
    "Aceite de oliva":     (11, "MILILITRO", 2000, "0.006500", 5000, True),
    "Cacao en polvo":      (12, "GRAMO", 200, "0.009000", 1000, True),
    "Canela molida":       (13, "GRAMO", 30, "0.020000", 500, True),
    "Maicena":             (14, "GRAMO", 500, "0.002400", 1000, False),  # ya no se usa
}

# nombre: (id, tipo, precio de venta, precio de compra, activo)
PRODUCTOS = {
    "Barra de pan":            (1, "ELABORADO", "0.90", None, True),
    "Hogaza gallega":          (2, "ELABORADO", "3.20", None, True),
    "Croissant":               (3, "ELABORADO", "1.30", None, True),
    "Napolitana de chocolate": (4, "ELABORADO", "1.50", None, True),
    "Magdalena":               (5, "ELABORADO", "0.80", None, True),
    "Palmera":                 (6, "ELABORADO", "1.40", None, True),
    "Brownie":                 (7, "ELABORADO", "2.20", None, True),
    "Tarta de Santiago":       (8, "ELABORADO", "3.00", None, True),  # porción
    "Galleta de mantequilla":  (9, "ELABORADO", "0.60", None, True),
    "Ensaimada":               (10, "ELABORADO", "1.60", None, False),  # se dejó de hacer
    "Zumo de naranja":         (11, "REVENTA", "1.80", "0.85", True),
    "Agua mineral":            (12, "REVENTA", "1.00", "0.30", True),
    "Refresco de cola":        (13, "REVENTA", "1.60", "0.55", True),
    "Batido de cacao":         (14, "REVENTA", "1.20", "0.50", True),
}

# El croissant subió de precio a mitad de la simulación: los tickets antiguos conservan el de
# entonces (el precio se copia en cada línea de venta), y así se puede enseñar en la demo.
PRECIO_ANTIGUO = {"Croissant": ("1.20", 21)}  # precio hasta el día 21

# Recetas: cantidad de cada materia prima para 1 unidad de producto.
RECETAS = {
    "Barra de pan": {"Harina de trigo T55": 180, "Sal": 3.5, "Levadura fresca": 3},
    "Hogaza gallega": {"Harina de fuerza": 450, "Sal": 9, "Levadura fresca": 6},
    "Croissant": {"Harina de fuerza": 45, "Mantequilla": 25, "Azúcar": 6, "Leche entera": 12,
                  "Huevo líquido pasteurizado": 5, "Levadura fresca": 2, "Sal": 1},
    "Napolitana de chocolate": {"Harina de fuerza": 50, "Mantequilla": 25, "Chocolate negro": 12,
                                "Azúcar": 6, "Levadura fresca": 2, "Huevo líquido pasteurizado": 5},
    "Magdalena": {"Harina de trigo T55": 25, "Azúcar": 20, "Huevo líquido pasteurizado": 20, "Aceite de oliva": 20,
                  "Leche entera": 10},
    "Palmera": {"Harina de trigo T55": 40, "Mantequilla": 30, "Azúcar": 15},
    "Brownie": {"Chocolate negro": 30, "Mantequilla": 20, "Azúcar": 25, "Huevo líquido pasteurizado": 25,
                "Harina de trigo T55": 12, "Cacao en polvo": 5},
    "Tarta de Santiago": {"Almendra molida": 50, "Azúcar": 45, "Huevo líquido pasteurizado": 30, "Canela molida": 0.3},
    "Galleta de mantequilla": {"Harina de trigo T55": 15, "Mantequilla": 8, "Azúcar": 6},
    "Ensaimada": {"Harina de fuerza": 60, "Mantequilla": 15, "Azúcar": 12, "Huevo líquido pasteurizado": 10,
                  "Levadura fresca": 3},
}
ULTIMO_DIA_ENSAIMADA = 9  # se produjo y vendió hasta el día 9; el día 10 se desactivó

# En el último pedido antes de hoy, el proveedor de lácteos no sirvió estas dos: por eso hoy salen
# «Bajo mínimo» en Inicio, que es lo que se quiere enseñar en la demo.
NO_SERVIDAS = {"Mantequilla", "Huevo líquido pasteurizado"}
ULTIMO_PEDIDO = max(d for d in range(HOY) if d % 7 in (0, 3))

# Producción: unidades que se venden en un día normal, lote mínimo y días que aguanta a la venta.
# El pan solo dura un día: lo que sobra por la noche es merma.
PLAN = {
    "Barra de pan": (95, 10, 1),
    "Hogaza gallega": (14, 2, 1),
    "Croissant": (42, 6, 2),
    "Napolitana de chocolate": (28, 6, 2),
    "Magdalena": (30, 12, 3),
    "Palmera": (14, 6, 3),
    "Brownie": (10, 4, 3),
    "Tarta de Santiago": (12, 4, 3),
    "Galleta de mantequilla": (25, 12, 5),
    "Ensaimada": (10, 4, 2),
}

# Más gente los dos días de «fin de semana» del ciclo semanal (los días 5 y 6 de cada siete).
FACTOR_DIA = [1.0, 0.9, 0.95, 1.0, 1.1, 1.35, 1.25]

# Preferencias de los clientes por la mañana y por la tarde (pesos relativos).
PESOS_MANANA = {"Barra de pan": 40, "Croissant": 16, "Napolitana de chocolate": 11, "Hogaza gallega": 5,
                "Magdalena": 6, "Palmera": 4, "Brownie": 2, "Tarta de Santiago": 2,
                "Galleta de mantequilla": 3, "Ensaimada": 4, "Zumo de naranja": 7, "Agua mineral": 3,
                "Refresco de cola": 2, "Batido de cacao": 3}
PESOS_TARDE = {"Barra de pan": 34, "Croissant": 4, "Napolitana de chocolate": 6, "Hogaza gallega": 6,
               "Magdalena": 10, "Palmera": 7, "Brownie": 6, "Tarta de Santiago": 7,
               "Galleta de mantequilla": 8, "Ensaimada": 2, "Zumo de naranja": 3, "Agua mineral": 6,
               "Refresco de cola": 6, "Batido de cacao": 6}

# Reventa: stock al que se repone dos veces por semana (días 1 y 4 del ciclo) y envase del distribuidor.
REPOSICION_REVENTA = {"Zumo de naranja": (36, 12), "Agua mineral": (48, 24), "Refresco de cola": (36, 12),
                      "Batido de cacao": (30, 6)}


# ---------------------------------------------------------------------------------------------------
# Estado de la simulación
# ---------------------------------------------------------------------------------------------------

stock_mp = {nombre: D(0) for nombre in MATERIAS}
stock_prod = {nombre: 0 for nombre in PRODUCTOS}
lotes = {nombre: [] for nombre in PLAN}  # [día de producción, unidades] de lo que queda a la venta

producciones = []  # (id, día, minuto, producto, cantidad, usuario)
ventas = []        # (id, día, minuto, usuario, total)
detalles = []      # (id, venta_id, producto, cantidad, precio)
movimientos = []   # dict con los campos de la tabla
n_albaran = [4810]


def mov(dia, minuto, tipo, cantidad, usuario, materia=None, producto=None, motivo=None,
        produccion=None, venta=None):
    movimientos.append(dict(dia=dia, minuto=minuto, tipo=tipo, cantidad=cantidad, usuario=usuario,
                            materia=materia, producto=producto, motivo=motivo,
                            produccion=produccion, venta=venta))


def mover_mp(dia, minuto, nombre, cantidad, tipo, usuario, **extra):
    cantidad = dec(cantidad)
    assert cantidad != 0
    nuevo = stock_mp[nombre] + cantidad
    assert nuevo >= 0, f"{nombre} quedaría en negativo el día {dia}"
    stock_mp[nombre] = nuevo
    mov(dia, minuto, tipo, cantidad, usuario, materia=nombre, **extra)


def mover_prod(dia, minuto, nombre, cantidad, tipo, usuario, **extra):
    assert cantidad != 0
    nuevo = stock_prod[nombre] + cantidad
    assert nuevo >= 0, f"{nombre} quedaría en negativo el día {dia}"
    stock_prod[nombre] = nuevo
    mov(dia, minuto, tipo, D(cantidad), usuario, producto=nombre, **extra)


def quitar_de_lotes(nombre, cantidad):
    # Se vende primero lo más antiguo (FIFO), como en una panadería real.
    if nombre not in lotes:
        return
    for lote in lotes[nombre]:
        tomar = min(lote[1], cantidad)
        lote[1] -= tomar
        cantidad -= tomar
        if cantidad == 0:
            break
    lotes[nombre] = [lote for lote in lotes[nombre] if lote[1] > 0]


def precio(nombre, dia):
    if nombre in PRECIO_ANTIGUO and dia <= PRECIO_ANTIGUO[nombre][1]:
        return D(PRECIO_ANTIGUO[nombre][0])
    return D(PRODUCTOS[nombre][2])


def activo_en(nombre, dia):
    return nombre != "Ensaimada" or dia <= ULTIMO_DIA_ENSAIMADA


# ---------------------------------------------------------------------------------------------------
# Un día de la panadería
# ---------------------------------------------------------------------------------------------------

def inventario_inicial():
    # Lo que había en el almacén al empezar: se registra como entrada para que stock e historial cuadren.
    for nombre, (_, _, minimo, _, envase, _) in MATERIAS.items():
        cantidad = envase * max(1, round(minimo * 3 / envase))
        mover_mp(0, 4 * 60 + 30, nombre, cantidad, "ENTRADA", LUCIA, motivo="Inventario inicial")
    for nombre, (objetivo, _) in REPOSICION_REVENTA.items():
        mover_prod(0, 4 * 60 + 40, nombre, objetivo, "ENTRADA", LUCIA, motivo="Inventario inicial")


def producir(dia):
    obrador = LUCIA if dia % 7 == 3 else BRAIS  # Brais libra el día 3 de cada ciclo
    factor = FACTOR_DIA[dia % 7]
    minuto = 5 * 60 + 30
    for nombre, (base, lote, _) in PLAN.items():
        if not activo_en(nombre, dia):
            continue
        objetivo = base * factor * azar.uniform(1.02, 1.12)
        falta = objetivo - stock_prod[nombre]
        if falta <= 0:
            continue
        cantidad = int(-(-falta // lote) * lote)  # redondeo hacia arriba al lote
        # No se puede producir más de lo que permiten las materias primas.
        receta = RECETAS[nombre]
        posible = min(int(stock_mp[mp] / dec(c)) for mp, c in receta.items())
        cantidad = min(cantidad, posible // lote * lote)
        if cantidad <= 0:
            continue
        pid = len(producciones) + 1
        producciones.append((pid, dia, minuto, nombre, cantidad, obrador))
        for mp, c in sorted(receta.items(), key=lambda par: MATERIAS[par[0]][0]):
            mover_mp(dia, minuto, mp, -dec(c) * cantidad, "PRODUCCION", obrador, produccion=pid)
        mover_prod(dia, minuto, nombre, cantidad, "PRODUCCION", obrador, produccion=pid)
        lotes[nombre].append([dia, cantidad])
        minuto += azar.randint(6, 14)


def comprar(dia):
    # Pedido al proveedor los días 0 y 3 de cada ciclo: lo que tiene menos del doble del mínimo (unos
    # seis días de consumo) se pide hasta tener unas tres veces y pico el mínimo (unos diez días).
    if dia % 7 not in (0, 3) or dia == HOY:
        return
    minuto = 8 * 60 + 30
    for nombre, (_, _, minimo, _, envase, activa) in MATERIAS.items():
        if not activa or stock_mp[nombre] >= D(minimo) * 2:
            continue
        if dia == ULTIMO_PEDIDO and nombre in NO_SERVIDAS:
            continue
        cantidad = 0
        while stock_mp[nombre] + cantidad < D(minimo) * D("3.3"):
            cantidad += envase
        n_albaran[0] += 1
        mover_mp(dia, minuto, nombre, cantidad, "ENTRADA", LUCIA, motivo=f"Albarán {n_albaran[0]}")
        minuto += 2


def reponer_reventa(dia):
    if dia % 7 not in (1, 4) or dia == HOY:
        return
    # A las 7:15, antes de abrir: así todas las ventas del día van después de la reposición.
    minuto = 7 * 60 + 15
    for nombre, (objetivo, envase) in REPOSICION_REVENTA.items():
        cantidad = 0
        while stock_prod[nombre] + cantidad < objetivo:
            cantidad += envase
        if cantidad:
            n_albaran[0] += 1
            mover_prod(dia, minuto, nombre, cantidad, "ENTRADA", LUCIA, motivo=f"Albarán {n_albaran[0]}")
            minuto += 2


def vendedor(dia, minuto):
    if minuto < 15 * 60:
        return LUCIA if dia % 7 == 2 else SARA  # Sara libra el día 2 de cada ciclo
    if dia % 7 == 0:
        return LUCIA  # libranza de tarde
    return NOA if dia < 14 else IAGO


def minuto_de_venta(manana):
    if manana:
        # Más clientes a primera hora (de 8 a 10) que a mediodía.
        tramo = azar.choices([(450, 480), (480, 600), (600, 720), (720, 840)], weights=[10, 45, 30, 15])[0]
    else:
        tramo = azar.choices([(1020, 1110), (1110, 1230)], weights=[45, 55])[0]
    return azar.randint(*tramo)


def vender(dia):
    factor = FACTOR_DIA[dia % 7]
    clientes = round(125 * factor * azar.uniform(0.9, 1.1))
    horas = sorted(minuto_de_venta(azar.random() < 0.68) for _ in range(clientes))
    if dia == HOY:
        horas = [h for h in horas if h < HORA_FIN_HOY]
    for minuto in horas:
        pesos = PESOS_MANANA if minuto < 15 * 60 else PESOS_TARDE
        candidatos = [n for n in pesos if activo_en(n, dia)]
        lineas = {}
        for _ in range(azar.choices([1, 2, 3], weights=[55, 33, 12])[0]):
            nombre = azar.choices(candidatos, weights=[pesos[n] for n in candidatos])[0]
            if nombre in lineas:
                continue
            if nombre == "Barra de pan":
                cantidad = azar.choices([1, 2, 3, 4], weights=[50, 32, 12, 6])[0]
            elif nombre in ("Croissant", "Magdalena", "Galleta de mantequilla"):
                cantidad = azar.choices([1, 2, 3, 6], weights=[50, 30, 10, 10])[0]
            else:
                cantidad = azar.choices([1, 2], weights=[75, 25])[0]
            # Si no queda bastante, se lleva lo que haya (y si no hay nada, no lo compra).
            cantidad = min(cantidad, stock_prod[nombre])
            if cantidad > 0:
                lineas[nombre] = cantidad
        if not lineas:
            continue
        usuario = vendedor(dia, minuto)
        vid = len(ventas) + 1
        total = sum(precio(n, dia) * c for n, c in lineas.items())
        ventas.append((vid, dia, minuto, usuario, total))
        for nombre, cantidad in lineas.items():
            detalles.append((len(detalles) + 1, vid, nombre, cantidad, precio(nombre, dia)))
            mover_prod(dia, minuto, nombre, -cantidad, "VENTA", usuario, venta=vid)
            quitar_de_lotes(nombre, cantidad)


def cerrar(dia):
    if dia == HOY:
        return
    cierre = LUCIA if dia % 7 == 0 else (NOA if dia < 14 else IAGO)
    minuto = 20 * 60 + 40
    # Algún accidente de vez en cuando. Van antes que la merma de cierre y a una hora en la que ya no
    # hay ventas ni compras después, para que el orden por fecha sea el mismo que el de la simulación.
    if azar.random() < 0.12:
        nombre = azar.choice(["Croissant", "Napolitana de chocolate", "Palmera", "Brownie"])
        if stock_prod[nombre] > 0:
            mover_prod(dia, 20 * 60 + 35, nombre, -1, "MERMA", cierre, motivo="Se cayó al suelo")
            quitar_de_lotes(nombre, 1)
    # El huevo solo lo gasta la producción de primera hora: a las 9:10 ya llegó el pedido.
    if azar.random() < 0.08 and stock_mp["Huevo líquido pasteurizado"] >= 1000:
        mover_mp(dia, 9 * 60 + 10, "Huevo líquido pasteurizado", -1000, "MERMA", LUCIA, motivo="Brik abierto caducado")
    # Lo que ya no se puede vender mañana se retira como merma.
    for nombre, (_, _, dura) in PLAN.items():
        caducado = sum(c for d, c in lotes[nombre] if dia - d + 1 >= dura)
        if caducado > 0:
            motivo = "Pan sobrante del día" if dura == 1 else f"Caducado: más de {dura} días a la venta"
            mover_prod(dia, minuto, nombre, -caducado, "MERMA", cierre, motivo=motivo)
            lotes[nombre] = [[d, c] for d, c in lotes[nombre] if dia - d + 1 < dura]
            minuto += 1
    # La ensaimada se dejó de hacer: lo que quedaba se retiró antes de desactivarla.
    if dia == ULTIMO_DIA_ENSAIMADA and stock_prod["Ensaimada"] > 0:
        mover_prod(dia, minuto, "Ensaimada", -stock_prod["Ensaimada"], "MERMA", LUCIA,
                   motivo="Se deja de elaborar")
        lotes["Ensaimada"] = []
    # Recuento semanal el último día del ciclo: pequeñas diferencias de báscula.
    if dia % 7 == 6:
        for nombre in azar.sample(["Harina de trigo T55", "Harina de fuerza", "Azúcar", "Mantequilla"], 2):
            diferencia = dec(-azar.randint(50, 400))
            if stock_mp[nombre] + diferencia >= 0:
                mover_mp(dia, 21 * 60, nombre, diferencia, "AJUSTE", LUCIA, motivo="Recuento semanal")


def simular():
    inventario_inicial()
    for dia in range(DIAS):
        producir(dia)
        comprar(dia)
        reponer_reventa(dia)
        vender(dia)
        cerrar(dia)


# ---------------------------------------------------------------------------------------------------
# SQL
# ---------------------------------------------------------------------------------------------------

def fecha(dia, minuto, segundo=0):
    hace = HOY - dia
    hora = f"{minuto // 60:02d}:{minuto % 60:02d}:{segundo:02d}"
    if hace == 0:
        return f"TIMESTAMP(CURDATE(), '{hora}')"
    return f"TIMESTAMP(CURDATE() - INTERVAL {hace} DAY, '{hora}')"


def texto(valor):
    if valor is None:
        return "NULL"
    return "'" + str(valor).replace("'", "''") + "'"


def insertar(tabla, columnas, filas, tamano=400):
    lineas = []
    for i in range(0, len(filas), tamano):
        bloque = filas[i:i + tamano]
        lineas.append(f"INSERT INTO {tabla} ({', '.join(columnas)}) VALUES")
        lineas.append(",\n".join("  (" + ", ".join(fila) + ")" for fila in bloque) + ";")
    return "\n".join(lineas)


def generar_sql():
    # Los movimientos se guardan en orden de fecha, como los habría guardado el backend.
    movimientos.sort(key=lambda m: (m["dia"], m["minuto"]))
    id_mp = {n: v[0] for n, v in MATERIAS.items()}
    id_prod = {n: v[0] for n, v in PRODUCTOS.items()}

    cabecera = "\n".join([
        "-- =====================================================================",
        "-- Horneo - Datos de la demostración (generado por generar_datos_demo.py; no editar a mano)",
        "-- =====================================================================",
        "-- Seis semanas de actividad simulada que terminan el día en que se carga el archivo: las",
        "-- fechas se calculan con CURDATE(). Se carga una vez, con todas las tablas vacías salvo usuario.",
        "-- Lo de la dueña queda a nombre del administrador que ya existe; se añaden los empleados",
        "-- brais, sara, iago y noa (desactivada). Contraseña de los empleados nuevos: horneo2026",
        "-- =====================================================================",
        "",
        "SET NAMES utf8mb4;",
        "START TRANSACTION;",
    ])
    partes = [cabecera]
    # El administrador que ya existe (si no hay ninguno, @admin queda NULL, el primer movimiento falla
    # porque usuario_id es NOT NULL y no se carga nada). INSERT IGNORE: si ya hay un usuario con ese
    # username, se deja como está y se usa ese.
    usuarios = ["SET @admin := (SELECT id FROM usuario WHERE rol = 'ADMIN' AND activo = TRUE ORDER BY id LIMIT 1);"]
    usuarios.append(insertar("usuario", ["nombre", "username", "password_hash", "rol", "activo"], [
        [texto(n), texto(u), texto(HASH_DEMO), "'EMPLEADO'", "TRUE" if a else "FALSE"]
        for _, n, u, a in EMPLEADOS]).replace("INSERT INTO", "INSERT IGNORE INTO"))
    for clave, _, u, _ in EMPLEADOS:
        usuarios.append(f"SET {VARIABLE_USUARIO[clave]} := (SELECT id FROM usuario WHERE username = '{u}');")
    partes.append("\n".join(usuarios))
    partes.append(insertar("materia_prima",
                           ["id", "nombre", "unidad", "stock_actual", "stock_minimo", "precio_unitario", "activo"], [
        [str(i), texto(n), texto(u), str(stock_mp[n]), str(dec(m)), p, "TRUE" if a else "FALSE"]
        for n, (i, u, m, p, _, a) in MATERIAS.items()]))
    partes.append(insertar("producto",
                           ["id", "nombre", "tipo", "precio_venta", "precio_compra", "stock_actual", "activo"], [
        [str(i), texto(n), texto(t), pv, pc if pc else "NULL", str(stock_prod[n]), "TRUE" if a else "FALSE"]
        for n, (i, t, pv, pc, a) in PRODUCTOS.items()]))
    filas = []
    for producto, receta in RECETAS.items():
        for mp, c in receta.items():
            filas.append([str(len(filas) + 1), str(id_prod[producto]), str(id_mp[mp]), str(dec(c))])
    partes.append(insertar("ingrediente", ["id", "producto_id", "materia_prima_id", "cantidad"], filas))
    partes.append(insertar("produccion", ["id", "fecha", "producto_id", "cantidad", "usuario_id"], [
        [str(i), fecha(d, m), str(id_prod[p]), str(c), VARIABLE_USUARIO[u]] for i, d, m, p, c, u in producciones]))
    partes.append(insertar("venta", ["id", "fecha", "usuario_id", "total"], [
        [str(i), fecha(d, m, i % 60), VARIABLE_USUARIO[u], str(t)] for i, d, m, u, t in ventas]))
    partes.append(insertar("detalle_venta", ["id", "venta_id", "producto_id", "cantidad", "precio_unitario"], [
        [str(i), str(v), str(id_prod[p]), str(c), str(pr)] for i, v, p, c, pr in detalles]))
    segundo_venta = {i: i % 60 for i, *_ in ventas}
    partes.append(insertar("movimiento", ["id", "fecha", "tipo", "materia_prima_id", "producto_id", "cantidad",
                                          "motivo", "usuario_id", "produccion_id", "venta_id"], [
        [str(i + 1), fecha(m["dia"], m["minuto"], segundo_venta.get(m["venta"], 0)), texto(m["tipo"]),
         str(id_mp[m["materia"]]) if m["materia"] else "NULL",
         str(id_prod[m["producto"]]) if m["producto"] else "NULL",
         str(m["cantidad"]), texto(m["motivo"]), VARIABLE_USUARIO[m["usuario"]],
         str(m["produccion"]) if m["produccion"] else "NULL",
         str(m["venta"]) if m["venta"] else "NULL"]
        for i, m in enumerate(movimientos)]))
    partes += ["", "COMMIT;", ""]
    return "\n\n".join(partes)


def comprobar():
    # El stock final de cada elemento tiene que ser la suma de sus movimientos.
    for nombre in MATERIAS:
        suma = sum(m["cantidad"] for m in movimientos if m["materia"] == nombre)
        assert suma == stock_mp[nombre], nombre
    for nombre in PRODUCTOS:
        suma = sum(m["cantidad"] for m in movimientos if m["producto"] == nombre)
        assert suma == stock_prod[nombre], nombre
    # Recorriendo los movimientos por orden de fecha (como el historial), el stock nunca baja de cero.
    saldo = {}
    for m in sorted(movimientos, key=lambda m: (m["dia"], m["minuto"])):
        clave = m["materia"] or m["producto"]
        saldo[clave] = saldo.get(clave, D(0)) + m["cantidad"]
        assert saldo[clave] >= 0, (clave, m["dia"], m["minuto"])
    # Y el total de cada venta, la suma de sus líneas.
    por_venta = {}
    for _, v, _, c, pr in detalles:
        por_venta[v] = por_venta.get(v, D(0)) + pr * c
    assert all(por_venta[i] == t for i, _, _, _, t in ventas)


def resumen():
    print(f"Producciones: {len(producciones)}  Ventas: {len(ventas)}  Líneas: {len(detalles)}  "
          f"Movimientos: {len(movimientos)}")
    print("Hoy:", sum(1 for v in ventas if v[1] == HOY), "ventas,",
          sum(v[4] for v in ventas if v[1] == HOY), "€ de caja,",
          sum(1 for p in producciones if p[1] == HOY), "producciones")
    print("Bajo mínimo:", [n for n, v in MATERIAS.items() if v[5] and stock_mp[n] < v[2]])
    print("Agotados:", [n for n, v in PRODUCTOS.items() if v[4] and stock_prod[n] == 0])


if __name__ == "__main__":
    simular()
    comprobar()
    destino = Path(__file__).with_name("datos-demo.sql")
    destino.write_text(generar_sql(), encoding="utf-8")
    resumen()
    print("Escrito", destino)

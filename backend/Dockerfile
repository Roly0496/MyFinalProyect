# Imagen del backend de Horneo, en dos etapas:
#   1. «compilacion»: con el JDK y Maven se genera el .jar.
#   2. la imagen final: solo el JRE y el .jar. No lleva el código fuente ni Maven, así que es más
#      pequeña y tiene menos cosas que puedan fallar o atacarse.
#
# La construye docker-compose.yml (en la raíz del proyecto); no hace falta usarla a mano.

# ---- Etapa 1: compilar ----
FROM eclipse-temurin:21-jdk AS compilacion
WORKDIR /app

# Primero solo lo necesario para descargar las dependencias. Docker guarda cada paso en caché: si
# después solo cambia el código, no vuelve a descargar todas las dependencias de Maven.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw dependency:go-offline -q

COPY src/ src/
# Las pruebas no se ejecutan aquí: necesitan su propia base de datos y ya se pasan al desarrollar.
RUN ./mvnw package -DskipTests -q

# ---- Etapa 2: ejecutar ----
FROM eclipse-temurin:21-jre
WORKDIR /app

# Un usuario sin privilegios: si alguien encontrara un fallo en el backend, no tendría permisos de
# administrador dentro del contenedor.
RUN useradd --system --no-create-home horneo
USER horneo

COPY --from=compilacion /app/target/*.jar horneo.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "horneo.jar"]

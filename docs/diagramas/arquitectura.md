# Arquitectura general - Horneo

La aplicación Android se comunica con la API REST mediante peticiones HTTP con JSON, y solo la API
accede a la base de datos. Dentro de cada parte, las capas dependen únicamente de la inmediatamente
inferior.

GitHub dibuja el diagrama automáticamente. Para exportarlo como imagen: copiar el bloque en
https://mermaid.live

```mermaid
flowchart LR
    subgraph APP["Teléfono Android · aplicación Horneo (Kotlin)"]
        direction TB
        P["Pantallas<br/>Jetpack Compose y Material 3"] --> VM["ViewModel<br/>estado de cada pantalla"]
        VM --> RA["Repositorios<br/>devuelven Result"]
        RA --> HTTP["Cliente HTTP<br/>Retrofit, OkHttp y kotlinx.serialization"]
        RA --> DS[("DataStore<br/>sesión y token")]
    end

    subgraph API["Servidor · API REST (Java 21 y Spring Boot)"]
        direction TB
        INT["Interceptor de autenticación<br/>JWT y permisos por rol"] --> CTRL["Controladores REST<br/>validación y DTO"]
        CTRL --> SERV["Servicios<br/>reglas de negocio y transacciones"]
        SERV --> RS["Repositorios<br/>Spring Data JPA"]
    end

    subgraph BD["Base de datos"]
        direction TB
        FLY["Flyway<br/>migraciones del esquema"] -.-> MYSQL[("MySQL<br/>8 tablas")]
    end

    APP -- "HTTPS · JSON · cabecera Authorization" --> API
    API -- "JDBC · SQL" --> BD
```

En producción, el servidor y la base de datos se ejecutan en contenedores con Docker Compose (ver
`docker-compose.yml` en la raíz del repositorio).

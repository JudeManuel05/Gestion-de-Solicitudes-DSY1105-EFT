# Gestión de Solicitudes – DSY1105 (Evaluación Final Transversal)

Aplicación Android que registra y da seguimiento a las solicitudes que los clientes envían a una empresa de servicios informáticos (hoy llegan por WhatsApp y se pierden). Esta entrega evoluciona la app de la Evaluación 2: la información ya no vive solo en el teléfono, sino en **microservicios propios en Spring Boot** con **persistencia remota** y una **copia local** para consultar sin conexión, además de consumir una **API externa** e incluir **pruebas unitarias**.

## Roles y cuentas de prueba
Todas las cuentas usan la clave **`demo123`** (se crean solas al iniciar ms-usuarios).

| Cuenta | Rol | Qué puede hacer |
|---|---|---|
| `cliente@demo.cl` | Cliente | Crea, edita y elimina **sus** solicitudes y ve qué técnico las atiende |
| `admin@demo.cl` | Administrador | Ve **todas** las solicitudes y **asigna cada caso a un técnico** |
| `tecnico@demo.cl` | Técnico | Ve **los casos que le asignaron** y actualiza su estado |
| `tecnico2@demo.cl` | Técnico | Segundo técnico, para mostrar que cada uno ve solo lo suyo |

Las cuentas nuevas se crean desde la app (*Crear cuenta*) y siempre son de tipo Cliente.

Flujo: el **cliente** registra la solicitud → el **administrador** la asigna a un técnico (queda guardado quién la asignó y pasa a *En revisión*) → el **técnico** la ve en *Mis casos asignados* y cambia el estado (*En proceso*, *Resuelta*, *Cerrada*).

## Funcionalidades
- Inicio de sesión, **registro**, **recuperación de contraseña** y **modificación de perfil**.
- Crear, consultar, editar y eliminar solicitudes, con asignación a técnicos y cambio de estado.
- Cámara (foto de evidencia y lectura de QR) y notificaciones del sistema.
- Consulta sin conexión de las últimas solicitudes y sesión que se mantiene al cerrar la app.
- Indicadores económicos del día (API externa).

## Integrantes
- Manuel Enrrique Pérez Rodrigues
- José Tomás Reyes Pérez

## Planificación
Tablero Trello: https://trello.com/b/kB2Tu1mX/gesti%C3%B3n-de-solicitudes-dsy1105

## Estructura del repositorio
```
Gestion-de-Solicitudes-DSY1105-EFT/
├── app-movil/                 Proyecto Android (Kotlin + Jetpack Compose, MVVM)
├── microservicios/
│   ├── ms-usuarios/           Spring Boot · puerto 8081 · login, registro y roles
│   └── ms-solicitudes/        Spring Boot · puerto 8082 · CRUD y asignación a técnicos
├── apk/                       APK firmado, listo para instalar
└── docs/capturas/             Capturas de la app funcionando
```

## Arquitectura
```
App (View → ViewModel → Repository → Retrofit) ──HTTP/JSON──► Microservicio (Controller → Service → Repository JPA) ──► Base de datos
                                         └──────HTTPS──────► API externa mindicador.cl
```

### App móvil (MVVM)
```
app-movil/app/src/main/java/cl/duoc/gestionsolicitudes/
├── data/
│   ├── local/         AppDatabase, SolicitudDao, SolicitudEntity (Room), SesionLocal (DataStore)
│   ├── remote/        RetrofitService, ApiResultado (llamarApi)
│   │   ├── api/       UsuarioApi, SolicitudApi, IndicadoresApi
│   │   └── dto/       LoginRequest, CuentaRequests, UsuarioDto, SolicitudRequest (+ AsignacionRequest), IndicadoresResponse
│   └── repository/    UsuarioRepository, SolicitudRepository, IndicadoresRepository, QrRepository
├── model/             Solicitud, Rol, Indicador, LoginUiState, CuentaUiState, SolicitudUiState, ListaUiState, Catalogo
├── viewmodel/         LoginViewModel, RegistroViewModel, RecuperarViewModel, PerfilViewModel, SolicitudViewModel, IndicadoresViewModel, QrViewModel, AppViewModelFactory
├── ui/screen/         Login, Registro, Recuperar contraseña, Perfil, Menú, Lista, Formulario, Indicadores, Lector QR
├── navigation/        AppNavigation
└── utils/             Validador, cámara, QR, notificaciones, formato
```

### Almacenamiento local y externo
| Dónde | Qué guarda | Por qué |
|---|---|---|
| **Servidor** (H2/MySQL vía JPA) | Usuarios y solicitudes | Es la versión oficial, compartida entre cliente, administrador y técnico |
| **Room** (teléfono) | Copia de la última lista de solicitudes | Permite consultarlas sin conexión; crear o editar requiere el servidor |
| **DataStore** (teléfono) | Id, nombre, correo y rol de la sesión | Evita iniciar sesión cada vez. Nunca guarda la contraseña |

Al cerrar sesión se borran los datos del teléfono.

### Microservicios (capas)
```
cl.duoc.<servicio>/
├── controller/   Endpoints REST (@RestController)
├── service/      Reglas del negocio (@Service)
├── repository/   Acceso a datos (Spring Data JPA)
├── model/        Entidades JPA (@Entity)
├── dto/          Objetos de entrada/salida con validaciones
├── exception/    Errores y @RestControllerAdvice
└── config/       Beans y datos iniciales (solo ms-usuarios)
```

## Endpoints
### ms-usuarios (http://localhost:8081)
| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/usuarios/login` | Inicia sesión (200 / 401) |
| POST | `/api/usuarios/registro` | Registra un usuario (201 / 409) |
| GET | `/api/usuarios` | Lista usuarios (sin contraseñas); `?rol=TECNICO` lista solo los técnicos |
| GET | `/api/usuarios/{id}` | Busca un usuario |
| PUT | `/api/usuarios/{id}` | Modifica nombre y contraseña; exige la contraseña actual (200 / 400) |
| POST | `/api/usuarios/recuperar` | Envía un código de 6 dígitos (204 siempre, exista o no el correo) |
| POST | `/api/usuarios/restablecer` | Cambia la contraseña con el código (204 / 400) |

> **Código de recuperación:** el envío del correo está simulado. El código aparece en la **consola de ms-usuarios** (`CORREO SIMULADO`), vence en 10 minutos, sirve una vez y se bloquea tras 5 intentos fallidos.

### ms-solicitudes (http://localhost:8082)
| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/solicitudes` | Lista todas; `?correo=` las de un cliente; `?tecnico=` los casos de un técnico |
| GET | `/api/solicitudes/{id}` | Busca por id |
| GET | `/api/solicitudes/codigo/{codigo}` | Busca por código (lector QR) |
| POST | `/api/solicitudes` | Crea (código, fecha y estado "Recibida" los pone el servidor) |
| PUT | `/api/solicitudes/{id}` | Edita los datos |
| PATCH | `/api/solicitudes/{id}/estado` | Cambia solo el estado |
| PATCH | `/api/solicitudes/{id}/asignar` | Asigna el caso a un técnico (400 si falta el técnico o si la solicitud está Cerrada) |
| DELETE | `/api/solicitudes/{id}` | Elimina (204) |

### API externa
`GET https://mindicador.cl/api` → UF, dólar, euro y UTM del día (pantalla *Indicadores económicos*).

## Cómo ejecutar
**Requisitos:** Android Studio, **JDK 21** y un emulador API 26+.

> Las versiones recientes de Android Studio traen Java 25, que Gradle 8.9 no admite. Si el *Sync* falla, elegir un JDK 21 en *Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK*.

1. Levantar los microservicios (dos terminales):
   ```bash
   cd microservicios/ms-usuarios && ./mvnw spring-boot:run
   ```
   ```bash
   cd microservicios/ms-solicitudes && ./mvnw spring-boot:run
   ```
   En Windows: `mvnw.cmd spring-boot:run`. También se pueden abrir en IntelliJ / VS Code y ejecutar la clase `*Application`.
2. Comprobar: http://localhost:8081/api/usuarios y http://localhost:8082/api/solicitudes
3. Abrir **solo la carpeta `app-movil/`** en Android Studio (*File → Open*), esperar el *Gradle Sync* y presionar **Run ▶**. Si se abre la carpeta raíz, Android Studio no reconoce el proyecto Gradle y las pruebas no aparecen.
4. Ingresar con cualquiera de las cuentas de la tabla *Roles y cuentas de prueba*.

> El emulador llega al computador por `10.0.2.2`. Para un teléfono físico, cambiar las URL en `app-movil/app/build.gradle.kts` (`buildConfigField`) por la IP del PC y agregarla a `res/xml/network_security_config.xml`.

**Base de datos:** H2 en archivo (`microservicios/*/data/`), consola en `/h2-console` (JDBC URL `jdbc:h2:file:./data/usuariosdb` o `./data/solicitudesdb`, usuario `sa`, sin clave). Para MySQL: `./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql`.

## APK firmado
- **APK:** `apk/gestion-solicitudes-v3.0.apk`
- **Llave (.jks):** `app-movil/keystore/gestion-solicitudes.jks`, alias `gestion-solicitudes`
- **Configuración:** `app-movil/keystore.properties`, que lee el bloque `signingConfigs` de `app-movil/app/build.gradle.kts`

Para generarlo de nuevo, desde `app-movil/`: `./gradlew assembleRelease` (queda en `app/build/outputs/apk/release/`).

> El APK apunta a `10.0.2.2`, por lo que funciona en el **emulador** con los microservicios encendidos. Para un teléfono físico hay que cambiar las URL como se indica más arriba y volver a generarlo.

## Pruebas
| Proyecto | Carpeta | Comando | Qué se prueba |
|---|---|---|---|
| ms-usuarios | `src/test` | `./mvnw test` | `UsuarioServiceTest` (Mockito) y `UsuarioControllerTest` (MockMvc), incluye perfil y recuperación de contraseña – 23 pruebas |
| ms-solicitudes | `src/test` | `./mvnw test` | `SolicitudServiceTest` (Mockito) y `SolicitudControllerTest` (MockMvc), incluye asignar técnico – 18 pruebas |
| app-movil (unitarias) | `app/src/test` | `./gradlew testDebugUnitTest` | ViewModels con MockK (permisos de cada rol) y repositorios con MockWebServer – 70 pruebas |
| app-movil (interfaz) | `app/src/androidTest` | `./gradlew connectedDebugAndroidTest` | Pantallas de Login y Menú con Compose UI Test, **necesita el emulador encendido** – 6 pruebas |

**Cobertura:** `./gradlew coberturaLogica` mide los ViewModels, repositorios y validaciones (95 % de las líneas). El informe queda en `app-movil/app/build/reports/jacoco/coberturaLogica/html/index.html`.

Las pruebas no necesitan los microservicios encendidos: usan *mocks* y servidores falsos.

## Datos
Todos los usuarios y solicitudes son **ficticios**.

# AquaPlus

Aplicación Android para trabajadores de campo de una empresa de acueducto/agua. Permite gestionar rutas de clientes, registrar lecturas de medidores (incluyendo escaneo de código de barras), calcular y generar facturas, imprimirlas, y sincronizar todo con una API remota — funcionando de forma **offline-first**.

Construida en **Kotlin + Jetpack Compose** siguiendo **Clean Architecture**.

## Tabla de contenido

- [Stack técnico](#stack-técnico)
- [Arquitectura](#arquitectura)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Funcionalidades principales](#funcionalidades-principales)
- [Autenticación](#autenticación)
- [Persistencia local](#persistencia-local)
- [Sincronización en background](#sincronización-en-background)
- [Requests a la API](#requests-a-la-api)
  - [Configuración general de red](#configuración-general-de-red)
  - [Autenticación (AuthApi)](#autenticación-authapi)
  - [Usuario / Perfil (UserApi)](#usuario--perfil-userapi)
  - [Ruta del empleado (EmployeeRouteApi)](#ruta-del-empleado-employeerouteapi)
  - [Facturación (InvoiceApi)](#facturación-invoiceapi)
- [Configuración de entornos](#configuración-de-entornos)
- [Comandos de build](#comandos-de-build)

## Stack técnico

| Área | Tecnología |
|---|---|
| UI | Jetpack Compose + Material3 + Navigation Compose |
| Inyección de dependencias | Koin |
| Networking | Retrofit + OkHttp + Gson |
| Persistencia offline | Realm Kotlin (dato principal), Room (sesión) |
| Trabajo en background | WorkManager |
| Cámara / escaneo | CameraX + ML Kit Barcode Scanning |
| Códigos QR | qrose |
| Impresión | androidx.print |
| Autenticación | JWT + Auth0 `jwtdecode` |
| Observabilidad | Firebase Crashlytics + Firebase Analytics |
| Debug de red | Chucker |
| Animaciones | Lottie Compose |

## Arquitectura

Clean Architecture con tres capas dentro de `app/src/main/java/com/codemakers/aquaplus/`:

```
ui/         → Pantallas Composable, ViewModels, componentes reutilizables
domain/     → Casos de uso, interfaces de repositorio, modelos de dominio
data/       → Implementaciones de repositorio, APIs Retrofit, DAOs Room + Realm
```

### Navegación

Dos activities definen dos flujos:

- **`SignInActivity`** — sin autenticar: Splash → Login → Recovery → NewPassword
- **`HomeActivity`** — autenticado: usa Jetpack Compose Navigation con rutas type-safe (sealed interface) definidas en `HomeActivity.kt`

### Manejo de estado

Cada pantalla sigue el patrón:

```kotlin
// En el ViewModel
private val _state = MutableStateFlow(FeatureUiState())
val state = _state.onStart { init() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FeatureUiState())
```

- El estado de UI es una data class `{Feature}UiState`
- Las acciones son funciones del ViewModel (ej. `fun onLogin()`)
- Las pantallas recolectan el estado con `collectAsStateWithLifecycle()`

### Tipo `Result`

La capa de dominio usa un `Result<T>` sellado con variantes `Success`, `Error` y `Exception`. Los repositorios (extienden `BaseRepository`) mapean excepciones de Retrofit a `ErrorDomain` mediante `ExceptionMapper`.

### Inyección de dependencias

Koin se usa en toda la app. Los módulos se registran en `AppModule` y se dividen en `dataModule`, `domainModule`, `uiModule` y `syncModule`. Los ViewModels se inyectan con bloques `viewModel { }`.

## Estructura del proyecto

```
data/
├── common/            → BaseRepository, anotación @NoAuth
├── datasource/
│   ├── local/
│   │   ├── dao/       → Room: UserDao · Realm: AuthSessionDao, EmployeeRouteDao, InvoiceDao, ReadingFormDataDao
│   │   └── tables/    → ~29 entidades Realm (rutas, empresa, contadores, tarifas, deudas, consumo, facturación)
│   └── remote/        → AuthApi, UserApi, EmployeeRouteApi, InvoiceApi (interfaces Retrofit)
├── di/                → ApiModule, DaoModule, DataModule, NetworkModule
├── interceptor/        → AnalyticsInterceptor
├── models/            → DTOs de request/response
└── repository/        → implementaciones de los contratos de dominio

domain/
├── common/            → Result, JWTValidator, AnalyticsEvents
├── models/            → modelos de dominio puros
├── repository/        → interfaces de repositorio
└── usecases/          → ~20 casos de uso (login, recuperación de contraseña, rutas, lecturas, facturación, sync)

ui/
├── composables/        → componentes reutilizables (incluye BarcodeScannerScreen)
├── theme/             → tema Material3
├── modules/
│   ├── home/          → form, home, invoice, print, profile, route
│   └── signin/        → login, newpassword, recovery, splash
└── work/              → SyncDataManager, SyncDataWorker, ConnectManager (WorkManager)
```

## Funcionalidades principales

| Feature | Pantallas | Notas |
|---|---|---|
| Autenticación | Login, Recovery, NewPassword | JWT con refresh automático |
| Formulario de lectura | `ReadingFormScreen` | Escaneo de código de barras vía CameraX + ML Kit |
| Facturación | `InvoiceScreen` | Cálculo local de factura, generación e impresión |
| Ruta | `RouteScreen` | Listado y filtrado de clientes/medidores asignados al empleado |
| Perfil | `ProfileScreen` | Datos de sesión / cierre de sesión |

## Autenticación

- El login guarda `token` y `refreshToken` en `PreferencesRepository` (SharedPreferences) y en Realm (`AuthSessionDao`).
- Un interceptor global agrega automáticamente el header `Authorization` a cada request, **excepto** en los métodos anotados con `@NoAuth`, que gestionan el header manualmente (`UserApi.updatePassword`, `InvoiceApi.sendInvoice`).
- El refresh del JWT es **manual y proactivo**: antes de enviar una factura, `SendInvoiceUseCase` valida con `JWTValidator` (Auth0 `jwtdecode`) si el token está expirado o a punto de expirarlo (margen de 60s) y, de ser así, lo renueva contra `POST api/v1/usuario/auth/refresh` (hasta 3 reintentos) antes de continuar.
- Existen dos clientes Retrofit: uno "normal" con el interceptor de auth automático, y otro (`syncRetrofit`) sin él, usado por `AuthApi` e `InvoiceApi`.

Ver detalle completo de endpoints en [`docs/API.md`](docs/API.md).

## Persistencia local

- **Realm** (`acueducto-app.realm`, `schemaVersion(8)`): datastore principal offline-first — rutas de empleado, configuración tarifaria, facturas, formularios de lectura y todo el modelo de negocio de facturación (contadores, tarifas, deudas, histórico de consumo, etc.).
- **Room** (`AquaPlusDB`): usado exclusivamente para `UserDao` (sesión de tokens).

## Sincronización en background

`SyncDataWorker` (WorkManager) se encola bajo demanda —no en un intervalo fijo— cuando hay lecturas sin sincronizar y conectividad disponible, gestionado por `SyncDataManager`. El worker agrupa las lecturas pendientes por empleado, calcula la factura localmente con la configuración de ruta cacheada, envía el lote a `POST api/v1/factura/registrar`, y marca cada registro como sincronizado o con error según la respuesta del servidor. `ConnectManager` observa el estado de la red para relanzar la sincronización cuando vuelve la conexión.

Ver detalle paso a paso en [Flujo de sincronización en background](#flujo-de-sincronización-en-background), dentro de la sección de la API.

## Requests a la API

Documentación de **todas las peticiones HTTP** que realiza la app hacia el backend, para qué sirven y qué pantallas/flujos las disparan.

### Configuración general de red

- **Cliente HTTP**: OkHttp + Retrofit (converter Gson), timeout de conexión/lectura de 240s.
- **Base URL** (definida en `gradle.properties`, inyectada como `BuildConfig.BASE_URL`):
  - Debug: `https://app-aqua-plus-api-test.azurewebsites.net`
  - Release: `https://app-aqua-plus-api.azurewebsites.net`
- **Dos clientes Retrofit**:
  - Cliente **normal**: agrega automáticamente el header `Authorization` con el JWT guardado en preferencias (vía un interceptor de headers), salvo que el método esté anotado `@NoAuth`. Usado por `UserApi` y `EmployeeRouteApi`.
  - Cliente **`syncRetrofit`**: sin interceptor de autenticación automática — el token se gestiona manualmente en el código que llama. Usado por `AuthApi` e `InvoiceApi`.
- **Interceptores activos**: header interceptor (auth), `AnalyticsInterceptor` (envía métricas de éxito/error de cada request a Firebase Analytics), `ChuckerInterceptor` (inspección de tráfico HTTP en debug y release).
- **Formato de respuesta**: todos los endpoints responden envueltos en `BaseResponse<T>`.

### Autenticación (`AuthApi`)

#### `POST api/v1/usuario/validar` — Login
| | |
|---|---|
| **Body** | `LoginRequestDto` (usuario, contraseña) |
| **Respuesta** | `BaseResponse<LoginSessionDto>` (token, refreshToken, personId) |
| **Auth requerida** | No |
| **Usado por** | `LoginScreen` → `LoginViewModel` → `LoginUseCase` → `AuthRepositoryImpl.login()` |
| **Propósito** | Autenticar al trabajador de campo con usuario/contraseña. Al responder, guarda `token` y `refreshToken` en preferencias y en la sesión local (Realm). |

#### `POST api/v1/usuario/auth/refresh` — Refrescar token
| | |
|---|---|
| **Header** | `Authorization` = refresh token |
| **Respuesta** | `BaseResponse<TokenDto>` (nuevo access token) |
| **Auth requerida** | Se usa el refresh token como credencial |
| **Usado por** | `SendInvoiceUseCase` (antes de enviar facturas), vía `AuthRepositoryImpl.refreshToken()` |
| **Propósito** | Renovar el JWT cuando está expirado o a punto de expirarlo (margen de 60s), validado localmente con `JWTValidator` antes de llamar a la red. Se reintenta hasta 3 veces. |

### Usuario / Perfil (`UserApi`)

#### `GET api/v1/usuario/{userId}` — Obtener perfil
| | |
|---|---|
| **Path param** | `userId` |
| **Respuesta** | `BaseResponse<ProfileDto>` |
| **Auth requerida** | Sí |
| **Usado por** | `SplashScreen` (para decidir si hay sesión válida y navegar a Login/Home), `ProfileScreen` → `ProfileViewModel` → `GetProfileUseCase` |
| **Propósito** | Cargar datos del perfil del usuario autenticado (persona, username, etc.). |

#### `POST api/v1/usuario/recoverPassword` — Recuperar contraseña
| | |
|---|---|
| **Query param** | `correo` (email) |
| **Respuesta** | `BaseResponse<String?>` (mensaje) |
| **Usado por** | `RecoveryScreen` → `RecoveryViewModel` → `RecoveryPasswordUseCase` |
| **Propósito** | Solicitar el envío de un enlace/token de recuperación de contraseña al correo del usuario. |

#### `POST api/v1/usuario/update-password` — Establecer nueva contraseña
| | |
|---|---|
| **Anotación** | `@NoAuth` (no se envía el JWT de sesión automáticamente) |
| **Header manual** | `token` (token de recuperación recibido por el usuario, distinto del JWT de sesión) |
| **Body** | `NewPasswordRequestDto` (nueva contraseña) |
| **Usado por** | `NewPasswordScreen` → `NewPasswordViewModel` → `UpdatePasswordUseCase` |
| **Propósito** | Completar el flujo de recuperación de contraseña. |

### Ruta del empleado (`EmployeeRouteApi`)

#### `GET api/v1/ruta-empleado/sync/{employeeId}` — Obtener ruta del empleado
| | |
|---|---|
| **Path param** | `employeeId` |
| **Respuesta** | `BaseResponse<EmployeeRouteDto>` — lista de clientes/medidores asignados |
| **Auth requerida** | Sí |
| **Usado por** | `RouteScreen` → `RouteViewModel` → `LoadAllEmployeeRouteUseCase`; también por `SyncDataWorker` vía `GetEmployeeRouteAndConfigByIdUseCase` |
| **Propósito** | Descargar la lista de medidores/clientes que el trabajador debe leer en su ruta. Se guarda en Realm (`EmployeeRouteDao`) para trabajar offline. |

#### `GET api/v1/ruta-empleado/config/{employeeId}` — Configuración de la ruta
| | |
|---|---|
| **Path param** | `employeeId` |
| **Respuesta** | `BaseResponse<EmployeeRouteConfigDto>` — tarifas, conceptos, rangos de consumo, parámetros de empresa |
| **Auth requerida** | Sí |
| **Usado por** | Mismo flujo que el anterior (se piden en paralelo) |
| **Propósito** | Traer la configuración tarifaria necesaria para **calcular facturas localmente sin depender de red**, habilitando el modo offline-first. |

### Facturación (`InvoiceApi`)

#### `POST api/v1/factura/registrar` — Registrar factura(s)
| | |
|---|---|
| **Anotación** | `@NoAuth` (el token se pasa manualmente) |
| **Header manual** | `Authorization` = JWT (gestionado con refresh previo por `SendInvoiceUseCase`) |
| **Body** | `List<InvoiceRequestDto>` — envío en lote (código, idContador, precio, lectura, consumo, fechaEmisión, estado, saldo del cliente, etc.) |
| **Respuesta** | `BaseResponse<InvoiceResponseDto>` con ids exitosos + lista de `errors` por `idEmpresaClienteContador` |
| **Usado por** | `InvoiceScreen` (envío manual) y `SyncDataWorker` (envío automático en background) vía `SendInvoiceUseCase` |
| **Propósito** | Endpoint central de la sincronización: sube al servidor las lecturas/facturas capturadas en campo, agrupadas en lote por empleado. |

### Resumen de endpoints

| Endpoint | Método | Propósito |
|---|---|---|
| `api/v1/usuario/validar` | POST | Login |
| `api/v1/usuario/auth/refresh` | POST | Refrescar JWT |
| `api/v1/usuario/{userId}` | GET | Obtener perfil |
| `api/v1/usuario/recoverPassword` | POST | Solicitar recuperación de contraseña |
| `api/v1/usuario/update-password` | POST | Establecer nueva contraseña |
| `api/v1/ruta-empleado/sync/{employeeId}` | GET | Obtener ruta de clientes/medidores del empleado |
| `api/v1/ruta-empleado/config/{employeeId}` | GET | Obtener configuración tarifaria de la ruta |
| `api/v1/factura/registrar` | POST | Registrar factura(s) (envío individual o en lote de sincronización) |

### Flujo de sincronización en background

1. `SyncDataManager.start()` revisa si hay lecturas sin sincronizar (`HasUnsyncedReadingFormDataUseCase`) y, si no hay un trabajo ya en curso, encola un `SyncDataWorker` (WorkManager) con restricción de red conectada.
2. `SyncDataWorker`:
   - Obtiene lecturas pendientes (`GetAllReadingFormDataForSyncUseCase`), agrupadas por empleado.
   - Por cada lectura arma un `InvoiceRequest` usando la ruta/config local (`GetEmployeeRouteAndConfigByIdUseCase`).
   - Envía el lote por `POST api/v1/factura/registrar`.
   - Marca como sincronizadas las exitosas y guarda el error de las fallidas (`UpdateReadingFormDataIsSyncedUseCase` / `UpdateReadingFormDataSyncFailedUseCase`).
   - Limpia lecturas antiguas ya sincronizadas y reporta fallos a Firebase Crashlytics; reintenta automáticamente vía `Result.retry()` si hubo error.
3. `ConnectManager` expone el estado de conectividad para relanzar la sincronización cuando vuelve la red.

> Nota: no es un trabajo periódico fijo (no usa `PeriodicWorkRequest`), sino un `OneTimeWorkRequest` único (`ExistingWorkPolicy.KEEP`) que se dispara bajo demanda cuando hay datos pendientes y conectividad.

## Configuración de entornos

Definidos en `gradle.properties` e inyectados como `BuildConfig.BASE_URL`:

- **Debug API**: `https://app-aqua-plus-api-test.azurewebsites.net`
- **Release API**: `https://app-aqua-plus-api.azurewebsites.net`

No hay product flavors; la variación de entorno se maneja por `buildType` (`debug` / `release`).

- `applicationId`: `com.codemakers.aquaplus` (`.debug` en build debug)
- `minSdk` 27 · `targetSdk` / `compileSdk` 36
- `versionName` actual: `1.4`

## Comandos de build

```bash
./gradlew assembleDebug          # Build debug APK
./gradlew assembleRelease        # Build release APK
./gradlew installDebug           # Instalar en dispositivo/emulador conectado
./gradlew build                  # Build completo (todas las variantes)
./gradlew lint                   # Ejecutar chequeos de lint
```

## Naming conventions

- `{Feature}Screen` — Composable de nivel superior
- `{Feature}ViewModel` — clase ViewModel
- `{Feature}UiState` — data class de estado de UI
- `{Action}UseCase` — caso de uso de dominio
- `{Domain}Repository` / `{Domain}RepositoryImpl` — interfaz + implementación

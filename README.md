# Quiz Carabineros

Aplicación móvil Android desarrollada en Kotlin con Jetpack Compose para el estudio y preparación de contenido jurídico institucional mediante cuestionarios interactivos, gestión de cursos y materiales de estudio, foto de perfil con cámara/galería, soporte híbrido offline-first (microservicio Spring Boot en Render + PostgreSQL en Neon y respaldo local en SQLite) y consulta de feriados legales.

---

## Integrantes

- **Christian Villalobos**
- **Cristian Ferreira**

---

## Repositorios del Proyecto

- **App Móvil (Android / Kotlin):** `https://github.com/Christian-Villalobos/appdesarrolloappmoviles`
- **Backend (Microservicios Spring Boot):** `https://github.com/Ferreira0818/Aplicaciones-M-viles-Backend`
- **Backend desplegado en producción (Render):** `https://aplicaciones-moviles-backend.onrender.com/`

---

## Funcionalidades Principales

- **Autenticación, Registro, Recuperación de Contraseña y Modo Offline**:
  - Validación de correo institucional con dominio exclusivo `@carabineros.cl`.
  - Verificación de contraseña robusta (mínimo 6 caracteres, una mayúscula y un número).
  - Recuperación de contraseña integrada con `POST /api/auth/reset-password`.
  - Manejo de sesión persistente cifrada mediante `SessionManager` (`EncryptedSharedPreferences`, AES-256) y autenticación basada en tokens JWT (expiración de 24 h y redirección al Login ante respuestas `401`).
  - Soporte de modo offline y registro pendiente cifrado (`EncryptedRegistroPendienteStore`) con sincronización automática al recuperar conexión.
- **Cursos, Unidades y Quizzes (CRUD completo)**:
  - Listado, creación (`POST`), edición (`PUT`) y eliminación (`DELETE`) de cursos conectados en tiempo real al backend.
  - Navegación estructurada: Cursos → Unidades → Quizzes.
  - Cuestionarios interactivos de selección múltiple (alternativas A, B, C y D) con retroalimentación inmediata y justificación legal asociada.
  - Resumen animado al finalizar el quiz con porcentaje de aciertos y guardado **offline-first** (SQLite local + sincronización automática a `POST /api/resultados`).
- **Materiales de Estudio (Almacenamiento Interno + SAF)**:
  - Consulta, subida local y exportación/descarga de archivos de apoyo por unidad formativa (límite de 10 MB vía Storage Access Framework y persistencia en `filesDir/materiales`).
- **Inicio (Home) y API Externa**:
  - Saludo al usuario en sesión y consulta de los próximos 3 feriados legales de Chile consumiendo la API pública de **Nager.Date** (`date.nager.at`).
- **Perfil, Recursos Nativos y Estadísticas**:
  - Foto de perfil con **Cámara** (permiso runtime `CAMERA` + `TakePicturePreview`) y **Galería** (`PickVisualMedia`), almacenada localmente en `filesDir/avatares` (`AvatarStorage`).
  - Edición de perfil (`PUT /api/usuarios/{id}`) y eliminación de cuenta (`DELETE /api/usuarios/{id}`) con diálogo de confirmación.
  - Visualización del historial de intentos (`GET /api/resultados` + respaldo SQLite) y cálculo del promedio general de rendimiento.
  - Cierre de sesión seguro con diálogo de confirmación.

---

## Endpoints Utilizados

### 1. Microservicio Propio (Spring Boot en Render — `https://aplicaciones-moviles-backend.onrender.com/`)

| Método | Ruta | Autenticación | Descripción |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Pública | Registra un usuario `@carabineros.cl` y retorna JWT. |
| `POST` | `/api/auth/login` | Pública | Autentica credenciales y retorna JWT. |
| `POST` | `/api/auth/reset-password` | Pública | Restablece la contraseña de un correo institucional registrado. |
| `GET` | `/api/health` | Pública | Healthcheck de disponibilidad del servicio en Render. |
| `GET` | `/api/cursos` | Bearer JWT | Lista los cursos disponibles. |
| `GET` | `/api/cursos/{cursoId}` | Bearer JWT | Obtiene el detalle de un curso con sus unidades y quizzes. |
| `POST` | `/api/cursos` | Bearer JWT | Crea un nuevo curso. |
| `PUT` | `/api/cursos/{cursoId}` | Bearer JWT | Actualiza un curso existente. |
| `DELETE` | `/api/cursos/{cursoId}` | Bearer JWT | Elimina un curso (valida si tiene unidades asociadas). |
| `GET` | `/api/quizzes/{quizId}/preguntas` | Bearer JWT | Obtiene las preguntas y justificaciones legales de un quiz. |
| `POST` | `/api/resultados` | Bearer JWT | Guarda el puntaje de un intento de quiz en Neon. |
| `GET` | `/api/resultados` | Bearer JWT | Lista el historial de puntajes del usuario autenticado. |
| `GET` | `/api/usuarios` | Bearer JWT | Lista los usuarios registrados. |
| `GET` | `/api/usuarios/{usuarioId}` | Bearer JWT | Obtiene un usuario por ID. |
| `POST` | `/api/usuarios` | Bearer JWT | Crea un usuario. |
| `PUT` | `/api/usuarios/{usuarioId}` | Bearer JWT | Actualiza los datos del perfil del usuario. |
| `DELETE` | `/api/usuarios/{usuarioId}` | Bearer JWT | Elimina un usuario y su historial remoto. |

### 2. API Externa Pública (`https://date.nager.at/`)

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/v3/PublicHolidays/{anio}/CL` | Obtiene los feriados nacionales públicos de Chile para mostrarlos en `HomeScreen`. |

---

## Arquitectura y Tecnologías

- **Lenguaje**: Kotlin (`minSdk 33`, `targetSdk 37`, `compileSdk 37`)
- **UI Framework**: Jetpack Compose con Material Design 3 y animaciones (`AnimatedVisibility`, `AnimatedContent`, `animateColorAsState`, `animateFloatAsState`, `animateItem`).
- **Patrón de Arquitectura**: MVVM (Model-View-ViewModel) con `StateFlow`, corrutinas (`kotlinx.coroutines`) y ciclo de vida (`androidx.lifecycle`).
- **Navegación**: Jetpack Navigation Compose con rutas cerradas en `NavRoutes`.
- **Capa de Red**: Retrofit 2 + Gson + OkHttp Logging Interceptor + `ConnectivityManager` (`MonitorConectividad`).
- **Persistencia Local**: SQLite nativo (`SQLiteOpenHelper`, DAOs) + `EncryptedSharedPreferences` + almacenamiento interno privado (`filesDir/materiales` y `filesDir/avatares`).
- **Recursos Nativos**: Cámara (`android.permission.CAMERA` en tiempo de ejecución), Galería (`PickVisualMedia`), Almacenamiento interno / SAF (`OpenDocument` / `CreateDocument`) y Conectividad (`ACCESS_NETWORK_STATE`).

---

## Estructura de Paquetes (`app/src/main/java/com/example/parcial2`)

```text
com.example.parcial2
├── MainActivity.kt
├── data
│   ├── local
│   │   ├── AvatarStorage.kt              // Persistencia local de foto de perfil (cámara/galería)
│   │   ├── RegistroPendienteStore.kt     // Cola cifrada de registros offline
│   │   ├── SessionManager.kt             // Gestión de sesión y token JWT cifrado
│   │   ├── dao                           // ArchivoDao, StudyDao, UserDao
│   │   └── db                            // DbContract, DbHelper, SeedData
│   ├── remote
│   │   ├── BackendApiService.kt          // Contrato REST del backend propio (Spring Boot)
│   │   ├── FeriadosApiService.kt         // API REST externa (date.nager.at)
│   │   ├── MonitorConectividad.kt        // Estado de red en tiempo real
│   │   ├── RetrofitClient.kt             // Cliente Retrofit con interceptor Bearer Token
│   │   └── dto                           // BackendDtos, FeriadoDto
│   └── repository                        // ArchivoRepository, StudyRepository, UserRepository, Validaciones
├── domain
│   └── model                             // Archivo, Curso, HistorialItem, Pregunta, Quiz, ResultadoQuiz, Unidad, Usuario
└── ui
    ├── components                        // AppBottomBar, AppTopBar, BannerOffline, BotonPrincipal, Campos, etc.
    ├── navigation                        // AppNavGraph, NavRoutes
    ├── screens                           // auth (Login, Registro, RecuperarPassword), courses, home, profile, quiz
    └── theme                             // Paleta institucional Carabineros de Chile (Material 3)
```

---

## Pruebas Unitarias y Cobertura (`app/src/test/java/com/example/parcial2`)

El proyecto incluye pruebas unitarias con **JUnit 4**, **MockK**, **kotlinx-coroutines-test** y fakes HTTP, superando el **80% de cobertura** en las capas de lógica medida con **JaCoCo**:

- **Repositorios y Validaciones:** `ValidacionesTest`, `UserRepositoryTest`, `StudyRepositoryTest`, `ArchivoRepositoryTest`.
- **ViewModels y Estados UI:** `LoginViewModelTest`, `RegistroViewModelTest`, `RecuperarPasswordViewModelTest`, `HomeViewModelTest`, `CursosViewModelTest`, `CursoDetalleViewModelTest`, `MaterialesViewModelTest`, `QuizViewModelTest`, `PerfilViewModelTest`, `PerfilUiStateTest`, `ResultadoQuizTest`.

### Ejecutar pruebas y reporte de cobertura JaCoCo

```powershell
# Ejecutar todas las pruebas unitarias
.\gradlew.bat testDebugUnitTest

# Ejecutar pruebas + generar reporte HTML/XML de cobertura JaCoCo
.\gradlew.bat testDebugUnitTest jacocoTestReport --no-configuration-cache
```

El reporte HTML queda en `app/build/reports/jacoco/jacocoTestReport/html/index.html`.

---

## APK Firmado y Configuración de Firma (`.jks`)

- **APK firmado listo para instalar:** [`app-release.apk`](./app-release.apk) (ubicado en la raíz del repositorio, compilado apuntando al backend en Render).
- **Configuración de firma en Gradle:** definida en `app/build.gradle.kts` (`signingConfigs.create("release")`), leyendo la ruta del keystore y credenciales desde `keystore.properties` en la raíz del proyecto:
  ```properties
  storeFile=../release-key.jks
  storePassword=<password>
  keyAlias=<alias>
  keyPassword=<password>
  ```
- **Ubicación del archivo `.jks`:** `release-key.jks` en la raíz local del proyecto *(excluido del repositorio público en `.gitignore` junto a `keystore.properties` por buenas prácticas de seguridad para no exponer llaves privadas)*.
- **Comando para regenerar el APK firmado:**
  ```powershell
  .\gradlew.bat assembleRelease --no-configuration-cache
  ```
  *(Salida generada en `app/build/outputs/apk/release/app-release.apk`).*

---

## Requisitos y Ejecución

- **Android Studio** con Android SDK (`minSdk 33`, `targetSdk 37`, `compileSdk 37`) y **Java 11** (JBR de Android Studio).
- **Configuración de URL base (`local.properties`)**:
  - Por defecto (y en producción), la app apunta automáticamente al backend desplegado en Render:
    ```properties
    BASE_URL=https://aplicaciones-moviles-backend.onrender.com/
    ```
  - Para desarrollo local contra `Aplicaciones-M-viles-Backend` (`./gradlew bootRun`, Java 21, puerto `8080`):
    - **Emulador Android:** `BASE_URL=http://10.0.2.2:8080/`
    - **Dispositivo físico (misma red Wi-Fi):** `BASE_URL=http://<IP_LOCAL_DE_TU_PC>:8080/`
    - **Alternativa en redes restringidas:** ejecutar `adb reverse tcp:8080 tcp:8080` y configurar `BASE_URL=http://localhost:8080/`.

---

## Evidencia de Trabajo Colaborativo

- **Control de versiones (GitHub):** desarrollo colaborativo mediante ramas individuales (`Christian2-ahora-es-personal`, `Cristian`, `desarrollo`) y Pull Requests integrados hacia `main`.
  - **App Móvil (`appdesarrolloappmoviles`):** participación distribuida entre **Christian Villalobos** (54+ commits) y **Cristian Ferreira** (27+ commits).
  - **Backend (`Aplicaciones-M-viles-Backend`):** microservicios Spring Boot, Docker, despliegue en Render + Neon y pruebas de integración (`MockMvc`).
- **Planificación:** gestión de tareas, sprints y avances coordinados en tablero colaborativo (Trello) y Pull Requests en GitHub.

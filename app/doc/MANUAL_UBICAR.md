# Manual del Proyecto: UbiCar

**Fecha:** 31 de mayo de 2025
**Versión:** 1.0
**Autor:** Eduardo Miguel Vargas Fabelo

---

## 1. Introducción

### 1.1. Propósito del Manual
El presente manual tiene como objetivo proporcionar una comprensión técnica detallada de la aplicación Android "UbiCar". Está dirigido a desarrolladores, evaluadores o cualquier persona interesada en la arquitectura interna, tecnologías empleadas, y los flujos de funcionamiento clave del proyecto.

### 1.2. Descripción General de UbiCar
UbiCar es una aplicación móvil nativa para Android, desarrollada en Kotlin, diseñada para facilitar a los usuarios el registro y la localización de la ubicación de sus vehículos tras aparcar. La aplicación se enfoca en la simplicidad de uso, permitiendo el guardado manual de la ubicación, gestión de múltiples vehículos, asociación de fotos, un sistema de notificaciones y seguridad mediante autenticación biométrica. Además, sienta las bases para una futura integración con Android Auto.

---

## 2. Arquitectura del Sistema

UbiCar sigue una arquitectura por capas moderna, inspirada en principios como Clean Architecture, para promover la separación de responsabilidades, la testabilidad y la mantenibilidad del código. Las capas principales son:

* **Capa de Presentación (UI):** Construida con Jetpack Compose y Material 3. Incluye Activities (como contenedores y puntos de entrada), ViewModels (que gestionan el estado de la UI y la lógica de presentación) y los propios Composables que definen la interfaz.
* **Capa de Dominio:** Contiene la lógica de negocio pura de la aplicación, encapsulada en Casos de Uso (Use Cases) e interfaces de Repositorio. Esta capa es independiente de la plataforma Android.
* **Capa de Datos:** Responsable de la abstracción del origen de los datos. Incluye las implementaciones de los Repositorios, los Data Access Objects (DAOs) de Room para la base de datos local, y la gestión de preferencias con Jetpack DataStore.

### 2.1. Descripción del Diagrama Conceptual y Flujo de Información

Para visualizar la interacción entre estas capas y sus componentes principales, se puede describir un diagrama conceptual:

* **Capa de Presentación (UI):**
    * **Activities/Compose Screens:** Son la interfaz con la que el usuario interactúa directamente (e.g., `MainActivity`, `VehicleDetailsActivity` mostrando pantallas de Compose).
    * **ViewModels:** Actúan como intermediarios (`MainViewModel`, `VehicleDetailsViewModel`), preparando datos para la UI y gestionando las acciones del usuario. Las interacciones de la UI se envían a los ViewModels, y la UI observa los cambios de estado y eventos emitidos por estos para actualizarse.
    * **Android Auto UI:** Interfaz específica para Android Auto, gestionada por `UbicarCarAppService`.

* **Capa de Dominio (Lógica de Negocio):**
    * **Use Cases (Casos de Uso):** Encapsulan la lógica de negocio específica (e.g., `AddVehicleUseCase`). Son invocados por los ViewModels.
    * **Interfaces de Repositorio:** Definen los contratos para el acceso a datos (`VehicleRepository`, `NotificationRepository`), utilizados por los Casos de Uso.

* **Capa de Datos:**
    * **Implementaciones de Repositorio:** Clases concretas (`VehicleRepositoryImpl`) que implementan las interfaces de repositorio y manejan la obtención y persistencia de datos.
    * **Fuentes de Datos:**
        * **Room Database:** Base de datos SQLite local para vehículos, notificaciones, fotos.
        * **DataStore Preferences:** Para ajustes de la aplicación.
        * **SDKs Externos:** Como Google Maps SDK y Play Services Location para funcionalidades de mapa y geolocalización.

* **Componentes Transversales:**
    * Incluyen utilidades (`Utils`), lógica de autenticación (`Auth`), y servicios específicos de Android Auto que pueden ser utilizados por múltiples capas según sea necesario.

* **Flujo General de la Información:**
    1.  El usuario interactúa con la **UI** (Activities/Compose Screens).
    2.  La interacción se comunica al **ViewModel**.
    3.  El ViewModel invoca un **Caso de Uso** si se requiere lógica de negocio.
    4.  El Caso de Uso utiliza una **Interfaz de Repositorio** para solicitar datos.
    5.  La **Implementación del Repositorio** en la Capa de Datos accede a la **Fuente de Datos** apropiada (Room, DataStore, SDKs).
    6.  Los datos (o el resultado de la operación) fluyen de regreso hacia el ViewModel, que actualiza el estado de la UI.
    7.  La **UI** se recompone para reflejar el nuevo estado.

Esta arquitectura modular facilita el desarrollo, las pruebas y el mantenimiento de UbiCar.

---

## 3. Estructura del Proyecto y Módulos Principales (Paquetes)

El código fuente de UbiCar está organizado en los siguientes paquetes principales, reflejando la arquitectura mencionada:

* `com.eduvf.ubicar.auth`: Lógica relacionada con la autenticación de la aplicación (`AppAuthStatus`).
* `com.eduvf.ubicar.automotive`: Componentes para la integración con Android Auto (`UbicarCarAppService`, `LoadingScreen`).
* `com.eduvf.ubicar.data`: Implementaciones de la capa de datos.
    * `data.local`: Persistencia local (Room: `AppDatabase`, Entidades como `VehicleEntity`, `NotificationEntity`, `VehiclePhotoEntity`, y sus DAOs).
    * `data.preferences`: Gestión de preferencias con Jetpack DataStore (`AppSettingsDataStore`).
    * `data.repository`: Implementaciones de Repositorio (`VehicleRepositoryImpl`, etc.).
* `com.eduvf.ubicar.domain`: Lógica de negocio y abstracciones.
    * `domain.exception`: Excepciones personalizadas (`MatriculaAlreadyExistsException`).
    * `domain.repository`: Interfaces de Repositorio (`VehicleRepository`, etc.).
    * `domain.usecase`: Casos de uso (`AddVehicleUseCase`, `GetVehiclesUseCase`, etc.).
* `com.eduvf.ubicar.ui`: Componentes de la interfaz de usuario.
    * `ui.base`: Clases base para la UI (`BaseActivity`).
    * `ui.common`: Componentes de UI reutilizables.
    * `ui.details`, `ui.historicalmap`, `ui.main`, `ui.notifications`, `ui.settings`: UI y lógica para cada pantalla específica.
    * `ui.theme`: Definición del tema de la aplicación (Material 3).
* `com.eduvf.ubicar.utils`: Clases de utilidad transversales (`NotificationHelper`, `ValidationUtils`, `applyAppMapStyle`).

---

## 4. Modelo de Datos (Base de Datos Room)

La persistencia de datos local se gestiona mediante Room Persistence Library. La base de datos (`AppDatabase`, versión 5) contiene:

* **`VehicleEntity`**:
    * Campos: `id` (Long, PK, autoGenerate), `name` (String), `matricula` (String, índice único), `bluetoothId` (String), `latitude` (Double?), `longitude` (Double?).
    * Descripción: Representa un vehículo registrado.
* **`NotificationEntity`**:
    * Campos: `id` (Long, PK, autoGenerate), `vehicleId` (Long, FK a `VehicleEntity.id`, onDelete CASCADE), `vehicleName` (String), `vehicleMatricula` (String), `message` (String), `latitude` (Double), `longitude` (Double), `timestamp` (Long), `isRead` (Boolean).
    * Descripción: Almacena notificaciones, principalmente de actualizaciones de ubicación.
* **`VehiclePhotoEntity`**:
    * Campos: `id` (Long, PK, autoGenerate), `vehicleId` (Long, FK a `VehicleEntity.id`, onDelete CASCADE), `photoPath` (String), `timestamp` (Long).
    * Descripción: Almacena rutas y metadatos de fotos asociadas a vehículos.

---

## 5. Tecnologías Utilizadas

UbiCar se ha desarrollado en **Kotlin**, empleando **Jetpack Compose** y **Material 3** para su interfaz de usuario. La persistencia local de datos se gestiona con **Room** y **Jetpack DataStore**; las funciones de mapas y localización con **Google Maps SDK** y **Play Services Location**; y la seguridad de acceso con **AndroidX Biometric Library**. Las operaciones asíncronas utilizan **Kotlin Coroutines y Flow**, y se incluye una base para **Android Auto** mediante su App Library.

---

## 6. Configuración del Entorno de Desarrollo

* **Prerrequisitos:**
    * Android Studio (versión Iguana | 2023.2.1 o superior recomendada).
    * JDK 17 (según `build.gradle.kts`).
    * SDK de Android con las plataformas necesarias (API 34 y 35).
* **Clonación del Repositorio:**
    ```bash
    git clone [https://gitlab.com/evargasfabelo/ubi-car.git](https://gitlab.com/evargasfabelo/ubi-car.git)
    cd ubi-car
    ```
* **Configuración de Clave API de Google Maps:**
    * Crear un archivo `local.properties` en la raíz del proyecto.
    * Añadir la línea: `MAPS_API_KEY=TU_CLAVE_API_DE_Maps_AQUI`
    * **Nota:** Este archivo debe estar en `.gitignore`.
* **Compilación y Ejecución:**
    * Abrir el proyecto en Android Studio.
    * Permitir la sincronización de Gradle.
    * Construir (`Build > Make Project`) y ejecutar (`Run > Run 'app'`) en un emulador (API 34+) o dispositivo físico.

---

## 7. Flujos de Trabajo Clave (Descripción de Alto Nivel)

### 7.1. Añadir un Nuevo Vehículo
1.  Usuario interactúa con la UI (`HomeScreenContent`) para iniciar la adición.
2.  `MainViewModel` gestiona la presentación de diálogos (`AddVehicleDialog`, `BluetoothDeviceDialog`).
3.  Tras la entrada del usuario y selección de dispositivo Bluetooth, se invoca `AddVehicleUseCase`.
4.  El Caso de Uso valida los datos (nombre, formato matrícula, unicidad) y, si son correctos, interactúa con `VehicleRepository` para persistir el nuevo `VehicleEntity` en Room.

### 7.2. Actualizar Ubicación del Vehículo
1.  Usuario activa la actualización desde `VehicleDetailsActivity` o un acceso directo.
2.  Se obtienen las coordenadas GPS mediante `FusedLocationProviderClient` (gestionando permisos).
3.  `VehicleDetailsViewModel` recibe la ubicación y actualiza el `VehicleEntity` correspondiente en Room a través de `UpdateVehicleLocationUseCase` o el repositorio.
4.  Opcionalmente, se genera y guarda una `NotificationEntity` y se muestra una notificación del sistema (`NotificationHelper`).

### 7.3. Gestión de Fotos
1.  Desde `VehicleDetailsBottomSheetContent`, el usuario opta por añadir una foto (Cámara/Galería).
2.  `VehicleDetailsViewModel` maneja la captura o selección y la copia del archivo al almacenamiento de la app (usando `FileProvider` para la cámara).
3.  `AddVehiclePhotoUseCase` persiste la `VehiclePhotoEntity` con la ruta del archivo en Room.
4.  La UI se actualiza para mostrar la nueva foto.

### 7.4. Autenticación de Usuario
1.  Al iniciar actividades clave (heredando de `BaseActivity`), se consulta `AppAuthStatus` y `AppSettingsDataStore`.
2.  Si se requiere autenticación, se presenta `BiometricPrompt`.
3.  El resultado actualiza `AppAuthStatus`. `BaseActivity` también gestiona el timeout de sesión.

---

## 8. Componentes Externos y APIs

* **Google Maps SDK:** Para visualización de mapas y marcadores. Requiere clave API.
* **Google Play Services Location:** Para obtener la ubicación GPS del dispositivo.
* **AndroidX Biometric Library:** Para la autenticación biométrica/credencial.
* **Android Auto App Library:** Base para la integración con Android Auto.

---

## 9. Proceso de Compilación (Build)

* La aplicación se compila mediante Gradle y el Android Gradle Plugin.
* Configuración del módulo en `app/build.gradle.kts`.
* Dependencias gestionadas vía Version Catalog (`libs.versions.toml`).
* Generación de APK/App Bundle mediante tareas Gradle estándar o desde Android Studio.
# UbiCar 🚗💨📍

UbiCar es una aplicación Android nativa diseñada para ayudarte a recordar fácilmente dónde has aparcado tu vehículo, especialmente en lugares desconocidos o aparcamientos grandes y complejos. Olvídate del estrés de buscar tu coche; con UbiCar, puedes registrar y localizar tu vehículo de forma rápida y eficiente.

## ✨ Características Principales

La aplicación UbiCar ofrece un conjunto completo de funcionalidades para la gestión y seguimiento de tus vehículos:

* **Gestión de Vehículos:**
    * **Registro Detallado:** Añade múltiples vehículos con nombre, matrícula (validación para formato español) y asociación a un dispositivo Bluetooth.
    * **Visualización Centralizada:** Accede a una vista de cuadrícula con todos tus vehículos.
    * **Eliminación:** Borra vehículos individualmente o mediante selección múltiple.
    * **Accesos Directos Dinámicos:** Acciones rápidas para vehículos específicos desde el lanzador de tu dispositivo.
* **Localización y Mapas:**
    * **Guardado Manual de Ubicación:** Registra la ubicación de tu vehículo con un solo clic o mediante accesos directos.
    * **Visualización en Mapa:** Consulta la última ubicación conocida en Google Maps dentro de la app.
    * **Mapa de Ubicación Histórica:** Revisa ubicaciones específicas guardadas a través de notificaciones.
    * **Navegación Asistida:** Inicia la navegación hacia tu vehículo usando Google Maps.
    * **Compartir Ubicación:** Comparte fácilmente la ubicación de tu vehículo.
* **Gestión Multimedia:**
    * **Galería de Fotos por Vehículo:** Asocia fotos a cada vehículo, tomándolas con la cámara o seleccionándolas de la galería.
    * **Visualización Avanzada:** Carrusel y visor a pantalla completa con zoom para las fotos.
    * **Eliminación de Fotos:** Gestiona las fotos de cada vehículo.
* **Sistema de Notificaciones:**
    * **Alertas de Actualización de Ubicación:** Recibe notificaciones (configurables) cuando se actualiza la ubicación de un vehículo.
    * **Historial de Notificaciones:** Consulta un listado de todas las notificaciones guardadas, con acceso directo al mapa histórico.
* **Seguridad:**
    * **Acceso Biométrico/Credencial:** Protege el acceso a la aplicación mediante huella dactilar, reconocimiento facial o la credencial de tu dispositivo.
    * **Timeout de Sesión:** Re-autenticación automática después de un periodo de inactividad para mayor seguridad.
* **Integración Base con Android Auto:**
    * Servicio dedicado y categorización como app de Puntos de Interés (POI), sentando las bases para futuras funcionalidades en el coche. *(Nota: Funcionalidad completa en desarrollo)*.
* **Personalización:**
    * Activa/desactiva la autenticación biométrica y el guardado de notificaciones desde los ajustes.
    * Nombres personalizados para vehículos.
    * Tema oscuro/claro automático según la configuración del sistema.
    * Soporte para Iconos Temáticos (Material You en Android 13+).

## 📸 Capturas de Pantalla (Ejemplos)

*(Insertar aquí algunas capturas de pantalla de tu aplicación. Puedes subirlas a tu repositorio en una carpeta `screenshots` o similar y luego enlazarlas aquí usando Markdown: `![Texto alternativo](ruta/a/la/imagen.png)`)*

* *Pantalla Principal (Lista de Vehículos)*
* *Pantalla de Detalles del Vehículo (con Mapa y BottomSheet)*
* *Pantalla de Notificaciones*
* *Pantalla de Ajustes*
* *Ejemplo de Icono Temático (si aplica)*

## 🛠️ Tecnologías Utilizadas

* **Lenguaje:** Kotlin
* **UI Toolkit:** Jetpack Compose (con Material 3)
* **Arquitectura:** Arquitectura por capas (UI, Dominio, Datos) siguiendo patrones como MVVM (con ViewModels), Repositorio y Casos de Uso.
* **Base de Datos:** Room Persistence Library
* **Localización:** Google Maps SDK, Google Play Services Location
* **Programación Asíncrona:** Kotlin Coroutines y Flow
* **Seguridad:** AndroidX Biometric Library
* **Preferencias:** Jetpack DataStore (Preferences)
* **Carga de Imágenes:** Coil
* **Integración Android Auto:** Android for Cars App Library
* **Control de Versiones:** Git y GitLab

## ⚙️ Configuración del Proyecto (Para Desarrolladores)

1.  **Clonar el Repositorio:**
    ```bash
    git clone [https://docs.gitlab.com/user/project/repository/](https://docs.gitlab.com/user/project/repository/)
    cd UbiCar
    ```
2.  **Clave API de Google Maps:**
    * Este proyecto utiliza el SDK de Google Maps, que requiere una clave API.
    * Crea un archivo `local.properties` en la raíz del proyecto (si no existe).
    * Añade tu clave API de Google Maps en `local.properties` de la siguiente manera:
        ```properties
        MAPS_API_KEY=TU_CLAVE_API_AQUI
        ```
    * **Nota:** Asegúrate de que este archivo `local.properties` esté incluido en tu `.gitignore` para no subir tu clave API al repositorio.
3.  **Abrir en Android Studio:**
    * Abre el proyecto con la última versión estable de Android Studio.
    * Deja que Gradle sincronice y descargue todas las dependencias.
4.  **Construir y Ejecutar:**
    * Puedes construir y ejecutar la aplicación directamente desde Android Studio en un emulador o dispositivo físico.

## 🚀 Próximos Pasos y Mejoras Futuras

Aunque UbiCar es completamente funcional en su estado actual, se contemplan varias mejoras y nuevas características para el futuro:

* **Funcionalidades Clave Adicionales:**
    * Implementación completa de la interfaz y funcionalidades interactivas para **Android Auto**.
    * **Actualización automática de la ubicación en segundo plano** (requiere investigación adicional sobre gestión de batería y servicios).
* **Expansión de Plataforma:**
    * **Compatibilidad con Android Wear:** Integración con smartwatches.
    * **Compatibilidad Multilenguaje:** Soporte para múltiples idiomas.
* **Mejoras Técnicas:**
    * Implementación de migraciones explícitas de Room.
    * Adopción de un framework de Inyección de Dependencias (ej. Hilt).
* **Mejoras de Diseño y UX:**
    * Permitir la edición de la información de vehículos existentes.
    * Añadir capacidades de búsqueda y filtrado en listas.
    * Soporte para vídeos y notas de audio en la gestión multimedia del vehículo.

## 👤 Autor

* **Eduardo Miguel Vargas Fabelo**
    * https://gitlab.com/evargasfabelo